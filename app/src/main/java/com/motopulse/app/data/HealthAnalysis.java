package com.motopulse.app.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

@Entity(tableName = "health_analyses", foreignKeys = @ForeignKey(entity = Trip.class,
        parentColumns = "id", childColumns = "tripId", onDelete = ForeignKey.CASCADE))
public final class HealthAnalysis {
    @PrimaryKey public final long tripId;
    @NonNull public final String summary;
    public final boolean fallback;

    public HealthAnalysis(long tripId, @NonNull String summary, boolean fallback) {
        this.tripId = tripId;
        this.summary = summary;
        this.fallback = fallback;
    }
}
