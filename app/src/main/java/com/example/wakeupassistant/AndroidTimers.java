package com.example.wakeupassistant;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;

final class AndroidTimers {
    final SharedPreferences preferences;
    final TimerEngine engine;

    AndroidTimers(Context context) {
        preferences = context.getSharedPreferences("timers", Context.MODE_PRIVATE);
        engine = new TimerEngine(() -> now(context), new CountdownStorage(preferences),
                new AndroidAlarms(context),
                packageName -> AndroidWake.request(context, packageName), new AndroidEventLog(context));
    }

    private static TimerEngine.Time now(Context context) {
        int boot = Build.VERSION.SDK_INT >= 24
                ? Settings.Global.getInt(context.getContentResolver(), Settings.Global.BOOT_COUNT, -1)
                : -1;
        return new TimerEngine.Time(System.currentTimeMillis(), SystemClock.elapsedRealtime(), boot);
    }
}
