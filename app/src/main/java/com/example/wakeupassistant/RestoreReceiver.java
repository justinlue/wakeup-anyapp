package com.example.wakeupassistant;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class RestoreReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        TimerEngine engine = new AndroidTimers(context).engine;
        // BOOT_COMPLETED runs after the first unlock, when Timer storage is available.
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) engine.restart();
        else engine.restore();
        if (WakeQueue.awaitingScreen()) WakeQueue.hold(goAsync());
    }
}
