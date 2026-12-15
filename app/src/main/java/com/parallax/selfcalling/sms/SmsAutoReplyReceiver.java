package com.parallax.selfcalling.sms;

import android.Manifest;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.telephony.SmsMessage;
import android.text.TextUtils;
import android.util.Log;

import com.parallax.selfcalling.util.PhoneNumbers;
import com.parallax.selfcalling.util.Preset;
import com.parallax.selfcalling.util.PresetImporter;
import com.parallax.selfcalling.util.Prefs;
import com.parallax.selfcalling.util.SmsEntry;
import com.parallax.selfcalling.util.SmsLogStore;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Receives incoming SMS and auto-replies per-contact when SMS auto-reply is enabled.
 * Works in the background — no activity needed.
 * Logs every sent/received message to the SMS log.
 *
 * <p>Reliability notes:
 * <ul>
 *   <li>Multi-part PDUs for one message are reassembled and processed once, so a
 *       long SMS neither logs nor auto-replies per-part.</li>
 *   <li>Sender and preset numbers are compared after normalisation
 *       ({@link PresetImporter#normalizeNumber}), so "+91…" matches "0091…"/"91…"
 *       forms as stored.</li>
 *   <li>An outgoing entry is logged as "pending" when handed to SmsManager and
 *       only becomes "sent"/"failed" (and "delivered"/"delivery failed") via the
 *       {@link SmsStatusReceiver} callbacks — sendTextMessage() returning does
 *       not mean the message was sent.</li>
 * </ul>
 */
public class SmsAutoReplyReceiver extends BroadcastReceiver {

    private static final String SMS_RECEIVED = "android.provider.Telephony.SMS_RECEIVED";
    private static final String TAG = "SmsAutoReply";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null || !SMS_RECEIVED.equals(intent.getAction())) return;

        Bundle extras = intent.getExtras();
        if (extras == null) return;

        Object pdusObj = extras.get("pdus");
        if (!(pdusObj instanceof Object[])) return;
        Object[] pdus = (Object[]) pdusObj;
        if (pdus.length == 0) return;
        String format = extras.getString("format");
        // Answer on the SIM that received the message (dual-SIM); -1 = default.
        int subscription = extras.getInt("subscription", extras.getInt("subId", -1));

        // Reassemble multi-part messages: group PDU bodies by sender, in order.
        Map<String, StringBuilder> bySender = new LinkedHashMap<>();
        for (Object pdu : pdus) {
            try {
                if (!(pdu instanceof byte[])) continue;
                byte[] bytes = (byte[]) pdu;
                SmsMessage sms = Build.VERSION.SDK_INT >= 23 && format != null
                        ? SmsMessage.createFromPdu(bytes, format)
                        : SmsMessage.createFromPdu(bytes);
                if (sms == null) continue;
                String originatingAddress = sms.getOriginatingAddress();
                if (TextUtils.isEmpty(originatingAddress)) continue;
                String body = sms.getMessageBody() != null ? sms.getMessageBody() : "";
                // Manual get/put: Map.computeIfAbsent is API 24+, minSdk is 23.
                StringBuilder sb = bySender.get(originatingAddress);
                if (sb == null) {
                    sb = new StringBuilder();
                    bySender.put(originatingAddress, sb);
                }
                sb.append(body);
            } catch (Exception e) {
                // Log the failure kind only: exception text can echo addresses/content.
                Log.w(TAG, "Skipping malformed SMS PDU: " + e.getClass().getSimpleName());
            }
        }

        boolean globalEnabled = Prefs.smsAutoReplyEnabled(context);
        List<Preset> presets = Prefs.presets(context);

        for (Map.Entry<String, StringBuilder> entry : bySender.entrySet()) {
            String originatingAddress = entry.getKey();
            String messageBody = entry.getValue().toString();
            try {
                processMessage(context, originatingAddress, messageBody,
                        globalEnabled, presets, subscription);
            } catch (Exception e) {
                Log.w(TAG, "Failed to process SMS: " + e.getClass().getSimpleName());
            }
        }
    }

    private void processMessage(Context context, String originatingAddress,
                                String messageBody, boolean globalEnabled,
                                List<Preset> presets, int subscription) {
        // Log the received message (once per reassembled message).
        SmsLogStore.add(context, new SmsEntry(
            System.currentTimeMillis(), "in", originatingAddress,
            messageBody, "received"));

        // Find matching preset: exact, international/national and trunk-prefix
        // forms of one number all identify the same sender.
        String normalizedSender = PresetImporter.normalizeNumber(originatingAddress);
        if (normalizedSender.isEmpty()) return;
        Preset matched = null;
        for (Preset p : presets) {
            if (PhoneNumbers.matches(normalizedSender, p.number)) {
                matched = p;
                break;
            }
        }

        // Decide whether to auto-reply
        boolean shouldReply = false;
        String replyMessage = "";
        if (matched != null && matched.smsAutoReplyEnabled()) {
            if (matched.smsKeywordMatches(messageBody)) {
                shouldReply = true;
                replyMessage = matched.smsAutoReplyMessage;
            }
        } else if (globalEnabled) {
            String globalMsg = Prefs.smsAutoReplyMessage(context);
            if (globalMsg != null && !globalMsg.trim().isEmpty()) {
                shouldReply = true;
                replyMessage = globalMsg;
            }
        }

        if (!shouldReply || replyMessage == null || replyMessage.trim().isEmpty()) return;

        if (context.checkSelfPermission(Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "SEND_SMS not granted; auto-reply not sent");
            SmsLogStore.add(context, new SmsEntry(
                System.currentTimeMillis(), "out", originatingAddress,
                replyMessage, "failed"));
            return;
        }

        // Log as pending BEFORE sending; the status receiver flips it to the
        // real outcome. sendTextMessage() returning proves nothing.
        String entryId = UUID.randomUUID().toString();
        SmsLogStore.add(context, new SmsEntry(
            System.currentTimeMillis(), "out", originatingAddress,
            replyMessage, "pending", entryId));
        try {
            sendReply(context, originatingAddress, replyMessage, entryId, subscription);
        } catch (Exception e) {
            Log.w(TAG, "Auto-reply send failed: " + e.getClass().getSimpleName());
            SmsLogStore.updateStatus(context, entryId, "failed");
        }
    }

    private void sendReply(Context context, String destination, String text,
                           String entryId, int subscription) {
        SmsManager smsManager = smsFor(subscription);
        ArrayList<String> parts = smsManager.divideMessage(text);
        if (parts.size() <= 1) {
            smsManager.sendTextMessage(destination, null, text,
                    statusIntent(context, SmsStatusReceiver.ACTION_SENT, entryId, 0, 1),
                    statusIntent(context, SmsStatusReceiver.ACTION_DELIVERED, entryId, 0, 1));
        } else {
            ArrayList<PendingIntent> sentIntents = new ArrayList<>();
            ArrayList<PendingIntent> deliveredIntents = new ArrayList<>();
            for (int i = 0; i < parts.size(); i++) {
                // One PendingIntent per part: identity ignores extras, so a shared
                // one would merge every part's result into the last callback.
                sentIntents.add(statusIntent(
                        context, SmsStatusReceiver.ACTION_SENT, entryId, i, parts.size()));
                deliveredIntents.add(statusIntent(
                        context, SmsStatusReceiver.ACTION_DELIVERED, entryId, i, parts.size()));
            }
            smsManager.sendMultipartTextMessage(
                    destination, null, parts, sentIntents, deliveredIntents);
        }
    }

    /** SmsManager for the SIM the message arrived on, falling back to the default. */
    @SuppressWarnings("deprecation")
    private static SmsManager smsFor(int subscription) {
        if (subscription <= 0) return SmsManager.getDefault();
        try {
            return SmsManager.getSmsManagerForSubscriptionId(subscription);
        } catch (Exception e) {
            return SmsManager.getDefault();
        }
    }

    private PendingIntent statusIntent(Context context, String action,
                                       String entryId, int partIndex, int partCount) {
        Intent intent = new Intent(context, SmsStatusReceiver.class)
                .setAction(action)
                .putExtra(SmsStatusReceiver.EXTRA_ENTRY_ID, entryId)
                .putExtra(SmsStatusReceiver.EXTRA_PART_INDEX, partIndex)
                .putExtra(SmsStatusReceiver.EXTRA_PART_COUNT, partCount);
        // Distinct request code per entry/action/part: PendingIntent identity
        // ignores extras, so without this concurrent reply callbacks would
        // overwrite each other's extras.
        int requestCode = (entryId + ":" + action + ":" + partIndex).hashCode();
        return PendingIntent.getBroadcast(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
