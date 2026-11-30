package com.parallax.selfcalling.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.parallax.selfcalling.audio.RadioShowPlayer;

/** Handles the Now Playing notification's actions while an FM broadcast is on the call. */
public class RadioControlReceiver extends BroadcastReceiver {

    public static final String ACTION_TOGGLE = "com.parallax.selfcalling.radio.TOGGLE";
    public static final String ACTION_NEXT = "com.parallax.selfcalling.radio.NEXT";
    public static final String ACTION_NEXT_STATION = "com.parallax.selfcalling.radio.NEXT_STATION";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        switch (intent.getAction()) {
            case ACTION_TOGGLE:
                RadioShowPlayer.INSTANCE.toggle();
                break;
            case ACTION_NEXT:
                RadioShowPlayer.INSTANCE.next();
                break;
            case ACTION_NEXT_STATION:
                RadioShowPlayer.INSTANCE.nextStation();
                break;
            default:
                break;
        }
    }
}
