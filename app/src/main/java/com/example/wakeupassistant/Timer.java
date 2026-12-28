package com.example.wakeupassistant;

public final class Timer {
    public enum Kind { COUNTDOWN, ONE_TIME, REPEATING }
    public final Kind kind;
    public final int hour;
    public final int minute;
    // Sunday is bit 0 through Saturday at bit 6, matching Calendar.DAY_OF_WEEK - 1.
    public final int days;
    public final String id;
    public final String packageName;
    public final long durationMillis;
    public final long endMillis;
    public final long endElapsedMillis;
    public final int boot;
    public final boolean on;
    public final String label;
    public final boolean alert;
    // Offset at the scheduled instant preserves the intended calendar date across travel.
    public final int offsetMillis;

    public Timer(String id, String packageName, long durationMillis, long endMillis,
                 long endElapsedMillis, int boot, boolean on) {
        this(id, packageName, durationMillis, endMillis, endElapsedMillis, boot, on,
                Kind.COUNTDOWN, 0, 0, 0);
    }

    public Timer(String id, String packageName, long durationMillis, long endMillis,
                 long endElapsedMillis, int boot, boolean on, Kind kind, int hour, int minute, int days) {
        this(id, packageName, durationMillis, endMillis, endElapsedMillis, boot, on,
                kind, hour, minute, days, "", false, Integer.MIN_VALUE);
    }

    public Timer(String id, String packageName, long durationMillis, long endMillis,
                 long endElapsedMillis, int boot, boolean on, Kind kind, int hour, int minute,
                 int days, String label, boolean alert, int offsetMillis) {
        this.offsetMillis = offsetMillis;
        this.label = label;
        this.alert = alert;
        this.days = days;
        this.kind = kind;
        this.hour = hour;
        this.minute = minute;
        this.id = id;
        this.packageName = packageName;
        this.durationMillis = durationMillis;
        this.endMillis = endMillis;
        this.endElapsedMillis = endElapsedMillis;
        this.boot = boot;
        this.on = on;
    }

    Timer withState(long end, long elapsedEnd, int boot, boolean on, int offsetMillis) {
        return new Timer(id, packageName, durationMillis, end, elapsedEnd, boot, on,
                kind, hour, minute, days, label, alert, offsetMillis);
    }
}
