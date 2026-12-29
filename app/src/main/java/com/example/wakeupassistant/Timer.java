package com.example.wakeupassistant;

import java.util.Arrays;

public final class Timer {
    public enum Kind { COUNTDOWN, ONE_TIME, REPEATING }

    /** Number of clock times a Repeating Timer can use. */
    public static final int SLOT_COUNT = 6;

    public final Kind kind;
    public final int hour;
    public final int minute;
    // Sunday is bit 0 through Saturday at bit 6, matching Calendar.DAY_OF_WEEK - 1.
    public final int days;
    /** Up to six minutes-since-midnight clock times. A disabled slot is Double.NaN. */
    public final double[] times;
    /** Intended local minute-of-day of the next Fire, or -1 when unused. */
    public final int slotMinutes;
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
    // Wall time plus UTC offset, so the same local occurrence stays handled after travel.
    final long handledThroughLocal;

    public Timer(String id, String packageName, long durationMillis, long endMillis,
                 long endElapsedMillis, int boot, boolean on, Kind kind, int hour, int minute,
                 int days, String label, boolean alert, int offsetMillis, long handledThroughLocal) {
        this(id, packageName, durationMillis, endMillis, endElapsedMillis, boot, on, kind,
                hour, minute, days, label, alert, offsetMillis, handledThroughLocal,
                defaultTimes(kind, hour, minute),
                kind == Kind.COUNTDOWN ? -1 : hour * 60 + minute);
    }

    public Timer(String id, String packageName, long durationMillis, long endMillis,
                 long endElapsedMillis, int boot, boolean on, Kind kind, int hour, int minute,
                 int days, String label, boolean alert, int offsetMillis, long handledThroughLocal,
                 double[] times, int slotMinutes) {
        this.handledThroughLocal = handledThroughLocal;
        this.offsetMillis = offsetMillis;
        this.label = label;
        this.alert = alert;
        this.days = days;
        this.kind = kind;
        this.times = copyTimes(times);
        int first = firstSlot(this.times);
        if (kind != Kind.COUNTDOWN && first >= 0) {
            this.hour = first / 60;
            this.minute = first % 60;
        } else {
            this.hour = hour;
            this.minute = minute;
        }
        this.slotMinutes = kind == Kind.COUNTDOWN ? -1
                : (slotMinutes >= 0 ? slotMinutes : first);
        this.id = id;
        this.packageName = packageName;
        this.durationMillis = durationMillis;
        this.endMillis = endMillis;
        this.endElapsedMillis = endElapsedMillis;
        this.boot = boot;
        this.on = on;
    }

    static double[] defaultTimes(Kind kind, int hour, int minute) {
        double[] times = new double[SLOT_COUNT];
        Arrays.fill(times, Double.NaN);
        if (kind != Kind.COUNTDOWN) times[0] = hour * 60 + minute;
        return times;
    }

    static double[] copyTimes(double[] source) {
        double[] times = new double[SLOT_COUNT];
        Arrays.fill(times, Double.NaN);
        if (source != null) {
            System.arraycopy(source, 0, times, 0, Math.min(source.length, SLOT_COUNT));
        }
        return times;
    }

    static int firstSlot(double[] times) {
        if (times == null) return -1;
        for (double time : times) {
            if (!Double.isNaN(time)) return (int) time;
        }
        return -1;
    }

    static int activeSlotCount(double[] times) {
        int count = 0;
        if (times == null) return 0;
        for (double time : times) {
            if (!Double.isNaN(time)) count++;
        }
        return count;
    }

    Timer withState(long end, long elapsedEnd, int boot, boolean on, int offsetMillis) {
        return withState(end, elapsedEnd, boot, on, offsetMillis, handledThroughLocal, slotMinutes);
    }

    Timer withState(long end, long elapsedEnd, int boot, boolean on, int offsetMillis,
                    long handledThroughLocal) {
        return withState(end, elapsedEnd, boot, on, offsetMillis, handledThroughLocal, slotMinutes);
    }

    Timer withState(long end, long elapsedEnd, int boot, boolean on, int offsetMillis,
                    int slotMinutes) {
        return withState(end, elapsedEnd, boot, on, offsetMillis, handledThroughLocal, slotMinutes);
    }

    Timer withState(long end, long elapsedEnd, int boot, boolean on, int offsetMillis,
                    long handledThroughLocal, int slotMinutes) {
        return new Timer(id, packageName, durationMillis, end, elapsedEnd, boot, on,
                kind, hour, minute, days, label, alert, offsetMillis, handledThroughLocal,
                times, slotMinutes);
    }
}
