package com.deendaily.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Fires at prayer time: shows the notification, then schedules the next prayer. */
public class AlarmReceiver extends BroadcastReceiver {

    private static final long MAX_LATE_MS = 20 * 60 * 1000L;

    @Override
    public void onReceive(Context context, Intent intent) {
        int prayer = intent.getIntExtra(AzanScheduler.EXTRA_PRAYER, -1);
        long time = intent.getLongExtra(AzanScheduler.EXTRA_TIME, 0);
        long now = System.currentTimeMillis();

        if (prayer >= 0 && Prefs.isAzanEnabled(context) && Prefs.isPrayerNotifEnabled(context, prayer)
                && now - time <= MAX_LATE_MS) {
            NotificationHelper.showPrayer(context, prayer, time);
        }
        AzanScheduler.scheduleNext(context);
        PrayerWidgetProvider.updateAll(context);
    }
}
