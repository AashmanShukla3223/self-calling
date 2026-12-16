package com.parallax.selfcalling.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Regression tests for the recorded-WAV header: a wrong field makes the file unplayable. */
public class WavHeaderTest {

    private static String tag(byte[] h, int off) {
        return new String(new byte[]{h[off], h[off + 1], h[off + 2], h[off + 3]});
    }

    private static int le32(byte[] h, int off) {
        return (h[off] & 0xFF) | (h[off + 1] & 0xFF) << 8
                | (h[off + 2] & 0xFF) << 16 | (h[off + 3] & 0xFF) << 24;
    }

    private static int le16(byte[] h, int off) {
        return (h[off] & 0xFF) | (h[off + 1] & 0xFF) << 8;
    }

    @Test
    public void mono48kHeaderHasEveryField() {
        byte[] h = WavHeader.build(48000, 1, 16, 96000);
        assertEquals(WavHeader.SIZE, h.length);
        assertEquals("RIFF", tag(h, 0));
        assertEquals(36 + 96000, le32(h, 4));
        assertEquals("WAVE", tag(h, 8));
        assertEquals("fmt ", tag(h, 12));
        assertEquals(16, le32(h, 16));
        assertEquals(1, le16(h, 20));       // PCM
        assertEquals(1, le16(h, 22));       // mono
        assertEquals(48000, le32(h, 24));   // sample rate
        assertEquals(96000, le32(h, 28));   // byte rate = rate * channels * bits/8
        assertEquals(2, le16(h, 32));       // block align
        assertEquals(16, le16(h, 34));      // bits
        assertEquals("data", tag(h, 36));
        assertEquals(96000, le32(h, 40));
    }

    @Test
    public void stereo44kHeaderComputesRatesFromChannelsAndBits() {
        byte[] h = WavHeader.build(44100, 2, 16, 17640);
        assertEquals(2, le16(h, 22));
        assertEquals(44100, le32(h, 24));
        assertEquals(44100 * 4, le32(h, 28));
        assertEquals(4, le16(h, 32));
        assertEquals(17640, le32(h, 40));
    }

    @Test
    public void emptyRecordingStillHasAValidHeader() {
        byte[] h = WavHeader.build(48000, 1, 16, 0);
        assertEquals(36, le32(h, 4));
        assertEquals(0, le32(h, 40));
    }

    @Test
    public void negativeSizesAreClamped() {
        byte[] h = WavHeader.build(48000, 1, 16, -5);
        assertEquals(36, le32(h, 4));
        assertEquals(0, le32(h, 40));
    }
}
