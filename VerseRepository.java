package com.deendaily.app;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Daily reminders shown on the home screen: Quran verses (Sahih International translation)
 * and short hadith. One item per day, alternating between Quran and Hadith.
 *
 * Each item's {@code reference} is unique and doubles as the key for Favorites.
 */
public final class VerseRepository {

    public static final String QURAN = "Quran";
    public static final String HADITH = "Hadith";

    public static final class Verse {
        public final String kind;
        public final String text;
        public final String reference;
        public final String tamil;

        Verse(String kind, String text, String reference, String tamil) {
            this.kind = kind;
            this.text = text;
            this.reference = reference;
            this.tamil = tamil;
        }

        /** Stable id used for favorites. */
        public String key() {
            return reference;
        }
    }

    private static Verse q(String text, String ref, String tamil) {
        return new Verse(QURAN, text, ref, tamil);
    }

    private static Verse h(String text, String ref, String tamil) {
        return new Verse(HADITH, text, ref, tamil);
    }

    private static final Verse[] QURAN_ITEMS = {
            q("O you who have believed, seek help through patience and prayer. Indeed, Allah is with the patient.",
                    "Surah Al-Baqarah 2:153",
                    "நம்பிக்கை கொண்டவர்களே! பொறுமையையும் தொழுகையையும் கொண்டு உதவி தேடுங்கள். நிச்சயமாக அல்லாஹ் பொறுமையாளர்களுடன் இருக்கிறான்."),
            q("For indeed, with hardship [will be] ease. Indeed, with hardship [will be] ease.",
                    "Surah Ash-Sharh 94:5-6",
                    "நிச்சயமாக கஷ்டத்துடன் இலகுவும் இருக்கிறது. நிச்சயமாக கஷ்டத்துடன் இலகுவும் இருக்கிறது."),
            q("Allah does not charge a soul except [with that within] its capacity.",
                    "Surah Al-Baqarah 2:286",
                    "எந்த ஓர் ஆன்மாவுக்கும் அதன் சக்திக்கு உட்பட்டதையன்றி அல்லாஹ் சுமையைச் சுமத்துவதில்லை."),
            q("Unquestionably, by the remembrance of Allah hearts are assured.",
                    "Surah Ar-Ra'd 13:28",
                    "அறிந்து கொள்ளுங்கள்! அல்லாஹ்வின் நினைவால்தான் உள்ளங்கள் நிம்மதி அடைகின்றன."),
            q("And whoever relies upon Allah - then He is sufficient for him. Indeed, Allah will accomplish His purpose.",
                    "Surah At-Talaq 65:3",
                    "யார் அல்லாஹ்வின் மீது நம்பிக்கை வைக்கிறாரோ, அவருக்கு அவனே போதுமானவன். நிச்சயமாக அல்லாஹ் தன் காரியத்தை நிறைவேற்றுபவன்."),
            q("So remember Me; I will remember you. And be grateful to Me and do not deny Me.",
                    "Surah Al-Baqarah 2:152",
                    "ஆகவே, என்னை நினைவு கூருங்கள்; நான் உங்களை நினைவு கூர்வேன். எனக்கு நன்றி செலுத்துங்கள்; எனக்கு நன்றி கெட்டவர்களாகி விடாதீர்கள்."),
            q("Say, \"O My servants who have transgressed against themselves [by sinning], do not despair of the mercy of Allah. Indeed, Allah forgives all sins. Indeed, it is He who is the Forgiving, the Merciful.\"",
                    "Surah Az-Zumar 39:53",
                    "(நபியே!) கூறுவீராக: தங்களுக்குத் தாங்களே தீங்கிழைத்துக் கொண்ட என் அடியார்களே! அல்லாஹ்வின் அருளிலிருந்து நிராசை அடையாதீர்கள். நிச்சயமாக அல்லாஹ் எல்லாப் பாவங்களையும் மன்னிப்பான். நிச்சயமாக அவனே மிக்க மன்னிப்பவன், மிகக் கருணையாளன்."),
            q("So do not weaken and do not grieve, and you will be superior if you are [true] believers.",
                    "Surah Aal-E-Imran 3:139",
                    "நீங்கள் தளர்ந்து விடாதீர்கள்; கவலைப்படாதீர்கள். நீங்கள் உண்மையான நம்பிக்கையாளர்களாக இருந்தால் நீங்களே மேலோங்குவீர்கள்."),
            q("And when My servants ask you, [O Muhammad], concerning Me - indeed I am near. I respond to the invitation of the supplicant when he calls upon Me.",
                    "Surah Al-Baqarah 2:186",
                    "(நபியே!) என் அடியார்கள் என்னைப் பற்றி உம்மிடம் கேட்டால், நிச்சயமாக நான் சமீபமாகவே இருக்கிறேன். பிரார்த்திப்பவர் என்னிடம் பிரார்த்திக்கும்போது அவரது பிரார்த்தனைக்கு நான் பதிலளிக்கிறேன்."),
            q("If you are grateful, I will surely increase you [in favor].",
                    "Surah Ibrahim 14:7",
                    "நீங்கள் நன்றி செலுத்தினால், நிச்சயமாக நான் உங்களுக்கு (என் அருளை) அதிகப்படுத்துவேன்."),
            q("And do not despair of relief from Allah. Indeed, no one despairs of relief from Allah except the disbelieving people.",
                    "Surah Yusuf 12:87",
                    "அல்லாஹ்வின் அருளிலிருந்து நிராசை அடையாதீர்கள். நிச்சயமாக நிராகரிக்கும் கூட்டத்தாரைத் தவிர வேறு யாரும் அல்லாஹ்வின் அருளிலிருந்து நிராசை அடைய மாட்டார்கள்."),
            q("And your Lord says, \"Call upon Me; I will respond to you.\"",
                    "Surah Ghafir 40:60",
                    "உங்கள் இறைவன் கூறுகிறான்: என்னிடம் பிரார்த்தியுங்கள்; நான் உங்களுக்குப் பதிலளிக்கிறேன்."),
            q("Indeed, Allah is with those who fear Him and those who are doers of good.",
                    "Surah An-Nahl 16:128",
                    "நிச்சயமாக அல்லாஹ், இறையச்சமுடையவர்களுடனும் நன்மை செய்பவர்களுடனும் இருக்கிறான்."),
            q("And He is with you wherever you are.",
                    "Surah Al-Hadid 57:4",
                    "நீங்கள் எங்கிருந்தாலும் அவன் உங்களுடன் இருக்கிறான்."),
            q("Indeed, Allah loves those who rely [upon Him].",
                    "Surah Aal-E-Imran 3:159",
                    "நிச்சயமாக அல்லாஹ், (தன்மீது) நம்பிக்கை வைப்பவர்களை நேசிக்கிறான்."),
            q("And whoever fears Allah - He will make for him a way out. And will provide for him from where he does not expect.",
                    "Surah At-Talaq 65:2-3",
                    "யார் அல்லாஹ்வை அஞ்சுகிறாரோ, அவருக்கு (சிரமத்திலிருந்து) வெளியேறும் வழியை அவன் ஏற்படுத்துவான்; அவர் எதிர்பாராத விதத்திலிருந்து அவருக்கு உணவளிப்பான்."),
            q("Indeed, the patient will be given their reward without account.",
                    "Surah Az-Zumar 39:10",
                    "நிச்சயமாக பொறுமையாளர்களுக்கு அவர்களின் கூலி கணக்கின்றி முழுமையாக வழங்கப்படும்."),
            q("And say, \"My Lord, increase me in knowledge.\"",
                    "Surah Ta-Ha 20:114",
                    "\"என் இறைவா! என் கல்வியை அதிகப்படுத்துவாயாக!\" என்றும் கூறுவீராக."),
            q("And We have certainly made the Qur'an easy for remembrance, so is there any who will remember?",
                    "Surah Al-Qamar 54:17",
                    "திட்டமாக நாம் குர்ஆனை நினைவு கூர்வதற்கு எளிதாக்கியிருக்கிறோம்; எனவே நினைவு கூர்பவர் எவரேனும் உண்டா?"),
            q("Our Lord, give us in this world [that which is] good and in the Hereafter [that which is] good and protect us from the punishment of the Fire.",
                    "Surah Al-Baqarah 2:201",
                    "எங்கள் இறைவா! எங்களுக்கு இம்மையிலும் நன்மையைத் தருவாயாக; மறுமையிலும் நன்மையைத் தருவாயாக; நரக நெருப்பின் வேதனையிலிருந்து எங்களைக் காப்பாயாக."),
            q("And be patient, for indeed, Allah does not allow to be lost the reward of those who do good.",
                    "Surah Hud 11:115",
                    "பொறுமையாக இருப்பீராக! நிச்சயமாக நன்மை செய்பவர்களின் கூலியை அல்லாஹ் வீணாக்க மாட்டான்."),
            q("Allah intends for you ease and does not intend for you hardship.",
                    "Surah Al-Baqarah 2:185",
                    "அல்லாஹ் உங்களுக்கு இலகுவையே நாடுகிறான்; உங்களுக்குச் சிரமத்தை நாடுவதில்லை."),
            q("Indeed, prayer prohibits immorality and wrongdoing, and the remembrance of Allah is greater.",
                    "Surah Al-Ankabut 29:45",
                    "நிச்சயமாக தொழுகை மானக்கேடானவற்றிலிருந்தும் தீயவற்றிலிருந்தும் தடுக்கும்; அல்லாஹ்வின் நினைவே மிகப் பெரியது."),
            q("So whoever does an atom's weight of good will see it.",
                    "Surah Az-Zalzalah 99:7",
                    "எனவே, யார் ஓர் அணுவளவு நன்மை செய்தாரோ அவர் அதைக் காண்பார்."),
    };

