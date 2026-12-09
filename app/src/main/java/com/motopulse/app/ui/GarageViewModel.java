package com.motopulse.app.ui;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.motopulse.app.data.GarageRepository;
import com.motopulse.app.data.MotoPulseDatabase;
import com.motopulse.app.data.Motorcycle;
import com.motopulse.app.data.ServiceRecord;
import com.motopulse.app.domain.Component;
import com.motopulse.app.domain.MotorcycleType;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class GarageViewModel extends AndroidViewModel {
    private static final ExecutorService DATABASE_WRITES = Executors.newSingleThreadExecutor();
    private final GarageRepository repository;
    private final LiveData<Motorcycle> motorcycle;
    private final LiveData<List<ServiceRecord>> history;
    private final MutableLiveData<SaveState> saveState = new MutableLiveData<>(SaveState.IDLE);

    public GarageViewModel(@NonNull Application application) {
        super(application);
        repository = new GarageRepository(MotoPulseDatabase.getInstance(application));
        motorcycle = repository.observeMotorcycle();
        history = repository.observeServiceRecords();
    }

    public LiveData<Motorcycle> motorcycle() {
        return motorcycle;
    }

    public LiveData<List<ServiceRecord>> history() {
        return history;
    }

    public LiveData<SaveState> saveState() {
        return saveState;
    }

    public void saveMotorcycle(String name, MotorcycleType type, double odometerKm) {
        submit(() -> {
            repository.saveMotorcycle(name, type, odometerKm);
            return SaveState.SAVED;
        });
    }

    public void recordService(EnumSet<Component> components, LocalDate date) {
        EnumSet<Component> selection = components.clone();
        submit(() -> switch (repository.recordService(selection, date)) {
            case SAVED -> SaveState.SAVED;
            case BEFORE_LAST_SERVICE -> SaveState.BEFORE_LAST_SERVICE;
            case INVALID -> SaveState.FAILED;
        });
    }

    private void submit(java.util.function.Supplier<SaveState> operation) {
        if (saveState.getValue() == SaveState.SAVING || saveState.getValue() == SaveState.SAVED) {
            return;
        }
        saveState.setValue(SaveState.SAVING);
        DATABASE_WRITES.execute(() -> {
            try {
                saveState.postValue(operation.get());
            } catch (RuntimeException exception) {
                Log.e("GarageViewModel", "Could not save Garage data", exception);
                saveState.postValue(SaveState.FAILED);
            }
        });
    }

    public enum SaveState {
        IDLE,
        SAVING,
        SAVED,
        BEFORE_LAST_SERVICE,
        FAILED
    }
}
