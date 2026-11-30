package com.parallax.selfcalling.util

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** One audio slot in an FM station: a file the user supplied, plus optional text used only
 *  as a fallback when that file is missing (rendered to speech by RadioSpeech). */
class RadioClip @JvmOverloads constructor(
    var path: String? = null,
    var title: String = "",
    var fallbackText: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("path", path ?: "")
        put("title", title)
        put("fallbackText", fallbackText)
    }

    companion object {
        @JvmStatic
        fun fromJson(o: JSONObject): RadioClip = RadioClip(
            o.optString("path", "").ifEmpty { null },
            o.optString("title", ""),
            o.optString("fallbackText", "")
        )
    }
}

/** A song in the station's pool. Same file-first / text-fallback resolution as a clip. */
class RadioTrack @JvmOverloads constructor(
    var id: String = UUID.randomUUID().toString(),
    var path: String? = null,
    var title: String = "",
    var fallbackText: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("path", path ?: "")
        put("title", title)
        put("fallbackText", fallbackText)
    }

    companion object {
        @JvmStatic
        fun fromJson(o: JSONObject): RadioTrack = RadioTrack(
            o.optString("id", UUID.randomUUID().toString()),
            o.optString("path", "").ifEmpty { null },
            o.optString("title", ""),
            o.optString("fallbackText", "")
        )
    }
}

/** A simulated FM company. Intro, five ads and a station song are broadcast in a fixed
 *  order around two shuffled blocks of songs. */
class RadioStation @JvmOverloads constructor(
    var id: String = UUID.randomUUID().toString(),
    var name: String = "",
    var intro: RadioClip = RadioClip(),
    var ads: MutableList<RadioClip> = MutableList(5) { RadioClip() },
    var companySong: RadioClip = RadioClip(),
    var songs: MutableList<RadioTrack> = mutableListOf()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("intro", intro.toJson())
        val adArray = JSONArray()
        for (i in 0 until 5) {
            adArray.put((if (i < ads.size) ads[i] else RadioClip()).toJson())
        }
        put("ads", adArray)
        put("companySong", companySong.toJson())
        val songArray = JSONArray()
        for (s in songs) songArray.put(s.toJson())
        put("songs", songArray)
    }

    companion object {
        @JvmStatic
        fun fromJson(o: JSONObject): RadioStation {
            val ads = MutableList(5) { RadioClip() }
            if (o.has("ads")) {
                val arr = o.getJSONArray("ads")
                for (i in 0 until minOf(5, arr.length())) {
                    ads[i] = RadioClip.fromJson(arr.getJSONObject(i))
                }
            }
            val songs = mutableListOf<RadioTrack>()
            if (o.has("songs")) {
                val arr = o.getJSONArray("songs")
                for (i in 0 until arr.length()) songs.add(RadioTrack.fromJson(arr.getJSONObject(i)))
            }
            return RadioStation(
                o.optString("id", UUID.randomUUID().toString()),
                o.optString("name", ""),
                if (o.has("intro")) RadioClip.fromJson(o.getJSONObject("intro")) else RadioClip(),
                ads,
                if (o.has("companySong")) RadioClip.fromJson(o.getJSONObject("companySong")) else RadioClip(),
                songs
            )
        }
    }
}
