package com.parallax.selfcalling.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import com.parallax.selfcalling.testutil.FakeContext;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

/** Regression tests for the SMS log store: status updates by id and trimming. */
public class SmsLogStoreTest {

    private FakeContext ctx;

    @Before
    public void setUp() {
        ctx = new FakeContext();
    }

    private static SmsEntry entry(long ts, String status, String id) {
        return new SmsEntry(ts, "out", "+15550001", "body", status, id);
    }

    @Test
    public void storesAndUpdatesStatusById() {
        SmsLogStore.add(ctx, entry(100, "pending", "id-1"));
        assertEquals(1, SmsLogStore.count(ctx));

        SmsLogStore.updateStatus(ctx, "id-1", "sent");
        assertEquals("sent", SmsLogStore.all(ctx).get(0).status);
    }

    @Test
    public void updateStatusIgnoresEmptyOrUnknownIds() {
        SmsLogStore.add(ctx, entry(100, "pending", "id-1"));
        SmsLogStore.updateStatus(ctx, "", "sent");
        SmsLogStore.updateStatus(ctx, "other", "sent");
        assertEquals("pending", SmsLogStore.all(ctx).get(0).status);
    }

    @Test
    public void keepsOnlyTheNewestTwoHundred() {
        for (int i = 0; i < 205; i++) {
            SmsLogStore.add(ctx, entry(i, "sent", "id-" + i));
        }
        List<SmsEntry> all = SmsLogStore.all(ctx);
        assertEquals(200, all.size());
        assertEquals(5, all.get(0).timestamp);
        assertEquals(204, all.get(all.size() - 1).timestamp);
    }

    @Test
    public void malformedEntriesAreSkipped() {
        ctx.prefs("selfcall").edit().putString("sms_log",
                "[{\"timestamp\":1,\"direction\":\"in\",\"number\":\"1\","
                        + "\"message\":\"m\",\"status\":\"received\"},42]").apply();
        assertEquals(1, SmsLogStore.count(ctx));
    }

    @Test
    public void clearRemovesEverything() {
        SmsLogStore.add(ctx, entry(1, "sent", "a"));
        SmsLogStore.clear(ctx);
        assertEquals(0, SmsLogStore.count(ctx));
        assertFalse(SmsLogStore.all(ctx).iterator().hasNext());
    }

    @Test
    public void legacyEntryWithoutIdLoadsWithAnEmptyId() throws Exception {
        SmsEntry e = SmsEntry.fromJson(new org.json.JSONObject(
                "{\"timestamp\":1,\"direction\":\"in\",\"number\":\"1\","
                        + "\"message\":\"m\",\"status\":\"received\"}"));
        assertEquals("", e.id);
        assertEquals("received", e.status);
    }
}
