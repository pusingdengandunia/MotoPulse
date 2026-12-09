package com.motopulse.app.domain;

import com.motopulse.app.util.Constants;

public record HealthEstimate(int percent, double remainingKm, String advice) {
    public enum Status {
        GOOD, WARNING, CRITICAL
    }

    public Status status() {
        if (percent < Constants.HEALTH_CRITICAL_THRESHOLD_PERCENT) {
            return Status.CRITICAL;
        }
        return percent > Constants.HEALTH_GOOD_THRESHOLD_PERCENT ? Status.GOOD : Status.WARNING;
    }

    public static HealthEstimate local(double distanceKm, int intervalKm) {
        double percent = Math.max(0, Math.min(100, 100 - distanceKm / intervalKm * 100));
        return new HealthEstimate((int) Math.round(percent), Math.max(0, intervalKm - distanceKm), "");
    }
}
