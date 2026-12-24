/* Rimail API — Cloudflare Worker + D1 (مجاني، بلا بطاقة).
   يحتاج ربط قاعدة D1 باسم DB. متغير اختياري DOMAIN (الافتراضي "rimail") و MAX_USERS.
   البريد داخلي الآن (بين مستخدمي Rimail). الإرسال/الاستقبال الخارجي مرحلة لاحقة تحتاج نطاقاً (انظر README). */
const enc = new TextEncoder();
const hex = (u) => [...new Uint8Array(u)].map((b) => b.toString(16).padStart(2, "0")).join("");
const sha = async (s) => hex(await crypto.subtle.digest("SHA-256", enc.encode(s)));
const rnd = (n = 16) => hex(crypto.getRandomValues(new Uint8Array(n)));
const now = () => Math.floor(Date.now() / 1000);
const J = (o, s = 200) => new Response(JSON.stringify(o), { status: s, headers: { "content-type": "application/json; charset=utf-8", "access-control-allow-origin": "*", "access-control-allow-headers": "authorization,content-type", "cache-control": "no-store" } });
const ERR = (m, s = 400) => J({ error: m }, s);
const RESERVED = new Set(["admin", "administrator", "root", "support", "postmaster", "abuse", "security", "rimail", "info", "mail", "noreply", "no-reply", "webmaster", "hostmaster", "help", "system"]);
const FOLDERS = ["inbox", "sent", "drafts", "spam", "trash", "archive"];
const LIM = { subject: 300, body: 200000, att: 3, attB64: 950000, rcpt: 30, bodyList: 160 };
let ready = false;

async function ensure(env) {
  if (ready) return;
  const q = [
    "CREATE TABLE IF NOT EXISTS users(id INTEGER PRIMARY KEY AUTOINCREMENT,handle TEXT UNIQUE,name TEXT,salt TEXT,pw TEXT,created INTEGER)",
    "CREATE TABLE IF NOT EXISTS sessions(th TEXT PRIMARY KEY,uid INTEGER,created INTEGER,last INTEGER)",
    "CREATE INDEX IF NOT EXISTS i_s ON sessions(uid)",
    "CREATE TABLE IF NOT EXISTS msgs(id INTEGER PRIMARY KEY AUTOINCREMENT,uid INTEGER,thread TEXT,folder TEXT,from_h TEXT,from_n TEXT,to_j TEXT,cc_j TEXT,subject TEXT,body TEXT,snippet TEXT,ts INTEGER,starred INTEGER DEFAULT 0,unread INTEGER DEFAULT 0,mid TEXT,natt INTEGER DEFAULT 0)",
    "CREATE INDEX IF NOT EXISTS i_m ON msgs(uid,folder,ts)",
    "CREATE INDEX IF NOT EXISTS i_t ON msgs(uid,thread)",
    "CREATE INDEX IF NOT EXISTS i_mid ON msgs(uid,mid)",
    "CREATE TABLE IF NOT EXISTS atts(id INTEGER PRIMARY KEY AUTOINCREMENT,msg INTEGER,uid INTEGER,name TEXT,mime TEXT,size INTEGER,data TEXT)",
    "CREATE INDEX IF NOT EXISTS i_a ON atts(msg)",
    "CREATE TABLE IF NOT EXISTS fails(k TEXT PRIMARY KEY,n INTEGER,until INTEGER)"
  ];
  for (const s of q) await env.DB.prepare(s).run();
  ready = true;
}
const dom = (env) => (env.DOMAIN || "rimail").toLowerCase();
const addr = (env, h) => h + "@" + dom(env);
function parseAddr(env, s) {            // يقبل "name" أو "name@DOMAIN" فقط. غيره = خارجي
  s = String(s || "").trim().toLowerCase().replace(/^.*<([^>]+)>.*$/, "$1");
  const m = s.match(/^([a-z0-9._+-]{1,64})(?:@([a-z0-9.-]+\.?[a-z0-9-]*))?$/);
  if (!m) return { bad: true };
  if (m[2] && m[2] !== dom(env)) return m[2].includes(".") ? { external: true, raw: s } : { bad: true };
  if (!/^[a-z0-9._-]{3,30}$/.test(m[1])) return { bad: true };
  return { handle: m[1] };
}
function snip(b) { return String(b).replace(/\s+/g, " ").trim().slice(0, 140); }
async function body(req) { try { return await req.json(); } catch { return {}; } }

