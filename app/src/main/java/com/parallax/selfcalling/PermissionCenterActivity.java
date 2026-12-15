package com.parallax.selfcalling;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.parallax.selfcalling.databinding.ActivityPermissionCenterBinding;
import com.parallax.selfcalling.util.EdgeToEdge;
import com.parallax.selfcalling.util.Motion;
import com.parallax.selfcalling.util.Prefs;

import java.util.ArrayList;
import java.util.List;

/** Permission center: shows status of each permission the app uses. */
public class PermissionCenterActivity extends Activity {

    // permission groups: {labelRes, rationaleRes}
    private static final int[][] PERMS = {
            {R.string.perm_place_calls, R.string.perm_place_calls_why},
            {R.string.perm_answer_calls, R.string.perm_answer_calls_why},
            {R.string.perm_read_numbers, R.string.perm_read_numbers_why},
            {R.string.perm_receive_sms, R.string.perm_receive_sms_why},
            {R.string.perm_send_sms, R.string.perm_send_sms_why},
            {R.string.perm_record_audio, R.string.perm_record_audio_why},
            {R.string.perm_read_contacts, R.string.perm_read_contacts_why},
            {R.string.perm_camera, R.string.perm_camera_why},
            {R.string.perm_exact_alarms, R.string.perm_exact_alarms_why},
            {R.string.perm_post_notifications, R.string.perm_post_notifications_why},
    };

    // manifest permission names, parallel to PERMS
    private static final String[] PERM_NAMES = {
            android.Manifest.permission.CALL_PHONE,
            android.Manifest.permission.ANSWER_PHONE_CALLS,
            android.Manifest.permission.READ_PHONE_NUMBERS,
            android.Manifest.permission.RECEIVE_SMS,
            android.Manifest.permission.SEND_SMS,
            android.Manifest.permission.RECORD_AUDIO,
            android.Manifest.permission.READ_CONTACTS,
            android.Manifest.permission.CAMERA,
            android.Manifest.permission.SCHEDULE_EXACT_ALARM,
            android.Manifest.permission.POST_NOTIFICATIONS,
    };

    private ActivityPermissionCenterBinding b;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityPermissionCenterBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        EdgeToEdge.apply(this);
        Motion.install(this);
        setActionBar(b.toolbar);
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);

        reload();

        b.btnOpenSettings.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    /**
     * Whether a permission counts as granted on this device. Special-access and
     * newer-than-the-OS permissions cannot be judged with checkSelfPermission:
     * SCHEDULE_EXACT_ALARM is app-access granted in Settings (checked via
     * AlarmManager.canScheduleExactAlarms), and permissions that do not exist yet
     * on this Android version (ANSWER_PHONE_CALLS &lt;26, READ_PHONE_NUMBERS &lt;30,
     * POST_NOTIFICATIONS &lt;33) must not be reported as missing.
     */
    private boolean isEffectivelyGranted(String perm) {
        if (android.Manifest.permission.SCHEDULE_EXACT_ALARM.equals(perm)) {
            return exactAlarmsAllowed();
        }
        int sdk = android.os.Build.VERSION.SDK_INT;
        if (sdk < 26 && android.Manifest.permission.ANSWER_PHONE_CALLS.equals(perm)) return true;
        if (sdk < 30 && android.Manifest.permission.READ_PHONE_NUMBERS.equals(perm)) return true;
        if (sdk < 33 && android.Manifest.permission.POST_NOTIFICATIONS.equals(perm)) return true;
        return checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean exactAlarmsAllowed() {
        if (android.os.Build.VERSION.SDK_INT < 31) return true;
        try {
            android.app.AlarmManager am = getSystemService(android.app.AlarmManager.class);
            return am != null && am.canScheduleExactAlarms();
        } catch (Exception e) {
            return false;
        }
    }

    /** SCHEDULE_EXACT_ALARM is special app access, not a runtime permission. */
    private void openExactAlarmSettings() {
        Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
        i.setData(Uri.parse("package:" + getPackageName()));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(i);
        } catch (Exception e) {
            Intent fallback = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            fallback.setData(Uri.parse("package:" + getPackageName()));
            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                startActivity(fallback);
            } catch (Exception ignored) {
            }
        }
    }

    private void reload() {
        b.permList.removeAllViews();
        for (int i = 0; i < PERMS.length; i++) {
            String label = getString(PERMS[i][0]);
            String perm = PERM_NAMES[i];
            String rationale = getString(PERMS[i][1]);
            boolean granted = isEffectivelyGranted(perm);

            View row = LayoutInflater.from(this).inflate(android.R.layout.simple_list_item_2, b.permList, false);
            TextView t1 = row.findViewById(android.R.id.text1);
            TextView t2 = row.findViewById(android.R.id.text2);
            t1.setText(label + "  —  " + getString(
                    granted ? R.string.perm_granted_label : R.string.perm_not_granted_label));
            t1.setTextColor(granted
                    ? getResources().getColor(R.color.text_primary)
                    : getResources().getColor(R.color.text_secondary));
            t2.setText(rationale);
            int dp16 = (int) (16 * getResources().getDisplayMetrics().density);
            int dp8 = dp16 / 2;
            row.setPadding(dp16, dp8, dp16, dp8);
            row.setMinimumHeight((int) (56 * getResources().getDisplayMetrics().density));
            row.setBackgroundResource(R.drawable.card);
            android.widget.LinearLayout.LayoutParams lp =
                    new android.widget.LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp8;
            row.setLayoutParams(lp);
            row.setClickable(true);
            row.setFocusable(true);
            row.setOnClickListener(v -> {
                if (android.Manifest.permission.SCHEDULE_EXACT_ALARM.equals(perm)) {
                    openExactAlarmSettings();
                } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    requestPermissions(new String[]{perm}, 1001);
                }
            });
            b.permList.addView(row);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        reload();
        if (grantResults.length == 0) {
            Toast.makeText(this, R.string.perm_denied_call, Toast.LENGTH_SHORT).show();
            return;
        }
        boolean allGranted = true;
        boolean permanentlyDenied = false;
        for (int i = 0; i < grantResults.length; i++) {
            if (grantResults[i] != PackageManager.PERMISSION_GRANTED) {
                allGranted = false;
                if (i < permissions.length
                        && !shouldShowRequestPermissionRationale(permissions[i])) {
                    permanentlyDenied = true;
                }
            }
        }
        if (allGranted) {
            Toast.makeText(this, R.string.perm_toast_granted, Toast.LENGTH_SHORT).show();
        } else if (permanentlyDenied) {
            Toast.makeText(this, R.string.perm_permanently_denied, Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, R.string.perm_denied_call, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
