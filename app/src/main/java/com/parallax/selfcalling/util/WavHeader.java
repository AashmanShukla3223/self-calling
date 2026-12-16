package com.parallax.selfcalling.util;

/**
 * Builds the canonical 44-byte PCM WAV header written by the call recorder.
 *
 * <p>Pure Java (no Android imports), unit-tested: a wrong field here produces a
 * file that players refuse to open, which is exactly the kind of silent data
 * corruption a regression test should catch.
 */
public final class WavHeader {

    /** Canonical PCM header size in bytes. */
    public static final int SIZE = 44;

    private WavHeader() {
    }

    /** Header for little-endian PCM16 data of [dataSize] bytes. */
    public static byte[] build(int sampleRate, int channels, int bitsPerSample, long dataSize) {
        int ch = Math.max(channels, 1);
        int bits = Math.max(bitsPerSample, 8);
        long size = Math.max(dataSize, 0L);
        long blockAlign = (long) ch * bits / 8;
        long byteRate = (long) sampleRate * blockAlign;
        // RIFF sizes are 32-bit; clamp instead of overflowing into a negative size.
        int data32 = (int) Math.min(size, Integer.MAX_VALUE - 36L);
        int riff32 = 36 + data32;

        byte[] out = new byte[SIZE];
        int p = 0;
        p = ascii(out, p, "RIFF");
        p = le32(out, p, riff32);
        p = ascii(out, p, "WAVE");
        p = ascii(out, p, "fmt ");
        p = le32(out, p, 16);              // fmt chunk size
        p = le16(out, p, 1);               // PCM
        p = le16(out, p, ch);
        p = le32(out, p, sampleRate);
        p = le32(out, p, (int) byteRate);
        p = le16(out, p, (int) blockAlign);
        p = le16(out, p, bits);
        p = ascii(out, p, "data");
        le32(out, p, data32);
        return out;
    }

    private static int ascii(byte[] out, int p, String s) {
        for (int i = 0; i < s.length(); i++) out[p++] = (byte) s.charAt(i);
        return p;
    }

    private static int le32(byte[] out, int p, int v) {
        out[p++] = (byte) (v & 0xFF);
        out[p++] = (byte) ((v >> 8) & 0xFF);
        out[p++] = (byte) ((v >> 16) & 0xFF);
        out[p++] = (byte) ((v >> 24) & 0xFF);
        return p;
    }

    private static int le16(byte[] out, int p, int v) {
        out[p++] = (byte) (v & 0xFF);
        out[p++] = (byte) ((v >> 8) & 0xFF);
        return p;
    }
}
