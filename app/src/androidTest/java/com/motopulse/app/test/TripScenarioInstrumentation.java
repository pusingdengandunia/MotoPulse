package com.motopulse.app.test;

import android.app.Activity;
import android.app.Instrumentation;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.os.PowerManager;
import android.os.SystemClock;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.Tasks;
import com.motopulse.app.data.GuestSession;
import com.motopulse.app.data.MotoPulseDatabase;
import com.motopulse.app.data.Motorcycle;
import com.motopulse.app.data.Trip;
import com.motopulse.app.domain.TripDistance;
import com.motopulse.app.domain.TripStatus;
import com.motopulse.app.service.TripRecordingService;
import com.motopulse.app.service.TripRuntime;
import com.motopulse.app.ui.MainActivity;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

/** Explicit emulator scenario, run on a seeded debug install. */
public final class TripScenarioInstrumentation extends Instrumentation {
    private static final double LATITUDE = -7.2575;
    private static final double START_LONGITUDE = 112.74;
    private static final long SAMPLE_MILLIS = 2_000;
    private FusedLocationProviderClient fused;
    private boolean checkpointOnly;
    private boolean confirmed;

    @Override
    public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        confirmed = "emulator".equals(arguments.getString("confirm"));
        checkpointOnly = "checkpoint".equals(arguments.getString("scenario"));
        start();
    }

    @Override
    public void onStart() {
        Bundle result = new Bundle();
        int resultCode = Activity.RESULT_CANCELED;
        try {
            require(confirmed, "Run explicitly on a disposable emulator");
            MotoPulseDatabase db = MotoPulseDatabase.getInstance(getTargetContext());
            Motorcycle motorcycle = db.garageDao().loadMotorcycle(Motorcycle.ACTIVE_ID);
            require(motorcycle != null && db.tripDao().loadUnfinished() == null,
                    "An existing motor and no unfinished trip are required");
            fused = LocationServices.getFusedLocationProviderClient(getTargetContext());
            Tasks.await(fused.setMockMode(true), 10, TimeUnit.SECONDS);
            new GuestSession(getTargetContext()).accept();
            startActivitySync(new Intent(getTargetContext(), MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            waitForIdleSync();
            runOnMainSync(() -> TripRuntime.begin(getTargetContext(), 0));
            await(() -> state() != null, "Service did not start");
            long id = state().trip().id;
            inject(START_LONGITUDE, 4f);

            if (checkpointOnly) {
                for (int i = 1; i <= 7; i++) {
                    SystemClock.sleep(SAMPLE_MILLIS);
                    inject(START_LONGITUDE + i * 0.00007, 4f);
                }
                require(db.tripDao().loadTrackPoints(id).size() >= 3, "No saved checkpoint");
                result.putString("stream", "\nCHECKPOINT_OK trip=" + id + "\n");
            } else {
                runFullTrip(db, motorcycle, id, result);
            }
            resultCode = Activity.RESULT_OK;
        } catch (Exception | AssertionError exception) {
            result.putString("stream", "\nTRACKER_TEST_FAILED " + exception + "\n");
        } finally {
            if (confirmed) {
                try {
                    if (fused != null) {
                        Tasks.await(fused.setMockMode(false), 10, TimeUnit.SECONDS);
                    }
                    screen("KEYCODE_WAKEUP");
                } catch (Exception cleanupFailure) {
                    result.putString("cleanup", cleanupFailure.toString());
                }
            }
            finish(resultCode, result);
        }
    }

    private void runFullTrip(MotoPulseDatabase db, Motorcycle before, long id, Bundle result)
            throws Exception {
        await(() -> recordingNotification() != null, "Foreground notification missing");
        require(recordingNotification().actions.length == 2, "Notification missing controls");
        screen("KEYCODE_SLEEP");
        PowerManager power = getTargetContext().getSystemService(PowerManager.class);
        await(() -> !power.isInteractive(), "Display did not turn off");
        double longitude = START_LONGITUDE;
        for (int i = 0; i < 90; i++) {
            SystemClock.sleep(SAMPLE_MILLIS);
            longitude += 0.00007;
            inject(longitude, 4f);
            if (i == 5) {
                require(state().route().size() >= 2, "Fused Location did not deliver moving fixtures");
            }
        }
        double movedKm = state().trip().distanceKm;
        require(!power.isInteractive(), "Display woke during the moving leg");
        require(movedKm > 0.55 && movedKm < 0.85, "Unexpected moving distance " + movedKm);
        require(db.tripDao().loadTrackPoints(id).size() >= 60, "Route was not checkpointed");

        for (int i = 0; i < 60; i++) {
            SystemClock.sleep(SAMPLE_MILLIS);
            inject(longitude + (i % 2 == 0 ? 0.000015 : 0), 0f);
        }
        require(!power.isInteractive(), "Display woke during the stopped leg");
        Trip afterStop = state().trip();
        require(afterStop.durationSec >= 300, "Active duration was shorter than five minutes");
        require(afterStop.distanceKm - movedKm < 0.01, "Stopped distance drifted");

        screen("KEYCODE_WAKEUP");
        recordingNotification().actions[0].actionIntent.send();
        await(() -> state() != null && state().trip().status == TripStatus.PAUSED, "Pause failed");
        Trip paused = state().trip();
        inject(longitude + 0.001, 4f);
        SystemClock.sleep(5000);
        require(state().trip().durationSec == paused.durationSec
                        && state().trip().distanceKm == paused.distanceKm,
                "Paused duration or distance changed");
        command(TripRecordingService.RESUME, id);
        await(() -> state() != null && state().trip().status == TripStatus.ACTIVE, "Resume failed");
        inject(longitude + 0.001, 4f);
        SystemClock.sleep(SAMPLE_MILLIS);
        inject(longitude + 0.00107, 4f);
        SystemClock.sleep(SAMPLE_MILLIS);

        recordingNotification().actions[1].actionIntent.send();
        await(() -> state() == null, "Finish failed");
        Trip saved = db.tripDao().loadTrip(id);
        Motorcycle after = db.garageDao().loadMotorcycle(Motorcycle.ACTIVE_ID);
        require(saved.status == TripStatus.FINISHED
                        && Math.abs(after.currentOdometerKm - before.currentOdometerKm - saved.distanceKm) < 0.0001
                        && saved.distanceKm == TripDistance.roundKilometers(saved.distanceKm),
                "Trip and odometer were not finalized together");
        result.putString("stream", "\nFIVE_MINUTE_TRIP_OK id=" + id + " distanceKm=" + saved.distanceKm
                + " seconds=" + saved.durationSec + " points=" + db.tripDao().loadTrackPoints(id).size() + "\n");
    }

    private Notification recordingNotification() {
        NotificationManager manager = getTargetContext().getSystemService(NotificationManager.class);
        for (var active : manager.getActiveNotifications()) {
            Notification notification = active.getNotification();
            if ((notification.flags & Notification.FLAG_FOREGROUND_SERVICE) != 0
                    && notification.actions != null) {
                return notification;
            }
        }
        return null;
    }

    private void inject(double longitude, float speed) throws Exception {
        Location location = new Location("fused");
        location.setLatitude(LATITUDE);
        location.setLongitude(longitude);
        location.setAccuracy(5f);
        location.setSpeed(speed);
        location.setBearing(90f);
        location.setTime(System.currentTimeMillis());
        location.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
        Tasks.await(fused.setMockLocation(location), 10, TimeUnit.SECONDS);
    }

    private void command(String command, long id) {
        runOnMainSync(() -> TripRuntime.command(getTargetContext(), command, id));
    }

    private TripRuntime.State state() {
        AtomicReference<TripRuntime.State> value = new AtomicReference<>();
        runOnMainSync(() -> value.set(TripRuntime.state().getValue()));
        return value.get();
    }

    private void screen(String keycode) throws Exception {
        try (ParcelFileDescriptor ignored = getUiAutomation().executeShellCommand("input keyevent " + keycode)) {
            SystemClock.sleep(500);
        }
    }

    private static void await(BooleanSupplier condition, String failure) {
        long until = SystemClock.elapsedRealtime() + 15_000;
        while (!condition.getAsBoolean() && SystemClock.elapsedRealtime() < until) {
            SystemClock.sleep(250);
        }
        require(condition.getAsBoolean(), failure);
    }

    private static void require(boolean condition, String failure) {
        if (!condition) {
            throw new AssertionError(failure);
        }
    }
}
