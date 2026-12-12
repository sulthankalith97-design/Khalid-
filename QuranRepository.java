package com.deendaily.app;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AlertDialog;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Quran text + translations, read from assets/quran/*.txt in Tanzil format: surah|ayah|text.
 * quran.txt is the Arabic text; en.txt, ta.txt ... are translations (only those present are offered).
 */
final class QuranRepository {

    static final String NONE = "none";

    static final class Edition {
        final String code;
        final String nativeName;
        final String englishName;
        final boolean rtl;

        Edition(String code, String nativeName, String englishName, boolean rtl) {
            this.code = code;
            this.nativeName = nativeName;
            this.englishName = englishName;
            this.rtl = rtl;
        }
    }

    /** Language codes match the file names in assets/quran (ta.txt, en.txt ...). */
    static final Edition[] EDITIONS = {
            new Edition("ta", "\u0BA4\u0BAE\u0BBF\u0BB4\u0BCD", "Tamil", false),
            new Edition("en", "English", "English", false),
            new Edition("hi", "\u0939\u093F\u0928\u094D\u0926\u0940", "Hindi", false),
            new Edition("bn", "\u09AC\u09BE\u0982\u09B2\u09BE", "Bengali", false),
            new Edition("ur", "\u0627\u0631\u062F\u0648", "Urdu", true),
            new Edition("ml", "\u0D2E\u0D32\u0D2F\u0D3E\u0D33\u0D02", "Malayalam", false),
            new Edition("gu", "\u0A97\u0AC1\u0A9C\u0AB0\u0ABE\u0AA4\u0AC0", "Gujarati", false),
            new Edition("kn", "\u0C95\u0CA8\u0CCD\u0CA8\u0CA1", "Kannada", false),
            new Edition("si", "\u0DC3\u0DD2\u0D82\u0DC4\u0DBD", "Sinhala", false),
            new Edition("as", "\u0985\u09B8\u09AE\u09C0\u09AF\u09BC\u09BE", "Assamese", false)
    };

    private static final String[] SURAH_NAMES = {
            "Al-Fatihah",
            "Al-Baqarah",
            "Ali 'Imran",
            "An-Nisa",
            "Al-Ma'idah",
            "Al-An'am",
            "Al-A'raf",
            "Al-Anfal",
            "At-Tawbah",
            "Yunus",
            "Hud",
            "Yusuf",
            "Ar-Ra'd",
            "Ibrahim",
            "Al-Hijr",
            "An-Nahl",
            "Al-Isra",
            "Al-Kahf",
            "Maryam",
            "Ta-Ha",
            "Al-Anbiya",
            "Al-Hajj",
            "Al-Mu'minun",
            "An-Nur",
            "Al-Furqan",
            "Ash-Shu'ara",
            "An-Naml",
            "Al-Qasas",
            "Al-'Ankabut",
            "Ar-Rum",
            "Luqman",
            "As-Sajdah",
            "Al-Ahzab",
            "Saba",
            "Fatir",
            "Ya-Sin",
            "As-Saffat",
            "Sad",
            "Az-Zumar",
            "Ghafir",
            "Fussilat",
            "Ash-Shura",
            "Az-Zukhruf",
            "Ad-Dukhan",
            "Al-Jathiyah",
            "Al-Ahqaf",
            "Muhammad",
            "Al-Fath",
            "Al-Hujurat",
            "Qaf",
            "Adh-Dhariyat",
            "At-Tur",
            "An-Najm",
            "Al-Qamar",
            "Ar-Rahman",
            "Al-Waqi'ah",
            "Al-Hadid",
            "Al-Mujadilah",
            "Al-Hashr",
            "Al-Mumtahanah",
            "As-Saff",
            "Al-Jumu'ah",
            "Al-Munafiqun",
            "At-Taghabun",
            "At-Talaq",
            "At-Tahrim",
            "Al-Mulk",
            "Al-Qalam",
            "Al-Haqqah",
            "Al-Ma'arij",
            "Nuh",
            "Al-Jinn",
            "Al-Muzzammil",
            "Al-Muddaththir",
            "Al-Qiyamah",
            "Al-Insan",
            "Al-Mursalat",
            "An-Naba",
            "An-Nazi'at",
            "'Abasa",
            "At-Takwir",
            "Al-Infitar",
            "Al-Mutaffifin",
            "Al-Inshiqaq",
            "Al-Buruj",
            "At-Tariq",
            "Al-A'la",
            "Al-Ghashiyah",
            "Al-Fajr",
            "Al-Balad",
            "Ash-Shams",
            "Al-Layl",
            "Ad-Duha",
            "Ash-Sharh",
            "At-Tin",
            "Al-'Alaq",
            "Al-Qadr",
            "Al-Bayyinah",
            "Az-Zalzalah",
            "Al-'Adiyat",
            "Al-Qari'ah",
            "At-Takathur",
            "Al-'Asr",
            "Al-Humazah",
            "Al-Fil",
            "Quraysh",
            "Al-Ma'un",
            "Al-Kawthar",
            "Al-Kafirun",
            "An-Nasr",
            "Al-Masad",
            "Al-Ikhlas",
            "Al-Falaq",
            "An-Nas"
    };

    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
    private static volatile List<List<String>> arabic;
    private static volatile List<List<String>> trans;
    private static volatile String transCode;

