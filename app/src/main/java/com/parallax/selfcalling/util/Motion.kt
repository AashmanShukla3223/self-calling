package com.parallax.selfcalling.util

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import com.parallax.selfcalling.R

/**
 * Small, dependency-free motion helpers: tactile press feedback and gentle
 * overshoot entrances.
 *
 * <p>Everything here is optional polish: motion is skipped when the system
 * animation scale is 0 (reduce motion / developer settings), durations are
 * short, and only transform/alpha properties are animated, so it stays smooth
 * on 2015-era hardware such as the Galaxy J7.
 */
object Motion {

    private const val PRESS_SCALE = 0.94f
    private const val PRESS_IN_MS = 90L
    private const val RELEASE_MS = 240L
    private const val OVERSHOOT_TENSION = 2.4f

    /** Whether the system currently allows animations (scale > 0). */
    @JvmStatic
    fun animationsEnabled(c: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) return false
        return try {
            Settings.Global.getFloat(
                c.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        } catch (_: Exception) {
            true
        }
    }

    /** Attaches press feedback to the buttons of an activity's initial view tree. */
    @JvmStatic
    fun install(a: Activity) {
        if (!animationsEnabled(a)) return
        val root = a.findViewById<ViewGroup>(android.R.id.content) ?: return
        root.post { attach(root) }
    }

    private fun attach(v: View) {
        // Buttons, icon buttons and clickable text (chips, inline actions).
        if (v is Button || v is ImageButton || (v is TextView && v.isClickable)) {
            bounceOnTouch(v)
        }
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) attach(v.getChildAt(i))
        }
    }

    /**
     * Press-in shrinks slightly; release springs back with one small overshoot.
     * The listener never consumes the event, so clicks and ripples behave as before.
     */
    @JvmStatic
    fun bounceOnTouch(v: View) {
        if (v.getTag(R.id.motion_tag) != null) return
        v.setTag(R.id.motion_tag, true)
        v.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    view.animate().cancel()
                    view.animate()
                        .scaleX(PRESS_SCALE).scaleY(PRESS_SCALE)
                        .setDuration(PRESS_IN_MS)
                        .setInterpolator(DecelerateInterpolator())
                        .start()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    view.animate().cancel()
                    view.animate()
                        .scaleX(1f).scaleY(1f)
                        .setDuration(RELEASE_MS)
                        .setInterpolator(OvershootInterpolator(OVERSHOOT_TENSION))
                        .start()
                }
            }
            false
        }
    }

    /** Gentle overshoot entrance for a card, FAB or dialog content. */
    @JvmStatic
    @JvmOverloads
    fun popIn(v: View, delayMs: Long = 0L) {
        if (!animationsEnabled(v.context)) return
        v.alpha = 0f
        v.scaleX = 0.92f
        v.scaleY = 0.92f
        v.animate()
            .alpha(1f).scaleX(1f).scaleY(1f)
            .setStartDelay(delayMs)
            .setDuration(320L)
            .setInterpolator(OvershootInterpolator(1.6f))
            .start()
    }
}
