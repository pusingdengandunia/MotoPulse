package com.motopulse.app.data;

import com.motopulse.app.domain.TripDistance;
import com.motopulse.app.domain.TripStatus;

import java.util.List;

public final class TripRepository {
    private final MotoPulseDatabase database;
    private final TripDao trips;

    public TripRepository(MotoPulseDatabase database) {
        this.database = database;
        trips = database.tripDao();
    }

    public Trip start(long wallTime) {
        return database.runInTransaction(() -> {
            if (trips.loadUnfinished() != null
                    || database.garageDao().loadMotorcycle(Motorcycle.ACTIVE_ID) == null) {
                return null;
            }
            Trip initial = new Trip(0, wallTime, null, 0, 0, 0, 0, TripStatus.ACTIVE);
            long id = trips.upsertTrip(initial);
            return trips.loadTrip(id);
        });
    }

    public Trip recover(long id) {
        Trip trip = trips.loadTrip(id);
        return trip != null && trip.status != TripStatus.FINISHED ? trip : null;
    }

    public List<TrackPoint> loadPoints(long id) {
        return trips.loadTrackPoints(id);
    }

    public void checkpoint(Trip trip, List<TrackPoint> pending) {
        database.runInTransaction(() -> {
            trips.upsertTrackPoints(pending);
            trips.upsertTrip(trip);
        });
    }

    public Double finish(Trip trip, List<TrackPoint> pending) {
        return database.runInTransaction(() -> {
            if (recover(trip.id) == null) {
                return null;
            }
            double roundedDistance = TripDistance.roundKilometers(trip.distanceKm);
            Trip finished = new Trip(trip.id, trip.startTime, trip.endTime, roundedDistance,
                    trip.durationSec, trip.avgSpeedKmh, trip.maxSpeedKmh, TripStatus.FINISHED);
            trips.upsertTrackPoints(pending);
            trips.upsertTrip(finished);
            if (database.garageDao().addTripDistance(Motorcycle.ACTIVE_ID, roundedDistance) != 1) {
                throw new IllegalStateException("The motorcycle for this trip is missing");
            }
            return database.garageDao().loadMotorcycle(Motorcycle.ACTIVE_ID).currentOdometerKm;
        });
    }
}
