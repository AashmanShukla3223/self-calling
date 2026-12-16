package com.parallax.selfcalling.sms;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

import com.parallax.selfcalling.testutil.FakeContext;

import org.junit.Before;
import org.junit.Test;

/** Regression tests for multipart sent/delivery status aggregation. */
public class SmsStatusReceiverTest {

    private FakeContext ctx;

    @Before
    public void setUp() {
        ctx = new FakeContext();
    }

    @Test
    public void singlePartMapsResultCodesToStatusText() {
        assertEquals("sent", SmsStatusReceiver.resolveStatus(ctx, true, "id", 0, 1, true));
        assertEquals("failed", SmsStatusReceiver.resolveStatus(ctx, true, "id", 0, 1, false));
        assertEquals("delivered", SmsStatusReceiver.resolveStatus(ctx, false, "id", 0, 1, true));
        assertEquals("delivery failed",
                SmsStatusReceiver.resolveStatus(ctx, false, "id", 0, 1, false));
    }

    @Test
    public void multipartWaitsForEveryPart() {
        assertNull(SmsStatusReceiver.resolveStatus(ctx, true, "id", 0, 3, true));
        assertNull(SmsStatusReceiver.resolveStatus(ctx, true, "id", 1, 3, true));
        assertEquals("sent", SmsStatusReceiver.resolveStatus(ctx, true, "id", 2, 3, true));
    }

    @Test
    public void aFailedPartIsNotOverwrittenByLaterSuccesses() {
        // One part fails while the others are still being sent...
        assertEquals("failed", SmsStatusReceiver.resolveStatus(ctx, true, "id", 0, 3, false));
        assertNull(SmsStatusReceiver.resolveStatus(ctx, true, "id", 1, 3, true));
        // ...and their late successes must not turn the message into "sent".
        assertEquals("failed", SmsStatusReceiver.resolveStatus(ctx, true, "id", 2, 3, true));
    }

    @Test
    public void sentAndDeliveredStatesAreTrackedSeparately() {
        assertNull(SmsStatusReceiver.resolveStatus(ctx, true, "id", 0, 2, true));
        assertEquals("sent", SmsStatusReceiver.resolveStatus(ctx, true, "id", 1, 2, true));

        assertNull(SmsStatusReceiver.resolveStatus(ctx, false, "id", 0, 2, true));
        assertEquals("delivered", SmsStatusReceiver.resolveStatus(ctx, false, "id", 1, 2, true));
    }

    @Test
    public void completedStateIsClearedFromPreferences() {
        SmsStatusReceiver.resolveStatus(ctx, true, "id", 0, 2, true);
        SmsStatusReceiver.resolveStatus(ctx, true, "id", 1, 2, true);

        for (String key : ctx.prefs("selfcall").getAll().keySet()) {
            assertFalse("leftover state " + key, key.startsWith("sms_parts_"));
        }
    }
}
