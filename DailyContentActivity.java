package com.deendaily.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/** Daily Ayah and Hadith screen. Content is bundled locally and works offline. */
public class DailyContentActivity extends AppCompatActivity {

    private static class DailyItem {
        final String arabic;
        final String tamil;
        final String english;
        final String reference;

        DailyItem(String arabic, String tamil, String english, String reference) {
            this.arabic = arabic;
            this.tamil = tamil;
            this.english = english;
            this.reference = reference;
        }
    }

    // Quran translations are concise renderings; always show the exact Quran reference.
    private static final DailyItem[] AYAHS = {
        new DailyItem(
            "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا",
            "நிச்சயமாக, துன்பத்துடன் இலகுவும் இருக்கிறது. நிச்சயமாக, துன்பத்துடன் இலகுவும் இருக்கிறது.",
            "For indeed, with hardship comes ease. Indeed, with hardship comes ease.",
            "Quran 94:5–6"
        ),
        new DailyItem(
            "وَهُوَ مَعَكُمْ أَيْنَ مَا كُنْتُمْ ۚ وَاللَّهُ بِمَا تَعْمَلُونَ بَصِيرٌ",
            "நீங்கள் எங்கே இருந்தாலும் அவன் உங்களுடன் இருக்கிறான். நீங்கள் செய்பவற்றை அல்லாஹ் பார்ப்பவன்.",
            "He is with you wherever you are. And Allah sees whatever you do.",
            "Quran 57:4 (excerpt)"
        ),
        new DailyItem(
            "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا",
            "அல்லாஹ் எந்த ஓர் ஆன்மாவுக்கும் அதன் சக்திக்கு மேல் சுமையை ஏற்படுத்துவதில்லை.",
            "Allah does not burden a soul beyond what it can bear.",
            "Quran 2:286 (excerpt)"
        )
    };

    private static final DailyItem[] HADITHS = {
        new DailyItem(
            "إِنَّمَا الْأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى",
            "செயல்கள் அனைத்தும் எண்ணங்களைப் பொறுத்தே அமைகின்றன. ஒவ்வொருவருக்கும் அவர் எண்ணியதே கிடைக்கும்.",
            "Actions are judged by intentions, and every person will have only what they intended.",
            "Sahih al-Bukhari 1; Sahih Muslim 1907"
        ),
        new DailyItem(
            "مَنْ لَا يَرْحَمُ لَا يُرْحَمُ",
            "இரக்கம் காட்டாதவருக்கு இரக்கம் காட்டப்படாது.",
            "Whoever does not show mercy will not be shown mercy.",
            "Sahih al-Bukhari 5997; Sahih Muslim 2319"
        ),
        new DailyItem(
            "الطُّهُورُ شَطْرُ الْإِيمَانِ",
            "தூய்மை ஈமானின் பாதியாகும்.",
            "Purity is half of faith.",
            "Sahih Muslim 223"
        )
    };

    private TextView dateText, ayahArabic, ayahTamil, ayahEnglish, ayahReference;
    private TextView hadithArabic, hadithTamil, hadithEnglish, hadithReference;
    private Button favoriteButton;
    private String favoriteKey;
    private boolean isFavorite;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_daily_content);

        dateText = findViewById(R.id.dailyDate);
        ayahArabic = findViewById(R.id.ayahArabic);
        ayahTamil = findViewById(R.id.ayahTamil);
        ayahEnglish = findViewById(R.id.ayahEnglish);
        ayahReference = findViewById(R.id.ayahReference);
        hadithArabic = findViewById(R.id.hadithArabic);
        hadithTamil = findViewById(R.id.hadithTamil);
        hadithEnglish = findViewById(R.id.hadithEnglish);
        hadithReference = findViewById(R.id.hadithReference);
        favoriteButton = findViewById(R.id.dailyFavoriteButton);

        findViewById(R.id.dailyBackButton).setOnClickListener(v -> finish());
        findViewById(R.id.dailyShareButton).setOnClickListener(v -> shareDailyContent());
        favoriteButton.setOnClickListener(v -> toggleFavorite());

        showTodayContent();
            Ui.animateImportantControls(getWindow().getDecorView());
    }

    private void showTodayContent() {
        Calendar today = Calendar.getInstance();
        dateText.setText(new SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault())
                .format(today.getTime()));

        int index = (today.get(Calendar.DAY_OF_YEAR) - 1) % AYAHS.length;
        DailyItem ayah = AYAHS[index];
        DailyItem hadith = HADITHS[index];

        ayahArabic.setText(ayah.arabic);
        ayahTamil.setText(ayah.tamil);
        ayahEnglish.setText(ayah.english);
        ayahReference.setText(ayah.reference);

        hadithArabic.setText(hadith.arabic);
        hadithTamil.setText(hadith.tamil);
        hadithEnglish.setText(hadith.english);
        hadithReference.setText(hadith.reference);

        favoriteKey = "deen_daily_" + today.get(Calendar.YEAR) + "_"
                + today.get(Calendar.DAY_OF_YEAR);
        SharedPreferences prefs = getSharedPreferences("deen_daily_content", MODE_PRIVATE);
        isFavorite = prefs.getBoolean(favoriteKey, false);
        updateFavoriteButton();
    }

    private void toggleFavorite() {
        isFavorite = !isFavorite;
        getSharedPreferences("deen_daily_content", MODE_PRIVATE)
                .edit().putBoolean(favoriteKey, isFavorite).apply();
        updateFavoriteButton();
        Toast.makeText(this, isFavorite ? "Saved to favorites" : "Removed from favorites",
                Toast.LENGTH_SHORT).show();
    }

    private void updateFavoriteButton() {
        favoriteButton.setText(isFavorite ? "♥ Saved" : "♡ Save");
    }

    private void shareDailyContent() {
        String shareText = "DeenDaily – Daily Ayah & Hadith\n\n"
                + "AYAH\n" + ayahArabic.getText() + "\n"
                + ayahTamil.getText() + "\n" + ayahEnglish.getText() + "\n"
                + ayahReference.getText() + "\n\n"
                + "HADITH\n" + hadithArabic.getText() + "\n"
                + hadithTamil.getText() + "\n" + hadithEnglish.getText() + "\n"
                + hadithReference.getText() + "\n\nDeenDaily App";

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, shareText);
        startActivity(Intent.createChooser(intent, "Share Daily Ayah & Hadith"));
    }
}
