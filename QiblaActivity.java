package com.deendaily.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.hardware.GeomagneticField;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.FrameLayout;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.deendaily.app.databinding.ActivityQiblaBinding;

/** Compass that points to the Kaaba, using the saved location and the rotation-vector sensor. */
public class QiblaActivity extends AppCompatActivity implements SensorEventListener {

    private ActivityQiblaBinding binding;
    private CompassView compass;
    private SensorManager sensorManager;
    private Sensor rotationSensor;

    private boolean ready = false;      // location known
    private double qiblaBearing;        // degrees from true north
    private float declination;          // magnetic -> true north correction
    private float heading;              // smoothed device heading, degrees from true north
    private boolean haveHeading = false;
    private boolean wasAligned = false;

    private final float[] rotationMatrix = new float[9];
    private final float[] orientation = new float[3];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityQiblaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemBarInsets(binding.qiblaRoot);

        binding.btnBack.setOnClickListener(v -> finish());

        compass = new CompassView(this);
        binding.compassHolder.addView(compass, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        rotationSensor = sensorManager == null ? null
                : sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);

        if (!Prefs.hasLocation(this)) {
            binding.txtQiblaInfo.setText(R.string.qibla_no_location);
            binding.txtQiblaStatus.setVisibility(View.GONE);
            return;
        }

        double lat = Prefs.getLat(this);
        double lng = Prefs.getLng(this);
        qiblaBearing = Qibla.bearing(lat, lng);
        declination = new GeomagneticField((float) lat, (float) lng, 0f,
                System.currentTimeMillis()).getDeclination();

        compass.setQibla((float) qiblaBearing);
        binding.txtQiblaInfo.setText(getString(R.string.qibla_bearing, (int) Math.round(qiblaBearing)));

        if (rotationSensor == null) {
            binding.txtQiblaStatus.setText(R.string.qibla_no_sensor);
        } else {
            ready = true;
        }
            Ui.animateImportantControls(getWindow().getDecorView());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ready) {
            sensorManager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_UI);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) sensorManager.unregisterListener(this);
        haveHeading = false;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ROTATION_VECTOR) return;

        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
        SensorManager.getOrientation(rotationMatrix, orientation);
        float azimuth = (float) Math.toDegrees(orientation[0]) + declination;
        azimuth = (azimuth % 360f + 360f) % 360f;

        if (!haveHeading) {
            heading = azimuth;
            haveHeading = true;
        } else {
            // Smooth the needle, taking the short way round 359 -> 0
            float delta = (float) Qibla.angleDiff(heading, azimuth);
            heading = (heading + 0.2f * delta + 360f) % 360f;
        }

        boolean aligned = Math.abs(Qibla.angleDiff(heading, qiblaBearing)) <= 3.0;
        compass.setHeading(heading);
        compass.setAligned(aligned);

        if (aligned != wasAligned) {
            wasAligned = aligned;
            binding.txtQiblaStatus.setText(aligned ? R.string.qibla_facing : R.string.qibla_turn);
            if (aligned) compass.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    // ---------- Compass drawing ----------

    /** Dial that rotates with the phone; the Kaaba mark sits at the Qibla bearing on the dial. */
    static final class CompassView extends View {

        private float heading = 0f;
        private float qibla = 0f;
        private boolean hasQibla = false;
        private boolean aligned = false;

        private final float density;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint north = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint kaaba = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint gold = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pointer = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path triangle = new Path();
        private final RectF box = new RectF();
        private final int primary;
        private final int divider;

        CompassView(Context c) {
            super(c);
            density = c.getResources().getDisplayMetrics().density;
            primary = ContextCompat.getColor(c, R.color.primary);
            divider = ContextCompat.getColor(c, R.color.divider);

            fill.setStyle(Paint.Style.FILL);
            fill.setColor(ContextCompat.getColor(c, R.color.surface));

            ring.setStyle(Paint.Style.STROKE);

            tick.setStyle(Paint.Style.STROKE);
            tick.setStrokeWidth(dp(2));
            tick.setColor(ContextCompat.getColor(c, R.color.text_muted));

            north.setStyle(Paint.Style.STROKE);
            north.setStrokeWidth(dp(3));
            north.setColor(ContextCompat.getColor(c, R.color.warning));

            label.setColor(ContextCompat.getColor(c, R.color.text_secondary));
            label.setTextAlign(Paint.Align.CENTER);
            label.setFakeBoldText(true);
            label.setTextSize(dp(16));

            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(dp(3));
            line.setStrokeCap(Paint.Cap.ROUND);
            line.setColor(primary);

            kaaba.setStyle(Paint.Style.FILL);
            kaaba.setColor(ContextCompat.getColor(c, R.color.on_surface));
            gold.setStyle(Paint.Style.FILL);
            gold.setColor(ContextCompat.getColor(c, R.color.warning));

            pointer.setStyle(Paint.Style.FILL);
            pointer.setColor(primary);
        }

        void setHeading(float h) {
            heading = h;
            invalidate();
        }

        void setQibla(float q) {
            qibla = q;
            hasQibla = true;
            invalidate();
        }

        void setAligned(boolean a) {
            if (aligned != a) {
                aligned = a;
                invalidate();
            }
        }

        private float dp(float v) {
            return v * density;
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            int w = MeasureSpec.getSize(widthSpec);
            setMeasuredDimension(w, w); // square
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float r = Math.min(cx, cy) - dp(18);

            // Dial background + ring (thicker and coloured when facing the Qibla)
            canvas.drawCircle(cx, cy, r, fill);
            ring.setColor(aligned ? primary : divider);
            ring.setStrokeWidth(aligned ? dp(5) : dp(2));
            canvas.drawCircle(cx, cy, r, ring);

            // Fixed marker at the top: where the phone is pointing
            triangle.reset();
            triangle.moveTo(cx - dp(10), cy - r - dp(14));
            triangle.lineTo(cx + dp(10), cy - r - dp(14));
            triangle.lineTo(cx, cy - r + dp(2));
            triangle.close();
            canvas.drawPath(triangle, pointer);

            // Everything below turns with the phone (north stays north)
            canvas.save();
            canvas.rotate(-heading, cx, cy);

            for (int a = 0; a < 360; a += 10) {
                float len = (a % 90 == 0) ? dp(16) : (a % 30 == 0 ? dp(11) : dp(6));
                canvas.save();
                canvas.rotate(a, cx, cy);
                canvas.drawLine(cx, cy - r + dp(4), cx, cy - r + dp(4) + len, a == 0 ? north : tick);
                canvas.restore();
            }

            String[] names = {"N", "E", "S", "W"};
            for (int i = 0; i < 4; i++) {
                canvas.save();
                canvas.rotate(i * 90, cx, cy);
                canvas.drawText(names[i], cx, cy - r + dp(44), label);
                canvas.restore();
            }

            if (hasQibla) {
                canvas.save();
                canvas.rotate(qibla, cx, cy);
                // line from the centre towards the Kaaba mark
                canvas.drawLine(cx, cy, cx, cy - r + dp(78), line);
                // Kaaba mark: dark cube with a gold band
                float my = cy - r + dp(62);
                float half = dp(13);
                box.set(cx - half, my - half, cx + half, my + half);
                canvas.drawRoundRect(box, dp(3), dp(3), kaaba);
                box.set(cx - half, my - dp(7), cx + half, my - dp(3));
                canvas.drawRect(box, gold);
                canvas.restore();
            }

            canvas.restore();

            // Centre dot
            canvas.drawCircle(cx, cy, dp(6), pointer);
        }
    }
}
