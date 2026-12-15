package com.parallax.selfcalling.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Regression tests for multipart SMS result aggregation. */
public class SmsPartTrackerTest {

    @Test
    public void aggregatesPartsUntilComplete() {
        String state = SmsPartTracker.record("", 0, 3, true);
        assertEquals("100", state);
        assertFalse(SmsPartTracker.isComplete(state));

        state = SmsPartTracker.record(state, 2, 3, true);
        assertEquals("101", state);
        assertFalse(SmsPartTracker.isComplete(state));

        state = SmsPartTracker.record(state, 1, 3, true);
        assertEquals("111", state);
        assertTrue(SmsPartTracker.isComplete(state));
        assertTrue(SmsPartTracker.isSuccess(state));
    }

    @Test
    public void oneFailedPartMakesTheMessageFail() {
        String state = SmsPartTracker.record("", 0, 2, true);
        state = SmsPartTracker.record(state, 1, 2, false);
        assertEquals("12", state);
        assertTrue(SmsPartTracker.hasFailure(state));
        assertFalse(SmsPartTracker.isSuccess(state));
    }

    @Test
    public void failureForAPartIsFinal() {
        String state = SmsPartTracker.record("", 1, 2, false);
        state = SmsPartTracker.record(state, 1, 2, true);
        assertEquals("02", state);
        assertFalse(SmsPartTracker.isSuccess(state));
    }

    @Test
    public void ignoresOutOfRangeParts() {
        assertEquals("", SmsPartTracker.record("", -1, 3, true));
        assertEquals("", SmsPartTracker.record("", 3, 3, true));
        assertEquals("", SmsPartTracker.record("", 0, 0, true));
    }

    @Test
    public void toleratesShortOrCorruptStates() {
        assertEquals("11", SmsPartTracker.record("1", 1, 2, true));
        assertEquals("10", SmsPartTracker.record("x", 0, 2, true));
        assertFalse(SmsPartTracker.isComplete(""));
        assertFalse(SmsPartTracker.isComplete(null));
    }
}
