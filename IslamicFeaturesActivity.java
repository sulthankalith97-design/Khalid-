package com.deendaily.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.CalendarContract;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputType;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;
import java.util.TimeZone;
import java.text.SimpleDateFormat;
import java.util.Date;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * DeenDaily - Islamic Pack: daily ayah/hadith, duas, 99 names, Khatam tracker, Zakat tools,
 * fasting tracker, quiz, stories, events and Salah & Wudu guide.
 * Follows the app theme (light/dark) through the shared colour resources.
 */
public class IslamicFeaturesActivity extends Activity {
    private static final String PREFS = "deendaily_islamic_features";

    /** Generated images (share card) keep fixed colours; they do not follow the app theme. */
    private static final int IMG_GOLD = 0xFFD6B56D;
    private static final int IMG_TEXT = 0xFFFFFFFF;
    private static final int IMG_SOFT = 0xFFC9D8D1;

    private static final String[] TAB_NAMES = {"Daily", "Dua", "99 Names", "Khatam", "Zakat", "Fitr", "Fidya",
            "Fasting", "Quiz", "Stories", "Events", "Guide"};

    private SharedPreferences prefs;
    private LinearLayout content;   // the screen's container
    private LinearLayout target;    // where the helpers add views: the screen, or the open card
    private ScrollView contentScroll;
    private HorizontalScrollView chipScroll;
    private LinearLayout chipBar;
    private final ArrayList<TextView> chips = new ArrayList<>();
    private Action[] tabActions;
    private int currentTab = 0;

    // Theme colours (loaded from the app's colour resources, so light and dark both work)
    private int primary, onPrimary, surface, divider, gold, ink, inkSoft, inkMuted;

    private final String[] namesArabic = {
        "الرَّحْمَٰنُ","الرَّحِيمُ","الْمَلِكُ","الْقُدُّوسُ","السَّلَامُ",
        "الْمُؤْمِنُ","الْمُهَيْمِنُ","الْعَزِيزُ","الْجَبَّارُ","الْمُتَكَبِّرُ",
        "الْخَالِقُ","الْبَارِئُ","الْمُصَوِّرُ","الْغَفَّارُ","الْقَهَّارُ",
        "الْوَهَّابُ","الرَّزَّاقُ","الْفَتَّاحُ","الْعَلِيمُ","الْقَابِضُ",
        "الْبَاسِطُ","الْخَافِضُ","الرَّافِعُ","الْمُعِزُّ","الْمُذِلُّ",
        "السَّمِيعُ","الْبَصِيرُ","الْحَكَمُ","الْعَدْلُ","اللَّطِيفُ",
        "الْخَبِيرُ","الْحَلِيمُ","الْعَظِيمُ","الْغَفُورُ","الشَّكُورُ",
        "الْعَلِيُّ","الْكَبِيرُ","الْحَفِيظُ","الْمُقِيتُ","الْحَسِيبُ",
        "الْجَلِيلُ","الْكَرِيمُ","الرَّقِيبُ","الْمُجِيبُ","الْوَاسِعُ",
        "الْحَكِيمُ","الْوَدُودُ","الْمَجِيدُ","الْبَاعِثُ","الشَّهِيدُ",
        "الْحَقُّ","الْوَكِيلُ","الْقَوِيُّ","الْمَتِينُ","الْوَلِيُّ",
        "الْحَمِيدُ","الْمُحْصِي","الْمُبْدِئُ","الْمُعِيدُ","الْمُحْيِي",
        "الْمُمِيتُ","الْحَيُّ","الْقَيُّومُ","الْوَاجِدُ","الْمَاجِدُ",
        "الْوَاحِدُ","الْأَحَدُ","الصَّمَدُ","الْقَادِرُ","الْمُقْتَدِرُ","الْمُقَدِّمُ",
        "الْمُؤَخِّرُ","الْأَوَّلُ","الْآخِرُ","الظَّاهِرُ","الْبَاطِنُ",
        "الْوَالِي","الْمُتَعَالِي","الْبَرُّ","التَّوَّابُ","الْمُنْتَقِمُ",
        "الْعَفُوُّ","الرَّؤُوفُ","مَالِكُ الْمُلْكِ","ذُو الْجَلَالِ وَالْإِكْرَامِ",
        "الْمُقْسِطُ","الْجَامِعُ","الْغَنِيُّ","الْمُغْنِي","الْمَانِعُ",
        "الضَّارُّ","النَّافِعُ","النُّورُ","الْهَادِي","الْبَدِيعُ",
        "الْبَاقِي","الْوَارِثُ","الرَّشِيدُ","الصَّبُورُ"
    };
    private final String[] namesEn = {
        "The Most Merciful","The Especially Merciful","The King","The Most Holy","The Source of Peace",
        "The Giver of Faith","The Guardian","The Almighty","The Compeller","The Supreme",
        "The Creator","The Originator","The Fashioner","The All-Forgiving","The Subduer",
        "The Bestower","The Provider","The Opener","The All-Knowing","The Withholder",
        "The Expander","The Abaser","The Exalter","The Honourer","The Humiliator",
        "The All-Hearing","The All-Seeing","The Judge","The Just","The Subtle",
        "The All-Aware","The Forbearing","The Magnificent","The Forgiving","The Appreciative",
        "The Most High","The Great","The Preserver","The Sustainer","The Reckoner",
        "The Majestic","The Generous","The Watchful","The Responsive","The All-Encompassing",
        "The Wise","The Loving","The Glorious","The Resurrector","The Witness",
        "The Truth","The Trustee","The Strong","The Firm","The Protecting Friend",
        "The Praiseworthy","The Enumerator","The Originator","The Restorer","The Giver of Life",
        "The Bringer of Death","The Ever-Living","The Self-Subsisting","The Finder","The Noble",
        "The One","The Unique","The Eternal Refuge","The Able","The All-Powerful","The Expediter",
        "The Delayer","The First","The Last","The Manifest","The Hidden",
        "The Governor","The Most Exalted","The Source of Goodness","The Acceptor of Repentance","The Avenger",
        "The Pardoner","The Most Kind","Owner of Sovereignty","Lord of Majesty and Honour",
        "The Equitable","The Gatherer","The Self-Sufficient","The Enricher","The Preventer",
        "The Distresser","The Benefactor","The Light","The Guide","The Incomparable Originator",
        "The Everlasting","The Inheritor","The Guide to the Right Path","The Patient"
    };
    private final String[] namesTa = {
        "மிகவும் அருளாளன்","மிகவும் கருணையுள்ளவன்","அரசன்","மிகப் பரிசுத்தமானவன்","அமைதியின் ஆதாரம்",
        "நம்பிக்கையளிப்பவன்","காவலன்","மிகைத்தவன்","அடக்கி ஆள்பவன்","மகத்துவமிக்கவன்",
        "படைப்பவன்","உருவாக்குபவன்","வடிவமைப்பவன்","மிகவும் மன்னிப்பவன்","அடக்கி ஆள்பவன்",
        "வழங்குபவன்","உணவளிப்பவன்","திறப்பவன்","அனைத்தும் அறிந்தவன்","குறைத்திடுபவன்",
        "விரிவாக்குபவன்","தாழ்த்துபவன்","உயர்த்துபவன்","கண்ணியமளிப்பவன்","இழிவுபடுத்துபவன்",
        "அனைத்தையும் கேட்பவன்","அனைத்தையும் பார்ப்பவன்","தீர்ப்பளிப்பவன்","நீதியுள்ளவன்","நுட்பமாக அறிபவன்",
        "நன்கறிந்தவன்","சகிப்புத்தன்மையுள்ளவன்","மகத்தானவன்","மன்னிப்பவன்","நன்றியை ஏற்றுக்கொள்பவன்",
        "மிக உயர்ந்தவன்","மிகப் பெரியவன்","பாதுகாப்பவன்","வாழ்வாதாரம் அளிப்பவன்","கணக்கெடுப்பவன்",
        "மகிமையுள்ளவன்","கண்ணியமிக்கவன்","கண்காணிப்பவன்","பதிலளிப்பவன்","விரிவானவன்",
        "ஞானமிக்கவன்","அன்புடையவன்","புகழ்மிக்கவன்","மீண்டும் எழுப்புபவன்","சாட்சியாளன்",
        "உண்மையானவன்","பொறுப்பேற்பவன்","வலிமையுள்ளவன்","உறுதியானவன்","பாதுகாவலன்",
        "புகழுக்குரியவன்","கணக்கிடுபவன்","தொடங்குபவன்","மீட்டெடுப்பவன்","உயிரளிப்பவன்",
        "மரணமளிப்பவன்","என்றும் உயிருள்ளவன்","நிலைத்திருப்பவன்","கண்டறிபவன்","மகிமையுள்ளவன்",
        "ஏகமானவன்","ஒப்பற்ற ஒருவன்","தேவையற்றவன்","ஆற்றலுள்ளவன்","பேராற்றலுள்ளவன்","முன்னிறுத்துபவன்",
        "பின்னிறுத்துபவன்","முதலானவன்","இறுதியானவன்","வெளிப்படையானவன்","மறைவானவன்",
        "ஆள்பவன்","மிக உயர்ந்தவன்","நன்மையின் ஆதாரம்","மன்னிப்பை ஏற்றுக்கொள்பவன்","தண்டிப்பவன்",
        "பிழை பொறுப்பவன்","மிக இரக்கமுள்ளவன்","ஆட்சியின் உரிமையாளர்","மகிமை மற்றும் கண்ணியத்தின் உரிமையாளர்",
        "நீதியுடன் நடப்பவன்","ஒன்றுசேர்ப்பவன்","தேவையற்றவன்","செல்வமளிப்பவன்","தடுப்பவன்",
        "துன்பமளிப்பவன்","நன்மையளிப்பவன்","ஒளி","நேர்வழி காட்டுபவன்","ஒப்பற்ற படைப்பாளன்",
        "நிலைத்திருப்பவன்","வாரிசுரிமையாளர்","நேர்வழி காட்டுபவன்","மிகவும் பொறுமையுள்ளவன்"
    };

