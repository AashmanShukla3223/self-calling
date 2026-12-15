package com.parallax.selfcalling;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import com.parallax.selfcalling.databinding.ActivityMainBinding;
import com.parallax.selfcalling.util.EdgeToEdge;
import com.parallax.selfcalling.util.Motion;
import com.parallax.selfcalling.util.CallScheduler;
import com.parallax.selfcalling.telecom.TelecomHelper;
import com.parallax.selfcalling.util.Prefs;
import com.parallax.selfcalling.util.Preset;

public class MainActivity extends Activity {

    private static final int REQ_CALL = 1;

    private static final int ACTION_NONE = 0;
    private static final int ACTION_CALL = 1;
    private static final int ACTION_INCOMING = 2;

    /** Action waiting on a permission result, resumed once when permission arrives. */
    private int pendingAction = ACTION_NONE;

    /**
     * Only the permissions the tapped call action actually needs — SMS permissions are
     * requested from the SMS screens, not bundled into placing a call.
     * CALL_PHONE + ANSWER_PHONE_CALLS (26+); READ_PHONE_NUMBERS (30+) is needed to
     * query our own Telecom account; PROCESS_OUTGOING_CALLS (&lt;29) guards the
     * DialedCallReceiver broadcast, which is only sent before Android 10.
     */
    private static String[] callPerms() {
        java.util.List<String> perms = new java.util.ArrayList<>();
        perms.add(Manifest.permission.CALL_PHONE);
        if (Build.VERSION.SDK_INT >= 26) {
            perms.add(Manifest.permission.ANSWER_PHONE_CALLS);
        }
        if (Build.VERSION.SDK_INT >= 30) {
            perms.add(Manifest.permission.READ_PHONE_NUMBERS);
        }
        if (Build.VERSION.SDK_INT < 29) {
            perms.add(Manifest.permission.PROCESS_OUTGOING_CALLS);
        }
        return perms.toArray(new String[0]);
    }

