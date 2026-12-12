package com.deendaily.app;

import android.content.Context;

import java.util.Calendar;

/** Finds the next prayer (not sunrise) from the saved location and settings. */
final class NextPrayer {

    final int index;
    final long timeMs;

    private NextPrayer(int index, long timeMs) {
        this.index = index;
        this.timeMs = timeMs;
    }

    /** Null when no location is saved or times can't be calculated. */
    static NextPrayer find(Context ctx) {
        Context c = ctx.getApplicationContext();
        if (!Prefs.hasLocation(c)) return null;
        PrayerTimeCalculator calc = Prefs.calculator(c);
        double lat = Prefs.getLat(c);
        double lng = Prefs.getLng(c);
        long now = System.currentTimeMillis();
        for (int d = 0; d < 3; d++) {
            Calendar day = Calendar.getInstance();
            day.add(Calendar.DAY_OF_YEAR, d);
            long[] times = calc.timesFor(day, lat, lng);
            if (times == null) continue;
            for (int idx : AzanScheduler.PRAYERS) {
                if (times[idx] > now) return new NextPrayer(idx, times[idx]);
            }
        }
        return null;
    }
}
