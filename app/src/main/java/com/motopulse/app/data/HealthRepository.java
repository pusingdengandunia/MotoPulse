package com.motopulse.app.data;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.motopulse.app.R;
import com.motopulse.app.domain.Component;
import com.motopulse.app.domain.HealthEstimate;
import com.motopulse.app.domain.HealthInput;
import com.motopulse.app.domain.HealthJson;
import com.motopulse.app.domain.ServiceDistance;
import com.motopulse.app.domain.TripStatus;
import com.motopulse.app.util.Constants;

import java.io.IOException;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class HealthRepository {
    private static final String CHANNEL_ID = "service_reminders";
    private static final String NOTIFICATION_TAG = "service";
    private static HealthRepository instance;

    private final Context context;
    private final MotoPulseDatabase database;
    private final ComponentStateDao states;
    private final EstimateSource client;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Map<Long, MutableLiveData<Boolean>> running = new HashMap<>();
    private final Set<Long> pending = new HashSet<>();

    HealthRepository(Context context, MotoPulseDatabase database, EstimateSource client) {
        this.context = context;
        this.database = database;
        this.client = client;
        states = database.componentStateDao();
    }

    public static synchronized HealthRepository getInstance(Context context) {
        if (instance == null) {
            Context application = context.getApplicationContext();
            instance = new HealthRepository(application, MotoPulseDatabase.getInstance(application),
                    new GeminiHealthClient()::estimate);
        }
        return instance;
    }

    public LiveData<HealthAnalysis> observeAnalysis(long id) {
        return states.observeAnalysis(id);
    }

    public LiveData<HealthAnalysis> observeLatestAnalysis() {
        return states.observeLatestAnalysis();
    }

    public LiveData<List<ComponentState>> observeComponents() {
        return states.observeAll();
    }

    public synchronized LiveData<Boolean> running(long tripId) {
        return progress(tripId);
    }

    private MutableLiveData<Boolean> progress(long tripId) {
        return running.computeIfAbsent(tripId, id -> new MutableLiveData<>(false));
    }

    public void analyzeFinishedTrip(long tripId) {
        try {
            enqueue(tripId, false, loadInput(tripId));
        } catch (RuntimeException exception) {
            Log.e("MotoPulse", "event=health_input_error", exception);
        }
    }

    public void analyze(long tripId, boolean retry) {
        enqueue(tripId, retry, null);
    }

    private synchronized void enqueue(long tripId, boolean retry, HealthInput snapshot) {
        MutableLiveData<Boolean> progress = progress(tripId);
        if (!pending.add(tripId)) {
            return;
        }
        progress.postValue(true);
        executor.execute(() -> {
            try {
                analyzeTrip(tripId, retry, snapshot);
            } catch (RuntimeException exception) {
                Log.e("MotoPulse", "event=health_storage_error", exception);
            } finally {
                synchronized (HealthRepository.this) {
                    pending.remove(tripId);
                    progress.postValue(false);
                }
            }
        });
    }

    void analyzeTrip(long id, boolean retry, HealthInput snapshot) {
        if (!retry && states.loadAnalysis(id) != null) {
            return;
        }
        HealthInput input = snapshot == null ? loadInput(id) : snapshot;
        if (input == null) {
            return;
        }
        HealthJson.Result result;
        boolean fallback;
        try {
            result = client.estimate(input);
            fallback = false;
        } catch (IOException exception) {
            Map<Component, HealthEstimate> estimates = new EnumMap<>(Component.class);
            for (var entry : input.components().entrySet()) {
                var usage = entry.getValue();
                estimates.put(entry.getKey(), HealthEstimate.local(usage.distanceKm(), usage.intervalKm()));
            }
            result = new HealthJson.Result(estimates, "");
            fallback = true;
        }
        save(id, input, result, fallback);
    }

    private HealthInput loadInput(long id) {
        return database.runInTransaction(() -> {
            Trip trip = database.tripDao().loadTrip(id);
            Motorcycle motorcycle = database.garageDao().loadMotorcycle(Motorcycle.ACTIVE_ID);
            return trip == null || trip.status != TripStatus.FINISHED || motorcycle == null
                    ? null : input(trip, motorcycle);
        });
    }

    private HealthInput input(Trip trip, Motorcycle motorcycle) {
        Map<Component, HealthInput.Usage> components = new EnumMap<>(Component.class);
        for (Component component : Component.values()) {
            ServiceRecord service = database.garageDao().latestService(component);
            double distance = ServiceDistance.sinceService(motorcycle.currentOdometerKm,
                    motorcycle.baseOdometerKm, service == null ? null : service.odometerKm);
            components.put(component, new HealthInput.Usage(distance,
                    Constants.serviceIntervalKm(motorcycle.type, component), service == null ? 0 : service.id));
        }
        return new HealthInput(motorcycle.name, motorcycle.type, motorcycle.currentOdometerKm,
                trip.distanceKm, trip.durationSec, trip.avgSpeedKmh, trip.maxSpeedKmh, components);
    }

    private void save(long id, HealthInput input, HealthJson.Result result, boolean fallback) {
        database.runInTransaction(() -> {
            Trip trip = database.tripDao().loadTrip(id);
            Motorcycle current = database.garageDao().loadMotorcycle(Motorcycle.ACTIVE_ID);
            if (trip == null || current == null) {
                return;
            }
            states.upsertAnalysis(new HealthAnalysis(id, result.summary(), fallback));
            if (id != database.tripDao().latestFinishedId() || current.type != input.type()
                    || Double.compare(current.currentOdometerKm, input.odometerKm()) != 0) {
                return;
            }
            for (var entry : result.components().entrySet()) {
                Component component = entry.getKey();
                HealthInput.Usage usage = input.components().get(component);
                ServiceRecord service = database.garageDao().latestService(component);
                if (usage.serviceId() != (service == null ? 0 : service.id)) {
                    continue;
                }
                HealthEstimate estimate = entry.getValue();
                ComponentState previous = states.load(component);
                long notified = previous == null ? -1 : previous.notifiedServiceId;
                states.upsert(new ComponentState(component, usage.distanceKm(), estimate.percent(),
                        estimate.remainingKm(), estimate.advice(), System.currentTimeMillis(), notified));
            }
        });
        for (Component component : result.components().keySet()) {
            database.runInTransaction(() -> {
                if (id == database.tripDao().latestFinishedId()) {
                    notifyIfNeeded(component, input);
                }
            });
        }
    }

    @FunctionalInterface
    interface EstimateSource {
        HealthJson.Result estimate(HealthInput input) throws IOException;
    }

    private void notifyIfNeeded(Component component, HealthInput input) {
        ComponentState state = states.load(component);
        if (state == null || state.healthPercent >= Constants.HEALTH_CRITICAL_THRESHOLD_PERCENT) {
            return;
        }
        ServiceRecord service = database.garageDao().latestService(component);
        long serviceId = service == null ? 0 : service.id;
        if (state.notifiedServiceId == serviceId || serviceId != input.components().get(component).serviceId()) {
            return;
        }
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null || !manager.areNotificationsEnabled()
                || (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)) {
            return;
        }
        manager.createNotificationChannel(new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.health_service_channel), NotificationManager.IMPORTANCE_DEFAULT));
        NotificationChannel channel = manager.getNotificationChannel(CHANNEL_ID);
        if (channel == null || channel.getImportance() == NotificationManager.IMPORTANCE_NONE) {
            return;
        }
        try {
            manager.notify(NOTIFICATION_TAG, component.ordinal(), new NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_service)
                    .setContentTitle(context.getString(R.string.health_service_now))
                    .setContentText(context.getString(R.string.health_notification_body, input.name(component)))
                    .setOnlyAlertOnce(true)
                    .setAutoCancel(true)
                    .build());
            states.markNotified(component, serviceId);
        } catch (SecurityException exception) {
            Log.w("MotoPulse", "event=health_notification_permission_revoked");
        }
    }
}
