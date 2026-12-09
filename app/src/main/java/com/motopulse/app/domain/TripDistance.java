package com.motopulse.app.domain;

import com.motopulse.app.util.Constants;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class TripDistance {
    private TripDistance() {
    }

    public static double meters(double fromLat, double fromLng, double toLat, double toLng) {
        double latDelta = Math.toRadians(toLat - fromLat);
        double lngDelta = Math.toRadians(toLng - fromLng);
        double a = Math.pow(Math.sin(latDelta / 2), 2)
                + Math.cos(Math.toRadians(fromLat)) * Math.cos(Math.toRadians(toLat))
                * Math.pow(Math.sin(lngDelta / 2), 2);
        return 2 * Constants.EARTH_RADIUS_METERS * Math.asin(Math.sqrt(Math.min(1, a)));
    }

    public static double averageSpeedKmh(double distanceKm, long durationSec) {
        return durationSec > 0 ? distanceKm * 3600 / durationSec : 0;
    }

    public static double roundKilometers(double distanceKm) {
        return BigDecimal.valueOf(distanceKm).setScale(Constants.ODOMETER_DECIMAL_PLACES,
                RoundingMode.HALF_UP).doubleValue();
    }
}
