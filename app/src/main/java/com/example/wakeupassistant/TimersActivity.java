package com.example.wakeupassistant;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;

import androidx.appcompat.app.AppCompatActivity;

import com.example.wakeupassistant.databinding.ActivityTimersBinding;
import com.example.wakeupassistant.databinding.RowCountdownBinding;

import java.text.DateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;

public final class TimersActivity extends AppCompatActivity {
    private final CountdownAdapter adapter = new CountdownAdapter();
    private final SharedPreferences.OnSharedPreferenceChangeListener changes =
            (prefs, key) -> refresh();
    private AndroidTimers timers;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        timers = new AndroidTimers(this);
        ActivityTimersBinding binding = ActivityTimersBinding.inflate(getLayoutInflater());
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
        timers.preferences.registerOnSharedPreferenceChangeListener(changes);
        refresh();
    }

    @Override protected void onStop() {
        timers.preferences.unregisterOnSharedPreferenceChangeListener(changes);
        super.onStop();
    }

    private void refresh() {
        adapter.rows = timers.engine.timers();
        adapter.notifyDataSetChanged();
    }

    private String appName(String packageName) {
        PackageManager manager = getPackageManager();
        try {
            return manager.getApplicationLabel(
                    manager.getApplicationInfo(packageName, 0)).toString();
        } catch (PackageManager.NameNotFoundException missing) {
            return packageName;
        }
    }

    private final class CountdownAdapter extends BaseAdapter {
        List<Countdown> rows = Collections.emptyList();

        @Override public int getCount() { return rows.size(); }
        @Override public Countdown getItem(int position) { return rows.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override public View getView(int position, View recycled, ViewGroup parent) {
            RowCountdownBinding row = recycled == null
                    ? RowCountdownBinding.inflate(getLayoutInflater(), parent, false)
                    : RowCountdownBinding.bind(recycled);
            Countdown timer = getItem(position);
            String name = appName(timer.packageName);
            row.name.setText(name);
            DateFormat format = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM);
            row.status.setText(timer.on
                    ? getString(R.string.next_fire, format.format(new Date(timer.endMillis)))
                    : getString(R.string.off));
            row.delete.setContentDescription(getString(R.string.delete_countdown, name));
            row.delete.setOnClickListener(v -> timers.engine.delete(timer.id));
            return row.getRoot();
        }
    }
}
