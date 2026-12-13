package com.parallax.selfcalling.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import com.parallax.selfcalling.R
import com.parallax.selfcalling.telecom.CallAlarmReceiver
import com.parallax.selfcalling.telecom.FgsIncomingService
import com.parallax.selfcalling.telecom.TelecomHelper
import org.json.JSONArray
import org.json.JSONObject

/**
 * Schedules "Simulate incoming call". Each call is independent: scheduling on one preset does
 * not cancel pending calls on other presets. Waits survive process death via AlarmManager.
 */
object CallScheduler {

    private const val KEY_PENDING = "incoming_pending"
    private const val KEY_NEXT_ID = "incoming_next_id"

    data class Pending(val id: Int, val at: Long, val preset: Preset, val ringTimeout: Int = -1)

    private fun sp(c: Context) = c.getSharedPreferences("selfcall", Context.MODE_PRIVATE)

    @Synchronized
    private fun load(c: Context): MutableList<Pending> {
        val out = mutableListOf<Pending>()
        try {
            val arr = JSONArray(sp(c).getString(KEY_PENDING, "[]"))
            for (i in 0 until arr.length()) {
                // Skip one malformed entry instead of losing every pending call.
                try {
                    val o = arr.getJSONObject(i)
                    val preset = if (o.has("preset") && o.get("preset") is JSONObject) {
                        Preset.fromJson(o.getJSONObject("preset"))
                    } else {
                        val idx = o.optInt("presetIndex", Prefs.activeIndex(c))
                        val all = Prefs.presets(c)
                        all.getOrElse(idx) { Prefs.activePreset(c) }
                    }
                    out.add(Pending(o.getInt("id"), o.getLong("at"), preset, o.optInt("ringTimeout", -1)))
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        }
        // De-duplicate by id (a corrupted/double-written list must not double-ring).
        return out.distinctBy { it.id }.toMutableList()
    }

    @Synchronized
    private fun save(c: Context, list: List<Pending>) {
        val arr = JSONArray()
        for (p in list) {
            val o = JSONObject()
            o.put("id", p.id)
            o.put("at", p.at)
            o.put("preset", p.preset.toJson())
            o.put("ringTimeout", p.ringTimeout)
            arr.put(o)
        }
        sp(c).edit().putString(KEY_PENDING, arr.toString()).apply()
    }

    @Synchronized
    private fun nextId(c: Context): Int {
        val n = sp(c).getInt(KEY_NEXT_ID, 1)
        sp(c).edit().putInt(KEY_NEXT_ID, n + 1).apply()
        return n
    }

    private fun alarmOp(c: Context, id: Int, preset: Preset, ringTimeout: Int): PendingIntent =
        PendingIntent.getBroadcast(
            c, id,
            Intent(c, CallAlarmReceiver::class.java)
                .setAction("com.parallax.selfcalling.FIRE_INCOMING")
                .putExtra("id", id)
                .putExtra("preset_snapshot", preset.toJson().toString())
                .putExtra("ring_timeout", ringTimeout),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /**
     * Whether exact alarms may be scheduled right now. SCHEDULE_EXACT_ALARM is
     * special app access (Settings), not a runtime permission; on API 31+ the
     * only reliable check is AlarmManager.canScheduleExactAlarms(). A Security-
     * or RemoteException here is treated as "not allowed" (fail to window alarms).
     */
    @JvmStatic
    fun canScheduleExact(c: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        return try {
            val am = c.getSystemService(AlarmManager::class.java) ?: return false
            am.canScheduleExactAlarms()
        } catch (_: Exception) {
            false
        }
    }

    /**
     * (Re)registers the AlarmManager alarm for one pending call. Uses an inexact
     * window when exact alarms are unavailable or were revoked between the check
     * and the call (setExactAndAllowWhileIdle throws SecurityException then).
     * PendingIntent identity is (action, requestCode=id), so re-registering the
     * same id replaces the previous alarm instead of duplicating it.
     */
    private fun registerAlarm(c: Context, p: Pending) {
        val am = try {
            c.getSystemService(AlarmManager::class.java)
        } catch (_: Exception) {
            null
        } ?: return
        val op = alarmOp(c, p.id, p.preset, p.ringTimeout)
        if (canScheduleExact(c)) {
            try {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, p.at, op)
                return
            } catch (_: Exception) {
                // Permission revoked in the race window: fall through to a window.
            }
        }
        try {
            am.setWindow(AlarmManager.RTC_WAKEUP, p.at, 15_000, op)
        } catch (_: Exception) {
        }
    }

    /**
     * Restores pending calls after reboot (BootReceiver) or returns them for
     * re-registration: drops entries whose time passed while the device was off
     * (ringing late for a stale simulated call would be surprising and wrong),
     * re-registers alarms for the rest. Idempotent — safe to call repeatedly.
     */
    @JvmStatic
    @Synchronized
    fun restoreAfterBoot(c: Context): Int {
        val now = System.currentTimeMillis()
        val future = load(c).filter { it.at > now }
        save(c, future)
        for (p in future) registerAlarm(c, p)
        return future.size
    }

    /** Opens system exact-alarm settings when a long delayed ring would miss the clock. */
    @JvmStatic
    fun ensureExactAlarms(c: Context) {
        if (Build.VERSION.SDK_INT < 31) return
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        if (am.canScheduleExactAlarms()) return
        Toast.makeText(c, R.string.exact_alarm_needed, Toast.LENGTH_LONG).show()
        try {
            c.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                .setData(Uri.parse("package:${c.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }

    /** Schedules a new independent incoming call; does not cancel other pending ones. */
    @JvmStatic
    fun fireIncoming(c: Context, delaySec: Int) {
        fireIncoming(c, delaySec, Prefs.activePreset(c), -1)
    }

    /** Schedules a new independent incoming call for an explicit (possibly snapshotted) preset. */
    @JvmStatic
    @JvmOverloads
    fun fireIncoming(c: Context, delaySec: Int, preset: Preset, ringTimeout: Int = -1) {
        fireIncomingAt(c, System.currentTimeMillis() + delaySec * 1000L, preset, ringTimeout)
    }

    /** Schedules a ring at an absolute epoch-millisecond time (date + time + seconds). */
    @JvmStatic
    fun fireIncomingAt(c: Context, at: Long) {
        fireIncomingAt(c, at, Prefs.activePreset(c), -1)
    }

    @JvmStatic
    @JvmOverloads
    @Synchronized
    fun fireIncomingAt(c: Context, at: Long, preset: Preset, ringTimeout: Int = -1) {
        val delayMs = at - System.currentTimeMillis()
        if (delayMs <= 0) {
            TelecomHelper.simulateIncoming(c, preset, ringTimeout)
            return
        }
        val delaySec = (delayMs + 999) / 1000
        val id = nextId(c)
        val pending = Pending(id, at, preset, ringTimeout)
        val list = load(c)
        list.add(pending)
        save(c, list)

        // Always register an AlarmManager backstop. Short waits ring via the
        // foreground service (on-time countdown notification), but if the
        // process/service dies first the alarm still fires; claimFired() in
        // both paths guarantees exactly one ring. Long waits rely on the
        // alarm alone (no service running for hours).
        registerAlarm(c, pending)

        if (delaySec <= 180) {
            // short wait: use foreground service for on-time ring
            val s = Intent(c, FgsIncomingService::class.java)
                .putExtra(FgsIncomingService.EXTRA_DELAY_MS, delayMs)
                .putExtra(FgsIncomingService.EXTRA_PRESET_SNAPSHOT, preset.toJson().toString())
                .putExtra(FgsIncomingService.EXTRA_RING_TIMEOUT, ringTimeout)
                .putExtra("id", id)
            try {
                if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(s) else c.startService(s)
            } catch (_: Exception) {
                // Foreground start refused (background limits): the alarm
                // backstop above still rings the call.
            }
            return
        }

        if (!canScheduleExact(c)) ensureExactAlarms(c)
    }

    /** Cancels ALL pending incoming calls. */
    @JvmStatic
    @Synchronized
    fun cancel(c: Context) {
        for (p in load(c)) {
            try {
                c.getSystemService(AlarmManager::class.java)?.cancel(alarmOp(c, p.id, p.preset, p.ringTimeout))
            } catch (_: Exception) {
            }
        }
        try {
            c.stopService(Intent(c, FgsIncomingService::class.java)
                .setAction(FgsIncomingService.ACTION_CANCEL))
        } catch (_: Exception) {
        }
        save(c, emptyList())
    }

    /** Cancels one pending call by id, including its in-service countdown entry. */
    @JvmStatic
    @Synchronized
    fun cancelOne(c: Context, id: Int) {
        val list = load(c)
        val target = list.firstOrNull { it.id == id } ?: run {
            // Still tell a live FGS service to drop the entry, if any.
            FgsIncomingService.cancelEntry(id)
            return
        }
        try {
            c.getSystemService(AlarmManager::class.java)?.cancel(alarmOp(c, target.id, target.preset, target.ringTimeout))
        } catch (_: Exception) {
        }
        save(c, list.filter { it.id != id })
        FgsIncomingService.cancelEntry(id)
    }

    /** Epoch ms of the earliest pending call; 0 = none. */
    @JvmStatic
    fun pendingAt(c: Context): Long {
        val list = load(c)
        return list.minByOrNull { it.at }?.at ?: 0L
    }

    /** Number of pending calls. */
    @JvmStatic
    fun pendingCount(c: Context): Int = load(c).size

    /** Returns the earliest pending call's preset (or active). */
    @JvmStatic
    fun pendingPreset(c: Context): Preset =
        load(c).minByOrNull { it.at }?.preset ?: Prefs.activePreset(c)

    /** Removes a fired pending entry by id. */
    @JvmStatic
    @Synchronized
    fun clearFired(c: Context, id: Int) {
        if (id < 0) return
        save(c, load(c).filter { it.id != id })
    }

    /**
     * Atomically claims a pending call for firing: removes it and returns true
     * only for the first caller. The FGS countdown and the AlarmManager backstop
     * race at the ring time; whichever claims first rings, the other stands down,
     * so a scheduled call can never ring twice. Legacy ids (&lt; 0) always claim.
     */
    @JvmStatic
    @Synchronized
    fun claimFired(c: Context, id: Int): Boolean {
        if (id < 0) return true
        val list = load(c)
        if (list.none { it.id == id }) return false
        save(c, list.filter { it.id != id })
        return true
    }

    /** "in 3s" / "in 12min 05s" / "in 2h 05min 09s" — time left until the earliest ring. */
    @JvmStatic
    fun fmtLeft(ms: Long): String {
        val s = (ms.coerceAtLeast(0) + 999) / 1000
        val sec = s % 60
        return when {
            s < 60 -> "in ${s}s"
            s < 3600 -> "in ${s / 60}min ${String.format(java.util.Locale.getDefault(), "%02d", sec)}s"
            else -> {
                val h = s / 3600
                val m = (s % 3600) / 60
                "in ${h}h ${String.format(java.util.Locale.getDefault(), "%02d", m)}min " +
                        String.format(java.util.Locale.getDefault(), "%02d", sec) + "s"
            }
        }
    }
}