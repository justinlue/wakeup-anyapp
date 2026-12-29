package com.example.wakeupassistant;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.os.Build;
import android.os.Vibrator;

import androidx.core.app.NotificationManagerCompat;

import java.util.UUID;

final class WakeNotifications implements TimerEngine.Notifications {
    private static final String CHANNEL = "wake_retry";
    private final Context context;

    WakeNotifications(Context context) {
        this.context = context;
    }

    static boolean enabled(Context context, boolean keepAlive) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false;
        if (Build.VERSION.SDK_INT < 26) return true;
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        return channelEnabled(manager, CHANNEL)
                && (!keepAlive || channelEnabled(manager, KeepAliveService.CHANNEL));
    }

    @androidx.annotation.RequiresApi(26)
    private static boolean channelEnabled(NotificationManager manager, String id) {
        // Each channel is created when its first notification is posted.
        NotificationChannel channel = manager.getNotificationChannel(id);
        return channel == null || channel.getImportance() != NotificationManager.IMPORTANCE_NONE;
    }

    @Override public void keepAlive(Timer next) {
        Intent service = new Intent(context, KeepAliveService.class);
        if (next == null) {
            context.stopService(service);
        } else if ((Build.VERSION.SDK_INT >= 26 ? context.startForegroundService(service)
                : context.startService(service)) == null) {
            throw new IllegalStateException("Keep Alive service unavailable");
        }
    }

    @Override public void alert() {
        AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        int mode = audio.getRingerMode();
        if (mode == AudioManager.RINGER_MODE_SILENT) return;
        AudioAttributes notification = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION).build();
        try {
            Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) vibrator.vibrate(300, notification);
            if (mode != AudioManager.RINGER_MODE_NORMAL) return;
            Ringtone tone = RingtoneManager.getRingtone(context,
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION));
            if (tone != null) {
                tone.setAudioAttributes(notification);
                if (Build.VERSION.SDK_INT >= 28) tone.setLooping(false);
                tone.play();
            }
        } catch (SecurityException | IllegalStateException unavailable) {
            // A restricted or unavailable notification tone must not interrupt the Wake.
        }
    }

    @Override public void show(String packageName, TimerEngine.Result reason) {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager manager = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(new NotificationChannel(CHANNEL,
                    context.getString(R.string.wake_channel), NotificationManager.IMPORTANCE_LOW));
            builder = new Notification.Builder(context, CHANNEL);
        } else {
            builder = new Notification.Builder(context).setPriority(Notification.PRIORITY_LOW);
        }
        Intent target = reason == TimerEngine.Result.UNAVAILABLE
                ? null : AndroidWake.launcher(context, packageName);
        int title = R.string.log_blocked;
        if (reason == TimerEngine.Result.MISSED) title = R.string.missed;
        if (reason == TimerEngine.Result.UNLOCK_TIMED_OUT) title = R.string.log_unlock_timeout;
        if (reason == TimerEngine.Result.FAILED) title = R.string.log_failed;
        if (target != null) {
            int flags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
            builder.setContentIntent(PendingIntent.getActivity(context, 0, target, flags))
                    .setContentText(context.getString(R.string.wake_retry, packageName));
        } else {
            title = TargetNames.warning(context, packageName);
            builder.setContentText(context.getString(R.string.wake_failed,
                    TargetNames.lastKnown(context, packageName)));
        }
        manager.notify(UUID.randomUUID().toString(), 1, builder
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(context.getString(title))
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setAutoCancel(true).build());
    }
}
