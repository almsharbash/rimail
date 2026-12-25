package com.rimail.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

const val CHANNEL_MAIL = "mail"

fun createChannel(ctx: Context) {
    if (Build.VERSION.SDK_INT >= 26) {
        val ch = NotificationChannel(CHANNEL_MAIL, "البريد الجديد", NotificationManager.IMPORTANCE_HIGH)
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }
}

/** فحص دوري (كل 15 دقيقة، وهو أقل فاصل يسمح به أندرويد) وإشعار عند وصول رسائل جديدة */
class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        checkNewMail(applicationContext)
        return Result.success()
    }
}

/** يفحص الوارد وينبّه عند وصول رسائل جديدة؛ يُستدعى من الفحص الدوري ومن إشعار FCM */
suspend fun checkNewMail(appCtx: Context) {
    val store = Store(appCtx)
    val s = store.session() ?: return
    if (!store.notifyOn) return
    NewMail(appCtx).run(store, s)
}

class NewMail(private val applicationContext: Context) {
    suspend fun run(store: Store, s: Session) {
        try {
            val r = Api.call(s.base, "GET", "/api/list?folder=inbox&limit=15", null, s.token)
            val arr = r.optJSONArray("items") ?: return
            val items = (0 until arr.length()).map { parseItem(arr.getJSONObject(it)) }
            val maxId = items.maxOfOrNull { it.id } ?: 0L
            val last = store.lastNotified
            if (last == 0L) { store.lastNotified = maxId; return }
            val fresh = items.filter { it.unread && it.id > last }
            if (fresh.isNotEmpty()) {
                notifyNew(fresh)
                store.lastNotified = maxId
            }
        } catch (e: ApiException) {
            // 401: الجلسة انتهت؛ يتولاها التطبيق عند فتحه. لا نفعل شيئاً هنا.
        }
    }

    private fun notifyNew(fresh: List<MailItem>) {
        val ctx = applicationContext
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        createChannel(ctx)
        val intent = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pi = PendingIntent.getActivity(ctx, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val top = fresh.first()
        val who = if (top.fromName.isNotBlank()) top.fromName else top.from
        val n = NotificationCompat.Builder(ctx, CHANNEL_MAIL)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle(if (fresh.size == 1) who else "${fresh.size} رسائل جديدة")
            .setContentText(if (fresh.size == 1) top.subject else "$who: ${top.subject}")
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(1001, n)
        } catch (e: SecurityException) { }
    }
}