    private int quizScore = 0, quizIndex = 0;
    private final String[][] quiz = {
        {"How many surahs are in the Quran?","114","110","99","114"},
        {"Which month is the month of fasting?","Ramadan","Muharram","Shawwal","Ramadan"},
        {"What is the direction Muslims face in prayer?","Qibla (Ka'bah)","Jerusalem","Madinah","Qibla (Ka'bah)"},
        {"How many obligatory daily prayers are there?","Five","Three","Seven","Five"},
        {"Which is the first surah in the Quran?","Al-Fatihah","Al-Baqarah","Al-Ikhlas","Al-Fatihah"}
    };
    private int duaShift = 0;
    private final String[][] duas = {
        {"رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
         "Our Lord, give us good in this world and good in the Hereafter, and protect us from the punishment of the Fire.",
         "எங்கள் இறைவா! எங்களுக்கு இவ்வுலகிலும் நன்மையை வழங்குவாயாக; மறுமையிலும் நன்மையை வழங்குவாயாக; நரக வேதனையிலிருந்து எங்களைக் காப்பாயாக.",
         "Quran 2:201"},
        {"رَبِّ زِدْنِي عِلْمًا",
         "My Lord, increase me in knowledge.",
         "என் இறைவா! எனக்கு ஞானத்தை அதிகப்படுத்துவாயாக.",
         "Quran 20:114"},
        {"رَبِّ اشْرَحْ لِي صَدْرِي وَيَسِّرْ لِي أَمْرِي",
         "My Lord, expand my chest for me and ease my task for me.",
         "என் இறைவா! என் இதயத்தை எனக்காக விசாலமாக்குவாயாக; என் காரியத்தை எனக்கு எளிதாக்குவாயாக.",
         "Quran 20:25-26"},
        {"حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ",
         "Allah is sufficient for us, and He is the best disposer of affairs.",
         "அல்லாஹ் எங்களுக்குப் போதுமானவன்; அவனே சிறந்த பொறுப்பாளன்.",
         "Quran 3:173"},
        {"لَّا إِلَٰهَ إِلَّا أَنتَ سُبْحَانَكَ إِنِّي كُنتُ مِنَ الظَّالِمِينَ",
         "There is no god but You; glory be to You. Indeed, I have been among the wrongdoers.",
         "உன்னைத் தவிர வணக்கத்திற்குரியவன் இல்லை; நீ மிகத் தூய்மையானவன்; நிச்சயமாக நான் அநியாயக்காரர்களில் ஒருவனாகி விட்டேன்.",
         "Quran 21:87"},
        {"رَبَّنَا ظَلَمْنَا أَنفُسَنَا وَإِن لَّمْ تَغْفِرْ لَنَا وَتَرْحَمْنَا لَنَكُونَنَّ مِنَ الْخَاسِرِينَ",
         "Our Lord, we have wronged ourselves; if You do not forgive us and have mercy on us, we will surely be among the losers.",
         "எங்கள் இறைவா! நாங்கள் எங்களுக்கே அநியாயம் செய்து கொண்டோம்; நீ எங்களை மன்னித்து எங்கள் மீது கருணை புரியவில்லையெனில் நிச்சயமாக நாங்கள் நஷ்டவாளர்களில் ஆகிவிடுவோம்.",
         "Quran 7:23"},
        {"رَبَّنَا اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ",
         "Our Lord, forgive me, my parents and the believers on the Day the account is established.",
         "எங்கள் இறைவா! விசாரணை நிலைநாட்டப்படும் நாளில் என்னையும், என் பெற்றோரையும், நம்பிக்கையாளர்களையும் மன்னிப்பாயாக.",
         "Quran 14:41"},
        {"رَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِن ذُرِّيَّتِي",
         "My Lord, make me an establisher of prayer, and from my descendants as well.",
         "என் இறைவா! என்னையும் என் சந்ததிகளையும் தொழுகையை நிலைநிறுத்துபவர்களாக ஆக்குவாயாக.",
         "Quran 14:40"},
        {"رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا",
         "Our Lord, grant us from our spouses and offspring comfort to our eyes, and make us leaders for the righteous.",
         "எங்கள் இறைவா! எங்கள் மனைவியரிடமிருந்தும் சந்ததிகளிடமிருந்தும் எங்களுக்குக் கண்குளிர்ச்சியை வழங்குவாயாக; இறையச்சமுடையோருக்கு எங்களை முன்னோடிகளாக ஆக்குவாயாக.",
         "Quran 25:74"},
        {"رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً إِنَّكَ أَنتَ الْوَهَّابُ",
         "Our Lord, do not let our hearts deviate after You have guided us, and grant us mercy from Yourself. Indeed, You are the Bestower.",
         "எங்கள் இறைவா! எங்களுக்கு நேர்வழி காட்டிய பின் எங்கள் உள்ளங்களைத் தவறான வழியில் செல்ல விடாதே; உன்னிடமிருந்து எங்களுக்குக் கருணையை வழங்குவாயாக; நிச்சயமாக நீயே பெரும் வள்ளல்.",
         "Quran 3:8"},
        {"رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِينَا أَوْ أَخْطَأْنَا",
         "Our Lord, do not hold us accountable if we forget or make a mistake.",
         "எங்கள் இறைவா! நாங்கள் மறந்தாலோ தவறிழைத்தாலோ எங்களைப் பிடித்துவிடாதே.",
         "Quran 2:286"},
        {"رَّبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا",
         "My Lord, have mercy on them as they raised me when I was small.",
         "என் இறைவா! அவர்கள் என்னைச் சிறு வயதில் பரிவுடன் வளர்த்தது போல் அவ்விருவர் மீதும் கருணை புரிவாயாக.",
         "Quran 17:24"},
        {"اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي",
         "O Allah, You are Forgiving and You love forgiveness, so forgive me.",
         "இறைவா! நீ மிகவும் மன்னிப்பவன்; மன்னிப்பை விரும்புகிறாய்; எனவே என்னை மன்னிப்பாயாக.",
         "Sunan at-Tirmidhi"},
        {"يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ",
         "O Turner of hearts, keep my heart firm on Your religion.",
         "உள்ளங்களைப் புரட்டுபவனே! என் உள்ளத்தை உன் மார்க்கத்தில் உறுதிப்படுத்துவாயாக.",
         "Sunan at-Tirmidhi"}
    };

