package com.parallax.selfcalling.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** Regression tests for identity-preset JSON persistence. */
public class PresetJsonTest {

    @Test
    public void roundTripKeepsEveryField() {
        Preset p = new Preset("Alice", "+15551234567", Preset.VOICE_FILE,
                "/a.wav", Arrays.asList("/a.wav", "/b.wav"), true, "busy", "kw");
        Preset r = Preset.fromJson(p.toJson());

        assertEquals("Alice", r.name);
        assertEquals("+15551234567", r.number);
        assertEquals(Preset.VOICE_FILE, r.voice);
        assertEquals("/a.wav", r.voiceFile);
        assertEquals(Arrays.asList("/a.wav", "/b.wav"), r.chainedFiles());
        assertTrue(r.video);
        assertEquals("busy", r.smsAutoReplyMessage);
        assertEquals("kw", r.smsAutoReplyKeyword);
    }

    @Test
    public void minimalJsonUsesSafeDefaults() throws Exception {
        Preset r = Preset.fromJson(new JSONObject("{\"name\":\"A\",\"number\":\"1\"}"));

        assertEquals(Preset.VOICE_MIC, r.voice);
        assertFalse(r.video);
        assertNull(r.smsAutoReplyMessage);
        assertEquals("", r.smsAutoReplyKeyword);
        assertTrue(r.chainedFiles().isEmpty());
    }

    @Test
    public void chainedFilesPrefersTheListAndFallsBackToTheSingleFile() {
        Preset single = new Preset("A", "1", Preset.VOICE_FILE, "/a.wav");
        assertEquals(Collections.singletonList("/a.wav"), single.chainedFiles());

        Preset emptyList = new Preset("A", "1", Preset.VOICE_FILE, "/a.wav",
                Collections.emptyList());
        assertEquals(Collections.singletonList("/a.wav"), emptyList.chainedFiles());

        Preset multi = new Preset("A", "1", Preset.VOICE_FILE, "/a.wav",
                Arrays.asList("/b.wav", "/c.wav"));
        assertEquals(Arrays.asList("/b.wav", "/c.wav"), multi.chainedFiles());
    }
}
