package com.rimail.calendar

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat

object Reminders {
    private const val CH = "events"

    fun channel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CH, "تذكيرات المواعيد", NotificationManager.IMPORTANCE_HIGH))
        }
    }

    private fun base(ctx: Context, cid: String) = Intent(ctx, AlarmReceiver::class.java).setData(Uri.parse("rimailcal://ev/$cid"))
    private fun pi(ctx: Context, intent: Intent, flags: Int) = PendingIntent.getBroadcast(ctx, 0, intent, flags or PendingIntent.FLAG_IMMUTABLE)

    /** أقرب تذكير قادم للموعد: (وقت التنبيه بالثواني، دقائق قبل الموعد، وقت الموعد) */
    fun next(e: Ev, nowSec: Long): Triple<Long, Int, Long>? {
        if (e.del || e.rem.isEmpty()) return null
        var best: Triple<Long, Int, Long>? = null
        for (o in e.occurrences(nowSec - 86400, nowSec + 400L * 86400)) {
            val at = if (e.allDay) o + 9 * 3600 else o
            for (m in e.rem) {
                val t = at - m * 60L
                if (t > nowSec && (best == null || t < best.first)) best = Triple(t, m, at)
            }
        }
        return best
    }

    fun rescheduleAll(ctx: Context) {
        val app = ctx.applicationContext
        val am = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val st = Store(app)
        val nowSec = System.currentTimeMillis() / 1000
        val plan = st.events().mapNotNull { e -> next(e, nowSec)?.let { Pair(e, it) } }.sortedBy { it.second.first }.take(400)
        val keep = HashSet<String>()
        for ((e, n) in plan) {
            val intent = base(app, e.cid).putExtra("title", e.title).putExtra("min", n.second).putExtra("at", n.third)
                .putExtra("place", e.place).putExtra("allDay", e.allDay)
            val p = pi(app, intent, PendingIntent.FLAG_UPDATE_CURRENT)
            val ms = n.first * 1000
            try {
                if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, p)
                else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, p)
            } catch (ex: SecurityException) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, p)
            }
            keep.add(e.cid)
        }
        for (cid in st.alarmIds) if (cid !in keep) {
            val p = pi(app, base(app, cid), PendingIntent.FLAG_NO_CREATE)
            if (p != null) { am.cancel(p); p.cancel() }
        }
        st.alarmIds = keep
    }

    fun notify(ctx: Context, title: String, min: Int, at: Long, place: String, allDay: Boolean, cid: String) {
        channel(ctx)
        val whenText = if (allDay) "اليوم — طوال اليوم" else if (min == 0) "يبدأ الآن" else "بعد " + when {
            min < 60 -> "$min دقيقة"; min < 1440 -> "${min / 60} ساعة"; else -> "${min / 1440} يوم"
        } + " — " + fmtClock(at)
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(ctx, CH)
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle(title)
            .setContentText(whenText + if (place.isNotBlank()) " — $place" else "")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setAutoCancel(true).setContentIntent(open).build()
        try { ctx.getSystemService(NotificationManager::class.java).notify(cid.hashCode(), n) } catch (e: SecurityException) { }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        val cid = i.data?.lastPathSegment ?: return
        Reminders.notify(ctx, i.getStringExtra("title") ?: "موعد", i.getIntExtra("min", 0), i.getLongExtra("at", 0L),
            i.getStringExtra("place") ?: "", i.getBooleanExtra("allDay", false), cid)
        Reminders.rescheduleAll(ctx)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) { Reminders.rescheduleAll(ctx) }
}
