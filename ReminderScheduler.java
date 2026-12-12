package com.deendaily.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

/**
 * Schedules ONE alarm: the next adhkar reminder (morning / evening / before sleep) or fasting
 * reminder. When it fires, ReminderReceiver shows it and schedules the next one.
 */
final class ReminderScheduler {

    static final String EXTRA_KIND = "reminder_kind";
    static final String EXTRA_TIME = "reminder_time";
    static final int MORNING = 0, EVENING = 1, SLEEP = 2, FASTING = 3;
    private static final int REQUEST_CODE = 1002;

    private ReminderScheduler() {
    }

    static void scheduleNext(Context ctx) {
        Context c = ctx.getApplicationContext();
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        Intent intent = new Intent(c, ReminderReceiver.class);
        boolean adhkar = Prefs.isAdhkarReminders(c);
        boolean fast = Prefs.isFastReminders(c);
        if (!adhkar && !fast) {
            am.cancel(pending(c, intent));
            return;
        }

        boolean hasLoc = Prefs.hasLocation(c);
        PrayerTimeCalculator calc = Prefs.calculator(c);
        double lat = hasLoc ? Prefs.getLat(c) : 0;
        double lng = hasLoc ? Prefs.getLng(c) : 0;
        int hijriOffset = Prefs.getHijriOffset(c);
        long now = System.currentTimeMillis();

        int bestKind = -1;
        long bestTime = 0;
        for (int d = 0; d < 10 && bestKind < 0; d++) {
            Calendar day = Calendar.getInstance();
            day.add(Calendar.DAY_OF_YEAR, d);
            long[] times = hasLoc ? calc.timesFor(day, lat, lng) : null;

            if (adhkar) {
                for (int kind = MORNING; kind <= SLEEP; kind++) {
                    long t = adhkarTime(kind, day, times);
                    if (t > now && (bestKind < 0 || t < bestTime)) {
                        bestKind = kind;
                        bestTime = t;
                    }
                }
            }
            if (fast) {
                Calendar tomorrow = (Calendar) day.clone();
                tomorrow.add(Calendar.DAY_OF_YEAR, 1);
                if (HijriDate.from(tomorrow, hijriOffset).fastingReason() != HijriDate.FAST_NONE) {
                    long t = at(day, 20, 0);
                    if (t > now && (bestKind < 0 || t < bestTime)) {
                        bestKind = FASTING;
                        bestTime = t;
                    }
                }
            }
        }

        if (bestKind < 0) {
            am.cancel(pending(c, intent));
            return;
        }

        intent.putExtra(EXTRA_KIND, bestKind);
        intent.putExtra(EXTRA_TIME, bestTime);
        PendingIntent pi = pending(c, intent);
        // Reminders don't need to-the-second accuracy, so no exact-alarm permission is used.
        if (Build.VERSION.SDK_INT >= 23) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, bestTime, pi);
        } else {
            am.set(AlarmManager.RTC_WAKEUP, bestTime, pi);
        }
    }

    /** Morning = sunrise, evening = 30 min before Maghrib, sleep = 90 min after Isha. */
    private static long adhkarTime(int kind, Calendar day, long[] times) {
        if (times != null) {
            switch (kind) {
                case MORNING:
                    return times[PrayerTimeCalculator.SUNRISE];
                case EVENING:
                    return times[PrayerTimeCalculator.MAGHRIB] - 30 * 60 * 1000L;
                default:
                    return times[PrayerTimeCalculator.ISHA] + 90 * 60 * 1000L;
            }
        }
        switch (kind) {
            case MORNING:
                return at(day, 6, 0);
            case EVENING:
                return at(day, 17, 30);
            default:
                return at(day, 22, 0);
        }
    }

    private static long at(Calendar day, int hour, int minute) {
        Calendar c = (Calendar) day.clone();
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private static PendingIntent pending(Context c, Intent intent) {
        return PendingIntent.getBroadcast(c, REQUEST_CODE, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
