package com.parallax.selfcalling.sms;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.parallax.selfcalling.util.SmsLogStore;

/**
 * Receives SmsManager sent/delivery PendingIntent results for auto-replies and
 * updates the log entry from "pending" to its real outcome. The result code is
 * Activity.RESULT_OK on success and a SmsManager.RESULT_ERROR_* code on failure;
 * merely calling sendTextMessage() proves neither sending nor delivery.
 */
public class SmsStatusReceiver extends BroadcastReceiver {

    public static final String ACTION_SENT = "com.parallax.selfcalling.SMS_SENT";
    public static final String ACTION_DELIVERED = "com.parallax.selfcalling.SMS_DELIVERED";
    public static final String EXTRA_ENTRY_ID = "entry_id";

    private static final String TAG = "SmsStatusReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        String action = intent.getAction();
        String entryId = intent.getStringExtra(EXTRA_ENTRY_ID);
        if (entryId == null || entryId.isEmpty()) return;
        boolean ok = getResultCode() == Activity.RESULT_OK;
        String status;
        if (ACTION_SENT.equals(action)) {
            status = ok ? "sent" : "failed";
        } else if (ACTION_DELIVERED.equals(action)) {
            status = ok ? "delivered" : "delivery failed";
        } else {
            return;
        }
        try {
            SmsLogStore.updateStatus(context, entryId, status);
        } catch (Exception e) {
            Log.w(TAG, "Could not update SMS log status: " + e.getMessage());
        }
    }
}
