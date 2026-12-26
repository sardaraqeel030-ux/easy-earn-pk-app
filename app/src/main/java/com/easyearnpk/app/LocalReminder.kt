package com.easyearnpk.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

object LocalReminder {
    private const val PREFS = "life_os_local"
    private const val KEY_ITEMS = "items"

    fun all(context: Context): MutableList<JSONObject> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ITEMS, "[]") ?: "[]"
        val array = JSONArray(raw)
        val items = mutableListOf<JSONObject>()
        for (i in 0 until array.length()) items.add(array.getJSONObject(i))
        return items
    }

    fun saveAll(context: Context, items: List<JSONObject>) {
        val array = JSONArray()
        items.forEach { array.put(it) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_ITEMS, array.toString()).apply()
    }

    fun add(context: Context, title: String, category: String, time: Long) {
        val item = JSONObject().put("id", System.currentTimeMillis())
            .put("title", title).put("category", category).put("time", time)
            .put("done", false)
        val items = all(context)
        items.add(item)
        saveAll(context, items)
        schedule(context, item)
    }

    fun remove(context: Context, id: Long) {
        val items = all(context).filter { it.optLong("id") != id }
        saveAll(context, items)
        cancel(context, id)
    }

    fun complete(context: Context, id: Long) {
        val items = all(context)
        items.firstOrNull { it.optLong("id") == id }?.put("done", true)
        saveAll(context, items)
        cancel(context, id)
    }

    fun schedule(context: Context, item: JSONObject) {
        val id = item.optLong("id")
        val at = item.optLong("time")
        if (at <= System.currentTimeMillis()) return
        val intent = Intent(context, ReminderReceiver::class.java)
            .putExtra("title", item.optString("title"))
            .putExtra("category", item.optString("category"))
        val pending = PendingIntent.getBroadcast(
            context, id.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
    }

    fun cancel(context: Context, id: Long) {
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context, id.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
    }

    fun restore(context: Context) {
        all(context).filter { !it.optBoolean("done") }.forEach { schedule(context, it) }
    }
}
