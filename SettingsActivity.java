package com.deendaily.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.os.LocaleListCompat;

import com.deendaily.app.databinding.ActivitySettingsBinding;

import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {

    // Same order in both arrays. Sri Lanka, then India, then others. Coordinates are city-centre approximations.
    private static final String[] CITY_NAMES = {
            "Colombo, Sri Lanka",
            "Kandy, Sri Lanka",
            "Galle, Sri Lanka",
            "Jaffna, Sri Lanka",
            "Trincomalee, Sri Lanka",
            "Batticaloa, Sri Lanka",
            "Negombo, Sri Lanka",
            "Kalmunai, Sri Lanka",
            "Akkaraipattu, Sri Lanka",
            "Beruwala, Sri Lanka",
            "Kalutara, Sri Lanka",
            "Gampaha, Sri Lanka",
            "Matale, Sri Lanka",
            "Kurunegala, Sri Lanka",
            "Anuradhapura, Sri Lanka",
            "Puttalam, Sri Lanka",
            "Mannar, Sri Lanka",
            "Vavuniya, Sri Lanka",
            "Kilinochchi, Sri Lanka",
            "Ampara, Sri Lanka",
            "Hambantota, Sri Lanka",
            "Matara, Sri Lanka",
            "Ratnapura, Sri Lanka",
            "Badulla, Sri Lanka",
            "Nuwara Eliya, Sri Lanka",
            "Chennai, India",
            "Madurai, India",
            "Coimbatore, India",
            "Tiruchirappalli, India",
            "Salem, India",
            "Tirunelveli, India",
            "Vellore, India",
            "Erode, India",
            "Thanjavur, India",
            "Kozhikode, India",
            "Kochi, India",
            "Thiruvananthapuram, India",
            "Malappuram, India",
            "Kannur, India",
            "Thrissur, India",
            "Bengaluru, India",
            "Hyderabad, India",
            "Mumbai, India",
            "Delhi, India",
            "Kolkata, India",
            "Lucknow, India",
            "Ahmedabad, India",
            "Bhopal, India",
            "Patna, India",
            "Jaipur, India",
            "Srinagar, India",
            "Makkah, Saudi Arabia",
            "Madinah, Saudi Arabia",
            "Dubai, UAE",
            "Doha, Qatar",
            "Kuwait City, Kuwait",
            "Dhaka, Bangladesh",
            "Karachi, Pakistan",
            "Kuala Lumpur, Malaysia",
            "Singapore",
            "London, United Kingdom",
            "New York, USA",
            "Toronto, Canada"
    };

    private static final double[][] CITY_COORDS = {
            {6.9271, 79.8612},
            {7.2906, 80.6337},
            {6.0535, 80.221},
            {9.6615, 80.0255},
            {8.5874, 81.2152},
            {7.731, 81.6747},
            {7.2008, 79.8737},
            {7.4167, 81.8167},
            {7.2167, 81.85},
            {6.4788, 79.9828},
            {6.5854, 79.9607},
            {7.0873, 79.9925},
            {7.4675, 80.6234},
            {7.4863, 80.3647},
            {8.3114, 80.4037},
            {8.0408, 79.8394},
            {8.981, 79.9044},
            {8.7514, 80.4971},
            {9.3803, 80.377},
            {7.2997, 81.6747},
            {6.1241, 81.1185},
            {5.9549, 80.555},
            {6.6828, 80.3992},
            {6.9934, 81.055},
            {6.9497, 80.7891},
            {13.0827, 80.2707},
            {9.9252, 78.1198},
            {11.0168, 76.9558},
            {10.7905, 78.7047},
            {11.6643, 78.146},
            {8.7139, 77.7567},
            {12.9165, 79.1325},
            {11.341, 77.7172},
            {10.787, 79.1378},
            {11.2588, 75.7804},
            {9.9312, 76.2673},
            {8.5241, 76.9366},
            {11.051, 76.0711},
            {11.8745, 75.3704},
            {10.5276, 76.2144},
            {12.9716, 77.5946},
            {17.385, 78.4867},
            {19.076, 72.8777},
            {28.6139, 77.209},
            {22.5726, 88.3639},
            {26.8467, 80.9462},
            {23.0225, 72.5714},
            {23.2599, 77.4126},
            {25.5941, 85.1376},
            {26.9124, 75.7873},
            {34.0837, 74.7973},
            {21.4225, 39.8262},
            {24.4672, 39.6111},
            {25.2048, 55.2708},
            {25.2854, 51.531},
            {29.3759, 47.9774},
            {23.8103, 90.4125},
            {24.8607, 67.0011},
            {3.139, 101.6869},
            {1.3521, 103.8198},
            {51.5074, -0.1278},
            {40.7128, -74.006},
            {43.6532, -79.3832}
    };

    private ActivitySettingsBinding binding;
    private CheckBox[] prayerChecks; // same order as AzanScheduler.PRAYERS
    private MediaPlayer previewPlayer;

    /** Switch waiting for the notification permission result (adhkar or fasting reminders). */
    private com.google.android.material.materialswitch.MaterialSwitch pendingReminderSwitch;

    private final ActivityResultLauncher<String> reminderPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                com.google.android.material.materialswitch.MaterialSwitch sw = pendingReminderSwitch;
                pendingReminderSwitch = null;
                if (sw == null) return;
                if (granted) {
                    setReminderPref(sw, true);
                } else {
                    sw.setChecked(false); // listener stores "disabled"
                }
            });

    private final ActivityResultLauncher<String> notifPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    Prefs.setAzanEnabled(this, true);
                    AzanScheduler.scheduleNext(this);
                    updateNotificationControls();
                } else {
                    // Triggers the switch listener, which stores "disabled"
                    binding.swAzan.setChecked(false);
                }
            });

    /** One row per prayer: name, [-] value [+] in minutes. */
    private void buildAdjustRows() {
        final int[] idx = {PrayerTimeCalculator.FAJR, PrayerTimeCalculator.DHUHR,
                PrayerTimeCalculator.ASR, PrayerTimeCalculator.MAGHRIB, PrayerTimeCalculator.ISHA};
        final float d = getResources().getDisplayMetrics().density;
        binding.llAdjust.removeAllViews();
        for (final int prayer : idx) {
            android.widget.LinearLayout row = new android.widget.LinearLayout(this);
            row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);

            android.widget.TextView name = new android.widget.TextView(this);
            name.setText(PrayerNames.RES[prayer]);
            name.setTextSize(16);
            name.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.text_secondary));
            row.addView(name, new android.widget.LinearLayout.LayoutParams(0,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            final android.widget.TextView value = new android.widget.TextView(this);
            value.setTextSize(16);
            value.setGravity(android.view.Gravity.CENTER);
            value.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.text_secondary));
            value.setMinWidth((int) (56 * d));

            android.widget.Button minus = new android.widget.Button(this, null, 0,
                    com.google.android.material.R.style.Widget_Material3_Button_TextButton);
            minus.setText("\u2212");
            android.widget.Button plus = new android.widget.Button(this, null, 0,
                    com.google.android.material.R.style.Widget_Material3_Button_TextButton);
            plus.setText("+");
            int green = androidx.core.content.ContextCompat.getColor(this, R.color.primary);
            minus.setTextColor(green);
            plus.setTextColor(green);
            minus.setMinWidth((int) (48 * d));
            plus.setMinWidth((int) (48 * d));
            minus.setMinimumWidth((int) (48 * d));
            plus.setMinimumWidth((int) (48 * d));

            showAdjust(value, Prefs.getAdjust(this, prayer));
            minus.setOnClickListener(v -> changeAdjust(prayer, -1, value));
            plus.setOnClickListener(v -> changeAdjust(prayer, +1, value));

            row.addView(minus);
            row.addView(value);
            row.addView(plus);
            binding.llAdjust.addView(row);
        }
    }

    private void changeAdjust(int prayer, int delta, android.widget.TextView value) {
        int next = Math.max(-15, Math.min(15, Prefs.getAdjust(this, prayer) + delta));
        Prefs.setAdjust(this, prayer, next);
        showAdjust(value, next);
        AzanScheduler.scheduleNext(this);
        ReminderScheduler.scheduleNext(this);
        PrayerWidgetProvider.updateAll(this);
    }

    private static void showAdjust(android.widget.TextView tv, int m) {
        tv.setText(m > 0 ? "+" + m : String.valueOf(m));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        BottomNav.attach(this, BottomNav.SETTINGS);

        // Order must match AzanScheduler.PRAYERS (Fajr, Dhuhr, Asr, Maghrib, Isha)
        prayerChecks = new CheckBox[]{
                binding.cbFajr, binding.cbDhuhr, binding.cbAsr, binding.cbMaghrib, binding.cbIsha};

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnAbout.setOnClickListener(v -> startActivity(new Intent(this, AboutActivity.class)));

        // Load current values first, then attach listeners
        binding.rgAsr.check(Prefs.isHanafi(this) ? R.id.rbAsrHanafi : R.id.rbAsrStandard);
        binding.swAzan.setChecked(Prefs.isAzanEnabled(this));
        for (int i = 0; i < prayerChecks.length; i++) {
            prayerChecks[i].setChecked(Prefs.isPrayerNotifEnabled(this, AzanScheduler.PRAYERS[i]));
        }
        int[] themeIds = {R.id.rbThemeSystem, R.id.rbThemeLight, R.id.rbThemeDark};
        binding.rgTheme.check(themeIds[Prefs.getTheme(this)]);
        updateLocationText();
        updateNotificationControls();

        binding.rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            for (int i = 0; i < themeIds.length; i++) {
                if (themeIds[i] == checkedId && i != Prefs.getTheme(this)) {
                    Prefs.setTheme(this, i);
                    // Recreates open screens with the new colors
                    AppCompatDelegate.setDefaultNightMode(Prefs.nightMode(this));
                    break;
                }
            }
        });

        setupMethodPicker();

        binding.rgAsr.setOnCheckedChangeListener((group, checkedId) -> {
            Prefs.setHanafi(this, checkedId == R.id.rbAsrHanafi);
            onPrayerCalcChanged(); // alarms, reminders and widget all depend on the Asr time
        });

        buildAdjustRows();

        binding.btnChooseCity.setOnClickListener(v -> showCityDialog());

        binding.swAzan.setOnCheckedChangeListener((button, checked) -> {
            if (checked) {
                if (!NotificationHelper.canPostNotifications(this)) {
                    // Android 13+: ask first; the launcher callback finishes enabling
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                    return;
                }
                Prefs.setAzanEnabled(this, true);
            } else {
                Prefs.setAzanEnabled(this, false);
            }
            AzanScheduler.scheduleNext(this);
            updateNotificationControls();
        });

        for (int i = 0; i < prayerChecks.length; i++) {
            final int prayerIndex = AzanScheduler.PRAYERS[i];
            prayerChecks[i].setOnCheckedChangeListener((button, checked) -> {
                Prefs.setPrayerNotifEnabled(this, prayerIndex, checked);
                AzanScheduler.scheduleNext(this);
            });
        }

        binding.btnBattery.setOnClickListener(v -> openBatterySettings());

        buildSoundRows();
        binding.btnPreviewAdhan.setOnClickListener(v -> togglePreview());

        // App (UI) language: system default + 6 languages
        setupAppLanguagePicker();

        // Content language (verses, adhkar, meanings)
        final int[] langIds = {R.id.rbLangEn, R.id.rbLangTa, R.id.rbLangBoth};
        binding.rgLang.check(langIds[Prefs.getContentLang(this)]);
        binding.rgLang.setOnCheckedChangeListener((group, checkedId) -> {
            for (int i = 0; i < langIds.length; i++) {
                if (langIds[i] == checkedId) {
                    Prefs.setContentLang(this, i);
                    PrayerWidgetProvider.updateAll(this);
                    break;
                }
            }
        });

        // Reminders (adhkar + fasting)
        binding.swAdhkar.setChecked(Prefs.isAdhkarReminders(this));
        binding.swFasting.setChecked(Prefs.isFastReminders(this));
        binding.swAdhkar.setOnCheckedChangeListener((button, checked) -> onReminderSwitch(binding.swAdhkar, checked));
        binding.swFasting.setOnCheckedChangeListener((button, checked) -> onReminderSwitch(binding.swFasting, checked));

        binding.btnTestNotif.setOnClickListener(v -> {
            if (NotificationHelper.canPostNotifications(this)) {
                NotificationHelper.showTest(this);
            } else {
                Toast.makeText(this, R.string.notif_permission_needed, Toast.LENGTH_LONG).show();
            }
        });
            Ui.animateImportantControls(getWindow().getDecorView());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Coming back from the "Alarms & reminders" screen: reschedule with the new permission
        if (Prefs.isAzanEnabled(this)) AzanScheduler.scheduleNext(this);
        updateNotificationControls();
    }

    private void onReminderSwitch(com.google.android.material.materialswitch.MaterialSwitch sw, boolean checked) {
        if (checked && !NotificationHelper.canPostNotifications(this)) {
            pendingReminderSwitch = sw;
            reminderPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        setReminderPref(sw, checked);
    }

    private void setReminderPref(com.google.android.material.materialswitch.MaterialSwitch sw, boolean on) {
        if (sw == binding.swAdhkar) {
            Prefs.setAdhkarReminders(this, on);
        } else {
            Prefs.setFastReminders(this, on);
        }
        ReminderScheduler.scheduleNext(this);
    }

    // ---- Calculation method picker (11 methods incl. custom angles) ----

    /** Index = PrayerTimeCalculator.METHOD_* value. */
    private static final int[] METHOD_LABELS = {
            R.string.method_mwl, R.string.method_karachi, R.string.method_isna,
            R.string.method_egypt, R.string.method_umm_al_qura, R.string.method_kuwait,
            R.string.method_qatar, R.string.method_singapore, R.string.method_turkey,
            R.string.method_dubai, R.string.method_custom};

    private void setupMethodPicker() {
        updateMethodUi();
        binding.btnMethod.setOnClickListener(v -> {
            final String[] names = new String[METHOD_LABELS.length];
            for (int i = 0; i < names.length; i++) names[i] = getString(METHOD_LABELS[i]);
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.calc_method)
                    .setSingleChoiceItems(names, clampMethod(Prefs.getMethod(this)), (dialog, which) -> {
                        Prefs.setMethod(this, which);
                        onPrayerCalcChanged();
                        updateMethodUi();
                        dialog.dismiss();
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        });
        buildCustomAngleRows();
    }

    private void updateMethodUi() {
        int m = clampMethod(Prefs.getMethod(this));
        binding.btnMethod.setText(getString(METHOD_LABELS[m]) + "  \u25BE");
        binding.llCustom.setVisibility(
                m == PrayerTimeCalculator.METHOD_CUSTOM ? android.view.View.VISIBLE : android.view.View.GONE);
    }

    /** Two rows (Fajr, Isha): name, [-] value [+], step 0.5 degrees. */
    private void buildCustomAngleRows() {
        binding.llCustomRows.removeAllViews();
        addAngleRow(R.string.custom_fajr_angle, true);
        addAngleRow(R.string.custom_isha_angle, false);
    }

    private void addAngleRow(int labelRes, final boolean fajr) {
        final float d = getResources().getDisplayMetrics().density;
        int textColor = androidx.core.content.ContextCompat.getColor(this, R.color.text_secondary);
        int green = androidx.core.content.ContextCompat.getColor(this, R.color.primary);

        android.widget.LinearLayout row = new android.widget.LinearLayout(this);
        row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);

        android.widget.TextView name = new android.widget.TextView(this);
        name.setText(labelRes);
        name.setTextSize(16);
        name.setTextColor(textColor);
        row.addView(name, new android.widget.LinearLayout.LayoutParams(0,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final android.widget.TextView value = new android.widget.TextView(this);
        value.setTextSize(16);
        value.setGravity(android.view.Gravity.CENTER);
        value.setTextColor(textColor);
        value.setMinWidth((int) (64 * d));

        android.widget.Button minus = new android.widget.Button(this, null, 0,
                com.google.android.material.R.style.Widget_Material3_Button_TextButton);
        minus.setText("\u2212");
        android.widget.Button plus = new android.widget.Button(this, null, 0,
                com.google.android.material.R.style.Widget_Material3_Button_TextButton);
        plus.setText("+");
        minus.setTextColor(green);
        plus.setTextColor(green);
        minus.setMinWidth((int) (48 * d));
        plus.setMinWidth((int) (48 * d));
        minus.setMinimumWidth((int) (48 * d));
        plus.setMinimumWidth((int) (48 * d));

        showAngle(value, fajr ? Prefs.getCustomFajr(this) : Prefs.getCustomIsha(this));
        minus.setOnClickListener(v -> changeAngle(fajr, -0.5f, value));
        plus.setOnClickListener(v -> changeAngle(fajr, +0.5f, value));

        row.addView(minus);
        row.addView(value);
        row.addView(plus);
        binding.llCustomRows.addView(row);
    }

    private void changeAngle(boolean fajr, float delta, android.widget.TextView value) {
        float next = (fajr ? Prefs.getCustomFajr(this) : Prefs.getCustomIsha(this)) + delta;
        if (fajr) Prefs.setCustomFajr(this, next); else Prefs.setCustomIsha(this, next);
        showAngle(value, fajr ? Prefs.getCustomFajr(this) : Prefs.getCustomIsha(this));
        onPrayerCalcChanged();
    }

    private static void showAngle(android.widget.TextView tv, float angle) {
        tv.setText(java.lang.String.format(java.util.Locale.US, "%.1f\u00B0", angle));
    }

    /** Reschedule everything that depends on the prayer times. */
    private void onPrayerCalcChanged() {
        AzanScheduler.scheduleNext(this);
        ReminderScheduler.scheduleNext(this);
        PrayerWidgetProvider.updateAll(this);
    }

    // ---- App language picker ----

    private static final String[] APP_LANG_TAGS = {"", "en", "ta", "hi", "ur", "bn", "ml"};
    private static final int[] APP_LANG_LABELS = {
            R.string.app_lang_system, R.string.lang_en, R.string.lang_ta, R.string.lang_hi,
            R.string.lang_ur, R.string.lang_bn, R.string.lang_ml};

    private int currentAppLangIndex() {
        LocaleListCompat appLocales = AppCompatDelegate.getApplicationLocales();
        String tag = appLocales.isEmpty() || appLocales.get(0) == null
                ? "" : appLocales.get(0).getLanguage();
        for (int i = 0; i < APP_LANG_TAGS.length; i++) {
            if (APP_LANG_TAGS[i].equals(tag)) return i;
        }
        return 0;
    }

    private void setupAppLanguagePicker() {
        binding.btnAppLang.setText(getString(APP_LANG_LABELS[currentAppLangIndex()]) + "  \u25BE");
        binding.btnAppLang.setOnClickListener(v -> {
            final String[] names = new String[APP_LANG_LABELS.length];
            for (int i = 0; i < names.length; i++) names[i] = getString(APP_LANG_LABELS[i]);
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.app_lang_title)
                    .setSingleChoiceItems(names, currentAppLangIndex(), (dialog, which) -> {
                        dialog.dismiss();
                        // Recreates the open screens in the new language
                        AppCompatDelegate.setApplicationLocales(
                                LocaleListCompat.forLanguageTags(APP_LANG_TAGS[which]));
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        });
    }

    private static int clampMethod(int m) {
        return (m < 0 || m > PrayerTimeCalculator.METHOD_MAX) ? 0 : m;
    }

    private void updateNotificationControls() {
        boolean on = Prefs.isAzanEnabled(this);
        for (CheckBox cb : prayerChecks) {
            cb.setEnabled(on);
            cb.setAlpha(on ? 1f : 0.5f);
        }
        boolean needBattery = on && !isIgnoringBatteryOptimizations();
        binding.txtBatteryHint.setVisibility(needBattery ? View.VISIBLE : View.GONE);
        binding.btnBattery.setVisibility(needBattery ? View.VISIBLE : View.GONE);
    }

    private boolean isIgnoringBatteryOptimizations() {
        if (Build.VERSION.SDK_INT < 23) return true;
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        return pm == null || pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    /** Opens the system list where the app can be set to "Not optimized" / "Unrestricted". */
    private void openBatterySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        } catch (Exception e) {
            Toast.makeText(this, R.string.settings_unavailable, Toast.LENGTH_SHORT).show();
        }
    }

    // ---------- Adhan sound ----------

    private void buildSoundRows() {
        binding.rgAdhanSound.removeAllViews();
        java.util.List<String> keys = NotificationHelper.availableSounds(this);
        String selected = NotificationHelper.selectedSound(this);
        for (String key : keys) {
            RadioButton rb = new RadioButton(this);
            rb.setId(View.generateViewId());
            rb.setText(NotificationHelper.soundLabel(this, key));
            rb.setTextSize(16);
            rb.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            rb.setTag(key);
            binding.rgAdhanSound.addView(rb, new RadioGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            if (key.equals(selected)) rb.setChecked(true);
        }
        binding.rgAdhanSound.setOnCheckedChangeListener((group, checkedId) -> {
            RadioButton rb = group.findViewById(checkedId);
            if (rb == null || rb.getTag() == null) return;
            stopPreview();
            Prefs.setAdhanSound(this, (String) rb.getTag());
        });
    }

    private void togglePreview() {
        if (previewPlayer != null) {
            stopPreview();
            return;
        }
        String key = NotificationHelper.selectedSound(this);
        if (NotificationHelper.SOUND_SILENT.equals(key)) return;
        Uri uri = NotificationHelper.soundUri(this, key);
        if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        try {
            previewPlayer = new MediaPlayer();
            previewPlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            previewPlayer.setDataSource(this, uri);
            previewPlayer.setOnCompletionListener(mp -> stopPreview());
            previewPlayer.prepare();
            previewPlayer.start();
            binding.btnPreviewAdhan.setText(R.string.adhan_stop);
        } catch (Exception e) {
            stopPreview();
        }
    }

    private void stopPreview() {
        if (previewPlayer != null) {
            try {
                previewPlayer.release();
            } catch (Exception ignored) {
            }
            previewPlayer = null;
        }
        binding.btnPreviewAdhan.setText(R.string.adhan_preview);
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopPreview();
    }

    private void updateLocationText() {
        if (Prefs.hasLocation(this)) {
            String place = Prefs.getPlace(this);
            binding.txtCurrentLocation.setText(place != null ? place
                    : String.format(Locale.US, "%.3f, %.3f", Prefs.getLat(this), Prefs.getLng(this)));
        } else {
            binding.txtCurrentLocation.setText(R.string.location_unknown);
        }
    }

    private void showCityDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.choose_city_title)
                .setItems(CITY_NAMES, (dialog, which) -> {
                    Prefs.setLocation(this, CITY_COORDS[which][0], CITY_COORDS[which][1], CITY_NAMES[which]);
                    AzanScheduler.scheduleNext(this);
                    updateLocationText();
                })
                .show();
    }
}
