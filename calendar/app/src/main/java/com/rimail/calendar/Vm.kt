package com.rimail.calendar

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

class CalVm(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)

    var loggedIn by mutableStateOf(store.token.isNotEmpty())
    var handle by mutableStateOf(store.handle)
    var events by mutableStateOf(store.events().filter { !it.del })
    var month by mutableStateOf(YearMonth.now())
    var selected by mutableStateOf(LocalDate.now())
    var weekStart by mutableStateOf(DayOfWeek.of(store.weekStart))
    var busy by mutableStateOf(false)
    var syncing by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)
    var editing by mutableStateOf<Ev?>(null)
    var editingNew by mutableStateOf(false)

    /** القائمة الكاملة بما فيها المحذوف محلياً وغير المرفوع */
    private var allEv: List<Ev> = store.events()

    private fun persist(list: List<Ev>) {
        allEv = list
        store.saveEvents(list)
        events = list.filter { !it.del }
        Reminders.rescheduleAll(getApplication<Application>())
    }

    // ---------- الحساب ----------
    fun login(userInput: String, password: String) {
        val h = userInput.trim().lowercase().substringBefore('@')
        if (h.length < 3 || password.isEmpty()) { message = "اكتب اسم المستخدم وكلمة المرور"; return }
        busy = true
        viewModelScope.launch {
            try {
                val auth = Api.authHash(h, password)
                val r = Api.post("/api/login", JSONObject().put("handle", h).put("auth", auth))
                store.token = r.optString("token"); store.handle = r.optString("handle", h); store.name = r.optString("name")
                store.since = 0L
                handle = store.handle
                loggedIn = true
                persist(store.events())
                sync()
            } catch (e: ApiException) {
                message = e.message
            } finally { busy = false }
        }
    }

    fun logout() {
        val cleared = allEv.map { it.copy(del = true) }
        persist(cleared)   // يلغي كل المنبّهات
        store.logout()
        allEv = emptyList(); events = emptyList(); handle = ""; loggedIn = false; editing = null
    }

    // ---------- المزامنة ----------
    fun sync() {
        if (!loggedIn || syncing) return
        val token = store.token
        syncing = true
        viewModelScope.launch {
            try {
                val dirty = allEv.filter { it.dirty }
                val body = JSONObject().put("since", store.since).put("events", JSONArray().also { a -> dirty.take(100).forEach { a.put(it.toJson()) } })
                val r = Api.post("/api/cal/sync", body, token)
                val map = LinkedHashMap<String, Ev>()
                allEv.forEach { map[it.cid] = it }
                val arr = r.optJSONArray("events") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val s = Ev.from(arr.getJSONObject(i))
                    val l = map[s.cid]
                    if (l == null) { if (!s.del) map[s.cid] = s }
                    else if (!l.dirty || s.upd >= l.upd) { if (s.del) map.remove(s.cid) else map[s.cid] = s }
                }
                persist(map.values.toList())
                store.since = maxOf(0L, r.optLong("now") - 2)
                if (r.optInt("rejected") > 0) message = "تعذّر حفظ بعض المواعيد (بيانات غير صالحة)"
                // بقيت تعديلات لم تُرفع (أكثر من 100)؟ تابع
                if (allEv.count { it.dirty } > 0 && dirty.size >= 100) { syncing = false; sync(); return@launch }
            } catch (e: ApiException) {
                if (e.code == 401) { message = "انتهت الجلسة، سجّل الدخول مجدداً"; logout() }
                else if (e.code == 0 && allEv.any { it.dirty }) message = "لا يوجد اتصال — سيتم الحفظ عند عودة الإنترنت"
                else if (e.code != 0) message = e.message
            } finally { syncing = false }
        }
    }

    // ---------- المواعيد ----------
    fun newEvent(date: LocalDate) {
        val s = date.startSec() + (if (date == LocalDate.now()) ((System.currentTimeMillis() / 1000 - date.startSec()) / 3600 + 1) * 3600 else 9 * 3600)
        editing = Ev(cid = UUID.randomUUID().toString(), title = "", start = s, end = s + 3600, rem = listOf(10))
        editingNew = true
    }

    fun edit(e: Ev) { editing = e; editingNew = false }

    fun save(e: Ev) {
        val ev = e.copy(upd = System.currentTimeMillis() / 1000, dirty = true, del = false)
        val list = allEv.filter { it.cid != ev.cid } + ev
        persist(list)
        editing = null
        selected = ev.start.toDate()
        month = YearMonth.from(selected)
        sync()
    }

    fun delete(cid: String) {
        val cur = allEv.firstOrNull { it.cid == cid }
        val list = if (cur == null) allEv else allEv.filter { it.cid != cid } + cur.copy(del = true, dirty = true, upd = System.currentTimeMillis() / 1000)
        persist(list)
        editing = null
        sync()
    }

    // ---------- العرض ----------
    fun cycleWeekStart() {
        weekStart = when (weekStart) { DayOfWeek.SATURDAY -> DayOfWeek.SUNDAY; DayOfWeek.SUNDAY -> DayOfWeek.MONDAY; else -> DayOfWeek.SATURDAY }
        store.weekStart = weekStart.value
    }

    fun dayEvents(d: LocalDate): List<Pair<Ev, Long>> {
        val from = d.startSec(); val to = d.plusDays(1).startSec()
        return events.flatMap { e -> e.occurrences(from, to).map { e to it } }
            .sortedWith(compareBy({ !it.first.allDay }, { it.second }))
    }

    fun marks(gridStart: LocalDate, gridEnd: LocalDate): Map<LocalDate, List<Int>> {
        val from = gridStart.startSec(); val to = gridEnd.startSec()
        val m = HashMap<LocalDate, MutableList<Int>>()
        for (e in events) {
            val dur = maxOf(e.end - e.start, 1L)
            for (o in e.occurrences(from, to)) {
                var d = o.toDate()
                val last = (o + dur - 1).toDate()
                var guard = 0
                while (!d.isAfter(last) && guard++ < 40) {
                    if (!d.isBefore(gridStart) && d.isBefore(gridEnd)) m.getOrPut(d) { mutableListOf() }.add(e.color)
                    d = d.plusDays(1)
                }
            }
        }
        return m
    }
}
