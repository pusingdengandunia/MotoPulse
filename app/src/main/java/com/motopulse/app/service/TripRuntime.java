package com.motopulse.app.service;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.motopulse.app.data.TrackPoint;
import com.motopulse.app.data.Trip;

import java.util.List;

public final class TripRuntime {
    private static final MutableLiveData<State> STATE = new MutableLiveData<>();
    private static final MutableLiveData<Boolean> STARTING = new MutableLiveData<>(false);
    private static final MutableLiveData<Summary> SUMMARY = new MutableLiveData<>();
    private static final MutableLiveData<Boolean> FAILURE = new MutableLiveData<>();

    private TripRuntime() {
    }

    public static LiveData<State> state() { return STATE; }
    public static LiveData<Boolean> starting() { return STARTING; }
    public static LiveData<Summary> summary() { return SUMMARY; }
    public static LiveData<Boolean> failure() { return FAILURE; }

    public static boolean isEngaged() {
        return STATE.getValue() != null || Boolean.TRUE.equals(STARTING.getValue());
    }

    public static void begin(Context context, long recoveryId) {
        if (isEngaged()) {
            return;
        }
        STARTING.setValue(true);
        try {
            ContextCompat.startForegroundService(context,
                    intent(context, TripRecordingService.BEGIN, recoveryId));
        } catch (IllegalStateException | SecurityException exception) {
            Log.w(TripRecordingService.LOG_TAG, "event=service_start_rejected", exception);
            failed();
        }
    }

    public static void command(Context context, String action, long id) {
        State current = STATE.getValue();
        if (current == null || current.trip().id != id) {
            return;
        }
        try {
            context.startService(intent(context, action, id));
        } catch (IllegalStateException | SecurityException exception) {
            Log.w(TripRecordingService.LOG_TAG, "event=service_command_rejected tripId=" + id, exception);
            FAILURE.setValue(true);
        }
    }

    static Intent intent(Context context, String action, long id) {
        return new Intent(context, TripRecordingService.class)
                .setAction(action).putExtra(TripRecordingService.EXTRA_TRIP, id);
    }

    static void publish(State state) {
        STATE.setValue(state);
        STARTING.setValue(false);
    }

    static void completed(long id, double odometerKm) {
        SUMMARY.setValue(new Summary(id, odometerKm));
        publish(null);
    }

    static void reportFailure() { FAILURE.setValue(true); }

    static void failed() {
        FAILURE.setValue(true);
        publish(null);
    }

    public static void consumeSummary() { SUMMARY.setValue(null); }
    public static void consumeFailure() { FAILURE.setValue(null); }

    public record State(Trip trip, List<TrackPoint> route, float speedKmh) { }
    public record Summary(long tripId, double odometerKm) { }
}
