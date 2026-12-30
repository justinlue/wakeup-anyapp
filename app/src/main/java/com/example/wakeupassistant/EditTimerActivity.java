package com.example.wakeupassistant;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;

import com.example.wakeupassistant.databinding.ActivityEditTimerBinding;
import com.example.wakeupassistant.databinding.RowRepeatTimeBinding;

import java.util.Date;
import java.util.TimeZone;

public final class EditTimerActivity extends AppCompatActivity {
    private ActivityEditTimerBinding binding;
    private String target;
    private String name;
    private static final int SELECT_APP = 1;
    private final RangeRow[] rows = new RangeRow[Timer.MAX_RANGES];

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

        int currentMinutes = binding.time.getCurrentHour() * 60 + binding.time.getCurrentMinute();
        for (int i = 0; i < rows.length; i++) {
            rows[i] = new RangeRow(i, currentMinutes, state);
        }

        int selected = 0;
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
                    if (timer.kind == Timer.Kind.ONE_TIME) {
                        binding.time.setCurrentHour(timer.hour);
                        binding.time.setCurrentMinute(timer.minute);
                        rows[0].start = rows[0].end = timer.hour * 60 + timer.minute;
                    } else {
                        for (int i = 0; i < timer.ranges.length; i++) {
                            rows[i].load(timer.ranges[i]);
                        }
                        int first = Timer.firstMinute(timer.ranges);
                        if (first >= 0) {
                            binding.time.setCurrentHour(first / 60);
                            binding.time.setCurrentMinute(first % 60);
                        }
                    }
                    selected = timer.days;
                }
                break;
            }
        } else if (state != null) {
            binding.label.setText(state.getString("label", ""));
            binding.alert.setChecked(state.getBoolean("alert", false));
            int kind = state.getInt("kind", binding.kind.getCheckedRadioButtonId());
            if (kind != -1) binding.kind.check(kind);
            binding.time.setCurrentHour(state.getInt("timeHour", binding.time.getCurrentHour()));
            binding.time.setCurrentMinute(state.getInt("timeMinute", binding.time.getCurrentMinute()));
            selected = state.getInt("days");
        }

        for (Weekday day : Weekday.localOrder()) {
            CheckBox box = new CheckBox(this);
            box.setText(day.name);
            box.setTag(day.bit);
            box.setChecked((selected & day.bit) != 0);
            binding.days.addView(box);
        }
        for (RangeRow row : rows) row.show();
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
        binding.time.setVisibility(id == R.id.one_time ? View.VISIBLE : View.GONE);
        binding.repeatTimes.setVisibility(id == R.id.repeating ? View.VISIBLE : View.GONE);
        binding.days.setVisibility(id == R.id.repeating ? View.VISIBLE : View.GONE);
        binding.message.setText(null);
    }

    private final class RangeRow {
        private final RowRepeatTimeBinding view;
        private final String key;
        private int start;
        private int end;

        RangeRow(int index, int currentMinutes, Bundle state) {
            key = "range" + index;
            view = RowRepeatTimeBinding.inflate(getLayoutInflater(), binding.repeatTimes, false);
            binding.repeatTimes.addView(view.getRoot());
            view.rangeEnabled.setContentDescription(getString(R.string.range_number, index + 1));
            Bundle saved = state == null ? null : state.getBundle(key);
            start = saved == null ? currentMinutes : saved.getInt("start");
            end = saved == null ? currentMinutes : saved.getInt("end");
            view.rangeEnabled.setChecked(saved == null ? index == 0 : saved.getBoolean("enabled"));
            if (saved != null) view.rangeCount.setText(saved.getString("count"));
            view.rangeEnabled.setOnCheckedChangeListener((button, checked) -> show());
            view.rangeStart.setOnClickListener(v -> pickTime(true));
            view.rangeEnd.setOnClickListener(v -> pickTime(false));
        }

        void load(TimeRange range) {
            start = range.start;
            end = range.end;
            view.rangeEnabled.setChecked(true);
            if (start != end) view.rangeCount.setText(String.valueOf(range.count));
        }

        void saveState(Bundle state) {
            Bundle saved = new Bundle();
            saved.putInt("start", start);
            saved.putInt("end", end);
            saved.putBoolean("enabled", view.rangeEnabled.isChecked());
            saved.putString("count", view.rangeCount.getText().toString());
            state.putBundle(key, saved);
        }

        void show() {
            java.text.DateFormat format = DateFormat.getTimeFormat(EditTimerActivity.this);
            format.setTimeZone(TimeZone.getTimeZone("UTC"));
            view.rangeStart.setText(getString(R.string.range_start, format.format(new Date(start * 60000L))));
            view.rangeEnd.setText(getString(R.string.range_end, format.format(new Date(end * 60000L))));
            boolean enabled = view.rangeEnabled.isChecked();
            view.rangeStart.setEnabled(enabled);
            view.rangeEnd.setEnabled(enabled);
            view.rangeCount.setEnabled(enabled && start != end);
        }

        private void pickTime(boolean pickingStart) {
            int current = pickingStart ? start : end;
            new TimePickerDialog(EditTimerActivity.this, (picker, hour, minute) -> {
                if (pickingStart) start = hour * 60 + minute;
                else end = hour * 60 + minute;
                show();
            }, current / 60, current % 60, DateFormat.is24HourFormat(EditTimerActivity.this)).show();
        }

        TimeRange range() {
            if (!view.rangeEnabled.isChecked()) return null;
            String text = view.rangeCount.getText().toString().trim();
            int count = 1;
            if (!text.isEmpty() && start != end) {
                try {
                    count = Integer.parseInt(text);
                } catch (NumberFormatException overflow) {
                    count = Integer.MAX_VALUE;
                }
            }
            return new TimeRange(start, end, count);
        }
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
        state.putString("label", binding.label.getText().toString());
        state.putBoolean("alert", binding.alert.isChecked());
        state.putInt("kind", binding.kind.getCheckedRadioButtonId());
        state.putInt("timeHour", binding.time.getCurrentHour());
        state.putInt("timeMinute", binding.time.getCurrentMinute());
        for (RangeRow row : rows) row.saveState(state);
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
            boolean repeating = binding.repeating.isChecked();
            int hours = countdown ? number(binding.hours) : binding.time.getCurrentHour();
            int minutes = countdown ? number(binding.minutes) : binding.time.getCurrentMinute();
            int seconds = countdown ? number(binding.seconds) : 0;
            TimeRange[] ranges = null;
            if (repeating) {
                if (selectedDays() == 0) {
                    binding.message.setText(R.string.choose_days);
                    return;
                }
                ranges = new TimeRange[rows.length];
                boolean any = false;
                for (int i = 0; i < rows.length; i++) {
                    ranges[i] = rows[i].range();
                    if (ranges[i] != null) any = true;
                }
                if (!any) {
                    binding.message.setText(R.string.choose_time);
                    return;
                }
            }
            TimerDraft draft = countdown ? TimerDraft.countdown(target, hours, minutes, seconds)
                    : repeating ? TimerDraft.repeating(target, ranges, selectedDays())
                    : TimerDraft.oneTime(target, hours, minutes);
            draft.options(binding.label.getText().toString(), binding.alert.isChecked());
            if (!SetupChecklist.requireExactAlarms(this, R.string.need_alarms)) {
                binding.message.setText(R.string.need_alarms);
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
            if (binding.repeating.isChecked()) binding.message.setText(invalid.getMessage());
            else binding.message.setText(R.string.duration_limits);
        } catch (SecurityException denied) {
            binding.message.setText(R.string.need_alarms);
        }
    }
}
