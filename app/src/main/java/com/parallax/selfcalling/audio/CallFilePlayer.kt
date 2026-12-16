package com.parallax.selfcalling.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Process
import java.io.File

/**
 * Plays one or more local audio files chained (in order, looping the whole
 * chain) into the call's voice path (earpiece) while a call is active.
 *
 * Files are decoded to mono 48 kHz PCM ([PcmDecoder]) and written to an
 * [AudioTrack] so every played sample can also be tapped into the call
 * recorder ([CallRecorder.onRemote]) — the recording then contains the
 * simulated remote party exactly as heard. Kotlin.
 */
object CallFilePlayer {

    private var track: AudioTrack? = null
    private var am: AudioManager? = null
    private var prevMode = 0
    private var chain: List<String> = emptyList()
    @Volatile private var running = false
    @Volatile private var pausedFlag = false
    private var worker: Thread? = null

    @Synchronized
    @JvmStatic
    fun start(ctx: Context, path: String?) {
        startFiles(ctx, if (path.isNullOrEmpty()) emptyList() else listOf(path))
    }

    @Synchronized
    @JvmStatic
    fun startFiles(ctx: Context, paths: List<String>?) {
        stopLocked()
        val valid = (paths ?: emptyList()).filter { p ->
            val f = File(p); f.exists() && f.canRead()
        }
        if (valid.isEmpty()) return
        chain = valid
        am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        am?.let {
            prevMode = it.mode
            it.mode = AudioManager.MODE_IN_COMMUNICATION
        }
        running = true
        pausedFlag = false
        val appCtx = ctx.applicationContext
        worker = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            playChain(appCtx)
        }, "selfcall-fileplayer").also { it.start() }
    }

    private fun ensureTrack(): AudioTrack? {
        track?.let { if (it.state == AudioTrack.STATE_INITIALIZED) return it }
        return try {
            val buf = AudioTrack.getMinBufferSize(
                PcmDecoder.SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(320 * 2) * 4
            val t = AudioTrack(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
                AudioFormat.Builder()
                    .setSampleRate(PcmDecoder.SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
                buf, AudioTrack.MODE_STREAM, AudioManager.AUDIO_SESSION_ID_GENERATE
            )
            if (t.state != AudioTrack.STATE_INITIALIZED) {
                // Never hand an uninitialized track to the writer: it would both
                // leak (not stored, never released) and throw on the first write.
                try { t.release() } catch (_: Exception) { }
                return null
            }
            track = t
            t.play()
            t
        } catch (_: Exception) {
            null
        }
    }

    private fun playChain(ctx: Context) {
        var index = 0
        while (running && chain.isNotEmpty()) {
            val path = chain[index % chain.size]
            index++
            val pcm = PcmDecoder.decodeToMono16k(path)
            if (pcm.isEmpty()) {
                // Skip unreadable entry; stop if nothing in the chain decodes.
                if (index >= chain.size * 2) break
                continue
            }
            val t = ensureTrack() ?: break
            var pos = 0
            val chunk = ShortArray(1280)
            while (running && pos < pcm.size) {
                if (pausedFlag) {
                    try { Thread.sleep(20) } catch (_: InterruptedException) { }
                    continue
                }
                val n = minOf(chunk.size, pcm.size - pos)
                System.arraycopy(pcm, pos, chunk, 0, n)
                CallRecorder.onRemote(chunk, n)
                // stop() may release the track from another thread while a write
                // is in flight; treat that as a normal end instead of crashing.
                val written = try {
                    t.write(chunk, 0, n)
                } catch (_: Exception) {
                    break
                }
                if (written < 0) break
                pos += n
            }
            if (!running) break
        }
    }

    /** Pauses the chain during a held call; position is preserved. */
    @Synchronized
    @JvmStatic
    fun pause() {
        pausedFlag = true
        try {
            track?.pause()
            track?.flush()
        } catch (_: Exception) { }
    }

    /** Resumes the paused chain after un-holding. */
    @Synchronized
    @JvmStatic
    fun resume() {
        pausedFlag = false
        try { track?.play() } catch (_: Exception) { }
    }

    @Synchronized
    @JvmStatic
    fun stop() = stopLocked()

    private fun stopLocked() {
        running = false
        pausedFlag = false
        worker?.let {
            try { it.join(500) } catch (_: InterruptedException) { }
        }
        worker = null
        track?.let {
            try { it.stop() } catch (_: Exception) { }
            try { it.release() } catch (_: Exception) { }
        }
        track = null
        chain = emptyList()
        am?.let {
            try { it.mode = prevMode } catch (_: Exception) { }
        }
        am = null
    }
}
