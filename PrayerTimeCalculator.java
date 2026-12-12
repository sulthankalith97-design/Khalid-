package com.deendaily.app;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Offline prayer time calculator (astronomical algorithm, same approach as PrayTimes.org).
 * Pure Java, no Android imports, so it can be unit tested on the JVM.
 *
 * Default: Muslim World League (Fajr 18, Isha 17), standard Asr (Shafi'i/Maliki/Hanbali).
 */
public class PrayerTimeCalculator {

    public static final int FAJR = 0, SUNRISE = 1, DHUHR = 2, ASR = 3, MAGHRIB = 4, ISHA = 5;

    private final double fajrAngle;
    private final double ishaAngle;
    private final double ishaMinutesAfterMaghrib; // > 0 means fixed interval (Umm al-Qura)
    private final int asrFactor; // 1 = Standard, 2 = Hanafi
    /** Manual correction in minutes for each time (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha). */
    private final int[] adjustMinutes = new int[6];
    /** Fixed Isha interval used during Ramadan instead of ishaMinutesAfterMaghrib (0 = same all year). */
    private int ishaRamadanMinutes = 0;
    /** User's Hijri date correction in days, so the Ramadan rule matches the local moon sighting. */
    private int hijriOffset = 0;

    public PrayerTimeCalculator(double fajrAngle, double ishaAngle, double ishaMinutesAfterMaghrib, int asrFactor) {
        this.fajrAngle = fajrAngle;
        this.ishaAngle = ishaAngle;
        this.ishaMinutesAfterMaghrib = ishaMinutesAfterMaghrib;
        this.asrFactor = asrFactor;
    }

    public static final int METHOD_MWL = 0, METHOD_KARACHI = 1, METHOD_ISNA = 2,
            METHOD_EGYPT = 3, METHOD_UMM_AL_QURA = 4, METHOD_KUWAIT = 5, METHOD_QATAR = 6,
            METHOD_SINGAPORE = 7, METHOD_TURKEY = 8, METHOD_DUBAI = 9, METHOD_CUSTOM = 10;

    /** Highest valid METHOD_* value. */
    public static final int METHOD_MAX = METHOD_CUSTOM;

    /** Allowed range (degrees) for custom Fajr / Isha angles. */
    public static final double CUSTOM_ANGLE_MIN = 10, CUSTOM_ANGLE_MAX = 22;
    public static final double DEFAULT_CUSTOM_FAJR = 18, DEFAULT_CUSTOM_ISHA = 17;

    /** Builds a calculator for one of the METHOD_* constants (custom angles use the defaults). */
    public static PrayerTimeCalculator create(int method, boolean hanafiAsr) {
        return create(method, hanafiAsr, DEFAULT_CUSTOM_FAJR, DEFAULT_CUSTOM_ISHA);
    }

    /**
     * Builds a calculator for one of the METHOD_* constants. customFajr / customIsha (degrees below
     * the horizon) are only used when method is METHOD_CUSTOM.
     */
    public static PrayerTimeCalculator create(int method, boolean hanafiAsr,
                                              double customFajr, double customIsha) {
        int asr = hanafiAsr ? 2 : 1;
        switch (method) {
            case METHOD_KARACHI:
                return new PrayerTimeCalculator(18, 18, 0, asr);
            case METHOD_ISNA:
                return new PrayerTimeCalculator(15, 15, 0, asr);
            case METHOD_EGYPT:
                return new PrayerTimeCalculator(19.5, 17.5, 0, asr);
            case METHOD_UMM_AL_QURA:
                return new PrayerTimeCalculator(18.5, 0, 90, asr).withRamadanIsha(120);
            case METHOD_KUWAIT:
                return new PrayerTimeCalculator(18, 17.5, 0, asr);
            case METHOD_QATAR:
                return new PrayerTimeCalculator(18, 0, 90, asr);
            case METHOD_SINGAPORE:
                return new PrayerTimeCalculator(20, 18, 0, asr);
            case METHOD_TURKEY:
                return new PrayerTimeCalculator(18, 17, 0, asr);
            case METHOD_DUBAI:
                return new PrayerTimeCalculator(18.2, 18.2, 0, asr);
            case METHOD_CUSTOM:
                return new PrayerTimeCalculator(
                        clampAngle(customFajr), clampAngle(customIsha), 0, asr);
            case METHOD_MWL:
            default:
                return new PrayerTimeCalculator(18, 17, 0, asr);
        }
    }

    private static double clampAngle(double a) {
        return Math.max(CUSTOM_ANGLE_MIN, Math.min(CUSTOM_ANGLE_MAX, a));
    }

    /** Sets manual minute corrections (index = FAJR..ISHA). Returns this for chaining. */
    public PrayerTimeCalculator withAdjustments(int[] minutes) {
        for (int i = 0; i < 6 && minutes != null && i < minutes.length; i++) {
            adjustMinutes[i] = minutes[i];
        }
        return this;
    }

    /** Fixed Isha interval (minutes after Maghrib) used during Ramadan. Returns this for chaining. */
    public PrayerTimeCalculator withRamadanIsha(int minutesAfterMaghrib) {
        this.ishaRamadanMinutes = minutesAfterMaghrib;
        return this;
    }

    /** Hijri date correction (days) used to detect Ramadan. Returns this for chaining. */
    public PrayerTimeCalculator withHijriOffset(int days) {
        this.hijriOffset = days;
        return this;
    }

    /** Muslim World League, standard Asr. */
    public static PrayerTimeCalculator muslimWorldLeague() {
        return new PrayerTimeCalculator(18, 17, 0, 1);
    }

    /** Karachi (University of Islamic Sciences), standard Asr. */
    public static PrayerTimeCalculator karachi() {
        return new PrayerTimeCalculator(18, 18, 0, 1);
    }

    /**
     * Returns the 6 times (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha) as epoch millis for the
     * given calendar date (in the calendar's own time zone), or null if the sun never reaches
     * the required angle (very high latitudes).
     */
    public long[] timesFor(Calendar date, double lat, double lng) {
        TimeZone tz = date.getTimeZone();
        int year = date.get(Calendar.YEAR);
        int month = date.get(Calendar.MONTH) + 1;
        int day = date.get(Calendar.DAY_OF_MONTH);

        Calendar noon = (Calendar) date.clone();
        noon.set(year, month - 1, day, 12, 0, 0);
        noon.set(Calendar.MILLISECOND, 0);
        double tzHours = tz.getOffset(noon.getTimeInMillis()) / 3600000.0;

        boolean ramadan = ishaRamadanMinutes > 0 && HijriDate.from(date, hijriOffset).month == 9;
        double[] h = computeHours(year, month, day, lat, lng, tzHours, ramadan);
        for (double v : h) {
            if (Double.isNaN(v) || Double.isInfinite(v)) return null;
        }

        long[] out = new long[6];
        for (int i = 0; i < 6; i++) {
            // Round to nearest minute, then place on the calendar day
            long totalMinutes = Math.round(h[i] * 60.0) + adjustMinutes[i];
            Calendar c = (Calendar) date.clone();
            c.set(year, month - 1, day, 0, 0, 0);
            c.set(Calendar.MILLISECOND, 0);
            c.add(Calendar.MINUTE, (int) totalMinutes);
            out[i] = c.getTimeInMillis();
        }
        return out;
    }

    // ---- Core maths ----

    double[] computeHours(int year, int month, int day, double lat, double lng, double tzHours) {
        return computeHours(year, month, day, lat, lng, tzHours, false);
    }

    double[] computeHours(int year, int month, int day, double lat, double lng, double tzHours,
                          boolean ramadan) {
        double jDate = julian(year, month, day) - lng / (15.0 * 24.0);
        final double riseSet = 0.833;
        final double fixedIsha = ramadan && ishaRamadanMinutes > 0 ? ishaRamadanMinutes : ishaMinutesAfterMaghrib;

        double fajr = sunAngleTime(jDate, lat, fajrAngle, 5 / 24.0, true);
        double sunrise = sunAngleTime(jDate, lat, riseSet, 6 / 24.0, true);
        double dhuhr = midDay(jDate, 12 / 24.0);
        double asr = asrTime(jDate, lat, asrFactor, 13 / 24.0);
        double maghrib = sunAngleTime(jDate, lat, riseSet, 18 / 24.0, false);
        double isha = fixedIsha > 0
                ? Double.NaN // replaced below
                : sunAngleTime(jDate, lat, ishaAngle, 18 / 24.0, false);

        double shift = tzHours - lng / 15.0;
        fajr += shift;
        sunrise += shift;
        dhuhr += shift;
        asr += shift;
        maghrib += shift;
        isha = fixedIsha > 0 ? maghrib + fixedIsha / 60.0 : isha + shift;

        // High latitudes: when twilight never ends (or lasts too long) the angle-based Fajr / Isha
        // are missing or absurd. Fall back to the "angle-based" night portion rule (angle / 60 of
        // the night). Needs a real sunrise and sunset, so polar day / night still returns null.
        if (!Double.isNaN(sunrise) && !Double.isNaN(maghrib)) {
            double night = fixHour(sunrise - maghrib);
            double fajrPortion = fajrAngle / 60.0 * night;
            double fajrGap = fixHour(sunrise - fajr);
            if (Double.isNaN(fajr) || fajrGap > fajrPortion) {
                fajr = sunrise - fajrPortion;
            }
            if (fixedIsha <= 0) {
                double ishaPortion = ishaAngle / 60.0 * night;
                double ishaGap = fixHour(isha - maghrib);
                if (Double.isNaN(isha) || ishaGap > ishaPortion) {
                    isha = maghrib + ishaPortion;
                }
            }
        }

        return new double[]{fajr, sunrise, dhuhr, asr, maghrib, isha};
    }

    private static double midDay(double jDate, double t) {
        double eqt = sunPosition(jDate + t)[1];
        return fixHour(12 - eqt);
    }

    private static double sunAngleTime(double jDate, double lat, double angle, double t, boolean ccw) {
        double decl = sunPosition(jDate + t)[0];
        double noon = midDay(jDate, t);
        double x = (-sin(angle) - sin(decl) * sin(lat)) / (cos(decl) * cos(lat));
        if (x > 1 || x < -1) return Double.NaN;
        double ha = Math.toDegrees(Math.acos(x)) / 15.0;
        return noon + (ccw ? -ha : ha);
    }

    private static double asrTime(double jDate, double lat, int factor, double t) {
        double decl = sunPosition(jDate + t)[0];
        double angle = -Math.toDegrees(Math.atan(1.0 / (factor + Math.tan(Math.toRadians(Math.abs(lat - decl))))));
        return sunAngleTime(jDate, lat, angle, t, false);
    }

    /** Returns {declination (deg), equation of time (hours)}. */
    private static double[] sunPosition(double jd) {
        double d = jd - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * d);
        double q = fixAngle(280.459 + 0.98564736 * d);
        double L = fixAngle(q + 1.915 * sin(g) + 0.020 * sin(2 * g));
        double e = 23.439 - 0.00000036 * d;
        double ra = Math.toDegrees(Math.atan2(cos(e) * sin(L), cos(L))) / 15.0;
        double eqt = q / 15.0 - fixHour(ra);
        double decl = Math.toDegrees(Math.asin(sin(e) * sin(L)));
        return new double[]{decl, eqt};
    }

    private static double julian(int year, int month, int day) {
        if (month <= 2) {
            year -= 1;
            month += 12;
        }
        double a = Math.floor(year / 100.0);
        double b = 2 - a + Math.floor(a / 4.0);
        return Math.floor(365.25 * (year + 4716)) + Math.floor(30.6001 * (month + 1)) + day + b - 1524.5;
    }

    private static double sin(double deg) { return Math.sin(Math.toRadians(deg)); }
    private static double cos(double deg) { return Math.cos(Math.toRadians(deg)); }
    private static double fixAngle(double a) { return fix(a, 360); }
    private static double fixHour(double a) { return fix(a, 24); }
    private static double fix(double a, double mode) {
        a = a - mode * Math.floor(a / mode);
        return a < 0 ? a + mode : a;
    }
}
