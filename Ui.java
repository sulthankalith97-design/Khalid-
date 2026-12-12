package com.deendaily.app;

import android.view.View;
import android.view.ViewGroup;
import android.view.MotionEvent;
import android.view.ViewTreeObserver;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Shared UI helpers. */
final class Ui {

    private Ui() {
    }

    private static final Map<View, Boolean> ANIMATED_VIEWS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<View, Boolean> WATCHED_ROOTS =
            Collections.synchronizedMap(new WeakHashMap<>());

    static int dp(android.content.Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** Rounded rectangle with optional outline (strokeDp = 0 for none). */
    static android.graphics.drawable.GradientDrawable round(android.content.Context c, int fill,
                                                            int stroke, int strokeDp, int radiusDp) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        if (strokeDp > 0) g.setStroke(dp(c, strokeDp), stroke);
        return g;
    }

    /** Same as round() but with a touch ripple on top (API 21+). */
    static android.graphics.drawable.Drawable ripple(android.content.Context c,
                                                     android.graphics.drawable.Drawable content) {
        return new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(
                        (androidx.core.content.ContextCompat.getColor(c, R.color.primary) & 0x00FFFFFF) | 0x2A000000),
                content, null);
    }

    /** Clearly visible but restrained press feedback; does not consume the normal click. */
    static void animatePress(View view) {
        if (view == null || !view.isEnabled()) return;
        if (ANIMATED_VIEWS.containsKey(view)) return;
        ANIMATED_VIEWS.put(view, Boolean.TRUE);
        view.setHapticFeedbackEnabled(true);
        view.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().cancel();
                    // Subtle: big cards shrink less than small buttons.
                    float pressed = v.getWidth() > dp(v.getContext(), 200) ? 0.98f : 0.95f;
                    v.animate()
                            .scaleX(pressed).scaleY(pressed)
                            .alpha(0.92f)
                            .setDuration(90)
                            .setInterpolator(new DecelerateInterpolator())
                            .withLayer()
                            .start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().cancel();
                    v.animate()
                            .scaleX(1f).scaleY(1f)
                            .alpha(1f)
                            .translationY(0f)
                            .translationZ(0f)
                            .setDuration(180)
                            .setInterpolator(new DecelerateInterpolator())
                            .withLayer()
                            .start();
                    break;
            }
            // Return false so Android still performs the original click and accessibility action.
            return false;
        });
    }

    private static final Map<View, Boolean> ENTERED =
            Collections.synchronizedMap(new WeakHashMap<>());

    /** False when the user turned system animations off (accessibility / battery saver). */
    private static boolean animationsEnabled(android.content.Context c) {
        try {
            return android.provider.Settings.Global.getFloat(c.getContentResolver(),
                    android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f;
        } catch (Exception e) {
            return true;
        }
    }

    private static void collectNewClickables(View view, List<View> out) {
        if (view == null || view.getVisibility() != View.VISIBLE) return;
        if (view.isEnabled() && (view.isClickable() || view.hasOnClickListeners())
                && !ENTERED.containsKey(view)) {
            out.add(view);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                collectNewClickables(group.getChildAt(i), out);
            }
        }
    }

    /**
     * Screen-open entrance: every button/tile/card fades in, scales up and slides up a little,
     * one after another from top to bottom. Each view plays it only once.
     */
    static void playEntrance(View root) {
        if (root == null || !animationsEnabled(root.getContext())) return;
        List<View> views = new ArrayList<>();
        collectNewClickables(root, views);
        final float rise = dp(root.getContext(), 10);
        for (int i = 0; i < views.size(); i++) {
            View v = views.get(i);
            ENTERED.put(v, Boolean.TRUE);
            v.setAlpha(0f);
            v.setScaleX(0.96f);
            v.setScaleY(0.96f);
            v.setTranslationY(rise);
            v.animate().cancel();
            v.animate()
                    .alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                    .setStartDelay(Math.min(i, 10) * 35L)
                    .setDuration(320)
                    .setInterpolator(new DecelerateInterpolator(1.4f))
                    .start();
        }
    }

    /** Adds press feedback to clickable controls, including controls added after screen creation. */
    static void animateImportantControls(View root) {
        if (root == null) return;
        attachToClickableViews(root);
        playEntrance(root);
        if (!WATCHED_ROOTS.containsKey(root)) {
            WATCHED_ROOTS.put(root, Boolean.TRUE);
            ViewTreeObserver observer = root.getViewTreeObserver();
            if (observer.isAlive()) {
                observer.addOnGlobalLayoutListener(() -> {
                    attachToClickableViews(root);
                    playEntrance(root);
                });
            }
        }
        root.post(() -> {
            attachToClickableViews(root);
            playEntrance(root);
        });
    }

    private static void attachToClickableViews(View view) {
        if (view == null) return;
        if (view.isEnabled() && (view.isClickable() || view.hasOnClickListeners())) {
            animatePress(view);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                attachToClickableViews(group.getChildAt(i));
            }
        }
    }

    /**
     * Android 15+ draws edge-to-edge. Keeps the view's own padding and adds the system bar sizes
     * so content never hides behind the status bar or navigation bar.
     */
    static void applySystemBarInsets(View root) {
        final int left = root.getPaddingLeft();
        final int top = root.getPaddingTop();
        final int right = root.getPaddingRight();
        final int bottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    // ------------------------------------------------------------------------------------
    // v4 design-system helpers (colors, states, sheets, inputs)
    // ------------------------------------------------------------------------------------

    static int color(android.content.Context c, int res) {
        return androidx.core.content.ContextCompat.getColor(c, res);
    }

    static boolean isNight(android.content.Context c) {
        return (c.getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    /** Standard clean card background (white surface, hairline border, 20dp corners, ripple). */
    static android.graphics.drawable.Drawable cardBg(android.content.Context c) {
        return androidx.core.content.ContextCompat.getDrawable(c, R.drawable.bg_card);
    }

    /**
     * Centered empty / error / loading placeholder.
     *
     * @param icon   drawable resource (ic_state_empty / ic_state_error) or 0 for none
     * @param action label for the optional button (null = no button)
     */
    static android.widget.LinearLayout stateView(android.content.Context c, int icon, String title,
                                                 String message, String action, Runnable onAction) {
        android.widget.LinearLayout box = new android.widget.LinearLayout(c);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setGravity(android.view.Gravity.CENTER);
        box.setPadding(dp(c, 24), dp(c, 32), dp(c, 24), dp(c, 32));
        if (icon != 0) {
            android.widget.ImageView iv = new android.widget.ImageView(c);
            iv.setImageResource(icon);
            iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            box.addView(iv, new android.widget.LinearLayout.LayoutParams(dp(c, 64), dp(c, 64)));
        }
        if (title != null && !title.isEmpty()) {
            android.widget.TextView t = new android.widget.TextView(c);
            t.setText(title);
            t.setTextSize(18);
            t.setGravity(android.view.Gravity.CENTER);
            t.setTypeface(android.graphics.Typeface.create("sans-serif-medium",
                    android.graphics.Typeface.BOLD));
            t.setTextColor(color(c, R.color.on_surface));
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(c, 14);
            box.addView(t, lp);
        }
        if (message != null && !message.isEmpty()) {
            android.widget.TextView m = new android.widget.TextView(c);
            m.setText(message);
            m.setTextSize(15);
            m.setGravity(android.view.Gravity.CENTER);
            m.setLineSpacing(dp(c, 3), 1f);
            m.setTextColor(color(c, R.color.text_secondary));
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(c, 6);
            box.addView(m, lp);
        }
        if (action != null && onAction != null) {
            android.widget.TextView b = new android.widget.TextView(c);
            b.setText(action);
            b.setTextSize(15);
            b.setGravity(android.view.Gravity.CENTER);
            b.setTypeface(android.graphics.Typeface.create("sans-serif-medium",
                    android.graphics.Typeface.BOLD));
            b.setTextColor(color(c, R.color.on_primary));
            b.setBackground(ripple(c, round(c, color(c, R.color.primary), 0, 0, 16)));
            b.setPadding(dp(c, 24), dp(c, 14), dp(c, 24), dp(c, 14));
            b.setClickable(true);
            b.setOnClickListener(v -> onAction.run());
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(c, 18);
            box.addView(b, lp);
        }
        return box;
    }

    /** Selection callback for {@link #showActionSheet}. */
    interface OnPick {
        void pick(int index);
    }

    /**
     * Modern bottom sheet with a title and a list of tappable rows. Replaces the old plain
     * AlertDialog item lists; every row calls back with its index.
     */
    static com.google.android.material.bottomsheet.BottomSheetDialog showActionSheet(
            android.content.Context c, String title, String[] labels, OnPick listener) {
        final com.google.android.material.bottomsheet.BottomSheetDialog sheet =
                new com.google.android.material.bottomsheet.BottomSheetDialog(c);
        android.widget.LinearLayout box = new android.widget.LinearLayout(c);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setPadding(dp(c, 20), dp(c, 8), dp(c, 20), dp(c, 20));

        if (title != null) {
            android.widget.TextView t = new android.widget.TextView(c);
            t.setText(title);
            t.setTextSize(18);
            t.setTypeface(android.graphics.Typeface.create("sans-serif-medium",
                    android.graphics.Typeface.BOLD));
            t.setTextColor(color(c, R.color.on_surface));
            t.setPadding(dp(c, 4), dp(c, 8), dp(c, 4), dp(c, 12));
            box.addView(t);
        }
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            android.widget.TextView row = new android.widget.TextView(c);
            row.setText(labels[i]);
            row.setTextSize(16);
            row.setTextColor(color(c, R.color.on_surface));
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setMinHeight(dp(c, 52));
            row.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 10));
            row.setBackground(ripple(c, round(c, color(c, R.color.soft_tile), 0, 0, 16)));
            row.setClickable(true);
            row.setOnClickListener(v -> {
                sheet.dismiss();
                if (listener != null) listener.pick(index);
            });
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(c, 8);
            box.addView(row, lp);
        }
        android.widget.ScrollView scroll = new android.widget.ScrollView(c);
        scroll.addView(box);
        sheet.setContentView(scroll);
        sheet.show();
        return sheet;
    }

    /** Rounded outlined input look with a focus ring; keeps all existing input behaviour. */
    static void styleInput(android.widget.EditText e) {
        android.content.Context c = e.getContext();
        e.setBackgroundResource(R.drawable.bg_input);
        e.setTextColor(color(c, R.color.on_surface));
        e.setHintTextColor(color(c, R.color.text_muted));
        e.setTextSize(16);
        e.setMinHeight(dp(c, 52));
        e.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
    }
}
