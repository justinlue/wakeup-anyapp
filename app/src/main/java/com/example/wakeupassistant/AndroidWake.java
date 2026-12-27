package com.example.wakeupassistant;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;

public final class AndroidWake {
    private AndroidWake() {}

    /** True means Android accepted the request. The Target App controls its own screen. */
    public static boolean request(Context context, String packageName) {
        Intent intent = context.getPackageManager().getLaunchIntentForPackage(packageName);
        if (intent == null) return false;

        // Match a launcher tap, allowing Android to bring the existing task forward.
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            context.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            return false;
        }
    }
}
