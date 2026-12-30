package com.example.wakeupassistant;

import java.util.Arrays;
import java.util.Random;
import java.util.TimeZone;

/** Local midnight represented on a UTC clock, plus ordered local minutes. */
final class DailyPicks {
    final long day;
    final int[] minutes;
    final int index;

    DailyPicks(long day, int[] minutes, int index) {
        this.day = day;
        this.minutes = minutes;
        this.index = index;
    }

    long instant(TimeZone zone) {
        return ClockSchedule.resolve(day + minutes[index] * 60000L, zone);
    }

    DailyPicks advance(long after, TimeZone zone) {
        for (int i = index + 1; i < minutes.length; i++) {
            DailyPicks next = new DailyPicks(day, minutes, i);
            if (next.instant(zone) > after) return next;
        }
        return null;
    }

    static DailyPicks start(Timer timer, long after, TimeZone zone, Random random) {
        ClockSchedule.Next first = ClockSchedule.nextSlot(after, zone, timer.ranges, timer.days, true);
        return sample(timer, first, zone, random);
    }

    static DailyPicks pick(Timer timer, long after, TimeZone zone, Random random) {
        ClockSchedule.Next first = ClockSchedule.nextSlot(after, zone, timer.ranges, timer.days);
        return sample(timer, first, zone, random);
    }

    private static DailyPicks sample(Timer timer, ClockSchedule.Next first, TimeZone zone, Random random) {
        long day = ClockSchedule.chosenLocalTime(0, first.millis + zone.getOffset(first.millis));
        int[] minutes = new int[1440];
        int size = 0;
        for (TimeRange range : timer.ranges) {
            if (range.end < first.minutes) continue;
            // Sample without replacement. Each remaining minute has equal odds.
            int needed = range.count;
            for (int minute = Math.max(range.start, first.minutes); needed > 0; minute++) {
                int available = range.end - minute + 1;
                if (needed == available || random.nextInt(available) < needed) {
                    minutes[size++] = minute;
                    needed--;
                }
            }
        }
        return new DailyPicks(day, Arrays.copyOf(minutes, size), 0);
    }
}
