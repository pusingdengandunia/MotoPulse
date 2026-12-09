package com.motopulse.app.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import com.motopulse.app.domain.MotorcycleType;

@Entity(tableName = "motorcycles")
public final class Motorcycle {
    public static final int ACTIVE_ID = 1;

    @PrimaryKey
    public final int id;
    @NonNull public final String name;
    @NonNull public final MotorcycleType type;
    public final double baseOdometerKm;
    public final double currentOdometerKm;

    public Motorcycle(int id, @NonNull String name, @NonNull MotorcycleType type,
            double baseOdometerKm, double currentOdometerKm) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.baseOdometerKm = baseOdometerKm;
        this.currentOdometerKm = currentOdometerKm;
    }
}
