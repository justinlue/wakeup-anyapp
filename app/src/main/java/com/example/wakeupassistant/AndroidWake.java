package com.example.wakeupassistant;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;

public final class AndroidWake {
    private AndroidWake() {}

    /** True means Android accepted the request. The Target App controls its own screen. */
    public static boolean request(Context context, String packageName) {
        Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setPackage(packageName);
        try {
            for (ResolveInfo info : context.getPackageManager().queryIntentActivities(intent, 0)) {
                if (!info.activityInfo.exported) continue;
                intent.setClassName(packageName, info.activityInfo.name);
                // Match a launcher tap, allowing Android to bring the existing task forward.
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                context.startActivity(intent);
                return true;
            }
            return false;
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            return false;
        }
    }
}
