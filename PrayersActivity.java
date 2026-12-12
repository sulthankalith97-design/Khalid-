package com.deendaily.app;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import com.deendaily.app.databinding.ActivityPrayersBinding;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Set;

/** Day strip + the day's prayer times with a "prayed" tick and a notification bell for each. */
public class PrayersActivity extends AppCompatActivity {

    private ActivityPrayersBinding binding;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Calendar selected = Calendar.getInstance();
    private PrayerTimeCalculator calculator;
    private DateFormat timeFormat;

    private TextView nextPill;
    private long nextPillMs;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (nextPill != null) {
                long left = nextPillMs - System.currentTimeMillis();
                if (left <= 0) {
                    buildRows();
                } else {
                    nextPill.setText(getString(R.string.countdown_format, shortDuration(left)));
                }
            }
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPrayersBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        BottomNav.attach(this, BottomNav.PRAYERS);
        timeFormat = android.text.format.DateFormat.getTimeFormat(this);

        ColorStateList muted = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.text_muted));
        ImageViewCompat.setImageTintList(binding.imgChevron1, muted);
        ImageViewCompat.setImageTintList(binding.imgChevron2, muted);

        binding.cardMarkAll.setOnClickListener(v -> toggleAll());
        binding.rowTracker.setOnClickListener(v ->
                startActivity(new Intent(this, TrackerActivity.class)));
        binding.rowPrayerSettings.setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));
            Ui.animateImportantControls(getWindow().getDecorView());
    }

    @Override
    protected void onResume() {
        super.onResume();
        calculator = Prefs.calculator(this);
        render();
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    // ---------- Rendering ----------

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    private void render() {
        boolean today = sameDay(selected, Calendar.getInstance());
        if (today) {
            String d = new SimpleDateFormat("d MMMM", Locale.getDefault()).format(selected.getTime());
            binding.txtDay.setText(getString(R.string.prayers_today) + ", " + d);
        } else {
            binding.txtDay.setText(new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault())
                    .format(selected.getTime()));
        }

        HijriDate hijri = HijriDate.from(selected, Prefs.getHijriOffset(this));
        binding.txtHijriDay.setText(hijri.day + " "
                + Lang.pick(this, hijri.monthName(false), hijri.monthName(true), " · ")
                + " " + hijri.year + " AH");

        String place = Prefs.getPlace(this);
        binding.txtPlace.setText(Prefs.hasLocation(this) && place != null ? place
                : getString(R.string.location_unknown));

        buildStrip();
        buildRows();
    }

    /** Seven days around today; tap one to see its times and ticks. */
    private void buildStrip() {
        binding.stripDays.removeAllViews();
        int surface = ContextCompat.getColor(this, R.color.surface);
        int divider = ContextCompat.getColor(this, R.color.divider);
        int gold = ContextCompat.getColor(this, R.color.gold);
        int onSurface = ContextCompat.getColor(this, R.color.on_surface);
        int muted = ContextCompat.getColor(this, R.color.text_muted);
        SimpleDateFormat dayLetter = new SimpleDateFormat("EEE", Locale.getDefault());

        for (int offset = -3; offset <= 3; offset++) {
            final Calendar d = Calendar.getInstance();
            d.add(Calendar.DAY_OF_YEAR, offset);
            boolean isSel = sameDay(d, selected);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView num = new TextView(this);
            num.setText(String.valueOf(d.get(Calendar.DAY_OF_MONTH)));
            num.setTextSize(15);
            num.setGravity(Gravity.CENTER);
            num.setTextColor(isSel ? gold : onSurface);
            num.setTypeface(null, isSel ? Typeface.BOLD : Typeface.NORMAL);
            num.setBackground(Ui.round(this, surface, isSel ? gold : divider, isSel ? 2 : 1, 22));
            col.addView(num, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));

            TextView name = new TextView(this);
            String full = dayLetter.format(d.getTime());
            name.setText(full.length() > 0 ? full.substring(0, 1).toUpperCase(Locale.getDefault()) : "");
            name.setTextSize(12);
            name.setTextColor(isSel ? gold : muted);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nlp.topMargin = Ui.dp(this, 4);
            col.addView(name, nlp);

            col.setOnClickListener(v -> {
                selected = d;
                render();
            });
            binding.stripDays.addView(col);
        }
    }

    private void buildRows() {
        binding.listRows.removeAllViews();
        nextPill = null;

        if (!Prefs.hasLocation(this)) {
            showStatus(getString(R.string.qibla_no_location));
            updateMarkAll(Prefs.getPrayed(this, Prefs.dayKey(selected)));
            return;
        }
        long[] t = calculator.timesFor(selected, Prefs.getLat(this), Prefs.getLng(this));
        if (t == null) {
            showStatus(getString(R.string.times_unavailable));
            updateMarkAll(Prefs.getPrayed(this, Prefs.dayKey(selected)));
            return;
        }
        showStatus(null);

        long now = System.currentTimeMillis();
        int next = -1;
        if (sameDay(selected, Calendar.getInstance())) {
            for (int i = 0; i < 6; i++) {
                if (i != PrayerTimeCalculator.SUNRISE && t[i] > now) {
                    next = i;
                    break;
                }
            }
        }

        String key = Prefs.dayKey(selected);
        Set<Integer> done = Prefs.getPrayed(this, key);
        for (int i = 0; i < 6; i++) {
            addRow(i, t[i], i == next, done.contains(i), key);
        }
        updateMarkAll(done);
    }

    private void showStatus(String message) {
        binding.txtPrayersStatus.setText(message);
        binding.txtPrayersStatus.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }

    private void addRow(final int idx, long timeMs, boolean isNext, boolean prayed, final String key) {
        final boolean isPrayer = idx != PrayerTimeCalculator.SUNRISE;
        int surface = ContextCompat.getColor(this, R.color.surface);
        int divider = ContextCompat.getColor(this, R.color.divider);
        int gold = ContextCompat.getColor(this, R.color.gold);
        int onSurface = ContextCompat.getColor(this, R.color.on_surface);
        int secondary = ContextCompat.getColor(this, R.color.text_secondary);
        int muted = ContextCompat.getColor(this, R.color.text_muted);
        int primary = ContextCompat.getColor(this, R.color.primary);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8));
        if (isPrayer) {
            row.setBackground(Ui.round(this, surface, isNext ? gold : divider, isNext ? 2 : 1, 18));
        }
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = Ui.dp(this, 10);
        row.setLayoutParams(rlp);

        // Tick circle (prayers only; sunrise gets a blank spacer so the names line up)
        if (isPrayer) {
            ImageView check = new ImageView(this);
            check.setImageResource(prayed ? R.drawable.ic_check_circle : R.drawable.ic_radio_off);
            ImageViewCompat.setImageTintList(check, ColorStateList.valueOf(prayed ? primary : muted));
            check.setContentDescription(getString(PrayerNames.RES[idx]));
            check.setOnClickListener(v -> {
                boolean nowDone = !Prefs.getPrayed(this, key).contains(idx);
                Prefs.setPrayed(this, key, idx, nowDone);
                PrayerWidgetProvider.updateAll(this);
                buildRows();
            });
            row.addView(check, new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30)));
        } else {
            row.addView(new View(this), new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30)));
        }

        TextView name = new TextView(this);
        name.setText(PrayerNames.RES[idx]);
        name.setTextSize(isPrayer ? 17 : 15);
        name.setTextColor(isPrayer ? onSurface : secondary);
        name.setTypeface(null, isNext ? Typeface.BOLD : Typeface.NORMAL);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        nlp.leftMargin = Ui.dp(this, 12);
        row.addView(name, nlp);

        if (isNext) {
            TextView pill = new TextView(this);
            pill.setTextSize(12);
            pill.setTextColor(secondary);
            pill.setPadding(Ui.dp(this, 8), Ui.dp(this, 3), Ui.dp(this, 8), Ui.dp(this, 3));
            pill.setBackground(Ui.round(this, divider, 0, 0, 10));
            nextPillMs = timeMs;
            pill.setText(getString(R.string.countdown_format,
                    shortDuration(Math.max(0, timeMs - System.currentTimeMillis()))));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            plp.rightMargin = Ui.dp(this, 10);
            row.addView(pill, plp);
            nextPill = pill;
        }

        TextView time = new TextView(this);
        time.setText(timeFormat.format(new Date(timeMs)));
        time.setTextSize(isPrayer ? 16 : 15);
        time.setTextColor(isPrayer ? onSurface : secondary);
        time.setTypeface(null, isPrayer ? Typeface.BOLD : Typeface.NORMAL);
        row.addView(time);

        if (isPrayer) {
            boolean bellOn = Prefs.isAzanEnabled(this) && Prefs.isPrayerNotifEnabled(this, idx);
            ImageView bell = new ImageView(this);
            bell.setImageResource(bellOn ? R.drawable.ic_bell_on : R.drawable.ic_bell_off);
            ImageViewCompat.setImageTintList(bell, ColorStateList.valueOf(bellOn ? gold : muted));
            bell.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
            bell.setBackground(Ui.ripple(this, new android.graphics.drawable.ColorDrawable(0)));
            bell.setContentDescription(getString(R.string.azan_notifications));
            bell.setOnClickListener(v -> {
                if (!Prefs.isAzanEnabled(this)) {
                    Toast.makeText(this, R.string.prayers_notif_hint, Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(this, SettingsActivity.class));
                    return;
                }
                Prefs.setPrayerNotifEnabled(this, idx, !Prefs.isPrayerNotifEnabled(this, idx));
                AzanScheduler.scheduleNext(this);
                buildRows();
            });
            row.addView(bell, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
        }

        binding.listRows.addView(row);
    }

    // ---------- Mark all ----------

    private void updateMarkAll(Set<Integer> done) {
        int total = AzanScheduler.PRAYERS.length;
        int n = 0;
        for (int idx : AzanScheduler.PRAYERS) if (done.contains(idx)) n++;
        binding.txtTracked.setText(getString(R.string.prayers_tracked, n, total));
        boolean all = n == total;
        binding.imgMarkAll.setImageResource(all ? R.drawable.ic_check_circle : R.drawable.ic_radio_off);
        ImageViewCompat.setImageTintList(binding.imgMarkAll, ColorStateList.valueOf(ContextCompat.getColor(
                this, all ? R.color.primary : R.color.text_muted)));
    }

    private void toggleAll() {
        String key = Prefs.dayKey(selected);
        Set<Integer> done = Prefs.getPrayed(this, key);
        boolean all = true;
        for (int idx : AzanScheduler.PRAYERS) if (!done.contains(idx)) all = false;
        for (int idx : AzanScheduler.PRAYERS) Prefs.setPrayed(this, key, idx, !all);
        PrayerWidgetProvider.updateAll(this);
        buildRows();
    }

    private static String shortDuration(long ms) {
        long totalSec = Math.max(0, ms / 1000);
        long h = totalSec / 3600;
        long m = (totalSec % 3600) / 60;
        long s = totalSec % 60;
        return h > 0 ? String.format(Locale.US, "%dh %02dm", h, m)
                : String.format(Locale.US, "%dm %02ds", m, s);
    }
}
