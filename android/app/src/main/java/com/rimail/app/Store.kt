package com.rimail.app

import android.content.Context
import org.json.JSONArray
import java.io.File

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

    fun session(): Session? {
        val t = p.getString("token", null) ?: return null
        return Session(base, t, p.getString("handle", "") ?: "", p.getString("name", "") ?: "", p.getString("address", "") ?: "")
    }

    fun save(s: Session) {
        p.edit().putString("base", s.base).putString("token", s.token).putString("handle", s.handle)
            .putString("name", s.name).putString("address", s.address).apply()
    }

    fun clear() {
        p.edit().remove("token").remove("handle").remove("name").remove("address").remove("lastNotified").apply()
        File(ctx.filesDir, "cache").deleteRecursively()
    }

    private fun cacheFile(folder: String): File {
        val d = File(ctx.filesDir, "cache"); d.mkdirs()
        return File(d, "list_" + folder.replace(Regex("[^a-z]"), "_") + ".json")
    }

    /** نحفظ آخر قائمة لكل مجلد لعرضها دون اتصال */
    fun saveList(folder: String, items: List<MailItem>) {
        try {
            val arr = JSONArray()
            for (m in items.take(60)) arr.put(org.json.JSONObject().apply {
                put("id", m.id); put("thread", m.thread); put("folder", m.folder); put("from", m.from); put("fromName", m.fromName)
                put("to", JSONArray(m.to)); put("subject", m.subject); put("snippet", m.snippet); put("ts", m.ts)
                put("starred", m.starred); put("unread", m.unread); put("threadUnread", m.unread); put("mid", m.mid)
                put("attachments", m.attachments); put("count", m.count)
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
