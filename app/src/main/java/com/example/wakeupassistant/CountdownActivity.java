package com.example.wakeupassistant;

import android.app.AlarmManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;

import com.example.wakeupassistant.databinding.ActivityCountdownBinding;

import java.text.DateFormatSymbols;
import java.util.Calendar;

public final class CountdownActivity extends AppCompatActivity {
    private ActivityCountdownBinding binding;
    private String target;
    private String name;
    private static final int SELECT_APP = 1;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityCountdownBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        target = state == null ? getIntent().getStringExtra("package") : state.getString("package");
        name = state == null ? getIntent().getStringExtra("name") : state.getString("name");
        binding.title.setText(getString(R.string.timer_for, name));
        binding.changeTarget.setOnClickListener(v -> startActivityForResult(
                new Intent(this, AppPickerActivity.class).putExtra("select", true), SELECT_APP));
        binding.time.setIs24HourView(DateFormat.is24HourFormat(this));
        int selected = state == null ? 0 : state.getInt("days");
        String id = getIntent().getStringExtra("id");
        if (state == null && id != null) {
            for (Timer timer : new AndroidTimers(this).engine.timers()) {
                if (!timer.id.equals(id)) continue;
                binding.label.setText(timer.label);
                binding.alert.setChecked(timer.alert);
                if (timer.kind == Timer.Kind.COUNTDOWN) {
                    long seconds = timer.durationMillis / 1000;
                    binding.hours.setText(String.valueOf(seconds / 3600));
                    binding.minutes.setText(String.valueOf(seconds / 60 % 60));
                    binding.seconds.setText(String.valueOf(seconds % 60));
                } else {
                    binding.kind.check(timer.kind == Timer.Kind.ONE_TIME ? R.id.one_time : R.id.repeating);
                    binding.time.setCurrentHour(timer.hour);
                    binding.time.setCurrentMinute(timer.minute);
                    selected = timer.days;
                }
                break;
            }
        }
        String[] names = DateFormatSymbols.getInstance().getWeekdays();
        int first = Calendar.getInstance().getFirstDayOfWeek() - 1;
        for (int i = 0; i < 7; i++) {
            int day = (first + i) % 7;
            CheckBox box = new CheckBox(this);
            box.setText(names[day + 1]);
            box.setTag(1 << day);
            box.setChecked((selected & (1 << day)) != 0);
            binding.days.addView(box);
        }
        binding.kind.setOnCheckedChangeListener((group, id) -> showFields(id));
        showFields(binding.kind.getCheckedRadioButtonId());
        binding.save.setOnClickListener(v -> save(false));
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == SELECT_APP && resultCode == RESULT_OK && data != null) {
            target = data.getStringExtra("package");
            name = data.getStringExtra("name");
            binding.title.setText(getString(R.string.timer_for, name));
        }
    }

    private void showFields(int id) {
        binding.duration.setVisibility(id == R.id.countdown ? View.VISIBLE : View.GONE);
        binding.time.setVisibility(id == R.id.countdown ? View.GONE : View.VISIBLE);
        binding.days.setVisibility(id == R.id.repeating ? View.VISIBLE : View.GONE);
        binding.message.setText(null);
    }

    private int selectedDays() {
        int days = 0;
        for (int i = 0; i < binding.days.getChildCount(); i++) {
            CheckBox box = (CheckBox) binding.days.getChildAt(i);
            if (box.isChecked()) days |= (Integer) box.getTag();
        }
        return days;
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("days", selectedDays());
        state.putString("name", name);
        state.putString("package", target);
        super.onSaveInstanceState(state);
    }

    private int number(EditText input) {
        String text = input.getText().toString().trim();
        return text.isEmpty() ? 0 : Integer.parseInt(text);
    }

    private void save(boolean allowConflict) {
        try {
            binding.time.clearFocus();
            boolean countdown = binding.countdown.isChecked();
            int hours = countdown ? number(binding.hours) : binding.time.getCurrentHour();
            int minutes = countdown ? number(binding.minutes) : binding.time.getCurrentMinute();
            int seconds = countdown ? number(binding.seconds) : 0;
            if (countdown) TimerEngine.durationMillis(hours, minutes, seconds);
            if (binding.repeating.isChecked() && selectedDays() == 0) {
                binding.message.setText(R.string.choose_days);
                return;
            }
            if (Build.VERSION.SDK_INT >= 31 && Build.VERSION.SDK_INT <= 32
                    && !getSystemService(AlarmManager.class).canScheduleExactAlarms()) {
                grant(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, R.string.need_alarms);
                return;
            }
            TimerEngine engine = new AndroidTimers(this).engine;
            Timer.Kind kind = countdown ? Timer.Kind.COUNTDOWN
                    : binding.repeating.isChecked() ? Timer.Kind.REPEATING : Timer.Kind.ONE_TIME;
            if (!engine.save(getIntent().getStringExtra("id"), target, kind, hours, minutes,
                    seconds, selectedDays(), binding.label.getText().toString(),
                    binding.alert.isChecked(), allowConflict)) {
                new AlertDialog.Builder(this).setMessage(R.string.conflict_warning)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.save_anyway, (dialog, which) -> save(true))
                        .show();
                return;
            }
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
