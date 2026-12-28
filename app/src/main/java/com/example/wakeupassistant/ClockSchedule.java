package com.example.wakeupassistant;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;

final class ClockSchedule {
    static long next(long after, TimeZone zone, int hour, int minute, int days) {
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
            throw new IllegalArgumentException("Invalid clock time");
        }
        // Keep the chosen date and time separate from clock changes while stepping by day.
        Calendar local = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        local.setTimeInMillis(after + zone.getOffset(after));
        local.set(Calendar.HOUR_OF_DAY, hour);
        local.set(Calendar.MINUTE, minute);
        local.set(Calendar.SECOND, 0);
        local.set(Calendar.MILLISECOND, 0);
        while (true) {
            int bit = Weekday.bit(local.get(Calendar.DAY_OF_WEEK));
            if (days == 0 || (days & bit) != 0) {
                long candidate = resolve(local.getTimeInMillis(), zone);
                if (candidate > after) return candidate;
            }
            local.add(Calendar.DATE, 1);
        }
    }

    static long localOccurrence(Timer timer, TimeZone zone) {
        long end = timer.endMillis;
        int offset = timer.offsetMillis == Integer.MIN_VALUE
                ? zone.getOffset(end) : timer.offsetMillis;
        return resolve(chosenLocalTime(timer, end + offset), zone);
    }

    static long chosenLocalTime(Timer timer, long localMillis) {
        Calendar local = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        local.setTimeInMillis(localMillis);
        local.set(Calendar.HOUR_OF_DAY, timer.hour);
        local.set(Calendar.MINUTE, timer.minute);
        return local.getTimeInMillis();
    }

    private static long resolve(long local, TimeZone zone) {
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
