package com.calendar.app;

import java.time.DayOfWeek;
import java.time.LocalDate;

class Holidays {

    static String on(LocalDate d) {
        int m = d.getMonthValue();
        int day = d.getDayOfMonth();
        DayOfWeek w = d.getDayOfWeek();
        int n = (day - 1) / 7 + 1;
        boolean lastWeek = d.plusWeeks(1).getMonthValue() != m;

        if (m == 1 && day == 1) return "New Year's Day";
        if (m == 1 && w == DayOfWeek.MONDAY && n == 3) return "Martin Luther King Jr. Day";
        if (m == 2 && day == 14) return "Valentine's Day";
        if (m == 2 && w == DayOfWeek.MONDAY && n == 3) return "Presidents' Day";
        if (m == 3 && day == 17) return "St. Patrick's Day";
        if (d.equals(easter(d.getYear()))) return "Easter Sunday";
        if (m == 5 && w == DayOfWeek.SUNDAY && n == 2) return "Mother's Day";
        if (m == 5 && w == DayOfWeek.MONDAY && lastWeek) return "Memorial Day";
        if (m == 6 && w == DayOfWeek.SUNDAY && n == 3) return "Father's Day";
        if (m == 6 && day == 19) return "Juneteenth";
        if (m == 7 && day == 4) return "Independence Day";
        if (m == 9 && w == DayOfWeek.MONDAY && n == 1) return "Labor Day";
        if (m == 10 && w == DayOfWeek.MONDAY && n == 2) return "Columbus Day";
        if (m == 10 && day == 31) return "Halloween";
        if (m == 11 && day == 11) return "Veterans Day";
        if (m == 11 && w == DayOfWeek.THURSDAY && n == 4) return "Thanksgiving";
        if (m == 12 && day == 24) return "Christmas Eve";
        if (m == 12 && day == 25) return "Christmas Day";
        if (m == 12 && day == 31) return "New Year's Eve";
        return null;
    }

    static LocalDate easter(int y) {
        int a = y % 19;
        int b = y / 100;
        int c = y % 100;
        int d = b / 4;
        int e = b % 4;
        int f = (b + 8) / 25;
        int g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4;
        int k = c % 4;
        int l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451;
        int month = (h + l - 7 * m + 114) / 31;
        int day = ((h + l - 7 * m + 114) % 31) + 1;
        return LocalDate.of(y, month, day);
    }
}
