package com.rimail.app

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.runBlocking
import org.json.JSONObject

/** يستقبل إشارة "بريد جديد" من الخادم (اختياري) ثم يجلب الجديد ويُظهر الإشعار */
class RimailFcmService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        val st = Store(applicationContext)
        st.fcmToken = token
        val s = st.session() ?: return
        try {
            runBlocking { Api.call(s.base, "POST", "/api/device", JSONObject().put("token", token), s.token) }
        } catch (e: Exception) { }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        try { runBlocking { checkNewMail(applicationContext) } } catch (e: Exception) { }
    }
}
