package com.parallax.selfcalling.audio

/**
 * Streaming linear-hold resampler to a fixed target rate.
 *
 * <p>Feeds mono PCM16 samples in and yields how many output samples to write for
 * each input. Pure Kotlin (no Android imports) so the audio math is unit-tested
 * on the JVM; [PcmDecoder] owns the MediaCodec plumbing around it.
 */
class MonoResampler(private val targetRate: Int) {

    private var srcRate = targetRate
    private var fracPos = 0.0
    private var last = 0
    private var hasLast = false
    private var emitValue = 0

    /** Changes the source rate; interpolation restarts because the format changed. */
    fun setSourceRate(rate: Int) {
        if (rate <= 0 || rate == srcRate) return
        srcRate = rate
        reset()
    }

    /** Restarts interpolation without changing the rate. */
    fun reset() {
        fracPos = 0.0
        hasLast = false
    }

    /**
     * Feeds one mono sample. Returns how many copies of [valueToEmit] to output:
     * the first sample only primes the filter and emits nothing.
     */
    fun feed(sample: Short): Int {
        if (!hasLast) {
            last = sample.toInt()
            hasLast = true
            fracPos = 0.0
            return 0
        }
        var acc = fracPos
        var count = 0
        while (acc >= 1.0) {
            acc -= 1.0
            count++
        }
        fracPos = acc + targetRate.toDouble() / srcRate
        emitValue = last
        last = sample.toInt()
        return count
    }

    /** The sample value the count returned by the last [feed] refers to. */
    fun valueToEmit(): Int = emitValue
}