async function authUser(env, req) {
  const h = req.headers.get("authorization") || "";
  const t = h.startsWith("Bearer ") ? h.slice(7) : "";
  if (!/^[0-9a-f]{64}$/.test(t)) return null;
  const th = await sha("t:" + t);
  const r = await env.DB.prepare("SELECT u.id,u.handle,u.name FROM sessions s JOIN users u ON u.id=s.uid WHERE s.th=?").bind(th).first();
  if (r) { const n = now(); await env.DB.prepare("UPDATE sessions SET last=? WHERE th=? AND last<?").bind(n, th, n - 3600).run(); }
  return r;
}
async function tooMany(env, key, max, windowSec) {
  const r = await env.DB.prepare("SELECT n,until FROM fails WHERE k=?").bind(key).first();
  return !!(r && r.until > now() && r.n >= max);
}
async function bump(env, key, windowSec) {
  const n = now(), r = await env.DB.prepare("SELECT n,until FROM fails WHERE k=?").bind(key).first();
  if (!r || r.until <= n) await env.DB.prepare("INSERT OR REPLACE INTO fails(k,n,until) VALUES(?,?,?)").bind(key, 1, n + windowSec).run();
  else await env.DB.prepare("UPDATE fails SET n=n+1 WHERE k=?").bind(key).run();
}
async function session(env, uid) {
  const t = rnd(32);
  await env.DB.prepare("INSERT INTO sessions(th,uid,created,last) VALUES(?,?,?,?)").bind(await sha("t:" + t), uid, now(), now()).run();
  return t;
}

