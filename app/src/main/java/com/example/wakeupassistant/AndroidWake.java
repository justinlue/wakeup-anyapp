package com.example.wakeupassistant;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;

public final class AndroidWake {
    private AndroidWake() {}

    static Intent launcher(Context context, String packageName) {
        ResolveInfo info = resolve(context, packageName);
        if (info == null) return null;
        // Match a launcher tap, allowing Android to bring the existing task forward.
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setPackage(packageName).setClassName(packageName, info.activityInfo.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
    }

    static ResolveInfo resolve(Context context, String packageName) {
        Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setPackage(packageName);
        try {
            for (ResolveInfo info : context.getPackageManager().queryIntentActivities(intent, 0)) {
                if (info.activityInfo.exported) return info;
            }
        } catch (SecurityException unavailable) {
            return null;
        }
        return null;
    }

    /** True means Android accepted the request. The Target App controls its own screen. */
    public static boolean request(Context context, String packageName) {
        Intent intent = launcher(context, packageName);
        if (intent == null) return false;
        try {
            context.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            return false;
        }
    }
}