    /** Adds CAMERA for video identities, whose local preview the dialer renders in-call. */
    private String[] callPermsForActivePreset() {
        String[] base = callPerms();
        if (!Prefs.activePreset(this).video
                || checkSelfPermission(Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            return base;
        }
        String[] all = new String[base.length + 1];
        System.arraycopy(base, 0, all, 0, base.length);
        all[base.length] = Manifest.permission.CAMERA;
        return all;
    }

    private boolean readyForActivePreset() {
        if (!TelecomHelper.hasCallPermission(this)) return false;
        if (Build.VERSION.SDK_INT < 29
                && checkSelfPermission(Manifest.permission.PROCESS_OUTGOING_CALLS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return !Prefs.activePreset(this).video
                || checkSelfPermission(Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private ActivityMainBinding b;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        EdgeToEdge.apply(this);
        Motion.install(this);
        setActionBar(b.toolbar);

        if (savedInstanceState != null) {
            pendingAction = savedInstanceState.getInt("pending_action", ACTION_NONE);
        }

        TelecomHelper.ensureRegistered(this);

        b.btnCall.setOnClickListener(v -> requestCallPermissionsOrRun(ACTION_CALL));

        b.btnIncoming.setOnClickListener(v -> requestCallPermissionsOrRun(ACTION_INCOMING));

        b.txtPending.setOnClickListener(v -> {
            CallScheduler.cancel(this);
            refreshPending();
            Toast.makeText(this, R.string.toast_canceled, Toast.LENGTH_SHORT).show();
        });

        b.presetCard.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, PresetsActivity.class)));

        b.txtWait.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, SettingsActivity.class)));

        b.qaIdentities.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, PresetsActivity.class)));
        b.qaVoice.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, VoiceActivity.class)));
        b.qaSchedule.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, SettingsActivity.class)));
        b.qaHistory.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, LogActivity.class)));

        // The hero FAB and identity card are not Buttons, so wire their press
        // feedback explicitly; the entrance pop only plays on a fresh launch.
        Motion.bounceOnTouch(b.btnCall);
        Motion.bounceOnTouch(b.presetCard);
        if (savedInstanceState == null) {
            Motion.popIn(b.btnCall);
            Motion.popIn(b.presetCard, 70L);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        Preset p = Prefs.activePreset(this);
        b.presetName.setText(p.name);
        b.presetNumber.setText(p.number);
        refreshStatus();
        refreshPending();
        refreshWaitLabel();
    }

    /** Shows how long the phone stays quiet before a simulated incoming call rings. */
    private void refreshWaitLabel() {
        int wait = Prefs.incomingDelaySec(this);
        if (wait <= 0) {
            b.txtWait.setText(R.string.wait_home_now);
        } else {
            b.txtWait.setText(getString(R.string.wait_home,
                    CallScheduler.fmtLeft(wait * 1000L)));
        }
    }

    /** Shows/hides the "Incoming call in N min — tap to cancel" chip. */
    private void refreshPending() {
        int count = CallScheduler.pendingCount(this);
        long at = CallScheduler.pendingAt(this);
        long now = System.currentTimeMillis();
        if (count > 0) {
            String label = count > 1
                    ? getResources().getQuantityString(
                            R.plurals.pending_chip_many, count, count)
                    : getString(R.string.pending_chip,
                            CallScheduler.fmtLeft(at - now));
            boolean wasVisible = b.txtPending.getVisibility() == android.view.View.VISIBLE;
            b.txtPending.setVisibility(android.view.View.VISIBLE);
            b.txtPending.setText(label);
            if (!wasVisible) Motion.popIn(b.txtPending);
        } else {
            b.txtPending.setVisibility(android.view.View.GONE);
        }
    }

    private void refreshStatus() {
        boolean usable = TelecomHelper.accountUsable(this);
        boolean reg = TelecomHelper.isRegistered(this);
        b.rowAccountIcon.setImageResource(usable ? R.drawable.ic_check_circle : R.drawable.ic_error_outline);
        if (usable) {
            b.rowAccountSub.setText(R.string.status_account_ok);
        } else if (reg) {
            b.rowAccountSub.setText(R.string.account_status_legacy);
        } else {
            b.rowAccountSub.setText(R.string.status_account_fail);
        }

        boolean call = TelecomHelper.hasCallPermission(this);
        b.rowCallIcon.setImageResource(call ? R.drawable.ic_check_circle : R.drawable.ic_error_outline);
        b.rowCallSub.setText(call ? R.string.status_perm_ok : R.string.status_call_missing);

        if (Build.VERSION.SDK_INT >= 26) {
            boolean ans = TelecomHelper.hasAnswerPermission(this);
            b.rowAnswerIcon.setImageResource(ans ? R.drawable.ic_check_circle : R.drawable.ic_error_outline);
            b.rowAnswerSub.setText(ans ? R.string.status_perm_ok : R.string.status_answer_missing);
        } else {
            b.rowAnswer.setVisibility(android.view.View.GONE);
        }

        boolean mic = TelecomHelper.hasMicPermission(this);
        b.rowMicIcon.setImageResource(mic ? R.drawable.ic_check_circle : R.drawable.ic_error_outline);
        b.rowMicSub.setText(mic ? R.string.status_mic_ok : R.string.status_mic_missing);

        // Scheduling is always available (window-alarm fallback); the label
        // distinguishes exact timing from the approximate fallback honestly.
        boolean exact = CallScheduler.canScheduleExact(this);
        b.rowSchedIcon.setImageResource(exact ? R.drawable.ic_check_circle : R.drawable.ic_error_outline);
        b.rowSchedSub.setText(exact ? R.string.status_sched_exact : R.string.status_sched_window);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        if (id == R.id.action_log) {
            startActivity(new Intent(this, LogActivity.class));
            return true;
        }
        if (id == R.id.menu_shortcuts_title) {
            startActivity(new Intent(this, ShortcutSetsActivity.class));
            return true;
        }
        if (id == R.id.action_radio) {
            startActivity(new Intent(this, RadioActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("pending_action", pendingAction);
    }

    /**
     * Runs {@code action} now if every permission it needs is granted; otherwise
     * requests only the missing ones and resumes the action on approval.
     */
    private void requestCallPermissionsOrRun(int action) {
        if (readyForActivePreset()) {
            runAction(action);
            return;
        }
        pendingAction = action;
        java.util.List<String> missing = new java.util.ArrayList<>();
        for (String p : callPermsForActivePreset()) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) {
                missing.add(p);
            }
        }
        if (missing.isEmpty()) {
            // Permissions look granted but readiness failed (e.g. account state);
            // fall through to the action, which reports the real problem.
            pendingAction = ACTION_NONE;
            runAction(action);
            return;
        }
        Toast.makeText(this, R.string.perm_needed_call, Toast.LENGTH_LONG).show();
        requestPermissions(missing.toArray(new String[0]), REQ_CALL);
    }

    private void runAction(int action) {
        if (!TelecomHelper.accountUsable(this)) {
            Toast.makeText(this, R.string.account_status_legacy, Toast.LENGTH_LONG).show();
            TelecomHelper.openCallingAccounts(this);
            return;
        }
        if (action == ACTION_CALL) {
            TelecomHelper.connectSelfCall(this);
        } else if (action == ACTION_INCOMING) {
            int wait = Prefs.incomingDelaySec(this);
            if (wait <= 0) {
                TelecomHelper.simulateIncoming(this);
                Toast.makeText(this, R.string.toast_scheduled_now, Toast.LENGTH_SHORT).show();
            } else {
                // Schedule at an explicit time so the toast describes THIS call,
                // not the earliest of several pending ones.
                long now = System.currentTimeMillis();
                long at = now + wait * 1000L;
                CallScheduler.fireIncomingAt(this, at);
                Toast.makeText(this, getString(R.string.toast_scheduled,
                        CallScheduler.fmtLeft(at - now)), Toast.LENGTH_LONG).show();
            }
            refreshPending();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_CALL) return;
        refreshStatus();
        int action = pendingAction;
        pendingAction = ACTION_NONE;
        // Verify every requested permission, then re-check readiness from scratch —
        // checking only grantResults[0] claimed success when later ones were denied.
        boolean allGranted = grantResults.length > 0;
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
        if (allGranted && readyForActivePreset()) {
            Toast.makeText(this, R.string.perm_granted, Toast.LENGTH_SHORT).show();
            if (action != ACTION_NONE) {
                runAction(action);
            }
        } else {
            Toast.makeText(this, R.string.perm_denied_call, Toast.LENGTH_LONG).show();
            if (permanentlyDenied) {
                new android.app.AlertDialog.Builder(this)
                        .setMessage(R.string.perm_permanently_denied)
                        .setPositiveButton(R.string.perms_open_settings, (d, w) -> {
                            Intent i = new Intent(
                                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                            i.setData(android.net.Uri.parse("package:" + getPackageName()));
                            startActivity(i);
                        })
                        .setNegativeButton(android.R.string.cancel, null)
                        .show();
            }
        }
    }
}
