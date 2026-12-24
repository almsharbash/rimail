import fs from 'node:fs';
import { DatabaseSync } from 'node:sqlite';
const src = fs.readFileSync(new URL('./rimail-api.js', import.meta.url),'utf8') + '\nexport {handle};\n';
const M = await import('data:text/javascript;base64,' + Buffer.from(src).toString('base64'));
const res=[];const ok=(n,c,d)=>res.push((c?'PASS ':'FAIL ')+n+(d?' — '+d:''));
class St{constructor(d,q){this.d=d;this.q=q;this.a=[]}bind(...a){this.a=a;return this}
 async run(){const r=this.d.prepare(this.q).run(...this.a);return {meta:{changes:Number(r.changes),last_row_id:Number(r.lastInsertRowid)}}}
 async first(){return this.d.prepare(this.q).get(...this.a)||null}
 async all(){return {results:this.d.prepare(this.q).all(...this.a)}}}
const sq=new DatabaseSync(':memory:');const env={DB:{prepare:q=>new St(sq,q)}};
const call=async(m,p,b,t)=>{const r=await M.handle(new Request('https://x'+p,{method:m,headers:{...(t?{authorization:'Bearer '+t}:{}),'cf-connecting-ip':'1.1.1.1'},body:b?JSON.stringify(b):undefined}),env);
 const ct=r.headers.get('content-type')||'';return {s:r.status,j:ct.includes('json')?await r.json():await r.arrayBuffer()}};
