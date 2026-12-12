package com.deendaily.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Small wrapper around SharedPreferences so every screen reads/writes settings the same way. */
public final class Prefs {

    private static final String FILE = "deendaily_prefs";
    private static final String KEY_LAT = "lat";
    private static final String KEY_LNG = "lng";
    private static final String KEY_PLACE = "place";
    private static final String KEY_METHOD = "method";
    private static final String KEY_HANAFI = "hanafi";
    private static final String KEY_AZAN = "azan_enabled";
    private static final String KEY_THEME = "theme"; // 0 = system, 1 = light, 2 = dark
    private static final String KEY_FAVORITES = "favorites";
    private static final String KEY_TASBEEH_COUNT = "tasbeeh_count_";
    private static final String KEY_TASBEEH_TARGET = "tasbeeh_target";
    private static final String KEY_TASBEEH_DHIKR = "tasbeeh_dhikr";

    private Prefs() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    // ---- Location ----

    public static boolean hasLocation(Context c) {
        SharedPreferences p = sp(c);
        return p.contains(KEY_LAT) && p.contains(KEY_LNG);
    }

    public static double getLat(Context c) {
        return Double.longBitsToDouble(sp(c).getLong(KEY_LAT, 0));
    }

    public static double getLng(Context c) {
        return Double.longBitsToDouble(sp(c).getLong(KEY_LNG, 0));
    }

    /** Saved place name, or null if none. */
    public static String getPlace(Context c) {
        return sp(c).getString(KEY_PLACE, null);
    }

    public static void setLocation(Context c, double lat, double lng, String place) {
        sp(c).edit()
                .putLong(KEY_LAT, Double.doubleToRawLongBits(lat))
                .putLong(KEY_LNG, Double.doubleToRawLongBits(lng))
                .putString(KEY_PLACE, place)
                .apply();
    }

    public static void setPlaceName(Context c, String place) {
        sp(c).edit().putString(KEY_PLACE, place).apply();
    }

    // ---- Calculation settings ----

    public static int getMethod(Context c) {
        return sp(c).getInt(KEY_METHOD, PrayerTimeCalculator.METHOD_MWL);
    }

    public static void setMethod(Context c, int method) {
        sp(c).edit().putInt(KEY_METHOD, method).apply();
    }

    public static boolean isHanafi(Context c) {
        return sp(c).getBoolean(KEY_HANAFI, false);
    }

    public static void setHanafi(Context c, boolean hanafi) {
        sp(c).edit().putBoolean(KEY_HANAFI, hanafi).apply();
    }

    /** Custom Fajr angle in degrees below the horizon (used when the method is Custom). */
    public static float getCustomFajr(Context c) {
        return clampAngle(sp(c).getFloat("custom_fajr", (float) PrayerTimeCalculator.DEFAULT_CUSTOM_FAJR));
    }

    public static void setCustomFajr(Context c, float angle) {
        sp(c).edit().putFloat("custom_fajr", clampAngle(angle)).apply();
    }

    /** Custom Isha angle in degrees below the horizon (used when the method is Custom). */
    public static float getCustomIsha(Context c) {
        return clampAngle(sp(c).getFloat("custom_isha", (float) PrayerTimeCalculator.DEFAULT_CUSTOM_ISHA));
    }

    public static void setCustomIsha(Context c, float angle) {
        sp(c).edit().putFloat("custom_isha", clampAngle(angle)).apply();
    }

    private static float clampAngle(float a) {
        return (float) Math.max(PrayerTimeCalculator.CUSTOM_ANGLE_MIN,
                Math.min(PrayerTimeCalculator.CUSTOM_ANGLE_MAX, a));
    }

    public static PrayerTimeCalculator calculator(Context c) {
        int[] adj = new int[6];
        for (int i = 0; i < 6; i++) adj[i] = getAdjust(c, i);
        int method = getMethod(c);
        if (method < 0 || method > PrayerTimeCalculator.METHOD_MAX) method = PrayerTimeCalculator.METHOD_MWL;
        return PrayerTimeCalculator.create(method, isHanafi(c), getCustomFajr(c), getCustomIsha(c))
                .withAdjustments(adj)
                .withHijriOffset(getHijriOffset(c));
    }

    /**
     * Manual correction (minutes, -15..+15) for one time, to match the local mosque / authority.
     * Dhuhr defaults to +2 because adhan is normally given a couple of minutes after solar noon.
     */
    public static int getAdjust(Context c, int index) {
        int def = index == PrayerTimeCalculator.DHUHR ? 2 : 0;
        return sp(c).getInt("adjust_" + index, def);
    }

