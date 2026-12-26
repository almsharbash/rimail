package com.rimail.app

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import android.provider.OpenableColumns
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GoogleSetup(val idToken: String, val email: String, val given: String, val family: String, val suggestions: List<String>)

sealed class Screen {
    object Mail : Screen()
    data class ThreadView(val tid: String, val subject: String) : Screen()
    object Compose : Screen()
    object Settings : Screen()
    object Profile : Screen()
    object Contacts : Screen()
    object Admin : Screen()
}

/** عملية يمكن التراجع عنها (تظهر في شريط أسفل الشاشة) */
class UndoOp(val text: String, val run: () -> Unit)

private val REMOVING = setOf("trash", "archive", "spam", "inbox", "delete")

class Draft {
    var id: Long? = null
    var replyTo: String? = null
    var to by mutableStateOf("")
    var cc by mutableStateOf("")
    var subject by mutableStateOf("")
    var body by mutableStateOf("")
    var showCc by mutableStateOf(false)
    val atts = mutableStateListOf<OutAtt>()
    fun isBlank() = to.isBlank() && cc.isBlank() && subject.isBlank() && body.isBlank() && atts.isEmpty()
}

private val SPLIT = Regex("[,;،\\s]+")
fun splitAddrs(s: String): List<String> = s.split(SPLIT).map { it.trim() }.filter { it.isNotEmpty() }

class MailVm(app: Application) : AndroidViewModel(app) {
    val store = Store(app)

