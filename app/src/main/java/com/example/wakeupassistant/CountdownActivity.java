package com.example.wakeupassistant;

import android.app.AlarmManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.wakeupassistant.databinding.ActivityCountdownBinding;

public final class CountdownActivity extends AppCompatActivity {
    private ActivityCountdownBinding binding;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityCountdownBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.title.setText(getString(R.string.countdown_for, getIntent().getStringExtra("name")));
        binding.save.setOnClickListener(v -> save());
    }

    private int number(EditText input) {
        String text = input.getText().toString().trim();
        return text.isEmpty() ? 0 : Integer.parseInt(text);
    }

    private void save() {
        try {
            int hours = number(binding.hours);
            int minutes = number(binding.minutes);
            int seconds = number(binding.seconds);
            TimerEngine.durationMillis(hours, minutes, seconds);
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
                grant(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, R.string.need_overlay);
                return;
            }
            if (Build.VERSION.SDK_INT >= 31 && Build.VERSION.SDK_INT <= 32
                    && !getSystemService(AlarmManager.class).canScheduleExactAlarms()) {
                grant(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, R.string.need_alarms);
                return;
            }
            new AndroidTimers(this).engine.add(getIntent().getStringExtra("package"),
                    hours, minutes, seconds);
            finish();
        } catch (IllegalArgumentException invalid) {
            binding.message.setText(R.string.duration_limits);
        } catch (SecurityException denied) {
            binding.message.setText(R.string.need_alarms);
        }
    }

    private void grant(String action, int explanation) {
        binding.message.setText(explanation);
        Toast.makeText(this, explanation, Toast.LENGTH_LONG).show();
        try {
            startActivity(new Intent(action, Uri.fromParts("package", getPackageName(), null)));
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            binding.message.setText(getString(R.string.open_settings, getString(explanation)));
        }
    }
}