    public static void setAdjust(Context c, int index, int minutes) {
        sp(c).edit().putInt("adjust_" + index, Math.max(-15, Math.min(15, minutes))).apply();
    }

    // ---- Appearance ----

    public static int getTheme(Context c) {
        int t = sp(c).getInt(KEY_THEME, 2);
        return (t < 0 || t > 2) ? 2 : t;
    }

    public static void setTheme(Context c, int theme) {
        sp(c).edit().putInt(KEY_THEME, theme).apply();
    }

    /** Maps the saved choice to an AppCompatDelegate night mode. */
    public static int nightMode(Context c) {
        switch (getTheme(c)) {
            case 1:
                return androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO;
            case 2:
                return androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES;
            default:
                return androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
    }

    // ---- Favorites (verses / hadith, stored by their reference text) ----

    /** Returns a copy, safe to modify. */
    public static Set<String> getFavorites(Context c) {
        return new HashSet<>(sp(c).getStringSet(KEY_FAVORITES, new HashSet<String>()));
    }

    public static boolean isFavorite(Context c, String key) {
        return getFavorites(c).contains(key);
    }

    /** Adds or removes the key. Returns true if it is now a favorite. */
    public static boolean toggleFavorite(Context c, String key) {
        Set<String> favs = getFavorites(c);
        boolean now;
        if (favs.contains(key)) {
            favs.remove(key);
            now = false;
        } else {
            favs.add(key);
            now = true;
        }
        sp(c).edit().putStringSet(KEY_FAVORITES, favs).apply();
        return now;
    }

    // ---- Tasbeeh ----

    public static int getTasbeehCount(Context c, int dhikr) {
        return sp(c).getInt(KEY_TASBEEH_COUNT + dhikr, 0);
    }

    public static void setTasbeehCount(Context c, int dhikr, int count) {
        sp(c).edit().putInt(KEY_TASBEEH_COUNT + dhikr, count).apply();
    }

    /** 0 = no target. */
    public static int getTasbeehTarget(Context c) {
        return sp(c).getInt(KEY_TASBEEH_TARGET, 33);
    }

    public static void setTasbeehTarget(Context c, int target) {
        sp(c).edit().putInt(KEY_TASBEEH_TARGET, target).apply();
    }

    public static int getTasbeehDhikr(Context c) {
        return sp(c).getInt(KEY_TASBEEH_DHIKR, 0);
    }

    public static void setTasbeehDhikr(Context c, int dhikr) {
        sp(c).edit().putInt(KEY_TASBEEH_DHIKR, dhikr).apply();
    }

    // ---- Notifications ----

    public static boolean isAzanEnabled(Context c) {
        return sp(c).getBoolean(KEY_AZAN, false);
    }

    public static void setAzanEnabled(Context c, boolean enabled) {
        sp(c).edit().putBoolean(KEY_AZAN, enabled).apply();
    }

    /** Chosen adhan sound key: a res/raw name ("adhan", "adhan_2" ...), "default" or "silent". */
    public static String getAdhanSound(Context c) {
        return sp(c).getString("adhan_sound", "adhan");
    }

    public static void setAdhanSound(Context c, String key) {
        sp(c).edit().putString("adhan_sound", key).apply();
    }

    /** Per-prayer switch (index = PrayerTimeCalculator.FAJR ... ISHA). On by default. */
    public static boolean isPrayerNotifEnabled(Context c, int prayerIndex) {
        return sp(c).getBoolean("notif_" + prayerIndex, true);
    }

    public static void setPrayerNotifEnabled(Context c, int prayerIndex, boolean enabled) {
        sp(c).edit().putBoolean("notif_" + prayerIndex, enabled).apply();
    }

    // ---- Content language (verses, adhkar, meanings): 0 = English, 1 = Tamil, 2 = both ----

    public static int getContentLang(Context c) {
        int l = sp(c).getInt("content_lang", 0);
        return (l < 0 || l > 2) ? 0 : l;
    }

    public static void setContentLang(Context c, int lang) {
        sp(c).edit().putInt("content_lang", lang).apply();
    }

    // ---- Verse card language: en, ta, both, hi, bn, ur, ml ----

    private static final String[] VERSE_LANG_CODES = {"en", "ta", "both", "hi", "bn", "ur", "ml"};

    /** Language of the home verse card. Until the user picks one, follows the content language. */
    public static String getVerseLangCode(Context c) {
        String saved = sp(c).getString("verse_lang", null);
        if (saved != null) {
            for (String code : VERSE_LANG_CODES) {
                if (code.equals(saved)) return saved;
            }
        }
        int l = getContentLang(c);
        return l == 1 ? "ta" : (l == 2 ? "both" : "en");
    }

    public static void setVerseLangCode(Context c, String code) {
        sp(c).edit().putString("verse_lang", code).apply();
    }

    // ---- Home warning banners the user dismissed (shown again after 7 days) ----

    private static final long BANNER_SNOOZE_MS = 7L * 24 * 60 * 60 * 1000;

    public static boolean isBannerDismissed(Context c, String key) {
        long t = sp(c).getLong("banner_dismissed_" + key, 0);
        return t > 0 && System.currentTimeMillis() - t < BANNER_SNOOZE_MS;
    }

    public static void dismissBanner(Context c, String key) {
        sp(c).edit().putLong("banner_dismissed_" + key, System.currentTimeMillis()).apply();
    }


    // ---- Country (first-launch setup): "IN", "LK" or "OTHER"; null until the user has chosen ----

    public static boolean isCountrySet(Context c) {
        return sp(c).getString("country", null) != null;
    }

    public static String getCountry(Context c) {
        return sp(c).getString("country", "OTHER");
    }

    public static void setCountry(Context c, String code) {
        sp(c).edit().putString("country", code).apply();
    }

    // ---- Dates ----

    /** "yyyyMMdd" key for a calendar day. */
    public static String dayKey(Calendar cal) {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(cal.getTime());
    }

    // ---- Prayer tracker (which of the 5 prayers were prayed on a day) ----

    /** Indices use PrayerTimeCalculator constants (FAJR, DHUHR, ASR, MAGHRIB, ISHA). */
    public static Set<Integer> getPrayed(Context c, String dayKey) {
        Set<String> raw = sp(c).getStringSet("prayed_" + dayKey, new HashSet<String>());
        Set<Integer> out = new HashSet<>();
        for (String s : raw) {
            try {
                out.add(Integer.parseInt(s));
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    public static void setPrayed(Context c, String dayKey, int prayerIndex, boolean prayed) {
        Set<String> raw = new HashSet<>(sp(c).getStringSet("prayed_" + dayKey, new HashSet<String>()));
        if (prayed) raw.add(String.valueOf(prayerIndex)); else raw.remove(String.valueOf(prayerIndex));
        sp(c).edit().putStringSet("prayed_" + dayKey, raw).apply();
    }

    // ---- Tasbeeh extras ----

    public static boolean isTasbeehVibrate(Context c) {
        return sp(c).getBoolean("tasbeeh_vibrate", true);
    }

    public static void setTasbeehVibrate(Context c, boolean on) {
        sp(c).edit().putBoolean("tasbeeh_vibrate", on).apply();
    }

    /** After-prayer mode: SubhanAllah 33, Alhamdulillah 33, Allahu Akbar 34. */
    public static boolean isTasbeehSequence(Context c) {
        return sp(c).getBoolean("tasbeeh_seq", false);
    }

    public static void setTasbeehSequence(Context c, boolean on) {
        sp(c).edit().putBoolean("tasbeeh_seq", on).apply();
    }

    public static int getSeqStage(Context c) {
        return sp(c).getInt("tasbeeh_seq_stage", 0);
    }

    public static int getSeqCount(Context c) {
        return sp(c).getInt("tasbeeh_seq_count", 0);
    }

    public static void setSeqProgress(Context c, int stage, int count) {
        sp(c).edit().putInt("tasbeeh_seq_stage", stage).putInt("tasbeeh_seq_count", count).apply();
    }

    /** Total taps on a given day (all dhikr together). */
    public static int getTasbeehDayTotal(Context c, String dayKey) {
        return sp(c).getInt("tt_" + dayKey, 0);
    }

    public static void addTasbeehToday(Context c, int n) {
        String key = "tt_" + dayKey(Calendar.getInstance());
        sp(c).edit().putInt(key, sp(c).getInt(key, 0) + n).apply();
    }

    // ---- Reminders / Hijri ----

    public static boolean isAdhkarReminders(Context c) {
        return sp(c).getBoolean("adhkar_reminders", false);
    }

    public static void setAdhkarReminders(Context c, boolean on) {
        sp(c).edit().putBoolean("adhkar_reminders", on).apply();
    }

    public static boolean isFastReminders(Context c) {
        return sp(c).getBoolean("fast_reminders", false);
    }

    public static void setFastReminders(Context c, boolean on) {
        sp(c).edit().putBoolean("fast_reminders", on).apply();
    }

    /** Hijri date correction in days (-2..+2) to match the local moon sighting. */
    public static int getHijriOffset(Context c) {
        return sp(c).getInt("hijri_offset", 0);
    }

    public static void setHijriOffset(Context c, int days) {
        sp(c).edit().putInt("hijri_offset", Math.max(-2, Math.min(2, days))).apply();
    }
}