const A='a'.repeat(64),B='b'.repeat(64);
let r=await call('POST','/api/register',{handle:'yasser',name:'ياسر',auth:A});ok('تسجيل مستخدم',r.s===200&&r.j.address==='yasser@rimail',JSON.stringify(r.j).slice(0,80));const ta=r.j.token;
r=await call('POST','/api/register',{handle:'sara',name:'سارة',auth:B});const tb=r.j.token;
ok('اسم مكرر يُرفض',(await call('POST','/api/register',{handle:'yasser',name:'x',auth:A})).s===409);
ok('اسم محجوز يُرفض',(await call('POST','/api/register',{handle:'admin',name:'x',auth:A})).s===409);
ok('اسم غير صالح يُرفض',(await call('POST','/api/register',{handle:'Ya',name:'x',auth:A})).s===400);
ok('دخول صحيح',(await call('POST','/api/login',{handle:'yasser@rimail',auth:A})).s===200);
ok('كلمة مرور خاطئة 401',(await call('POST','/api/login',{handle:'yasser',auth:B})).s===401);
ok('بدون توكن 401',(await call('GET','/api/list?folder=inbox')).s===401);
r=await call('GET','/api/list?folder=inbox',null,ta);ok('رسالة الترحيب في الوارد',r.j.items.length===1&&r.j.items[0].unread);
r=await call('POST','/api/send',{to:['sara'],subject:'مرحبا',body:'كيف حالك يا سارة؟'},ta);ok('إرسال',r.s===200,JSON.stringify(r.j));const mid=r.j.mid;
r=await call('GET','/api/list?folder=inbox',null,tb);const it=r.j.items.find(x=>x.subject==='مرحبا');
ok('وصلت إلى سارة غير مقروءة',it&&it.unread&&it.fromName==='ياسر');
r=await call('GET','/api/list?folder=sent',null,ta);ok('نسخة في المرسل',r.j.items.some(x=>x.subject==='مرحبا'&&!x.unread));
ok('مستلم غير موجود 404',(await call('POST','/api/send',{to:['nobody'],subject:'s',body:'b'},ta)).s===404);
ok('عنوان خارجي 501 برسالة واضحة',(await call('POST','/api/send',{to:['a@gmail.com'],subject:'s',body:'b'},ta)).s===501);
// رد
r=await call('POST','/api/send',{to:['yasser'],subject:'Re: مرحبا',body:'بخير',replyTo:it.mid},tb);ok('رد',r.s===200);
r=await call('GET','/api/list?folder=inbox',null,ta);const th=r.j.items.find(x=>x.subject==='Re: مرحبا');
r=await call('GET','/api/list?folder=inbox',null,tb);
r=await call('GET','/api/thread/'+it.thread,null,tb);ok('المحادثة تجمع الرسالتين',r.s===200&&r.j.messages.length===2,String(r.j.messages&&r.j.messages.length));
r=await call('GET','/api/list?folder=inbox',null,tb);ok('بعد القراءة لا غير مقروء',!r.j.items.find(x=>x.subject==='مرحبا').threadUnread);
// نجمة/أرشيف/حذف
r=await call('POST','/api/mod',{ids:[it.id],action:'star'},tb);r=await call('GET','/api/list?folder=starred',null,tb);ok('نجمة',r.j.items.length>=1);
await call('POST','/api/mod',{ids:[it.id],action:'trash'},tb);r=await call('GET','/api/list?folder=trash',null,tb);ok('سلة المهملات',r.j.items.some(x=>x.id===it.id));
await call('POST','/api/mod',{ids:[it.id],action:'delete'},tb);r=await call('GET','/api/list?folder=trash',null,tb);ok('حذف نهائي من السلة',!r.j.items.some(x=>x.id===it.id));
// حذف نهائي لا يعمل على الوارد
const inboxId=(await call('GET','/api/list?folder=inbox',null,ta)).j.items[0].id;await call('POST','/api/mod',{ids:[inboxId],action:'delete'},ta);
ok('الحذف النهائي لا يمس الوارد',(await call('GET','/api/list?folder=inbox',null,ta)).j.items.some(x=>x.id===inboxId));
// عزل المستخدمين
ok('مستخدم لا يعدّل رسائل غيره',(await call('POST','/api/mod',{ids:[inboxId],action:'trash'},tb)).s===200&&(await call('GET','/api/list?folder=inbox',null,ta)).j.items.some(x=>x.id===inboxId));
// مرفق
r=await call('POST','/api/send',{to:['sara'],subject:'ملف',body:'x',attachments:[{name:'a.txt',mime:'text/plain',data:Buffer.from('hello').toString('base64')}]},ta);ok('إرسال مع مرفق',r.s===200);
r=await call('GET','/api/list?folder=inbox&q='+encodeURIComponent('ملف'),null,tb);ok('بحث',r.j.items.length===1&&r.j.items[0].attachments===1);
r=await call('GET','/api/thread/'+r.j.items[0].thread,null,tb);const aid=r.j.messages[0].atts[0].id;
r=await call('GET','/api/att/'+aid,null,tb);ok('تنزيل المرفق',r.s===200&&Buffer.from(r.j).toString()==='hello');
ok('مستخدم آخر لا ينزّل مرفقاً ليس له',(await call('GET','/api/att/'+aid,null,(await call('POST','/api/register',{handle:'omar',name:'عمر',auth:A})).j.token)).s===404);
// مسودة
r=await call('POST','/api/draft',{to:['sara'],subject:'مسودة',body:'نص'},ta);const did=r.j.id;r=await call('POST','/api/draft',{id:did,to:['sara'],subject:'مسودة2',body:'نص2'},ta);
r=await call('GET','/api/list?folder=drafts',null,ta);ok('حفظ وتعديل مسودة',r.j.items.length===1&&r.j.items[0].subject==='مسودة2');
await call('POST','/api/send',{to:['sara'],subject:'مسودة2',body:'نص2',draftId:did},ta);r=await call('GET','/api/list?folder=drafts',null,ta);ok('إرسال المسودة يحذفها',r.j.items.length===0);
r=await call('GET','/api/counts',null,tb);ok('عدّاد غير المقروء',r.j.unread.inbox>=1);
r=await call('GET','/api/lookup?q=sa',null,ta);ok('اقتراح عناوين',r.j.items[0]&&r.j.items[0].address==='sara@rimail');
// حماية SQL في البحث
r=await call('GET','/api/list?folder=inbox&q='+encodeURIComponent("%' OR 1=1 --"),null,ta);ok('البحث آمن من الحقن',r.s===200&&r.j.items.length===0);
// قفل المحاولات
for(let i=0;i<8;i++)await call('POST','/api/login',{handle:'sara',auth:A});
ok('قفل بعد محاولات فاشلة 429',(await call('POST','/api/login',{handle:'sara',auth:B})).s===429);
r=await call('POST','/api/logout',null,ta);ok('تسجيل الخروج يبطل التوكن',(await call('GET','/api/me',null,ta)).s===401);
// إجراءات على مستوى المحادثة
{const l=(await call('GET','/api/list?folder=inbox',null,tb)).j.items;const th=l.find(x=>x.subject==='Re: مرحبا'||x.subject==='ملف')||l[0];
 await call('POST','/api/mod',{threads:[th.thread],folder:'inbox',action:'archive'},tb);
 const arc=(await call('GET','/api/list?folder=archive',null,tb)).j.items;ok('أرشفة محادثة كاملة بالخيط',arc.some(x=>x.thread===th.thread));
 await call('POST','/api/mod',{threads:[th.thread],folder:'all',action:'trash'},tb);
 ok('حذف من "كل البريد" بالخيط',(await call('GET','/api/list?folder=trash',null,tb)).j.items.some(x=>x.thread===th.thread));}
console.log(res.join('\n'));
