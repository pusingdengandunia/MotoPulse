package com.motopulse.app.data;

import androidx.lifecycle.LiveData;

import com.motopulse.app.domain.Component;
import com.motopulse.app.domain.MotorcycleType;
import com.motopulse.app.domain.ServiceDistance;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.Set;

public final class GarageRepository {
    private final MotoPulseDatabase database;
    private final GarageDao dao;

    public GarageRepository(MotoPulseDatabase database) {
        this.database = database;
        dao = database.garageDao();
    }

    public LiveData<Motorcycle> observeMotorcycle() {
        return dao.observeMotorcycle(Motorcycle.ACTIVE_ID);
    }

    public LiveData<List<ServiceRecord>> observeServiceRecords() {
        return dao.observeServiceRecords();
    }

    public void saveMotorcycle(String name, MotorcycleType type, double odometerKm) {
        database.runInTransaction(() -> {
            Motorcycle current = dao.loadMotorcycle(Motorcycle.ACTIVE_ID);
            double baseOdometerKm = current == null ? odometerKm : current.baseOdometerKm;
            dao.upsertMotorcycle(new Motorcycle(Motorcycle.ACTIVE_ID, name, type,
                    baseOdometerKm, odometerKm));
        });
    }

    public ServiceResult recordService(Set<Component> components, LocalDate date) {
        return database.runInTransaction(() -> {
            Motorcycle motorcycle = dao.loadMotorcycle(Motorcycle.ACTIVE_ID);
            if (motorcycle == null || components.isEmpty() || date.isAfter(LocalDate.now())) {
                return ServiceResult.INVALID;
            }
            long day = date.toEpochDay();
            List<ServiceRecord> records = new ArrayList<>(components.size());
            for (Component component : components) {
                ServiceRecord latest = dao.latestService(component);
                if (latest != null && latest.date > day) {
                    return ServiceResult.BEFORE_LAST_SERVICE;
                }
                records.add(new ServiceRecord(0, day, component, motorcycle.currentOdometerKm));
            }
            dao.insertServiceRecords(records);
            for (Component component : components) {
                database.componentStateDao().clear(component);
            }
            return ServiceResult.SAVED;
        });
    }

    public OptionalDouble distanceSinceService(Component component) {
        return database.runInTransaction(() -> {
            Motorcycle motorcycle = dao.loadMotorcycle(Motorcycle.ACTIVE_ID);
            if (motorcycle == null) {
                return OptionalDouble.empty();
            }
            ServiceRecord lastService = dao.latestService(component);
            Double serviceOdometerKm = lastService == null ? null : lastService.odometerKm;
            return OptionalDouble.of(ServiceDistance.sinceService(motorcycle.currentOdometerKm,
                    motorcycle.baseOdometerKm, serviceOdometerKm));
        });
    }

    public enum ServiceResult {
        SAVED,
        INVALID,
        BEFORE_LAST_SERVICE
    }
}
