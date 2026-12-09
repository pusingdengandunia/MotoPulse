package com.motopulse.app.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.motopulse.app.domain.Component;

@Entity(tableName = "service_records", indices = @Index({"component", "date"}))
public final class ServiceRecord {
    @PrimaryKey(autoGenerate = true)
    public final long id;
    // LocalDate epoch day, so the entered calendar date survives timezone changes.
    public final long date;
    @NonNull public final Component component;
    public final double odometerKm;

    public ServiceRecord(long id, long date, @NonNull Component component, double odometerKm) {
        this.id = id;
        this.date = date;
        this.component = component;
        this.odometerKm = odometerKm;
    }
}
