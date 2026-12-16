package com.parallax.selfcalling.util

import android.content.Context
import org.json.JSONArray
import java.io.File

/** Persistence for FM stations. Uses the same SharedPreferences file as the rest of the app
 *  so BackupRestore can carry stations alongside presets. */
object RadioStore {

    private const val KEY_STATIONS = "radio_stations"
    private const val KEY_ACTIVE = "radio_active_station"

    private fun sp(c: Context) = c.getSharedPreferences("selfcall", Context.MODE_PRIVATE)

    @JvmStatic
    fun stations(c: Context): MutableList<RadioStation> {
        val out = mutableListOf<RadioStation>()
        try {
            val arr = JSONArray(sp(c).getString(KEY_STATIONS, "[]"))
            for (i in 0 until arr.length()) {
                // Skip one malformed station instead of discarding every station.
                try {
                    out.add(RadioStation.fromJson(arr.getJSONObject(i)))
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        }
        if (out.isEmpty()) out.add(RadioStation(name = "My Radio"))
        return out
    }

    @JvmStatic
    fun saveStations(c: Context, list: List<RadioStation>) {
        try {
            val arr = JSONArray()
            for (s in list) arr.put(s.toJson())
            sp(c).edit().putString(KEY_STATIONS, arr.toString()).apply()
        } catch (_: Exception) {
        }
    }

    @JvmStatic
    @Synchronized
    fun saveStation(c: Context, station: RadioStation) {
        val all = stations(c)
        val idx = all.indexOfFirst { it.id == station.id }
        if (idx >= 0) all[idx] = station else all.add(station)
        saveStations(c, all)
    }

    @JvmStatic
    fun find(c: Context, id: String?): RadioStation? =
        if (id == null) null else stations(c).firstOrNull { it.id == id }

    @JvmStatic
    fun activeStation(c: Context): RadioStation? {
        val all = stations(c)
        val id = sp(c).getString(KEY_ACTIVE, "") ?: ""
        return all.firstOrNull { it.id == id } ?: all.firstOrNull()
    }

    @JvmStatic
    fun setActiveStation(c: Context, id: String?) {
        sp(c).edit().putString(KEY_ACTIVE, id ?: "").apply()
    }

    /** Tunes the next station in the list, wrapping around, and persists the choice. */
    @JvmStatic
    fun nextStation(c: Context): RadioStation? {
        val all = stations(c)
        if (all.isEmpty()) return null
        val current = activeStation(c)
        val idx = if (current == null) -1 else all.indexOfFirst { it.id == current.id }
        val next = all[(idx + 1) % all.size]
        setActiveStation(c, next.id)
        return next
    }

    @JvmStatic
    @Synchronized
    fun addStation(c: Context, name: String): RadioStation {
        val s = RadioStation(name = name.trim().ifEmpty { "FM Station" })
        val all = stations(c)
        all.add(s)
        saveStations(c, all)
        return s
    }

    @JvmStatic
    @Synchronized
    fun deleteStation(c: Context, id: String) {
        val all = stations(c).filterNot { it.id == id }.toMutableList()
        if (all.isEmpty()) all.add(RadioStation(name = "My Radio"))
        saveStations(c, all)
        if (sp(c).getString(KEY_ACTIVE, "") == id) {
            setActiveStation(c, all[0].id)
        }
    }

    /** App-internal directory for a station's imported audio and generated speech. */
    @JvmStatic
    fun dir(c: Context, stationId: String): File {
        val d = File(c.filesDir, "radio/$stationId")
        d.mkdirs()
        return d
    }
}
