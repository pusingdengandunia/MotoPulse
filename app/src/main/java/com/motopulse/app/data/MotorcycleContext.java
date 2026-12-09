package com.motopulse.app.data;

import com.motopulse.app.domain.Component;
import com.motopulse.app.domain.HealthInput;
import com.motopulse.app.domain.ServiceDistance;
import com.motopulse.app.util.Constants;
import java.util.EnumMap;
import java.util.Map;

final class MotorcycleContext {
    private MotorcycleContext() {}

    static HealthInput input(MotoPulseDatabase database, Trip trip, Motorcycle motorcycle) {
        Map<Component, HealthInput.Usage> components = new EnumMap<>(Component.class);
        for (Component component : Component.values()) {
            ServiceRecord service = database.garageDao().latestService(component);
            double distance = ServiceDistance.sinceService(motorcycle.currentOdometerKm,
                    motorcycle.baseOdometerKm, service == null ? null : service.odometerKm);
            components.put(component, new HealthInput.Usage(distance,
                    Constants.serviceIntervalKm(motorcycle.type, component), service == null ? 0 : service.id));
        }
        return new HealthInput(motorcycle.name, motorcycle.type, motorcycle.currentOdometerKm,
                trip == null ? 0 : trip.distanceKm, trip == null ? 0 : trip.durationSec,
                trip == null ? 0 : trip.avgSpeedKmh, trip == null ? 0 : trip.maxSpeedKmh, components);
    }
}
