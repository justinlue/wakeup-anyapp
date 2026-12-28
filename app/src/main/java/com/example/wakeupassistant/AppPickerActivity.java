package com.example.wakeupassistant;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.wakeupassistant.databinding.ActivityAppPickerBinding;
import com.example.wakeupassistant.databinding.RowTargetAppBinding;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class AppPickerActivity extends AppCompatActivity {
    private final ExecutorService loader = Executors.newSingleThreadExecutor();
    private final AppsAdapter adapter = new AppsAdapter();
    private ActivityAppPickerBinding binding;
    private List<TargetApp> apps = Collections.emptyList();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityAppPickerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.apps.setEmptyView(binding.empty);
        binding.apps.setAdapter(adapter);
        binding.search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { filterApps(); }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Refresh when returning from another app in case packages changed.
        loader.execute(() -> {
            List<TargetApp> result = loadApps(getPackageManager());
            runOnUiThread(() -> {
                if (isDestroyed() || isFinishing()) return;
                apps = result;
                binding.empty.setText(R.string.no_apps);
                filterApps();
            });
        });
    }

    @Override
    protected void onDestroy() {
        loader.shutdownNow();
        super.onDestroy();
    }

    private static List<TargetApp> loadApps(PackageManager manager) {
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<TargetApp> result = new ArrayList<>();
        Set<String> packages = new HashSet<>();
        for (ResolveInfo info : manager.queryIntentActivities(launcher, 0)) {
            if (Thread.currentThread().isInterrupted()) return Collections.emptyList();
            String packageName = info.activityInfo.packageName;
            if (info.activityInfo.exported && packages.add(packageName)) {
                result.add(new TargetApp(packageName, info.loadLabel(manager).toString(),
                        info.loadIcon(manager)));
            }
        }
        Collator collator = Collator.getInstance();
        Collections.sort(result, (a, b) -> collator.compare(a.name, b.name));
        return result;
    }

    private void filterApps() {
        Locale locale = Locale.getDefault();
        String query = binding.search.getText().toString().trim().toLowerCase(locale);
        adapter.visible.clear();
        for (TargetApp app : apps) {
            if (app.name.toLowerCase(locale).contains(query)) adapter.visible.add(app);
        }
        adapter.notifyDataSetChanged();
    }

    private void wake(TargetApp app) {
        if (!new AndroidTimers(this).engine.manualWake(app.packageName)) {
            Toast.makeText(this, getString(R.string.wake_failed, app.name), Toast.LENGTH_SHORT).show();
        }
    }

    private void testWake(TargetApp app) {
        if (!SetupChecklist.requireExactAlarms(this, R.string.test_needs_alarms)) return;
        try {
            new AndroidTimers(this).engine.testWake(app.packageName,
                    (target, at) -> TestWakeReceiver.schedule(this, target, at));
            Toast.makeText(this, getString(R.string.test_scheduled, app.name), Toast.LENGTH_LONG).show();
        } catch (SecurityException denied) {
            Toast.makeText(this, R.string.test_needs_alarms, Toast.LENGTH_LONG).show();
        }
    }

    private final class AppsAdapter extends BaseAdapter {
        final List<TargetApp> visible = new ArrayList<>();

        @Override public int getCount() { return visible.size(); }
        @Override public TargetApp getItem(int position) { return visible.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View recycled, ViewGroup parent) {
            RowTargetAppBinding row = recycled == null
                    ? RowTargetAppBinding.inflate(getLayoutInflater(), parent, false)
                    : RowTargetAppBinding.bind(recycled);
            TargetApp app = getItem(position);
            row.name.setText(app.name);
            row.icon.setImageDrawable(app.icon);
            if (getIntent().getBooleanExtra("select", false)) {
                row.testWake.setVisibility(View.GONE);
                row.wake.setVisibility(View.GONE);
                row.countdown.setText(R.string.choose_target);
                row.countdown.setOnClickListener(v -> {
                    setResult(RESULT_OK, new Intent().putExtra("name", app.name)
                            .putExtra("package", app.packageName));
                    finish();
                });
                return row.getRoot();
            }
            row.testWake.setContentDescription(getString(R.string.test_wake_app, app.name));
            row.testWake.setOnClickListener(v -> testWake(app));
            row.wake.setContentDescription(getString(R.string.wake_app, app.name));
            row.wake.setOnClickListener(v -> wake(app));
            row.countdown.setContentDescription(getString(R.string.timer_for, app.name));
            row.countdown.setOnClickListener(v -> {
                startActivity(new Intent(AppPickerActivity.this, EditTimerActivity.class)
                        .putExtra("name", app.name).putExtra("package", app.packageName));
                finish();
            });
            return row.getRoot();
        }
    }

    private static final class TargetApp {
        final String packageName;
        final String name;
        final Drawable icon;

        TargetApp(String packageName, String name, Drawable icon) {
            this.packageName = packageName;
            this.name = name;
            this.icon = icon;
        }
    }
}
