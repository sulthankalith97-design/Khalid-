package com.deendaily.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Alarms are cleared on reboot / app update / clock or time zone change, so schedule again. */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        AzanScheduler.scheduleNext(context);
        ReminderScheduler.scheduleNext(context);
        PrayerWidgetProvider.updateAll(context);
    }
}
