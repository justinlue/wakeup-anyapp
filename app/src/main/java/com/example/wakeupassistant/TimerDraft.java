package com.example.wakeupassistant;

import java.util.Arrays;

/** Editable Timer settings, independent of the saved identity and next Fire. */
public final class TimerDraft {
    private final String target;
    private final Timer.Kind kind;
    private final long duration;
    private final double[] times;
    private final int days;
    private String label = "";
    private boolean alert;

    private TimerDraft(String target, Timer.Kind kind, long duration, double[] times, int days) {
        this.target = target;
        this.kind = kind;
        this.duration = duration;
        this.times = times;
        this.days = days;
    }

    public static TimerDraft countdown(String target, int hours, int minutes, int seconds) {
        double[] times = new double[Timer.SLOT_COUNT];
        Arrays.fill(times, Double.NaN);
        return new TimerDraft(target, Timer.Kind.COUNTDOWN,
                TimerEngine.durationMillis(hours, minutes, seconds), times, 0);
    }

    public static TimerDraft oneTime(String target, int hour, int minute) {
        return new TimerDraft(target, Timer.Kind.ONE_TIME, 0, single(hour, minute), 0);
    }

    public static TimerDraft repeating(String target, int hour, int minute, int days) {
        return repeating(target, single(hour, minute), days);
    }

    /** Repeating Timer with up to six clock-time slots; disabled slots are Double.NaN. */
    public static TimerDraft repeating(String target, double[] slots, int days) {
        if (days < 1 || days > 127) throw new IllegalArgumentException("Choose at least one day");
        if (slots == null || slots.length > Timer.SLOT_COUNT) {
            throw new IllegalArgumentException("Use at most six times");
        }
        double[] times = new double[Timer.SLOT_COUNT];
        Arrays.fill(times, Double.NaN);
        int active = 0;
        for (int i = 0; i < slots.length; i++) {
            double slot = slots[i];
            if (Double.isNaN(slot)) continue;
            if (Double.isInfinite(slot) || slot != Math.floor(slot)
                    || slot < 0 || slot >= 24 * 60) {
                throw new IllegalArgumentException("Invalid clock time");
            }
            times[i] = slot;
            active++;
        }
        if (active == 0) throw new IllegalArgumentException("Choose at least one time");
        return new TimerDraft(target, Timer.Kind.REPEATING, 0, times, days);
    }

    private static double[] single(int hour, int minute) {
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
            throw new IllegalArgumentException("Invalid clock time");
        }
        double[] times = new double[Timer.SLOT_COUNT];
        Arrays.fill(times, Double.NaN);
        times[0] = hour * 60 + minute;
        return times;
    }

    public TimerDraft options(String label, boolean alert) {
        this.label = label.trim();
        this.alert = alert;
        return this;
    }

    Timer build(String id) {
        int first = Timer.firstSlot(times);
        int hour = first < 0 ? 0 : first / 60;
        int minute = first < 0 ? 0 : first % 60;
        return new Timer(id, target, duration, 0, 0, -1, false, kind, hour, minute, days,
                label, alert, Integer.MIN_VALUE, Long.MIN_VALUE, times, first);
    }
}
