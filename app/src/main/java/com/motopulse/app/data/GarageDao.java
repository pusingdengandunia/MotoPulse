package com.motopulse.app.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Upsert;

import com.motopulse.app.domain.Component;

import java.util.List;

@Dao
public interface GarageDao {
    @Query("SELECT * FROM motorcycles WHERE id = :id")
    LiveData<Motorcycle> observeMotorcycle(int id);

    @Query("SELECT * FROM motorcycles WHERE id = :id")
    Motorcycle loadMotorcycle(int id);

    @Query("UPDATE motorcycles SET currentOdometerKm = currentOdometerKm + :distanceKm WHERE id = :id")
    int addTripDistance(int id, double distanceKm);

    @Upsert
    void upsertMotorcycle(Motorcycle motorcycle);

    @Query("SELECT * FROM service_records ORDER BY date DESC, id DESC")
    LiveData<List<ServiceRecord>> observeServiceRecords();

    @Query("SELECT * FROM service_records WHERE component = :component ORDER BY date DESC, id DESC LIMIT 1")
    ServiceRecord latestService(Component component);

    @Insert
    void insertServiceRecords(List<ServiceRecord> records);
}
