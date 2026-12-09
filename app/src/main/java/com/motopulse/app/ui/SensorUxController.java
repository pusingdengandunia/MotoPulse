package com.motopulse.app.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import com.motopulse.app.domain.TripStatus;
import com.motopulse.app.service.TripRuntime;
import com.motopulse.app.util.Constants;
import com.motopulse.app.util.ThemePreferences;

final class SensorUxController implements SensorEventListener {
    interface PocketOverlay {
        void show(boolean visible);
    }

    private final Context context;
    private final PocketOverlay overlay;
    private final SensorManager manager;
    private final Sensor light;
    private final Sensor proximity;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SensorHold<Boolean> lightHold = new SensorHold<>(Constants.LIGHT_THEME_HOLD_MILLIS);
    private final SensorHold<Boolean> pocketHold = new SensorHold<>(Constants.POCKET_MODE_HOLD_MILLIS);
    private final Runnable applyLight = this::applyLight;
    private final Runnable activatePocket = this::activatePocket;
    private final SharedPreferences.OnSharedPreferenceChangeListener preferencesListener =
            (preferences, key) -> refresh();

    private boolean resumed;
    private boolean trackingScreenVisible;
    private boolean lightRegistered;
    private boolean hasLightReading;
    private Boolean lastLightBand;
    private boolean proximityRegistered;
    private boolean near;
    private boolean pocket;

    SensorUxController(Context context, PocketOverlay overlay) {
        this.context = context;
        this.overlay = overlay;
        manager = context.getSystemService(SensorManager.class);
        light = manager == null ? null : manager.getDefaultSensor(Sensor.TYPE_LIGHT);
        proximity = manager == null ? null : manager.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        Log.d("MotoPulse", "event=theme_sensors light=" + (light != null)
                + " proximity=" + (proximity != null));
    }

    void resume() {
        resumed = true;
        ThemePreferences.preferences(context).registerOnSharedPreferenceChangeListener(preferencesListener);
        refresh();
    }

    void pause() {
        resumed = false;
        ThemePreferences.preferences(context).unregisterOnSharedPreferenceChangeListener(preferencesListener);
        refresh();
    }

    void setTrackingScreenVisible(boolean visible) {
        trackingScreenVisible = visible;
        refresh();
    }

    void refresh() {
        boolean wantProximity = resumed && trackingScreenVisible && proximity != null && trackingActive()
                && ThemePreferences.pocketModeEnabled(context);
        if (wantProximity && !proximityRegistered) {
            proximityRegistered = manager.registerListener(this, proximity, SensorManager.SENSOR_DELAY_NORMAL);
        } else if (!wantProximity && proximityRegistered) {
            proximityRegistered = false;
            manager.unregisterListener(this, proximity);
            resetPocket();
        }
        refreshLight();
    }

    private void refreshLight() {
        boolean wantLight = resumed && light != null && !near && !pocket
                && ThemePreferences.read(context) == ThemePreferences.AUTOMATIC;
        if (wantLight && !lightRegistered) {
            lightRegistered = manager.registerListener(this, light, SensorManager.SENSOR_DELAY_NORMAL);
            Log.d("MotoPulse", "event=theme_light_listener registered=" + lightRegistered);
        } else if (!wantLight && lightRegistered) {
            lightRegistered = false;
            hasLightReading = false;
            manager.unregisterListener(this, light);
            Log.d("MotoPulse", "event=theme_light_listener registered=false");
            lightHold.reset();
            handler.removeCallbacks(applyLight);
        }
    }

    private static boolean trackingActive() {
        TripRuntime.State state = TripRuntime.state().getValue();
        return state != null && state.trip().status == TripStatus.ACTIVE;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        float value = event.values[0];
        if (event.sensor == proximity && proximityRegistered) {
            updateProximity(value);
        } else if (event.sensor == light && lightRegistered) {
            updateLight(value);
        }
    }

    private void updateLight(float lux) {
        Boolean target = darkTarget(lux);
        if (!hasLightReading || !java.util.Objects.equals(lastLightBand, target)) {
            hasLightReading = true;
            lastLightBand = target;
            Log.d("MotoPulse", "event=theme_light_band lux=" + lux + " darkTarget=" + target);
        }
        if (target != null && ThemePreferences.automaticThemeMatches(target)) {
            target = null;
        }
        long now = SystemClock.uptimeMillis();
        if (lightHold.update(target, now)) {
            handler.removeCallbacks(applyLight);
            if (target != null) {
                handler.postDelayed(applyLight, lightHold.remaining(now));
            }
        }
    }

    static Boolean darkTarget(float lux) {
        if (!Float.isFinite(lux) || lux < 0) {
            return null;
        }
        if (lux < Constants.DARK_THEME_LUX_THRESHOLD) {
            return true;
        }
        return lux > Constants.LIGHT_THEME_LUX_THRESHOLD ? Boolean.FALSE : null;
    }

    private void applyLight() {
        Boolean target = lightHold.ready(SystemClock.uptimeMillis());
        if (target != null && lightRegistered && !near && !pocket
                && ThemePreferences.read(context) == ThemePreferences.AUTOMATIC) {
            lightHold.reset();
            ThemePreferences.applyAutomaticTheme(target);
        }
    }

    private void updateProximity(float distance) {
        if (!Float.isFinite(distance) || distance < 0) {
            return;
        }
        boolean covered = distance < proximity.getMaximumRange();
        if (covered == near) {
            return;
        }
        if (covered) {
            near = true;
            refreshLight();
            long now = SystemClock.uptimeMillis();
            pocketHold.update(Boolean.TRUE, now);
            handler.postDelayed(activatePocket, pocketHold.remaining(now));
        } else {
            resetPocket();
            refreshLight();
        }
    }

    private void activatePocket() {
        if (proximityRegistered && near && trackingActive()
                && ThemePreferences.pocketModeEnabled(context)
                && Boolean.TRUE.equals(pocketHold.ready(SystemClock.uptimeMillis()))) {
            pocket = true;
            overlay.show(true);
        }
    }

    private void resetPocket() {
        near = false;
        pocketHold.reset();
        handler.removeCallbacks(activatePocket);
        if (pocket) {
            pocket = false;
            overlay.show(false);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}
