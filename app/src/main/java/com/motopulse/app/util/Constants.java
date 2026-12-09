package com.motopulse.app.util;

import com.motopulse.app.domain.Component;
import com.motopulse.app.domain.MotorcycleType;

public final class Constants {
    public static final long GPS_MIN_SAMPLE_INTERVAL_MILLIS = 1_000;
    public static final long GPS_MAX_SAMPLE_INTERVAL_MILLIS = 2_000;
    public static final float GPS_MAX_ACCURACY_METERS = 25;
    public static final float GPS_MIN_MOVEMENT_METERS = 3;
    public static final float GPS_MIN_MOVING_SPEED_KMH = 1;
    public static final float GPS_BEARING_MIN_SPEED_KMH = 5;
    public static final long GPS_FIX_MAX_AGE_MILLIS = 10_000;
    public static final float METERS_PER_SECOND_TO_KMH = 3.6f;
    public static final float COMPASS_LOW_PASS_ALPHA = 0.15f;
    public static final float HEADING_SMOOTHING_ALPHA = 0.22f;
    public static final float TRACKING_MAP_ZOOM = 17f;
    public static final long TRACK_POINT_FLUSH_INTERVAL_MILLIS = 10_000;
    public static final int TRACK_POINT_FLUSH_LIMIT = 50;
    public static final int ROUTE_RENDER_TARGET_POINTS = 2_000;
    public static final long TRACKER_TICK_MILLIS = 1_000;
    public static final double EARTH_RADIUS_METERS = 6_371_000;
    public static final int ODOMETER_DECIMAL_PLACES = 2;

    public static final float DARK_THEME_LUX_THRESHOLD = 30;
    public static final float LIGHT_THEME_LUX_THRESHOLD = 120;
    public static final long LIGHT_THEME_HOLD_MILLIS = 3_000;
    public static final long POCKET_MODE_HOLD_MILLIS = 2_000;

    public static final int HEALTH_CRITICAL_THRESHOLD_PERCENT = 20;
    public static final int HEALTH_GOOD_THRESHOLD_PERCENT = 50;
    public static final String GEMINI_MODEL = "gemini-3.8-flash";
    public static final double GEMINI_TEMPERATURE = 0.2;
    public static final String GEMINI_RESPONSE_MIME_TYPE = "application/json";
    public static final long GEMINI_TIMEOUT_MILLIS = 10_000;
    public static final int GEMINI_MAX_JSON_RETRIES = 1;
    public static final int GEMINI_CHAT_MESSAGE_LIMIT = 10;

    private Constants() {
    }

    public static int serviceIntervalKm(MotorcycleType type, Component component) {
        return switch (component) {
            case ENGINE_OIL -> type == MotorcycleType.SPORT ? 3_000 : 2_500;
            case BRAKE_PADS -> type == MotorcycleType.SPORT ? 12_000 : 15_000;
            case DRIVE -> 20_000;
            case TIRES -> type == MotorcycleType.SPORT ? 20_000 : 25_000;
        };
    }
}
