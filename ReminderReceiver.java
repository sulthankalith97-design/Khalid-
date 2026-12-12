package com.deendaily.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Fires at a reminder time: shows the notification, then schedules the next reminder. */
public class ReminderReceiver extends BroadcastReceiver {

    /** Inexact alarms can be late; skip reminders that are far too old to be useful. */
    private static final long MAX_LATE_MS = 90 * 60 * 1000L;

    @Override
    public void onReceive(Context context, Intent intent) {
        int kind = intent.getIntExtra(ReminderScheduler.EXTRA_KIND, -1);
        long time = intent.getLongExtra(ReminderScheduler.EXTRA_TIME, 0);
        long now = System.currentTimeMillis();

        boolean enabled = kind == ReminderScheduler.FASTING
                ? Prefs.isFastReminders(context) : Prefs.isAdhkarReminders(context);
        if (kind >= 0 && enabled && now - time <= MAX_LATE_MS) {
            NotificationHelper.showReminder(context, kind);
        }
        ReminderScheduler.scheduleNext(context);
    }
}
