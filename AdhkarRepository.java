package com.deendaily.app;

import java.util.ArrayList;
import java.util.List;

/**
 * Short, well-known daily adhkar / duas. Arabic text, an English meaning, a Tamil meaning,
 * how many times to repeat, and the source collection.
 *
 * Category indexes: 0 morning, 1 evening, 2 before sleep, 3 daily life, 4 after prayer.
 */
final class AdhkarRepository {

    static final int MORNING = 0, EVENING = 1, SLEEP = 2, DAILY = 3, AFTER_PRAYER = 4;

    static final String[] CATEGORY_EN = {"Morning", "Evening", "Before sleep", "Daily life", "After prayer"};
    static final String[] CATEGORY_TA = {"காலை", "மாலை", "உறங்கும் முன்", "அன்றாடம்", "தொழுகைக்குப் பின்"};

    static final class Item {
        final int category;
        final String arabic;
        final String en;
        final String ta;
        final int repeat;
        final String source;

        Item(int category, String arabic, String en, String ta, int repeat, String source) {
            this.category = category;
            this.arabic = arabic;
            this.en = en;
            this.ta = ta;
            this.repeat = repeat;
            this.source = source;
        }
    }

    private static final Item[] ALL = {
            // ---- Morning ----
            new Item(MORNING,
                    "اللَّهُمَّ بِكَ أَصْبَحْنَا وَبِكَ أَمْسَيْنَا وَبِكَ نَحْيَا وَبِكَ نَمُوتُ وَإِلَيْكَ النُّشُورُ",
                    "O Allah, by You we enter the morning and by You we enter the evening; by You we live and by You we die, and to You is the resurrection.",
                    "யா அல்லாஹ்! உன்னைக் கொண்டே நாங்கள் காலையை அடைந்தோம்; உன்னைக் கொண்டே மாலையை அடைகிறோம்; உன்னைக் கொண்டே வாழ்கிறோம்; உன்னைக் கொண்டே மரணிக்கிறோம்; உன்னிடமே மீண்டும் எழுப்பப்படுவோம்.",
                    1, "Tirmidhi 3391"),
            new Item(MORNING,
                    "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
                    "In the name of Allah, with whose name nothing on earth or in heaven can cause harm, and He is the All-Hearing, the All-Knowing.",
                    "எவனுடைய பெயருடன் பூமியிலும் வானத்திலும் எந்தப் பொருளும் தீங்கு செய்ய முடியாதோ அந்த அல்லாஹ்வின் பெயரால் (காலை தொடங்குகிறேன்). அவன் அனைத்தையும் செவியுறுபவன், நன்கறிந்தவன்.",
                    3, "Abu Dawud 5088, Tirmidhi 3388"),
            new Item(MORNING,
                    "رَضِيتُ بِاللَّهِ رَبًّا وَبِالْإِسْلَامِ دِينًا وَبِمُحَمَّدٍ نَبِيًّا",
                    "I am pleased with Allah as my Lord, Islam as my religion, and Muhammad as my Prophet.",
                    "அல்லாஹ்வை இறைவனாகவும், இஸ்லாத்தை மார்க்கமாகவும், முஹம்மத் (ஸல்) அவர்களை நபியாகவும் ஏற்று நான் திருப்தி அடைகிறேன்.",
                    3, "Abu Dawud 1529, Tirmidhi 3389"),
            new Item(MORNING,
                    "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                    "Glory and praise be to Allah.",
                    "அல்லாஹ் தூயவன்; அவனுக்கே புகழ் அனைத்தும்.",
                    100, "Sahih Muslim 2692"),

            // ---- Evening ----
            new Item(EVENING,
                    "اللَّهُمَّ بِكَ أَمْسَيْنَا وَبِكَ أَصْبَحْنَا وَبِكَ نَحْيَا وَبِكَ نَمُوتُ وَإِلَيْكَ الْمَصِيرُ",
                    "O Allah, by You we enter the evening and by You we enter the morning; by You we live and by You we die, and to You is the final return.",
                    "யா அல்லாஹ்! உன்னைக் கொண்டே நாங்கள் மாலையை அடைந்தோம்; உன்னைக் கொண்டே காலையை அடைகிறோம்; உன்னைக் கொண்டே வாழ்கிறோம்; உன்னைக் கொண்டே மரணிக்கிறோம்; உன்னிடமே மீளுதல் உள்ளது.",
                    1, "Tirmidhi 3391"),
            new Item(EVENING,
                    "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
                    "In the name of Allah, with whose name nothing on earth or in heaven can cause harm, and He is the All-Hearing, the All-Knowing.",
                    "எவனுடைய பெயருடன் பூமியிலும் வானத்திலும் எந்தப் பொருளும் தீங்கு செய்ய முடியாதோ அந்த அல்லாஹ்வின் பெயரால் (மாலை தொடங்குகிறேன்). அவன் அனைத்தையும் செவியுறுபவன், நன்கறிந்தவன்.",
                    3, "Abu Dawud 5088, Tirmidhi 3388"),
            new Item(EVENING,
                    "رَضِيتُ بِاللَّهِ رَبًّا وَبِالْإِسْلَامِ دِينًا وَبِمُحَمَّدٍ نَبِيًّا",
                    "I am pleased with Allah as my Lord, Islam as my religion, and Muhammad as my Prophet.",
                    "அல்லாஹ்வை இறைவனாகவும், இஸ்லாத்தை மார்க்கமாகவும், முஹம்மத் (ஸல்) அவர்களை நபியாகவும் ஏற்று நான் திருப்தி அடைகிறேன்.",
                    3, "Abu Dawud 1529, Tirmidhi 3389"),
            new Item(EVENING,
                    "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                    "Glory and praise be to Allah.",
                    "அல்லாஹ் தூயவன்; அவனுக்கே புகழ் அனைத்தும்.",
                    100, "Sahih Muslim 2692"),

            // ---- Before sleep ----
            new Item(SLEEP,
                    "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
                    "In Your name, O Allah, I die and I live.",
                    "யா அல்லாஹ்! உன் பெயரைக் கொண்டே நான் மரணிக்கிறேன் (உறங்குகிறேன்); உயிர் பெறுகிறேன் (விழிக்கிறேன்).",
                    1, "Sahih al-Bukhari 6324"),
            new Item(SLEEP,
                    "سُبْحَانَ اللَّهِ",
                    "Glory be to Allah. (33 times)",
                    "அல்லாஹ் தூயவன். (33 முறை)",
                    33, "Sahih al-Bukhari 3705"),
            new Item(SLEEP,
                    "الْحَمْدُ لِلَّهِ",
                    "All praise is for Allah. (33 times)",
                    "எல்லாப் புகழும் அல்லாஹ்வுக்கே. (33 முறை)",
                    33, "Sahih al-Bukhari 3705"),
            new Item(SLEEP,
                    "اللَّهُ أَكْبَرُ",
                    "Allah is the Greatest. (34 times)",
                    "அல்லாஹ் மிகப் பெரியவன். (34 முறை)",
                    34, "Sahih al-Bukhari 3705"),

            // ---- Daily life ----
            new Item(DAILY,
                    "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ",
                    "Upon waking: All praise is for Allah who gave us life after causing us to die, and to Him is the resurrection.",
                    "விழித்தவுடன்: எங்களை மரணிக்கச் செய்த (உறங்கச் செய்த) பின் உயிர்ப்பித்த அல்லாஹ்வுக்கே எல்லாப் புகழும்; அவனிடமே மீண்டும் எழுப்பப்படுவோம்.",
                    1, "Sahih al-Bukhari 6312"),
            new Item(DAILY,
                    "بِسْمِ اللَّهِ",
                    "Before eating: In the name of Allah. (If you forget at the start: \"Bismillahi awwalahu wa akhirahu\".)",
                    "உண்ணும் முன்: அல்லாஹ்வின் பெயரால். (தொடக்கத்தில் மறந்துவிட்டால் \"பிஸ்மில்லாஹி அவ்வலஹு வ ஆகிரஹு\" என்று கூறலாம்.)",
                    1, "Abu Dawud 3767, Tirmidhi 1858"),
            new Item(DAILY,
                    "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ",
                    "After eating: All praise is for Allah who fed me this and provided it for me, without any power or might from me.",
                    "உண்ட பின்: என் சக்தியோ ஆற்றலோ இன்றி, எனக்கு இதை உணவளித்து அருளிய அல்லாஹ்வுக்கே எல்லாப் புகழும்.",
                    1, "Abu Dawud 4023, Tirmidhi 3458"),
            new Item(DAILY,
                    "بِسْمِ اللَّهِ تَوَكَّلْتُ عَلَى اللَّهِ وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
                    "Leaving home: In the name of Allah, I place my trust in Allah; there is no power and no strength except with Allah.",
                    "வீட்டை விட்டுப் புறப்படும்போது: அல்லாஹ்வின் பெயரால்; அல்லாஹ்வின் மீதே நம்பிக்கை வைத்தேன்; அல்லாஹ்வின் உதவியின்றி எந்த ஆற்றலும் வலிமையும் இல்லை.",
                    1, "Abu Dawud 5095, Tirmidhi 3426"),
            new Item(DAILY,
                    "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ",
                    "In times of worry: Allah is sufficient for us, and He is the best disposer of affairs. (Quran 3:173)",
                    "கவலையின்போது: அல்லாஹ்வே எங்களுக்குப் போதுமானவன்; அவனே சிறந்த பொறுப்பாளன். (குர்ஆன் 3:173)",
                    1, "Quran 3:173"),

            // ---- After prayer ----
            new Item(AFTER_PRAYER,
                    "أَسْتَغْفِرُ اللَّهَ",
                    "I seek forgiveness from Allah. (3 times, right after the salam)",
                    "அல்லாஹ்விடம் பாவமன்னிப்புத் தேடுகிறேன். (ஸலாம் கொடுத்தவுடன் 3 முறை)",
                    3, "Sahih Muslim 591"),
            new Item(AFTER_PRAYER,
                    "اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
                    "O Allah, You are Peace and from You comes peace. Blessed are You, O Possessor of majesty and honour.",
                    "யா அல்லாஹ்! நீயே சாந்தி அளிப்பவன்; உன்னிடமிருந்தே சாந்தி வருகிறது. மகத்துவமும் கண்ணியமும் உடையவனே! நீ பாக்கியமிக்கவன்.",
                    1, "Sahih Muslim 591"),
            new Item(AFTER_PRAYER,
                    "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
                    "Our Lord, give us good in this world and good in the Hereafter, and protect us from the punishment of the Fire.",
                    "எங்கள் இறைவா! எங்களுக்கு இம்மையிலும் நன்மையைத் தருவாயாக; மறுமையிலும் நன்மையைத் தருவாயாக; நரக வேதனையிலிருந்து எங்களைக் காப்பாயாக.",
                    1, "Quran 2:201"),
            new Item(AFTER_PRAYER,
                    "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
                    "O Allah, send blessings and peace upon our Prophet Muhammad.",
                    "யா அல்லாஹ்! எங்கள் நபி முஹம்மத் (ஸல்) அவர்கள் மீது அருளையும் சாந்தியையும் பொழிவாயாக.",
                    10, "Salawat"),
    };

    private AdhkarRepository() {
    }

    static List<Item> forCategory(int category) {
        List<Item> out = new ArrayList<>();
        for (Item i : ALL) {
            if (i.category == category) out.add(i);
        }
        return out;
    }

    /** Morning before noon, evening until 8 pm, then before-sleep. */
    static int defaultCategory(int hourOfDay) {
        if (hourOfDay < 12) return MORNING;
        if (hourOfDay < 20) return EVENING;
        return SLEEP;
    }
}
