package com.parallax.selfcalling.audio

import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Records an answered self-call the way a native dialer's call recorder does:
 * your microphone and the simulated remote party are mixed into one WAV file
 * (mono, 48 kHz) under the app's private `recordings/` folder.
 *
 * Audio arrives as taps from the engines that own it — [LoopbackEngine] pushes
 * microphone PCM, the file player pushes remote PCM, and for radio voice the
 * current segment file is decoded here and fed in on the same clock
 * ([setRemoteFile]). Recording pauses while a call is on hold, like a real
 * dialer recording, and stops when the last call ends. One recording covers a
 * whole (possibly conferenced) call session.
 *
 * Android exposes no public API for a ConnectionService to enable the native
 * dialer's own Record button (verified against the SDK: `Connection` has no
 * recording capability or property), so this in-app recorder is the path that
 * works on every dialer.
 */
object CallRecorder {

    const val SAMPLE_RATE = PcmDecoder.SAMPLE_RATE
    private const val CHUNK = SAMPLE_RATE / 50 // 20 ms
    private const val QUEUE_CAPACITY = 200 // ~4 s per side

    @Volatile private var recording = false
    @Volatile private var paused = false
    @Volatile private var currentFile: File? = null
    @Volatile private var lastCompletedName: String? = null
    @Volatile private var lastCompletedAt = 0L

    private val micQueue = ArrayBlockingQueue<ShortArray>(QUEUE_CAPACITY)
    private val remoteQueue = ArrayBlockingQueue<ShortArray>(QUEUE_CAPACITY)
    private var worker: Thread? = null
    private var stream: FileOutputStream? = null
    private var samplesWritten = 0L
    @Volatile private var peak = 0

    // Remote-file feeder (radio voice): generation invalidates stale work.
    @Volatile private var feederGeneration = 0
    @Volatile private var feederPaused = false
    private var feeder: Thread? = null

