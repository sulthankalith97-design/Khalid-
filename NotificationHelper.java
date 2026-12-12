package com.deendaily.app;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;

/** Builds and shows the prayer-time and reminder notifications. */
final class NotificationHelper {

    // A channel's sound cannot change after creation, so every sound gets its own channel.
    // "adhan" keeps the original channel id so existing installs keep working.
    static final String CHANNEL_ID = "prayer_adhan";
    private static final String OLD_CHANNEL_ID = "prayer_times";
    static final String CHANNEL_REMINDERS = "reminders";
    private static final int TEST_ID = 1999;

    static final String SOUND_DEFAULT = "default";
    static final String SOUND_SILENT = "silent";
    /**
     * res/raw files that can be offered as adhan. To add one, drop an mp3 with exactly one of
     * these names into res/raw. "adhan_fajr" (if present) is used automatically for Fajr.
     */
    private static final String[] RAW_SOUNDS = {"adhan", "adhan_2", "adhan_3"};
    private static final String RAW_FAJR = "adhan_fajr";

    private NotificationHelper() {
    }

    static boolean canPostNotifications(Context c) {
        if (Build.VERSION.SDK_INT >= 33) {
            return ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    private static int rawId(Context c, String name) {
        return c.getResources().getIdentifier(name, "raw", c.getPackageName());
    }

    /** Sound keys the user can pick: the raw files that exist, then phone default and silent. */
    static java.util.List<String> availableSounds(Context c) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String k : RAW_SOUNDS) if (rawId(c, k) != 0) out.add(k);
        out.add(SOUND_DEFAULT);
        out.add(SOUND_SILENT);
        return out;
    }

    static String soundLabel(Context c, String key) {
        switch (key) {
            case "adhan":
                return c.getString(R.string.adhan_sound_1);
            case "adhan_2":
                return c.getString(R.string.adhan_sound_2);
            case "adhan_3":
                return c.getString(R.string.adhan_sound_3);
            case SOUND_SILENT:
                return c.getString(R.string.adhan_sound_silent);
            default:
                return c.getString(R.string.adhan_sound_default);
        }
    }

    /** The saved choice, or the first available sound if that file no longer exists. */
    static String selectedSound(Context c) {
        String key = Prefs.getAdhanSound(c);
        return availableSounds(c).contains(key) ? key : availableSounds(c).get(0);
    }

    /** Sound key for one prayer: Fajr gets its own adhan if res/raw/adhan_fajr exists. */
    static String soundKeyFor(Context c, int prayerIndex) {
        String key = selectedSound(c);
        if (prayerIndex == PrayerTimeCalculator.FAJR && rawId(c, RAW_FAJR) != 0
                && !SOUND_DEFAULT.equals(key) && !SOUND_SILENT.equals(key)) {
            return RAW_FAJR;
        }
        return key;
    }

    private static String channelFor(String key) {
        return "adhan".equals(key) ? CHANNEL_ID : "prayer_" + key;
    }

    /** Raw adhan file for the key, or null for "default" / "silent". */
    static Uri soundUri(Context c, String key) {
        if (SOUND_DEFAULT.equals(key) || SOUND_SILENT.equals(key)) return null;
        int id = rawId(c, key);
        if (id == 0) return null;
        return Uri.parse("android.resource://" + c.getPackageName() + "/" + id);
    }

    /** Creates the reminders channel and the channel for the currently selected sound. */
    static void ensureChannel(Context c) {
        ensureSoundChannel(c, selectedSound(c));
    }

    private static void ensureSoundChannel(Context c, String key) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            if (nm == null) return;

            NotificationChannel prayer = new NotificationChannel(
                    channelFor(key), c.getString(R.string.channel_name), NotificationManager.IMPORTANCE_HIGH);
            prayer.setDescription(c.getString(R.string.channel_desc));
            if (SOUND_SILENT.equals(key)) {
                prayer.setSound(null, null);
            } else if (!SOUND_DEFAULT.equals(key)) {
                Uri adhan = soundUri(c, key);
                if (adhan != null) {
                    AudioAttributes attrs = new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build();
                    prayer.setSound(adhan, attrs);
                }
            }
            nm.deleteNotificationChannel(OLD_CHANNEL_ID);
            nm.createNotificationChannel(prayer);

