package com.parallax.selfcalling.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.parallax.selfcalling.R
import com.parallax.selfcalling.RadioActivity
import com.parallax.selfcalling.receiver.RadioControlReceiver
import com.parallax.selfcalling.util.RadioClip
import com.parallax.selfcalling.util.RadioStation
import com.parallax.selfcalling.util.RadioStore
import java.io.File

/** Plays a scripted FM broadcast into the call's voice path:
 *  intro → 5 shuffled songs → 5 ads → intro → 5 shuffled songs → station song → next station. */
object RadioShowPlayer {

    private data class Segment(val path: String, val label: String)

    private const val CHANNEL = "selfcall_fm_radio"
    private const val NOTIF_ID = 9137

    private val main = Handler(Looper.getMainLooper())
    private var ctx: Context? = null
    private var player: MediaPlayer? = null
    private var am: AudioManager? = null
    private var prevMode = 0
    private var station: RadioStation? = null
    private var queue = mutableListOf<Segment>()
    private var index = 0
    private var started = false
    private var paused = false

    /** Java-friendly callback for the Radio screen's Now Playing card. */
    interface UpdateListener {
        fun onUpdate(station: String?, segment: String?)
    }

    /** Set by the Radio screen while it is visible. */
    var listener: UpdateListener? = null

    @JvmStatic
    fun isRunning(): Boolean = started

    @JvmStatic
    fun isPaused(): Boolean = paused

    @JvmStatic
    fun currentStationName(): String? = station?.name

    @JvmStatic
    fun currentSegmentLabel(): String? = queue.getOrNull(index)?.label

    @JvmStatic
    @Synchronized
    fun start(context: Context) {
        stopInternal()
        ctx = context.applicationContext
        val st = RadioStore.activeStation(context) ?: RadioStore.stations(context).firstOrNull()
            ?: return
        station = st
        queue = buildQueue(st)
        if (queue.isEmpty()) {
            station = null
            return
        }
        am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        am?.let {
            prevMode = it.mode
            it.mode = AudioManager.MODE_IN_COMMUNICATION
        }
        started = true
        paused = false
        index = 0
        playCurrent()
    }

    @JvmStatic
    @Synchronized
    fun stop() = stopInternal()

    @JvmStatic
    @Synchronized
    fun pause() {
        if (!started || paused) return
        try {
            player?.pause()
            paused = true
            CallRecorder.setRemotePaused(true)
            notifyUpdate()
            postNotification()
        } catch (_: Exception) {
        }
    }

    @JvmStatic
    @Synchronized
    fun resume() {
        if (!started || !paused) return
        try {
            player?.start()
            paused = false
            CallRecorder.setRemotePaused(false)
            notifyUpdate()
            postNotification()
        } catch (_: Exception) {
        }
    }

    @JvmStatic
    @Synchronized
    fun toggle() {
        if (paused) resume() else pause()
    }

    @JvmStatic
    @Synchronized
    fun next() {
        if (!started || queue.isEmpty()) return
        index = (index + 1) % queue.size
        playCurrent()
    }

    @JvmStatic
    @Synchronized
    fun nextStation() {
        val context = ctx ?: return
        val next = RadioStore.nextStation(context) ?: return
        station = next
        if (!started) {
            notifyUpdate()
            return
        }
        queue = buildQueue(next)
        index = 0
        if (queue.isEmpty()) stopInternal() else playCurrent()
    }

    private fun readable(path: String?): String? {
        if (path.isNullOrEmpty()) return null
        val f = File(path)
        return if (f.exists() && f.canRead() && f.length() > 0) f.absolutePath else null
    }

    private fun addClip(q: MutableList<Segment>, clip: RadioClip?, label: String) {
        val path = readable(clip?.path) ?: return
        q.add(Segment(path, label))
    }

