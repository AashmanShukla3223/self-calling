package com.parallax.selfcalling.sms;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;

import com.parallax.selfcalling.util.SmsLogStore;
import com.parallax.selfcalling.util.SmsPartTracker;

/**
 * Receives SmsManager sent/delivery PendingIntent results for auto-replies and
 * updates the log entry from "pending" to its real outcome. The result code is
 * Activity.RESULT_OK on success and a SmsManager.RESULT_ERROR_* code on failure;
 * merely calling sendTextMessage() proves neither sending nor delivery.
 *
 * <p>For a multipart message every part reports separately. Each callback carries
 * its part index/count, and the per-part results are accumulated in shared
 * preferences until all parts have reported (or one fails), so a late success
 * can never overwrite an earlier failure.
 */
public class SmsStatusReceiver extends BroadcastReceiver {

    public static final String ACTION_SENT = "com.parallax.selfcalling.SMS_SENT";
    public static final String ACTION_DELIVERED = "com.parallax.selfcalling.SMS_DELIVERED";
    public static final String EXTRA_ENTRY_ID = "entry_id";
    public static final String EXTRA_PART_INDEX = "part_index";
    public static final String EXTRA_PART_COUNT = "part_count";

    private static final String TAG = "SmsStatusReceiver";
    private static final String PREFS = "selfcall";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        String action = intent.getAction();
        String entryId = intent.getStringExtra(EXTRA_ENTRY_ID);
        if (entryId == null || entryId.isEmpty()) return;
        boolean sent = ACTION_SENT.equals(action);
        if (!sent && !ACTION_DELIVERED.equals(action)) return;

        boolean ok = getResultCode() == Activity.RESULT_OK;
        int partIndex = intent.getIntExtra(EXTRA_PART_INDEX, 0);
        int partCount = intent.getIntExtra(EXTRA_PART_COUNT, 1);
        String status = resolveStatus(context, sent, entryId, partIndex, partCount, ok);
        if (status == null) return; // other parts still pending
        try {
            SmsLogStore.updateStatus(context, entryId, status);
        } catch (Exception e) {
            Log.w(TAG, "Could not update SMS log status: " + e.getClass().getSimpleName());
        }
    }

    /** Final status text, or null while other parts of the same message are pending. */
    static String resolveStatus(Context c, boolean sent, String entryId,
                                int partIndex, int partCount, boolean ok) {
        if (partCount <= 1 || partIndex < 0) {
            return sent ? (ok ? "sent" : "failed") : (ok ? "delivered" : "delivery failed");
        }
        String key = "sms_parts_" + (sent ? "sent" : "delivered") + "_" + entryId;
        synchronized (SmsStatusReceiver.class) {
            SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            String state = SmsPartTracker.record(sp.getString(key, ""), partIndex, partCount, ok);
            if (SmsPartTracker.isComplete(state)) {
                sp.edit().remove(key).apply();
                boolean success = SmsPartTracker.isSuccess(state);
                return sent
                        ? (success ? "sent" : "failed")
                        : (success ? "delivered" : "delivery failed");
            }
            // Keep the state even after a failure: later successful parts must
            // not complete it into a "sent"/"delivered" result and overwrite
            // the failure that was already reported to the log.
            sp.edit().putString(key, state).apply();
            if (!ok) {
                return sent ? "failed" : "delivery failed";
            }
            return null;
        }
    }
}
