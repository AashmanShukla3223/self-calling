package com.parallax.selfcalling.telecom;

import android.content.Context;
import android.telecom.Connection;

import com.parallax.selfcalling.audio.CallFilePlayer;
import com.parallax.selfcalling.audio.CallRecorder;
import com.parallax.selfcalling.audio.LoopbackEngine;
import com.parallax.selfcalling.audio.RadioShowPlayer;
import com.parallax.selfcalling.util.Preset;

import java.util.ArrayList;
import java.util.List;

/**
 * Process-wide bookkeeping for self-call connections and conferences.
 *
 * <p>Two jobs:
 * <ul>
 *     <li>Keep the dialer's merge button reachable: standalone calls which are active or
 *     held are mutually "conferenceable"; a conference is conferenceable with every
 *     standalone call that could still join it.</li>
 *     <li>Make the in-call voice follow the call that currently owns the audio path.
 *     The loopback/file players are singletons, so without this a conference child ending
 *     (or a swap) would stop the audio of the call that is still active.</li>
 * </ul>
 */
public final class SelfCallRegistry {

    /** Keeps the fake conference at a phone-like size. */
    static final int MAX_CONFERENCE_SIZE = 5;

    private static final List<SelfCallConnection> sCalls = new ArrayList<>();
    private static final List<SelfCallConference> sConferences = new ArrayList<>();

    private static SelfCallConnection sAudioOwner;
    private static boolean sAudioStarted;
    private static boolean sMuted;
    /** The call whose voice engine was paused by Hold, so Unhold resumes instead of restarting. */
    private static SelfCallConnection sPausedConnection;
    private static boolean sAudioPaused;

    private SelfCallRegistry() {
    }

    static synchronized void addCall(SelfCallConnection c) {
        if (!sCalls.contains(c)) {
            sCalls.add(c);
        }
        refreshConferenceables();
    }

    static synchronized void addConference(SelfCallConference c) {
        if (!sConferences.contains(c)) {
            sConferences.add(c);
        }
        refreshConferenceables();
    }

    static synchronized void onConferenceEnded(SelfCallConference c) {
        sConferences.remove(c);
        refreshConferenceables();
    }

    /**
     * Called when a connection leaves the call (hang-up, missed ring, conference split).
     * Detaches it from its conference and gives the voice path to another active call.
     */
    static synchronized void onCallEnded(SelfCallConnection c) {
        sCalls.remove(c);

        // A held call can end while another call owns the audio path. Drop its paused
        // state and hand the path back to the remaining call.
        if (sPausedConnection == c) {
            clearPaused();
            if (sAudioOwner != null) {
                startAudio(sAudioOwner);
            }
        }

        SelfCallConference conf = c.getSelfCallConference();
        if (conf != null) {
            conf.onChildEnded(c);
        }

        if (sAudioOwner == c) {
            sAudioOwner = firstActive(c);
            if (sAudioOwner == null) {
                stopAudio();
            } else if (!sMuted) {
                startAudio(sAudioOwner);
            } else {
                pauseAudio(sAudioOwner.getPreset().voice, sAudioOwner);
            }
        }

        if (sCalls.isEmpty()) {
            sMuted = false;
            sAudioOwner = null;
            stopAudio();
        }

        refreshConferenceables();
    }

