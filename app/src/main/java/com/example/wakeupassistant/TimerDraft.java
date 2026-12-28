package com.example.wakeupassistant;

/** Editable Timer settings, independent of the saved identity and next Fire. */
public final class TimerDraft {
    private final String target;
    private final Timer.Kind kind;
    private final long duration;
    private final int hour;
    private final int minute;
    private final int days;
    private String label = "";
    private boolean alert;

    private TimerDraft(String target, Timer.Kind kind, long duration, int hour, int minute, int days) {
        this.target = target;
        this.kind = kind;
        this.duration = duration;
        this.hour = hour;
        this.minute = minute;
        this.days = days;
    }

    public static TimerDraft countdown(String target, int hours, int minutes, int seconds) {
        return new TimerDraft(target, Timer.Kind.COUNTDOWN,
                TimerEngine.durationMillis(hours, minutes, seconds), 0, 0, 0);
    }

    public static TimerDraft oneTime(String target, int hour, int minute) {
        return new TimerDraft(target, Timer.Kind.ONE_TIME, 0, hour, minute, 0);
    }

    public static TimerDraft repeating(String target, int hour, int minute, int days) {
        if (days < 1 || days > 127) throw new IllegalArgumentException("Choose at least one day");
        return new TimerDraft(target, Timer.Kind.REPEATING, 0, hour, minute, days);
    }

    public TimerDraft options(String label, boolean alert) {
        this.label = label.trim();
        this.alert = alert;
        return this;
    }

    Timer build(String id) {
        return new Timer(id, target, duration, 0, 0, -1, false, kind, hour, minute, days,
                label, alert, Integer.MIN_VALUE, Long.MIN_VALUE);
    }
}
