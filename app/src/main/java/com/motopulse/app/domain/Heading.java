package com.motopulse.app.domain;

import com.motopulse.app.util.Constants;

public final class Heading {
    private Float degrees;

    public Float getDegrees() {
        return degrees;
    }

    public void update(float speedKmh, Float gpsBearing, Float compassBearing) {
        Float target = speedKmh >= Constants.GPS_BEARING_MIN_SPEED_KMH
                ? gpsBearing : compassBearing;
        if (target == null || !Float.isFinite(target)) {
            return;
        }
        degrees = degrees == null ? normalize(target) : interpolate(degrees, target);
    }

    private static float interpolate(float from, float to) {
        float delta = normalize(to - from + 180f) - 180f;
        return normalize(from + delta * Constants.HEADING_SMOOTHING_ALPHA);
    }

    private static float normalize(float angle) {
        return (angle % 360f + 360f) % 360f;
    }
}
