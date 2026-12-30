package com.example.wakeupassistant;

/** Inclusive local minutes since midnight and the number of Fires on a selected day. */
public final class TimeRange {
    public final int start;
    public final int end;
    public final int count;

    public static TimeRange fixed(int minute) {
        return new TimeRange(minute, minute, 1);
    }

    public TimeRange(int start, int end, int count) {
        if (start < 0 || end >= 24 * 60 || end < start) {
            throw new IllegalArgumentException("Invalid clock time");
        }
        this.start = start;
        this.end = end;
        this.count = start == end ? 1 : count;
        if (this.count < 1 || this.count > end - start + 1) {
            throw new IllegalArgumentException("Invalid Fire count");
        }
    }
}
