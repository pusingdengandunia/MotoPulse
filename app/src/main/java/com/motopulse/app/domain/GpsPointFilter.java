package com.motopulse.app.domain;

import com.motopulse.app.util.Constants;

import java.util.function.Consumer;

public final class GpsPointFilter {
    private Fix previousSample;
    private Fix anchor;

    public void reset() {
        previousSample = null;
        anchor = null;
    }

    public Accepted accept(Fix fix) {
        return accept(fix, reason -> { });
    }

    public Accepted accept(Fix fix, Consumer<String> dropped) {
        if (!Double.isFinite(fix.lat()) || !Double.isFinite(fix.lng())
                || Math.abs(fix.lat()) > 90 || Math.abs(fix.lng()) > 180) {
            dropped.accept("coordinates");
            return null;
        }
        if (!Float.isFinite(fix.accuracy()) || fix.accuracy() < 0
                || fix.accuracy() > Constants.GPS_MAX_ACCURACY_METERS) {
            dropped.accept("accuracy");
            return null;
        }
        if (previousSample != null && fix.elapsedMillis() <= previousSample.elapsedMillis()) {
            dropped.accept("out_of_order");
            return null;
        }

        Float speed = fix.speedMetersPerSecond();
        if (speed == null && previousSample != null) {
            speed = (float) (distance(previousSample, fix) * 1000
                    / (fix.elapsedMillis() - previousSample.elapsedMillis()));
        }
        previousSample = fix;
        if (speed == null || !Float.isFinite(speed)) {
            dropped.accept("speed_unavailable");
            return null;
        }
        if (speed * Constants.METERS_PER_SECOND_TO_KMH < Constants.GPS_MIN_MOVING_SPEED_KMH) {
            dropped.accept("below_speed_threshold");
            return null;
        }

        double meters = anchor == null ? 0 : distance(anchor, fix);
        if (anchor != null && meters < Constants.GPS_MIN_MOVEMENT_METERS) {
            dropped.accept("below_distance_threshold");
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
