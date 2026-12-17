package com.parallax.selfcalling.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.parallax.selfcalling.testutil.FakeContext;

import org.json.JSONArray;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/**
 * Regression tests for pending-call bookkeeping: persistence, de-duplication,
 * exactly-once claiming and boot restore, without AlarmManager or Telecom.
 */
public class CallSchedulerTest {

    private FakeContext ctx;

    @Before
    public void setUp() {
        ctx = new FakeContext();
    }

    private static Preset preset(String name, String number) {
        return new Preset(name, number);
    }

    private JSONArray stored() throws Exception {
        return new JSONArray(ctx.prefs("selfcall").getString("incoming_pending", "[]"));
    }

    private void store(String raw) {
        ctx.prefs("selfcall").edit().putString("incoming_pending", raw).apply();
    }

    private static String entry(int id, long at, String name) {
        return "{\"id\":" + id + ",\"at\":" + at
                + ",\"preset\":{\"name\":\"" + name + "\",\"number\":\"+15550001\"}"
                + ",\"ringTimeout\":-1}";
    }

    @Test
    public void schedulesAndReportsOnePendingCall() throws Exception {
        long at = System.currentTimeMillis() + 600_000;
        CallScheduler.fireIncomingAt(ctx, at, preset("Alice", "+15550001"), 30);

        assertEquals(1, CallScheduler.pendingCount(ctx));
        assertEquals(at, CallScheduler.pendingAt(ctx));
        assertEquals("Alice", CallScheduler.pendingPreset(ctx).name);
        assertEquals(30, stored().getJSONObject(0).getInt("ringTimeout"));
    }

    @Test
    public void schedulingAnotherCallKeepsTheFirst() {
        long now = System.currentTimeMillis();
        CallScheduler.fireIncomingAt(ctx, now + 600_000, preset("Alice", "1"), -1);
        CallScheduler.fireIncomingAt(ctx, now + 1_200_000, preset("Bob", "2"), -1);

        assertEquals(2, CallScheduler.pendingCount(ctx));
        assertEquals(now + 600_000, CallScheduler.pendingAt(ctx));
        assertEquals("Alice", CallScheduler.pendingPreset(ctx).name);
    }

    @Test
    public void longWaitDoesNotStartTheCountdownService() {
        CallScheduler.fireIncomingAt(ctx, System.currentTimeMillis() + 181_000,
                preset("Alice", "1"), -1);
        assertEquals(1, CallScheduler.pendingCount(ctx));
        assertEquals(0, ctx.startedServices().size());
    }

    @Test
    public void timeInThePastRingsImmediatelyWithoutPendingEntry() {
        CallScheduler.fireIncomingAt(ctx, System.currentTimeMillis() - 1_000,
                preset("Alice", "1"), -1);
        assertEquals(0, CallScheduler.pendingCount(ctx));
        assertEquals(0L, CallScheduler.pendingAt(ctx));
    }

    @Test
    public void claimFiresExactlyOnce() throws Exception {
        CallScheduler.fireIncomingAt(ctx, System.currentTimeMillis() + 600_000,
                preset("Alice", "1"), -1);
        int id = stored().getJSONObject(0).getInt("id");

        assertTrue(CallScheduler.claimFired(ctx, id));
        assertFalse(CallScheduler.claimFired(ctx, id));
        assertEquals(0, CallScheduler.pendingCount(ctx));
    }

    @Test
    public void legacyNegativeIdsAlwaysClaim() {
        assertTrue(CallScheduler.claimFired(ctx, -1));
        assertTrue(CallScheduler.claimFired(ctx, -2));
    }

    @Test
    public void restoreAfterBootDropsStaleEntriesAndKeepsFutureOnes() {
        long now = System.currentTimeMillis();
        store("[" + entry(1, now - 10_000, "Past") + ","
                + entry(2, now + 600_000, "Future") + "]");

        assertEquals(1, CallScheduler.restoreAfterBoot(ctx));
        assertEquals(1, CallScheduler.pendingCount(ctx));
        assertEquals(now + 600_000, CallScheduler.pendingAt(ctx));
        assertEquals("Future", CallScheduler.pendingPreset(ctx).name);
        // Idempotent: a repeated boot broadcast must not lose the future call.
        assertEquals(1, CallScheduler.restoreAfterBoot(ctx));
    }

    @Test
    public void malformedEntriesAreSkippedWithoutLosingValidOnes() {
        long at = System.currentTimeMillis() + 600_000;
        store("[42,\"text\",{\"id\":3}," + entry(4, at, "Valid") + "]");
        assertEquals(1, CallScheduler.pendingCount(ctx));
        assertEquals(at, CallScheduler.pendingAt(ctx));
        assertEquals("Valid", CallScheduler.pendingPreset(ctx).name);
    }

    @Test
    public void duplicateIdsCollapseToOneAlarm() {
        long at = System.currentTimeMillis() + 600_000;
        store("[" + entry(7, at, "First") + "," + entry(7, at, "Second") + "]");
        assertEquals(1, CallScheduler.pendingCount(ctx));
        assertEquals("First", CallScheduler.pendingPreset(ctx).name);
    }

    @Test
    public void cancelOneKeepsTheOtherCall() throws Exception {
        long now = System.currentTimeMillis();
        CallScheduler.fireIncomingAt(ctx, now + 600_000, preset("Alice", "1"), -1);
        CallScheduler.fireIncomingAt(ctx, now + 1_200_000, preset("Bob", "2"), -1);
        int firstId = stored().getJSONObject(0).getInt("id");

        CallScheduler.cancelOne(ctx, firstId);

        assertEquals(1, CallScheduler.pendingCount(ctx));
        assertEquals("Bob", CallScheduler.pendingPreset(ctx).name);
    }

    @Test
    public void cancelAllClearsPendingCallsAndStopsTheService() {
        long now = System.currentTimeMillis();
        CallScheduler.fireIncomingAt(ctx, now + 600_000, preset("Alice", "1"), -1);
        CallScheduler.fireIncomingAt(ctx, now + 1_200_000, preset("Bob", "2"), -1);

        CallScheduler.cancel(ctx);

        assertEquals(0, CallScheduler.pendingCount(ctx));
        assertEquals(1, ctx.stopServiceCalls());
    }

    @Test
    public void legacyPresetIndexResolvesAgainstCurrentPresets() {
        List<Preset> presets = Arrays.asList(preset("A", "1"), preset("B", "2"), preset("C", "3"));
        Prefs.savePresets(ctx, presets);
        long at = System.currentTimeMillis() + 600_000;
        store("[{\"id\":5,\"at\":" + at + ",\"presetIndex\":2}]");
        assertEquals("C", CallScheduler.pendingPreset(ctx).name);
    }

    @Test
    public void legacyOutOfRangeIndexFallsBackToActivePreset() {
        Prefs.savePresets(ctx, Arrays.asList(preset("A", "1"), preset("B", "2")));
        Prefs.setActiveIndex(ctx, 1);
        long at = System.currentTimeMillis() + 600_000;
        store("[{\"id\":5,\"at\":" + at + ",\"presetIndex\":99}]");
        assertEquals("B", CallScheduler.pendingPreset(ctx).name);
    }
}
