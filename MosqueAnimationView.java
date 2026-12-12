package com.deendaily.app.ui;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/**
 * Lightweight, dependency-free mosque scene used on the DeenDaily home screen.
 * The header variant paints a soft day/night sky; the prayer-card variant paints
 * a restrained translucent mosque silhouette so prayer text remains readable.
 */
public class MosqueAnimationView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private long startTime;
    private boolean attached;
    private boolean dark;
    private boolean prayerVariant;

    public MosqueAnimationView(Context context) { this(context, null); }
    public MosqueAnimationView(Context context, AttributeSet attrs) { this(context, attrs, 0); }
    public MosqueAnimationView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        dark = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        setWillNotDraw(false);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        attached = true;
        startTime = System.currentTimeMillis();
        postInvalidateOnAnimation();
    }

    @Override protected void onDetachedFromWindow() {
        attached = false;
        removeCallbacks(invalidator);
        super.onDetachedFromWindow();
    }

    private final Runnable invalidator = new Runnable() {
        @Override public void run() {
            if (attached && getVisibility() == VISIBLE) {
                invalidate();
                postDelayed(this, 90L);
            }
        }
    };

    @Override protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        removeCallbacks(invalidator);
        if (attached && visibility == VISIBLE) post(invalidator);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (getWidth() <= 0 || getHeight() <= 0) return;
        dark = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        prayerVariant = "prayer".equals(getTag());
        float w = getWidth(), h = getHeight();
        float t = (System.currentTimeMillis() - startTime) / 1000f;
        // The design intentionally uses only a small mosque on the prayer card.
        // No large header scene, sky panel, moon, clouds or star field is drawn.
        drawMosque(canvas, w, h, t, true);
        if (!prayerVariant && attached) {
            removeCallbacks(invalidator);
            postDelayed(invalidator, 90L);
        } else if (prayerVariant && attached) {
            removeCallbacks(invalidator);
            postDelayed(invalidator, 110L);
        }
    }

    private void drawSky(Canvas c, float w, float h, float t) {
        int top = dark ? 0xFF092F28 : 0xFFE7F3EC;
        int bottom = dark ? 0xFF145A43 : 0xFFD8EADF;
        paint.setShader(new LinearGradient(0, 0, 0, h, top, bottom, Shader.TileMode.CLAMP));
        c.drawRoundRect(0, 0, w, h, dp(18), dp(18), paint);
        paint.setShader(null);

        // Soft ambient glow around the crescent.
        float moonX = w * .79f, moonY = h * .25f;
        float pulse = .78f + .14f * (float)Math.sin(t * 1.15f);
        paint.setShader(new RadialGradient(moonX, moonY, dp(35) * pulse,
                new int[]{dark ? 0x55F2D58A : 0x66D9B96A, 0x00D9B96A},
                null, Shader.TileMode.CLAMP));
        c.drawCircle(moonX, moonY, dp(35) * pulse, paint);
        paint.setShader(null);
        paint.setColor(dark ? 0xFFF6D98F : 0xFFB8954F);
        c.drawCircle(moonX, moonY, dp(12), paint);
        paint.setColor(dark ? 0xFF174D3C : 0xFFE7F3EC);
        c.drawCircle(moonX + dp(5), moonY - dp(3), dp(11), paint);

        // Tiny stars twinkle gently.
        for (int i = 0; i < 13; i++) {
            float x = w * (.07f + (i * .071f) % .86f);
            float y = h * (.10f + ((i * 37) % 61) / 100f);
            float a = .35f + .55f * (.5f + .5f * (float)Math.sin(t * 1.7f + i));
            paint.setColor(withAlpha(dark ? 0xFFFFE6A6 : 0xFFB18B42, a));
            float r = dp(i % 4 == 0 ? 1.8f : 1.1f);
            c.drawCircle(x, y, r, paint);
        }

        // Slow drifting cloud bands.
        paint.setColor(dark ? 0x1FFFFFFF : 0x55FFFFFF);
        float drift = (t * dp(4)) % (w + dp(80));
        drawCloud(c, (drift - dp(55)), h * .43f, dp(1));
        drawCloud(c, (w - drift + dp(30)), h * .31f, dp(.72f));
    }

    private void drawCloud(Canvas c, float x, float y, float scale) {
        c.save();
        c.translate(x, y);
        c.scale(scale, scale);
        c.drawRoundRect(0, dp(4), dp(48), dp(13), dp(7), dp(7), paint);
        c.drawCircle(dp(14), dp(5), dp(7), paint);
        c.drawCircle(dp(25), dp(1), dp(10), paint);
        c.drawCircle(dp(37), dp(6), dp(7), paint);
        c.restore();
    }

    private void drawMosque(Canvas c, float w, float h, float t, boolean compact) {
        float baseY = compact ? h * .92f : h * .91f;
        float centerX = w * .82f;
        // Keep the illustration deliberately small, like the supplied reference:
        // about one fifth of the card width, tucked into its lower-right corner.
        float scale = Math.max(.16f, Math.min(.23f, w / dp(360) * .20f));
        c.save();
        c.translate(centerX, baseY);
        c.scale(scale, scale);

        int mosque = dark ? 0x6698D9B7 : 0x5586C9A8;
        int highlight = dark ? 0xFFFFD987 : 0xFFC5A35B;
        paint.setShader(null);
        paint.setColor(mosque);

        // Main prayer hall and side wings.
        c.drawRect(-108, -45, 108, 0, paint);
        c.drawRect(-132, -32, -105, 0, paint);
        c.drawRect(105, -32, 132, 0, paint);
        // Main dome.
        path.reset();
        path.moveTo(-54, -44);
        path.cubicTo(-52, -94, 52, -94, 54, -44);
        path.close();
        c.drawPath(path, paint);
        // Smaller side domes.
        c.drawOval(-126, -52, -96, -27, paint);
        c.drawOval(96, -52, 126, -27, paint);

        // Minarets.
        int minaretColor = compact ? mosque : (dark ? 0xFF0E5943 : 0xFF0C7655);
        drawMinaret(c, -145, -91, highlight, minaretColor, t);
        drawMinaret(c, 145, -91, highlight, minaretColor, t);

        // Door and arched windows.
        paint.setColor(dark ? 0x5594E1BE : 0x5571B99B);
        c.drawRoundRect(-13, -31, 13, 0, 13, 13, paint);
        c.drawRoundRect(-83, -30, -66, -8, 9, 9, paint);
        c.drawRoundRect(66, -30, 83, -8, 9, 9, paint);

        // Gold dome crescent and subtle animated illumination.
        float glow = .72f + .28f * (.5f + .5f * (float)Math.sin(t * 1.6f));
        paint.setColor(withAlpha(highlight, glow));
        c.drawCircle(0, -91, 3.5f, paint);
        paint.setStrokeWidth(2f);
        c.drawLine(0, -96, 0, -105, paint);
        c.drawCircle(0, -107, 3, paint);
        c.drawCircle(-145, -96, 2.4f, paint);
        c.drawCircle(145, -96, 2.4f, paint);

        // Ground line.
        paint.setColor(dark ? 0x337BE0B8 : 0x337BE0B8);
        c.drawRect(-165, -2, 165, 2, paint);
        c.restore();
    }

    private void drawMinaret(Canvas c, float x, float top, int gold, int minaretColor, float t) {
        paint.setColor(minaretColor);
        c.drawRoundRect(x - 6, top + 15, x + 6, 0, 3, 3, paint);
        c.drawRect(x - 9, top + 27, x + 9, top + 30, paint);
        c.drawRect(x - 8, top + 14, x + 8, top + 17, paint);
        path.reset();
        path.moveTo(x - 8, top + 15);
        path.lineTo(x, top);
        path.lineTo(x + 8, top + 15);
        path.close();
        c.drawPath(path, paint);
        paint.setColor(withAlpha(gold, .72f + .25f * (float)Math.sin(t * 1.8f + x)));
        c.drawCircle(x, top - 2, 2.2f, paint);
    }

    private static int withAlpha(int color, float alpha) {
        int a = Math.max(0, Math.min(255, (int)(255f * alpha)));
        return (color & 0x00FFFFFF) | (a << 24);
    }
    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