    @JvmStatic
    fun recordingsDir(ctx: Context): File {
        val dir = File(ctx.filesDir, "recordings")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /** All finished recordings, newest first. */
    @JvmStatic
    fun listRecordings(ctx: Context): List<File> =
        (recordingsDir(ctx).listFiles()
            ?.filter { it.isFile && it.name.endsWith(".wav") }
            ?: emptyList()).sortedByDescending { it.lastModified() }

    @Synchronized
    @JvmStatic
    fun isRecording(): Boolean = recording

    /**
     * Starts recording if enabled by the [com.parallax.selfcalling.util.Prefs]
     * toggle and the microphone permission is granted. No-op when a recording
     * is already running (call swap / merge keep one continuous file).
     */
    @Synchronized
    @JvmStatic
    fun startIfEnabled(ctx: Context, label: String?): Boolean {
        if (recording) return true
        if (!com.parallax.selfcalling.util.Prefs.callRecordingEnabled(ctx)) return false
        return start(ctx, label)
    }

    /**
     * Starts recording. Returns false (recording nothing) when the microphone
     * permission is missing/revoked or the device has no microphone — callers
     * must not report recording as active in that case.
     */
    @Synchronized
    fun start(ctx: Context, label: String?): Boolean {
        if (recording) return true
        if (ctx.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            android.util.Log.w("CallRecorder", "RECORD_AUDIO not granted; not recording")
            return false
        }
        if (!ctx.packageManager.hasSystemFeature(
                android.content.pm.PackageManager.FEATURE_MICROPHONE)) {
            android.util.Log.w("CallRecorder", "No microphone feature; not recording")
            return false
        }
        try {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val slug = (label ?: "")
                .replace(Regex("[^A-Za-z0-9]+"), "_")
                .trim('_')
                .take(24)
            val name = if (slug.isEmpty()) "call_$stamp.wav" else "${slug}_$stamp.wav"
            val file = File(recordingsDir(ctx.applicationContext), name)
            val fos = FileOutputStream(file)
            fos.write(ByteArray(44)) // placeholder header, patched on stop
            stream = fos
            currentFile = file
            samplesWritten = 0
            peak = 0
            micQueue.clear()
            remoteQueue.clear()
            lastCompletedName = null
            paused = false
            recording = true
            worker = Thread({ mixLoop() }, "selfcall-recorder").also { it.start() }
            return true
        } catch (e: Exception) {
            android.util.Log.w("CallRecorder", "Failed to start recording: ${e.message}")
            cleanupStream()
            currentFile?.delete()
            currentFile = null
            recording = false
            return false
        }
    }

    /** Pauses mixing (call on hold). Incoming PCM is dropped, not buffered. */
    @Synchronized
    @JvmStatic
    fun pause() {
        if (!recording) return
        paused = true
        micQueue.clear()
        remoteQueue.clear()
    }

    @Synchronized
    @JvmStatic
    fun resume() {
        if (!recording) return
        paused = false
    }

    /** Stops, patches the WAV header and keeps the file if it captured audio. */
    @Synchronized
    @JvmStatic
    fun stop() {
        if (!recording) return
        recording = false
        feederGeneration++
        try { worker?.join(1500) } catch (_: InterruptedException) { }
        worker = null
        try { feeder?.join(500) } catch (_: InterruptedException) { }
        feeder = null
        cleanupStream()
        val file = currentFile
        currentFile = null
        if (file != null && samplesWritten >= SAMPLE_RATE / 10 && peak > 0) {
            patchHeader(file, samplesWritten)
            lastCompletedName = file.name
            // Callers pass the connection's SystemClock.elapsedRealtime() start,
            // so record the same clock here (not wall time, which never matches).
            lastCompletedAt = SystemClock.elapsedRealtime()
        } else {
            file?.delete()
        }
        samplesWritten = 0
    }

    /** Name of the recording finished most recently, consumed once by the call log. */
    @Synchronized
    @JvmStatic
    fun takeLastCompleted(sinceMs: Long): String? {
        val name = lastCompletedName
        if (name != null && lastCompletedAt >= sinceMs) {
            lastCompletedName = null
            return name
        }
        return null
    }

    // ---- taps used by the audio engines ----

    @JvmStatic
    fun onMic(pcm: ShortArray, count: Int) = offer(micQueue, pcm, count)

    @JvmStatic
    fun onRemote(pcm: ShortArray, count: Int) = offer(remoteQueue, pcm, count)

    private fun offer(q: ArrayBlockingQueue<ShortArray>, pcm: ShortArray, count: Int) {
        if (!recording || paused) return
        val n = count.coerceIn(0, pcm.size)
        if (n == 0) return
        val copy = pcm.copyOf(n)
        if (!q.offer(copy)) {
            q.poll()
            q.offer(copy)
        }
    }

    // ---- radio remote feeder ----

    /** Feeds [path] as the remote party, in real time, until replaced/cleared. */
    @Synchronized
    fun setRemoteFile(path: String?) {
        feederGeneration++
        feederPaused = false
        if (path.isNullOrEmpty() || !recording) return
        val gen = feederGeneration
        feeder = Thread({
            val pcm = PcmDecoder.decodeToMono16k(path)
            var pos = 0
            var due = SystemClock.elapsedRealtime()
            while (gen == feederGeneration && pos < pcm.size) {
                if (!recording) break
                if (paused || feederPaused) {
                    due = SystemClock.elapsedRealtime()
                    try { Thread.sleep(20) } catch (_: InterruptedException) { break }
                    continue
                }
                val now = SystemClock.elapsedRealtime()
                if (now < due) {
                    try { Thread.sleep((due - now).coerceAtMost(50)) }
                    catch (_: InterruptedException) { break }
                    continue
                }
                val n = minOf(CHUNK, pcm.size - pos)
                offer(remoteQueue, pcm.copyOfRange(pos, pos + n), n)
                pos += n
                due += 20
                if (due < now - 100) due = now // fell behind: resync, don't burst
            }
        }, "selfcall-recorder-feeder").also { it.start() }
    }

    @Synchronized
    @JvmStatic
    fun setRemotePaused(pausedFlag: Boolean) {
        feederPaused = pausedFlag
    }

    @Synchronized
    @JvmStatic
    fun clearRemoteFile() {
        feederGeneration++
    }

    // ---- internals ----

    private class ChunkSource(private val q: ArrayBlockingQueue<ShortArray>) {
        private var carry: ShortArray? = null
        private var carryPos = 0

        fun clear() {
            q.clear()
            carry = null
            carryPos = 0
        }

        /** Fills [out] (up to its size) from the queue; returns samples filled. */
        fun fill(out: ShortArray, waitMs: Long): Int {
            var filled = 0
            var first = true
            while (filled < out.size) {
                val c = carry
                if (c != null && carryPos < c.size) {
                    val n = minOf(out.size - filled, c.size - carryPos)
                    System.arraycopy(c, carryPos, out, filled, n)
                    carryPos += n
                    filled += n
                    if (carryPos >= c.size) {
                        carry = null
                        carryPos = 0
                    }
                    continue
                }
                val next = try {
                    q.poll(if (first) waitMs else 0, TimeUnit.MILLISECONDS)
                } catch (_: InterruptedException) {
                    null
                }
                first = false
                if (next == null) break
                carry = next
                carryPos = 0
            }
            return filled
        }
    }

    private fun mixLoop() {
        val mic = ChunkSource(micQueue)
        val remote = ChunkSource(remoteQueue)
        val micBuf = ShortArray(CHUNK)
        val remBuf = ShortArray(CHUNK)
        val mixBuf = ShortArray(CHUNK)
        val bytes = ByteArray(CHUNK * 2)
        while (recording) {
            if (paused) {
                mic.clear()
                remote.clear()
                try { Thread.sleep(20) } catch (_: InterruptedException) { }
                continue
            }
            val m = mic.fill(micBuf, 15)
            val r = remote.fill(remBuf, 0)
            val n = CHUNK
            for (i in 0 until n) {
                val mv = if (i < m) micBuf[i].toInt() else 0
                val rv = if (i < r) remBuf[i].toInt() else 0
                val v = (mv + rv).coerceIn(-32768, 32767)
                mixBuf[i] = v.toShort()
                val a = if (v < 0) -v else v
                if (a > peak) peak = a
            }
            var bi = 0
            for (s in mixBuf) {
                bytes[bi++] = (s.toInt() and 0xFF).toByte()
                bytes[bi++] = ((s.toInt() shr 8) and 0xFF).toByte()
            }
            try {
                stream?.write(bytes)
                samplesWritten += n
            } catch (_: Exception) {
                break
            }
        }
    }

    private fun cleanupStream() {
        try { stream?.flush() } catch (_: Exception) { }
        try { stream?.close() } catch (_: Exception) { }
        stream = null
    }

    private fun patchHeader(file: File, samples: Long) {
        val dataSize = samples * 2
        try {
            RandomAccessFile(file, "rw").use { raf ->
                raf.seek(0)
                val out = java.io.ByteArrayOutputStream()
                fun str(s: String) { out.write(s.toByteArray(Charsets.US_ASCII)) }
                fun u32(v: Int) {
                    out.write(v and 0xFF); out.write((v shr 8) and 0xFF)
                    out.write((v shr 16) and 0xFF); out.write((v shr 24) and 0xFF)
                }
                fun u16(v: Int) {
                    out.write(v and 0xFF); out.write((v shr 8) and 0xFF)
                }
                str("RIFF"); u32((36 + dataSize).toInt()); str("WAVE")
                str("fmt "); u32(16); u16(1); u16(1)
                u32(SAMPLE_RATE); u32(SAMPLE_RATE * 2); u16(2); u16(16)
                str("data"); u32(dataSize.toInt())
                raf.write(out.toByteArray())
            }
        } catch (_: Exception) {
        }
    }
}
