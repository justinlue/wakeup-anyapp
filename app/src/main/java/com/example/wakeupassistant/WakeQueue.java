package com.example.wakeupassistant;

import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.example.wakeupassistant.TimerEngine.Result;

// Receivers and WakeActivity run on the main thread. Share a single unlock
// prompt and dispatch the engine's requests in the order they arrived.
final class WakeQueue implements TimerEngine.Wake {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static Batch active;
    private final Context context;

    WakeQueue(Context context) {
        this.context = context;
    }

    @Override public boolean request(String packageName) {
        return AndroidWake.request(context, packageName);
    }

    @Override public void scheduled(String packageName, TimerEngine.Completion completion) {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(context)) {
            completion.complete(Result.BLOCKED);
            return;
        }
        boolean first = active == null;
        if (first) active = new Batch(context);
        active.requests.add(new Request(packageName, completion));
        if (!first) return;

        MAIN.postDelayed(active.watchdog, 4000);
        try {
            context.startActivity(new Intent(context, WakeActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                    .putExtra("batch", active.id));
        } catch (ActivityNotFoundException | SecurityException blocked) {
            active.fail(Result.BLOCKED);
        }
    }

    static boolean awaitingScreen() {
        return active != null && active.deadline == 0;
    }

    // Keep the receiver process alive for the short watchdog, never for the unlock wait.
    static void hold(BroadcastReceiver.PendingResult result) {
        active.receivers.add(result);
    }

    static Batch find(String id) {
        return active != null && active.id.equals(id) ? active : null;
    }

    private static final class Request {
        final String target;
        final TimerEngine.Completion completion;

        Request(String target, TimerEngine.Completion completion) {
            this.target = target;
            this.completion = completion;
        }
    }

    static final class Batch {
        final String id = UUID.randomUUID().toString();
        private final List<Request> requests = new ArrayList<>();
        private final List<BroadcastReceiver.PendingResult> receivers = new ArrayList<>();
        private final Runnable watchdog = () -> fail(Result.BLOCKED);
        private final PowerManager.WakeLock cpu;
        private long deadline;

        Batch(Context context) {
            // A sleeping CPU would pause Handler deadlines after alarm delivery.
            PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            cpu = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "WakeupAssistant:Wake");
            cpu.setReferenceCounted(false);
            cpu.acquire(65000);
        }

        long appeared() {
            if (deadline == 0) {
                deadline = SystemClock.elapsedRealtime() + 60000;
                releaseReceivers();
            }
            return deadline;
        }

        private void releaseReceivers() {
            MAIN.removeCallbacks(watchdog);
            for (BroadcastReceiver.PendingResult receiver : receivers) receiver.finish();
            receivers.clear();
        }

        void fail(Result reason) {
            if (this != active) return;
            active = null;
            for (Request request : requests) request.completion.complete(reason);
            releaseReceivers();
            cpu.release();
        }

        void unlocked(Context context) {
            if (this != active) return;
            active = null;
            for (Request request : requests) {
                request.completion.complete(AndroidWake.request(context, request.target)
                        ? Result.REQUESTED : Result.FAILED);
            }
            cpu.release();
        }
    }
}
