package com.motopulse.app.data;

import androidx.annotation.NonNull;
import com.motopulse.app.domain.Component;
import androidx.room.Entity;
import androidx.room.ColumnInfo;
import androidx.room.PrimaryKey;

@Entity(tableName = "component_states")
public final class ComponentState {
    @PrimaryKey
    @NonNull public final Component component;
    public final double kmSinceService;
    public final int healthPercent;
    public final double remainingKm;
    @NonNull public final String advice;
    public final long updatedAt;

    @ColumnInfo(defaultValue = "-1") public final long notifiedServiceId;

    public ComponentState(@NonNull Component component, double kmSinceService, int healthPercent, double remainingKm,
            @NonNull String advice, long updatedAt, long notifiedServiceId) {
        this.component = component;
        this.kmSinceService = kmSinceService;
        this.healthPercent = healthPercent;
        this.remainingKm = remainingKm;
        this.advice = advice;
        this.updatedAt = updatedAt;
        this.notifiedServiceId = notifiedServiceId;
    }
}
