package com.parallax.selfcalling.telecom

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import com.parallax.selfcalling.MainActivity
import com.parallax.selfcalling.R
import com.parallax.selfcalling.util.CallScheduler
import com.parallax.selfcalling.util.Prefs
import com.parallax.selfcalling.util.Preset

/**
 * Foreground wait + fire: rings one or more simulated incoming calls after exact Handler delays.
 * Each pending call is tracked independently (numbered) and the notification shows a live
 * countdown for the earliest one. Kotlin.
 */
class FgsIncomingService : Service() {

    private val h = Handler(Looper.getMainLooper())
    private val entries = mutableListOf<FireEntry>()

    data class FireEntry(val id: Int, val fireAt: Long, val runnable: Runnable)

    override fun onCreate() {
        super.onCreate()
        synchronized(this.javaClass) { liveInstance = this }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /** Drops one countdown entry (used by CallScheduler.cancelOne). */
    fun removeEntry(id: Int) {
        val removed: List<FireEntry>
        synchronized(entries) {
            removed = entries.filter { it.id == id }
            entries.removeAll { it.id == id }
        }
        for (e in removed) h.removeCallbacks(e.runnable)
        if (removed.isEmpty()) return
        if (synchronized(entries) { entries.isEmpty() }) {
            stopSelf()
        } else {
            updateNotification()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            synchronized(entries) {
                for (e in entries) h.removeCallbacks(e.runnable)
                entries.clear()
            }
            CallScheduler.cancel(this)
            stopSelf()
            return START_NOT_STICKY
        }
        val id = intent?.getIntExtra("id", -1) ?: -1
        val snapshotJson = intent?.getStringExtra(EXTRA_PRESET_SNAPSHOT)
        val presetSnapshot = if (snapshotJson != null) {
            try { Preset.fromJson(org.json.JSONObject(snapshotJson)) } catch (_: Exception) { null }
        } else null
        val presetIndex = intent?.getIntExtra(EXTRA_PRESET_INDEX, -1) ?: -1
        val ringTimeout = intent?.getIntExtra(EXTRA_RING_TIMEOUT, -1) ?: -1
        val delayMs = intent?.getLongExtra(EXTRA_DELAY_MS, 0L) ?: 0L
        val fireAt = System.currentTimeMillis() + delayMs.coerceAtLeast(0L)

        val holder = arrayOfNulls<Runnable>(1)
        val runnable = Runnable {
            try {
                // Exactly one of {this countdown, the AlarmManager backstop}
                // may ring a given scheduled call; the loser stands down.
                if (CallScheduler.claimFired(this, id)) {
                    if (presetSnapshot != null) {
                        TelecomHelper.simulateIncoming(this, presetSnapshot, ringTimeout)
                    } else if (presetIndex >= 0) {
                        TelecomHelper.simulateIncoming(this, presetIndex)
                    } else {
                        TelecomHelper.simulateIncoming(this)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("SelfCall", "delayed incoming: ${e.message}")
            } finally {
                synchronized(entries) { entries.removeAll { it.runnable === holder[0] } }
                updateNotification()
                if (synchronized(entries) { entries.isEmpty() }) stopSelf()
            }
        }
        holder[0] = runnable
        val entry = FireEntry(id, fireAt, runnable)
        synchronized(entries) {
            // A duplicate delivery for the same id replaces, never double-rings.
            if (id >= 0) {
                for (old in entries.filter { it.id == id }) h.removeCallbacks(old.runnable)
                entries.removeAll { it.id == id }
            }
            entries.add(entry)
        }

        h.postDelayed(runnable, delayMs.coerceAtLeast(0L))
        updateNotification()
        return START_NOT_STICKY
    }

    private fun updateNotification() {
        val snapshot = synchronized(entries) { entries.toList() }
        if (snapshot.isEmpty()) return
        val earliest = snapshot.minByOrNull { it.fireAt }!!
        val count = snapshot.size
        val title = getString(R.string.app_name)
        val left = CallScheduler.fmtLeft(earliest.fireAt - System.currentTimeMillis())
        val text = if (count == 1) {
            getString(R.string.pending_notification_one, left)
        } else {
            resources.getQuantityString(R.plurals.pending_notification_many, count, count, left)
        }
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                getSystemService(NotificationManager::class.java)?.createNotificationChannel(
                    NotificationChannel("selfcall_pending", title, NotificationManager.IMPORTANCE_LOW))
            } catch (_: Exception) {
            }
        }

        val open = PendingIntent.getActivity(this, 0,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val cancel = PendingIntent.getBroadcast(this, 0,
            Intent(this, CallAlarmReceiver::class.java)
                .setAction(CallAlarmReceiver.ACTION_CANCEL_PENDING),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val builder: Notification.Builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, "selfcall_pending")
                .setChronometerCountDown(true)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        builder.setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_timer)
            .setWhen(earliest.fireAt)
            .setUsesChronometer(true)
            .setOngoing(true)
            .setContentIntent(open)
            .addAction(Notification.Action.Builder(
                Icon.createWithResource(this, R.drawable.ic_clear),
                getString(R.string.action_cancel), cancel).build())
        val n: Notification = builder.build()
        // Called for every startForegroundService() delivery, not just the first:
        // the system expects a startForeground() for each one while the service
        // is alive. Repeating it with the same id simply refreshes the notification.
        //
        // Always PHONE_CALL, never SHORT_SERVICE: a short service is killed after
        // 3 minutes on Android 14+, and a countdown may wait 3 minutes per entry
        // (or longer with several entries). PHONE_CALL has no such timeout and
        // this app holds MANAGE_OWN_CALLS + FOREGROUND_SERVICE_PHONE_CALL.
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(2001, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL)
            } else {
                startForeground(2001, n)
            }
        } catch (e: Exception) {
            // Never crash the app because a background FGS start was refused;
            // the AlarmManager backstop still rings the scheduled call.
            android.util.Log.w("SelfCall", "pending-call notification failed: ${e.message}")
            stopSelf()
        }
    }

    override fun onDestroy() {
        synchronized(entries) {
            for (e in entries) h.removeCallbacks(e.runnable)
            entries.clear()
        }
        synchronized(this.javaClass) {
            if (liveInstance === this) liveInstance = null
        }
        super.onDestroy()
    }

    companion object {
        @Volatile private var liveInstance: FgsIncomingService? = null

        /** Cancels one countdown entry in the running service, if any. No service is started. */
        @JvmStatic
        fun cancelEntry(id: Int) {
            liveInstance?.removeEntry(id)
        }
        const val EXTRA_DELAY_MS = "delay_ms"
        const val EXTRA_PRESET_INDEX = "preset_index"
        const val EXTRA_PRESET_SNAPSHOT = "preset_snapshot"
        const val EXTRA_RING_TIMEOUT = "ring_timeout"
        const val ACTION_CANCEL = "com.parallax.selfcalling.CANCEL_WAIT"
    }
}