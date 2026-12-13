package com.parallax.selfcalling.util

/** A single SMS log entry: direction, number, message, timestamp, status. */
class SmsEntry @JvmOverloads constructor(
    @JvmField val timestamp: Long = System.currentTimeMillis(),
    @JvmField val direction: String = "in",   // "in" or "out"
    @JvmField val number: String = "",
    @JvmField val message: String = "",
    @JvmField val status: String = "sent",    // "pending", "sent", "failed", "delivered", "delivery failed", "received"
    @JvmField val id: String = ""             // correlates sent/delivery callbacks; "" for legacy entries
) {
    fun toJson(): org.json.JSONObject {
        val o = org.json.JSONObject()
        o.put("timestamp", timestamp)
        o.put("direction", direction)
        o.put("number", number)
        o.put("message", message)
        o.put("status", status)
        if (id.isNotEmpty()) o.put("id", id)
        return o
    }

    companion object {
        @JvmStatic
        fun fromJson(o: org.json.JSONObject): SmsEntry {
            return SmsEntry(
                o.optLong("timestamp", System.currentTimeMillis()),
                o.optString("direction", "in"),
                o.optString("number", ""),
                o.optString("message", ""),
                o.optString("status", "sent"),
                o.optString("id", "")
            )
        }
    }
}
