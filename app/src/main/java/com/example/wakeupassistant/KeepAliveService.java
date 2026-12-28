package com.example.wakeupassistant;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.IBinder;

import java.text.DateFormat;
import java.util.Date;

public final class KeepAliveService extends Service {
    private static final String CHANNEL = "keep_alive";
    private static final int NOTIFICATION_ID = 2;

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        // Re-read persisted state for queued starts and Android's sticky restarts.
        TimerEngine engine = new AndroidTimers(this).engine;
        Timer next = engine.nextKeepAliveTimer();
        if (next != null) {
            try {
                startForeground(NOTIFICATION_ID, notification(next));
                return START_STICKY;
            } catch (RuntimeException refused) {
                engine.keepAliveFailed(next);
            }
        }
        stopSelf(startId);
        return START_NOT_STICKY;
    }

    private Notification notification(Timer next) {
        String title = getString(R.string.keep_alive);
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, title,
                    NotificationManager.IMPORTANCE_LOW);
            channel.setSound(null, null);
            channel.enableVibration(false);
            channel.setShowBadge(false);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
            builder = new Notification.Builder(this, CHANNEL);
        } else {
            builder = new Notification.Builder(this).setPriority(Notification.PRIORITY_LOW);
        }
        if (Build.VERSION.SDK_INT >= 31) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        }
        Intent home = new Intent(this, TimersActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int flags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        String when = DateFormat.getDateTimeInstance().format(new Date(next.endMillis));
        return builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentIntent(PendingIntent.getActivity(this, 0, home, flags))
                .setContentTitle(getString(R.string.next_fire, when))
                .setContentText(timerName(next))
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setOngoing(true).build();
    }

    private String timerName(Timer timer) {
        String app = timer.packageName;
        PackageManager manager = getPackageManager();
        try {
            app = manager.getApplicationLabel(manager.getApplicationInfo(app, 0)).toString();
        } catch (PackageManager.NameNotFoundException | SecurityException unavailable) {
            // A Timer can outlive its Target App.
        }
        return timer.label.isEmpty() ? app : getString(R.string.keep_alive_next, app, timer.label);
    }
}
