package com.motopulse.app.domain;

import com.motopulse.app.util.Constants;

public final class GpsPointFilter {
    private Fix previousSample;
    private Fix anchor;

    public void reset() {
        previousSample = null;
        anchor = null;
    }

    public Accepted accept(Fix fix) {
        if (!Float.isFinite(fix.accuracy()) || fix.accuracy() < 0
                || fix.accuracy() > Constants.GPS_MAX_ACCURACY_METERS
                || (previousSample != null && fix.elapsedMillis() <= previousSample.elapsedMillis())) {
            return null;
        }

        Float speed = fix.speedMetersPerSecond();
        if (speed == null && previousSample != null) {
            speed = (float) (distance(previousSample, fix) * 1000
                    / (fix.elapsedMillis() - previousSample.elapsedMillis()));
        }
        previousSample = fix;
        if (speed == null || !Float.isFinite(speed)
                || speed * Constants.METERS_PER_SECOND_TO_KMH < Constants.GPS_MIN_MOVING_SPEED_KMH) {
            return null;
        }

        double meters = anchor == null ? 0 : distance(anchor, fix);
        if (anchor != null && meters < Constants.GPS_MIN_MOVEMENT_METERS) {
            return null;
        }
        anchor = fix;
        return new Accepted(meters, speed);
    }

    private static double distance(Fix a, Fix b) {
        return TripDistance.meters(a.lat(), a.lng(), b.lat(), b.lng());
    }

    public record Fix(double lat, double lng, float accuracy, Float speedMetersPerSecond,
                      long elapsedMillis) {
    }

    public record Accepted(double meters, float speedMetersPerSecond) {
    }
}
