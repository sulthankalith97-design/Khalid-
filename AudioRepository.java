package com.deendaily.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

/**
 * Reciters and stream URLs for Surah audio.
 *
 * To add or fix a reciter, edit RECITERS only: base URL must end with "/" and the full-surah
 * files must be named 001.mp3 ... 114.mp3 under it.
 */
final class AudioRepository {

    static final class Reciter {
        final String id;
        final String name;
        final String base;

        Reciter(String id, String name, String base) {
            this.id = id;
            this.name = name;
            this.base = base;
        }
    }

    static final Reciter[] RECITERS = {
            new Reciter("afs", "Mishary Alafasy", "https://server8.mp3quran.net/afs/"),
            new Reciter("basit", "Abdul Basit (Murattal)", "https://server7.mp3quran.net/basit/"),
            new Reciter("sds", "Abdur-Rahman As-Sudais", "https://server11.mp3quran.net/sds/"),
            new Reciter("maher", "Maher Al-Muaiqly", "https://server12.mp3quran.net/maher/"),
            new Reciter("s_gmd", "Saad Al-Ghamdi", "https://server7.mp3quran.net/s_gmd/"),
            new Reciter("husr", "Mahmoud Al-Husary", "https://server13.mp3quran.net/husr/"),
    };

    private static final String PREFS = "deen_audio";
    private static final String KEY_RECITER = "reciter";
    private static final String KEY_ASKED_NOTIF = "asked_notif";

    private AudioRepository() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static Reciter reciter(Context c) {
        String id = sp(c).getString(KEY_RECITER, RECITERS[0].id);
        for (Reciter r : RECITERS) if (r.id.equals(id)) return r;
        return RECITERS[0];
    }

    static int reciterIndex(Context c) {
        Reciter cur = reciter(c);
        for (int i = 0; i < RECITERS.length; i++) if (RECITERS[i] == cur) return i;
        return 0;
    }

    static void setReciter(Context c, int index) {
        index = Math.max(0, Math.min(RECITERS.length - 1, index));
        sp(c).edit().putString(KEY_RECITER, RECITERS[index].id).apply();
    }

    static String url(Context c, int surah) {
        int s = Math.max(1, Math.min(114, surah));
        return reciter(c).base + String.format(Locale.US, "%03d.mp3", s);
    }

    static boolean askedNotificationPermission(Context c) {
        return sp(c).getBoolean(KEY_ASKED_NOTIF, false);
    }

    static void setAskedNotificationPermission(Context c) {
        sp(c).edit().putBoolean(KEY_ASKED_NOTIF, true).apply();
    }
}
