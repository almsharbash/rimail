package com.rimail.calendar

import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

val ZONE: ZoneId get() = ZoneId.systemDefault()

/** موعد. الأزمنة بالثواني (UTC). dirty = تعديل محلي لم يُرفع بعد. */
data class Ev(
    val cid: String, val title: String, val place: String = "", val notes: String = "",
    val start: Long, val end: Long, val allDay: Boolean = false, val color: Int = 0,
    val rem: List<Int> = emptyList(), val rep: String = "none", val repUntil: Long = 0L,
    val upd: Long = 0L, val del: Boolean = false, val dirty: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject()
        .put("cid", cid).put("title", title).put("place", place).put("notes", notes)
        .put("start", start).put("end", end).put("allDay", allDay).put("color", color)
        .put("rem", JSONArray(rem)).put("rep", rep).put("repUntil", repUntil)
        .put("upd", upd).put("del", del)

    companion object {
        fun from(o: JSONObject, dirty: Boolean = false): Ev {
            val ra = o.optJSONArray("rem")
            val rem = if (ra == null) emptyList() else (0 until ra.length()).map { ra.optInt(it) }
            return Ev(
                cid = o.optString("cid"), title = o.optString("title"), place = o.optString("place"), notes = o.optString("notes"),
                start = o.optLong("start"), end = o.optLong("end"), allDay = o.optBoolean("allDay"), color = o.optInt("color"),
                rem = rem, rep = o.optString("rep", "none"), repUntil = o.optLong("repUntil"),
                upd = o.optLong("upd"), del = o.optBoolean("del"), dirty = dirty
            )
        }
    }
}

fun Long.toDate(): LocalDate = Instant.ofEpochSecond(this).atZone(ZONE).toLocalDate()
fun LocalDate.startSec(): Long = atStartOfDay(ZONE).toEpochSecond()

/** بدايات تكرارات الموعد التي تتقاطع مع النافذة [fromSec, toSec) */
fun Ev.occurrences(fromSec: Long, toSec: Long): List<Long> {
    if (del) return emptyList()
    val dur = maxOf(end - start, 1L)
    if (rep == "none") return if (start < toSec && start + dur > fromSec) listOf(start) else emptyList()
    val base = LocalDateTime.ofInstant(Instant.ofEpochSecond(start), ZONE)
    val unit = when (rep) { "daily" -> ChronoUnit.DAYS; "weekly" -> ChronoUnit.WEEKS; "monthly" -> ChronoUnit.MONTHS; else -> ChronoUnit.YEARS }
    val from = LocalDateTime.ofInstant(Instant.ofEpochSecond(fromSec - dur), ZONE)
    var n = maxOf(0L, unit.between(base, from) - 1)
    val out = ArrayList<Long>()
    var guard = 0
    while (guard++ < 900) {
        val t = base.plus(n, unit).atZone(ZONE).toEpochSecond()
        if (t >= toSec) break
        if (repUntil > 0 && t > repUntil) break
        if (t + dur > fromSec) out.add(t)
        n++
    }
    return out
}

// ---------- أسماء عربية وتقويم هجري ----------
val MONTHS = arrayOf("كانون الثاني", "شباط", "آذار", "نيسان", "أيار", "حزيران", "تموز", "آب", "أيلول", "تشرين الأول", "تشرين الثاني", "كانون الأول")
val HIJRI_MONTHS = arrayOf("محرّم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوّال", "ذو القعدة", "ذو الحجة")
val DAYS = arrayOf("الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")
fun dayName(d: DayOfWeek) = DAYS[d.value - 1]

fun hijri(d: LocalDate): HijrahDate = HijrahDate.from(d)
fun hijriDay(d: LocalDate): Int = hijri(d).get(ChronoField.DAY_OF_MONTH)
fun hijriFull(d: LocalDate): String {
    val h = hijri(d)
    return "${h.get(ChronoField.DAY_OF_MONTH)} ${HIJRI_MONTHS[h.get(ChronoField.MONTH_OF_YEAR) - 1]} ${h.get(ChronoField.YEAR)}"
}
fun fmtDate(d: LocalDate) = "${dayName(d.dayOfWeek)} ${d.dayOfMonth} ${MONTHS[d.monthValue - 1]} ${d.year}"
fun fmtClock(sec: Long): String {
    val t = Instant.ofEpochSecond(sec).atZone(ZONE)
    val h = t.hour % 12
    return "${if (h == 0) 12 else h}:${String.format(java.util.Locale.ENGLISH, "%02d", t.minute)} ${if (t.hour < 12) "ص" else "م"}"
}
fun fmtRange(e: Ev, occ: Long): String {
    if (e.allDay) return "طوال اليوم"
    val dur = e.end - e.start
    return if (dur <= 0) fmtClock(occ) else fmtClock(occ) + " – " + fmtClock(occ + dur)
}
fun remLabel(min: Int) = when {
    min == 0 -> "عند الموعد"
    min < 60 -> "قبل $min دقيقة"
    min < 1440 -> "قبل ${min / 60} ساعة"
    else -> "قبل ${min / 1440} يوم"
}
