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

import com.example.wakeupassistant.databinding.ActivityEditTimerBinding;

public final class EditTimerActivity extends AppCompatActivity {
    private ActivityEditTimerBinding binding;
    private String target;
    private String name;
    private static final int SELECT_APP = 1;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityEditTimerBinding.inflate(getLayoutInflater());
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
        for (Weekday day : Weekday.localOrder()) {
            CheckBox box = new CheckBox(this);
            box.setText(day.name);
            box.setTag(day.bit);
            box.setChecked((selected & day.bit) != 0);
            binding.days.addView(box);
        }
        binding.kind.setOnCheckedChangeListener((group, checkedId) -> showFields(checkedId));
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
            if (binding.repeating.isChecked() && selectedDays() == 0) {
                binding.message.setText(R.string.choose_days);
                return;
            }
            TimerDraft draft = countdown ? TimerDraft.countdown(target, hours, minutes, seconds)
                    : binding.repeating.isChecked()
                    ? TimerDraft.repeating(target, hours, minutes, selectedDays())
                    : TimerDraft.oneTime(target, hours, minutes);
            draft.options(binding.label.getText().toString(), binding.alert.isChecked());
            if (Build.VERSION.SDK_INT >= 31 && Build.VERSION.SDK_INT <= 32
                    && !getSystemService(AlarmManager.class).canScheduleExactAlarms()) {
                grant(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, R.string.need_alarms);
                return;
            }
            TimerEngine engine = new AndroidTimers(this).engine;
            if (!engine.save(getIntent().getStringExtra("id"), draft, allowConflict)) {
                new AlertDialog.Builder(this).setMessage(R.string.conflict_warning)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.save_anyway, (dialog, which) -> save(true))
                        .show();
                return;
            }
            TargetNames.remember(this, target, name);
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