    /** Called for every connection state transition. */
    static synchronized void onConnectionStateChanged(SelfCallConnection c) {
        if (c.isEnded()) return;

        if (c.getState() == Connection.STATE_ACTIVE) {
            boolean changed = sAudioOwner != c;
            if (sAudioOwner == null || sAudioOwner.getState() != Connection.STATE_ACTIVE) {
                sAudioOwner = c;
                changed = true;
            }
            if (sAudioPaused && sPausedConnection == c) {
                // Un-hold of the voice we paused: keep the current track/position.
                if (!sMuted) resumeAudio();
            } else {
                if (sAudioPaused) clearPaused();
                if (!sMuted && (changed || !sAudioStarted)) {
                    startAudio(sAudioOwner);
                }
            }
        } else if (sAudioOwner == c) {
            // Capture the voice mode before sAudioOwner is reassigned — otherwise a
            // single held call looks like "no owner" and the player gets stopped.
            String voice = c.getPreset().voice;
            sAudioOwner = firstActive(c);
            if (sAudioOwner != null) {
                clearPaused();
                if (!sMuted) startAudio(sAudioOwner);
            } else {
                pauseAudio(voice, c);
            }
        }

        SelfCallConference conf = c.getSelfCallConference();
        if (conf != null) {
            conf.onChildStateChanged();
        }
        refreshConferenceables();
    }

    /**
     * Keeps the network-like invariant that only one top-level call is active:
     * when a call becomes active, every other active standalone call is put on hold.
     *
     * <p>Two simultaneously active calls never happen on a real phone, and OEM
     * dialers (Samsung One UI among them) offer Swap but no working Merge in that
     * state, because their Merge control expects an active call plus a held one.
     * Holding the previous call also matches what the network does when the user
     * answers a waiting call or connects a second outgoing one.
     */
    static synchronized void holdOtherActiveCalls(SelfCallConnection active) {
        if (active == null || active.isEnded() || active.getConference() != null) {
            return;
        }
        for (SelfCallConnection c : new ArrayList<>(sCalls)) {
            if (c == active || c.isEnded() || c.getConference() != null) {
                continue;
            }
            if (c.getState() == Connection.STATE_ACTIVE) {
                c.onHold();
            }
        }
    }

    static synchronized void setMuted(boolean muted) {
        sMuted = muted;
        if (muted) {
            // Mute silences the local microphone. A looping audio file is the simulated
            // remote party, so it keeps playing, exactly like a real call.
            if (sAudioOwner != null
                    && Preset.VOICE_MIC.equals(sAudioOwner.getPreset().voice)) {
                LoopbackEngine.stop();
                sAudioStarted = false;
            }
        } else if (sAudioOwner != null
                && sAudioOwner.getState() == Connection.STATE_ACTIVE
                && !sAudioStarted) {
            startAudio(sAudioOwner);
        }
    }

    static synchronized boolean isMuted() {
        return sMuted;
    }

    /** Whether any self-call is still live; gates the account's sip-scheme window. */
    static synchronized boolean hasCalls() {
        return !sCalls.isEmpty();
    }

    /** The connected video call the in-app video screen is showing. */
    static synchronized SelfCallConnection activeVideoCall() {
        for (SelfCallConnection c : sCalls) {
            if (!c.isEnded() && c.isVideo() && c.getState() == Connection.STATE_ACTIVE) {
                return c;
            }
        }
        return null;
    }

    private static SelfCallConnection firstActive(SelfCallConnection exclude) {
        for (SelfCallConnection c : sCalls) {
            if (c != exclude && !c.isEnded()
                    && c.getState() == Connection.STATE_ACTIVE) {
                return c;
            }
        }
        return null;
    }

    private static void clearPaused() {
        sPausedConnection = null;
        sAudioPaused = false;
    }

    private static void startAudio(SelfCallConnection c) {
        clearPaused();
        if (c == null || c.isEnded()) {
            stopAudio();
            return;
        }
        // Auto-record (Settings toggle): one continuous file per call session,
        // started before the voice path so its first samples are captured.
        CallRecorder.startIfEnabled(c.getContext(), c.getPreset().name);
        CallRecorder.resume();
        Preset p = c.getPreset();
        if (Preset.VOICE_FILE.equals(p.voice)) {
            LoopbackEngine.stop();
            CallFilePlayer.startFiles(c.getContext(), p.chainedFiles());
        } else if (Preset.VOICE_RADIO.equals(p.voice)) {
            CallFilePlayer.stop();
            LoopbackEngine.stop();
            RadioShowPlayer.INSTANCE.start(c.getContext());
        } else if (Preset.VOICE_MIC.equals(p.voice)) {
            CallFilePlayer.stop();
            LoopbackEngine.start(c.getContext());
        } else {
            CallFilePlayer.stop();
            LoopbackEngine.stop();
        }
        sAudioStarted = true;
    }

