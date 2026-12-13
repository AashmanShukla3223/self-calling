package com.parallax.selfcalling.util

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** Local SMS log storage: sent/received auto-replies and simulated messages. */
object SmsLogStore {

    private fun sp(c: Context): SharedPreferences =
        c.getSharedPreferences("selfcall", Context.MODE_PRIVATE)

    private const val KEY_SMS_LOG = "sms_log"
    private const val MAX_LOG_ENTRIES = 200

    @JvmStatic
    fun all(c: Context): MutableList<SmsEntry> {
        val out = mutableListOf<SmsEntry>()
        try {
            val arr = JSONArray(sp(c).getString(KEY_SMS_LOG, "[]"))
            for (i in 0 until arr.length()) {
                // Skip one malformed entry instead of discarding the whole log.
                try {
                    out.add(SmsEntry.fromJson(arr.getJSONObject(i)))
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        }
        return out
    }

    /**
     * Updates the status of the entry with [id] (sent/delivery callback results).
     * No-op for legacy entries without an id or unknown ids.
     */
    @JvmStatic
    @Synchronized
    fun updateStatus(c: Context, id: String, status: String) {
        if (id.isEmpty()) return
        val list = all(c)
        val idx = list.indexOfFirst { it.id == id }
        if (idx < 0) return
        val e = list[idx]
        list[idx] = SmsEntry(e.timestamp, e.direction, e.number, e.message, status, e.id)
        save(c, list)
    }

    @JvmStatic
    @Synchronized
    fun save(c: Context, list: List<SmsEntry>) {
        try {
            val arr = JSONArray()
            // keep only newest MAX_LOG_ENTRIES
            val trimmed = list.sortedByDescending { it.timestamp }.take(MAX_LOG_ENTRIES)
            for (e in trimmed.reversed()) {
                arr.put(e.toJson())
            }
            sp(c).edit().putString(KEY_SMS_LOG, arr.toString()).apply()
        } catch (_: Exception) {
        }
    }

    @JvmStatic
    @Synchronized
    fun add(c: Context, entry: SmsEntry) {
        val list = all(c)
        list.add(0, entry)
        save(c, list)
    }

    @JvmStatic
    fun clear(c: Context) {
        save(c, emptyList())
    }

    @JvmStatic
    fun count(c: Context): Int = all(c).size
}
