package com.example.wakeupassistant;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

public final class CountdownReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        Uri data = intent.getData();
        if (data == null) return;
        TimerEngine engine = new AndroidTimers(context).engine;
        String id = data.getSchemeSpecificPart();
        if (intent.hasExtra("occurrence")) {
            engine.fire(id, intent.getLongExtra("occurrence", -1));
        } else {
            // A Countdown scheduled before the upgrade only carried its id.
            engine.fireLegacyCountdown(id);
        }
        if (WakeQueue.awaitingScreen()) WakeQueue.hold(goAsync());
    }
}
