package com.example.wakeupassistant;

import java.text.DateFormatSymbols;
import java.util.Calendar;

final class Weekday {
    final int bit;
    final String name;
    final String shortName;

    private Weekday(int day, String name, String shortName) {
        this.bit = bit(day);
        this.name = name;
        this.shortName = shortName;
    }

    static int bit(int calendarDay) {
        return 1 << (calendarDay - Calendar.SUNDAY);
    }

    static Weekday[] localOrder() {
        DateFormatSymbols symbols = DateFormatSymbols.getInstance();
        String[] names = symbols.getWeekdays();
        String[] abbreviations = symbols.getShortWeekdays();
        int first = Calendar.getInstance().getFirstDayOfWeek() - Calendar.SUNDAY;
        Weekday[] week = new Weekday[7];
        for (int i = 0; i < week.length; i++) {
            int day = Calendar.SUNDAY + (first + i) % week.length;
            week[i] = new Weekday(day, names[day], abbreviations[day]);
        }
        return week;
    }
}
