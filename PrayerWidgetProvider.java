package com.deendaily.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Set;

/** Home screen widget: next prayer, its time, today's Hijri date and prayers ticked so far. */
public class PrayerWidgetProvider extends AppWidgetProvider {

    static final String ACTION_REFRESH = "com.deendaily.app.WIDGET_REFRESH";
    private static final int REFRESH_REQUEST = 3001;
    private static final long MAX_REFRESH_GAP_MS = 30 * 60 * 1000L;

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        RemoteViews views = build(context);
        for (int id : appWidgetIds) manager.updateAppWidget(id, views);
        scheduleRefresh(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent != null && ACTION_REFRESH.equals(intent.getAction())) {
            updateAll(context);
        } else {
            super.onReceive(context, intent);
        }
    }

    @Override
    public void onDisabled(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(refreshIntent(context));
    }

    /** Redraws every placed widget (no-op if none). */
    static void updateAll(Context ctx) {
        Context c = ctx.getApplicationContext();
        AppWidgetManager mgr = AppWidgetManager.getInstance(c);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(c, PrayerWidgetProvider.class));
        if (ids == null || ids.length == 0) return;
        RemoteViews views = build(c);
        for (int id : ids) mgr.updateAppWidget(id, views);
        scheduleRefresh(c);
    }

    private static RemoteViews build(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_prayer);

        NextPrayer next = NextPrayer.find(c);
        if (next == null) {
            v.setTextViewText(R.id.widgetName, c.getString(R.string.app_name));
            v.setTextViewText(R.id.widgetTime, c.getString(R.string.widget_set_location));
        } else {
            DateFormat tf = android.text.format.DateFormat.getTimeFormat(c);
            v.setTextViewText(R.id.widgetName, c.getString(PrayerNames.RES[next.index]));
            v.setTextViewText(R.id.widgetTime, tf.format(new Date(next.timeMs)));
        }

        Calendar today = Calendar.getInstance();
        HijriDate h = HijriDate.from(today, Prefs.getHijriOffset(c));
        Set<Integer> prayed = Prefs.getPrayed(c, Prefs.dayKey(today));
        String info = h.day + " " + h.monthName(Prefs.getContentLang(c) == Lang.TA)
                + " " + h.year
                + "  ·  " + c.getString(R.string.widget_prayed, prayed.size(), AzanScheduler.PRAYERS.length);
        v.setTextViewText(R.id.widgetInfo, info);

        Intent open = new Intent(c, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.widgetRoot, pi);
        return v;
    }

    private static PendingIntent refreshIntent(Context c) {
        Intent i = new Intent(c, PrayerWidgetProvider.class);
        i.setAction(ACTION_REFRESH);
        return PendingIntent.getBroadcast(c, REFRESH_REQUEST, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Redraw just after the next prayer starts (inexact alarm: no special permission needed). */
    private static void scheduleRefresh(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        long now = System.currentTimeMillis();
        long at = now + MAX_REFRESH_GAP_MS;
        NextPrayer next = NextPrayer.find(c);
        if (next != null && next.timeMs + 1000 < at) at = next.timeMs + 1000;
        am.set(AlarmManager.RTC, at, refreshIntent(c));
    }
}
