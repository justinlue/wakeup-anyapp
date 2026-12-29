package com.example.wakeupassistant;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;

import java.util.UUID;

public final class TestWakeReceiver extends BroadcastReceiver {
    static void schedule(Context context, String target, long atMillis) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        int flags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        PendingIntent show = PendingIntent.getActivity(context, 0,
                new Intent(context, TimersActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP), flags);
        Intent test = new Intent(context, TestWakeReceiver.class)
                .setData(Uri.fromParts("test", UUID.randomUUID().toString(), null))
                .putExtra("target", target)
                .putExtra("scheduled", atMillis);
        alarms.setAlarmClock(new AlarmManager.AlarmClockInfo(atMillis, show),
                PendingIntent.getBroadcast(context, 0, test, flags | PendingIntent.FLAG_ONE_SHOT));
    }

    @Override public void onReceive(Context context, Intent intent) {
        String target = intent.getStringExtra("target");
        if (target == null || !intent.hasExtra("scheduled")) return;
        new AndroidTimers(context).engine.fireTest(target, intent.getLongExtra("scheduled", 0));
        if (WakeQueue.awaitingScreen()) WakeQueue.hold(goAsync());
    }
}
