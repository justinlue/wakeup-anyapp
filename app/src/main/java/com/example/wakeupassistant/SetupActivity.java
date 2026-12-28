package com.example.wakeupassistant;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.wakeupassistant.databinding.ActivitySetupBinding;
import com.example.wakeupassistant.databinding.RowSetupBinding;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class SetupActivity extends AppCompatActivity {
    private final SharedPreferences.OnSharedPreferenceChangeListener changes =
            (prefs, key) -> refresh();
    private AndroidEventLog log;
    private ActivitySetupBinding binding;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        log = new AndroidEventLog(this);
        binding = ActivitySetupBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.copy.setOnClickListener(v -> copyLog());
        AndroidTimers timers = new AndroidTimers(this);
        binding.keepAlive.setChecked(timers.storage.keepAliveEnabled());
        binding.keepAlive.setOnCheckedChangeListener((button, enabled) -> {
            timers.storage.setKeepAliveEnabled(enabled);
            timers.engine.refreshKeepAlive();
            refreshChecklist();
        });
    }

    @Override protected void onStart() {
        super.onStart();
        log.preferences.registerOnSharedPreferenceChangeListener(changes);
        refresh();
    }

    @Override protected void onResume() {
        super.onResume();
        refreshChecklist();
    }

    private void refreshChecklist() {
        SetupChecklist checklist = new SetupChecklist(this, binding.keepAlive.isChecked());
        binding.checklist.removeAllViews();
        for (SetupChecklist.Item item : checklist.items) {
            RowSetupBinding row = RowSetupBinding.inflate(getLayoutInflater(), binding.checklist, true);
            String title = getString(item.title);
            row.steps.setText(item.steps);
            if (item.manualKey == null) {
                row.title.setText(getString(item.done ? R.string.setup_done : R.string.setup_needed, title));
                row.confirmation.setVisibility(View.GONE);
            } else {
                row.title.setText(title);
                row.confirmation.setChecked(item.done);
                row.confirmation.setOnCheckedChangeListener((button, done) -> checklist.confirm(item, done));
            }
            row.settings.setContentDescription(getString(R.string.settings_for, title));
            row.settings.setOnClickListener(v -> SetupChecklist.open(this, item.shortcut));
        }
    }

    @Override protected void onStop() {
        log.preferences.unregisterOnSharedPreferenceChangeListener(changes);
        super.onStop();
    }

    private void refresh() {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US);
        StringBuilder text = new StringBuilder();
        for (Event event : log.load()) {
            if (text.length() > 0) text.append("\n\n");
            text.append(getString(R.string.log_entry, format.format(new Date(event.atMillis)),
                    event.packageName, describe(event)));
        }
        binding.copy.setEnabled(text.length() > 0);
        binding.events.setText(text.length() == 0 ? getString(R.string.log_empty) : text);
    }

    private String describe(Event event) {
        switch (event.kind) {
            case KEEP_ALIVE_FAILED: return getString(R.string.log_keep_alive_failed);
            case ALARM_DENIED: return getString(R.string.log_alarm_denied);
            case MISSED: return getString(R.string.log_missed, event.lateMillis);
            case SET: return getString(R.string.log_set);
            case DELETED: return getString(R.string.log_deleted);
            case FIRED: return getString(R.string.log_fired, event.lateMillis);
            case WAKE_REQUESTED: return getString(R.string.log_requested);
            case WAKE_FAILED: return getString(R.string.log_failed);
            case TEST_FIRED: return getString(R.string.log_test_fired);
            case BLOCKED: return getString(R.string.log_blocked);
            case UNLOCK_TIMED_OUT: return getString(R.string.log_unlock_timeout);
            case MANUAL_REQUESTED: return getString(R.string.log_manual_requested);
            case MANUAL_FAILED: return getString(R.string.log_manual_failed);
            default: throw new AssertionError(event.kind);
        }
    }

    private void copyLog() {
        String header = getString(R.string.log_header, getString(R.string.app_name),
                Build.MODEL, Build.VERSION.RELEASE);
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name),
                header + "\n\n" + binding.events.getText()));
        if (Build.VERSION.SDK_INT < 33) {
            Toast.makeText(this, R.string.log_copied, Toast.LENGTH_SHORT).show();
        }
    }
}
