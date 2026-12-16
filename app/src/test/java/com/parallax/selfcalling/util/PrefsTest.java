package com.parallax.selfcalling.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.parallax.selfcalling.testutil.FakeContext;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Regression tests for preference storage: defaults, round-trips, clamping. */
public class PrefsTest {

    private FakeContext ctx;

    @Before
    public void setUp() {
        ctx = new FakeContext();
    }

    @Test
    public void seedsDefaultPresetsWhenNothingIsStored() {
        List<Preset> presets = Prefs.presets(ctx);
        assertEquals(6, presets.size());
        assertEquals("You", presets.get(0).name);
        assertEquals("1234567890", presets.get(0).number);
    }

    @Test
    public void savesAndReloadsEveryPresetField() {
        Preset p = new Preset("Alice", "+15551234567", Preset.VOICE_FILE,
                "/audio/a.wav", Arrays.asList("/audio/a.wav", "/audio/b.wav"),
                true, "In a meeting", "meeting");
        Prefs.savePresets(ctx, Collections.singletonList(p));

        List<Preset> loaded = Prefs.presets(ctx);
        assertEquals(1, loaded.size());
        Preset r = loaded.get(0);
        assertEquals("Alice", r.name);
        assertEquals("+15551234567", r.number);
        assertEquals(Preset.VOICE_FILE, r.voice);
        assertEquals("/audio/a.wav", r.voiceFile);
        assertEquals(Arrays.asList("/audio/a.wav", "/audio/b.wav"), r.chainedFiles());
        assertTrue(r.video);
        assertEquals("In a meeting", r.smsAutoReplyMessage);
        assertEquals("meeting", r.smsAutoReplyKeyword);
    }

    @Test
    public void oneMalformedPresetDoesNotDiscardTheOthers() {
        ctx.prefs("selfcall").edit().putString("presets",
                "[{\"name\":\"Good\",\"number\":\"1\"},{\"name\":5},42]").apply();
        List<Preset> loaded = Prefs.presets(ctx);
        assertEquals(1, loaded.size());
        assertEquals("Good", loaded.get(0).name);
    }

    @Test
    public void activeIndexIsClampedToThePresetList() {
        Prefs.savePresets(ctx, Arrays.asList(new Preset("A", "1"), new Preset("B", "2")));
        ctx.prefs("selfcall").edit().putInt("active_preset", 99).apply();
        assertEquals(1, Prefs.activeIndex(ctx));
        ctx.prefs("selfcall").edit().putInt("active_preset", -7).apply();
        assertEquals(0, Prefs.activeIndex(ctx));
    }

    @Test
    public void callTimingDefaultsMatchTheDocumentedBehaviour() {
        assertEquals(2000, Prefs.connectDelayMs(ctx));
        assertEquals(-1, Prefs.autoEndSec(ctx));
        assertEquals(-1, Prefs.autoAnswerDelay(ctx));
        assertEquals(0, Prefs.incomingDelaySec(ctx));
        assertEquals(45, Prefs.ringTimeoutSec(ctx));
        assertTrue(Prefs.dialingTone(ctx));
        assertTrue(Prefs.connectTone(ctx));
        assertTrue(Prefs.endTone(ctx));
        assertFalse(Prefs.callRecordingEnabled(ctx));
        assertFalse(Prefs.smsAutoReplyEnabled(ctx));
        assertEquals("", Prefs.smsAutoReplyMessage(ctx));
    }

    @Test
    public void callTimingValuesPersist() {
        Prefs.setConnectDelayMs(ctx, 10_000);
        Prefs.setAutoEndSec(ctx, 60);
        Prefs.setAutoAnswerDelay(ctx, 3);
        Prefs.setIncomingDelaySec(ctx, 300);
        Prefs.setRingTimeoutSec(ctx, 30);
        Prefs.setDialingTone(ctx, false);
        Prefs.setConnectTone(ctx, false);
        Prefs.setEndTone(ctx, false);
        Prefs.setCallRecordingEnabled(ctx, true);
        Prefs.setSmsAutoReplyEnabled(ctx, true);
        Prefs.setSmsAutoReplyMessage(ctx, "  busy  ");

        assertEquals(10_000, Prefs.connectDelayMs(ctx));
        assertEquals(60, Prefs.autoEndSec(ctx));
        assertEquals(3, Prefs.autoAnswerDelay(ctx));
        assertEquals(300, Prefs.incomingDelaySec(ctx));
        assertEquals(30, Prefs.ringTimeoutSec(ctx));
        assertFalse(Prefs.dialingTone(ctx));
        assertFalse(Prefs.connectTone(ctx));
        assertFalse(Prefs.endTone(ctx));
        assertTrue(Prefs.callRecordingEnabled(ctx));
        assertTrue(Prefs.smsAutoReplyEnabled(ctx));
        assertEquals("busy", Prefs.smsAutoReplyMessage(ctx));
    }

    @Test
    public void brandingIsTrimmedAndPersisted() {
        Prefs.setBranding(ctx, "  My Brand  ");
        assertEquals("My Brand", Prefs.branding(ctx));
    }
}
