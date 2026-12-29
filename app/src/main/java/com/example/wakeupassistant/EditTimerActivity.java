package com.example.wakeupassistant;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;

import com.example.wakeupassistant.databinding.ActivityEditTimerBinding;
import com.example.wakeupassistant.databinding.RowRepeatTimeBinding;

import java.util.Calendar;

public final class EditTimerActivity extends AppCompatActivity {
    private ActivityEditTimerBinding binding;
    private String target;
    private String name;
    private static final int SELECT_APP = 1;
    private final CheckBox[] slotEnabled = new CheckBox[Timer.SLOT_COUNT];
    private final Button[] slotTime = new Button[Timer.SLOT_COUNT];
    private final int[] slotMinutes = new int[Timer.SLOT_COUNT];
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

        int currentMinutes = binding.time.getCurrentHour() * 60 + binding.time.getCurrentMinute();
        for (int i = 0; i < Timer.SLOT_COUNT; i++) {
            slotMinutes[i] = currentMinutes;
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
                        slotMinutes[0] = timer.hour * 60 + timer.minute;
                    } else {
                        for (int i = 0; i < Timer.SLOT_COUNT; i++) {
                            double time = timer.times[i];
                            slotOn[i] = !Double.isNaN(time);
                            if (slotOn[i]) slotMinutes[i] = (int) time;
                        }
                        int first = Timer.firstSlot(timer.times);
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
            int[] minutes = state.getIntArray("slotMinutes");
            boolean[] enabled = state.getBooleanArray("slotEnabled");
            if (minutes != null) {
                for (int i = 0; i < Math.min(minutes.length, Timer.SLOT_COUNT); i++) {
                    slotMinutes[i] = minutes[i];
                }
            }
            if (enabled != null) {
                for (int i = 0; i < Math.min(enabled.length, Timer.SLOT_COUNT); i++) {
                    slotOn[i] = enabled[i];
                }
            }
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
            slotEnabled[i] = row.slotEnabled;
            slotTime[i] = row.slotTime;
            row.slotEnabled.setText(getString(R.string.time_slot, i + 1));
            row.slotEnabled.setChecked(slotOn[i]);
            row.slotTime.setEnabled(slotOn[i]);
            showSlotTime(i);
            row.slotEnabled.setOnCheckedChangeListener((button, checked) -> {
                slotOn[index] = checked;
                slotTime[index].setEnabled(checked);
            });
            row.slotTime.setOnClickListener(v -> pickSlotTime(index));
            binding.repeatTimes.addView(row.getRoot());
        }
        binding.time.setOnTimeChangedListener((view, hour, minute) -> {
            if (!binding.oneTime.isChecked()) return;
            slotMinutes[0] = hour * 60 + minute;
            if (slotTime[0] != null) showSlotTime(0);
        });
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

    private void showSlotTime(int index) {
        Calendar time = Calendar.getInstance();
        time.set(Calendar.HOUR_OF_DAY, slotMinutes[index] / 60);
        time.set(Calendar.MINUTE, slotMinutes[index] % 60);
        time.set(Calendar.SECOND, 0);
        time.set(Calendar.MILLISECOND, 0);
        slotTime[index].setText(DateFormat.getTimeFormat(this).format(time.getTime()));
    }

    private void pickSlotTime(int index) {
        new TimePickerDialog(this, (view, hour, minute) -> {
            slotMinutes[index] = hour * 60 + minute;
            showSlotTime(index);
        }, slotMinutes[index] / 60, slotMinutes[index] % 60,
                DateFormat.is24HourFormat(this)).show();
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
        state.putIntArray("slotMinutes", slotMinutes);
        boolean[] enabled = new boolean[Timer.SLOT_COUNT];
        for (int i = 0; i < Timer.SLOT_COUNT; i++) {
            enabled[i] = slotEnabled[i] != null && slotEnabled[i].isChecked();
        }
        state.putBooleanArray("slotEnabled", enabled);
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
            double[] times = null;
            if (repeating) {
                if (selectedDays() == 0) {
                    binding.message.setText(R.string.choose_days);
                    return;
                }
                times = new double[Timer.SLOT_COUNT];
                boolean any = false;
                for (int i = 0; i < Timer.SLOT_COUNT; i++) {
                    boolean on = slotEnabled[i] != null && slotEnabled[i].isChecked();
                    times[i] = on ? slotMinutes[i] : Double.NaN;
                    any |= on;
                }
                if (!any) {
                    binding.message.setText(R.string.choose_time);
                    return;
                }
            }
            TimerDraft draft = countdown ? TimerDraft.countdown(target, hours, minutes, seconds)
                    : repeating ? TimerDraft.repeating(target, times, selectedDays())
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
            binding.message.setText(R.string.duration_limits);
        } catch (SecurityException denied) {
            binding.message.setText(R.string.need_alarms);
        }
    }
}
