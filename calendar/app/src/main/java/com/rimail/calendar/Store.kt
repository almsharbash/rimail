package com.rimail.calendar

import android.content.Context
import org.json.JSONArray

class Store(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("cal", Context.MODE_PRIVATE)

    var token: String
        get() = sp.getString("token", "") ?: ""
        set(v) { sp.edit().putString("token", v).apply() }
    var handle: String
        get() = sp.getString("handle", "") ?: ""
        set(v) { sp.edit().putString("handle", v).apply() }
    var name: String
        get() = sp.getString("name", "") ?: ""
        set(v) { sp.edit().putString("name", v).apply() }
    var since: Long
        get() = sp.getLong("since", 0L)
        set(v) { sp.edit().putLong("since", v).apply() }
    var weekStart: Int
        get() = sp.getInt("weekStart", 6)
        set(v) { sp.edit().putInt("weekStart", v).apply() }
    var alarmIds: Set<String>
        get() = sp.getStringSet("alarms", emptySet()) ?: emptySet()
        set(v) { sp.edit().putStringSet("alarms", v).apply() }

    fun events(): List<Ev> {
        val s = sp.getString("events", "[]") ?: "[]"
        return try {
            val a = JSONArray(s)
            (0 until a.length()).map { i -> val o = a.getJSONObject(i); Ev.from(o, o.optBoolean("dirty")) }
        } catch (e: Exception) { emptyList() }
    }

    fun saveEvents(list: List<Ev>) {
        val a = JSONArray()
        list.forEach { a.put(it.toJson().put("dirty", it.dirty)) }
        sp.edit().putString("events", a.toString()).apply()
    }

    fun logout() { sp.edit().clear().apply() }
}