    /** Pauses in place so Unhold continues the same track. Live mic has no persisted
     *  position, so it is stopped and restarted like before. */
    private static void pauseAudio(String voice, SelfCallConnection held) {
        CallRecorder.pause();
        if (Preset.VOICE_FILE.equals(voice)) {
            CallFilePlayer.pause();
            sPausedConnection = held;
            sAudioPaused = true;
        } else if (Preset.VOICE_RADIO.equals(voice)) {
            RadioShowPlayer.INSTANCE.pause();
            sPausedConnection = held;
            sAudioPaused = true;
        } else {
            CallFilePlayer.stop();
            RadioShowPlayer.INSTANCE.stop();
            LoopbackEngine.stop();
        }
        sAudioStarted = false;
    }

    /** Resumes the exact player that was paused by Hold. */
    private static void resumeAudio() {
        CallRecorder.resume();
        SelfCallConnection held = sPausedConnection;
        clearPaused();
        if (held == null || held.isEnded()) return;
        String voice = held.getPreset().voice;
        if (Preset.VOICE_FILE.equals(voice)) {
            CallFilePlayer.resume();
        } else if (Preset.VOICE_RADIO.equals(voice)) {
            RadioShowPlayer.INSTANCE.resume();
        } else {
            startAudio(held);
            return;
        }
        sAudioStarted = true;
    }

    private static void stopAudio() {
        CallRecorder.stop();
        clearPaused();
        CallFilePlayer.stop();
        LoopbackEngine.stop();
        RadioShowPlayer.INSTANCE.stop();
        sAudioStarted = false;
    }

    /**
     * Refreshes the "merge with" list the dialer uses to draw its Merge button:
     * active/held standalone calls are mutually mergeable, and a conference may pull in
     * any remaining standalone call.
     */
    static void refreshConferenceables() {
        List<Connection> topLevel = new ArrayList<>();
        for (SelfCallConnection c : sCalls) {
            if (c.isEnded() || c.getConference() != null) continue;
            int state = c.getState();
            if (state == Connection.STATE_ACTIVE || state == Connection.STATE_HOLDING) {
                topLevel.add(c);
            }
        }

        for (SelfCallConnection c : sCalls) {
            if (c.isEnded() || c.getConference() != null) continue;
            List<Connection> others = new ArrayList<>(topLevel.size());
            for (Connection other : topLevel) {
                if (other != c) others.add(other);
            }
            // A standalone call can also merge into an existing conference. Telecom only
            // exposes connection ids here, so offer one participant as the conference's
            // merge handle; ConnectionService.onConference routes it to the parent.
            for (SelfCallConference conf : sConferences) {
                if (conf.isEnded() || conf.getConnections().size() >= MAX_CONFERENCE_SIZE) {
                    continue;
                }
                Connection participant = firstLiveConnection(conf);
                if (participant != null) others.add(participant);
            }
            c.setConferenceableConnections(others);
        }

        for (SelfCallConference conf : sConferences) {
            if (conf.isEnded()) continue;
            if (conf.getConnections().size() >= MAX_CONFERENCE_SIZE) {
                conf.setConferenceableConnections(new ArrayList<Connection>());
            } else {
                conf.setConferenceableConnections(new ArrayList<>(topLevel));
            }
        }
    }

    private static Connection firstLiveConnection(SelfCallConference conf) {
        for (Connection c : conf.getConnections()) {
            if (c.getState() != Connection.STATE_DISCONNECTED) return c;
        }
        return null;
    }
}
