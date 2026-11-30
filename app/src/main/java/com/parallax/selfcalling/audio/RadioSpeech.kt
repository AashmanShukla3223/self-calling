package com.parallax.selfcalling.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.util.Locale

/** Renders a user-supplied fallback line into a WAV file. Used only when an FM slot has no
 *  readable audio file, so normal playback is entirely file-driven. */
object RadioSpeech {

    /** Java-friendly result callback. */
    interface Callback {
        fun onResult(ok: Boolean)
    }

    @JvmStatic
    fun synthesize(ctx: Context, text: String, out: File, cb: Callback) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            cb.onResult(false)
            return
        }
        if (out.exists() && out.length() > 0) {
            cb.onResult(true)
            return
        }
        val app = ctx.applicationContext
        var finished = false
        fun finish(ok: Boolean) {
            if (!finished) {
                finished = true
                cb.onResult(ok)
            }
        }
        try {
            var engine: TextToSpeech? = null
            engine = TextToSpeech(app) { status ->
                if (status != TextToSpeech.SUCCESS) {
                    finish(false)
                    return@TextToSpeech
                }
                val tts = engine
                if (tts == null) {
                    finish(false)
                    return@TextToSpeech
                }
                tts.setLanguage(Locale.getDefault())
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        finish(true)
                        tts.shutdown()
                    }
                    override fun onError(utteranceId: String?) {
                        finish(false)
                        tts.shutdown()
                    }
                })
                val res = tts.synthesizeToFile(clean, Bundle(), out, "radio_fallback")
                if (res != TextToSpeech.SUCCESS) {
                    finish(false)
                    tts.shutdown()
                }
            }
        } catch (_: Exception) {
            finish(false)
        }
    }

    /** Deletes cached speech for one station so it can be regenerated. */
    @JvmStatic
    fun clearCached(ctx: Context, stationId: String) {
        val dir = File(ctx.filesDir, "radio/$stationId")
        val files = dir.listFiles { f -> f.name.startsWith("tts_") && f.name.endsWith(".wav") }
        files?.forEach { it.delete() }
    }
}
