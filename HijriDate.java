package com.deendaily.app;

import java.util.Calendar;

/**
 * Hijri (Islamic) date using the tabular "civil" calendar. This is a calculation, not a moon
 * sighting, so it can differ by a day or two from the local announcement. The user can correct it
 * with the offset in the Hijri calendar screen (see Prefs.getHijriOffset).
 */
final class HijriDate {

    static final String[] MONTHS_EN = {
            "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani", "Jumada al-Awwal",
            "Jumada al-Thani", "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhul Qa'dah", "Dhul Hijjah"
    };

    static final String[] MONTHS_TA = {
            "முஹர்ரம்", "ஸஃபர்", "ரபீஉல் அவ்வல்", "ரபீஉல் ஆகிர்", "ஜுமாதுல் அவ்வல்",
            "ஜுமாதுல் ஆகிரா", "ரஜப்", "ஷஃபான்", "ரமழான்", "ஷவ்வால்", "துல்கஃதா", "துல்ஹஜ்"
    };

    /** Julian day number of 1 Muharram 1 AH (civil epoch). */
    private static final int EPOCH = 1948440;

    final int year;
    final int month; // 1..12
    final int day;   // 1..30

    private HijriDate(int year, int month, int day) {
        this.year = year;
        this.month = month;
        this.day = day;
    }

    // ---- Julian day helpers (integer, noon-based JDN) ----

    static int gregorianToJdn(int y, int m, int d) {
        int a = (14 - m) / 12;
        int yy = y + 4800 - a;
        int mm = m + 12 * a - 3;
        return d + (153 * mm + 2) / 5 + 365 * yy + yy / 4 - yy / 100 + yy / 400 - 32045;
    }

    static int jdnOf(Calendar c) {
        return gregorianToJdn(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1,
                c.get(Calendar.DAY_OF_MONTH));
    }

    /** Returns {year, month(1-12), day}. */
    static int[] jdnToGregorian(int jdn) {
        int a = jdn + 32044;
        int b = (4 * a + 3) / 146097;
        int c = a - 146097 * b / 4;
        int d = (4 * c + 3) / 1461;
        int e = c - 1461 * d / 4;
        int m = (5 * e + 2) / 153;
        int day = e - (153 * m + 2) / 5 + 1;
        int month = m + 3 - 12 * (m / 10);
        int year = 100 * b + d - 4800 + m / 10;
        return new int[]{year, month, day};
    }

    private static int islamicToJdn(int y, int m, int d) {
        return d + (int) Math.ceil(29.5 * (m - 1)) + (y - 1) * 354 + (3 + 11 * y) / 30 + EPOCH - 1;
    }

    static HijriDate fromJdn(int jdn) {
        int year = (int) Math.floor((30.0 * (jdn - EPOCH) + 10646) / 10631);
        int month = (int) Math.min(12,
                Math.ceil((jdn - (29 + islamicToJdn(year, 1, 1))) / 29.5) + 1);
        int day = jdn - islamicToJdn(year, month, 1) + 1;
        return new HijriDate(year, month, day);
    }

    /** Hijri date for a calendar day, shifted by the user's correction (days). */
    static HijriDate from(Calendar c, int offsetDays) {
        return fromJdn(jdnOf(c) + offsetDays);
    }

    /** Gregorian JDN on which the given Hijri date falls, after the user's correction. */
    static int toJdn(int hYear, int hMonth, int hDay, int offsetDays) {
        return islamicToJdn(hYear, hMonth, hDay) - offsetDays;
    }

    String monthName(boolean tamil) {
        return (tamil ? MONTHS_TA : MONTHS_EN)[month - 1];
    }

    // ---- Fasting days ----

    static final int FAST_NONE = 0, FAST_BEEDH = 1, FAST_ARAFAH = 2, FAST_ASHURA = 3, FAST_RAMADAN = 4;

    /** Why this day is a recommended fast (or the start of Ramadan), or FAST_NONE. */
    int fastingReason() {
        if (month == 9) return day == 1 ? FAST_RAMADAN : FAST_NONE; // Ramadan: whole month anyway
        if (month == 12 && day >= 11) return FAST_NONE;             // days of tashreeq: no fasting
        if (month == 12 && day == 9) return FAST_ARAFAH;
        if (month == 1 && (day == 9 || day == 10)) return FAST_ASHURA;
        if (day >= 13 && day <= 15) return FAST_BEEDH;
        return FAST_NONE;
    }
}
