package com.example.wakeupassistant;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;

final class AndroidAlarms implements TimerEngine.Alarms {
    private static final int FLAGS = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
    private final Context context;
    private final AlarmManager alarms;

    AndroidAlarms(Context context) {
        this.context = context;
        alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
    }

    private PendingIntent delivery(String id) {
        Intent intent = new Intent(context, CountdownReceiver.class)
                .setData(Uri.fromParts("countdown", id, null));
        return PendingIntent.getBroadcast(context, 0, intent, FLAGS);
    }

    @Override public void schedule(String id, long atMillis) {
        Intent home = new Intent(context, TimersActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent show = PendingIntent.getActivity(context, 0, home, FLAGS);
        alarms.setAlarmClock(new AlarmManager.AlarmClockInfo(atMillis, show), delivery(id));
    }

    @Override public void cancel(String id) {
        alarms.cancel(delivery(id));
    }
}
