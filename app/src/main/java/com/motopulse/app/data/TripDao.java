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

    @Query("SELECT * FROM trips WHERE status = 'FINISHED' ORDER BY startTime DESC, id DESC")
    LiveData<List<Trip>> observeTrips();

    @Query("SELECT * FROM trips WHERE status = 'FINISHED' ORDER BY startTime DESC, id DESC LIMIT 1")
    LiveData<Trip> observeLatestFinished();

    @Query("SELECT * FROM trips WHERE status = 'FINISHED' ORDER BY startTime DESC, id DESC LIMIT 1")
    Trip loadLatestFinished();

    @Query("SELECT * FROM trips WHERE id = :id")
    Trip loadTrip(long id);

    @Query("SELECT COALESCE(MAX(id), 0) FROM trips WHERE status = 'FINISHED'")
    long latestFinishedId();

    @Query("SELECT * FROM trips WHERE status IN ('ACTIVE', 'PAUSED') ORDER BY id DESC LIMIT 1")
    Trip loadUnfinished();

    @Query("SELECT * FROM trips WHERE status IN ('ACTIVE', 'PAUSED') ORDER BY id DESC LIMIT 1")
    LiveData<Trip> observeUnfinished();

    @Query("SELECT * FROM track_points WHERE tripId = :tripId ORDER BY timestamp, id")
    List<TrackPoint> loadTrackPoints(long tripId);

    @Query("SELECT track_points.* FROM track_points JOIN trips ON trips.id = track_points.tripId "
            + "WHERE trips.status = 'FINISHED' ORDER BY track_points.timestamp, track_points.id")
    LiveData<List<TrackPoint>> observeFinishedTrackPoints();

    @Query("DELETE FROM trips WHERE id = :id AND status = 'FINISHED'")
    int deleteFinished(long id);

    @Upsert
    void upsertTrackPoints(List<TrackPoint> points);

    @Query("SELECT * FROM track_points WHERE tripId = :tripId ORDER BY timestamp, id")
    LiveData<List<TrackPoint>> observeTrackPoints(long tripId);
}
