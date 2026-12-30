package com.example.wakeupassistant;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.wakeupassistant.databinding.ActivityTimersBinding;
import com.example.wakeupassistant.databinding.RowTimerBinding;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public final class TimersActivity extends AppCompatActivity {
    private final TimerAdapter adapter = new TimerAdapter();
    private final SharedPreferences.OnSharedPreferenceChangeListener changes =
            (prefs, key) -> refresh();
    private AndroidTimers timers;
    private ActivityTimersBinding binding;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        timers = new AndroidTimers(this);
        binding = ActivityTimersBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.pick.setOnClickListener(v ->
                startActivity(new Intent(this, AppPickerActivity.class)));
        binding.setup.setOnClickListener(v ->
                startActivity(new Intent(this, SetupActivity.class)));
        binding.timers.setEmptyView(binding.empty);
        binding.timers.setAdapter(adapter);
        if (state == null && android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override protected void onStart() {
        super.onStart();
        timers.engine.restore();
        timers.preferences.registerOnSharedPreferenceChangeListener(changes);
    }

    @Override protected void onResume() {
        super.onResume();
        refresh();
        binding.setup.setText(new SetupChecklist(this, timers.storage.keepAliveEnabled()).complete()
                ? R.string.setup_log : R.string.setup_incomplete);
    }

    @Override protected void onStop() {
        timers.preferences.unregisterOnSharedPreferenceChangeListener(changes);
        super.onStop();
    }

    private void refresh() {
        adapter.rows = timers.engine.timers();
        adapter.notifyDataSetChanged();
    }

    private String summary(Timer timer) {
        if (timer.kind == Timer.Kind.COUNTDOWN) {
            long seconds = timer.durationMillis / 1000;
            return getString(R.string.duration_summary, seconds / 3600, seconds / 60 % 60, seconds % 60);
        }
        if (timer.kind == Timer.Kind.ONE_TIME) {
            return getString(R.string.once_summary, formatTime(timer.hour * 60 + timer.minute));
        }

        List<String> times = new ArrayList<>();
        for (TimeRange range : timer.ranges) {
            String start = formatTime(range.start);
            times.add(range.start == range.end ? start
                    : getString(R.string.range_summary, start, formatTime(range.end), range.count));
        }
        String time = TextUtils.join(getString(R.string.time_separator), times);
        List<String> days = new ArrayList<>();
        for (Weekday day : Weekday.localOrder()) {
            if ((timer.days & day.bit) != 0) days.add(day.shortName);
        }
        return getString(R.string.repeat_summary, time, TextUtils.join(getString(R.string.weekday_separator), days));
    }

    // Format the selected clock face independently of the next date's DST adjustment.
    private String formatTime(int minutes) {
        java.text.DateFormat format = DateFormat.getTimeFormat(this);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(new Date(minutes * 60000L));
    }

    private String nextFire(long millis) {
        Date date = new Date(millis);
        Locale locale = Locale.getDefault();
        String pattern = DateFormat.getBestDateTimePattern(locale,
                DateFormat.is24HourFormat(this) ? "Hms" : "hms");
        String when = getString(R.string.date_time, DateFormat.getDateFormat(this).format(date),
                new SimpleDateFormat(pattern, locale).format(date));
        return getString(R.string.next_fire, when);
    }

    private final class TimerAdapter extends BaseAdapter {
        List<Timer> rows = Collections.emptyList();

        @Override public int getCount() { return rows.size(); }
        @Override public Timer getItem(int position) { return rows.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override public View getView(int position, View recycled, ViewGroup parent) {
            RowTimerBinding row = recycled == null
                    ? RowTimerBinding.inflate(getLayoutInflater(), parent, false)
                    : RowTimerBinding.bind(recycled);
            Timer timer = getItem(position);
            ResolveInfo launcher = AndroidWake.resolve(TimersActivity.this, timer.packageName);
            String name = TargetNames.display(TimersActivity.this, timer.packageName, launcher);
            row.name.setText(name);
            row.warning.setVisibility(launcher == null ? View.VISIBLE : View.GONE);
            if (launcher == null) {
                row.warning.setText(TargetNames.warning(TimersActivity.this, timer.packageName));
            }
            row.label.setText(timer.label);
            row.label.setVisibility(timer.label.isEmpty() ? View.GONE : View.VISIBLE);
            row.toggle.setContentDescription(getString(R.string.toggle_timer, name));
            row.toggle.setOnCheckedChangeListener(null);
            row.toggle.setChecked(timer.on);
            row.toggle.setOnCheckedChangeListener((button, checked) -> {
                try {
                    timers.engine.setOn(timer.id, checked);
                } catch (SecurityException denied) {
                    button.setChecked(timer.on);
                    Toast.makeText(TimersActivity.this, R.string.switch_denied, Toast.LENGTH_LONG).show();
                }
            });
            row.edit.setContentDescription(getString(R.string.edit_for, name));
            row.edit.setOnClickListener(v -> startActivity(new Intent(TimersActivity.this,
                    EditTimerActivity.class).putExtra("id", timer.id)
                    .putExtra("name", name).putExtra("package", timer.packageName)));
            row.summary.setText(summary(timer));
            row.status.setText(timer.on ? nextFire(timer.endMillis) : getString(R.string.off));
            row.delete.setContentDescription(getString(R.string.delete_timer, name));
            row.delete.setOnClickListener(v -> timers.engine.delete(timer.id));
            return row.getRoot();
        }
    }
}
