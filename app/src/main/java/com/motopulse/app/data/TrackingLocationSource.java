package com.motopulse.app.data;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Looper;

import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.motopulse.app.util.Constants;

import java.util.function.Consumer;

public final class TrackingLocationSource {
    private final Context context;
    private final FusedLocationProviderClient client;
    private LocationCallback callback;

    public TrackingLocationSource(Context context) {
        this.context = context.getApplicationContext();
        client = LocationServices.getFusedLocationProviderClient(this.context);
    }

    @SuppressLint("MissingPermission")
    public void start(Consumer<Location> listener, Runnable unavailable) {
        if (callback != null) {
            return;
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            unavailable.run();
            return;
        }
        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY,
                Constants.GPS_MAX_SAMPLE_INTERVAL_MILLIS)
                .setMinUpdateIntervalMillis(Constants.GPS_MIN_SAMPLE_INTERVAL_MILLIS)
                .setMaxUpdateAgeMillis(0)
                .build();
        LocationCallback registration = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult result) {
                for (Location location : result.getLocations()) {
                    if (callback != this) {
                        break;
                    }
                    listener.accept(location);
                }
            }
        };
        callback = registration;
        try {
            client.requestLocationUpdates(request, registration, Looper.getMainLooper())
                    .addOnSuccessListener(ContextCompat.getMainExecutor(context), ignored -> {
                        if (callback != registration) {
                            client.removeLocationUpdates(registration);
                        }
                    })
                    .addOnFailureListener(ContextCompat.getMainExecutor(context), error -> {
                        if (callback == registration) {
                            stop();
                            unavailable.run();
                        }
                    });
        } catch (SecurityException exception) {
            stop();
            unavailable.run();
        }
    }

    public void stop() {
        LocationCallback previous = callback;
        callback = null;
        if (previous != null) {
            client.removeLocationUpdates(previous);
        }
    }
}
