package com.motopulse.app.data;

import android.content.Context;

import androidx.room.AutoMigration;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(
        entities = {Motorcycle.class, ServiceRecord.class, Trip.class, TrackPoint.class, ComponentState.class},
        version = 2,
        autoMigrations = @AutoMigration(from = 1, to = 2)
)
public abstract class MotoPulseDatabase extends RoomDatabase {
    private static MotoPulseDatabase instance;

    public static synchronized MotoPulseDatabase getInstance(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(context.getApplicationContext(),
                    MotoPulseDatabase.class, "motopulse.db").build();
        }
        return instance;
    }

    public abstract GarageDao garageDao();
    public abstract TripDao tripDao();
    public abstract ComponentStateDao componentStateDao();
}