    var session by mutableStateOf(store.session())
    var screen by mutableStateOf<Screen>(Screen.Mail)
    var folder by mutableStateOf("inbox")
    var query by mutableStateOf("")
    val items = mutableStateListOf<MailItem>()
    var refreshing by mutableStateOf(false)
    var offline by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)
    var unread by mutableStateOf<Map<String, Int>>(emptyMap())
    var totals by mutableStateOf<Map<String, Int>>(emptyMap())

    var profile by mutableStateOf<Profile?>(null)
    val labels = mutableStateListOf<Label>()
    val selected = mutableStateListOf<String>()
    var threadLabels by mutableStateOf<List<Long>>(emptyList())
    val contacts = mutableStateListOf<Contact>()
    val suggested = mutableStateListOf<Contact>()
    val filters = mutableStateListOf<Filter>()
    var linkPrompt by mutableStateOf<String?>(null)
    var undo by mutableStateOf<UndoOp?>(null)

    var accounts by mutableStateOf(store.accounts())
    var addingAccount by mutableStateOf(false)
    var locked by mutableStateOf(store.hasPin())
    var pinOn by mutableStateOf(store.hasPin())
    var templates by mutableStateOf(store.templates())
    var themeMode by mutableStateOf(store.theme)
    var swipeArchive by mutableStateOf(store.swipeArchive)
    var notifyOn by mutableStateOf(store.notifyOn)

    val avatars = mutableStateMapOf<String, ImageBitmap>()
    private val avatarTried = HashMap<String, Long>()
    private var sendJob: Job? = null

    var thread by mutableStateOf<List<Msg>>(emptyList())
    var threadLoading by mutableStateOf(false)

    var draft by mutableStateOf(Draft())
    var sending by mutableStateOf(false)
    var suggestions by mutableStateOf<List<String>>(emptyList())

    var authBusy by mutableStateOf(false)
    var authError by mutableStateOf<String?>(null)
    var authSuggestions by mutableStateOf<List<String>>(emptyList())
    var serverDomain by mutableStateOf("rimail.app")
    var googleSetup by mutableStateOf<GoogleSetup?>(null)

    var pendingAtt: Att? = null
    var attMenu by mutableStateOf<Att?>(null)

    // ---------- الإدارة ----------
    var isAdmin by mutableStateOf(false)
    var adminStats by mutableStateOf<JSONObject?>(null)
    var adminReports by mutableStateOf<List<JSONObject>>(emptyList())
    var adminUsers by mutableStateOf<List<JSONObject>>(emptyList())
    private var endReached = false
    private var loadingMore = false

    init {
        loadServerInfo()
        if (session != null) bootstrap()
    }

    private fun bootstrap() {
        selectFolder("inbox")
        loadLabels()
        loadProfile()
        loadContacts()
        loadFilters()
        registerDevice()
    }

    private fun domainOf(): String = session?.address?.substringAfter('@', "rimail") ?: "rimail"
    fun fullAddr(handle: String): String = if (handle.contains('@')) handle else "$handle@${domainOf()}"

    // ---------- الدخول ----------
    private fun authBase(): String = store.base.ifBlank { DEFAULT_BASE }

    fun loadServerInfo() {
        viewModelScope.launch {
            try {
                val r = Api.call(authBase(), "GET", "/", null, null)
                val d = r.optString("domain", "")
                if (d.contains('.')) serverDomain = d
            } catch (e: ApiException) { }
        }
    }

    private fun finishAuth(r: JSONObject, base: String) {
        val s = Session(base, r.getString("token"), r.optString("handle"), r.optString("name"), r.optString("address"))
        store.save(s)
        accounts = store.accounts()
        addingAccount = false
        googleSetup = null
        authSuggestions = emptyList()
        resetUi()
        session = s
        bootstrap()
    }

    private fun cleanId(s: String) = s.trim().lowercase().substringBefore('@')

    private fun runAuth(block: suspend () -> Unit) {
        authBusy = true; authError = null; authSuggestions = emptyList()
        viewModelScope.launch {
            try {
                block()
            } catch (e: ApiException) {
                authError = e.message
                authSuggestions = (e.data?.optJSONArray("suggestions")).strings()
            } catch (e: Exception) {
                authError = "حدث خطأ غير متوقع"
            } finally {
                authBusy = false
            }
        }
    }

    fun login(id: String, password: String) {
        val h = cleanId(id)
        if (h.length < 3) { authError = "اكتب اسم المستخدم أو بريدك في Rimail"; return }
        if (password.isEmpty()) { authError = "اكتب كلمة المرور"; return }
        runAuth {
            val b = authBase()
            val r = Api.call(b, "POST", "/api/login", JSONObject().put("handle", h).put("auth", Api.authHash(h, password)))
            finishAuth(r, b)
        }
    }

    fun register(first: String, last: String, handle: String, password: String, confirm: String, recovery: String) {
        val h = cleanId(handle)
        if (first.trim().length < 2 || last.trim().length < 2) { authError = "اكتب الاسم الأول واسم العائلة"; return }
        if (h.length < 3) { authError = "اسم المستخدم 3 أحرف على الأقل"; return }
        if (password.length < 8) { authError = "كلمة المرور 8 أحرف على الأقل"; return }
        if (password != confirm) { authError = "كلمتا المرور غير متطابقتين"; return }
        runAuth {
            val b = authBase()
            val body = JSONObject().put("first", first.trim()).put("last", last.trim()).put("handle", h).put("auth", Api.authHash(h, password))
            if (recovery.isNotBlank()) body.put("recovery", recovery.trim())
            finishAuth(Api.call(b, "POST", "/api/register", body), b)
        }
    }

    /** يُستدعى بعد أن يمنحنا Google رمز هوية: purpose 0 دخول/تسجيل، 2 ربط حساب قائم */
    fun onGoogleToken(token: String, purpose: Int, newPassword: String = "") {
        val s = session
        when (purpose) {
            0 -> runAuth {
                val b = authBase()
                val r = Api.call(b, "POST", "/api/google", JSONObject().put("idToken", token))
                if (r.optBoolean("needSetup")) {
                    googleSetup = GoogleSetup(token, r.optString("email"), r.optString("given"), r.optString("family"), r.optJSONArray("suggestions").strings())
                } else finishAuth(r, b)
            }
            2 -> if (s != null) viewModelScope.launch {
                try {
                    val r = Api.call(s.base, "POST", "/api/google/link", JSONObject().put("idToken", token), s.token)
                    message = "رُبط حساب Google: " + r.optString("email")
                    loadProfile()
                } catch (e: ApiException) { message = e.message }
            }
        }
    }

    fun googleFinish(handle: String, first: String, last: String) {
        val g = googleSetup ?: return
        val h = cleanId(handle)
        if (h.length < 3) { authError = "اسم المستخدم 3 أحرف على الأقل"; return }
        runAuth {
            val b = authBase()
            val body = JSONObject().put("idToken", g.idToken).put("handle", h).put("first", first.trim()).put("last", last.trim())
            finishAuth(Api.call(b, "POST", "/api/google", body), b)
        }
    }

    /** استعادة كلمة المرور: الاسم المستعمل في التشفير يُشتق من اسم المستخدم، لذا نسأل عنه أولاً */
    fun googleReset(token: String, handle: String, newPassword: String) {
        val h = cleanId(handle)
        runAuth {
            val b = authBase()
            val r = Api.call(b, "POST", "/api/google/reset", JSONObject().put("idToken", token).put("handle", h).put("next", Api.authHash(h, newPassword)))
            finishAuth(r, b)
        }
    }

    fun validateReset(handle: String, p1: String, p2: String): Boolean {
        if (cleanId(handle).length < 3) { authError = "اكتب اسم المستخدم"; return false }
        if (p1.length < 8) { authError = "كلمة المرور الجديدة 8 أحرف على الأقل"; return false }
        if (p1 != p2) { authError = "كلمتا المرور غير متطابقتين"; return false }
        authError = null
        return true
    }

    fun unlinkGoogle() {
        post("/api/google/unlink", JSONObject()) { message = "أُلغي ربط Google"; loadProfile() }
    }

    fun logout() {
        val s = session
        if (s != null) {
            val tk = store.fcmToken
            viewModelScope.launch {
                try {
                    if (tk.isNotEmpty()) Api.call(s.base, "POST", "/api/device/delete", JSONObject().put("token", tk), s.token)
                    Api.call(s.base, "POST", "/api/logout", null, s.token)
                } catch (e: Exception) { }
            }
        }
        localLogout()
    }

    private fun resetUi() {
        items.clear(); labels.clear(); selected.clear(); avatars.clear(); avatarTried.clear()
        contacts.clear(); suggested.clear(); filters.clear()
        profile = null; unread = emptyMap(); totals = emptyMap()
        isAdmin = false; adminStats = null; adminReports = emptyList(); adminUsers = emptyList()
        screen = Screen.Mail
        folder = "inbox"
        query = ""
    }

    /** يخرج من الحساب الحالي؛ إن بقي حساب آخر على الجهاز ننتقل إليه */
    private fun localLogout() {
        val cur = session
        if (cur != null) store.removeAccount(cur.handle)
        val rest = store.accounts().filter { it.handle != cur?.handle }
        accounts = rest
        resetUi()
        if (rest.isNotEmpty()) {
            store.activate(rest.first())
            session = rest.first()
            bootstrap()
        } else {
            store.clearActive()
            session = null
            store.clearPin()
            locked = false
            try { WorkManager.getInstance(getApplication<Application>()).cancelUniqueWork("rimail-sync") } catch (e: Exception) { }
        }
    }

    fun switchTo(s: Session) {
        if (s.handle == session?.handle) return
        store.activate(s)
        resetUi()
        session = s
        bootstrap()
    }

    fun startAddAccount() { authError = null; addingAccount = true }

    fun deleteAccount(password: String) {
        val s = session ?: return
        viewModelScope.launch {
            try {
                val hash = Api.authHash(s.handle, password)
                Api.call(s.base, "POST", "/api/delete-account", JSONObject().put("auth", hash), s.token)
                localLogout()
            } catch (e: ApiException) {
                message = e.message
            }
        }
    }

    // ---------- القوائم ----------
    fun selectFolder(f: String) {
        folder = f; query = ""; selected.clear()
        items.clear()
        items.addAll(store.loadList(f).distinctBy { it.id })
        screen = Screen.Mail
        endReached = false
        refresh()
    }

    fun search(q: String) {
        query = q.trim()
        items.clear()
        endReached = false
        refresh()
    }

    private fun listPath(extra: String = ""): String {
        val q = if (query.isNotBlank()) "&q=" + URLEncoder.encode(query, "UTF-8") else ""
        return "/api/list?folder=$folder$q$extra"
    }

    fun refresh() {
        val s = session ?: return
        val f = folder; val q = query
        refreshing = true
        viewModelScope.launch {
            try {
                val r = Api.call(s.base, "GET", listPath(), null, s.token)
                val arr = r.optJSONArray("items") ?: JSONArray()
                val list = (0 until arr.length()).map { parseItem(arr.getJSONObject(it)) }.distinctBy { it.id }
                if (f == folder && q == query) {
                    items.clear(); items.addAll(list)
                    offline = false
                    endReached = list.size < 40
                }
                if (q.isBlank()) store.saveList(f, list)
                loadCounts()
            } catch (e: ApiException) {
                onError(e)
            } finally {
                refreshing = false
            }
        }
    }

    fun loadMore() {
        val s = session ?: return
        if (loadingMore || endReached || items.isEmpty()) return
        loadingMore = true
        val last = items.last().ts
        viewModelScope.launch {
            try {
                val r = Api.call(s.base, "GET", listPath("&before=$last"), null, s.token)
                val arr = r.optJSONArray("items") ?: JSONArray()
                val list = (0 until arr.length()).map { parseItem(arr.getJSONObject(it)) }
                val have = items.map { it.id }.toHashSet()
                items.addAll(list.filter { it.id !in have })
                if (list.size < 40) endReached = true
            } catch (e: ApiException) {
                onError(e)
            } finally {
                loadingMore = false
            }
        }
    }

    private fun onError(e: ApiException) {
        when {
            e.code == 401 -> { message = "انتهت الجلسة، سجّل الدخول مجدداً"; localLogout() }
            e.code == 0 -> {
                offline = true
                if (items.isEmpty()) items.addAll(store.loadList(folder))
            }
            else -> message = e.message
        }
    }

    fun loadCounts() {
        val s = session ?: return
        viewModelScope.launch {
            try {
                val r = Api.call(s.base, "GET", "/api/counts", null, s.token)
                val u = r.optJSONObject("unread")
                val m = HashMap<String, Int>()
                if (u != null) for (k in u.keys()) m[k] = u.optInt(k)
                unread = m
                val t = r.optJSONObject("total")
                val tm = HashMap<String, Int>()
                if (t != null) for (k in t.keys()) tm[k] = t.optInt(k)
                totals = tm
            } catch (e: ApiException) { }
        }
    }

    // ---------- المحادثة ----------
    fun openThread(it: MailItem) {
        val s = session ?: return
        screen = Screen.ThreadView(it.thread, it.subject)
        thread = emptyList(); threadLoading = true
        val idx = items.indexOfFirst { x -> x.thread == it.thread }
        if (idx >= 0 && items[idx].unread) items[idx] = items[idx].copy(unread = false)
        viewModelScope.launch {
            try {
                val r = Api.call(s.base, "GET", "/api/thread/" + it.thread, null, s.token)
                val arr = r.optJSONArray("messages") ?: JSONArray()
                thread = (0 until arr.length()).map { i -> parseMsg(arr.getJSONObject(i)) }
                threadLabels = r.optJSONArray("labels").longs()
                loadCounts()
            } catch (e: ApiException) {
                message = e.message
                screen = Screen.Mail
            } finally {
                threadLoading = false
            }
        }
    }

    private fun post(path: String, body: JSONObject, onOk: () -> Unit = {}) {
        val s = session ?: return
        viewModelScope.launch {
            try {
                Api.call(s.base, "POST", path, body, s.token)
                onOk()
            } catch (e: ApiException) {
                message = e.message
                refresh()
            }
        }
    }

    /** إجراء على محادثات من القائمة (واحدة أو عدّة) مع إمكانية التراجع */
    private fun applyMod(threads: List<String>, rows: List<MailItem>, action: String) {
        if (threads.isEmpty()) return
        val removing = action in REMOVING
        if (removing) items.removeAll { x -> x.thread in threads }
        else for (t in threads) {
            val idx = items.indexOfFirst { x -> x.thread == t }
            if (idx >= 0) items[idx] = when (action) {
                "star" -> items[idx].copy(starred = true)
                "unstar" -> items[idx].copy(starred = false)
                "read" -> items[idx].copy(unread = false)
                "unread" -> items[idx].copy(unread = true)
                else -> items[idx]
            }
        }
        post("/api/mod", JSONObject().put("threads", JSONArray(threads)).put("folder", folder).put("action", action)) { loadCounts(); loadLabels() }
        if (!removing) return
        val text = when (action) {
            "archive" -> "تمت الأرشفة"; "trash" -> "نُقلت إلى المهملات"; "delete" -> "حُذفت نهائياً"
            "spam" -> "نُقلت إلى غير المرغوب فيها"; else -> "نُقلت إلى الوارد"
        }
        if (action == "archive" || action == "trash" || action == "spam") {
            undo = UndoOp(text) {
                for ((f, grp) in rows.groupBy { x -> x.folder }) {
                    val dest = if (f in listOf("inbox", "sent", "archive", "spam", "trash", "drafts")) f else "inbox"
                    post("/api/mod", JSONObject().put("threads", JSONArray(grp.map { x -> x.thread })).put("folder", action)
                        .put("action", "move").put("to", dest)) { refresh() }
                }
            }
        } else message = text
    }

    fun modThread(it: MailItem, action: String) = applyMod(listOf(it.thread), listOf(it), action)

    fun swipe(it: MailItem) {
        when (folder) {
            "inbox" -> modThread(it, if (swipeArchive) "archive" else "trash")
            "trash" -> modThread(it, "inbox")
            "snoozed" -> snooze(listOf(it.thread), 0L)
            "drafts", "spam", "scheduled" -> modThread(it, "delete")
            else -> modThread(it, "trash")
        }
    }

    // ---------- التحديد المتعدد ----------
    fun toggleSelect(it: MailItem) {
        if (it.thread in selected) selected.remove(it.thread) else selected.add(it.thread)
    }

    fun clearSelection() = selected.clear()

    fun bulk(action: String) {
        val ts = selected.toList()
        val rows = items.filter { x -> x.thread in ts }
        selected.clear()
        applyMod(ts, rows, action)
    }

    fun selectedItems(): List<MailItem> = items.filter { x -> x.thread in selected }

    // ---------- التأجيل ----------
    fun snooze(threads: List<String>, until: Long) {
        if (threads.isEmpty()) return
        selected.clear()
        if (folder == "inbox" || folder == "snoozed") items.removeAll { x -> x.thread in threads }
        post("/api/snooze", JSONObject().put("threads", JSONArray(threads)).put("until", until)) { loadCounts(); refresh() }
        if (until > 0) {
            undo = UndoOp("تم التأجيل") { snooze(threads, 0L) }
        } else message = "أُلغي التأجيل"
    }

    fun snoozeOpenThread(until: Long) {
        val t = (screen as? Screen.ThreadView)?.tid ?: return
        screen = Screen.Mail
        snooze(listOf(t), until)
    }

    // ---------- التصنيفات ----------
    fun loadLabels() {
        val s = session ?: return
        viewModelScope.launch {
            try {
                val r = Api.call(s.base, "GET", "/api/labels", null, s.token)
                val arr = r.optJSONArray("items") ?: JSONArray()
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    Label(o.optLong("id"), o.optString("name"), o.optString("color", "#1A73E8"), o.optInt("unread"))
                }
                labels.clear(); labels.addAll(list)
            } catch (e: ApiException) { }
        }
    }

    fun saveLabel(id: Long?, name: String, color: String, done: (Long) -> Unit = {}) {
        val s = session ?: return
        viewModelScope.launch {
            try {
                val b = JSONObject().put("name", name).put("color", color)
                if (id != null) b.put("id", id)
                val r = Api.call(s.base, "POST", "/api/label", b, s.token)
                loadLabels()
                done(r.optLong("id"))
            } catch (e: ApiException) { message = e.message }
        }
    }

    fun deleteLabel(id: Long) {
        if (folder == "label:$id") selectFolder("inbox")
        post("/api/label/delete", JSONObject().put("id", id)) { loadLabels(); refresh() }
    }

    fun applyLabels(threads: List<String>, add: List<Long>, remove: List<Long>) {
        if (threads.isEmpty() || (add.isEmpty() && remove.isEmpty())) return
        selected.clear()
        post("/api/label/apply", JSONObject().put("threads", JSONArray(threads)).put("add", JSONArray(add)).put("remove", JSONArray(remove))) {
            loadLabels(); refresh()
            if (screen is Screen.ThreadView) {
                threadLabels = (threadLabels + add).filter { x -> x !in remove }.distinct()
            }
        }
        message = "تم تحديث التصنيفات"
    }

    fun labelTitle(f: String): String? =
        if (f.startsWith("label:")) labels.firstOrNull { x -> "label:" + x.id == f }?.name else null

    /** إجراء على المحادثة المفتوحة */
    fun threadAct(action: String) {
        val msgs = thread
        if (msgs.isEmpty()) return
        val ids = JSONArray(); msgs.forEach { ids.put(it.id) }
        when (action) {
            "star", "unstar" -> {
                val on = action == "star"
                thread = msgs.map { it.copy(starred = on) }
                post("/api/mod", JSONObject().put("ids", ids).put("action", action))
            }
            "unread" -> {
                post("/api/mod", JSONObject().put("ids", JSONArray().put(msgs.last().id)).put("action", "unread")) { loadCounts(); refresh() }
                screen = Screen.Mail
            }
            else -> {
                post("/api/mod", JSONObject().put("ids", ids).put("action", action)) { loadCounts(); refresh() }
                val t = (screen as? Screen.ThreadView)?.tid
                if (t != null) items.removeAll { it.thread == t }
                message = if (action == "archive") "تمت الأرشفة" else if (action == "spam") "نُقلت إلى غير المرغوب" else "نُقلت إلى المهملات"
                screen = Screen.Mail
            }
        }
    }

    fun blockSender(handle: String) {
        post("/api/block", JSONObject().put("handle", handle)) { loadProfile() }
        threadAct("spam")
        message = "تم حظر المرسل"
    }

    fun toggleStar(it: MailItem) = modThread(it, if (it.starred) "unstar" else "star")

    // ---------- الإنشاء ----------
    private fun sigText(): String {
        val sg = profile?.signature ?: ""
        return if (sg.isBlank()) "" else "\n\n-- \n$sg"
    }

    fun newCompose() { draft = Draft().also { it.body = sigText() }; suggestions = emptyList(); screen = Screen.Compose }

    private fun quoteOf(m: Msg): String {
        val fmt = SimpleDateFormat("d MMM yyyy HH:mm", Locale("ar"))
        val who = (if (m.fromName.isNotBlank()) m.fromName + " " else "") + "<" + fullAddr(m.from) + ">"
        val q = m.body.lines().joinToString("\n") { "> $it" }
        return "\n\n—— في ${fmt.format(Date(m.ts * 1000))}، $who كتب:\n$q"
    }

    fun reply(m: Msg, all: Boolean) {
        val me = session?.handle ?: ""
        val d = Draft()
        d.replyTo = m.mid
        d.to = if (m.from == me) m.to.joinToString(", ") else fullAddr(m.from)
        if (all) {
            val mine = fullAddr(me)
            val others = (m.to + m.cc).filter { it != mine && it != d.to }
            if (others.isNotEmpty()) { d.cc = others.joinToString(", "); d.showCc = true }
        }
        d.subject = if (m.subject.startsWith("رد:") || m.subject.startsWith("Re:")) m.subject else "رد: " + m.subject
        d.body = sigText() + quoteOf(m)
        draft = d; suggestions = emptyList(); screen = Screen.Compose
    }

    fun quickReply(m: Msg, text: String) {
        reply(m, false)
        draft.body = text + draft.body
    }

    fun forward(m: Msg) {
        val d = Draft()
        d.subject = if (m.subject.startsWith("إعادة توجيه:") || m.subject.startsWith("Fwd:")) m.subject else "إعادة توجيه: " + m.subject
        d.body = sigText() + quoteOf(m)
        draft = d; suggestions = emptyList(); screen = Screen.Compose
    }

    fun editDraft(it: MailItem) {
        val s = session ?: return
        viewModelScope.launch {
            try {
                val r = Api.call(s.base, "GET", "/api/thread/" + it.thread + "?read=0", null, s.token)
                val arr = r.optJSONArray("messages") ?: return@launch
                val m = (0 until arr.length()).map { i -> parseMsg(arr.getJSONObject(i)) }.firstOrNull { x -> x.id == it.id } ?: return@launch
                val d = Draft()
                d.id = m.id
                d.to = m.to.joinToString(", "); d.cc = m.cc.joinToString(", "); d.showCc = m.cc.isNotEmpty()
                d.subject = m.subject; d.body = m.body
                draft = d; suggestions = emptyList(); screen = Screen.Compose
            } catch (e: ApiException) { message = e.message }
        }
    }

    fun addAttachment(uri: Uri) {
        val cr = getApplication<Application>().contentResolver
        try {
            val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: return
            if (bytes.size > 700_000) { message = "المرفق أكبر من 700KB"; return }
            if (draft.atts.size >= 3) { message = "الحد الأقصى 3 مرفقات"; return }
            var name = "file"
            cr.query(uri, null, null, null, null)?.use { c ->
                val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (i >= 0 && c.moveToFirst()) name = c.getString(i) ?: "file"
            }
            val mime = cr.getType(uri) ?: "application/octet-stream"
            draft.atts.add(OutAtt(name, mime, bytes.size.toLong(), Base64.encodeToString(bytes, Base64.NO_WRAP)))
        } catch (e: Exception) {
            message = "تعذّر قراءة الملف"
        }
    }

    fun suggest(text: String) {
        val s = session ?: return
        val last = splitAddrs(text.substringAfterLast(',').substringAfterLast('،')).lastOrNull() ?: ""
        if (last.length < 2 || last.contains('@')) { suggestions = emptyList(); return }
        viewModelScope.launch {
            try {
                val r = Api.call(s.base, "GET", "/api/lookup?q=" + URLEncoder.encode(last, "UTF-8"), null, s.token)
                val arr = r.optJSONArray("items") ?: JSONArray()
                suggestions = (0 until arr.length()).map { arr.getJSONObject(it).optString("address") }
            } catch (e: ApiException) { }
        }
    }

    fun pickSuggestion(addr: String) {
        val cur = draft.to
        val cut = maxOf(cur.lastIndexOf(','), cur.lastIndexOf('،'))
        draft.to = (if (cut >= 0) cur.substring(0, cut + 1) + " " else "") + addr + ", "
        suggestions = emptyList()
    }

    private fun draftJson(d: Draft): JSONObject {
        val atts = JSONArray()
        d.atts.forEach { atts.put(JSONObject().put("name", it.name).put("mime", it.mime).put("data", it.data)) }
        return JSONObject()
            .put("to", JSONArray(splitAddrs(d.to))).put("cc", JSONArray(splitAddrs(d.cc)))
            .put("subject", d.subject).put("body", d.body).put("attachments", atts)
            .put("replyTo", d.replyTo ?: JSONObject.NULL)
    }

    /** إرسال بعد 5 ثوانٍ يمكن التراجع خلالها؛ أو جدولة لوقت لاحق إذا حُدّد sendAt */
    fun send(sendAt: Long = 0L) {
        val s = session ?: return
        val d = draft
        if (splitAddrs(d.to).isEmpty()) { message = "أضف مستلماً واحداً على الأقل"; return }
        val body = draftJson(d)
        d.id?.let { body.put("draftId", it) }
        if (sendAt > 0) body.put("sendAt", sendAt)
        screen = Screen.Mail
        draft = Draft()
        sending = true
        lateinit var job: Job
        job = viewModelScope.launch {
            delay(5000)
            try {
                Api.call(s.base, "POST", "/api/send", body, s.token)
                undo = null
                message = if (sendAt > 0) "تمت جدولة الرسالة" else "تم الإرسال"
                if (folder == "sent" || folder == "drafts" || folder == "scheduled") refresh() else loadCounts()
            } catch (e: ApiException) {
                undo = null
                message = e.message
                draft = d
                screen = Screen.Compose
            } finally {
                sending = false
            }
        }
        sendJob = job
        undo = UndoOp(if (sendAt > 0) "جارٍ الجدولة…" else "جارٍ الإرسال…") {
            job.cancel()
            sending = false
            draft = d
            screen = Screen.Compose
        }
    }

    /** الرجوع من شاشة الإنشاء: تُحفظ مسودة إن وُجد نص */
    fun closeCompose() {
        val d = draft
        val s = session
        screen = Screen.Mail
        if (s == null || d.isBlank()) return
        val body = draftJson(d)
        d.id?.let { body.put("id", it) }
        viewModelScope.launch {
            try {
                Api.call(s.base, "POST", "/api/draft", body, s.token)
                message = "حُفظت المسودة"
                if (folder == "drafts") refresh() else loadCounts()
            } catch (e: ApiException) { message = "تعذّر حفظ المسودة" }
        }
        draft = Draft()
    }

    // ---------- الملف الشخصي ----------
    fun loadProfile() {
        val s = session ?: return
        viewModelScope.launch {
            try {
                val r = Api.call(s.base, "GET", "/api/profile", null, s.token)
                applyProfile(r)
            } catch (e: ApiException) {
                if (e.code == 401) onError(e)
            }
        }
    }

    private fun applyProfile(r: JSONObject) {
        val p = parseProfile(r)
        profile = p
        isAdmin = r.optBoolean("admin")
        val s = session
        if (s != null && p.name.isNotBlank() && p.name != s.name) {
            val ns = s.copy(name = p.name)
            store.save(ns)
            session = ns
        }
    }

    private fun profileCall(body: JSONObject, ok: String, done: () -> Unit = {}) {
        val s = session ?: return
        viewModelScope.launch {
            try {
                val r = Api.call(s.base, "POST", "/api/profile", body, s.token)
                applyProfile(r)
                message = ok
                done()
            } catch (e: ApiException) { message = e.message }
        }
    }

    fun saveProfile(name: String, about: String, signature: String, recovery: String) =
        profileCall(JSONObject().put("name", name).put("about", about).put("signature", signature).put("recovery", recovery), "تم حفظ الملف الشخصي")

    fun saveVacation(v: Vacation) =
        profileCall(JSONObject().put("vacation", JSONObject().put("on", v.on).put("subject", v.subject).put("body", v.body).put("until", v.until)),
            if (v.on) "فُعّل الرد التلقائي" else "تم حفظ الرد التلقائي")

    fun unblock(handle: String) {
        post("/api/block", JSONObject().put("handle", handle).put("on", false)) { loadProfile() }
    }

    private fun encodeAvatar(uri: Uri): String? {
        val cr = getApplication<Application>().contentResolver
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (opts.outWidth / sample > 1024 || opts.outHeight / sample > 1024) sample *= 2
        val o2 = BitmapFactory.Options().apply { inSampleSize = sample }
        val src = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o2) } ?: return null
        val side = minOf(src.width, src.height)
        val sq = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        for (px in listOf(256, 192, 128)) {
            val sc = Bitmap.createScaledBitmap(sq, px, px, true)
            for (q in listOf(85, 70, 55, 40)) {
                val bos = ByteArrayOutputStream()
                sc.compress(Bitmap.CompressFormat.JPEG, q, bos)
                val b = bos.toByteArray()
                if (b.size <= 48000) return "data:image/jpeg;base64," + Base64.encodeToString(b, Base64.NO_WRAP)
            }
        }
        return null
    }

    private fun refreshOwnAvatar() {
        val h = session?.handle ?: return
        avatars.remove(h); avatarTried.remove(h)
        requestAvatar(h)
    }

    fun setAvatar(uri: Uri) {
        viewModelScope.launch {
            val data = try { withContext(Dispatchers.Default) { encodeAvatar(uri) } } catch (e: Exception) { null }
            if (data == null) { message = "تعذّر استخدام هذه الصورة"; return@launch }
            profileCall(JSONObject().put("avatar", data), "تم تحديث الصورة") { refreshOwnAvatar() }
        }
    }

    fun removeAvatar() {
        profileCall(JSONObject().put("avatar", ""), "أُزيلت الصورة") { refreshOwnAvatar() }
    }

    fun requestAvatar(handle: String) {
        val s = session ?: return
        val h = handle.substringBefore('@').lowercase()
        if (h.length < 3 || avatars.containsKey(h)) return
        val t = avatarTried[h]
        if (t != null && System.currentTimeMillis() - t < 300_000) return
        avatarTried[h] = System.currentTimeMillis()
        viewModelScope.launch {
            val bytes = Api.getBytes(s.base, s.token, "/api/avatar/$h") ?: return@launch
            val bmp = withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) } ?: return@launch
            avatars[h] = bmp.asImageBitmap()
        }
    }

    fun changePassword(old: String, next: String, done: () -> Unit) {
        val s = session ?: return
        if (next.length < 8) { message = "كلمة المرور الجديدة 8 أحرف على الأقل"; return }
        viewModelScope.launch {
            try {
                val o = Api.authHash(s.handle, old)
                val n = Api.authHash(s.handle, next)
                Api.call(s.base, "POST", "/api/password", JSONObject().put("old", o).put("next", n), s.token)
                message = "تم تغيير كلمة المرور"
                done()
            } catch (e: ApiException) { message = e.message }
        }
    }

    // ---------- الروابط ----------
    fun openLink(raw: String) {
        val r = raw.trim()
        if (r.contains('@') && !r.startsWith("http", ignoreCase = true)) {
            val dom = r.substringAfter('@').lowercase()
            if (dom == domainOf() || dom == "rimail") composeTo(r) else message = "الإرسال إلى عناوين خارج Rimail غير مفعّل بعد"
            return
        }
        linkPrompt = if (r.startsWith("www.", ignoreCase = true)) "https://$r" else r
    }

    fun composeTo(address: String) {
        val d = Draft()
        d.to = "$address, "
        d.body = sigText()
        draft = d; suggestions = emptyList(); screen = Screen.Compose
    }

    // ---------- جهات الاتصال ----------
    fun loadContacts() {
        val s = session ?: return
        viewModelScope.launch {
            try {
                val r = Api.call(s.base, "GET", "/api/contacts", null, s.token)
                val a = r.optJSONArray("items") ?: JSONArray()
                val b = r.optJSONArray("suggested") ?: JSONArray()
                contacts.clear(); suggested.clear()
                for (i in 0 until a.length()) a.getJSONObject(i).let { o -> contacts.add(Contact(o.optString("handle"), o.optString("name"), o.optBoolean("fav"), o.optString("address"))) }
                for (i in 0 until b.length()) b.getJSONObject(i).let { o -> suggested.add(Contact(o.optString("handle"), o.optString("name"), false, o.optString("address"))) }
            } catch (e: ApiException) { }
        }
    }

    fun saveContact(handle: String, name: String, fav: Boolean, ok: String = "تم الحفظ") {
        post("/api/contact", JSONObject().put("handle", handle).put("name", name).put("fav", fav)) { message = ok; loadContacts() }
    }

    fun deleteContact(handle: String) {
        post("/api/contact", JSONObject().put("handle", handle).put("delete", true)) { loadContacts() }
    }

    // ---------- كتم المحادثة ----------
    fun muteOpenThread() {
        val t = (screen as? Screen.ThreadView)?.tid ?: return
        screen = Screen.Mail
        items.removeAll { x -> x.thread == t }
        post("/api/mute", JSONObject().put("threads", JSONArray().put(t))) { loadCounts() }
        undo = UndoOp("كُتمت المحادثة") {
            post("/api/mute", JSONObject().put("threads", JSONArray().put(t)).put("on", false)) {
                post("/api/mod", JSONObject().put("threads", JSONArray().put(t)).put("folder", "archive").put("action", "move").put("to", "inbox")) { refresh() }
            }
        }
    }

    // ---------- المرشّحات ----------
    fun loadFilters() {
        val s = session ?: return
        viewModelScope.launch {
            try {
                val r = Api.call(s.base, "GET", "/api/filters", null, s.token)
                val a = r.optJSONArray("items") ?: JSONArray()
                filters.clear()
                for (i in 0 until a.length()) a.getJSONObject(i).let { o -> filters.add(Filter(o.optLong("id"), o.optString("from"), o.optString("word"), o.optString("action"), o.optLong("label"))) }
            } catch (e: ApiException) { }
        }
    }

    fun addFilter(from: String, word: String, action: String, label: Long) {
        post("/api/filter", JSONObject().put("from", from).put("word", word).put("action", action).put("label", label)) { message = "أُضيف المرشّح"; loadFilters() }
    }

    fun deleteFilter(id: Long) {
        post("/api/filter/delete", JSONObject().put("id", id)) { loadFilters() }
    }

    // ---------- الإشعارات الفورية (اختيارية) ----------
    fun registerDevice() {
        val s = session ?: return
        val tk = store.fcmToken
        if (tk.isEmpty()) return
        viewModelScope.launch {
            try { Api.call(s.base, "POST", "/api/device", JSONObject().put("token", tk), s.token) } catch (e: ApiException) { }
        }
    }

    fun onFcmToken(tk: String) {
        if (tk.isEmpty()) return
        store.fcmToken = tk
        registerDevice()
    }

    // ---------- إفراغ المهملات ----------
    fun emptyCurrent() {
        val f = folder
        if (f != "trash" && f != "spam") return
        items.clear()
        post("/api/empty", JSONObject().put("folder", f)) { message = "تم الإفراغ"; loadCounts(); refresh() }
    }

    // ---------- القوالب ----------
    fun addTemplate(title: String, body: String) {
        if (title.isBlank() || body.isBlank()) { message = "اكتب عنواناً ونصاً"; return }
        if (templates.size >= 30) { message = "الحد الأقصى 30 قالباً"; return }
        templates = templates + (title.trim().take(40) to body.take(5000))
        store.saveTemplates(templates)
        message = "حُفظ القالب"
    }

    fun deleteTemplate(i: Int) {
        templates = templates.filterIndexed { idx, _ -> idx != i }
        store.saveTemplates(templates)
    }

    fun insertTemplate(i: Int) {
        val t = templates.getOrNull(i) ?: return
        draft.body = if (draft.body.isBlank()) t.second else draft.body.trimEnd() + "\n\n" + t.second
    }

    // ---------- قفل التطبيق ----------
    fun unlock(pin: String): Boolean {
        val ok = store.checkPin(pin)
        if (ok) locked = false
        return ok
    }

    fun enablePin(pin: String) {
        if (pin.length < 4) { message = "الرمز 4 أرقام على الأقل"; return }
        store.setPin(pin); pinOn = true
        message = "فُعّل قفل التطبيق"
    }

    fun disablePin() { store.clearPin(); pinOn = false; locked = false; message = "أُلغي قفل التطبيق" }

    fun forgotPin() {
        for (a in store.accounts()) store.removeAccount(a.handle)
        store.clearActive(); store.clearPin()
        accounts = emptyList(); resetUi()
        session = null; locked = false; pinOn = false
    }

    fun lockNow() { if (store.hasPin()) locked = true }

    // ---------- التفضيلات ----------
    fun setTheme(m: Int) { themeMode = m; store.theme = m }
    fun setSwipe(archive: Boolean) { swipeArchive = archive; store.swipeArchive = archive }
    fun setNotify(on: Boolean) { notifyOn = on; store.notifyOn = on }

    fun performUndo() {
        val u = undo ?: return
        undo = null
        u.run()
    }

    fun saveAttachment(uri: Uri) {
        val s = session ?: return
        val a = pendingAtt ?: return
        viewModelScope.launch {
            try {
                val bytes = Api.download(s.base, s.token, a.id)
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                message = "تم حفظ الملف"
            } catch (e: Exception) {
                message = "تعذّر حفظ الملف"
            }
        }
    }

    // mode: 0 = فتح، 1 = مشاركة (تظهر فيها "حفظ في Drive" وكل تطبيقات الجهاز)
    fun attExternal(a: Att, mode: Int) {
        val s = session ?: return
        val app = getApplication<Application>()
        viewModelScope.launch {
            try {
                val bytes = Api.download(s.base, s.token, a.id)
                val dir = File(app.cacheDir, "att")
                dir.mkdirs()
                dir.listFiles()?.forEach { f -> if (System.currentTimeMillis() - f.lastModified() > 3600_000L) f.delete() }
                val safe = a.name.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "file" }
                val f = File(dir, safe)
                f.writeBytes(bytes)
                val uri = FileProvider.getUriForFile(app, app.packageName + ".files", f)
                val mime = a.mime.ifBlank { "application/octet-stream" }
                val intent = if (mode == 0) {
                    Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
                } else {
                    Intent.createChooser(Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri), "مشاركة / حفظ في Drive")
                }
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                try { app.startActivity(intent) } catch (e: Exception) { message = "لا يوجد تطبيق يفتح هذا النوع من الملفات — استخدم حفظ أو مشاركة" }
            } catch (e: Exception) {
                message = "تعذّر تجهيز الملف"
            }
        }
    }

    // ---------- بلاغات وإدارة ----------
    fun report(id: Long, reason: String, block: Boolean) {
        val s = session ?: return
        viewModelScope.launch {
            try {
                Api.call(s.base, "POST", "/api/report", JSONObject().put("id", id).put("reason", reason).put("block", block), s.token)
                message = "شكراً، وصل بلاغك إلى الإدارة" + if (block) " وتم حظر المرسل" else ""
                if (block) loadProfile()
            } catch (e: ApiException) { message = e.message }
        }
    }

    private fun adminGet(path: String, onOk: (JSONObject) -> Unit) {
        val s = session ?: return
        viewModelScope.launch {
            try { onOk(Api.call(s.base, "GET", path, null, s.token)) } catch (e: ApiException) { message = e.message }
        }
    }
    private fun adminPost(path: String, body: JSONObject, onOk: (JSONObject) -> Unit) {
        val s = session ?: return
        viewModelScope.launch {
            try { onOk(Api.call(s.base, "POST", path, body, s.token)) } catch (e: ApiException) { message = e.message }
        }
    }
    private fun List<JSONObject>.toObjs(a: JSONArray?): List<JSONObject> = if (a == null) emptyList() else (0 until a.length()).map { a.getJSONObject(it) }

    fun adminLoadStats() = adminGet("/api/admin/stats") { adminStats = it }
    fun adminLoadReports(done: Boolean) = adminGet("/api/admin/reports?status=" + (if (done) "done" else "open")) { adminReports = emptyList<JSONObject>().toObjs(it.optJSONArray("items")) }
    fun adminLoadUsers(q: String) = adminGet("/api/admin/users?q=" + URLEncoder.encode(q.trim(), "UTF-8")) { adminUsers = emptyList<JSONObject>().toObjs(it.optJSONArray("items")) }
    fun adminReportAct(id: Long, action: String, note: String, done: Boolean) =
        adminPost("/api/admin/report", JSONObject().put("id", id).put("action", action).put("note", note)) {
            message = when (action) { "ban" -> "أُوقف الحساب"; "warn" -> "أُرسل التحذير"; else -> "أُغلق البلاغ" }
            adminLoadReports(done); adminLoadStats()
        }
    fun adminUserAct(handle: String, action: String, reason: String, q: String) =
        adminPost("/api/admin/user", JSONObject().put("handle", handle).put("action", action).put("reason", reason)) {
            message = when (action) { "ban" -> "أُوقف الحساب"; "unban" -> "رُفع الإيقاف"; else -> "حُذف الحساب" }
            adminLoadUsers(q); adminLoadStats()
        }
    fun adminBroadcast(subject: String, body: String, onDone: () -> Unit) =
        adminPost("/api/admin/broadcast", JSONObject().put("subject", subject).put("body", body)) {
            message = "أُرسل الإعلان إلى " + it.optInt("sentTo") + " مستخدم"
            onDone()
        }
}
