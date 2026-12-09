package com.motopulse.app.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;

import com.motopulse.app.domain.Component;

import java.util.List;

@Dao
public interface ComponentStateDao {
    @Upsert
    void upsert(ComponentState state);

    @Upsert
    void upsertAnalysis(HealthAnalysis analysis);

    @Query("SELECT * FROM health_analyses WHERE tripId = :id")
    HealthAnalysis loadAnalysis(long id);

    @Query("SELECT * FROM health_analyses WHERE tripId = :id")
    LiveData<HealthAnalysis> observeAnalysis(long id);

    @Query("SELECT * FROM health_analyses ORDER BY tripId DESC LIMIT 1")
    LiveData<HealthAnalysis> observeLatestAnalysis();

    @Query("SELECT * FROM component_states WHERE component = :component")
    ComponentState load(Component component);

    @Query("DELETE FROM component_states WHERE component = :component")
    void clear(Component component);

    @Query("UPDATE component_states SET notifiedServiceId = :serviceId WHERE component = :component")
    void markNotified(Component component, long serviceId);

    @Query("SELECT * FROM component_states ORDER BY component")
    LiveData<List<ComponentState>> observeAll();
}
