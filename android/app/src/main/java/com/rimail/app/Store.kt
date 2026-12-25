package com.rimail.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

data class Session(val base: String, val token: String, val handle: String, val name: String, val address: String)

class Store(ctx: Context) {
    private val ctx = ctx.applicationContext
    private val p = this.ctx.getSharedPreferences("rimail", Context.MODE_PRIVATE)

    var base: String
        get() = p.getString("base", "") ?: ""
        set(v) { p.edit().putString("base", v).apply() }

    var lastNotified: Long
        get() = p.getLong("lastNotified", 0L)
        set(v) { p.edit().putLong("lastNotified", v).apply() }

    var theme: Int            // 0 النظام، 1 فاتح، 2 داكن
        get() = p.getInt("theme", 0)
        set(v) { p.edit().putInt("theme", v).apply() }

    var swipeArchive: Boolean // true: السحب يؤرشف، false: يحذف
        get() = p.getBoolean("swipeArchive", true)
        set(v) { p.edit().putBoolean("swipeArchive", v).apply() }

    var notifyOn: Boolean
        get() = p.getBoolean("notifyOn", true)
        set(v) { p.edit().putBoolean("notifyOn", v).apply() }

    fun session(): Session? {
        val t = p.getString("token", null) ?: return null
        return Session(base, t, p.getString("handle", "") ?: "", p.getString("name", "") ?: "", p.getString("address", "") ?: "")
    }

    // ---------- الحسابات المتعددة ----------
    fun accounts(): List<Session> {
        val list = ArrayList<Session>()
        try {
            val arr = JSONArray(p.getString("accounts", "[]"))
            for (i in 0 until arr.length()) arr.getJSONObject(i).let { o ->
                list.add(Session(o.optString("base"), o.optString("token"), o.optString("handle"), o.optString("name"), o.optString("address")))
            }
        } catch (e: Exception) { }
        val cur = session()
        if (cur != null && list.none { it.handle == cur.handle }) list.add(cur)
        return list
    }

    private fun writeAccounts(list: List<Session>) {
        val arr = JSONArray()
        list.forEach { s -> arr.put(JSONObject().put("base", s.base).put("token", s.token).put("handle", s.handle).put("name", s.name).put("address", s.address)) }
        p.edit().putString("accounts", arr.toString()).apply()
    }

    /** يحفظ الحساب (أو يحدّثه) ويجعله النشط */
    fun save(s: Session) {
        val list = accounts().filter { it.handle != s.handle } + s
        writeAccounts(list)
        activate(s)
    }

    fun activate(s: Session) {
        p.edit().putString("base", s.base).putString("token", s.token).putString("handle", s.handle)
            .putString("name", s.name).putString("address", s.address).putLong("lastNotified", 0L).apply()
    }

    /** يزيل حساباً من الجهاز مع ذاكرته المؤقتة */
    fun removeAccount(handle: String) {
        writeAccounts(accounts().filter { it.handle != handle })
        File(File(ctx.filesDir, "cache"), handle).deleteRecursively()
    }

    fun clearActive() {
        p.edit().remove("token").remove("handle").remove("name").remove("address").remove("lastNotified").apply()
    }

    private fun cacheFile(folder: String): File {
        val h = (p.getString("handle", "") ?: "").replace(Regex("[^a-z0-9._-]"), "_")
        val d = File(File(ctx.filesDir, "cache"), h); d.mkdirs()
        return File(d, "list_" + folder.replace(Regex("[^a-z0-9]"), "_") + ".json")
    }

    // ---------- قفل التطبيق ----------
    fun hasPin(): Boolean = (p.getString("pin", "") ?: "").isNotEmpty()

    private fun hashPin(pin: String): String {
        var salt = p.getString("pinSalt", "") ?: ""
        if (salt.isEmpty()) { salt = java.util.UUID.randomUUID().toString(); p.edit().putString("pinSalt", salt).apply() }
        return MessageDigest.getInstance("SHA-256").digest(("rimail-pin:$salt:$pin").toByteArray()).joinToString("") { "%02x".format(it) }
    }

    fun setPin(pin: String) { p.edit().putString("pin", hashPin(pin)).apply() }
    fun checkPin(pin: String): Boolean = hasPin() && hashPin(pin) == p.getString("pin", "")
    fun clearPin() { p.edit().remove("pin").apply() }

    // ---------- قوالب الرسائل (محلية على الجهاز) ----------
    fun templates(): List<Pair<String, String>> = try {
        val arr = JSONArray(p.getString("templates", "[]"))
        (0 until arr.length()).map { arr.getJSONObject(it).let { o -> o.optString("t") to o.optString("b") } }
    } catch (e: Exception) { emptyList() }

    fun saveTemplates(list: List<Pair<String, String>>) {
        val arr = JSONArray()
        list.forEach { (t, b) -> arr.put(JSONObject().put("t", t).put("b", b)) }
        p.edit().putString("templates", arr.toString()).apply()
    }

    var fcmToken: String
        get() = p.getString("fcm", "") ?: ""
        set(v) { p.edit().putString("fcm", v).apply() }

    /** نحفظ آخر قائمة لكل مجلد لعرضها دون اتصال */
    fun saveList(folder: String, items: List<MailItem>) {
        try {
            val arr = JSONArray()
            for (m in items.take(60)) arr.put(org.json.JSONObject().apply {
                put("id", m.id); put("thread", m.thread); put("folder", m.folder); put("from", m.from); put("fromName", m.fromName)
                put("to", JSONArray(m.to)); put("subject", m.subject); put("snippet", m.snippet); put("ts", m.ts)
                put("starred", m.starred); put("unread", m.unread); put("threadUnread", m.unread); put("mid", m.mid)
                put("attachments", m.attachments); put("count", m.count)
                put("labels", JSONArray(m.labels)); put("snooze", m.snooze)
            })
            cacheFile(folder).writeText(arr.toString())
        } catch (e: Exception) { }
    }

    fun loadList(folder: String): List<MailItem> = try {
        val f = cacheFile(folder)
        if (!f.exists()) emptyList() else {
            val arr = JSONArray(f.readText())
            (0 until arr.length()).map { parseItem(arr.getJSONObject(it)) }
        }
    } catch (e: Exception) { emptyList() }
}
