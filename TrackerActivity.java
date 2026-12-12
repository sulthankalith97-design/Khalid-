package com.deendaily.app;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.deendaily.app.databinding.ActivityTrackerBinding;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Set;

/**
 * Tick the prayers you prayed on any of the last 7 days (tap a day in the week strip to switch to
 * it); see your streak and this month.
 */
public class TrackerActivity extends AppCompatActivity {

    private ActivityTrackerBinding binding;

    /** Day shown in the tick list: 0 = today, 1 = yesterday ... 6 = six days ago. */
    private int selectedBack = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTrackerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemBarInsets(binding.trackerRoot);
        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnBackToToday.setOnClickListener(v -> {
            selectedBack = 0;
            buildDay();
            refreshStats();
        });
            Ui.animateImportantControls(getWindow().getDecorView());
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildDay();
        refreshStats();
    }

    private Calendar selectedDay() {
        Calendar d = Calendar.getInstance();
        d.add(Calendar.DAY_OF_YEAR, -selectedBack);
        return d;
    }

    /** Builds the tick list for the selected day. */
    private void buildDay() {
        binding.listToday.removeAllViews();
        Calendar day = selectedDay();
        final String key = Prefs.dayKey(day);
        binding.txtTrackerDate.setText(
                new SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(day.getTime()));
        binding.txtTrackerLabel.setText(selectedBack == 0 ? R.string.tracker_today : R.string.tracker_selected);
        binding.btnBackToToday.setVisibility(selectedBack == 0 ? View.GONE : View.VISIBLE);
        Set<Integer> done = Prefs.getPrayed(this, key);

        for (final int idx : AzanScheduler.PRAYERS) {
            CheckBox cb = new CheckBox(this);
            cb.setText(PrayerNames.RES[idx]);
            cb.setTextSize(17);
            cb.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            cb.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            cb.setChecked(done.contains(idx)); // set before the listener so it doesn't fire
            cb.setOnCheckedChangeListener((button, checked) -> {
                Prefs.setPrayed(this, key, idx, checked);
                refreshStats();
                PrayerWidgetProvider.updateAll(this);
            });
            binding.listToday.addView(cb);
        }
    }

    private int prayedCount(Calendar day) {
        return Prefs.getPrayed(this, Prefs.dayKey(day)).size();
    }

    private void refreshStats() {
        int total = AzanScheduler.PRAYERS.length;
        Calendar today = Calendar.getInstance();

        binding.txtTodayCount.setText(getString(
                selectedBack == 0 ? R.string.tracker_today_count : R.string.tracker_day_count,
                prayedCount(selectedDay()), total));

        // Last 7 days (oldest on the left). Tap a day to view or edit it.
        binding.listWeek.removeAllViews();
        SimpleDateFormat dayName = new SimpleDateFormat("EEE", Locale.getDefault());
        int primary = ContextCompat.getColor(this, R.color.primary);
        for (int back = 6; back >= 0; back--) {
            final int offset = back;
            Calendar d = Calendar.getInstance();
            d.add(Calendar.DAY_OF_YEAR, -back);
            int n = prayedCount(d);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            clp.setMargins(Ui.dp(this, 2), 0, Ui.dp(this, 2), 0);
            col.setLayoutParams(clp);
            col.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
            boolean selected = offset == selectedBack;
            col.setBackground(Ui.round(this, 0, selected ? primary : 0, selected ? 2 : 0, 10));
            col.setClickable(true);
            col.setOnClickListener(v -> {
                selectedBack = offset;
                buildDay();
                refreshStats();
            });

            TextView label = new TextView(this);
            label.setText(dayName.format(d.getTime()) + " " + d.get(Calendar.DAY_OF_MONTH));
            label.setTextSize(12);
            label.setTextColor(ContextCompat.getColor(this, R.color.text_muted));

            TextView value = new TextView(this);
            value.setText(n + "/" + total);
            value.setTextSize(15);
            value.setTypeface(null, android.graphics.Typeface.BOLD);
            value.setTextColor(ContextCompat.getColor(this,
                    n == total ? R.color.primary : R.color.text_secondary));

            col.addView(label);
            col.addView(value);
            binding.listWeek.addView(col);
        }

        // Streak: consecutive days with all prayers ticked. An unfinished today doesn't break it.
        int streak = 0;
        for (int back = 0; back < 3650; back++) {
            Calendar d = Calendar.getInstance();
            d.add(Calendar.DAY_OF_YEAR, -back);
            if (prayedCount(d) == total) {
                streak++;
            } else if (back > 0) {
                break;
            }
        }
        binding.txtStreak.setText(String.valueOf(streak));
        binding.txtStreakLabel.setText(streak == 1 ? R.string.tracker_day_streak : R.string.tracker_days_streak);

        // This month so far
        int dom = today.get(Calendar.DAY_OF_MONTH);
        int sum = 0;
        for (int day = 1; day <= dom; day++) {
            Calendar d = (Calendar) today.clone();
            d.set(Calendar.DAY_OF_MONTH, day);
            sum += prayedCount(d);
        }
        binding.txtMonth.setText(getString(R.string.tracker_month, sum, dom * total));
    }
}
