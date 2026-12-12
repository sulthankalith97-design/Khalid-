package com.deendaily.app;

import android.app.Application;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

/** Applies the saved Light/Dark/System choice and defaults the app language to English. */
public class DeenApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(Prefs.nightMode(this));

        // First launch only: start in English. The user can change it in Settings > App language.
        SharedPreferences sp = getSharedPreferences("deen_app_init", MODE_PRIVATE);
        if (!sp.getBoolean("lang_default_set", false)) {
            sp.edit().putBoolean("lang_default_set", true).apply();
            if (AppCompatDelegate.getApplicationLocales().isEmpty()) {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("en"));
            }
        }
    }
}
