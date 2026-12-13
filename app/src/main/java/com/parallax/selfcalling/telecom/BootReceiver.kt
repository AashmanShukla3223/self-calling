package com.parallax.selfcalling.telecom

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.parallax.selfcalling.util.CallScheduler

/**
 * Restores scheduled incoming calls after a reboot: AlarmManager alarms do not
 * survive power cycles, so future pending entries are re-registered here.
 * Entries whose time passed while the device was off are dropped (see
 * [CallScheduler.restoreAfterBoot]) rather than rung late. Also re-registers
 * the Telecom account in case the system purged it while powered off.
 *
 * BOOT_COMPLETED is a protected system broadcast; although this receiver is
 * exported (required to receive system broadcasts), apps cannot forge it.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(c: Context, i: Intent) {
        val action = i.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED
            && action != "android.intent.action.QUICKBOOT_POWERON"
        ) {
            return
        }
        try {
            TelecomHelper.ensureRegistered(c)
        } catch (_: Exception) {
        }
        try {
            CallScheduler.restoreAfterBoot(c)
        } catch (e: Exception) {
            android.util.Log.w("SelfCall", "boot restore failed: ${e.message}")
        }
    }
}
