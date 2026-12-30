package com.example.wakeupassistant;

/** Editable Timer settings, independent of the saved identity and next Fire. */
public final class TimerDraft {
    private final String target;
    private final Timer.Kind kind;
    private final long duration;
    private final TimeRange[] ranges;
    private final int days;
    private String label = "";
    private boolean alert;

    private TimerDraft(String target, Timer.Kind kind, long duration, TimeRange[] ranges, int days) {
        this.target = target;
        this.kind = kind;
        this.duration = duration;
        this.ranges = ranges;
        this.days = days;
    }

    public static TimerDraft countdown(String target, int hours, int minutes, int seconds) {
        return new TimerDraft(target, Timer.Kind.COUNTDOWN,
                TimerEngine.durationMillis(hours, minutes, seconds), new TimeRange[0], 0);
    }

    public static TimerDraft oneTime(String target, int hour, int minute) {
        return new TimerDraft(target, Timer.Kind.ONE_TIME, 0, single(hour, minute), 0);
    }

    public static TimerDraft repeating(String target, int hour, int minute, int days) {
        return repeating(target, single(hour, minute), days);
    }

    /** Repeating Timer with up to six Time Ranges; disabled rows are null. */
    public static TimerDraft repeating(String target, TimeRange[] slots, int days) {
        if (days < 1 || days > 127) throw new IllegalArgumentException("Choose at least one day");
        if (slots == null || slots.length > Timer.SLOT_COUNT) {
            throw new IllegalArgumentException("Use at most six ranges");
        }
        for (int i = 0; i < slots.length; i++) {
            TimeRange a = slots[i];
            if (a == null) continue;
            for (int j = 0; j < i; j++) {
                TimeRange b = slots[j];
                if (b != null && a.start <= b.end && b.start <= a.end) {
                    throw new IllegalArgumentException("Time ranges cannot share a minute.");
                }
            }
        }
        TimeRange[] ranges = Timer.orderedRanges(slots);
        if (ranges.length == 0) throw new IllegalArgumentException("Choose at least one time");
        return new TimerDraft(target, Timer.Kind.REPEATING, 0, ranges, days);
    }

    private static TimeRange[] single(int hour, int minute) {
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
            throw new IllegalArgumentException("Invalid clock time");
        }
        return new TimeRange[]{TimeRange.fixed(hour * 60 + minute)};
    }

    public TimerDraft options(String label, boolean alert) {
        this.label = label.trim();
        this.alert = alert;
        return this;
    }

    Timer build(String id) {
        int first = Timer.firstSlot(ranges);
        int hour = first < 0 ? 0 : first / 60;
        int minute = first < 0 ? 0 : first % 60;
        return new Timer(id, target, duration, 0, 0, -1, false, kind, hour, minute, days,
                label, alert, Integer.MIN_VALUE, Long.MIN_VALUE, ranges, first);
    }
}
