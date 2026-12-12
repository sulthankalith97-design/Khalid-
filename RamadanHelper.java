package com.deendaily.app;

/**
 * Suhoor / Iftar logic for Ramadan. Pure Java (no Android imports) so it can be unit tested.
 * Imsak (end of suhoor) is taken as a fixed number of minutes before Fajr; Iftar is Maghrib.
 */
final class RamadanHelper {

    /** Minutes before Fajr at which suhoor ends. */
    static final int IMSAK_MINUTES = 10;

    static final int STATE_BEFORE_IMSAK = 0; // night: counting down to the end of suhoor
    static final int STATE_FASTING = 1;      // day: counting down to iftar
    static final int STATE_AFTER_IFTAR = 2;  // evening: counting down to tomorrow's imsak

    private RamadanHelper() {
    }

    static boolean isRamadan(HijriDate h) {
        return h.month == 9;
    }

    /** The countdown card is shown only when Ramadan is this many days away or fewer. */
    static final int COUNTDOWN_WINDOW_DAYS = 100;

    /**
     * Gregorian {year, month(1-12), day} of the next 1 Ramadan (calendar-based, with the user's
     * Hijri offset applied), or null during Ramadan itself.
     */
    static int[] nextRamadanStart(java.util.Calendar today, int hijriOffset) {
        HijriDate h = HijriDate.from(today, hijriOffset);
        if (h.month == 9) return null;
        int targetYear = h.month < 9 ? h.year : h.year + 1;
        return HijriDate.jdnToGregorian(HijriDate.toJdn(targetYear, 9, 1, hijriOffset));
    }

    /** Whole days from {@code today} to the next 1 Ramadan. Returns 0 during Ramadan itself. */
    static int daysUntilRamadan(java.util.Calendar today, int hijriOffset) {
        int[] g = nextRamadanStart(today, hijriOffset);
        if (g == null) return 0;
        return HijriDate.gregorianToJdn(g[0], g[1], g[2]) - HijriDate.jdnOf(today);
    }

    static long imsak(long fajrMs) {
        return fajrMs - IMSAK_MINUTES * 60_000L;
    }

    /** Returns {state, targetMs}: what we are counting down to right now. */
    static long[] nextEvent(long nowMs, long imsakToday, long maghribToday, long imsakTomorrow) {
        if (nowMs < imsakToday) return new long[]{STATE_BEFORE_IMSAK, imsakToday};
        if (nowMs < maghribToday) return new long[]{STATE_FASTING, maghribToday};
        return new long[]{STATE_AFTER_IFTAR, imsakTomorrow};
    }
}
