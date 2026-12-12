package com.deendaily.app;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.deendaily.app.databinding.ActivityHijriBinding;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Today's Hijri date, a correction for local moon sighting, and the next Islamic dates. */
public class HijriCalendarActivity extends AppCompatActivity {

    private static final class Event {
        final int month, day;
        final String en, ta;

        Event(int month, int day, String en, String ta) {
            this.month = month;
            this.day = day;
            this.en = en;
            this.ta = ta;
        }
    }

    private static final Event[] EVENTS = {
            new Event(1, 1, "Islamic New Year", "இஸ்லாமிய (ஹிஜ்ரி) புத்தாண்டு"),
            new Event(1, 10, "Day of Ashura (10 Muharram)", "ஆஷூரா நாள் (10 முஹர்ரம்)"),
            new Event(3, 12, "Mawlid an-Nabi (12 Rabi' al-Awwal)", "மீலாதுன் நபி (12 ரபீஉல் அவ்வல்)"),
            new Event(7, 27, "Isra and Mi'raj (27 Rajab)", "இஸ்ரா மிஃராஜ் (27 ரஜப்)"),
            new Event(8, 15, "15 Sha'ban (Nisfu Sha'ban)", "நிஸ்ஃபு ஷஃபான் (15 ஷஃபான்)"),
            new Event(9, 1, "First day of Ramadan", "ரமழான் முதல் நாள்"),
            new Event(9, 27, "27th night of Ramadan", "ரமழான் 27ஆம் இரவு"),
            new Event(10, 1, "Eid al-Fitr", "ஈதுல் ஃபித்ர்"),
            new Event(12, 9, "Day of Arafah (9 Dhul Hijjah)", "அரஃபா நாள் (9 துல்ஹஜ்)"),
            new Event(12, 10, "Eid al-Adha", "ஈதுல் அழ்ஹா (ஹஜ் பெருநாள்)"),
    };

    private ActivityHijriBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHijriBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemBarInsets(binding.hijriRoot);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnOffsetMinus.setOnClickListener(v -> changeOffset(-1));
        binding.btnOffsetPlus.setOnClickListener(v -> changeOffset(+1));
            Ui.animateImportantControls(getWindow().getDecorView());
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void changeOffset(int delta) {
        Prefs.setHijriOffset(this, Prefs.getHijriOffset(this) + delta);
        ReminderScheduler.scheduleNext(this); // fasting reminders depend on the Hijri date
        PrayerWidgetProvider.updateAll(this);
        render();
    }

    private void render() {
        int offset = Prefs.getHijriOffset(this);
        Calendar today = Calendar.getInstance();
        HijriDate h = HijriDate.from(today, offset);
        boolean ta = Lang.showsTamil(this);

        binding.txtHijriBig.setText(String.valueOf(h.day));
        String month = Lang.pick(this, h.monthName(false), h.monthName(true), " · ");
        binding.txtHijriMonth.setText(month + " " + h.year + " AH");
        binding.txtOffset.setText(offset == 0 ? "0" : String.format(Locale.US, "%+d", offset));

        buildEvents(today, offset, ta);
    }

    private static final class Upcoming {
        final int jdn;
        final String title;

        Upcoming(int jdn, String title) {
            this.jdn = jdn;
            this.title = title;
        }
    }

    private void buildEvents(Calendar today, int offset, boolean tamilShown) {
        binding.listEvents.removeAllViews();
        int todayJdn = HijriDate.jdnOf(today);
        int hYear = HijriDate.from(today, offset).year;

        List<Upcoming> list = new ArrayList<>();
        for (int y = hYear; y <= hYear + 1; y++) {
            for (Event e : EVENTS) {
                int jdn = HijriDate.toJdn(y, e.month, e.day, offset);
                if (jdn >= todayJdn) list.add(new Upcoming(jdn, Lang.pick(this, e.en, e.ta, "\n")));
            }
        }

        // Next Ayyam al-Beedh (13th-15th of each Hijri month; not in Ramadan or Dhul Hijjah's 13th)
        for (int i = 0; i < 70; i++) {
            Calendar d = (Calendar) today.clone();
            d.add(Calendar.DAY_OF_YEAR, i);
            HijriDate hd = HijriDate.from(d, offset);
            if (hd.fastingReason() == HijriDate.FAST_BEEDH && hd.day == 13
                    || i == 0 && hd.fastingReason() == HijriDate.FAST_BEEDH) {
                list.add(new Upcoming(HijriDate.jdnOf(d), Lang.pick(this,
                        "Ayyam al-Beedh - fasting days (13, 14, 15 " + hd.monthName(false) + ")",
                        "அய்யாமுல் பீள் - நோன்பு நாட்கள் (13, 14, 15 " + hd.monthName(true) + ")", "\n")));
                break;
            }
        }

        Collections.sort(list, new Comparator<Upcoming>() {
            @Override
            public int compare(Upcoming a, Upcoming b) {
                return Integer.compare(a.jdn, b.jdn);
            }
        });

        int shown = 0;
        for (Upcoming u : list) {
            if (shown >= 8) break;
            shown++;
            int[] g = HijriDate.jdnToGregorian(u.jdn);
            Calendar gc = Calendar.getInstance();
            gc.clear();
            gc.set(g[0], g[1] - 1, g[2]);
            String date = new java.text.SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault())
                    .format(gc.getTime());
            int days = u.jdn - todayJdn;
            String when = days == 0 ? getString(R.string.hijri_today)
                    : days == 1 ? getString(R.string.hijri_tomorrow)
                    : getString(R.string.hijri_in_days, days);

            TextView title = new TextView(this);
            title.setText(u.title);
            title.setTextSize(16);
            title.setTypeface(null, android.graphics.Typeface.BOLD);
            title.setTextColor(ContextCompat.getColor(this, R.color.on_surface));

            TextView sub = new TextView(this);
            sub.setText(date + "  ·  " + when);
            sub.setTextSize(13);
            sub.setTextColor(ContextCompat.getColor(this, R.color.text_muted));

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = (int) (12 * getResources().getDisplayMetrics().density);
            row.setLayoutParams(lp);
            row.addView(title);
            row.addView(sub);
            binding.listEvents.addView(row);
        }
        binding.txtEventsEmpty.setVisibility(shown == 0 ? View.VISIBLE : View.GONE);
    }
}
