package com.example.wakeupassistant;

import android.app.Activity;
import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** A fresh snapshot for both the home banner and Setup. */
final class SetupChecklist {
    static final class Item {
        final int title;
        final int steps;
        final Intent shortcut;
        final boolean done;
        final String manualKey;

        Item(int title, int steps, Intent shortcut, boolean done, String manualKey) {
            this.title = title;
            this.steps = steps;
            this.shortcut = shortcut;
            this.done = done;
            this.manualKey = manualKey;
        }
    }

    final List<Item> items = new ArrayList<>();
    private final SharedPreferences confirmations;

    SetupChecklist(Context context, boolean keepAlive) {
        confirmations = context.getSharedPreferences("setup", Context.MODE_PRIVATE);
        String name = context.getPackageName();
        Uri app = Uri.fromParts("package", name, null);
        boolean colorOs = isVendor("oppo") || isVendor("realme") || isVendor("oneplus");
        if (Build.VERSION.SDK_INT >= 23) {
            items.add(new Item(R.string.overlay,
                    colorOs ? R.string.oppo_overlay_steps : R.string.overlay_steps,
                    new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, app),
                    Settings.canDrawOverlays(context), null));
        }
        Item alarms = exactAlarms(context);
        if (alarms != null) items.add(alarms);
        Intent notifications = Build.VERSION.SDK_INT >= 26
                ? new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, name)
                : new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app);
        items.add(new Item(R.string.notifications, R.string.notification_steps,
                notifications, WakeNotifications.enabled(context, keepAlive), null));
        if (Build.VERSION.SDK_INT >= 23) {
            items.add(new Item(R.string.battery, R.string.battery_steps,
                    new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                    context.getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(name),
                    null));
        }

        if (isVendor("vivo")) {
            addVivo(name);
        } else if (isVendor("xiaomi") || isVendor("redmi") || isVendor("poco")) {
            addXiaomi(context, name);
        } else if (colorOs) {
            addOppo(context, name);
        }
    }

    private void addOppo(Context context, String name) {
        Intent details = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", name, null));
        manual("oppo_background", R.string.oppo_background, R.string.oppo_background_steps, details);
        manual("oppo_lock", R.string.oppo_lock, R.string.oppo_lock_steps,
                new Intent(Settings.ACTION_PRIVACY_SETTINGS));
    }

    private static boolean isVendor(String brand) {
        return brand.equalsIgnoreCase(Build.MANUFACTURER) || brand.equalsIgnoreCase(Build.BRAND);
    }

    private void addVivo(String name) {
        manual("autostart", R.string.vivo_start, R.string.vivo_start_steps,
                new Intent().setClassName("com.vivo.permissionmanager",
                        "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"));
        Intent permissions = new Intent().setClassName("com.vivo.permissionmanager",
                "com.vivo.permissionmanager.activity.SoftPermissionDetailActivity")
                .putExtra("packagename", name);
        manual("popup", R.string.vivo_popup, R.string.vivo_popup_steps, permissions);
        manual("lock", R.string.vivo_lock, R.string.vivo_lock_steps, permissions);
        manual("power", R.string.vivo_power, R.string.vivo_power_steps,
                new Intent().setClassName("com.vivo.abe",
                        "com.vivo.applicationbehaviorengine.ui.ExcessivePowerManagerActivity"));
    }

    private void addXiaomi(Context context, String name) {
        manual("mi_autostart", R.string.xiaomi_start, R.string.xiaomi_start_steps,
                new Intent().setClassName("com.miui.securitycenter",
                        "com.miui.permcenter.autostart.AutoStartManagementActivity"));
        // MIUI's background pop-up and lock-screen switches live in its own
        // permission editor, separate from Android's overlay permission.
        Intent permissions = new Intent("miui.intent.action.APP_PERM_EDITOR")
                .setClassName("com.miui.securitycenter",
                        "com.miui.permcenter.permissions.PermissionsEditorActivity")
                .putExtra("extra_pkgname", name);
        manual("mi_popup", R.string.xiaomi_popup, R.string.xiaomi_popup_steps, permissions);
        manual("mi_lock", R.string.xiaomi_lock, R.string.xiaomi_lock_steps, permissions);
        manual("mi_power", R.string.xiaomi_power, R.string.xiaomi_power_steps,
                new Intent().setClassName("com.miui.powerkeeper",
                        "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")
                        .putExtra("package_name", name)
                        .putExtra("package_label", TargetNames.display(context, name,
                                AndroidWake.resolve(context, name))));
    }

    private static Item exactAlarms(Context context) {
        // Android 13+ grants USE_EXACT_ALARM automatically.
        if (Build.VERSION.SDK_INT < 31 || Build.VERSION.SDK_INT > 32) return null;
        Uri app = Uri.fromParts("package", context.getPackageName(), null);
        return new Item(R.string.exact_alarms, R.string.alarm_steps,
                new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, app),
                context.getSystemService(AlarmManager.class).canScheduleExactAlarms(), null);
    }

    static boolean requireExactAlarms(Activity activity, int message) {
        Item alarms = exactAlarms(activity);
        if (alarms == null || alarms.done) return true;
        Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
        open(activity, alarms.shortcut);
        return false;
    }

    private void manual(String key, int title, int steps, Intent shortcut) {
        items.add(new Item(title, steps, shortcut, confirmations.getBoolean(key, false), key));
    }

    void confirm(Item item, boolean done) {
        confirmations.edit().putBoolean(item.manualKey, done).apply();
    }

    boolean complete() {
        for (Item item : items) if (!item.done) return false;
        return true;
    }

    static void open(Activity activity, Intent shortcut) {
        if (tryOpen(activity, shortcut)) return;
        Intent details = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", activity.getPackageName(), null));
        if (!tryOpen(activity, details)) {
            Toast.makeText(activity, R.string.settings_unavailable, Toast.LENGTH_LONG).show();
        }
    }

    private static boolean tryOpen(Activity activity, Intent intent) {
        try {
            activity.startActivity(intent);
            return true;
        } catch (RuntimeException unavailable) {
            // OEM shortcuts may be absent, private or blocked by device policy.
            return false;
        }
    }
}