    private QuranRepository() {
    }

    // ---------- names ----------

    static String surahName(int surah) {
        return SURAH_NAMES[Math.max(1, Math.min(114, surah)) - 1];
    }

    static Edition edition(String code) {
        for (Edition e : EDITIONS) if (e.code.equals(code)) return e;
        return null;
    }

    // ---------- which files exist ----------

    private static Set<String> files(Context c) {
        try {
            String[] l = c.getAssets().list("quran");
            if (l != null) return new HashSet<>(Arrays.asList(l));
        } catch (IOException ignored) {
        }
        return new HashSet<>();
    }

    static boolean hasArabic(Context c) {
        return files(c).contains("quran.txt");
    }

    static List<Edition> available(Context c) {
        Set<String> f = files(c);
        List<Edition> out = new ArrayList<>();
        for (Edition e : EDITIONS) if (f.contains(e.code + ".txt")) out.add(e);
        return out;
    }

    // ---------- preferences ----------

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("quran_prefs", Context.MODE_PRIVATE);
    }

    /** Saved translation language, or the first available one, or NONE (Arabic only). */
    static String getLang(Context c) {
        String v = sp(c).getString("lang", null);
        if (NONE.equals(v)) return NONE;
        List<Edition> av = available(c);
        if (v != null) for (Edition e : av) if (e.code.equals(v)) return v;
        for (Edition e : av) if (e.code.equals("en")) return "en";
        return av.isEmpty() ? NONE : av.get(0).code;
    }

    static void setLang(Context c, String code) {
        sp(c).edit().putString("lang", code).apply();
    }

    static int getArabicSp(Context c) {
        return sp(c).getInt("arabic_sp", 26);
    }

    static void setArabicSp(Context c, int v) {
        sp(c).edit().putInt("arabic_sp", Math.max(18, Math.min(44, v))).apply();
    }

    static void setLastRead(Context c, int surah, int pos) {
        sp(c).edit().putInt("last_surah", surah).putInt("last_pos", pos).apply();
    }

    static int getLastSurah(Context c) {
        return sp(c).getInt("last_surah", 0);
    }

    static int getLastPos(Context c) {
        return sp(c).getInt("last_pos", 0);
    }

    static String pillLabel(Context c, String code) {
        Edition e = edition(code);
        return e != null ? e.nativeName : c.getString(R.string.quran_arabic_short);
    }

    /** Language chooser dialog; onPicked runs after the choice is saved. */
    static void pickEdition(final Activity a, final Runnable onPicked) {
        List<Edition> av = available(a);
        final String[] codes = new String[av.size() + 1];
        String[] labels = new String[av.size() + 1];
        codes[0] = NONE;
        labels[0] = a.getString(R.string.quran_arabic_only);
        String cur = getLang(a);
        int checked = 0;
        for (int i = 0; i < av.size(); i++) {
            Edition e = av.get(i);
            codes[i + 1] = e.code;
            labels[i + 1] = e.nativeName.equals(e.englishName) ? e.nativeName
                    : e.nativeName + "  \u00B7  " + e.englishName;
            if (e.code.equals(cur)) checked = i + 1;
        }
        new AlertDialog.Builder(a)
                .setTitle(R.string.quran_language)
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    setLang(a, codes[which]);
                    d.dismiss();
                    onPicked.run();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    // ---------- loading ----------

    /** Parses a Tanzil file into out[surah][ayah-1]. Lines starting with # and blank lines are skipped. */
    private static List<List<String>> parse(Context c, String file) throws IOException {
        List<List<String>> out = new ArrayList<>(115);
        for (int i = 0; i <= 114; i++) out.add(new ArrayList<String>());
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                c.getAssets().open("quran/" + file), StandardCharsets.UTF_8), 64 * 1024)) {
            String line;
            boolean first = true;
            while ((line = r.readLine()) != null) {
                if (first) {
                    first = false;
                    if (!line.isEmpty() && line.charAt(0) == '\uFEFF') line = line.substring(1);
                }
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                int a = line.indexOf('|');
                if (a < 0) continue;
                int b = line.indexOf('|', a + 1);
                if (b < 0) continue;
                int s;
                int v;
                try {
                    s = Integer.parseInt(line.substring(0, a).trim());
                    v = Integer.parseInt(line.substring(a + 1, b).trim());
                } catch (NumberFormatException e) {
                    continue;
                }
                if (s < 1 || s > 114 || v < 1) continue;
                List<String> list = out.get(s);
                while (list.size() < v) list.add("");
                list.set(v - 1, line.substring(b + 1).trim());
            }
        }
        return out;
    }

    /** Loads the Arabic text (once) and the translation for `code` off the main thread, then runs done on it. */
    static void load(final Activity act, final String code, final Runnable done) {
        final Context app = act.getApplicationContext();
        EXEC.execute(() -> {
            if (arabic == null) {
                try {
                    arabic = parse(app, "quran.txt");
                } catch (IOException | RuntimeException e) {
                    arabic = null;
                }
            }
            List<List<String>> t = null;
            if (!NONE.equals(code)) {
                if (code.equals(transCode) && trans != null) {
                    t = trans;
                } else {
                    try {
                        t = parse(app, code + ".txt");
                    } catch (IOException | RuntimeException e) {
                        t = null;
                    }
                }
            }
            final List<List<String>> result = t;
            act.runOnUiThread(() -> {
                if (act.isFinishing() || act.isDestroyed()) return;
                trans = result;
                transCode = code;
                done.run();
            });
        });
    }

    // ---------- access (after load) ----------

    static boolean arabicReady() {
        return arabic != null;
    }

    static boolean hasTranslation() {
        return trans != null;
    }

    static int verseCount(int surah) {
        List<List<String>> a = arabic;
        return a == null ? 0 : a.get(surah).size();
    }

    static String arabicVerse(int surah, int ayah) {
        List<List<String>> a = arabic;
        if (a == null) return "";
        List<String> l = a.get(surah);
        return ayah >= 1 && ayah <= l.size() ? l.get(ayah - 1) : "";
    }

    /** Null when there is no translation loaded or this verse is empty. */
    static String translationVerse(int surah, int ayah) {
        List<List<String>> t = trans;
        if (t == null) return null;
        List<String> l = t.get(surah);
        if (ayah < 1 || ayah > l.size()) return null;
        String x = l.get(ayah - 1);
        return x.isEmpty() ? null : x;
    }

    /** Arabic bismillah, taken from verse 1:1 of the loaded file. */
    static String bismillah() {
        return arabicVerse(1, 1);
    }

    /** If the file glued the bismillah onto verse 1 of a surah, cut it off (it is shown as a header). */
    static String stripBismillah(String text) {
        String b = bismillah();
        if (!b.isEmpty() && text.startsWith(b)) {
            String rest = text.substring(b.length()).trim();
            if (!rest.isEmpty()) return rest;
        }
        return text;
    }
}
