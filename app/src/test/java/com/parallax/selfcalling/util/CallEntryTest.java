package com.parallax.selfcalling.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Regression tests for call-log duration formatting. */
public class CallEntryTest {

    @Test
    public void formatsMinutesAndSeconds() {
        assertEquals("0:00", CallEntry.fmtDuration(0));
        assertEquals("0:59", CallEntry.fmtDuration(59));
        assertEquals("1:00", CallEntry.fmtDuration(60));
        assertEquals("59:59", CallEntry.fmtDuration(59 * 60 + 59));
        assertEquals("60:00", CallEntry.fmtDuration(3600));
    }

    @Test
    public void jsonRoundTripKeepsEveryField() {
        CallEntry e = new CallEntry(1234L, "in", true, 42, true, true, "rec.wav");
        CallEntry r = CallEntry.fromJson(e.toJson());
        assertEquals(e.ts, r.ts);
        assertEquals(e.kind, r.kind);
        assertEquals(e.answered, r.answered);
        assertEquals(e.durationSec, r.durationSec);
        assertEquals(e.autoAnswered, r.autoAnswered);
        assertEquals(e.video, r.video);
        assertEquals(e.recording, r.recording);
    }

    @Test
    public void legacyJsonWithoutNewFieldsStillLoads() throws Exception {
        CallEntry r = CallEntry.fromJson(new org.json.JSONObject(
                "{\"ts\":1,\"kind\":\"out\",\"answered\":false,\"duration\":0,\"auto\":false}"));
        assertEquals(1L, r.ts);
        assertEquals("out", r.kind);
        assertEquals(false, r.video);
        assertEquals(null, r.recording);
    }
}
