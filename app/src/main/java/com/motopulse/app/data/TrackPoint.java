package com.motopulse.app.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "track_points",
        foreignKeys = @ForeignKey(entity = Trip.class, parentColumns = "id",
                childColumns = "tripId", onDelete = ForeignKey.CASCADE),
        indices = @Index({"tripId", "timestamp"}))
public final class TrackPoint {
    @PrimaryKey(autoGenerate = true)
    public final long id;
    public final long tripId;
    public final double lat;
    public final double lng;
    public final float accuracy;
    public final float speed;
    public final float bearing;
    public final long timestamp;
    @ColumnInfo(defaultValue = "0")
    public final int segment;

    public TrackPoint(long id, long tripId, double lat, double lng,
            float accuracy, float speed, float bearing, long timestamp, int segment) {
        this.id = id;
        this.tripId = tripId;
        this.lat = lat;
        this.lng = lng;
        this.accuracy = accuracy;
        this.speed = speed;
        this.bearing = bearing;
        this.timestamp = timestamp;
        this.segment = segment;
    }
}
