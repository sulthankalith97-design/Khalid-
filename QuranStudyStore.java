package com.deendaily.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.LinkedHashSet;
import java.util.Set;

/** Local-only study tools. Keys are stable surah:ayah references. */
final class QuranStudyStore {
    private static final String PREF = "quran_study_v1";
    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }
    static String key(int surah, int ayah) { return surah + ":" + ayah; }
    static boolean isBookmarked(Context c, int s, int a) {
        return prefs(c).getStringSet("bookmarks", new LinkedHashSet<>()).contains(key(s,a));
    }
    static boolean toggleBookmark(Context c, int s, int a) {
        Set<String> values = new LinkedHashSet<>(prefs(c).getStringSet("bookmarks", new LinkedHashSet<>()));
        String k = key(s,a);
        boolean added;
        if (values.contains(k)) { values.remove(k); added = false; }
        else { values.add(k); added = true; }
        prefs(c).edit().putStringSet("bookmarks", values).apply();
        return added;
    }
    static Set<String> bookmarks(Context c) {
        return new LinkedHashSet<>(prefs(c).getStringSet("bookmarks", new LinkedHashSet<>()));
    }
    static int highlight(Context c, int s, int a) {
        return prefs(c).getInt("highlight_" + key(s,a), 0);
    }
    static void setHighlight(Context c, int s, int a, int color) {
        prefs(c).edit().putInt("highlight_" + key(s,a), color).apply();
    }
    private QuranStudyStore() {}
}
