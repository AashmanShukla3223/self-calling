package com.parallax.selfcalling.telecom;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.telephony.PhoneNumberUtils;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import com.parallax.selfcalling.R;

/**
 * Routes numbers dialed in the phone app through this app's calling account.
 *
 * <p>Telecom sends {@code ACTION_NEW_OUTGOING_CALL} before a PSTN call connects; returning a
 * null result aborts that call. The dialed number is then re-placed over sip: on the self-call
 * account, so the native in-call UI shows the simulated call instead of failing on the SIM slot
 * (this phone has no SIM, and Samsung's dialer always targets the SIM account).
 *
 * <p>Safety: emergency numbers are never intercepted. Emergency status comes from the
 * platform ({@link PhoneNumberUtils#isEmergencyNumber(String)}), not from a
 * hand-maintained list — locale emergency codes differ and a fixed list with
 * exact string matching misses forms like {@code +112}. If the platform check
 * throws or is unavailable, this receiver fails safe and leaves the dialer's
 * call completely alone.
 */
public class DialedCallReceiver extends BroadcastReceiver {

    private static final String TAG = "DialedCallReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        String number = getResultData();
        if (TextUtils.isEmpty(number)) {
            number = intent.getStringExtra(Intent.EXTRA_PHONE_NUMBER);
        }
        if (!isDialable(number)) return;
        if (isEmergencyNumber(context, number)) return;

        if (!TelecomHelper.accountUsable(context)) {
            // Leave the dialer's call alone; say why nothing was simulated.
            Toast.makeText(context, R.string.account_status_legacy, Toast.LENGTH_LONG).show();
            return;
        }

        // Only abort the dialer's call once our re-placement has been accepted;
        // otherwise the user would lose the real call they just dialed.
        if (TelecomHelper.connectDialedCall(context, number)) {
            setResultData(null);
        } else {
            Log.w(TAG, "Re-placed dialed call was not accepted; leaving original call alone");
        }
    }

    /** Package-private for unit tests: decides which dialed numbers may be re-routed. */
    static boolean isDialable(String number) {
        // Plain null/empty check instead of TextUtils.isEmpty: this method is
        // pure and unit-tested on the JVM.
        if (number == null || number.isEmpty()) return false;
        // sip: re-placed calls (ours) carry the number@host form.
        if (number.indexOf('@') >= 0) return false;
        if (!number.matches("[0-9+*#,;\\s-]+")) return false;
        // MMI/USSD service codes are not calls.
        String trimmed = number.trim();
        if (trimmed.startsWith("*") || trimmed.startsWith("#")) return false;
        // Very short codes are never re-placed: emergency numbers are short in
        // every locale, and no simulated-call feature needs a 1-3 digit code.
        String digits = trimmed.replaceAll("[^0-9]", "");
        if (digits.length() <= 3) return false;
        return true;
    }

    /**
     * Platform emergency check. Fail-safe: any error returns true ("treat as
     * emergency, do not intercept").
     */
    static boolean isEmergencyNumber(Context context, String number) {
        String cleaned = number.trim().replaceAll("[\\s\\-().]", "");
        try {
            if (PhoneNumberUtils.isEmergencyNumber(cleaned)) return true;
            // International form of common codes ("+112", "00112") may slip past
            // exact matching on some builds; normalise and re-check digits.
            String digits = cleaned.replaceAll("[^0-9]", "");
            if (digits.startsWith("00") && digits.length() > 2) {
                String intl = digits.substring(2);
                if (PhoneNumberUtils.isEmergencyNumber(intl)) return true;
            }
            if (cleaned.startsWith("+") && digits.length() > 1
                    && PhoneNumberUtils.isEmergencyNumber(digits)) {
                return true;
            }
            return false;
        } catch (Throwable e) {
            // Includes NoSuchMethodError on builds without the platform check:
            // when in doubt, do not intercept.
            Log.w(TAG, "Emergency-number check failed; not intercepting: " + e.getMessage());
            return true;
        }
    }
}
