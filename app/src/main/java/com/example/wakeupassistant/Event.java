package com.example.wakeupassistant;

public final class Event {
    public enum Kind {
        KEEP_ALIVE_FAILED,
        ALARM_DENIED, MISSED, TEST_FIRED, BLOCKED, UNLOCK_TIMED_OUT,
        SET, DELETED, FIRED, WAKE_REQUESTED, WAKE_FAILED, MANUAL_REQUESTED, MANUAL_FAILED
    }

    public final Kind kind;
    public final String packageName;
    public final long atMillis;
    public final long lateMillis;

    Event(Kind kind, String packageName, long atMillis) {
        this(kind, packageName, atMillis, 0);
    }

    Event(Kind kind, String packageName, long atMillis, long lateMillis) {
        this.kind = kind;
        this.packageName = packageName;
        this.atMillis = atMillis;
        this.lateMillis = lateMillis;
    }
}