    // Translations are short renderings of the well-known narrations; references are the
    // standard collection + hadith number.
    private static final Verse[] HADITH_ITEMS = {
            h("Actions are judged by intentions, and every person will get what they intended.",
                    "Sahih al-Bukhari 1",
                    "செயல்கள் எண்ணங்களைப் பொறுத்தே அமையும்; ஒவ்வொருவருக்கும் அவர் எண்ணியதே கிடைக்கும்."),
            h("None of you truly believes until he loves for his brother what he loves for himself.",
                    "Sahih al-Bukhari 13",
                    "உங்களில் எவரும், தமக்கு விரும்புவதைத் தம் சகோதரருக்கும் விரும்பும் வரை (முழுமையான) நம்பிக்கையாளர் ஆக மாட்டார்."),
            h("The best of you are those who learn the Qur'an and teach it.",
                    "Sahih al-Bukhari 5027",
                    "உங்களில் சிறந்தவர், குர்ஆனைக் கற்று அதைக் கற்றுக் கொடுப்பவரே."),
            h("Whoever believes in Allah and the Last Day, let him speak good or remain silent.",
                    "Sahih al-Bukhari 6018",
                    "யார் அல்லாஹ்வையும் இறுதி நாளையும் நம்புகிறாரோ, அவர் நல்லதைப் பேசட்டும்; அல்லது மௌனமாக இருக்கட்டும்."),
            h("The strong person is not the one who overcomes others by strength, but the one who controls himself when angry.",
                    "Sahih al-Bukhari 6114",
                    "பலசாலி என்பவர் மற்றவர்களை வீழ்த்துபவர் அல்லர்; கோபத்தின்போது தன்னைக் கட்டுப்படுத்திக் கொள்பவரே உண்மையான பலசாலி."),
            h("Make things easy and do not make them difficult; give glad tidings and do not drive people away.",
                    "Sahih al-Bukhari 69",
                    "எளிதாக்குங்கள்; சிரமப்படுத்தாதீர்கள். நற்செய்தி கூறுங்கள்; வெறுப்படையச் செய்யாதீர்கள்."),
            h("The most beloved deeds to Allah are those done consistently, even if they are small.",
                    "Sahih al-Bukhari 6464",
                    "அல்லாஹ்வுக்கு மிகவும் விருப்பமான செயல்கள், சிறியதாக இருந்தாலும் தொடர்ந்து செய்யப்படுபவையே."),
            h("Allah does not look at your appearance or your wealth, but He looks at your hearts and your deeds.",
                    "Sahih Muslim 2564",
                    "அல்லாஹ் உங்கள் தோற்றங்களையோ செல்வங்களையோ பார்ப்பதில்லை; மாறாக உங்கள் உள்ளங்களையும் செயல்களையுமே பார்க்கிறான்."),
            h("Whoever does not show mercy to people, Allah will not show mercy to him.",
                    "Sahih al-Bukhari 7376",
                    "மக்களுக்கு இரக்கம் காட்டாதவருக்கு அல்லாஹ் இரக்கம் காட்டமாட்டான்."),
            h("The best of you are those with the best character.",
                    "Sahih al-Bukhari 3559",
                    "உங்களில் சிறந்தவர், நற்குணத்தில் சிறந்தவரே."),
            h("Whoever follows a path in order to seek knowledge, Allah will make easy for him a path to Paradise.",
                    "Sahih Muslim 2699",
                    "யார் கல்வியைத் தேடி ஒரு பாதையில் செல்கிறாரோ, அல்லாஹ் அவருக்குச் சொர்க்கத்தின் பாதையை எளிதாக்குகிறான்."),
            h("A good word is charity.",
                    "Sahih al-Bukhari 2989",
                    "நல்ல வார்த்தையும் தர்மமே."),
            h("Cleanliness is half of faith.",
                    "Sahih Muslim 223",
                    "தூய்மை ஈமானின் பாதியாகும்."),
            h("Be in this world as if you were a stranger or a traveler.",
                    "Sahih al-Bukhari 6416",
                    "இவ்வுலகில் அந்நியரைப் போல அல்லது பயணியைப் போல இருங்கள்."),
            h("A believer to another believer is like a building, each part strengthening the other.",
                    "Sahih al-Bukhari 481",
                    "ஒரு நம்பிக்கையாளர் மற்றொரு நம்பிக்கையாளருக்கு ஒரு கட்டடம் போன்றவர்; அதன் ஒவ்வொரு பகுதியும் மற்றொன்றை வலுப்படுத்தும்."),
            h("A man said to the Prophet, \"Advise me.\" He said, \"Do not become angry.\"",
                    "Sahih al-Bukhari 6116",
                    "ஒருவர் நபி (ஸல்) அவர்களிடம், \"எனக்கு அறிவுரை கூறுங்கள்\" என்றார். அவர்கள், \"கோபப்படாதே\" என்றார்கள்."),
    };