            NotificationChannel reminders = new NotificationChannel(
                    CHANNEL_REMINDERS, c.getString(R.string.reminders_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT);
            reminders.setDescription(c.getString(R.string.reminders_channel_desc));
            nm.createNotificationChannel(reminders);
        }
    }

    /** Notification for a real prayer time. */
    static void showPrayer(Context c, int prayerIndex, long timeMs) {
        if (prayerIndex < 0 || prayerIndex >= PrayerNames.RES.length) return;
        String name = c.getString(PrayerNames.RES[prayerIndex]);
        DateFormat tf = android.text.format.DateFormat.getTimeFormat(c);
        String text = tf.format(new Date(timeMs));
        String place = Prefs.getPlace(c);
        if (place != null && !place.isEmpty()) text += " · " + place;

        Intent open = new Intent(c, MainActivity.class);
        post(c, soundKeyFor(c, prayerIndex), 2000 + prayerIndex, c.getString(R.string.azan_title, name), text,
                open, 0, NotificationCompat.PRIORITY_HIGH);
    }

    /** Adhkar (kind 0-2) or fasting (kind 3) reminder. */
    static void showReminder(Context c, int kind) {
        if (kind == ReminderScheduler.FASTING) {
            Calendar tomorrow = Calendar.getInstance();
            tomorrow.add(Calendar.DAY_OF_YEAR, 1);
            HijriDate h = HijriDate.from(tomorrow, Prefs.getHijriOffset(c));
            String when = h.day + " " + h.monthName(false);
            String whenTa = h.day + " " + h.monthName(true);
            String en;
            String ta;
            switch (h.fastingReason()) {
                case HijriDate.FAST_ARAFAH:
                    en = "Tomorrow is the Day of Arafah (" + when + "). Fasting is recommended for those not on Hajj.";
                    ta = "நாளை அரஃபா நாள் (" + whenTa + "). ஹஜ்ஜில் இல்லாதவர்களுக்கு நோன்பு நோற்பது சுன்னத்.";
                    break;
                case HijriDate.FAST_ASHURA:
                    en = "Tomorrow is " + when + " - a recommended day to fast (Ashura).";
                    ta = "நாளை " + whenTa + " - ஆஷூரா நோன்பு நோற்க ஏற்ற நாள்.";
                    break;
                case HijriDate.FAST_RAMADAN:
                    en = "Tomorrow may be the first day of Ramadan, based on the calendar. Confirm with your local moon-sighting announcement.";
                    ta = "நாளை ரமழானின் முதல் நாளாக இருக்கலாம் (கணக்கீட்டின்படி). உள்ளூர் பிறை அறிவிப்பை உறுதி செய்து கொள்ளுங்கள்.";
                    break;
                default:
                    en = "Tomorrow is " + when + " - Ayyam al-Beedh. Consider fasting.";
                    ta = "நாளை " + whenTa + " - அய்யாமுல் பீள். நோன்பு நோற்க ஏற்ற நாள்.";
                    break;
            }
            Intent open = new Intent(c, HijriCalendarActivity.class);
            post(c, null, 3003, c.getString(R.string.fasting_reminder_title),
                    Lang.pick(c, en, ta, "\n"), open, 13, NotificationCompat.PRIORITY_DEFAULT);
            return;
        }

        int category = kind == ReminderScheduler.MORNING ? AdhkarRepository.MORNING
                : kind == ReminderScheduler.EVENING ? AdhkarRepository.EVENING
                : AdhkarRepository.SLEEP;
        String title = Lang.pick(c,
                AdhkarRepository.CATEGORY_EN[category] + " adhkar",
                AdhkarRepository.CATEGORY_TA[category] + " திக்ர்", " · ");
        String text = Lang.pick(c, "Take a moment to remember Allah.",
                "அல்லாஹ்வை நினைவு கூர ஒரு சில நிமிடங்கள் ஒதுக்குங்கள்.", "\n");
        Intent open = new Intent(c, AdhkarActivity.class);
        open.putExtra(AdhkarActivity.EXTRA_CATEGORY, category);
        post(c, null, 3000 + kind, title, text, open, 10 + kind,
                NotificationCompat.PRIORITY_DEFAULT);
    }

    /** Immediate test notification (from Settings). */
    static void showTest(Context c) {
        post(c, selectedSound(c), TEST_ID, c.getString(R.string.test_title), c.getString(R.string.test_text),
                new Intent(c, MainActivity.class), 0, NotificationCompat.PRIORITY_HIGH);
    }

    /** soundKey == null posts on the reminders channel; otherwise on that adhan sound's channel. */
    @SuppressWarnings("MissingPermission")
    private static void post(Context c, String soundKey, int id, String title, String text,
                             Intent open, int requestCode, int priority) {
        if (!canPostNotifications(c)) return;
        String channel = soundKey == null ? CHANNEL_REMINDERS : channelFor(soundKey);
        ensureChannel(c);
        if (soundKey != null) ensureSoundChannel(c, soundKey);

        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, requestCode, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder b = new NotificationCompat.Builder(c, channel)
                .setSmallIcon(R.drawable.ic_stat_prayer)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(priority)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(pi);

        // Android 7 and below have no channels, so set the sound on the notification itself.
        if (Build.VERSION.SDK_INT < 26 && soundKey != null) {
            if (SOUND_SILENT.equals(soundKey)) {
                b.setSound(null);
            } else {
                Uri adhan = soundUri(c, soundKey);
                if (adhan != null) b.setSound(adhan);
            }
        }

        NotificationManagerCompat.from(c).notify(id, b.build());
    }
}