/* ---------- المسارات ---------- */
async function register(env, req) {
  const b = await body(req);
  const handle = String(b.handle || "").toLowerCase(), name = String(b.name || "").trim().slice(0, 60), auth = String(b.auth || "");
  if (!/^[a-z0-9][a-z0-9._-]{2,29}$/.test(handle) || /[._-]{2}/.test(handle) || /[._-]$/.test(handle)) return ERR("اسم المستخدم: 3–30 حرفاً إنجليزياً صغيراً أو أرقاماً أو . _ - ولا يبدأ أو ينتهي برمز");
  if (RESERVED.has(handle)) return ERR("هذا الاسم محجوز", 409);
  if (!/^[0-9a-f]{64}$/.test(auth)) return ERR("بيانات كلمة المرور غير صالحة");
  if (!name) return ERR("اكتب اسمك");
  const ip = req.headers.get("cf-connecting-ip") || "x";
  if (await tooMany(env, "reg:" + ip, 5, 86400)) return ERR("حاولت إنشاء حسابات كثيرة اليوم، جرّب غداً", 429);
  const cnt = await env.DB.prepare("SELECT COUNT(*) c FROM users").first();
  if (cnt.c >= (+env.MAX_USERS || 5000)) return ERR("اكتملت سعة التسجيل المجانية حالياً", 503);
  if (await env.DB.prepare("SELECT 1 x FROM users WHERE handle=?").bind(handle).first()) return ERR("الاسم مستخدم بالفعل", 409);
  const salt = rnd(16);
  const r = await env.DB.prepare("INSERT INTO users(handle,name,salt,pw,created) VALUES(?,?,?,?,?)").bind(handle, name, salt, await sha(salt + auth), now()).run();
  await bump(env, "reg:" + ip, 86400);
  const uid = r.meta.last_row_id;
  /* رسالة ترحيب */
  await store(env, { uid, folder: "inbox", from_h: "rimail", from_n: "فريق Rimail", to: [addr(env, handle)], cc: [], subject: "مرحباً بك في Rimail", body: "أهلاً " + name + "،\n\nعنوانك الجديد: " + addr(env, handle) + "\nيمكنك مراسلة أي مستخدم آخر في Rimail الآن.\n\nنتمنى لك تجربة طيبة.", mid: rnd(12) + "@" + dom(env), thread: null, unread: 1 });
  return J({ token: await session(env, uid), handle, name, address: addr(env, handle) });
}
async function login(env, req) {
  const b = await body(req), handle = String(b.handle || "").toLowerCase().replace(/@.*$/, ""), auth = String(b.auth || "");
  const key = "login:" + handle;
  if (await tooMany(env, key, 8, 900)) return ERR("محاولات كثيرة. انتظر 15 دقيقة", 429);
  const u = await env.DB.prepare("SELECT id,name,salt,pw FROM users WHERE handle=?").bind(handle).first();
  if (!u || !/^[0-9a-f]{64}$/.test(auth) || (await sha(u.salt + auth)) !== u.pw) { await bump(env, key, 900); return ERR("اسم المستخدم أو كلمة المرور غير صحيحة", 401); }
  return J({ token: await session(env, u.id), handle, name: u.name, address: addr(env, handle) });
}
async function store(env, m) {
  const ts = m.ts || now();
  const thread = m.thread || m.mid;
  const r = await env.DB.prepare("INSERT INTO msgs(uid,thread,folder,from_h,from_n,to_j,cc_j,subject,body,snippet,ts,starred,unread,mid,natt) VALUES(?,?,?,?,?,?,?,?,?,?,?,0,?,?,?)")
    .bind(m.uid, thread, m.folder, m.from_h, m.from_n, JSON.stringify(m.to), JSON.stringify(m.cc || []), m.subject, m.body, snip(m.body), ts, m.unread ? 1 : 0, m.mid, (m.atts || []).length).run();
  const id = r.meta.last_row_id;
  for (const a of m.atts || []) await env.DB.prepare("INSERT INTO atts(msg,uid,name,mime,size,data) VALUES(?,?,?,?,?,?)").bind(id, m.uid, a.name, a.mime, a.size, a.data).run();
  return id;
}
function cleanAtts(list) {
  const out = [];
  for (const a of (Array.isArray(list) ? list : []).slice(0, LIM.att)) {
    const data = String(a.data || ""), name = String(a.name || "file").slice(0, 120).replace(/[\r\n"\\\/]/g, "_");
    if (!data || data.length > LIM.attB64 || !/^[A-Za-z0-9+/=\s]+$/.test(data)) throw new Error("مرفق غير صالح أو أكبر من 700KB");
    out.push({ name, mime: String(a.mime || "application/octet-stream").slice(0, 100).replace(/[^\w.+\/-]/g, ""), size: Math.floor(data.length * 3 / 4), data: data.replace(/\s/g, "") });
  }
  return out;
}
async function send(env, me, req) {
  const b = await body(req);
  const subject = String(b.subject || "").slice(0, LIM.subject), text = String(b.body || "");
  if (text.length > LIM.body) return ERR("الرسالة طويلة جداً");
  const to = [].concat(b.to || []).slice(0, LIM.rcpt), cc = [].concat(b.cc || []).slice(0, LIM.rcpt);
  if (!to.length) return ERR("أضف مستلماً واحداً على الأقل");
  if (!subject.trim() && !text.trim()) return ERR("الرسالة فارغة");
  if (await tooMany(env, "send:" + me.id, 100, 3600)) return ERR("تجاوزت حد الإرسال في الساعة", 429);
  let atts; try { atts = cleanAtts(b.attachments); } catch (e) { return ERR(e.message); }
  const resolved = new Map(), unknown = [], external = [];
  for (const raw of [...to, ...cc]) {
    const p = parseAddr(env, raw);
    if (p.bad) { unknown.push(String(raw)); continue; }
    if (p.external) { external.push(p.raw); continue; }
    const u = await env.DB.prepare("SELECT id,handle FROM users WHERE handle=?").bind(p.handle).first();
    if (!u) unknown.push(String(raw)); else resolved.set(u.id, u.handle);
  }
  if (external.length) return ERR("الإرسال إلى عناوين خارج Rimail غير مفعّل بعد: " + external.join("، "), 501);
  if (unknown.length) return ERR("عناوين غير موجودة: " + unknown.join("، "), 404);
  const norm = (l) => l.map((x) => addr(env, parseAddr(env, x).handle));
  const mid = rnd(12) + "@" + dom(env);
  let thread = null;
  if (b.replyTo) { const p = await env.DB.prepare("SELECT thread FROM msgs WHERE uid=? AND mid=?").bind(me.id, String(b.replyTo)).first(); if (p) thread = p.thread; }
  const base = { from_h: me.handle, from_n: me.name, to: norm(to), cc: norm(cc), subject, body: text, mid, thread, atts, ts: now() };
  const sid = await store(env, Object.assign({ uid: me.id, folder: "sent", unread: 0 }, base));
  for (const [uid] of resolved) await store(env, Object.assign({ uid, folder: "inbox", unread: uid === me.id ? 0 : 1 }, base));
  if (b.draftId) { await env.DB.prepare("DELETE FROM atts WHERE msg=? AND uid=?").bind(+b.draftId, me.id).run(); await env.DB.prepare("DELETE FROM msgs WHERE id=? AND uid=? AND folder='drafts'").bind(+b.draftId, me.id).run(); }
  await bump(env, "send:" + me.id, 3600);
  return J({ ok: true, id: sid, mid });
}
async function draft(env, me, req) {
  const b = await body(req);
  const text = String(b.body || "").slice(0, LIM.body), subject = String(b.subject || "").slice(0, LIM.subject);
  const to = [].concat(b.to || []).map(String).slice(0, LIM.rcpt), cc = [].concat(b.cc || []).map(String).slice(0, LIM.rcpt);
  let atts = []; try { atts = cleanAtts(b.attachments); } catch (e) { return ERR(e.message); }
  if (b.id) {
    const own = await env.DB.prepare("SELECT id,mid,thread FROM msgs WHERE id=? AND uid=? AND folder='drafts'").bind(+b.id, me.id).first();
    if (own) {
      await env.DB.prepare("UPDATE msgs SET to_j=?,cc_j=?,subject=?,body=?,snippet=?,ts=?,natt=? WHERE id=?").bind(JSON.stringify(to), JSON.stringify(cc), subject, text, snip(text), now(), atts.length, own.id).run();
      await env.DB.prepare("DELETE FROM atts WHERE msg=?").bind(own.id).run();
      for (const a of atts) await env.DB.prepare("INSERT INTO atts(msg,uid,name,mime,size,data) VALUES(?,?,?,?,?,?)").bind(own.id, me.id, a.name, a.mime, a.size, a.data).run();
      return J({ id: own.id });
    }
  }
  const mid = rnd(12) + "@" + dom(env);
  let thread = null;
  if (b.replyTo) { const p = await env.DB.prepare("SELECT thread FROM msgs WHERE uid=? AND mid=?").bind(me.id, String(b.replyTo)).first(); if (p) thread = p.thread; }
  const id = await store(env, { uid: me.id, folder: "drafts", from_h: me.handle, from_n: me.name, to, cc, subject, body: text, mid, thread, atts, unread: 0 });
  return J({ id });
}
const COLS = "m.id,m.thread,m.folder,m.from_h,m.from_n,m.to_j,m.subject,m.snippet,m.ts,m.starred,m.unread,m.mid,m.natt";
const rowOut = (r) => ({ id: r.id, thread: r.thread, folder: r.folder, from: r.from_h, fromName: r.from_n, to: safe(r.to_j), subject: r.subject, snippet: r.snippet, ts: r.ts, starred: !!r.starred, unread: !!r.unread, mid: r.mid, attachments: r.natt, count: r.cnt, threadUnread: r.unr ? true : false });
const safe = (s) => { try { return JSON.parse(s); } catch { return []; } };
async function list(env, me, url) {
  const folder = url.searchParams.get("folder") || "inbox", q = (url.searchParams.get("q") || "").trim().slice(0, 80);
  const before = +url.searchParams.get("before") || 0, limit = Math.min(+url.searchParams.get("limit") || 40, 80);
  let where = "m.uid=?", args = [me.id], group = true;
  if (q) { where += " AND m.folder NOT IN ('trash','spam') AND (m.subject LIKE ? ESCAPE '\\' OR m.body LIKE ? ESCAPE '\\' OR m.from_h LIKE ? ESCAPE '\\' OR m.from_n LIKE ? ESCAPE '\\')"; const l = "%" + q.replace(/[\\%_]/g, "\\$&") + "%"; args.push(l, l, l, l); }
  else if (folder === "all") where += " AND m.folder IN ('inbox','sent','archive')";
  else if (folder === "starred") where += " AND m.starred=1 AND m.folder<>'trash'";
  else if (FOLDERS.includes(folder)) { where += " AND m.folder=?"; args.push(folder); if (folder === "drafts") group = false; }
  else return ERR("مجلد غير معروف");
  if (before) { where += " AND m.ts<?"; args.push(before); }
  const sql = group
    ? `SELECT ${COLS},(SELECT COUNT(*) FROM msgs x WHERE x.uid=m.uid AND x.thread=m.thread AND x.folder=m.folder) cnt,(SELECT MAX(x.unread) FROM msgs x WHERE x.uid=m.uid AND x.thread=m.thread AND x.folder=m.folder) unr FROM msgs m WHERE ${where} AND m.ts=(SELECT MAX(x.ts) FROM msgs x WHERE x.uid=m.uid AND x.thread=m.thread AND x.folder=m.folder) GROUP BY m.thread,m.folder ORDER BY m.ts DESC LIMIT ?`
    : `SELECT ${COLS},1 cnt,m.unread unr FROM msgs m WHERE ${where} ORDER BY m.ts DESC LIMIT ?`;
  args.push(limit);
  const r = await env.DB.prepare(sql).bind(...args).all();
  return J({ items: r.results.map(rowOut) });
}
async function thread(env, me, tid, url) {
  const r = await env.DB.prepare("SELECT * FROM msgs WHERE uid=? AND thread=? AND folder<>'trash' ORDER BY ts ASC LIMIT 100").bind(me.id, tid).all();
  if (!r.results.length) return ERR("غير موجود", 404);
  const out = [];
  for (const m of r.results) {
    const a = m.natt ? (await env.DB.prepare("SELECT id,name,mime,size FROM atts WHERE msg=?").bind(m.id).all()).results : [];
    out.push({ id: m.id, folder: m.folder, from: m.from_h, fromName: m.from_n, to: safe(m.to_j), cc: safe(m.cc_j), subject: m.subject, body: m.body, ts: m.ts, starred: !!m.starred, unread: !!m.unread, mid: m.mid, atts: a });
  }
  if (url.searchParams.get("read") !== "0") await env.DB.prepare("UPDATE msgs SET unread=0 WHERE uid=? AND thread=? AND unread=1").bind(me.id, tid).run();
  return J({ messages: out });
}
async function mod(env, me, req) {
  const b = await body(req), act = String(b.action || "");
  const ids = [].concat(b.ids || []).map(Number).filter(Number.isFinite).slice(0, 100);
  const threads = [].concat(b.threads || []).map(String).filter((t) => /^[0-9a-z@._-]{6,80}$/.test(t)).slice(0, 100);
  if (!ids.length && !threads.length) return ERR("لا عناصر");
  /* الهدف: رسائل بعينها، أو كل رسائل محادثة داخل مجلد (أو كل المجلدات العادية إن كان المجلد افتراضياً مثل starred/all) */
  const folder = String(b.folder || "");
  let sel = "uid=? AND (0", args = [me.id];
  if (ids.length) { sel += ` OR id IN (${ids.map(() => "?").join(",")})`; args.push(...ids); }
  if (threads.length) {
    const tm = threads.map(() => "?").join(",");
    if (FOLDERS.includes(folder)) { sel += ` OR (thread IN (${tm}) AND folder=?)`; args.push(...threads, folder); }
    else sel += ` OR (thread IN (${tm}) AND folder IN ('inbox','sent','archive'))`, args.push(...threads);
  }
  sel += ")";
  const sets = { star: "starred=1", unstar: "starred=0", read: "unread=0", unread: "unread=1", trash: "folder='trash'", archive: "folder='archive'", spam: "folder='spam'", inbox: "folder='inbox'" };
  if (act === "delete") {
    await env.DB.prepare(`DELETE FROM atts WHERE uid=? AND msg IN (SELECT id FROM msgs WHERE ${sel} AND folder IN ('trash','drafts','spam'))`).bind(me.id, ...args).run();
    await env.DB.prepare(`DELETE FROM msgs WHERE ${sel} AND folder IN ('trash','drafts','spam')`).bind(...args).run();
  } else if (sets[act]) {
    const extra = (act === "trash" || act === "archive" || act === "spam") ? ",unread=0" : "";
    await env.DB.prepare(`UPDATE msgs SET ${sets[act]}${extra} WHERE ${sel}`).bind(...args).run();
  } else return ERR("إجراء غير معروف");
  return J({ ok: true });
}
async function counts(env, me) {
  const r = await env.DB.prepare("SELECT folder,SUM(unread) u,COUNT(*) n FROM msgs WHERE uid=? GROUP BY folder").bind(me.id).all();
  const o = { unread: {}, total: {} };
  r.results.forEach((x) => { o.unread[x.folder] = x.u || 0; o.total[x.folder] = x.n; });
  return J(o);
}
async function attachment(env, me, id) {
  const a = await env.DB.prepare("SELECT name,mime,data FROM atts WHERE id=? AND uid=?").bind(id, me.id).first();
  if (!a) return ERR("غير موجود", 404);
  const bin = Uint8Array.from(atob(a.data), (c) => c.charCodeAt(0));
  return new Response(bin, { headers: { "content-type": "application/octet-stream", "content-disposition": 'attachment; filename="' + a.name.replace(/[^\w.\- ]/g, "_") + '"', "x-mime": a.mime, "access-control-allow-origin": "*", "cache-control": "private, max-age=3600" } });
}
async function lookup(env, me, url) {   // اقتراح عناوين أثناء الكتابة
  const q = (url.searchParams.get("q") || "").toLowerCase().replace(/[^a-z0-9._-]/g, "").slice(0, 30);
  if (q.length < 2) return J({ items: [] });
  const r = await env.DB.prepare("SELECT handle,name FROM users WHERE handle LIKE ? LIMIT 8").bind(q + "%").all();
  return J({ items: r.results.map((u) => ({ address: addr(env, u.handle), name: u.name })) });
}
async function logout(env, req) {
  const t = (req.headers.get("authorization") || "").slice(7);
  await env.DB.prepare("DELETE FROM sessions WHERE th=?").bind(await sha("t:" + t)).run();
  return J({ ok: true });
}
async function deleteAccount(env, me, req) {
  const b = await body(req), u = await env.DB.prepare("SELECT salt,pw FROM users WHERE id=?").bind(me.id).first();
  if (!u || (await sha(u.salt + String(b.auth || ""))) !== u.pw) return ERR("كلمة المرور غير صحيحة", 401);
  for (const t of ["atts", "msgs", "sessions"]) await env.DB.prepare(`DELETE FROM ${t} WHERE uid=?`).bind(me.id).run();
  await env.DB.prepare("DELETE FROM users WHERE id=?").bind(me.id).run();
  return J({ ok: true });
}

async function handle(req, env) {
  const url = new URL(req.url), p = url.pathname.replace(/\/+$/, "") || "/";
  if (req.method === "OPTIONS") return new Response(null, { status: 204, headers: { "access-control-allow-origin": "*", "access-control-allow-headers": "authorization,content-type", "access-control-allow-methods": "GET,POST" } });
  if (p === "/" ) return J({ service: "rimail-api", domain: dom(env), ok: true });
  await ensure(env);
  if (p === "/api/register" && req.method === "POST") return register(env, req);
  if (p === "/api/login" && req.method === "POST") return login(env, req);
  if (!p.startsWith("/api/")) return ERR("غير موجود", 404);
  const me = await authUser(env, req);
  if (!me) return ERR("سجّل الدخول", 401);
  let m;
  if (p === "/api/me") return J({ handle: me.handle, name: me.name, address: addr(env, me.handle) });
  if (p === "/api/list") return list(env, me, url);
  if (p === "/api/counts") return counts(env, me);
  if (p === "/api/lookup") return lookup(env, me, url);
  if (p === "/api/send" && req.method === "POST") return send(env, me, req);
  if (p === "/api/draft" && req.method === "POST") return draft(env, me, req);
  if (p === "/api/mod" && req.method === "POST") return mod(env, me, req);
  if (p === "/api/logout" && req.method === "POST") return logout(env, req);
  if (p === "/api/delete-account" && req.method === "POST") return deleteAccount(env, me, req);
  if ((m = p.match(/^\/api\/thread\/([0-9a-z@._-]{6,80})$/))) return thread(env, me, m[1], url);
  if ((m = p.match(/^\/api\/att\/(\d+)$/))) return attachment(env, me, +m[1]);
  return ERR("غير موجود", 404);
}
export default { fetch: (req, env) => handle(req, env).catch((e) => ERR("خطأ في الخادم", 500)) };
