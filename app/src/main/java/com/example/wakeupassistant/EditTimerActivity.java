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
    private final RowRepeatTimeBinding[] rows = new RowRepeatTimeBinding[Timer.SLOT_COUNT];
    private final int[] starts = new int[Timer.SLOT_COUNT];
    private final int[] ends = new int[Timer.SLOT_COUNT];
    private final boolean[] slotOn = new boolean[Timer.SLOT_COUNT];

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

        String[] counts = new String[Timer.SLOT_COUNT];
        int currentMinutes = binding.time.getCurrentHour() * 60 + binding.time.getCurrentMinute();
        for (int i = 0; i < Timer.SLOT_COUNT; i++) {
            starts[i] = ends[i] = currentMinutes;
            slotOn[i] = i == 0;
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
                        starts[0] = ends[0] = timer.hour * 60 + timer.minute;
                    } else {
                        for (int i = 0; i < Timer.SLOT_COUNT; i++) {
                            slotOn[i] = i < timer.ranges.length;
                            if (slotOn[i]) {
                                TimeRange range = timer.ranges[i];
                                starts[i] = range.start;
                                ends[i] = range.end;
                                if (range.start != range.end) counts[i] = String.valueOf(range.count);
                            }
                        }
                        int first = Timer.firstSlot(timer.ranges);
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
            System.arraycopy(state.getIntArray("starts"), 0, starts, 0, starts.length);
            System.arraycopy(state.getIntArray("ends"), 0, ends, 0, ends.length);
            System.arraycopy(state.getBooleanArray("slotEnabled"), 0, slotOn, 0, slotOn.length);
            counts = state.getStringArray("counts");
            selected = state.getInt("days");
        }

        for (Weekday day : Weekday.localOrder()) {
            CheckBox box = new CheckBox(this);
            box.setText(day.name);
            box.setTag(day.bit);
            box.setChecked((selected & day.bit) != 0);
            binding.days.addView(box);
        }
        for (int i = 0; i < Timer.SLOT_COUNT; i++) {
            final int index = i;
            RowRepeatTimeBinding row = RowRepeatTimeBinding.inflate(
                    getLayoutInflater(), binding.repeatTimes, false);
            rows[i] = row;
            row.slotEnabled.setContentDescription(getString(R.string.time_slot, i + 1));
            row.slotEnabled.setChecked(slotOn[i]);
            row.slotCount.setText(counts[i]);
            showRange(i);
            row.slotEnabled.setOnCheckedChangeListener((button, checked) -> {
                slotOn[index] = checked;
                showRange(index);
            });
            row.slotStart.setOnClickListener(v -> pickTime(index, starts));
            row.slotEnd.setOnClickListener(v -> pickTime(index, ends));
            binding.repeatTimes.addView(row.getRoot());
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
        binding.time.setVisibility(id == R.id.one_time ? View.VISIBLE : View.GONE);
        binding.repeatTimes.setVisibility(id == R.id.repeating ? View.VISIBLE : View.GONE);
        binding.days.setVisibility(id == R.id.repeating ? View.VISIBLE : View.GONE);
        binding.message.setText(null);
    }

    private void showRange(int i) {
        RowRepeatTimeBinding row = rows[i];
        java.text.DateFormat format = DateFormat.getTimeFormat(this);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        row.slotStart.setText(getString(R.string.range_start, format.format(new Date(starts[i] * 60000L))));
        row.slotEnd.setText(getString(R.string.range_end, format.format(new Date(ends[i] * 60000L))));
        row.slotStart.setEnabled(slotOn[i]);
        row.slotEnd.setEnabled(slotOn[i]);
        row.slotCount.setEnabled(slotOn[i] && starts[i] != ends[i]);
    }

    private void pickTime(int index, int[] field) {
        new TimePickerDialog(this, (view, hour, minute) -> {
            field[index] = hour * 60 + minute;
            showRange(index);
        }, field[index] / 60, field[index] % 60, DateFormat.is24HourFormat(this)).show();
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
        state.putIntArray("starts", starts);
        state.putIntArray("ends", ends);
        state.putBooleanArray("slotEnabled", slotOn);
        String[] counts = new String[rows.length];
        for (int i = 0; i < rows.length; i++) counts[i] = rows[i].slotCount.getText().toString();
        state.putStringArray("counts", counts);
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
                ranges = new TimeRange[Timer.SLOT_COUNT];
                boolean any = false;
                for (int i = 0; i < Timer.SLOT_COUNT; i++) {
                    if (!slotOn[i]) continue;
                    any = true;
                    String text = rows[i].slotCount.getText().toString().trim();
                    int count = 1;
                    if (!text.isEmpty() && starts[i] != ends[i]) {
                        try {
                            count = Integer.parseInt(text);
                        } catch (NumberFormatException overflow) {
                            count = Integer.MAX_VALUE;
                        }
                    }
                    ranges[i] = new TimeRange(starts[i], ends[i], count);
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
