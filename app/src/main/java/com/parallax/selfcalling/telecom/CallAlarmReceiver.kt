package com.parallax.selfcalling.telecom

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.parallax.selfcalling.util.CallScheduler
import com.parallax.selfcalling.util.Preset

/** Fired by AlarmManager when a delayed simulated incoming call is due. Kotlin. */
class CallAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(c: Context, i: Intent) {
        // Notification action: drop every pending call and their countdowns.
        if (i.action == ACTION_CANCEL_PENDING) {
            CallScheduler.cancel(c)
            return
        }
        val id = i.getIntExtra("id", -1)
        val snapshot = i.getStringExtra(FgsIncomingService.EXTRA_PRESET_SNAPSHOT)
        val ringTimeout = i.getIntExtra("ring_timeout", -1)
        val s = Intent(c, FgsIncomingService::class.java)
            .putExtra(FgsIncomingService.EXTRA_PRESET_SNAPSHOT, snapshot)
            .putExtra(FgsIncomingService.EXTRA_RING_TIMEOUT, ringTimeout)
            .putExtra("id", id)
        try {
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(s) else c.startService(s)
            // The service's runnable claims the pending entry and rings.
        } catch (e: Exception) {
            // Background FGS start refused (Android 12+ limits can occasionally
            // reject even alarm-triggered starts). Ring directly instead of
            // silently dropping the call; claimFired keeps this to one ring.
            android.util.Log.w("SelfCall", "receiver FGS start failed, ringing directly: ${e.message}")
            try {
                if (CallScheduler.claimFired(c, id)) {
                    val preset = snapshot?.let {
                        try {
                            Preset.fromJson(org.json.JSONObject(it))
                        } catch (_: Exception) {
                            null
                        }
                    }
                    if (preset != null) {
                        TelecomHelper.simulateIncoming(c, preset, ringTimeout)
                    } else {
                        TelecomHelper.simulateIncoming(c)
                    }
                }
            } catch (e2: Exception) {
                android.util.Log.w("SelfCall", "receiver direct ring failed: ${e2.message}")
            }
        }
    }

    companion object {
        /** Sent by the pending-call notification's Cancel action. */
        const val ACTION_CANCEL_PENDING = "com.parallax.selfcalling.CANCEL_PENDING"
    }
}
