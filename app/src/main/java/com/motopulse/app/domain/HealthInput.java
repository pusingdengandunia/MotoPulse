package com.motopulse.app.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

public record HealthInput(String model, MotorcycleType type, double odometerKm, double tripKm,
        long durationSec, double averageKmh, double maxKmh, Map<Component, Usage> components) {
    public record Usage(double distanceKm, int intervalKm, long serviceId) {}

    public String prompt() {
        return context(true);
    }

    public String context(boolean hasTrip) {
        String typeName = switch (type) {
            case AUTOMATIC -> "matic";
            case UNDERBONE -> "bebek";
            case SPORT -> "sport";
        };
        StringBuilder text = new StringBuilder("Motor: ").append(model.replaceAll("[\\r\\n]", " "))
                .append(" (").append(typeName).append(")\nOdometer: ").append(number(odometerKm))
                .append(" km");
        if (hasTrip) {
            text.append("\nTrip ini: ").append(number(tripKm)).append(" km, durasi ")
                .append(number(durationSec / 60d)).append(" menit, rata-rata ")
                .append(number(averageKmh)).append(" km/jam, maks ").append(number(maxKmh)).append(" km/jam");
        } else {
            text.append("\nBelum ada trip selesai.");
        }
        for (Component component : Component.values()) {
            Usage usage = components.get(component);
            text.append('\n').append(name(component)).append(": ").append(number(usage.distanceKm()))
                    .append(" km sejak servis, interval ").append(usage.intervalKm()).append(" km");
        }
        return text.toString();
    }

    public String name(Component component) {
        return switch (component) {
            case ENGINE_OIL -> "Oli Mesin";
            case BRAKE_PADS -> "Kampas Rem";
            case DRIVE -> type == MotorcycleType.AUTOMATIC ? "V-Belt" : "Rantai";
            case TIRES -> "Ban";
        };
    }

    private static String number(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
