package com.deendaily.app;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

/** Small view builders shared by the Quran screens. */
final class QuranUi {

    private QuranUi() {
    }

    static int selectableBorderless(Context c) {
        TypedValue tv = new TypedValue();
        c.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true);
        return tv.resourceId;
    }

    static ImageButton backButton(final Activity a) {
        ImageButton b = new ImageButton(a);
        b.setImageResource(R.drawable.ic_back);
        b.setContentDescription(a.getString(R.string.cd_back));
        b.setBackgroundResource(R.drawable.bg_icon_button);
        b.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        b.setPadding(Ui.dp(a, 11), Ui.dp(a, 11), Ui.dp(a, 11), Ui.dp(a, 11));
        b.setOnClickListener(v -> a.finish());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 44), Ui.dp(a, 44));
        lp.rightMargin = Ui.dp(a, 12);
        b.setLayoutParams(lp);
        return b;
    }

    static TextView title(Context c, String text) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(22);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        t.setTextColor(ContextCompat.getColor(c, R.color.on_surface));
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return t;
    }

    /** Filled soft emerald pill (language / primary small action). */
    static TextView pill(Context c, String text) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(13);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        t.setTextColor(ContextCompat.getColor(c, R.color.on_primary));
        t.setBackground(Ui.ripple(c, Ui.round(c, ContextCompat.getColor(c, R.color.primary), 0, 0, 50)));
        t.setPadding(Ui.dp(c, 16), Ui.dp(c, 9), Ui.dp(c, 16), Ui.dp(c, 9));
        t.setClickable(true);
        t.setGravity(android.view.Gravity.CENTER);
        return t;
    }

    /** Outlined label (used for the text-size and Saved buttons). */
    static TextView outlinePill(Context c, String text) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(13);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        t.setTextColor(ContextCompat.getColor(c, R.color.primary));
        t.setBackground(Ui.ripple(c, Ui.round(c, ContextCompat.getColor(c, R.color.surface),
                ContextCompat.getColor(c, R.color.divider), 1, 50)));
        t.setPadding(Ui.dp(c, 14), Ui.dp(c, 9), Ui.dp(c, 14), Ui.dp(c, 9));
        t.setClickable(true);
        t.setGravity(android.view.Gravity.CENTER);
        return t;
    }
}
