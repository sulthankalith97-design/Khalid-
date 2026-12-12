package com.deendaily.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

/** Schedules ONE alarm: the next enabled prayer. When it fires, the receiver schedules the next. */
final class AzanScheduler {

    static final String EXTRA_PRAYER = "prayer_index";
    static final String EXTRA_TIME = "prayer_time";
    private static final int REQUEST_CODE = 1001;

    /** Prayers that can notify (sunrise is not a prayer). */
    static final int[] PRAYERS = {
            PrayerTimeCalculator.FAJR, PrayerTimeCalculator.DHUHR, PrayerTimeCalculator.ASR,
            PrayerTimeCalculator.MAGHRIB, PrayerTimeCalculator.ISHA
    };

    private AzanScheduler() {
    }

    static void scheduleNext(Context ctx) {
        Context c = ctx.getApplicationContext();
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        Intent intent = new Intent(c, AlarmReceiver.class);

        if (!Prefs.isAzanEnabled(c) || !Prefs.hasLocation(c)) {
            cancel(c, am, intent);
            return;
        }

        PrayerTimeCalculator calc = Prefs.calculator(c);
        double lat = Prefs.getLat(c);
        double lng = Prefs.getLng(c);
        long now = System.currentTimeMillis();

        int bestIndex = -1;
        long bestTime = 0;
        for (int d = 0; d < 3 && bestIndex < 0; d++) {
            Calendar day = Calendar.getInstance();
            day.add(Calendar.DAY_OF_YEAR, d);
            long[] times = calc.timesFor(day, lat, lng);
            if (times == null) continue;
            for (int idx : PRAYERS) {
                if (!Prefs.isPrayerNotifEnabled(c, idx)) continue;
                if (times[idx] > now && (bestIndex < 0 || times[idx] < bestTime)) {
                    bestIndex = idx;
                    bestTime = times[idx];
                }
            }
        }

        if (bestIndex < 0) {
            cancel(c, am, intent);
            return;
        }

        intent.putExtra(EXTRA_PRAYER, bestIndex);
        intent.putExtra(EXTRA_TIME, bestTime);
        PendingIntent pi = PendingIntent.getBroadcast(c, REQUEST_CODE, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        try {
            // setAlarmClock: exact, works in Doze, needs no exact-alarm permission,
            // and survives OEM battery savers much better than setExact*.
            PendingIntent showPi = PendingIntent.getActivity(c, 1002,
                    new Intent(c, MainActivity.class),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(bestTime, showPi), pi);
        } catch (SecurityException e) {
            am.set(AlarmManager.RTC_WAKEUP, bestTime, pi);
        }
    }

    private static void cancel(Context c, AlarmManager am, Intent intent) {
        PendingIntent pi = PendingIntent.getBroadcast(c, REQUEST_CODE, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
    }
}
