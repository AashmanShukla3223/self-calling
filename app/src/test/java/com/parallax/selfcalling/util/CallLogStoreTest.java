package com.parallax.selfcalling.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.parallax.selfcalling.testutil.FakeContext;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

/** Regression tests for the self-call history store (newest first, capped). */
public class CallLogStoreTest {

    private FakeContext ctx;

    @Before
    public void setUp() {
        ctx = new FakeContext();
    }

    private static CallEntry entry(long ts, String kind) {
        return new CallEntry(ts, kind, true, 5, false);
    }

    @Test
    public void newestEntriesComeFirst() {
        CallLogStore.add(ctx, entry(100, "in"));
        CallLogStore.add(ctx, entry(200, "out"));

        List<CallEntry> all = CallLogStore.all(ctx);
        assertEquals(2, all.size());
        assertEquals(200, all.get(0).ts);
        assertEquals(100, all.get(1).ts);
    }

    @Test
    public void keepsOnlyTheNewestHundred() {
        for (int i = 0; i < 105; i++) {
            CallLogStore.add(ctx, entry(i, "in"));
        }
        List<CallEntry> all = CallLogStore.all(ctx);
        assertEquals(100, all.size());
        assertEquals(104, all.get(0).ts);
        assertEquals(5, all.get(99).ts);
    }

    @Test
    public void malformedEntriesAreSkipped() {
        ctx.prefs("selfcall").edit().putString("call_log",
                "[{\"ts\":1,\"kind\":\"in\",\"answered\":true,\"duration\":1,\"auto\":false},"
                        + "{},42]").apply();
        assertEquals(1, CallLogStore.all(ctx).size());
    }

    @Test
    public void clearRemovesEverything() {
        CallLogStore.add(ctx, entry(1, "in"));
        CallLogStore.clear(ctx);
        assertTrue(CallLogStore.all(ctx).isEmpty());
    }
}
