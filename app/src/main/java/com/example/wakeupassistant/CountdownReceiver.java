package com.example.wakeupassistant;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

public final class CountdownReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        Uri data = intent.getData();
        if (data != null) new AndroidTimers(context).engine.fire(data.getSchemeSpecificPart());
        if (WakeQueue.awaitingScreen()) WakeQueue.hold(goAsync());
    }
}
