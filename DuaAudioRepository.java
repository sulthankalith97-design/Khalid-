package com.deendaily.app;

import java.util.Locale;

/**
 * Quranic duas streamed ayah-by-ayah (everyayah.com, Mishary Alafasy).
 * Each file is the full recitation of that one ayah.
 *
 * To add a dua: add a line to ALL with (title, surah, ayah). To use another source for a
 * non-Quranic dua, use the constructor that takes a full mp3 URL.
 */
final class DuaAudioRepository {

    private static final String EVERYAYAH = "https://everyayah.com/data/Alafasy_128kbps/";
    static final String RECITER_NAME = "Mishary Alafasy";

    static final class Dua {
        final String title;
        final String reference;
        final String url;
        /** Quran location, used to show Arabic + translation. 0 when the dua is not from the Quran. */
        final int surah;
        final int ayah;

        /** Quranic dua: one ayah from everyayah.com. */
        Dua(String title, int surah, int ayah) {
            this.title = title;
            this.surah = surah;
            this.ayah = ayah;
            this.reference = "Quran " + surah + ":" + ayah;
            this.url = EVERYAYAH + String.format(Locale.US, "%03d%03d.mp3", surah, ayah);
        }

        /** Any other dua with its own direct mp3 link. */
        Dua(String title, String reference, String url) {
            this.title = title;
            this.surah = 0;
            this.ayah = 0;
            this.reference = reference;
            this.url = url;
        }
    }

    private static final Dua[] ALL = {
            new Dua("Good in this world and the Hereafter", 2, 201),
            new Dua("Do not burden us beyond what we can bear", 2, 286),
            new Dua("Do not let our hearts deviate", 3, 8),
            new Dua("Forgive our sins and make our feet firm", 3, 147),
            new Dua("Our Lord, we have wronged ourselves", 7, 23),
            new Dua("Allah is sufficient for me", 9, 129),
            new Dua("Keep me steadfast in prayer", 14, 40),
            new Dua("Forgive me, my parents and the believers", 14, 41),
            new Dua("Mercy upon my parents", 17, 24),
            new Dua("Grant us mercy and guide us rightly", 18, 10),
            new Dua("My Lord, increase me in knowledge", 20, 114),
            new Dua("The dua of Yunus (AS)", 21, 87),
            new Dua("Forgive and have mercy", 23, 118),
            new Dua("Righteous spouses and children", 25, 74),
            new Dua("Forgive us and our brothers in faith", 59, 10),
            new Dua("Perfect our light for us", 66, 8),
    };

    private DuaAudioRepository() {
    }

    static int count() {
        return ALL.length;
    }

    static Dua get(int index) {
        return ALL[Math.max(0, Math.min(ALL.length - 1, index))];
    }
}
