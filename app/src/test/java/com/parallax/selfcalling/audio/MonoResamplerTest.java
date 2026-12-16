package com.parallax.selfcalling.audio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** Regression tests for the audio resampling math (48 kHz call pipeline). */
public class MonoResamplerTest {

    /** Feeds a ramp and collects every emitted sample. */
    private static List<Integer> run(MonoResampler r, int inputCount) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < inputCount; i++) {
            int count = r.feed((short) (i * 10));
            for (int j = 0; j < count; j++) out.add(r.valueToEmit());
        }
        return out;
    }

    @Test
    public void firstSampleOnlyPrimes() {
        MonoResampler r = new MonoResampler(48000);
        assertEquals(0, r.feed((short) 1234));
    }

    @Test
    public void sameRateEmitsOnePerInputAfterPriming() {
        List<Integer> out = run(new MonoResampler(48000), 5);
        // 5 inputs: the first primes, the second sets frac=1, then one output each.
        assertEquals(3, out.size());
        assertEquals(Integer.valueOf(10), out.get(0));
        assertEquals(Integer.valueOf(20), out.get(1));
        assertEquals(Integer.valueOf(30), out.get(2));
    }

    @Test
    public void halfRateUpsamplesTwofold() {
        int n48 = run(new MonoResampler(48000), 101).size();
        MonoResampler r = new MonoResampler(48000);
        r.setSourceRate(24000);
        int n24 = run(r, 101).size();
        assertEquals("24 kHz must produce exactly twice the 48 kHz samples",
                n48 * 2, n24);
    }

    @Test
    public void doubleRateDownsamplesByHalf() {
        MonoResampler at48 = new MonoResampler(48000);
        MonoResampler at96 = new MonoResampler(48000);
        at96.setSourceRate(96000);
        int n48 = run(at48, 101).size();
        int n96 = run(at96, 101).size();
        assertTrue("96 kHz must produce fewer samples than 48 kHz", n96 < n48);
        assertTrue("96 kHz must keep roughly half the samples",
                Math.abs(n96 - n48 / 2) <= 2);
    }

    @Test
    public void exactDownsampleTrace() {
        MonoResampler r = new MonoResampler(48000);
        r.setSourceRate(96000);
        List<Integer> out = new ArrayList<>();
        int[] in = {10, 20, 30, 40};
        for (int v : in) {
            int count = r.feed((short) v);
            for (int j = 0; j < count; j++) out.add(r.valueToEmit());
        }
        assertEquals(1, out.size());
        assertEquals(Integer.valueOf(30), out.get(0));
    }

    @Test
    public void rateChangeRestartsInterpolation() {
        MonoResampler r = new MonoResampler(48000);
        run(r, 3);
        r.setSourceRate(24000);
        assertEquals(0, r.feed((short) 7)); // primes again after the format change
    }

    @Test
    public void ignoresInvalidRates() {
        MonoResampler r = new MonoResampler(48000);
        run(r, 3);
        r.setSourceRate(0);
        r.setSourceRate(-1);
        assertEquals(1, r.feed((short) 5)); // unchanged 48 kHz behavior continues
    }
}
