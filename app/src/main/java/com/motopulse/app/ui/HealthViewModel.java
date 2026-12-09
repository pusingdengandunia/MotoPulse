package com.motopulse.app.ui;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.motopulse.app.data.ComponentState;
import com.motopulse.app.data.GarageRepository;
import com.motopulse.app.data.HealthAnalysis;
import com.motopulse.app.data.HealthRepository;
import com.motopulse.app.data.Motorcycle;
import com.motopulse.app.data.MotoPulseDatabase;
import com.motopulse.app.data.ServiceRecord;

import java.util.List;

public final class HealthViewModel extends AndroidViewModel {
    private final HealthRepository repository;
    private final GarageRepository garage;

    public HealthViewModel(@NonNull Application application) {
        super(application);
        repository = HealthRepository.getInstance(application);
        garage = new GarageRepository(MotoPulseDatabase.getInstance(application));
    }

    LiveData<HealthAnalysis> analysis(long id) { return repository.observeAnalysis(id); }
    LiveData<HealthAnalysis> latest() { return repository.observeLatestAnalysis(); }
    LiveData<Boolean> running(long id) { return repository.running(id); }
    LiveData<Motorcycle> motorcycle() { return garage.observeMotorcycle(); }
    LiveData<List<ServiceRecord>> history() { return garage.observeServiceRecords(); }
    LiveData<List<ComponentState>> components() { return repository.observeComponents(); }
    void analyze(long id, boolean retry) { repository.analyze(id, retry); }
}
