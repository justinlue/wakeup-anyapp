package com.example.wakeupassistant;

import java.util.TreeMap;

public final class Timer {
    public enum Kind { COUNTDOWN, ONE_TIME, REPEATING }

    /** Number of Time Ranges a Repeating Timer can use. */
    public static final int MAX_RANGES = 6;

    public final Kind kind;
    public final int hour;
    public final int minute;
    // Sunday is bit 0 through Saturday at bit 6, matching Calendar.DAY_OF_WEEK - 1.
    public final int days;
    /** Enabled ranges in start order. Empty for Countdowns. */
    public final TimeRange[] ranges;
    /** Intended local minute-of-day of the next Fire, or -1 when unused. */
    public final int pendingMinute;
    final DailyPicks picks;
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
                defaultRanges(kind, hour, minute),
                kind == Kind.COUNTDOWN ? -1 : hour * 60 + minute);
    }

    public Timer(String id, String packageName, long durationMillis, long endMillis,
                 long endElapsedMillis, int boot, boolean on, Kind kind, int hour, int minute,
                 int days, String label, boolean alert, int offsetMillis, long handledThroughLocal,
                 TimeRange[] ranges, int pendingMinute) {
        this(id, packageName, durationMillis, endMillis, endElapsedMillis, boot, on, kind,
                hour, minute, days, label, alert, offsetMillis, handledThroughLocal,
                ranges, pendingMinute, null);
    }

    Timer(String id, String packageName, long durationMillis, long endMillis,
          long endElapsedMillis, int boot, boolean on, Kind kind, int hour, int minute,
          int days, String label, boolean alert, int offsetMillis, long handledThroughLocal,
          TimeRange[] ranges, int pendingMinute, DailyPicks picks) {
        this.picks = picks;
        this.handledThroughLocal = handledThroughLocal;
        this.offsetMillis = offsetMillis;
        this.label = label;
        this.alert = alert;
        this.days = days;
        this.kind = kind;
        this.ranges = ranges.clone();
        int first = firstMinute(this.ranges);
        if (kind != Kind.COUNTDOWN && first >= 0) {
            this.hour = first / 60;
            this.minute = first % 60;
        } else {
            this.hour = hour;
            this.minute = minute;
        }
        this.pendingMinute = kind == Kind.COUNTDOWN ? -1
                : (pendingMinute >= 0 ? pendingMinute : first);
        this.id = id;
        this.packageName = packageName;
        this.durationMillis = durationMillis;
        this.endMillis = endMillis;
        this.endElapsedMillis = endElapsedMillis;
        this.boot = boot;
        this.on = on;
    }

    static TimeRange[] defaultRanges(Kind kind, int hour, int minute) {
        return kind == Kind.COUNTDOWN ? new TimeRange[0]
                : new TimeRange[]{TimeRange.fixed(hour * 60 + minute)};
    }

    static TimeRange[] orderedRanges(TimeRange[] rows) {
        TreeMap<Integer, TimeRange> enabled = new TreeMap<>();
        for (TimeRange range : rows) {
            if (range != null) enabled.put(range.start, range);
        }
        return enabled.values().toArray(new TimeRange[0]);
    }

    static int firstMinute(TimeRange[] ranges) {
        return ranges.length == 0 ? -1 : ranges[0].start;
    }

    Timer withState(long end, long elapsedEnd, int boot, boolean on, int offsetMillis) {
        return withState(end, elapsedEnd, boot, on, offsetMillis, handledThroughLocal, pendingMinute);
    }

    Timer withState(long end, long elapsedEnd, int boot, boolean on, int offsetMillis,
                    long handledThroughLocal) {
        return withState(end, elapsedEnd, boot, on, offsetMillis, handledThroughLocal, pendingMinute);
    }

    Timer withState(long end, long elapsedEnd, int boot, boolean on, int offsetMillis,
                    int pendingMinute) {
        return withState(end, elapsedEnd, boot, on, offsetMillis, handledThroughLocal, pendingMinute);
    }

    Timer withState(long end, long elapsedEnd, int boot, boolean on, int offsetMillis,
                    long handledThroughLocal, int pendingMinute) {
        return new Timer(id, packageName, durationMillis, end, elapsedEnd, boot, on,
                kind, hour, minute, days, label, alert, offsetMillis, handledThroughLocal,
                ranges, pendingMinute, picks);
    }

    Timer withPicks(DailyPicks next, java.util.TimeZone zone, long handled) {
        long end = next.instant(zone);
        return new Timer(id, packageName, durationMillis, end, 0, -1, true,
                kind, hour, minute, days, label, alert, zone.getOffset(end), handled,
                ranges, next.currentMinute(), next);
    }
}
