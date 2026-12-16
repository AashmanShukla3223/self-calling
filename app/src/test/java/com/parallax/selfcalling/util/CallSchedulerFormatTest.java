package com.parallax.selfcalling.util;

import static org.junit.Assert.assertEquals;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Locale;

/** Regression tests for the pending-call countdown labels. */
public class CallSchedulerFormatTest {

    private Locale saved;

    @Before
    public void pinLocale() {
        saved = Locale.getDefault();
        Locale.setDefault(Locale.US);
    }

    @After
    public void restoreLocale() {
        Locale.setDefault(saved);
    }

    @Test
    public void formatsSeconds() {
        assertEquals("in 0s", CallScheduler.fmtLeft(0));
        assertEquals("in 0s", CallScheduler.fmtLeft(-5000));
        assertEquals("in 1s", CallScheduler.fmtLeft(1));
        assertEquals("in 1s", CallScheduler.fmtLeft(999));
        assertEquals("in 1s", CallScheduler.fmtLeft(1000));
        assertEquals("in 59s", CallScheduler.fmtLeft(59_000));
    }

    @Test
    public void formatsMinutes() {
        assertEquals("in 1min 00s", CallScheduler.fmtLeft(59_001));
        assertEquals("in 1min 05s", CallScheduler.fmtLeft(65_000));
        assertEquals("in 59min 59s", CallScheduler.fmtLeft((59 * 60 + 59) * 1000L));
    }

    @Test
    public void formatsHours() {
        assertEquals("in 1h 00min 00s", CallScheduler.fmtLeft(3_600_000));
        assertEquals("in 2h 05min 09s",
                CallScheduler.fmtLeft((2 * 3600 + 5 * 60 + 9) * 1000L));
    }
}
