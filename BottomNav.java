package com.deendaily.app;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.ImageViewCompat;

/**
 * Bottom tab bar shared by Home, Prayers, Features and Settings.
 * Call attach() right after setContentView(); it wraps the screen and also handles system bar insets.
 */
final class BottomNav {

    static final int HOME = 0, PRAYERS = 1, FEATURES = 2, SETTINGS = 3;

    private static final int[] ICONS = {
            R.drawable.ic_nav_home, R.drawable.ic_nav_prayers,
            R.drawable.ic_nav_tools, R.drawable.ic_nav_settings};
    private static final int[] LABELS = {
            R.string.nav_home, R.string.nav_prayers, R.string.nav_features, R.string.settings};
    private static final Class<?>[] TARGETS = {
            MainActivity.class, PrayersActivity.class, FeaturesActivity.class, SettingsActivity.class};

    private BottomNav() {
    }

    static void attach(final AppCompatActivity a, final int selected) {
        ViewGroup content = a.findViewById(android.R.id.content);
        View screen = content.getChildAt(0);
        content.removeView(screen);

        LinearLayout wrap = new LinearLayout(a);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(ContextCompat.getColor(a, R.color.bg));
        wrap.addView(screen, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        View line = new View(a);
        line.setBackgroundColor(ContextCompat.getColor(a, R.color.divider));
        wrap.addView(line, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 1)));

        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(ContextCompat.getColor(a, R.color.surface));
        bar.setPadding(Ui.dp(a, 8), Ui.dp(a, 8), Ui.dp(a, 8), Ui.dp(a, 8));
        ViewCompat.setElevation(bar, Ui.dp(a, 6));
        int active = ContextCompat.getColor(a, R.color.primary);
        int idle = ContextCompat.getColor(a, R.color.text_muted);

        for (int i = 0; i < 4; i++) {
            final int index = i;
            final boolean isSelected = i == selected;
            LinearLayout item = new LinearLayout(a);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setClickable(true);
            item.setFocusable(true);
            item.setContentDescription(a.getString(LABELS[i]));
            item.setSelected(isSelected);
            int color = isSelected ? active : idle;

            // Pill indicator behind the icon (filled only for the selected tab)
            FrameLayout pill = new FrameLayout(a);
            pill.setDuplicateParentStateEnabled(true);
            if (isSelected) pill.setBackgroundResource(R.drawable.bg_nav_indicator);
            else pill.setBackground(Ui.ripple(a, Ui.round(a, android.graphics.Color.TRANSPARENT, 0, 0, 16)));

            ImageView icon = new ImageView(a);
            icon.setImageResource(ICONS[i]);
            ImageViewCompat.setImageTintList(icon, android.content.res.ColorStateList.valueOf(color));
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(Ui.dp(a, 24), Ui.dp(a, 24), Gravity.CENTER);
            pill.addView(icon, ilp);
            item.addView(pill, new LinearLayout.LayoutParams(Ui.dp(a, 60), Ui.dp(a, 34)));

            TextView label = new TextView(a);
            label.setText(LABELS[i]);
            label.setTextSize(11f);
            label.setTextColor(color);
            label.setGravity(Gravity.CENTER);
            label.setSingleLine(true);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            label.setTypeface(android.graphics.Typeface.create("sans-serif-medium",
                    isSelected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(a, 3);
            item.addView(label, lp);
            item.setOnClickListener(v -> go(a, selected, index));
            bar.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        wrap.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(wrap, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        final int barBottom = bar.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(wrap, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, 0);
            // The tab bar itself extends under the gesture/navigation bar so it never floats.
            bar.setPadding(bar.getPaddingLeft(), bar.getPaddingTop(), bar.getPaddingRight(),
                    barBottom + bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    private static int withAlpha(int color, int alpha) {
        return android.graphics.Color.argb(alpha, android.graphics.Color.red(color),
                android.graphics.Color.green(color), android.graphics.Color.blue(color));
    }

    private static void go(AppCompatActivity a, int current, int target) {
        if (target == current) return;
        Intent i = new Intent(a, TARGETS[target]);
        i.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
        if (target == HOME) i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        a.startActivity(i);
        if (current != HOME) a.finish(); // tabs replace each other; Home stays underneath
        a.overridePendingTransition(0, 0);
    }
}
