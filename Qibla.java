package com.deendaily.app;

/** Qibla direction maths. Pure Java (no Android imports) so it can be unit tested on the JVM. */
public final class Qibla {

    public static final double KAABA_LAT = 21.422487;
    public static final double KAABA_LNG = 39.826206;

    private Qibla() {
    }

    /** Initial great-circle bearing from (lat, lng) to the Kaaba, in degrees clockwise from true north (0..360). */
    public static double bearing(double lat, double lng) {
        double phi1 = Math.toRadians(lat);
        double phi2 = Math.toRadians(KAABA_LAT);
        double dLambda = Math.toRadians(KAABA_LNG - lng);
        double y = Math.sin(dLambda) * Math.cos(phi2);
        double x = Math.cos(phi1) * Math.sin(phi2) - Math.sin(phi1) * Math.cos(phi2) * Math.cos(dLambda);
        double deg = Math.toDegrees(Math.atan2(y, x));
        return (deg + 360.0) % 360.0;
    }

    /** Smallest signed angle (-180..180) from heading a to heading b. */
    public static double angleDiff(double from, double to) {
        double d = ((to - from) % 360.0 + 540.0) % 360.0 - 180.0;
        return d;
    }
}