    private static final List<Verse> ALL = build();

    private static List<Verse> build() {
        List<Verse> list = new ArrayList<>();
        int n = Math.max(QURAN_ITEMS.length, HADITH_ITEMS.length);
        for (int i = 0; i < n; i++) {
            if (i < QURAN_ITEMS.length) list.add(QURAN_ITEMS[i]);
            if (i < HADITH_ITEMS.length) list.add(HADITH_ITEMS[i]);
        }
        return list;
    }

    private VerseRepository() {
    }

    /** Text to show/share, in the language the user chose (quotes included). */
    public static String body(android.content.Context c, Verse v) {
        return body(c, v, Prefs.getContentLang(c));
    }

    /** Same as above, for an explicit language (Lang.EN / Lang.TA / Lang.BOTH). */
    public static String body(android.content.Context c, Verse v, int l) {
        boolean hasTa = v.tamil != null && !v.tamil.isEmpty();
        String en = "\u201c" + v.text + "\u201d";
        String ta = hasTa ? "\u201c" + v.tamil + "\u201d" : en;
        if (l == Lang.TA) return ta;
        if (l == Lang.BOTH && hasTa) return en + "\n\n" + ta;
        return en;
    }

    private static final java.util.regex.Pattern REF =
            java.util.regex.Pattern.compile("(\\d+):(\\d+)(?:-(\\d+))?\\s*$");
    private static final java.util.Map<String, String> TRANS_CACHE = new java.util.HashMap<>();

