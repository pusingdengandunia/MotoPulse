package com.motopulse.app.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;

import java.util.List;

@Dao
public interface TripDao {
    @Upsert
    long upsertTrip(Trip trip);

    @Query("SELECT * FROM trips WHERE id = :id")
    LiveData<Trip> observeTrip(long id);

    @Query("SELECT * FROM trips ORDER BY startTime DESC, id DESC")
    LiveData<List<Trip>> observeTrips();

    @Upsert
    void upsertTrackPoints(List<TrackPoint> points);

    @Query("SELECT * FROM track_points WHERE tripId = :tripId ORDER BY timestamp, id")
    LiveData<List<TrackPoint>> observeTrackPoints(long tripId);
}
