package com.motopulse.app.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.motopulse.app.domain.TripStatus;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "trips")
public final class Trip {
    @PrimaryKey(autoGenerate = true)
    public final long id;
    public final long startTime;
    @Nullable public final Long endTime;
    public final double distanceKm;
    public final long durationSec;
    public final double avgSpeedKmh;
    public final double maxSpeedKmh;
    @NonNull public final TripStatus status;

    public Trip(long id, long startTime, @Nullable Long endTime, double distanceKm,
            long durationSec, double avgSpeedKmh, double maxSpeedKmh, @NonNull TripStatus status) {
        this.id = id;
        this.startTime = startTime;
        this.endTime = endTime;
        this.distanceKm = distanceKm;
        this.durationSec = durationSec;
        this.avgSpeedKmh = avgSpeedKmh;
        this.maxSpeedKmh = maxSpeedKmh;
        this.status = status;
    }
}