    private fun buildQueue(st: RadioStation): MutableList<Segment> {
        val q = mutableListOf<Segment>()
        addClip(q, st.intro, "Intro · ${st.name}")
        val songs = st.songs.mapNotNull { s ->
            readable(s.path)?.let { path -> Pair(path, s.title.ifEmpty { File(path).name }) }
        }
        fun addSongBlock() {
            if (songs.isEmpty()) return
            val shuffled = songs.shuffled()
            for (i in 0 until 5) {
                val item = shuffled[i % shuffled.size]
                q.add(Segment(item.first, "Song · ${item.second}"))
            }
        }
        addSongBlock()
        for (i in 0 until 5) addClip(q, st.ads.getOrNull(i), "Ad ${i + 1}")
        addClip(q, st.intro, "Intro · ${st.name}")
        addSongBlock()
        addClip(q, st.companySong, "Company song · ${st.name}")
        return q
    }

    private fun playCurrent() {
        if (!started || queue.isEmpty()) return
        if (index >= queue.size) {
            onCycleDone()
            return
        }
        releasePlayer()
        val seg = queue[index]
        try {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(seg.path)
                isLooping = false
                setOnCompletionListener { main.post { advance() } }
                setOnErrorListener { _, _, _ ->
                    main.post { advance() }
                    true
                }
                prepare()
                start()
            }
            paused = false
            CallRecorder.setRemoteFile(seg.path)
            notifyUpdate()
            postNotification()
        } catch (_: Exception) {
            main.post { advance() }
        }
    }

    private fun advance() {
        if (!started) return
        index++
        if (index >= queue.size) onCycleDone() else playCurrent()
    }

    private fun onCycleDone() {
        val context = ctx
        if (context == null) {
            stopInternal()
            return
        }
        val next = RadioStore.nextStation(context) ?: run {
            stopInternal()
            return
        }
        station = next
        queue = buildQueue(next)
        if (queue.isEmpty()) {
            stopInternal()
            return
        }
        index = 0
        playCurrent()
    }

    private fun releasePlayer() {
        player?.let {
            try {
                it.setOnCompletionListener(null)
                it.setOnErrorListener(null)
                it.stop()
            } catch (_: Exception) {
            }
            try {
                it.release()
            } catch (_: Exception) {
            }
        }
        player = null
    }

    private fun stopInternal() {
        CallRecorder.clearRemoteFile()
        releasePlayer()
        started = false
        paused = false
        index = 0
        queue.clear()
        station = null
        am?.let {
            try {
                it.mode = prevMode
            } catch (_: Exception) {
            }
        }
        am = null
        clearNotification()
        ctx = null
        notifyUpdate()
    }

    private fun notifyUpdate() {
        listener?.onUpdate(station?.name, queue.getOrNull(index)?.label)
    }

    private fun actionPending(context: Context, action: String, code: Int): PendingIntent {
        val i = Intent(context, RadioControlReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context, code, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun postNotification() {
        val context = ctx ?: return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "FM Radio", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, RadioActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(context, CHANNEL)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        builder.setContentTitle(station?.name ?: context.getString(R.string.radio_title))
            .setContentText(queue.getOrNull(index)?.label ?: "")
            .setSmallIcon(R.drawable.ic_radio)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                if (paused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
                context.getString(if (paused) R.string.radio_play else R.string.radio_pause),
                actionPending(context, RadioControlReceiver.ACTION_TOGGLE, 1)
            )
            .addAction(
                android.R.drawable.ic_media_next,
                context.getString(R.string.radio_next),
                actionPending(context, RadioControlReceiver.ACTION_NEXT, 2)
            )
            .addAction(
                R.drawable.ic_radio,
                context.getString(R.string.radio_next_station),
                actionPending(context, RadioControlReceiver.ACTION_NEXT_STATION, 3)
            )
        nm.notify(NOTIF_ID, builder.build())
    }

    private fun clearNotification() {
        val context = ctx ?: return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(NOTIF_ID)
    }
}
