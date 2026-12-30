package com.example.wakeupassistant;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;

final class ClockSchedule {
    static final class Next {
        final long millis;
        final int minutes;

        Next(long millis, int minutes) {
            this.millis = millis;
            this.minutes = minutes;
        }
    }

    static long next(long after, TimeZone zone, int hour, int minute, int days) {
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
            throw new IllegalArgumentException("Invalid clock time");
        }
        return nextTime(after, zone, new TimeRange[]{TimeRange.fixed(hour * 60 + minute)}, days).millis;
    }

    static Next nextTime(long after, TimeZone zone, TimeRange[] ranges, int days) {
        return nextTime(after, zone, ranges, days, false);
    }

    static Next nextTime(long after, TimeZone zone, TimeRange[] ranges, int days,
                         boolean allowPartialRange) {
        if (ranges.length == 0) throw new IllegalArgumentException("No clock times");
        // Keep the chosen date and time separate from clock changes while stepping by day.
        Calendar local = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        local.setTimeInMillis(localDay(after, zone));
        while (true) {
            int bit = Weekday.bit(local.get(Calendar.DAY_OF_WEEK));
            if (days == 0 || (days & bit) != 0) {
                long dayStart = local.getTimeInMillis();
                long best = Long.MAX_VALUE;
                int bestMinutes = -1;
                for (TimeRange range : ranges) {
                    int minutes = range.start;
                    long candidate = resolve(dayStart + minutes * 60000L, zone);
                    if (allowPartialRange) {
                        while (candidate <= after && range.end - minutes >= range.count) {
                            minutes++;
                            candidate = resolve(dayStart + minutes * 60000L, zone);
                        }
                    }
                    if (candidate > after && candidate < best) {
                        best = candidate;
                        bestMinutes = minutes;
                    }
                }
                if (bestMinutes >= 0) return new Next(best, bestMinutes);
            }
            local.add(Calendar.DATE, 1);
        }
    }

    static long localDay(long instant, TimeZone zone) {
        return chosenLocalTime(0, instant + zone.getOffset(instant));
    }

    static long localOccurrence(Timer timer, TimeZone zone) {
        long end = timer.endMillis;
        int offset = timer.offsetMillis == Integer.MIN_VALUE
                ? zone.getOffset(end) : timer.offsetMillis;
        int minuteOfDay = timer.pendingMinute >= 0 ? timer.pendingMinute : timer.hour * 60 + timer.minute;
        return resolve(chosenLocalTime(minuteOfDay, end + offset), zone);
    }

    static long chosenLocalTime(Timer timer, long localMillis) {
        int minuteOfDay = timer.pendingMinute >= 0 ? timer.pendingMinute : timer.hour * 60 + timer.minute;
        return chosenLocalTime(minuteOfDay, localMillis);
    }

    static long chosenLocalTime(int pendingMinute, long localMillis) {
        Calendar local = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        local.setTimeInMillis(localMillis);
        local.set(Calendar.HOUR_OF_DAY, pendingMinute / 60);
        local.set(Calendar.MINUTE, pendingMinute % 60);
        local.set(Calendar.SECOND, 0);
        local.set(Calendar.MILLISECOND, 0);
        return local.getTimeInMillis();
    }

    static long resolve(long local, TimeZone zone) {
        long estimate = local - zone.getRawOffset();
        int before = zone.getOffset(estimate - 86400000L);
        int after = zone.getOffset(estimate + 86400000L);
        // A gap may be shorter or longer than an hour. Stop at its first valid minute.
        for (int minute = 0; minute <= 1440; minute++, local += 60000L) {
            // Try the pre-transition offset first so an overlap has exactly one occurrence.
            if (zone.getOffset(local - before) == before) return local - before;
            if (zone.getOffset(local - after) == after) return local - after;
        }
        throw new IllegalArgumentException("Invalid local date");
    }
}
