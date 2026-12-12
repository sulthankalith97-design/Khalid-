package com.deendaily.app;

import android.content.Context;

/** Picks English / Tamil / both for content (verses, adhkar, meanings) from the user's choice. */
final class Lang {

    static final int EN = 0, TA = 1, BOTH = 2;

    private Lang() {
    }

    static boolean showsTamil(Context c) {
        int l = Prefs.getContentLang(c);
        return l == TA || l == BOTH;
    }

    static String pick(Context c, String en, String ta) {
        return pick(c, en, ta, "\n");
    }

    static String pick(Context c, String en, String ta, String separator) {
        int l = Prefs.getContentLang(c);
        boolean hasTa = ta != null && !ta.isEmpty();
        if (l == TA && hasTa) return ta;
        if (l == BOTH && hasTa) return en + separator + ta;
        return en;
    }
}
