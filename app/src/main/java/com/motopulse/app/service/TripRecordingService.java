package com.motopulse.app.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;

import com.motopulse.app.R;
import com.motopulse.app.data.MotoPulseDatabase;
import com.motopulse.app.data.TrackPoint;
import com.motopulse.app.data.TrackingLocationSource;
import com.motopulse.app.data.Trip;
import com.motopulse.app.data.TripRepository;
import com.motopulse.app.data.HealthRepository;
import com.motopulse.app.domain.GpsPointFilter;
import com.motopulse.app.domain.TripClock;
import com.motopulse.app.domain.TripDistance;
import com.motopulse.app.domain.TripStatus;
import com.motopulse.app.ui.MainActivity;
import com.motopulse.app.util.Constants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class TripRecordingService extends Service {
    static final String BEGIN = "com.motopulse.app.BEGIN_TRIP";
    public static final String PAUSE = "com.motopulse.app.PAUSE_TRIP";
    public static final String RESUME = "com.motopulse.app.RESUME_TRIP";
    public static final String FINISH = "com.motopulse.app.FINISH_TRIP";
    static final String EXTRA_TRIP = "tripId";
    private static final String CHANNEL = "trip_recording";
    private static final int NOTIFICATION_ID = 410;
    static final String LOG_TAG = "MotoPulse";

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final GpsPointFilter filter = new GpsPointFilter();
    private final List<TrackPoint> route = new ArrayList<>();
    private final List<TrackPoint> pending = new ArrayList<>();
    private List<TrackPoint> visibleRoute = Collections.emptyList();

    private TripRepository repository;
    private TrackingLocationSource source;
    private NotificationManager notifications;
    private boolean foreground;
    private volatile boolean ending;
    private Trip trip;
    private double distanceKm;
    private double maxSpeedKmh;
    private float currentSpeedKmh;
    private TripClock clock;
    private Runnable terminalResult;
    private long activeSince;
    private long lastFlush;
    private long lastLocationElapsed;
    private long lastPointTime;
    private int segment;
    private int sourceGeneration;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            submit(TripRecordingService.this::tickRecording);
            if (!ending) {
                main.postDelayed(this, Constants.TRACKER_TICK_MILLIS);
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        repository = new TripRepository(MotoPulseDatabase.getInstance(this));
        source = new TrackingLocationSource(this);
        notifications = getSystemService(NotificationManager.class);
        notifications.createNotificationChannel(new NotificationChannel(CHANNEL,
                getString(R.string.trip_notification_channel), NotificationManager.IMPORTANCE_LOW));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (ending) {
            return START_NOT_STICKY;
        }
        if (BEGIN.equals(action) && !foreground) {
            try {
                ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(0, false),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
                foreground = true;
                main.postDelayed(tick, Constants.TRACKER_TICK_MILLIS);
            } catch (IllegalStateException | SecurityException exception) {
                Log.w(LOG_TAG, "event=foreground_start_failed", exception);
                terminalResult = TripRuntime::failed;
                ending = true;
                stopSelf(startId);
                return START_NOT_STICKY;
            }
        }
        if (!foreground || action == null) {
            stopSelf(startId);
            return START_NOT_STICKY;
        }
        long id = intent.getLongExtra(EXTRA_TRIP, 0);
        submit(() -> handle(action, id));
        return START_NOT_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        ending = true;
        main.removeCallbacksAndMessages(null);
        source.stop();
        worker.shutdownNow();
        if (terminalResult == null) {
            TripRuntime.publish(null);
        } else {
            terminalResult.run();
        }
        super.onDestroy();
    }

    private void submit(Runnable task) {
        if (!ending && !worker.isShutdown()) {
            worker.execute(() -> {
                if (!ending) {
                    try {
                        task.run();
                    } catch (RuntimeException exception) {
                        Log.e(LOG_TAG, "Recording operation failed", exception);
                        end(TripRuntime::failed);
                    }
                }
            });
        }
    }

    private void handle(String action, long id) {
        if (BEGIN.equals(action)) {
            if (trip == null) {
                begin(id);
            }
            return;
        }
        if (trip == null || trip.id != id) {
            return;
        }
        switch (action) {
            case PAUSE -> {
                if (trip.status == TripStatus.ACTIVE) {
                    pause();
                }
            }
            case RESUME -> {
                if (trip.status == TripStatus.PAUSED) {
                    resume();
                }
            }
            case FINISH -> finish();
            default -> { }
        }
    }

    private void begin(long recoveryId) {
        trip = recoveryId == 0 ? repository.start(System.currentTimeMillis()) : repository.recover(recoveryId);
        if (trip == null) {
            end(TripRuntime::failed);
            return;
        }
        distanceKm = trip.distanceKm;
        maxSpeedKmh = trip.maxSpeedKmh;
        if (recoveryId != 0) {
            route.addAll(repository.loadPoints(trip.id));
            if (!route.isEmpty()) {
                TrackPoint last = route.get(route.size() - 1);
                segment = last.segment + 1;
                lastPointTime = last.timestamp;
            }
            refreshRoute();
        }
        activeSince = SystemClock.elapsedRealtime();
        lastFlush = activeSince;
        clock = new TripClock(trip.durationSec, trip.status, activeSince);
        Log.i(LOG_TAG, "event=" + (recoveryId == 0 ? "start" : "recovery")
                + " tripId=" + trip.id + " status=" + trip.status + " points=" + route.size());
        // Preserve the recovered pause state until the rider explicitly taps Lanjut.
        if (trip.status == TripStatus.ACTIVE) {
            startSource();
        }
        publish();
        updateNotification();
    }

    private void startSource() {
        int generation = ++sourceGeneration;
        main.post(() -> {
            if (!ending) {
                source.start(location -> submit(() -> {
                    if (generation == sourceGeneration && trip.status == TripStatus.ACTIVE) {
                        onLocation(location);
                    } else {
                        logDroppedPoint("inactive_segment");
                    }
                }), () -> submit(() -> {
                    if (generation == sourceGeneration && trip.status == TripStatus.ACTIVE) {
                        pause();
                        main.post(() -> TripRuntime.reportFailure());
                    }
                }));
            }
        });
    }

    private void onLocation(Location location) {
        long elapsed = TimeUnit.NANOSECONDS.toMillis(location.getElapsedRealtimeNanos());
        long now = SystemClock.elapsedRealtime();
        if (elapsed < activeSince || elapsed <= lastLocationElapsed
                || now - elapsed >= Constants.GPS_FIX_MAX_AGE_MILLIS) {
            logDroppedPoint(elapsed < activeSince ? "before_segment"
                    : elapsed <= lastLocationElapsed ? "out_of_order" : "stale");
            return;
        }
        if (!location.hasAccuracy() || !Float.isFinite(location.getAccuracy())
                || location.getAccuracy() < 0 || location.getAccuracy() > Constants.GPS_MAX_ACCURACY_METERS) {
            logDroppedPoint("accuracy");
            return;
        }
        lastLocationElapsed = elapsed;
        Float speed = location.hasSpeed() ? location.getSpeed() : null;
        GpsPointFilter.Accepted result = filter.accept(new GpsPointFilter.Fix(location.getLatitude(),
                location.getLongitude(), location.getAccuracy(), speed, elapsed), this::logDroppedPoint);
        currentSpeedKmh = speed == null || !Float.isFinite(speed)
                ? 0 : Math.max(0f, speed * Constants.METERS_PER_SECOND_TO_KMH);
        if (result != null) {
            currentSpeedKmh = result.speedMetersPerSecond() * Constants.METERS_PER_SECOND_TO_KMH;
            maxSpeedKmh = Math.max(maxSpeedKmh, currentSpeedKmh);
            distanceKm += result.meters() / 1000;
            long timestamp = Math.max(location.getTime(), lastPointTime + 1);
            lastPointTime = timestamp;
            TrackPoint point = new TrackPoint(0, trip.id, location.getLatitude(), location.getLongitude(),
                    location.getAccuracy(), result.speedMetersPerSecond(),
                    location.hasBearing() ? location.getBearing() : 0f, timestamp, segment);
            route.add(point);
            pending.add(point);
            refreshRoute();
        }
        checkpointIfDue(now);
        publish();
    }

    private void logDroppedPoint(String reason) {
        Log.d(LOG_TAG, "event=gps_drop tripId=" + trip.id + " reason=" + reason);
    }

    private void tickRecording() {
        if (trip != null && trip.status == TripStatus.ACTIVE) {
            long now = SystemClock.elapsedRealtime();
            if (now - lastLocationElapsed >= Constants.GPS_FIX_MAX_AGE_MILLIS) {
                currentSpeedKmh = 0;
            }
            checkpointIfDue(now);
            publish();
        }
    }

    private void checkpointIfDue(long now) {
        if (pending.size() >= Constants.TRACK_POINT_FLUSH_LIMIT
                || now - lastFlush >= Constants.TRACK_POINT_FLUSH_INTERVAL_MILLIS) {
            checkpoint();
        }
    }

    private void pause() {
        clock.pause(SystemClock.elapsedRealtime());
        currentSpeedKmh = 0;
        trip = snapshot(TripStatus.PAUSED, null);
        Log.i(LOG_TAG, "event=pause tripId=" + trip.id);
        sourceGeneration++;
        main.post(source::stop);
        checkpoint();
        publish();
        updateNotification();
    }

    private void resume() {
        activeSince = SystemClock.elapsedRealtime();
        clock.resume(activeSince);
        filter.reset();
        segment++;
        Log.i(LOG_TAG, "event=resume tripId=" + trip.id);
        trip = snapshot(TripStatus.ACTIVE, null);
        checkpoint();
        startSource();
        publish();
        updateNotification();
    }

    private void checkpoint() {
        repository.checkpoint(snapshot(trip.status, null), pending);
        Log.i(LOG_TAG, "event=checkpoint tripId=" + trip.id + " points=" + pending.size());
        pending.clear();
        lastFlush = SystemClock.elapsedRealtime();
    }

    private void finish() {
        Trip finalTrip = snapshot(TripStatus.FINISHED, System.currentTimeMillis());
        Double odometer = repository.finish(finalTrip, pending);
        if (odometer == null) {
            end(TripRuntime::failed);
        } else {
            HealthRepository.getInstance(this).analyzeFinishedTrip(finalTrip.id);
            Log.i(LOG_TAG, "event=finish tripId=" + finalTrip.id);
            end(() -> TripRuntime.completed(finalTrip.id, odometer));
        }
    }

    private Trip snapshot(TripStatus status, Long endTime) {
        long duration = clock.elapsedSeconds(SystemClock.elapsedRealtime());
        return new Trip(trip.id, trip.startTime, endTime, distanceKm, duration,
                TripDistance.averageSpeedKmh(distanceKm, duration), maxSpeedKmh, status);
    }

    private void refreshRoute() {
        visibleRoute = Collections.unmodifiableList(new ArrayList<>(route));
    }

    private void publish() {
        TripRuntime.State state = new TripRuntime.State(snapshot(trip.status, null), visibleRoute, currentSpeedKmh);
        main.post(() -> {
            if (!ending) {
                TripRuntime.publish(state);
            }
        });
    }

    private void updateNotification() {
        long id = trip.id;
        boolean paused = trip.status == TripStatus.PAUSED;
        main.post(() -> {
            if (!ending && notifications.areNotificationsEnabled()) {
                try {
                    notifications.notify(NOTIFICATION_ID, notification(id, paused));
                } catch (SecurityException exception) {
                    Log.w(LOG_TAG, "event=notification_update_denied", exception);
                }
            }
        });
    }

    private Notification notification(long tripId, boolean paused) {
        Intent open = new Intent(this, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent content = PendingIntent.getActivity(this, NOTIFICATION_ID, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_tracking)
                .setContentTitle(getString(R.string.trip_notification_title))
                .setContentText(paused ? getString(R.string.trip_paused) : null)
                .setContentIntent(content)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .setCategory(NotificationCompat.CATEGORY_SERVICE);
        if (tripId != 0) {
            builder.addAction(0, getString(paused ? R.string.trip_resume : R.string.trip_pause),
                    notificationAction(paused ? RESUME : PAUSE, tripId));
            builder.addAction(0, getString(R.string.trip_finish_short), notificationAction(FINISH, tripId));
        }
        return builder.build();
    }

    private PendingIntent notificationAction(String action, long id) {
        Intent intent = TripRuntime.intent(this, action, id)
                .setData(android.net.Uri.parse("motopulse:trip/" + id));
        return PendingIntent.getService(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);
    }

    private void end(Runnable result) {
        ending = true;
        main.post(() -> {
            source.stop();
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
            terminalResult = result;
            stopSelf();
        });
    }
}