    /** Quran verse text from assets/quran/<code>.txt (reference like "Surah At-Talaq 65:2-3"). Null if not found. */
    public static String quranTranslation(android.content.Context c, Verse v, String code) {
        if (!QURAN.equals(v.kind)) return null;
        String cacheKey = code + "|" + v.reference;
        synchronized (TRANS_CACHE) {
            if (TRANS_CACHE.containsKey(cacheKey)) return TRANS_CACHE.get(cacheKey);
        }
        java.util.regex.Matcher m = REF.matcher(v.reference);
        if (!m.find()) return null;
        int surah = Integer.parseInt(m.group(1));
        int from = Integer.parseInt(m.group(2));
        int to = m.group(3) != null ? Integer.parseInt(m.group(3)) : from;

        StringBuilder sb = new StringBuilder();
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(
                c.getAssets().open("quran/" + code + ".txt"), java.nio.charset.StandardCharsets.UTF_8), 64 * 1024)) {
            String line;
            while ((line = r.readLine()) != null) {
                if (!line.isEmpty() && line.charAt(0) == '\uFEFF') line = line.substring(1);
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                int a = line.indexOf('|');
                if (a < 0) continue;
                int b = line.indexOf('|', a + 1);
                if (b < 0) continue;
                int s, ay;
                try {
                    s = Integer.parseInt(line.substring(0, a).trim());
                    ay = Integer.parseInt(line.substring(a + 1, b).trim());
                } catch (NumberFormatException e) {
                    continue;
                }
                if (s > surah) break;
                if (s == surah && ay >= from && ay <= to) {
                    if (sb.length() > 0) sb.append(' ');
                    sb.append(line.substring(b + 1).trim());
                }
            }
        } catch (java.io.IOException | RuntimeException e) {
            return null;
        }
        String out = sb.length() == 0 ? null : sb.toString();
        synchronized (TRANS_CACHE) {
            TRANS_CACHE.put(cacheKey, out);
        }
        return out;
    }

    /** Body for a language code: en, ta, both, hi, bn, ur, ml. Falls back to English if no text for that language. */
    public static String body(android.content.Context c, Verse v, String code) {
        if ("en".equals(code)) return body(c, v, Lang.EN);
        if ("ta".equals(code)) return body(c, v, Lang.TA);
        if ("both".equals(code)) return body(c, v, Lang.BOTH);
        String t = quranTranslation(c, v, code);
        if (t == null) return body(c, v, Lang.EN);
        return "\u201c" + t + "\u201d";
    }

    /** Same item all day, a different one the next day. */
    public static Verse forDate(Calendar date) {
        int dayIndex = date.get(Calendar.YEAR) * 366 + date.get(Calendar.DAY_OF_YEAR);
        return ALL.get(dayIndex % ALL.size());
    }

    /** Looks an item up by its favorites key, or null if it no longer exists. */
    public static Verse byKey(String key) {
        for (Verse v : ALL) {
            if (v.key().equals(key)) return v;
        }
        return null;
    }

    public static List<Verse> all() {
        return ALL;
    }
}
