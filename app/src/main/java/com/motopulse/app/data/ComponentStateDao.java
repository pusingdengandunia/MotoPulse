package com.motopulse.app.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;

import java.util.List;

@Dao
public interface ComponentStateDao {
    @Upsert
    void upsert(ComponentState state);

    @Query("SELECT * FROM component_states ORDER BY component")
    LiveData<List<ComponentState>> observeAll();
}
