package com.example.wakeupassistant;

import android.app.Activity;
import android.app.KeyguardManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowManager;

import com.example.wakeupassistant.databinding.ActivityWakeBinding;

import static com.example.wakeupassistant.TimerEngine.Result;

public final class WakeActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private KeyguardManager keyguard;
    private WakeQueue.Batch batch;
    private boolean visible;
    private boolean resumed;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        batch = WakeQueue.find(getIntent().getStringExtra("batch"));
        if (batch == null) {
            finish();
            return;
        }
        keyguard = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        ActivityWakeBinding binding = ActivityWakeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        // A startActivity return alone does not mean our window appeared.
        binding.getRoot().getViewTreeObserver().addOnDrawListener(() -> {
            if (!visible && resumed) handler.post(this::appeared);
        });
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (visible) checkUnlock();
    }

    @Override protected void onPause() {
        resumed = false;
        super.onPause();
    }

    private void appeared() {
        if (isFinishing() || isDestroyed() || visible || !resumed) return;
        if (WakeQueue.find(getIntent().getStringExtra("batch")) == null) {
            finish();
            return;
        }
        visible = true;
        batch.appeared();
        if (locked() && batch.remainingMillis() > 0) {
            if (Build.VERSION.SDK_INT >= 26) {
                keyguard.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
                    @Override public void onDismissError() { blocked(); }
                    @Override public void onDismissCancelled() { blocked(); }
                    @Override public void onDismissSucceeded() { checkUnlock(); }
                });
            } else {
                // Let the system display its own authentication screen for secure locks.
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
            }
        }
        checkUnlock();
    }

    private boolean locked() {
        return keyguard.isKeyguardLocked()
                || (Build.VERSION.SDK_INT >= 22 && keyguard.isDeviceLocked());
    }

    private void checkUnlock() {
        if (isFinishing() || isDestroyed()) return;
        handler.removeCallbacksAndMessages(null);
        long remaining = batch.remainingMillis();
        if (remaining <= 0) {
            finish();
            return;
        }
        if (resumed && !locked()) {
            batch.unlocked(this);
        } else {
            handler.postDelayed(this::checkUnlock, Math.min(250, remaining));
            return;
        }
        finish();
    }

    private void blocked() {
        if (isFinishing() || isDestroyed()) return;
        batch.fail(Result.BLOCKED);
        finish();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (batch != null && !isChangingConfigurations()) batch.fail(Result.BLOCKED);
        super.onDestroy();
    }
}
