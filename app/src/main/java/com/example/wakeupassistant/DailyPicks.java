package com.example.wakeupassistant;

import java.util.Arrays;
import java.util.Random;
import java.util.TimeZone;

/** Local midnight represented on a UTC clock, plus ordered local minutes. */
final class DailyPicks {
    final long day;
    final int[] minutes;
    final int index;
    // Only a rollback can leave a later day's picks waiting.
    final DailyPicks later;

    DailyPicks(long day, int[] minutes, int index) {
        this(day, minutes, index, null);
    }

    DailyPicks(long day, int[] minutes, int index, DailyPicks later) {
        this.later = later;
        this.day = day;
        this.minutes = minutes;
        this.index = index;
    }

    int currentMinute() {
        return minutes[index];
    }

    long currentLocalTime() {
        return day + currentMinute() * 60000L;
    }

    long instant(TimeZone zone) {
        return ClockSchedule.resolve(currentLocalTime(), zone);
    }

    // A pending range can conflict at any future minute, regardless of its draws.
    boolean rangePending(long date, TimeRange range) {
        if (date < day) return false;
        if (date > day) return true;
        for (int i = index; i < minutes.length; i++) {
            if (minutes[i] >= range.start) return minutes[i] <= range.end;
        }
        return false;
    }

    DailyPicks advance() {
        return index + 1 < minutes.length ? new DailyPicks(day, minutes, index + 1, later) : null;
    }

    // Older rows stored only fixed minutes and the next pending minute.
    static DailyPicks legacy(Timer timer, TimeZone zone) {
        long end = ClockSchedule.localOccurrence(timer, zone);
        long day = ClockSchedule.localDay(end, zone);
        int[] minutes = new int[timer.ranges.length + 1];
        int size = 0;
        minutes[size++] = timer.pendingMinute;
        for (TimeRange range : timer.ranges) {
            if (range.start > timer.pendingMinute) minutes[size++] = range.start;
        }
        return new DailyPicks(day, Arrays.copyOf(minutes, size), 0);
    }

    static DailyPicks start(Timer timer, long after, TimeZone zone, Random random) {
        ClockSchedule.Next first = ClockSchedule.nextTime(after, zone, timer.ranges, timer.days, true);
        return sample(timer, ClockSchedule.localDay(first.millis, zone), first.minutes, random, null);
    }

    DailyPicks reconsider(Timer timer, long now, TimeZone zone, Random random) {
        ClockSchedule.Next first = ClockSchedule.nextTime(now, zone, timer.ranges, timer.days, true);
        long date = ClockSchedule.localDay(first.millis, zone);
        if (date > day) return this;
        if (date < day) {
            DailyPicks earlier = sample(timer, date, first.minutes, random, null);
            // The saved day is now entirely ahead. Restore any omitted morning
            // ranges before parking it, keeping every minute already drawn.
            DailyPicks saved = includeEarlierRanges(timer, 0, random);
            return new DailyPicks(date, earlier.minutes, 0, saved);
        }
        return includeEarlierRanges(timer, first.minutes, random);
    }

    private DailyPicks includeEarlierRanges(Timer timer, int firstMinute, Random random) {
        // A rollback may make an omitted range fit. Never resample one
        // already represented, even when more of its minutes are now ahead.
        for (TimeRange range : timer.ranges) {
            if (range.end >= minutes[0]) break;
            if (range.end >= firstMinute) return sample(timer, day, firstMinute, random, this);
        }
        return this;
    }

    DailyPicks following(Timer timer, long today, Random random) {
        // Older missed days need only one report. Yesterday's last
        // minute can still be within grace at midnight.
        long earliest = Math.max(day + 86400000L, today - 86400000L);
        DailyPicks saved = later;
        while (saved != null && saved.day < earliest) saved = saved.later;
        // Use the local calendar date, even if midnight itself falls in a gap.
        TimeZone utc = TimeZone.getTimeZone("UTC");
        ClockSchedule.Next first = ClockSchedule.nextTime(earliest - 1, utc, timer.ranges, timer.days);
        if (saved != null && saved.day <= first.millis) return saved;
        DailyPicks next = sample(timer, ClockSchedule.localDay(first.millis, utc), first.minutes, random, null);
        return new DailyPicks(next.day, next.minutes, 0, saved);
    }

    private static DailyPicks sample(Timer timer, long day, int firstMinute,
                                     Random random, DailyPicks existing) {
        int[] minutes = new int[1440];
        int size = 0;
        for (TimeRange range : timer.ranges) {
            if (existing != null && range.end >= existing.minutes[0]) break;
            if (range.end < firstMinute) continue;
            // Sample without replacement. Each remaining minute has equal odds.
            int needed = range.count;
            for (int minute = Math.max(range.start, firstMinute); needed > 0; minute++) {
                int available = range.end - minute + 1;
                if (needed == available || random.nextInt(available) < needed) {
                    minutes[size++] = minute;
                    needed--;
                }
            }
        }
        if (existing != null) {
            System.arraycopy(existing.minutes, 0, minutes, size, existing.minutes.length);
            size += existing.minutes.length;
        }
        return new DailyPicks(day, Arrays.copyOf(minutes, size), 0,
                existing == null ? null : existing.later);
    }
}
