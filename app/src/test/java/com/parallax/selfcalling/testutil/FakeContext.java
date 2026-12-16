package com.parallax.selfcalling.testutil;

import android.content.ComponentName;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal {@link Context} for JVM unit tests.
 *
 * <p>Extends {@link ContextWrapper} with a null base: only the members used by
 * the code under test are overridden, everything else keeps the (mocked)
 * framework defaults. Provides in-memory SharedPreferences, no system
 * services, a temp files directory, a configurable permission result and
 * recorded service intents.
 */
public final class FakeContext extends ContextWrapper {

    private final Map<String, FakeSharedPreferences> prefs = new HashMap<>();
    private final List<Intent> startedServices = new ArrayList<>();
    private final List<Intent> stoppedServices = new ArrayList<>();
    private final File filesDir;
    private int permission = PackageManager.PERMISSION_GRANTED;
    private int stopServiceCalls;

    public FakeContext() {
        super(null);
        filesDir = new File(System.getProperty("java.io.tmpdir"),
                "selfcall-test-" + System.nanoTime());
        //noinspection ResultOfMethodCallIgnored
        filesDir.mkdirs();
    }

    @Override
    public SharedPreferences getSharedPreferences(String name, int mode) {
        synchronized (prefs) {
            FakeSharedPreferences p = prefs.get(name);
            if (p == null) {
                p = new FakeSharedPreferences();
                prefs.put(name, p);
            }
            return p;
        }
    }

    /** Direct access to one preferences file (created on first use). */
    public FakeSharedPreferences prefs(String name) {
        return (FakeSharedPreferences) getSharedPreferences(name, Context.MODE_PRIVATE);
    }

    @Override
    public Object getSystemService(String name) {
        return null;
    }

    @Override
    public String getSystemServiceName(Class<?> serviceClass) {
        return null;
    }

    @Override
    public Context getApplicationContext() {
        return this;
    }

    @Override
    public String getPackageName() {
        return "com.parallax.selfcalling";
    }

    @Override
    public int checkPermission(String permission, int pid, int uid) {
        return this.permission;
    }

    @Override
    public int checkSelfPermission(String permission) {
        return this.permission;
    }

    /** Changes what {@link #checkSelfPermission(String)} returns for every permission. */
    public void setPermission(int result) {
        permission = result;
    }

    @Override
    public ComponentName startService(Intent service) {
        startedServices.add(service);
        return null;
    }

    @Override
    public ComponentName startForegroundService(Intent service) {
        startedServices.add(service);
        return null;
    }

    @Override
    public boolean stopService(Intent service) {
        stopServiceCalls++;
        if (service != null) stoppedServices.add(service);
        return true;
    }

    public List<Intent> startedServices() {
        return startedServices;
    }

    public List<Intent> stoppedServices() {
        return stoppedServices;
    }

    /** Number of stopService() calls, including ones with a mocked-out Intent. */
    public int stopServiceCalls() {
        return stopServiceCalls;
    }

    @Override
    public File getFilesDir() {
        return filesDir;
    }

    @Override
    public File getCacheDir() {
        return filesDir;
    }
}
