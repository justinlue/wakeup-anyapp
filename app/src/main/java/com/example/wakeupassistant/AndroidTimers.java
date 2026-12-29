package com.example.wakeupassistant;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;

final class AndroidTimers {
    final SharedPreferences preferences;
    final TimerStorage storage;
    final TimerEngine engine;

    AndroidTimers(Context context) {
        preferences = context.getSharedPreferences("timers", Context.MODE_PRIVATE);
        storage = new TimerStorage(preferences);
        engine = new TimerEngine(() -> now(context), storage,
                new AndroidAlarms(context),
                new WakeQueue(context), new AndroidEventLog(context), new WakeNotifications(context));
    }

    private static TimerEngine.Time now(Context context) {
        int boot = Build.VERSION.SDK_INT >= 24
                ? Settings.Global.getInt(context.getContentResolver(), Settings.Global.BOOT_COUNT, -1)
                : -1;
        return new TimerEngine.Time(System.currentTimeMillis(), SystemClock.elapsedRealtime(), boot);
    }
}
