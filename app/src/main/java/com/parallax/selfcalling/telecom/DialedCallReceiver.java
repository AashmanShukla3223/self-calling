package com.parallax.selfcalling.telecom;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.telephony.PhoneNumberUtils;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import java.util.Locale;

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
 * platform ({@link PhoneNumberUtils#isEmergencyNumber(String, String)} with the
 * SIM/network/locale country), not from a hand-maintained list — locale emergency
 * codes differ and a fixed list with exact string matching misses forms like
 * {@code +112}. If the platform check throws or the country cannot be determined,
 * this receiver fails safe and leaves the dialer's call completely alone.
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

    private static boolean isDialable(String number) {
        if (TextUtils.isEmpty(number)) return false;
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
            String country = countryIso(context);
            if (TextUtils.isEmpty(country)) {
                // Cannot determine the locale emergency list: fail safe.
                Log.w(TAG, "No country ISO available; not intercepting");
                return true;
            }
            if (PhoneNumberUtils.isEmergencyNumber(cleaned, country)) return true;
            // International form of common codes ("+112", "00112") may slip past
            // exact matching on some builds; normalise and re-check digits.
            String digits = cleaned.replaceAll("[^0-9]", "");
            if (digits.startsWith("00") && digits.length() > 2) {
                String intl = digits.substring(2);
                if (PhoneNumberUtils.isEmergencyNumber(intl, country)) return true;
            }
            if (cleaned.startsWith("+") && digits.length() > 1
                    && PhoneNumberUtils.isEmergencyNumber(digits, country)) {
                return true;
            }
            return false;
        } catch (Exception e) {
            Log.w(TAG, "Emergency-number check failed; not intercepting: " + e.getMessage());
            return true;
        }
    }

    private static String countryIso(Context context) {
        try {
            TelephonyManager tm =
                    (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
            if (tm != null) {
                String iso = tm.getSimCountryIso();
                if (!TextUtils.isEmpty(iso)) return iso;
                iso = tm.getNetworkCountryIso();
                if (!TextUtils.isEmpty(iso)) return iso;
            }
        } catch (Exception ignored) {
            // Permission-gated on some builds: fall through to the locale.
        }
        try {
            String country = Locale.getDefault().getCountry();
            if (!TextUtils.isEmpty(country)) return country;
        } catch (Exception ignored) {
        }
        return "";
    }
}
