package com.rimail.app

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class Screen {
    object Mail : Screen()
    data class ThreadView(val tid: String, val subject: String) : Screen()
    object Compose : Screen()
    object Settings : Screen()
}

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

    var thread by mutableStateOf<List<Msg>>(emptyList())
    var threadLoading by mutableStateOf(false)

    var draft by mutableStateOf(Draft())
    var sending by mutableStateOf(false)
    var suggestions by mutableStateOf<List<String>>(emptyList())

    var authBusy by mutableStateOf(false)
    var authError by mutableStateOf<String?>(null)

    var pendingAtt: Att? = null
    private var endReached = false
    private var loadingMore = false

    init {
        if (session != null) selectFolder("inbox")
    }

    private fun domainOf(): String = session?.address?.substringAfter('@', "rimail") ?: "rimail"
    fun fullAddr(handle: String): String = if (handle.contains('@')) handle else "$handle@${domainOf()}"

    // ---------- الدخول ----------
    fun auth(register: Boolean, base: String, handle: String, name: String, password: String) {
        val b = Api.normalizeBase(base)
        val h = handle.trim().lowercase().substringBefore('@')
        if (b.isEmpty()) { authError = "اكتب عنوان الخادم"; return }
        if (h.length < 3) { authError = "اسم المستخدم 3 أحرف على الأقل"; return }
        if (register && name.isBlank()) { authError = "اكتب اسمك"; return }
        if (password.length < 8) { authError = "كلمة المرور 8 أحرف على الأقل"; return }
        authBusy = true; authError = null
        viewModelScope.launch {
            try {
                val hash = Api.authHash(h, password)
                val body = JSONObject().put("handle", h).put("auth", hash)
                if (register) body.put("name", name.trim())
                val r = Api.call(b, "POST", if (register) "/api/register" else "/api/login", body)
                val s = Session(b, r.getString("token"), r.optString("handle"), r.optString("name"), r.optString("address"))
                store.save(s)
                session = s
                selectFolder("inbox")
            } catch (e: ApiException) {
                authError = e.message
            } catch (e: Exception) {
                authError = "حدث خطأ غير متوقع"
            } finally {
                authBusy = false
            }
        }
    }

    fun logout() {
        val s = session
        if (s != null) viewModelScope.launch {
            try { Api.call(s.base, "POST", "/api/logout", null, s.token) } catch (e: Exception) { }
        }
        localLogout()
    }

    private fun localLogout() {
        store.clear()
        session = null
        items.clear()
        screen = Screen.Mail
        folder = "inbox"
        query = ""
        try { WorkManager.getInstance(getApplication<Application>()).cancelUniqueWork("rimail-sync") } catch (e: Exception) { }
    }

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
        folder = f; query = ""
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

    /** إجراء على محادثة كاملة من القائمة */
    fun modThread(it: MailItem, action: String) {
        val removing = action in listOf("trash", "archive", "spam", "inbox", "delete")
        val idx = items.indexOfFirst { x -> x.thread == it.thread }
        if (idx >= 0) {
            if (removing) items.removeAt(idx)
            else when (action) {
                "star" -> items[idx] = items[idx].copy(starred = true)
                "unstar" -> items[idx] = items[idx].copy(starred = false)
                "read" -> items[idx] = items[idx].copy(unread = false)
                "unread" -> items[idx] = items[idx].copy(unread = true)
            }
        }
        post("/api/mod", JSONObject().put("threads", JSONArray().put(it.thread)).put("folder", folder).put("action", action)) { loadCounts() }
        if (removing) message = when (action) { "archive" -> "تمت الأرشفة"; "trash" -> "نُقلت إلى المهملات"; "delete" -> "حُذفت نهائياً"; "spam" -> "نُقلت إلى غير المرغوب"; else -> "نُقلت إلى الوارد" }
    }

    fun swipe(it: MailItem) {
        when (folder) {
            "inbox" -> modThread(it, "archive")
            "trash" -> modThread(it, "inbox")
            "drafts", "spam" -> modThread(it, "delete")
            else -> modThread(it, "trash")
        }
    }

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

    fun toggleStar(it: MailItem) = modThread(it, if (it.starred) "unstar" else "star")

    // ---------- الإنشاء ----------
    fun newCompose() { draft = Draft(); suggestions = emptyList(); screen = Screen.Compose }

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
        d.body = quoteOf(m)
        draft = d; suggestions = emptyList(); screen = Screen.Compose
    }

    fun forward(m: Msg) {
        val d = Draft()
        d.subject = if (m.subject.startsWith("إعادة توجيه:") || m.subject.startsWith("Fwd:")) m.subject else "إعادة توجيه: " + m.subject
        d.body = quoteOf(m)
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

    fun send() {
        val s = session ?: return
        val d = draft
        if (splitAddrs(d.to).isEmpty()) { message = "أضف مستلماً واحداً على الأقل"; return }
        sending = true
        val body = draftJson(d)
        d.id?.let { body.put("draftId", it) }
        viewModelScope.launch {
            try {
                Api.call(s.base, "POST", "/api/send", body, s.token)
                message = "تم الإرسال"
                screen = Screen.Mail
                draft = Draft()
                if (folder == "sent" || folder == "drafts") refresh() else loadCounts()
            } catch (e: ApiException) {
                message = e.message
            } finally {
                sending = false
            }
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
}
