package com.motopulse.app.ui;

import android.content.Context;

import com.motopulse.app.R;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class TripText {
    private static final Locale INDONESIAN = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", INDONESIAN);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", INDONESIAN);

    private TripText() { }

    static LocalDate date(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate();
    }

    static String heading(Context context, LocalDate date) {
        LocalDate today = LocalDate.now();
        if (date.equals(today)) {
            return context.getString(R.string.trip_today);
        }
        if (date.equals(today.minusDays(1))) {
            return context.getString(R.string.trip_yesterday);
        }
        return DATE.format(date);
    }

    static String time(long millis) {
        return TIME.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()));
    }

    static String duration(long seconds) {
        long hours = seconds / 3600;
        return hours > 0
                ? String.format(INDONESIAN, "%02d:%02d:%02d", hours, seconds / 60 % 60, seconds % 60)
                : String.format(INDONESIAN, "%02d:%02d", seconds / 60, seconds % 60);
    }

    static String distance(Context context, double km) {
        return context.getString(R.string.km_format, GarageText.kilometers(km, true));
    }

    static String speed(Context context, double kmh) {
        return context.getString(R.string.trip_kmh, GarageText.kilometers(Math.round(kmh), true));
    }
}
