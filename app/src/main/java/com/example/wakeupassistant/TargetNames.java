package com.example.wakeupassistant;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

// Only labels are cached. Availability always comes from the current launcher query.
final class TargetNames {
    private TargetNames() {}

    private static SharedPreferences names(Context context) {
        return context.getSharedPreferences("target_names", Context.MODE_PRIVATE);
    }

    static void remember(Context context, String packageName, String name) {
        SharedPreferences names = names(context);
        if (!name.equals(names.getString(packageName, null))) {
            names.edit().putString(packageName, name).apply();
        }
    }

    static String lastKnown(Context context, String packageName) {
        return names(context).getString(packageName, packageName);
    }

    static String display(Context context, String packageName, ResolveInfo launcher) {
        if (launcher != null) {
            try {
                String name = launcher.loadLabel(context.getPackageManager()).toString();
                remember(context, packageName, name);
                return name;
            } catch (SecurityException unavailable) {
                // The package became unavailable between lookup and binding.
            }
        }
        return lastKnown(context, packageName);
    }

    static int warning(Context context, String packageName) {
        try {
            context.getPackageManager().getApplicationInfo(packageName, 0);
        } catch (PackageManager.NameNotFoundException missing) {
            return R.string.app_missing;
        } catch (SecurityException restricted) {
            return R.string.app_unavailable;
        }
        return R.string.app_unavailable;
    }
}
