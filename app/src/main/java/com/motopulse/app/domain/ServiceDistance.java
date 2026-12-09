package com.motopulse.app.domain;

public final class ServiceDistance {
    private ServiceDistance() {
    }

    public static double sinceService(double currentOdometerKm, double baseOdometerKm,
            Double lastServiceOdometerKm) {
        double referenceKm = lastServiceOdometerKm == null
                ? baseOdometerKm : lastServiceOdometerKm;
        return Math.max(0, currentOdometerKm - referenceKm);
    }
}
