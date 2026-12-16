package com.parallax.selfcalling.util

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** Backup/restore of presets and shortcut sets to a JSON file. */
object BackupRestore {

    private fun sp(c: Context): SharedPreferences =
        c.getSharedPreferences("selfcall", Context.MODE_PRIVATE)

    private const val KEY_PRESETS = "presets"
    private const val KEY_SETS = "shortcut_sets"
    private const val KEY_ACTIVE_INDEX = "active_preset"
    private const val KEY_RADIO_STATIONS = "radio_stations"
    private const val KEY_RADIO_ACTIVE = "radio_active_station"

    /** Export everything to a JSON string. */
    @JvmStatic
    fun export(c: Context): String = exportFrom(sp(c))

    /** Same as [export] against explicit storage (unit-testable with an in-memory fake). */
    @JvmStatic
    fun exportFrom(sp: SharedPreferences): String {
        val out = JSONObject()
        // Each section is exported independently: one corrupt stored value must
        // not drop every other section from the backup. A section that cannot be
        // parsed is omitted entirely, so restoring the backup leaves it alone
        // instead of overwriting it with an empty list.
        try {
            out.put("presets", JSONArray(sp.getString(KEY_PRESETS, "[]")))
        } catch (_: Exception) {
        }
        try {
            out.put("shortcut_sets", JSONArray(sp.getString(KEY_SETS, "[]")))
        } catch (_: Exception) {
        }
        try {
            out.put("active_preset", sp.getInt(KEY_ACTIVE_INDEX, 0))
        } catch (_: Exception) {
        }
        try {
            out.put(KEY_RADIO_STATIONS, JSONArray(sp.getString(KEY_RADIO_STATIONS, "[]")))
        } catch (_: Exception) {
        }
        try {
            out.put(KEY_RADIO_ACTIVE, sp.getString(KEY_RADIO_ACTIVE, "") ?: "")
        } catch (_: Exception) {
        }
        out.put("version", 1)
        return out.toString()
    }

    /**
     * Import from a JSON string, replacing current data. The whole backup is
     * validated BEFORE anything is written: a malformed, truncated, or
     * newer-version file is rejected untouched rather than overwriting valid
     * presets/sets with unparseable data. Returns true only if applied.
     */
    @JvmStatic
    fun importData(c: Context, json: String): Boolean = importInto(sp(c), json)

    /**
     * Same as [importData] but against explicit storage, so the validation and
     * the all-or-nothing write can be unit-tested with an in-memory prefs fake.
     */
    @JvmStatic
    fun importInto(sp: SharedPreferences, json: String): Boolean {
        try {
            val o = JSONObject(json)
            if (o.optInt("version", 1) > 1) return false // future format: refuse

            var presetsJson: String? = null
            var presetsCount = -1
            if (o.has("presets")) {
                val arr = o.getJSONArray("presets")
                for (i in 0 until arr.length()) {
                    val p = arr.getJSONObject(i)
                    val name = p.optString("name", "").trim()
                    val number = p.optString("number", "").replace(Regex("[^0-9+*#]"), "")
                    if (name.isEmpty() || number.none { it.isDigit() }) return false
                }
                presetsJson = arr.toString()
                presetsCount = arr.length()
            }
            var setsJson: String? = null
            if (o.has("shortcut_sets")) {
                val arr = o.getJSONArray("shortcut_sets")
                for (i in 0 until arr.length()) {
                    val s = arr.getJSONObject(i) // throws if not an object
                    if (!s.has("id") || s.isNull("id") || s.optString("name", "").isBlank()) return false
                }
                setsJson = arr.toString()
            }
            var stationsJson: String? = null
            if (o.has(KEY_RADIO_STATIONS)) {
                val arr = o.getJSONArray(KEY_RADIO_STATIONS)
                for (i in 0 until arr.length()) arr.getJSONObject(i)
                stationsJson = arr.toString()
            }
            var radioActive: String? = null
            if (o.has(KEY_RADIO_ACTIVE)) {
                radioActive = o.getString(KEY_RADIO_ACTIVE)
            }
            var activePreset: Int? = null
            if (o.has("active_preset")) {
                val idx = o.getInt("active_preset")
                // Clamp to the imported list (or 0) so a stale index can never
                // point past the end after a restore.
                activePreset = if (presetsCount > 0) idx.coerceIn(0, presetsCount - 1) else 0
            }

            // Everything validated: apply in one edit.
            val e = sp.edit()
            if (presetsJson != null) e.putString(KEY_PRESETS, presetsJson)
            if (setsJson != null) e.putString(KEY_SETS, setsJson)
            if (stationsJson != null) e.putString(KEY_RADIO_STATIONS, stationsJson)
            if (radioActive != null) e.putString(KEY_RADIO_ACTIVE, radioActive)
            if (activePreset != null) e.putInt(KEY_ACTIVE_INDEX, activePreset)
            e.apply()
            return true
        } catch (_: Exception) {
            return false
        }
    }
}
