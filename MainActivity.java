package com.deendaily.app;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.core.os.CancellationSignal;

import com.deendaily.app.databinding.ActivityMainBinding;
import com.deendaily.app.databinding.ItemPrayerRowBinding;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private static final int[] NAME_RES = {
            R.string.prayer_fajr, R.string.prayer_sunrise, R.string.prayer_dhuhr,
            R.string.prayer_asr, R.string.prayer_maghrib, R.string.prayer_isha
    };

    private ActivityMainBinding binding;
    private final ItemPrayerRowBinding[] rows = new ItemPrayerRowBinding[6];
    private PrayerTimeCalculator calculator;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private DateFormat timeFormat;

    private double lat, lng;
    private boolean hasLocation = false;
    private long[] todayTimes;
    private int todayKey = -1;
    private CancellationSignal locationCancel;
    private VerseRepository.Verse currentVerse;
    private boolean askedForLocation = false;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (hasLocationPermission()) {
                    fetchLocation();
                } else {
                    showStatus(getString(R.string.permission_denied));
                }
            });

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            updateNextPrayer();
            tickRamadanCountdown();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        BottomNav.attach(this, BottomNav.HOME);

        timeFormat = android.text.format.DateFormat.getTimeFormat(this);
        buildRows();
        buildStrip();

        binding.cardWarning.setOnClickListener(v -> onWarningClicked());
        binding.btnWarningClose.setOnClickListener(v -> {
            if (currentWarning != null) Prefs.dismissBanner(this, currentWarning);
            updateWarning();
        });
        binding.cardQuranContinue.setOnClickListener(v -> openLastQuran());

        binding.btnLocation.setOnClickListener(v -> requestLocation());
        binding.btnShare.setOnClickListener(v -> shareVerse());
        binding.btnVerseLang.setOnClickListener(v -> showVerseLangDialog());
        binding.btnFavorite.setOnClickListener(v -> toggleFavorite());
        binding.tileQibla.setOnClickListener(v ->
                startActivity(new Intent(this, QiblaActivity.class)));
        binding.tileTasbeeh.setOnClickListener(v ->
                startActivity(new Intent(this, TasbeehActivity.class)));
        binding.tileSaved.setOnClickListener(v ->
                startActivity(new Intent(this, FavoritesActivity.class)));
        binding.tileTracker.setOnClickListener(v ->
                startActivity(new Intent(this, TrackerActivity.class)));
        binding.tileAdhkar.setOnClickListener(v ->
                startActivity(new Intent(this, AdhkarActivity.class)));
        binding.tileCalendar.setOnClickListener(v ->
                startActivity(new Intent(this, HijriCalendarActivity.class)));
        binding.txtHijri.setOnClickListener(v ->
                startActivity(new Intent(this, HijriCalendarActivity.class)));
        binding.rowViewAll.setOnClickListener(v ->
                startActivity(new Intent(this, PrayersActivity.class)));
        Ui.animateImportantControls(binding.getRoot());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Settings (method, Asr, city) may have changed while we were away
        calculator = Prefs.calculator(this);
        loadSavedLocation();
        showDateAndVerse();
        updateWarning();
        updateQuranCard();
        AzanScheduler.scheduleNext(this); // keep alarms in sync with settings/location
        ReminderScheduler.scheduleNext(this);
        PrayerWidgetProvider.updateAll(this);

        if (!Prefs.isCountrySet(this)) {
            showCountryDialog(); // first launch: country + Asr setup, then location
        } else if (hasLocation) {
            refreshTimes();
        } else if (!askedForLocation) {
            askedForLocation = true;
            requestLocation(); // first launch: ask for location
        }
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (locationCancel != null) locationCancel.cancel();
    }


    // ---------- First-launch setup (India / Sri Lanka) ----------

    private boolean countryDialogShowing = false;

    private void showCountryDialog() {
        if (countryDialogShowing || isFinishing() || isDestroyed()) return;
        countryDialogShowing = true;
        final String[] names = {
                getString(R.string.country_india),
                getString(R.string.country_srilanka),
                getString(R.string.country_other)};
        new AlertDialog.Builder(this)
                .setTitle(R.string.country_title)
                .setItems(names, (d, which) -> onCountryChosen(which))
                .setOnCancelListener(d -> onCountryChosen(2))
                .show();
    }

    /** India -> Karachi method, Sri Lanka -> Muslim World League, Other -> unchanged. Edit in Settings anytime. */
    private void onCountryChosen(int which) {
        if (which == 0) {
            Prefs.setCountry(this, "IN");
            Prefs.setMethod(this, PrayerTimeCalculator.METHOD_KARACHI);
        } else if (which == 1) {
            Prefs.setCountry(this, "LK");
            Prefs.setMethod(this, PrayerTimeCalculator.METHOD_MWL);
        } else {
            Prefs.setCountry(this, "OTHER");
        }
        showAsrDialog();
    }

    private void showAsrDialog() {
        if (isFinishing() || isDestroyed()) {
            countryDialogShowing = false;
            return;
        }
        final String[] names = {
                getString(R.string.onboarding_asr_standard),
                getString(R.string.onboarding_asr_hanafi)};
        new AlertDialog.Builder(this)
                .setTitle(R.string.onboarding_asr_title)
                .setSingleChoiceItems(names, Prefs.isHanafi(this) ? 1 : 0, (d, which) -> {
                    Prefs.setHanafi(this, which == 1);
                    d.dismiss();
                    finishOnboarding();
                })
                .setOnCancelListener(d -> finishOnboarding())
                .show();
    }

    private void finishOnboarding() {
        countryDialogShowing = false;
        calculator = Prefs.calculator(this);
        AzanScheduler.scheduleNext(this);
        ReminderScheduler.scheduleNext(this);
        PrayerWidgetProvider.updateAll(this);
        if (hasLocation) {
            refreshTimes();
        } else if (!askedForLocation) {
            askedForLocation = true;
            requestLocation();
        }
    }

    // ---------- UI ----------

    private void buildRows() {
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < 6; i++) {
            rows[i] = ItemPrayerRowBinding.inflate(inflater, binding.listPrayers, false);
            rows[i].txtPrayerName.setText(NAME_RES[i]);
            rows[i].txtPrayerTime.setText("--:--");
            rows[i].viewDivider.setVisibility(i == 0 ? View.GONE : View.VISIBLE);
            binding.listPrayers.addView(rows[i].getRoot());
        }
    }

    private void showStatus(String message) {
        binding.txtStatus.setText(message);
        binding.txtStatus.setVisibility(message == null || message.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void showDateAndVerse() {
        Calendar now = Calendar.getInstance();
        binding.txtDate.setText(new SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(now.getTime()));
        HijriDate hijri = HijriDate.from(now, Prefs.getHijriOffset(this));
        binding.txtHijri.setText(hijri.day + " "
                + Lang.pick(this, hijri.monthName(false), hijri.monthName(true), " · ")
                + " " + hijri.year + " AH");
        binding.txtCardHijri.setText(hijri.day + " "
                + Lang.pick(this, hijri.monthName(false), hijri.monthName(true), " · "));

        currentVerse = VerseRepository.forDate(now);
        renderVerseText();
        binding.txtReference.setText("— " + currentVerse.reference);
        binding.txtVerseLabel.setText(VerseRepository.HADITH.equals(currentVerse.kind)
                ? R.string.hadith_of_the_day : R.string.verse_of_the_day);
        updateFavoriteIcon();
        refreshStrip();
        updateRamadanCountdown(now);
    }

    // ---------- Ramadan countdown (before Ramadan) ----------

    private long ramadanTargetMs = 0; // first suhoor (Imsak) of 1 Ramadan; 0 = card hidden

    /** Works out the countdown target once per day / settings change; the ticker only redraws. */
    private void updateRamadanCountdown(Calendar now) {
        ramadanTargetMs = 0;
        int offset = Prefs.getHijriOffset(this);
        int days = RamadanHelper.daysUntilRamadan(now, offset);
        int[] g = RamadanHelper.nextRamadanStart(now, offset);
        if (g != null && days >= 1 && days <= RamadanHelper.COUNTDOWN_WINDOW_DAYS) {
            Calendar first = Calendar.getInstance();
            first.clear();
            first.set(g[0], g[1] - 1, g[2], 5, 0, 0); // fallback 05:00 when no location is known
            long target = first.getTimeInMillis();
            if (Prefs.hasLocation(this)) {
                long[] t = Prefs.calculator(this).timesFor(first, Prefs.getLat(this), Prefs.getLng(this));
                if (t != null) target = RamadanHelper.imsak(t[PrayerTimeCalculator.FAJR]);
            }
            ramadanTargetMs = target;
            String when = new SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(new Date(target))
                    + " · " + timeFormat.format(new Date(target));
            binding.txtRamadanSoonFirst.setText(getString(R.string.ramadan_soon_first, when));
        }
        tickRamadanCountdown();
    }

    /** Redraws the days / hours / minutes / seconds tiles; called every second by the ticker. */
    private void tickRamadanCountdown() {
        long left = ramadanTargetMs - System.currentTimeMillis();
        if (ramadanTargetMs == 0 || left <= 0) {
            binding.cardRamadanSoon.setVisibility(View.GONE);
            return;
        }
        long sec = left / 1000;
        binding.txtCdDays.setText(String.valueOf(sec / 86400));
        binding.txtCdHours.setText(String.format(Locale.getDefault(), "%02d", (sec % 86400) / 3600));
        binding.txtCdMins.setText(String.format(Locale.getDefault(), "%02d", (sec % 3600) / 60));
        binding.txtCdSecs.setText(String.format(Locale.getDefault(), "%02d", sec % 60));
        binding.cardRamadanSoon.setVisibility(View.VISIBLE);
    }

    private static final String[] VERSE_CODES =
            {"en", "ta", "both", "hi", "bn", "ur", "ml"};
    private static final String[] VERSE_LABELS =
            {"English", "\u0BA4\u0BAE\u0BBF\u0BB4\u0BCD  \u00B7  Tamil", "English + \u0BA4\u0BAE\u0BBF\u0BB4\u0BCD",
             "\u0939\u093F\u0928\u094D\u0926\u0940  \u00B7  Hindi", "\u09AC\u09BE\u0982\u09B2\u09BE  \u00B7  Bengali",
             "\u0627\u0631\u062F\u0648  \u00B7  Urdu", "\u0D2E\u0D32\u0D2F\u0D3E\u0D33\u0D02  \u00B7  Malayalam"};
    private static final String[] VERSE_PILLS =
            {"EN", "\u0BA4\u0BAE\u0BBF\u0BB4\u0BCD", "EN + \u0BA4\u0BAE\u0BBF\u0BB4\u0BCD",
             "\u0939\u093F\u0928\u094D\u0926\u0940", "\u09AC\u09BE\u0982\u09B2\u09BE",
             "\u0627\u0631\u062F\u0648", "\u0D2E\u0D32\u0D2F\u0D3E\u0D33\u0D02"};

    /** Shows the verse in the card's language and labels the pill. */
    private void renderVerseText() {
        if (currentVerse == null) return;
        String code = Prefs.getVerseLangCode(this);
        binding.txtVerse.setText(VerseRepository.body(this, currentVerse, code));
        binding.txtVerse.setTextDirection("ur".equals(code)
                ? View.TEXT_DIRECTION_RTL : View.TEXT_DIRECTION_FIRST_STRONG);
        String pill = "EN";
        for (int k = 0; k < VERSE_CODES.length; k++) {
            if (VERSE_CODES[k].equals(code)) pill = VERSE_PILLS[k];
        }
        binding.btnVerseLang.setText(pill);
    }

    private void showVerseLangDialog() {
        String cur = Prefs.getVerseLangCode(this);
        int checked = 0;
        for (int k = 0; k < VERSE_CODES.length; k++) {
            if (VERSE_CODES[k].equals(cur)) checked = k;
        }
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(R.string.quran_language)
                .setSingleChoiceItems(VERSE_LABELS, checked, (d, which) -> {
                    Prefs.setVerseLangCode(this, VERSE_CODES[which]);
                    d.dismiss();
                    renderVerseText();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void toggleFavorite() {
        if (currentVerse == null) return;
        boolean now = Prefs.toggleFavorite(this, currentVerse.key());
        updateFavoriteIcon();
        Toast.makeText(this, now ? R.string.toast_saved : R.string.toast_removed,
                Toast.LENGTH_SHORT).show();
    }

    private void updateFavoriteIcon() {
        boolean fav = currentVerse != null && Prefs.isFavorite(this, currentVerse.key());
        binding.btnFavorite.setImageResource(fav ? R.drawable.ic_favorite_filled : R.drawable.ic_favorite);
    }

    private void shareVerse() {
        if (currentVerse == null) return;
        String body = VerseRepository.body(this, currentVerse, Prefs.getVerseLangCode(this)) + "\n— " + currentVerse.reference
                + "\n\n" + getString(R.string.share_footer);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, body);
        startActivity(Intent.createChooser(send, getString(R.string.share_chooser)));
    }

    // ---------- Location ----------

    private void loadSavedLocation() {
        if (Prefs.hasLocation(this)) {
            lat = Prefs.getLat(this);
            lng = Prefs.getLng(this);
            hasLocation = true;
            String place = Prefs.getPlace(this);
            binding.txtLocation.setText(place != null ? place : formatCoords(lat, lng));
            binding.txtCardPlace.setText(place != null ? place : formatCoords(lat, lng));
        }
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocation() {
        if (hasLocationPermission()) {
            fetchLocation();
        } else {
            permissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    @SuppressWarnings("MissingPermission")
    private void fetchLocation() {
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            showStatus(getString(R.string.location_failed));
            return;
        }
        showStatus(getString(R.string.finding_location));

        // 1) Fast path: last known location from any provider
        Location best = null;
        for (String provider : new String[]{LocationManager.NETWORK_PROVIDER,
                LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER}) {
            try {
                Location l = lm.getLastKnownLocation(provider);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            } catch (SecurityException | IllegalArgumentException ignored) {
            }
        }
        if (best != null) {
            onLocation(best);
            return;
        }

        // 2) Ask for a fresh fix: network first, then GPS
        requestFreshFix(lm, new String[]{LocationManager.NETWORK_PROVIDER,
                LocationManager.GPS_PROVIDER}, 0);
    }

    @SuppressWarnings("MissingPermission")
    private void requestFreshFix(LocationManager lm, String[] providers, int index) {
        if (index >= providers.length) {
            showStatus(getString(R.string.location_failed));
            return;
        }
        String p = providers[index];
        try {
            if (!lm.isProviderEnabled(p)) {
                requestFreshFix(lm, providers, index + 1);
                return;
            }
            if (locationCancel != null) locationCancel.cancel();
            locationCancel = new CancellationSignal();
            LocationManagerCompat.getCurrentLocation(lm, p, locationCancel,
                    ContextCompat.getMainExecutor(this), location -> {
                        if (location != null) {
                            onLocation(location);
                        } else {
                            requestFreshFix(lm, providers, index + 1);
                        }
                    });
        } catch (SecurityException | IllegalArgumentException e) {
            requestFreshFix(lm, providers, index + 1);
        }
    }

    private void onLocation(Location location) {
        lat = location.getLatitude();
        lng = location.getLongitude();
        hasLocation = true;
        showStatus(null);
        String coords = formatCoords(lat, lng);
        binding.txtLocation.setText(coords);
        Prefs.setLocation(this, lat, lng, coords);
        AzanScheduler.scheduleNext(this);
        refreshTimes();
        lookupPlaceName(lat, lng);
    }

    /** City name via Geocoder (needs internet/Google backend; silently skipped if unavailable). */
    @SuppressWarnings("deprecation")
    private void lookupPlaceName(final double la, final double lo) {
        if (!Geocoder.isPresent()) return;
        final Context appContext = getApplicationContext();
        new Thread(() -> {
            try {
                List<Address> list = new Geocoder(appContext, Locale.getDefault()).getFromLocation(la, lo, 1);
                if (list != null && !list.isEmpty()) {
                    Address a = list.get(0);
                    String city = a.getLocality() != null ? a.getLocality() : a.getSubAdminArea();
                    if (city != null) {
                        final String place = a.getCountryName() != null ? city + ", " + a.getCountryName() : city;
                        Prefs.setPlaceName(appContext, place);
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            binding.txtLocation.setText(place);
                        });
                    }
                }
            } catch (Exception ignored) {
            }
        }).start();
    }

    private static String formatCoords(double la, double lo) {
        return String.format(Locale.US, "%.3f, %.3f", la, lo);
    }

    // ---------- Prayer times ----------

    private void refreshTimes() {
        if (!hasLocation) return;
        Calendar today = Calendar.getInstance();
        todayKey = today.get(Calendar.YEAR) * 1000 + today.get(Calendar.DAY_OF_YEAR);
        todayTimes = calculator.timesFor(today, lat, lng);

        if (todayTimes == null) {
            showStatus(getString(R.string.times_unavailable));
            for (ItemPrayerRowBinding r : rows) r.txtPrayerTime.setText("--:--");
            return;
        }
        showStatus(null);
        for (int i = 0; i < 6; i++) {
            rows[i].txtPrayerTime.setText(timeFormat.format(new Date(todayTimes[i])));
        }
        updateNextPrayer();
    }

    private void updateNextPrayer() {
        if (!hasLocation || todayTimes == null) return;

        // New day started while the app was open -> recalculate
        Calendar now = Calendar.getInstance();
        int key = now.get(Calendar.YEAR) * 1000 + now.get(Calendar.DAY_OF_YEAR);
        if (key != todayKey) {
            showDateAndVerse();
            refreshTimes();
            if (todayTimes == null) return;
        }

        long nowMs = System.currentTimeMillis();
        int next = -1;
        // Sunrise is shown in the list but is not a prayer, so skip it for "next prayer"
        for (int i = 0; i < 6; i++) {
            if (i != PrayerTimeCalculator.SUNRISE && todayTimes[i] > nowMs) {
                next = i;
                break;
            }
        }

        long nextMs;
        String nextName;
        if (next >= 0) {
            nextMs = todayTimes[next];
            nextName = getString(NAME_RES[next]);
        } else {
            // After Isha: next is tomorrow's Fajr
            Calendar tomorrow = Calendar.getInstance();
            tomorrow.add(Calendar.DAY_OF_YEAR, 1);
            long[] t = calculator.timesFor(tomorrow, lat, lng);
            if (t == null) return;
            nextMs = t[PrayerTimeCalculator.FAJR];
            nextName = getString(R.string.prayer_fajr);
        }

        // Current prayer = latest time (sunrise included) that has already started
        int cur = -1;
        for (int i = 5; i >= 0; i--) {
            if (todayTimes[i] <= nowMs) {
                cur = i;
                break;
            }
        }
        long curMs;
        String curName;
        if (cur >= 0) {
            curMs = todayTimes[cur];
            curName = getString(NAME_RES[cur]);
        } else {
            // Before today's Fajr: still in yesterday's Isha
            Calendar yesterday = Calendar.getInstance();
            yesterday.add(Calendar.DAY_OF_YEAR, -1);
            long[] yt = calculator.timesFor(yesterday, lat, lng);
            curMs = yt != null ? yt[PrayerTimeCalculator.ISHA] : todayTimes[PrayerTimeCalculator.FAJR];
            curName = getString(R.string.prayer_isha);
        }

        binding.txtNextName.setText(curName);
        binding.txtNextTime.setText(timeFormat.format(new Date(curMs)));
        binding.txtCountdown.setText(getString(R.string.next_at_format, nextName,
                timeFormat.format(new Date(nextMs)), formatDuration(nextMs - nowMs)));

        // Highlight the upcoming row
        int highlight = ContextCompat.getColor(this, R.color.primary);
        int normal = ContextCompat.getColor(this, R.color.text_secondary);
        for (int i = 0; i < 6; i++) {
            boolean hl = (i == next);
            int color = hl ? highlight : normal;
            rows[i].txtPrayerName.setTextColor(color);
            rows[i].txtPrayerTime.setTextColor(color);
            rows[i].txtPrayerName.setTypeface(null, hl ? Typeface.BOLD : Typeface.NORMAL);
        }

        updateRamadan(nowMs);
    }

    // ---------- Today's prayer strip ----------

    private final TextView[] stripCircles = new TextView[AzanScheduler.PRAYERS.length];

    private void buildStrip() {
        binding.llTodayStrip.removeAllViews();
        final float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < AzanScheduler.PRAYERS.length; i++) {
            final int prayer = AzanScheduler.PRAYERS[i];

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            col.setClickable(true);
            col.setOnClickListener(v -> toggleStrip(prayer));

            TextView circle = new TextView(this);
            circle.setGravity(Gravity.CENTER);
            circle.setTextSize(18);
            circle.setTextColor(ContextCompat.getColor(this, R.color.white));
            circle.setLayoutParams(new LinearLayout.LayoutParams((int) (44 * d), (int) (44 * d)));
            stripCircles[i] = circle;

            TextView label = new TextView(this);
            label.setText(PrayerNames.RES[prayer]);
            label.setTextSize(12);
            label.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = (int) (4 * d);
            label.setLayoutParams(lp);

            col.addView(circle);
            col.addView(label);
            binding.llTodayStrip.addView(col);
        }
    }

    private void refreshStrip() {
        Set<Integer> done = Prefs.getPrayed(this, Prefs.dayKey(Calendar.getInstance()));
        int count = 0;
        for (int i = 0; i < AzanScheduler.PRAYERS.length; i++) {
            boolean on = done.contains(AzanScheduler.PRAYERS[i]);
            if (on) count++;
            stripCircles[i].setBackgroundResource(on ? R.drawable.bg_strip_on : R.drawable.bg_strip_off);
            stripCircles[i].setText(on ? "\u2713" : "");
        }
        binding.txtStripCount.setText(count + "/" + AzanScheduler.PRAYERS.length);
    }

    private void toggleStrip(int prayer) {
        String key = Prefs.dayKey(Calendar.getInstance());
        boolean wasDone = Prefs.getPrayed(this, key).contains(prayer);
        Prefs.setPrayed(this, key, prayer, !wasDone);
        refreshStrip();
        PrayerWidgetProvider.updateAll(this);
    }

    // ---------- Warning banner ----------

    private static final String WARN_NOTIF = "notif",
            WARN_BATTERY = "battery", WARN_AZAN_OFF = "azan_off";
    private String currentWarning;

    private boolean isIgnoringBatteryOptimizations() {
        if (Build.VERSION.SDK_INT < 23) return true;
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        return pm == null || pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    /** The most important problem that is not snoozed, or null when everything is fine. */
    private String pickWarning() {
        boolean azanOn = Prefs.isAzanEnabled(this);
        if (azanOn && !NotificationHelper.canPostNotifications(this)
                && !Prefs.isBannerDismissed(this, WARN_NOTIF)) return WARN_NOTIF;
        if (azanOn && !isIgnoringBatteryOptimizations()
                && !Prefs.isBannerDismissed(this, WARN_BATTERY)) return WARN_BATTERY;
        if (!azanOn && Prefs.hasLocation(this)
                && !Prefs.isBannerDismissed(this, WARN_AZAN_OFF)) return WARN_AZAN_OFF;
        return null;
    }

    private void updateWarning() {
        currentWarning = pickWarning();
        if (currentWarning == null) {
            binding.cardWarning.setVisibility(View.GONE);
            return;
        }
        int text;
        switch (currentWarning) {
            case WARN_NOTIF:
                text = R.string.warn_notif;
                break;
            case WARN_BATTERY:
                text = R.string.warn_battery;
                break;
            default:
                text = R.string.warn_azan_off;
                break;
        }
        binding.txtWarning.setText(text);
        binding.cardWarning.setVisibility(View.VISIBLE);
    }

    private void onWarningClicked() {
        if (currentWarning == null) return;
        Intent i;
        switch (currentWarning) {
            case WARN_NOTIF:
                if (Build.VERSION.SDK_INT >= 26) {
                    i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                } else {
                    i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + getPackageName()));
                }
                break;
            case WARN_BATTERY:
                i = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                break;
            default:
                i = new Intent(this, SettingsActivity.class);
                break;
        }
        try {
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, R.string.settings_unavailable, Toast.LENGTH_SHORT).show();
        }
    }

    // ---------- Continue reading the Quran ----------

    private void updateQuranCard() {
        int surah = QuranRepository.getLastSurah(this);
        if (surah < 1 || !QuranRepository.hasArabic(this)) {
            binding.cardQuranContinue.setVisibility(View.GONE);
            return;
        }
        binding.txtQuranContinue.setText(surah + ". " + QuranRepository.surahName(surah));
        binding.cardQuranContinue.setVisibility(View.VISIBLE);
    }

    private void openLastQuran() {
        int surah = QuranRepository.getLastSurah(this);
        if (surah < 1) return;
        Intent i = new Intent(this, QuranReaderActivity.class);
        i.putExtra(QuranReaderActivity.EXTRA_SURAH, surah);
        i.putExtra(QuranReaderActivity.EXTRA_POS, QuranRepository.getLastPos(this));
        startActivity(i);
    }

    // ---------- Ramadan (suhoor / iftar) ----------

    private long[] tomorrowTimes;
    private int tomorrowKey = -1;

    /** Shows the suhoor/iftar card during Ramadan; hides it the rest of the year. */
    private void updateRamadan(long nowMs) {
        HijriDate h = HijriDate.from(Calendar.getInstance(), Prefs.getHijriOffset(this));
        if (!RamadanHelper.isRamadan(h) || todayTimes == null) {
            binding.cardRamadan.setVisibility(View.GONE);
            return;
        }

        long imsakToday = RamadanHelper.imsak(todayTimes[PrayerTimeCalculator.FAJR]);
        long maghribToday = todayTimes[PrayerTimeCalculator.MAGHRIB];
        long[] tm = null;
        if (nowMs >= maghribToday) {
            if (tomorrowKey != todayKey || tomorrowTimes == null) {
                Calendar tomorrow = Calendar.getInstance();
                tomorrow.add(Calendar.DAY_OF_YEAR, 1);
                tomorrowTimes = calculator.timesFor(tomorrow, lat, lng);
                tomorrowKey = todayKey;
            }
            tm = tomorrowTimes;
            if (tm == null) {
                binding.cardRamadan.setVisibility(View.GONE);
                return;
            }
        }
        long imsakTomorrow = tm != null ? RamadanHelper.imsak(tm[PrayerTimeCalculator.FAJR]) : 0;
        long[] next = RamadanHelper.nextEvent(nowMs, imsakToday, maghribToday, imsakTomorrow);
        int state = (int) next[0];
        long target = next[1];

        // After iftar the card already looks ahead to tomorrow's times
        long shownImsak = state == RamadanHelper.STATE_AFTER_IFTAR ? imsakTomorrow : imsakToday;
        long shownIftar = state == RamadanHelper.STATE_AFTER_IFTAR
                ? tm[PrayerTimeCalculator.MAGHRIB] : maghribToday;

        binding.txtRamadanTitle.setText(getString(R.string.ramadan_title, h.day));
        binding.txtRamadanSuhoor.setText(timeFormat.format(new Date(shownImsak)));
        binding.txtRamadanIftar.setText(timeFormat.format(new Date(shownIftar)));
        int label = state == RamadanHelper.STATE_FASTING ? R.string.ramadan_iftar_in
                : state == RamadanHelper.STATE_BEFORE_IMSAK ? R.string.ramadan_suhoor_in
                : R.string.ramadan_tomorrow_suhoor;
        binding.txtRamadanCountdown.setText(getString(label, formatDuration(target - nowMs)));
        binding.cardRamadan.setVisibility(View.VISIBLE);
    }

    private static String formatDuration(long ms) {
        long totalSec = Math.max(0, ms / 1000);
        long h = totalSec / 3600;
        long m = (totalSec % 3600) / 60;
        long s = totalSec % 60;
        return String.format(Locale.US, "%dh %02dm %02ds", h, m, s);
    }
}
