package com.parallax.selfcalling;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;

import com.parallax.selfcalling.databinding.ActivitySmsAutoreplyBinding;
import com.parallax.selfcalling.util.EdgeToEdge;
import com.parallax.selfcalling.util.Motion;
import com.parallax.selfcalling.util.Prefs;

/** Configure automatic SMS replies to incoming messages. */
public class SmsAutoReplyActivity extends Activity {

    private static final int REQ_SMS = 201;

    private ActivitySmsAutoreplyBinding b;

    private boolean smsGranted() {
        return checkSelfPermission(android.Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(android.Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivitySmsAutoreplyBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        EdgeToEdge.apply(this);
        Motion.install(this);
        setActionBar(b.toolbar);
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);

        // Permissions are requested when the user actually tries to enable/save
        // auto-reply (below), not automatically just for opening this screen.
        b.chkEnable.setChecked(smsGranted() && Prefs.smsAutoReplyEnabled(this));
        b.edtReply.setText(Prefs.smsAutoReplyMessage(this));

        b.chkEnable.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked && !smsGranted()) {
                b.chkEnable.setChecked(false);
                requestSmsPermissions();
                return;
            }
            Prefs.setSmsAutoReplyEnabled(this, isChecked);
        });

        b.btnSave.setOnClickListener(v -> {
            if (!smsGranted()) {
                requestSmsPermissions();
                return;
            }
            Prefs.setSmsAutoReplyMessage(this, b.edtReply.getText().toString());
            Toast.makeText(this, R.string.sms_autoreply_saved, Toast.LENGTH_SHORT).show();
        });
    }

    private void requestSmsPermissions() {
        Toast.makeText(this, R.string.perm_needed_sms, Toast.LENGTH_LONG).show();
        java.util.List<String> missing = new java.util.ArrayList<>();
        if (checkSelfPermission(android.Manifest.permission.RECEIVE_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            missing.add(android.Manifest.permission.RECEIVE_SMS);
        }
        if (checkSelfPermission(android.Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            missing.add(android.Manifest.permission.SEND_SMS);
        }
        if (!missing.isEmpty()) {
            requestPermissions(missing.toArray(new String[0]), REQ_SMS);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Recompute from the live permission state (it may have changed in
        // Settings). Deliberately do not reset the reply text here: that would
        // discard what the user just typed whenever the permission dialog or
        // another activity caused a resume.
        b.chkEnable.setChecked(smsGranted() && Prefs.smsAutoReplyEnabled(this));
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_SMS) return;
        boolean granted = smsGranted();
        if (granted) {
            b.chkEnable.setChecked(Prefs.smsAutoReplyEnabled(this));
            Toast.makeText(this, R.string.sms_perm_granted, Toast.LENGTH_SHORT).show();
        } else {
            boolean permanentlyDenied = false;
            for (int i = 0; i < grantResults.length; i++) {
                if (grantResults[i] != PackageManager.PERMISSION_GRANTED
                        && i < permissions.length
                        && !shouldShowRequestPermissionRationale(permissions[i])) {
                    permanentlyDenied = true;
                }
            }
            Toast.makeText(this, permanentlyDenied
                            ? R.string.perm_permanently_denied
                            : R.string.sms_perm_denied,
                    Toast.LENGTH_LONG).show();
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
