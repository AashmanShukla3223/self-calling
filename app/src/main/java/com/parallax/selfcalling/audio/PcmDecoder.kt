package com.parallax.selfcalling.audio

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Decodes an audio file to mono 48 kHz PCM16 samples (the sample rate the call
 * audio engines and the call recorder work at). Returns an empty array when the
 * file cannot be decoded. Downmixes to mono and linearly resamples to 48 kHz,
 * so music (radio voice mode) keeps its top end instead of being downsampled
 * to old telephony bandwidth.
 */
object PcmDecoder {

    const val SAMPLE_RATE = 48000

    /** Cap decoded audio at 10 minutes per file to bound memory. */
    private const val MAX_SAMPLES = SAMPLE_RATE * 600

    fun decodeToMono16k(path: String?): ShortArray {
        if (path.isNullOrEmpty()) return ShortArray(0)
        val f = File(path)
        if (!f.exists() || !f.canRead() || f.length() == 0L) return ShortArray(0)

        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var outBuf = ShortArray(1 shl 16)
        var outSize = 0
        // Resampling state, reset when the source format changes.
        var srcRate = SAMPLE_RATE
        var srcChannels = 1
        var fracPos = 0.0
        var lastSample = 0
        var haveLast = false

        fun emitMono(mono: Short) {
            if (!haveLast) {
                lastSample = mono.toInt()
                haveLast = true
                fracPos = 0.0
                return
            }
            var acc = fracPos
            while (acc >= 1.0) {
                acc -= 1.0
                if (outSize >= outBuf.size) {
                    val bigger = ShortArray(outBuf.size * 2)
                    System.arraycopy(outBuf, 0, bigger, 0, outSize)
                    outBuf = bigger
                }
                outBuf[outSize++] = lastSample.coerceIn(-32768, 32767).toShort()
                if (outSize >= MAX_SAMPLES) return
            }
            fracPos = acc + SAMPLE_RATE.toDouble() / srcRate.toDouble()
            lastSample = mono.toInt()
        }

        try {
            extractor.setDataSource(f.absolutePath)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    format = fmt
                    break
                }
            }
            if (trackIndex < 0 || format == null) return ShortArray(0)
            extractor.selectTrack(trackIndex)
            srcRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            srcChannels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 1
            if (srcRate <= 0) srcRate = SAMPLE_RATE
            if (srcChannels <= 0) srcChannels = 1

            val mime = format.getString(MediaFormat.KEY_MIME)!!
            decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(format, null, null, 0)
            decoder.start()

            val info = MediaCodec.BufferInfo()
            var sawInputEof = false
            var sawOutputEof = false
            val startNs = System.nanoTime()
            while (!sawOutputEof && outSize < MAX_SAMPLES) {
                if (System.nanoTime() - startNs > 120_000_000_000L) break // 2 min watchdog
                if (!sawInputEof) {
                    val inIdx = decoder.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = decoder.getInputBuffer(inIdx)!!
                        val n = extractor.readSampleData(inBuf, 0)
                        if (n < 0) {
                            decoder.queueInputBuffer(inIdx, 0, 0, 0,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEof = true
                        } else {
                            decoder.queueInputBuffer(inIdx, 0, n, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = decoder.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val of = decoder.outputFormat
                        if (of.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            srcRate = of.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (of.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            srcChannels = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                        if (srcRate <= 0) srcRate = SAMPLE_RATE
                        if (srcChannels <= 0) srcChannels = 1
                        haveLast = false
                    }
                    outIdx >= 0 -> {
                        val outBuf = decoder.getOutputBuffer(outIdx)!!
                        val encoding = try {
                            decoder.outputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        } catch (_: Exception) {
                            AudioFormat.ENCODING_PCM_16BIT
                        }
                        appendPcm(outBuf, info, encoding, srcChannels) { mono ->
                            emitMono(mono)
                        }
                        val eos = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                        decoder.releaseOutputBuffer(outIdx, false)
                        if (eos) sawOutputEof = true
                    }
                }
            }
        } catch (_: Exception) {
            return ShortArray(0)
        } finally {
            try { decoder?.stop() } catch (_: Exception) { }
            try { decoder?.release() } catch (_: Exception) { }
            try { extractor.release() } catch (_: Exception) { }
        }
        return outBuf.copyOf(outSize)
    }

    private fun appendPcm(
        buf: ByteBuffer,
        info: MediaCodec.BufferInfo,
        encoding: Int,
        channels: Int,
        emit: (Short) -> Unit
    ) {
        val offset = info.offset.coerceAtLeast(0)
        val size = info.size.coerceAtLeast(0)
        if (size == 0) return
        buf.position(offset)
        buf.limit((offset + size).coerceAtMost(buf.capacity()))
        val ch = channels.coerceAtLeast(1)
        when (encoding) {
            AudioFormat.ENCODING_PCM_FLOAT -> {
                val fb = buf.order(ByteOrder.nativeOrder()).asFloatBuffer()
                var sum = 0f
                var count = 0
                while (fb.hasRemaining()) {
                    sum += fb.get()
                    count++
                    if (count == ch) {
                        val v = (sum / ch * 32767f).toInt()
                        emit(v.coerceIn(-32768, 32767).toShort())
                        sum = 0f
                        count = 0
                    }
                }
            }
            AudioFormat.ENCODING_PCM_8BIT -> {
                var sum = 0
                var count = 0
                while (buf.hasRemaining()) {
                    sum += (buf.get().toInt() and 0xFF) - 128
                    count++
                    if (count == ch) {
                        emit((sum / ch * 256).coerceIn(-32768, 32767).toShort())
                        sum = 0
                        count = 0
                    }
                }
            }
            else -> { // PCM 16-bit (default) and anything wider, read as 16-bit LE
                val lb = buf.order(ByteOrder.LITTLE_ENDIAN)
                var sum = 0
                var count = 0
                while (lb.remaining() >= 2) {
                    sum += lb.short.toInt()
                    count++
                    if (count == ch) {
                        emit((sum / ch).coerceIn(-32768, 32767).toShort())
                        sum = 0
                        count = 0
                    }
                }
            }
        }
    }
}
