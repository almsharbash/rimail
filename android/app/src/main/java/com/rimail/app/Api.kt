package com.rimail.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class ApiException(message: String, val code: Int, val data: JSONObject? = null) : Exception(message)

const val DEFAULT_BASE = "https://rimail-api.non1975-com.workers.dev"

data class MailItem(
    val id: Long, val thread: String, val folder: String,
    val from: String, val fromName: String, val to: List<String>,
    val subject: String, val snippet: String, val ts: Long,
    val starred: Boolean, val unread: Boolean, val mid: String,
    val attachments: Int, val count: Int,
    val labels: List<Long> = emptyList(), val snooze: Long = 0L
)

data class Contact(val handle: String, val name: String, val fav: Boolean, val address: String)

data class Filter(val id: Long, val from: String, val word: String, val action: String, val label: Long)

data class Label(val id: Long, val name: String, val color: String, val unread: Int)

data class Vacation(val on: Boolean, val subject: String, val body: String, val until: Long)

data class Profile(
    val handle: String, val name: String, val address: String, val about: String, val hasAvatar: Boolean,
    val signature: String, val created: Long, val vacation: Vacation, val used: Long, val quota: Long, val blocked: List<String>,
    val recovery: String = "", val google: String = ""
)

fun JSONArray?.longs(): List<Long> {
    if (this == null) return emptyList()
    val out = ArrayList<Long>()
    for (i in 0 until length()) out.add(optLong(i))
    return out
}

fun parseProfile(o: JSONObject): Profile {
    val v = o.optJSONObject("vacation")
    val u = o.optJSONObject("usage")
    return Profile(
        handle = o.optString("handle"), name = o.optString("name"), address = o.optString("address"),
        about = o.optString("about"), hasAvatar = o.optBoolean("hasAvatar"), signature = o.optString("signature"),
        created = o.optLong("created"),
        vacation = Vacation(v?.optBoolean("on") ?: false, v?.optString("subject") ?: "", v?.optString("body") ?: "", v?.optLong("until") ?: 0L),
        used = u?.optLong("used") ?: 0L, quota = u?.optLong("quota") ?: 52428800L,
        blocked = o.optJSONArray("blocked").strings(),
        recovery = o.optString("recovery"), google = o.optString("google")
    )
}

data class Att(val id: Long, val name: String, val mime: String, val size: Long)

data class Msg(
    val id: Long, val folder: String, val from: String, val fromName: String,
    val to: List<String>, val cc: List<String>, val subject: String, val body: String,
    val ts: Long, val starred: Boolean, val unread: Boolean, val mid: String, val atts: List<Att>
)

/** مرفق جاهز للإرسال (محتواه Base64) */
data class OutAtt(val name: String, val mime: String, val size: Long, val data: String)

fun JSONArray?.strings(): List<String> {
    if (this == null) return emptyList()
    val out = ArrayList<String>()
    for (i in 0 until length()) out.add(optString(i))
    return out
}

fun parseItem(o: JSONObject): MailItem = MailItem(
    id = o.optLong("id"), thread = o.optString("thread"), folder = o.optString("folder"),
    from = o.optString("from"), fromName = o.optString("fromName"), to = o.optJSONArray("to").strings(),
    subject = o.optString("subject"), snippet = o.optString("snippet"), ts = o.optLong("ts"),
    starred = o.optBoolean("starred"), unread = o.optBoolean("threadUnread") || o.optBoolean("unread"),
    mid = o.optString("mid"), attachments = o.optInt("attachments"), count = o.optInt("count", 1),
    labels = o.optJSONArray("labels").longs(), snooze = o.optLong("snooze")
)

fun parseMsg(o: JSONObject): Msg {
    val atts = ArrayList<Att>()
    val arr = o.optJSONArray("atts")
    if (arr != null) for (i in 0 until arr.length()) {
        val a = arr.getJSONObject(i)
        atts.add(Att(a.optLong("id"), a.optString("name"), a.optString("mime"), a.optLong("size")))
    }
    return Msg(
        id = o.optLong("id"), folder = o.optString("folder"), from = o.optString("from"),
        fromName = o.optString("fromName"), to = o.optJSONArray("to").strings(), cc = o.optJSONArray("cc").strings(),
        subject = o.optString("subject"), body = o.optString("body"), ts = o.optLong("ts"),
        starred = o.optBoolean("starred"), unread = o.optBoolean("unread"), mid = o.optString("mid"), atts = atts
    )
}

object Api {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
    private val JSON = "application/json; charset=utf-8".toMediaType()

    fun normalizeBase(s: String): String {
        var u = s.trim().trimEnd('/')
        if (u.isNotEmpty() && !u.startsWith("http://") && !u.startsWith("https://")) u = "https://$u"
        return u
    }

    /** مشتقّة من كلمة المرور على الجهاز؛ الخادم لا يرى كلمة المرور نفسها. */
    suspend fun authHash(handle: String, password: String): String = withContext(Dispatchers.Default) {
        val spec = PBEKeySpec(password.toCharArray(), ("rimail:" + handle.lowercase()).toByteArray(), 120000, 256)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        key.joinToString("") { "%02x".format(it) }
    }

    suspend fun call(base: String, method: String, path: String, json: JSONObject? = null, token: String? = null): JSONObject =
        withContext(Dispatchers.IO) {
            try {
                val b = Request.Builder().url(base + path)
                if (token != null) b.header("Authorization", "Bearer $token")
                if (method == "POST") b.post((json ?: JSONObject()).toString().toRequestBody(JSON)) else b.get()
                client.newCall(b.build()).execute().use { r ->
                    val text = r.body?.string().orEmpty()
                    val obj = try { JSONObject(text) } catch (e: Exception) { JSONObject() }
                    if (!r.isSuccessful) throw ApiException(obj.optString("error", "خطأ ${r.code}"), r.code, obj)
                    obj
                }
            } catch (e: ApiException) {
                throw e
            } catch (e: IllegalArgumentException) {
                throw ApiException("عنوان الخادم غير صالح", 0)
            } catch (e: IOException) {
                throw ApiException("لا يوجد اتصال بالإنترنت أو الخادم لا يستجيب", 0)
            }
        }

    /** يجلب بايتات (مثل الصورة الشخصية)؛ يعيد null عند أي فشل */
    suspend fun getBytes(base: String, token: String, path: String): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder().url(base + path).header("Authorization", "Bearer $token").get().build()
            client.newCall(req).execute().use { r -> if (!r.isSuccessful) null else r.body?.bytes() }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun download(base: String, token: String, attId: Long): ByteArray = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder().url("$base/api/att/$attId").header("Authorization", "Bearer $token").get().build()
            client.newCall(req).execute().use { r ->
                if (!r.isSuccessful) throw ApiException("تعذّر تنزيل المرفق", r.code)
                r.body?.bytes() ?: ByteArray(0)
            }
        } catch (e: IllegalArgumentException) {
            throw ApiException("عنوان الخادم غير صالح", 0)
        } catch (e: IOException) {
            throw ApiException("لا يوجد اتصال بالإنترنت", 0)
        }
    }
}