    // {English, Tamil, hijriMonth, hijriDay}
    private final String[][] events = {
        {"Islamic New Year (1 Muharram)", "இஸ்லாமிய புத்தாண்டு", "1", "1"},
        {"Day of Ashura (10 Muharram)", "ஆஷூரா நாள்", "1", "10"},
        {"First day of Ramadan", "ரமழான் முதல் நாள்", "9", "1"},
        {"Last 10 days of Ramadan begin", "ரமழானின் கடைசி 10 நாட்கள் தொடக்கம்", "9", "21"},
        {"27 Ramadan (Laylat al-Qadr is sought on the odd nights of the last ten)", "27 ரமழான் (லைலத்துல் கத்ர் கடைசி 10 இரவுகளின் ஒற்றைப்படை இரவுகளில் தேடப்படும்)", "9", "27"},
        {"Eid al-Fitr (1 Shawwal)", "ஈதுல் ஃபித்ர்", "10", "1"},
        {"Day of Arafah (9 Dhul Hijjah)", "அரஃபா நாள்", "12", "9"},
        {"Eid al-Adha (10 Dhul Hijjah)", "ஈதுல் அழ்ஹா", "12", "10"}
    };


    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        setContentView(R.layout.activity_islamic_features);
        loadColors();
        Ui.applySystemBarInsets(findViewById(R.id.islamicRoot));
        content = findViewById(R.id.featureContent);
        target = content;
        contentScroll = findViewById(R.id.contentScroll);
        chipScroll = findViewById(R.id.chipScroll);
        chipBar = findViewById(R.id.chipBar);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        ((TextView) findViewById(R.id.titleText)).setText(R.string.tile_islamic);
        tabActions = new Action[]{
            this::showDaily, this::showDua, this::showNames, this::showQuran, this::showZakat,
            this::showFitr, this::showFidya, this::showFasting, this::showQuiz, this::showStories,
            this::showEvents, this::showGuide
        };
        buildTabs();
        openTab(0);
        Ui.animateImportantControls(findViewById(R.id.islamicRoot));
    }

    private interface Action { void run(); }

    // ---------------------------------------------------------------------
    // Tabs
    // ---------------------------------------------------------------------
    private void buildTabs() {
        chips.clear();
        chipBar.removeAllViews();
        for (int i = 0; i < TAB_NAMES.length; i++) {
            final int index = i;
            TextView chip = new TextView(this);
            chip.setText(TAB_NAMES[i]);
            chip.setTextSize(14);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(18), dp(10), dp(18), dp(10));
            chip.setOnClickListener(v -> openTab(index));
            Ui.animatePress(chip);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(0, dp(4), dp(8), dp(8));
            chipBar.addView(chip, lp);
            chips.add(chip);
        }
    }
    private void openTab(int index) {
        currentTab = index;
        for (int i = 0; i < chips.size(); i++) styleChip(chips.get(i), i == index);
        tabActions[index].run();
        contentScroll.scrollTo(0, 0);
        final TextView chip = chips.get(index);
        chipScroll.post(() -> chipScroll.smoothScrollTo(Math.max(0, chip.getLeft() - dp(24)), 0));
    }
    private void styleChip(TextView chip, boolean selected) {
        chip.setTextColor(selected ? onPrimary : ink);
        chip.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
        chip.setBackground(selected
            ? Ui.ripple(this, Ui.round(this, primary, 0, 0, 50))
            : Ui.ripple(this, Ui.round(this, surface, divider, 1, 50)));
    }

    // ---------------------------------------------------------------------
    // View helpers
    // ---------------------------------------------------------------------
    private int dp(int v) { return Ui.dp(this, v); }
    private int color(int res) { return ContextCompat.getColor(this, res); }
    private void loadColors() {
        primary = color(R.color.primary);
        onPrimary = color(R.color.on_primary);
        surface = color(R.color.surface);
        divider = color(R.color.divider);
        gold = color(R.color.gold);
        ink = color(R.color.on_surface);
        inkSoft = color(R.color.text_secondary);
        inkMuted = color(R.color.text_muted);
    }
    private GradientDrawable cardBg() { return Ui.round(this, surface, divider, 1, 20); }

    private void clear(String heading) {
        content.removeAllViews();
        target = content;
        TextView h = text(heading, 24, ink, true);
        h.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        h.setPadding(dp(2), dp(6), dp(2), dp(10));
        content.addView(h);
    }
    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(null, Typeface.BOLD);
        t.setLineSpacing(0f, 1.15f);
        t.setPadding(dp(2), dp(4), dp(2), dp(4));
        return t;
    }
    /** Body text; small sizes (notes and captions) use the muted colour. */
    private void line(String s, int size) {
        target.addView(text(s, size, size <= 14 ? inkMuted : ink, false));
    }
    private void overline(String s) {
        TextView t = text(s.toUpperCase(Locale.US), 12, primary, true);
        t.setLetterSpacing(0.08f);
        target.addView(t);
    }
    private void arabic(String s) {
        TextView t = text(s, 28, ink, false);
        t.setGravity(Gravity.RIGHT);
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setLineSpacing(0f, 1.4f);
        t.setPadding(dp(2), dp(6), dp(2), dp(8));
        target.addView(t);
    }
    private void rule() {
        View v = new View(this);
        v.setBackgroundColor(divider);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        lp.setMargins(0, dp(8), 0, dp(8));
        target.addView(v, lp);
    }
    private LinearLayout beginCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(cardBg());
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(6), 0, dp(8));
        content.addView(card, lp);
        target = card;
        return card;
    }
    private void endCard() { target = content; }

    private void stat(String big, String caption) {
        TextView b = text(big, 34, primary, true);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        target.addView(b);
        line(caption, 14);
    }
    private TextView resultBox(String initial) {
        TextView t = text(initial, 17, ink, true);
        t.setPadding(dp(16), dp(14), dp(16), dp(14));
        t.setBackground(Ui.round(this, color(R.color.gold_soft), color(R.color.gold_light), 1, 18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(10), 0, dp(6));
        target.addView(t, lp);
        return t;
    }

    private Button button(String label, Action action) { return makeButton(label, action, true); }
    private Button secondary(String label, Action action) { return makeButton(label, action, false); }
    private Button makeButton(String label, final Action action, boolean filled) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setTypeface(null, Typeface.BOLD);
        b.setStateListAnimator(null);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(18), dp(15), dp(18), dp(15));
        b.setTextColor(filled ? onPrimary : primary);
        b.setBackground(Ui.ripple(this, filled
            ? Ui.round(this, primary, 0, 0, 16)
            : Ui.round(this, surface, divider, 1, 16)));
        b.setOnClickListener(v -> action.run());
        Ui.animatePress(b);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(5), 0, dp(5));
        target.addView(b, lp);
        return b;
    }
    private EditText edit(String hint) { return edit(hint, true); }
    private EditText edit(String hint, boolean numeric) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setInputType(numeric ? (InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL)
                               : InputType.TYPE_CLASS_TEXT);
        Ui.styleInput(e);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(6), 0, dp(6));
        target.addView(e, lp);
        return e;
    }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    /** A card with Arabic text and its Tamil and English translations. */
    private void verseCard(String tag, String ar, String ta, String en, String source) {
        beginCard();
        overline(tag);
        arabic(ar);
        rule();
        target.addView(text(ta, 17, ink, false));
        target.addView(text(en, 15, inkSoft, false));
        line(source, 13);
        endCard();
    }

    // ---------------------------------------------------------------------
    // Screens
    // ---------------------------------------------------------------------
    private void showDaily() {
        clear("Daily Ayah & Hadith");
        verseCard("Quran", "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
            "அளவற்ற அருளாளனும் நிகரற்ற அன்புடையோனுமாகிய அல்லாஹ்வின் பெயரால்.",
            "In the name of Allah, the Most Compassionate, the Most Merciful.",
            "Surah Al-Fatihah 1:1");
        verseCard("Hadith", "إِنَّمَا الْأَعْمَالُ بِالنِّيَّاتِ",
            "செயல்கள் அனைத்தும் எண்ணங்களைப் பொறுத்தே அமைகின்றன.",
            "Actions are judged by intentions.",
            "Sahih al-Bukhari 1");
        button("Share as image", () -> shareCard("إِنَّمَا الْأَعْمَالُ بِالنِّيَّاتِ", "Actions are judged by intentions.", "Hadith – Sahih al-Bukhari 1"));
        secondary(prefs.getBoolean("daily_saved", false) ? "★ Saved – tap to remove" : "☆ Save to favourites", () -> {
            boolean next = !prefs.getBoolean("daily_saved", false);
            prefs.edit().putBoolean("daily_saved", next).apply();
            toast(next ? "Saved to favourites" : "Removed from favourites");
            showDaily();
        });
        secondary("Share as text", () -> share("DeenDaily\n\nQuran 1:1\nبِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\nIn the name of Allah, the Most Compassionate, the Most Merciful.\n\nHadith: Actions are judged by intentions. – Sahih al-Bukhari 1"));
    }

    private void showNames() {
        clear("99 Names of Allah");
        line("Arabic · English meaning · தமிழ் பொருள்", 14);
        final EditText search = edit("Search by number or meaning", false);
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        target.addView(list);
        final Runnable fill = () -> {
            list.removeAllViews();
            String q = search.getText().toString().trim().toLowerCase(Locale.US);
            int shown = 0;
            for (int i = 0; i < namesArabic.length; i++) {
                boolean match = q.isEmpty()
                    || String.valueOf(i + 1).equals(q)
                    || namesEn[i].toLowerCase(Locale.US).contains(q)
                    || namesTa[i].contains(q)
                    || namesArabic[i].contains(q);
                if (match) { list.addView(nameCard(i)); shown++; }
            }
            if (shown == 0) list.addView(text("No matching names", 15, inkMuted, false));
        };
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { fill.run(); }
        });
        fill.run();
        line("Meanings are concise translations; consult trusted Islamic references for detailed study.", 12);
    }
    private View nameCard(int i) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(cardBg());
        card.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(4), 0, dp(4));
        card.setLayoutParams(lp);
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView num = text(String.valueOf(i + 1), 13, inkMuted, true);
        TextView ar = text(namesArabic[i], 26, primary, false);
        ar.setGravity(Gravity.RIGHT);
        ar.setTextDirection(View.TEXT_DIRECTION_RTL);
        top.addView(num, new LinearLayout.LayoutParams(-2, -2));
        top.addView(ar, new LinearLayout.LayoutParams(0, -2, 1f));
        card.addView(top);
        card.addView(text(namesEn[i], 16, ink, true));
        card.addView(text(namesTa[i], 14, inkSoft, false));
        return card;
    }

    private void showQuran() {
        clear("Quran Bookmark & Khatam");
        final int read = prefs.getInt("khatam_pages", 0);
        beginCard();
        overline("Bookmark");
        stat("Page " + prefs.getInt("quran_page", 1), "Last saved Quran page (1–604)");
        secondary("Save bookmark", () -> {
            // Not edit(): that helper adds the field to the screen, and a view with a parent can't be a dialog view.
            EditText e = new EditText(this);
            e.setSingleLine(true);
            e.setHint("Enter Quran page (1–604)");
            e.setInputType(InputType.TYPE_CLASS_NUMBER);
            Ui.styleInput(e);
            android.widget.FrameLayout box = new android.widget.FrameLayout(this);
            box.setPadding(dp(20), dp(8), dp(20), 0);
            box.addView(e);
            new AlertDialog.Builder(this).setTitle("Save bookmark").setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    int p = number(e.getText().toString(), 1);
                    if (p < 1 || p > 604) { toast("Enter a page from 1 to 604"); return; }
                    prefs.edit().putInt("quran_page", p).apply();
                    showQuran();
                }).setNegativeButton("Cancel", null).show();
        });
        endCard();
        beginCard();
        overline("Khatam progress");
        stat(read + " / 604", String.format(Locale.US, "%.1f%% of the Quran read", read * 100.0 / 604));
        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(604);
        bar.setProgress(read);
        bar.setProgressTintList(ColorStateList.valueOf(primary));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(divider));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, dp(8));
        plp.setMargins(0, dp(6), 0, dp(10));
        target.addView(bar, plp);
        button("＋ Mark one page read", () -> { prefs.edit().putInt("khatam_pages", Math.min(604, read + 1)).apply(); showQuran(); });
        secondary("＋ Add 5 pages", () -> { prefs.edit().putInt("khatam_pages", Math.min(604, read + 5)).apply(); showQuran(); });
        secondary("Reset progress", () -> new AlertDialog.Builder(this).setMessage("Reset your reading progress?")
            .setPositiveButton("Reset", (d, w) -> { prefs.edit().putInt("khatam_pages", 0).apply(); showQuran(); })
            .setNegativeButton("Cancel", null).show());
        endCard();
        line("Progress is saved on this device and is separate from the Quran reader.", 13);
    }

    private void showZakat() {
        clear("Zakat Calculator");
        line("Enter your zakatable assets in your own currency. This basic calculator applies 2.5% once you confirm that the Nisab and one lunar year conditions are met.", 15);
        final EditText cash = edit("Cash and bank balance");
        final EditText goldInput = edit("Gold / silver value");
        final EditText trade = edit("Business / investment assets");
        final EditText debt = edit("Short-term payable debts");
        final EditText nisab = edit("Current Nisab threshold");
        final TextView result = resultBox("Your estimate will appear here.");
        button("Calculate Zakat (2.5%)", () -> {
            double cashValue = amount(cash);
            double metalValue = amount(goldInput);
            double tradeValue = amount(trade);
            double debtValue = amount(debt);
            double n = amount(nisab);
            if (cashValue < 0 || metalValue < 0 || tradeValue < 0 || debtValue < 0) {
                toast("Amounts cannot be negative"); return;
            }
            if (n <= 0) { toast("Enter a current Nisab threshold greater than zero"); return; }
            double total = cashValue + metalValue + tradeValue - debtValue;
            if (total < 0) total = 0;
            double due = total >= n ? total * 0.025 : 0;
            result.setText("Net zakatable assets: " + fmt(total)
                + "\nNisab entered: " + fmt(n)
                + "\nEstimated Zakat (2.5%): " + fmt(due)
                + (total < n ? "\nBelow the entered Nisab threshold." : "\nNisab threshold reached."));
        });
        line("Use a current Nisab value from a trusted local Islamic authority and keep the currency the same for every field. This simple estimate does not decide which assets or debts qualify.", 13);
        line("Important: This is an estimate, not a fatwa. Zakat rules differ by asset type, debt, school of thought, valuation and lunar-year conditions. Confirm your situation with a qualified scholar.", 13);
    }

    private void showFasting() {
        clear("Fasting Tracker");
        JSONArray log = readFastLog();
        int recorded = log.length();
        int legacy = prefs.getInt("fast_count", 0);
        int ramadan = countFastType(log, "Ramadan");
        int qadha = countFastType(log, "Qadha (make-up)");
        int voluntary = countFastType(log, "Voluntary");
        String monthKey = new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
        int thisMonth = countFastMonth(log, monthKey);

        beginCard();
        overline("Fasts recorded on this device");
        stat(String.valueOf(recorded + legacy), "Total recorded fasts");
        rule();
        line("This month: " + thisMonth + "  ·  Ramadan: " + ramadan
                + "  ·  Qadha: " + qadha + "  ·  Voluntary: " + voluntary, 14);
        if (legacy > 0) {
            line("Older total from a previous tracker version: " + legacy
                    + " (date/type details were not stored)", 12);
        }
        endCard();

        line("Record one fast for a date. Your log stays on this device and can be shared as a simple text backup.", 14);
        button("＋ Record a fast", () -> {
            final String[] choices = {"Ramadan", "Qadha (make-up)", "Voluntary"};
            new AlertDialog.Builder(this).setTitle("Choose fast type").setItems(choices, (d, which) -> {
                String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
                JSONArray current = readFastLog();
                if (hasFastDate(current, today)) {
                    toast("A fast is already recorded for today");
                    return;
                }
                JSONObject entry = new JSONObject();
                try {
                    entry.put("date", today);
                    entry.put("type", choices[which]);
                    entry.put("created", System.currentTimeMillis());
                    current.put(entry);
                    saveFastLog(current);
                    toast(choices[which] + " fast recorded");
                    showFasting();
                } catch (Exception e) {
                    toast("Could not save this fast");
                }
            }).show();
        });

        JSONArray history = readFastLog();
        if (history.length() > 0) {
            beginCard();
            overline("Recent fasting history");
            int shown = 0;
            for (int i = history.length() - 1; i >= 0 && shown < 12; i--) {
                JSONObject entry = history.optJSONObject(i);
                if (entry == null) continue;
                String date = entry.optString("date", "");
                String type = entry.optString("type", "Fast");
                target.addView(text(formatFastDate(date) + "  ·  " + type, 15, ink, true));
                shown++;
            }
            endCard();
            secondary("Share fasting log", () -> share(buildFastLogText(history)));
            secondary("Undo last recorded fast", () -> new AlertDialog.Builder(this)
                .setMessage("Remove the most recently recorded fast?")
                .setPositiveButton("Remove", (d, w) -> {
                    JSONArray latest = readFastLog();
                    if (latest.length() > 0) {
                        latest.remove(latest.length() - 1);
                        saveFastLog(latest);
                        showFasting();
                    }
                }).setNegativeButton("Cancel", null).show());
        } else {
            line("No dated fasts recorded yet.", 13);
        }
        line("This is a personal record, not a ruling about which fasts are required or valid. Ask a qualified scholar about missed fasts and special circumstances.", 13);
        secondary("Reset all fasting records", () -> new AlertDialog.Builder(this)
            .setMessage("Delete all fasting records, including older count-only records, on this device?")
            .setPositiveButton("Delete", (d, w) -> { saveFastLog(new JSONArray()); prefs.edit().putInt("fast_count", 0).remove("fast_last_type").apply(); showFasting(); })
            .setNegativeButton("Cancel", null).show());
    }

    private JSONArray readFastLog() {
        try { return new JSONArray(prefs.getString("fast_log_v2", "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }

    private void saveFastLog(JSONArray log) {
        prefs.edit().putString("fast_log_v2", log.toString()).apply();
    }

    private int countFastType(JSONArray log, String type) {
        int count = 0;
        for (int i = 0; i < log.length(); i++) {
            JSONObject item = log.optJSONObject(i);
            if (item != null && type.equals(item.optString("type"))) count++;
        }
        return count;
    }

    private int countFastMonth(JSONArray log, String month) {
        int count = 0;
        for (int i = 0; i < log.length(); i++) {
            JSONObject item = log.optJSONObject(i);
            if (item != null && item.optString("date", "").startsWith(month + "-")) count++;
        }
        return count;
    }

    private boolean hasFastDate(JSONArray log, String date) {
        for (int i = 0; i < log.length(); i++) {
            JSONObject item = log.optJSONObject(i);
            if (item != null && date.equals(item.optString("date"))) return true;
        }
        return false;
    }

    private String formatFastDate(String value) {
        try {
            Date date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(value);
            return new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date);
        } catch (Exception e) { return value; }
    }

    private String buildFastLogText(JSONArray log) {
        StringBuilder out = new StringBuilder("DeenDaily – Fasting log\n\n");
        for (int i = log.length() - 1; i >= 0; i--) {
            JSONObject item = log.optJSONObject(i);
            if (item != null) out.append(formatFastDate(item.optString("date", "")))
                    .append(" · ").append(item.optString("type", "Fast")).append('\n');
        }
        return out.toString();
    }



    private void showQuiz() {
        quizScore = 0;
        quizIndex = 0;
        nextQuestion();
    }
    private void nextQuestion() {
        clear("Islamic Quiz");
        if (quizIndex >= quiz.length) {
            beginCard();
            overline("Quiz completed");
            stat(quizScore + " / " + quiz.length, quizScore == quiz.length ? "Perfect score, MashaAllah!" : "Keep learning and try again.");
            endCard();
            button("Play again", this::showQuiz);
            return;
        }
        final int idx = quizIndex;
        beginCard();
        overline("Question " + (idx + 1) + " of " + quiz.length);
        target.addView(text(quiz[idx][0], 19, ink, true));
        endCard();
        for (int i = 1; i <= 3; i++) {
            final String answer = quiz[idx][i];
            secondary(answer, () -> {
                if (answer.equals(quiz[idx][4])) { quizScore++; toast("Correct!"); }
                else toast("Correct answer: " + quiz[idx][4]);
                quizIndex++;
                nextQuestion();
            });
        }
    }

    private void addStoryCard(String title, String body) {
        beginCard();
        target.addView(text(title, 18, primary, true));
        target.addView(text(body, 15, ink, false));
        endCard();
    }

    private GradientDrawable makeBg(int color) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{color, 0xFF071C18});
        d.setCornerRadius(dp(16));
        d.setStroke(dp(1), IMG_GOLD);
        return d;
    }

    // ---- Dua of the Day ----
    private void showDua() {
        clear("Dua of the Day");
        int idx = (Calendar.getInstance().get(Calendar.DAY_OF_YEAR) + duaShift) % duas.length;
        final String[] d = duas[idx];
        verseCard("Dua", d[0], d[2], d[1], d[3]);
        button("Share as image", () -> shareCard(d[0], d[1], d[3]));
        secondary("Next dua ▶", () -> { duaShift++; showDua(); });
        secondary("Share as text", () -> share("DeenDaily – Dua\n\n" + d[0] + "\n" + d[1] + "\n" + d[3]));
        line("A new dua is shown every day.", 13);
    }

    private void guideCard(String title, String[][] steps) {
        beginCard();
        TextView t = text(title, 19, primary, true);
        t.setTypeface(Typeface.SERIF, Typeface.BOLD);
        target.addView(t);
        for (int i = 0; i < steps.length; i++) {
            if (i > 0) rule();
            target.addView(text((i + 1) + ".  " + steps[i][0], 15, ink, false));
            target.addView(text(steps[i][1], 14, inkSoft, false));
        }
        endCard();
    }

    // ---- Islamic events ----
    private void showEvents() {
        clear("Islamic Events");
        line("Dates are calculated and can differ by a day from your local moon-sighting announcement. You can adjust the Hijri offset in the Hijri calendar screen.", 13);
        final int offset = Prefs.getHijriOffset(this);
        ArrayList<Object[]> found = new ArrayList<>(); // {String[] event, Calendar date, Integer daysAway}
        for (String[] ev : events) {
            int hm = Integer.parseInt(ev[2]);
            int hd = Integer.parseInt(ev[3]);
            Calendar c = Calendar.getInstance();
            for (int i = 0; i < 400; i++) {
                HijriDate h = HijriDate.from(c, offset);
                if (h.month == hm && h.day == hd) {
                    found.add(new Object[]{ev, c.clone(), Integer.valueOf(i)});
                    break;
                }
                c.add(Calendar.DAY_OF_YEAR, 1);
            }
        }
        Collections.sort(found, new Comparator<Object[]>() {
            @Override public int compare(Object[] a, Object[] b) {
                return ((Integer) a[2]).compareTo((Integer) b[2]);
            }
        });
        for (Object[] row : found) {
            final String[] ev = (String[]) row[0];
            final Calendar when = (Calendar) row[1];
            int away = ((Integer) row[2]).intValue();
            HijriDate hd = HijriDate.from(when, offset);
            String hijri = hd.day + " " + HijriDate.MONTHS_EN[hd.month - 1] + " " + hd.year + " AH";
            String date = String.format(Locale.US, "%1$ta, %1$td %1$tb %1$tY", when);
            String countdown = away == 0 ? "Today" : (away == 1 ? "Tomorrow" : "In " + away + " days");
            beginCard();
            target.addView(text(ev[0], 16, ink, true));
            target.addView(text(ev[1], 14, inkSoft, false));
            line(hijri + "  ·  " + date, 14);
            target.addView(text(countdown, 17, primary, true));
            secondary("Add to calendar", () -> addToCalendar(ev[0], when));
            endCard();
        }
        line("Adding to your calendar lets your calendar app remind you before the day.", 13);
    }

    // ---- Zakat al-Fitr ----
    private void showFitr() {
        clear("Zakat al-Fitr");
        line("Zakat al-Fitr is given for every person (including children) before the Eid prayer. Enter the details to estimate the amount.", 15);
        line("ஜகாத்துல் ஃபித்ர் ஒவ்வொருவருக்கும் (குழந்தைகள் உட்பட) ஈத் தொழுகைக்கு முன் வழங்கப்பட வேண்டும்.", 14);
        final EditText people = edit("Number of people");
        final EditText kg = edit("Staple food per person (kg)");
        kg.setText("2.5");
        final EditText price = edit("Price of the staple per kg (your currency)");
        final TextView result = resultBox("Your estimate will appear here.");
        button("Calculate", () -> {
            double n = amount(people), w = amount(kg), pr = amount(price);
            if (n <= 0 || w <= 0 || pr <= 0) { toast("Fill in all three fields"); return; }
            double totalKg = n * w;
            result.setText("Per person: " + fmt(w * pr) + "\nTotal weight: " + fmt(totalKg) + " kg\nTotal to give: " + fmt(totalKg * pr));
        });
        line("One sa' is estimated differently by scholars (roughly 2 to 3 kg), so the 2.5 kg above is only a starting value. Your mosque or jamaat usually announces the amount; follow it.", 13);
        line("ஒரு ஸாஉ அளவு அறிஞர்களிடையே சற்று வேறுபடும் (சுமார் 2–3 கிலோ). உங்கள் பள்ளிவாசல்/ஜமாஅத் அறிவிக்கும் அளவைப் பின்பற்றவும்.", 13);
    }

    // ---- Fidya ----
    private void showFidya() {
        clear("Fidya (missed fasts)");
        line("Fidya is feeding one poor person for each fast missed, for people who are permanently unable to fast (for example old age or a long-term illness).", 15);
        final EditText days = edit("Number of fasts");
        final EditText rate = edit("Amount per fast (cost of feeding one poor person)");
        final TextView result = resultBox("Your estimate will appear here.");
        button("Calculate", () -> {
            double n = amount(days), r = amount(rate);
            if (n <= 0 || r <= 0) { toast("Fill in both fields"); return; }
            result.setText("Fasts: " + (int) n + "\nTotal fidya: " + fmt(n * r));
        });
        line("If you can make up the fasts later, that is the rule instead of fidya. Cases such as pregnancy, breastfeeding or deliberately broken fasts are treated differently; please ask a qualified scholar.", 13);
        line("இது ஒரு மதிப்பீடு மட்டுமே, ஃபத்வா அல்ல. தகுதியுள்ள ஆலிமிடம் உறுதி செய்யவும்.", 13);
    }

    // ---- Share card (image) ----
    private void drawStar(Canvas c, float cx, float cy, float outer, float inner, int color) {
        Path p = new Path();
        for (int i = 0; i < 16; i++) {
            double ang = Math.toRadians(i * 22.5 - 90);
            float r = (i % 2 == 0) ? outer : inner;
            float x = (float) (cx + r * Math.cos(ang));
            float y = (float) (cy + r * Math.sin(ang));
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.close();
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);
        c.drawPath(p, paint);
    }
    private Bitmap buildCard(String arabicText, String body, String source) {
        final int w = 1080, h = 1350, margin = 110;
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new LinearGradient(0, 0, w, h, 0xFF073D32, 0xFF071C18, Shader.TileMode.CLAMP));
        c.drawRect(new RectF(0, 0, w, h), bg);
        Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        glow.setShader(new RadialGradient(w / 2f, h * 0.45f, 700f, 0x30D6B56D, 0x00D6B56D, Shader.TileMode.CLAMP));
        c.drawRect(new RectF(0, 0, w, h), glow);

        Paint frame = new Paint(Paint.ANTI_ALIAS_FLAG);
        frame.setStyle(Paint.Style.STROKE);
        frame.setColor(IMG_GOLD);
        frame.setStrokeWidth(4);
        c.drawRoundRect(new RectF(40, 40, w - 40, h - 40), 32, 32, frame);
        frame.setStrokeWidth(1.5f);
        frame.setAlpha(110);
        c.drawRoundRect(new RectF(62, 62, w - 62, h - 62), 22, 22, frame);

        Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
        ln.setColor(IMG_GOLD);
        ln.setStrokeWidth(2f);
        ln.setAlpha(170);
        float oy = 190f;
        c.drawLine(w / 2f - 200, oy, w / 2f - 56, oy, ln);
        c.drawLine(w / 2f + 56, oy, w / 2f + 200, oy, ln);
        drawStar(c, w / 2f, oy, 30, 13, IMG_GOLD);

        int textWidth = w - 2 * margin;
        TextPaint pa = new TextPaint(Paint.ANTI_ALIAS_FLAG); pa.setColor(IMG_GOLD);
        TextPaint pb = new TextPaint(Paint.ANTI_ALIAS_FLAG); pb.setColor(IMG_TEXT);
        TextPaint ps = new TextPaint(Paint.ANTI_ALIAS_FLAG); ps.setColor(IMG_SOFT);
        final int gapA = 70, gapB = 54;
        float scale = 1f;
        int tries = 0;
        StaticLayout la, lb, ls;
        int total;
        do {
            pa.setTextSize(68 * scale);
            pb.setTextSize(42 * scale);
            ps.setTextSize(32 * scale);
            la = new StaticLayout(arabicText, pa, textWidth, Layout.Alignment.ALIGN_CENTER, 1.35f, 0f, false);
            lb = new StaticLayout(body, pb, textWidth, Layout.Alignment.ALIGN_CENTER, 1.25f, 0f, false);
            ls = new StaticLayout(source, ps, textWidth, Layout.Alignment.ALIGN_CENTER, 1.0f, 0f, false);
            total = la.getHeight() + gapA + lb.getHeight() + gapB + ls.getHeight();
            scale -= 0.15f;
            tries++;
        } while (total > 880 && tries < 3);

        float top = Math.max(290f, (h - total) / 2f + 20f);
        float yBody = top + la.getHeight() + gapA;
        float ySource = yBody + lb.getHeight() + gapB;
        c.save(); c.translate(margin, top); la.draw(c); c.restore();
        c.drawLine(w / 2f - 60, top + la.getHeight() + gapA / 2f, w / 2f + 60, top + la.getHeight() + gapA / 2f, ln);
        c.save(); c.translate(margin, yBody); lb.draw(c); c.restore();
        c.save(); c.translate(margin, ySource); ls.draw(c); c.restore();

        Paint brand = new Paint(Paint.ANTI_ALIAS_FLAG);
        brand.setColor(IMG_GOLD);
        brand.setTextAlign(Paint.Align.CENTER);
        brand.setTextSize(32);
        brand.setLetterSpacing(0.3f);
        c.drawText("DEENDAILY", w / 2f, h - 100, brand);
        return b;
    }
    private void showGuide() {
        clear("Salah & Wudu Guide");
        guideCard("How to make Wudu (ablution)", new String[][]{
            {"Make the intention in your heart and say “Bismillah”.", "மனதில் எண்ணம் (நிய்யத்) கொண்டு “பிஸ்மில்லாஹ்” கூறவும்."},
            {"Wash both hands up to the wrists, 3 times.", "இரு கைகளையும் மணிக்கட்டு வரை 3 முறை கழுவவும்."},
            {"Rinse the mouth, 3 times.", "வாயை 3 முறை கொப்பளிக்கவும்."},
            {"Sniff water into the nose and blow it out, 3 times.", "மூக்கில் தண்ணீர் இழுத்து சிந்தவும், 3 முறை."},
            {"Wash the face, 3 times (hairline to chin, ear to ear).", "முகத்தை 3 முறை கழுவவும் (நெற்றி முடியிலிருந்து தாடை வரை, ஒரு காதிலிருந்து மறு காது வரை)."},
            {"Wash the right arm up to and including the elbow, then the left, 3 times each.", "வலது கையை முழங்கையுடன் சேர்த்துக் கழுவவும், பின்னர் இடது கை; ஒவ்வொன்றும் 3 முறை."},
            {"Wipe the head with wet hands.", "ஈரக் கைகளால் தலையை மஸஹ் செய்யவும்."},
            {"Wipe the ears.", "காதுகளை மஸஹ் செய்யவும்."},
            {"Wash the right foot up to and including the ankle, then the left, 3 times each.", "வலது பாதத்தை கணுக்காலுடன் சேர்த்துக் கழுவவும், பின்னர் இடது; ஒவ்வொன்றும் 3 முறை."}
        });
        line("Common things that break wudu: using the toilet, passing wind, deep sleep, loss of consciousness.", 14);
        line("உளூவை முறிப்பவை (பொதுவாக): மலஜலம் கழித்தல், காற்றுப் பிரிதல், ஆழ்ந்த உறக்கம், சுயநினைவு இழப்பு.", 14);
        guideCard("How to pray (2 rak'ah outline)", new String[][]{
            {"Face the Qibla and make the intention for the prayer.", "கிப்லாவை முன்னோக்கி தொழுகைக்கு எண்ணம் (நிய்யத்) கொள்ளவும்."},
            {"Say “Allahu Akbar” and raise your hands (Takbir).", "“அல்லாஹு அக்பர்” என்று கைகளை உயர்த்தவும் (தக்பீர்)."},
            {"Standing (Qiyam): recite Surah Al-Fatihah, then another surah or a few verses.", "நிலை (கியாம்): சூரா அல்-பாத்திஹா ஓதி, பின்னர் மற்றொரு சூரா அல்லது சில வசனங்கள் ஓதவும்."},
            {"Ruku: say “Allahu Akbar”, bow, and say “Subhana Rabbiyal Azim” 3 times.", "ருகூஃ: “அல்லாஹு அக்பர்” கூறி குனிந்து “சுப்ஹான ரப்பியல் அழீம்” 3 முறை கூறவும்."},
            {"Rise saying “Sami Allahu liman hamidah”, then “Rabbana lakal hamd”.", "எழுந்து “ஸமிஅல்லாஹு லிமன் ஹமிதஹ்” என்றும் “ரப்பனா லகல் ஹம்து” என்றும் கூறவும்."},
            {"Sujud: say “Allahu Akbar” and prostrate (forehead, nose, palms, knees and toes on the ground); say “Subhana Rabbiyal A'la” 3 times.", "ஸஜ்தா: “அல்லாஹு அக்பர்” கூறி நெற்றி, மூக்கு, உள்ளங்கைகள், முழங்கால்கள், கால் விரல்கள் தரையில் படும்படி விழவும்; “சுப்ஹான ரப்பியல் அஃலா” 3 முறை கூறவும்."},
            {"Sit briefly, then make a second sujud the same way.", "சிறிது அமர்ந்து, அதே போல் இரண்டாம் ஸஜ்தா செய்யவும்."},
            {"Stand for the second rak'ah and repeat steps 3 to 7.", "இரண்டாம் ரக்அத்துக்கு எழுந்து 3 முதல் 7 வரை மீண்டும் செய்யவும்."},
            {"After the second rak'ah, sit for Tashahhud. In 3- or 4-rak'ah prayers, stand again after the first Tashahhud and complete the remaining rak'ahs.", "இரண்டாம் ரக்அத்துக்குப் பின் தஷஹ்ஹுதுக்கு அமரவும். 3 அல்லது 4 ரக்அத் தொழுகையில் முதல் தஷஹ்ஹுதுக்குப் பின் மீண்டும் எழுந்து மீதமுள்ள ரக்அத்களைத் தொழவும்."},
            {"At the end, sit for Tashahhud, send salawat on the Prophet (peace be upon him) and make a dua, then give salam to the right and to the left: “Assalamu alaikum wa rahmatullah”.", "இறுதியில் தஷஹ்ஹுது, நபி (ஸல்) மீது ஸலவாத், துஆ ஓதி, வலப்புறமும் இடப்புறமும் “அஸ்ஸலாமு அலைக்கும் வரஹ்மதுல்லாஹ்” கூறி ஸலாம் கொடுக்கவும்."}
        });
        line("Fard rak'ahs: Fajr 2 · Dhuhr 4 · Asr 4 · Maghrib 3 · Isha 4.", 15);
        line("ஃபர்ளு ரக்அத்: ஃபஜ்ர் 2 · லுஹர் 4 · அஸ்ர் 4 · மஃரிப் 3 · இஷா 4.", 15);
        line("Small details (hand position, some wordings) differ between madhhabs. Learn with a teacher and follow your own school.", 13);
    }
    private void showStories() {
        clear("Islamic Stories");
        story("Prophet Yunus (AS)","The Prophet Yunus (AS) called his people to worship Allah. When he left, he was swallowed by a great fish. In the darkness, he turned to Allah with sincere repentance and the well-known dua. Allah rescued him. This story reminds us never to lose hope in Allah's mercy.",
            "Prophet Musa (AS)","Prophet Musa (AS) stood before Pharaoh and called him to worship Allah. By Allah's command, the sea parted for Musa and the Children of Israel. The story teaches trust in Allah even when a situation seems impossible.",
            "Prophet Ibrahim (AS)","Prophet Ibrahim (AS) called his people away from idol worship. He showed courage and complete trust in Allah. His life is remembered for sincere faith, sacrifice and obedience.");
        line("Short summaries for learning. Read the Quran and authentic sources for the full accounts.", 13);
    }
    private void story(String title1,String body1,String title2,String body2,String title3,String body3) {
        addStoryCard(title1,body1); addStoryCard(title2,body2); addStoryCard(title3,body3);
    }
    private String fmt(double v) { return String.format(Locale.US, "%.2f", v); }
    private double amount(EditText e) {
        try { return Double.parseDouble(e.getText().toString().replace(",","").trim()); }
        catch(Exception ex) { return 0; }
    }
    private int number(String s, int fallback) {
        try { return Integer.parseInt(s.trim()); } catch(Exception e) { return fallback; }
    }
    private void share(String s) {
        Intent i=new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.putExtra(Intent.EXTRA_TEXT,s);
        startActivity(Intent.createChooser(i,"Share with"));
    }
    private void shareCard(String arabicText, String body, String source) {
        try {
            Bitmap bmp = buildCard(arabicText, body, source);
            Uri uri = saveToGallery(bmp);
            if (uri == null) { // Android 9 and older: share the text instead
                share(arabicText + "\n" + body + "\n" + source);
                return;
            }
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("image/png");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "Share image"));
        } catch (Exception e) {
            toast("Could not create the image");
        }
    }
    private Uri saveToGallery(Bitmap bmp) throws IOException {
        if (Build.VERSION.SDK_INT < 29) return null;
        ContentValues v = new ContentValues();
        v.put(MediaStore.Images.Media.DISPLAY_NAME, "deendaily_" + System.currentTimeMillis() + ".png");
        v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/DeenDaily");
        v.put(MediaStore.Images.Media.IS_PENDING, 1);
        Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
        if (uri == null) return null;
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null || !bmp.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                getContentResolver().delete(uri, null, null);
                return null;
            }
        }
        ContentValues done = new ContentValues();
        done.put(MediaStore.Images.Media.IS_PENDING, 0);
        getContentResolver().update(uri, done, null, null);
        return uri;
    }
    private void addToCalendar(String title, Calendar when) {
        try {
            Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            utc.clear();
            utc.set(when.get(Calendar.YEAR), when.get(Calendar.MONTH), when.get(Calendar.DAY_OF_MONTH));
            long t = utc.getTimeInMillis();
            Intent i = new Intent(Intent.ACTION_INSERT)
                .setData(CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, t)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, t)
                .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
                .putExtra(CalendarContract.Events.TITLE, title);
            startActivity(i);
        } catch (Exception e) {
            toast("No calendar app found");
        }
    }
}
