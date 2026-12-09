package com.motopulse.app.util;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.Surface;

import java.util.function.Consumer;
import java.util.function.IntSupplier;

public final class TrackingCompass implements SensorEventListener {
    private final SensorManager manager;
    private final IntSupplier displayRotation;
    private final Consumer<Float> headingListener;
    private final float[] gravity = new float[3];
    private final float[] magneticField = new float[3];
    private final float[] rotation = new float[9];
    private final float[] displayMatrix = new float[9];
    private final float[] orientation = new float[3];
    private boolean hasGravity;
    private boolean hasMagneticField;
    private boolean started;

    public TrackingCompass(Context context, IntSupplier displayRotation, Consumer<Float> headingListener) {
        manager = context.getSystemService(SensorManager.class);
        this.displayRotation = displayRotation;
        this.headingListener = headingListener;
    }

    public void start() {
        if (manager == null || started) {
            return;
        }
        Sensor accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        Sensor magnetometer = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        if (accelerometer == null || magnetometer == null) {
            return;
        }
        started = manager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
        if (!started || !manager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI)) {
            stop();
        }
    }

    public void stop() {
        started = false;
        hasGravity = false;
        hasMagneticField = false;
        if (manager != null) {
            manager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!started) {
            return;
        }
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            lowPass(event.values, gravity, hasGravity);
            hasGravity = true;
        } else {
            lowPass(event.values, magneticField, hasMagneticField);
            hasMagneticField = true;
        }
        if (!hasGravity || !hasMagneticField
                || !SensorManager.getRotationMatrix(rotation, null, gravity, magneticField)) {
            return;
        }

        int x = SensorManager.AXIS_X;
        int y = SensorManager.AXIS_Y;
        switch (displayRotation.getAsInt()) {
            case Surface.ROTATION_90 -> {
                x = SensorManager.AXIS_Y;
                y = SensorManager.AXIS_MINUS_X;
            }
            case Surface.ROTATION_180 -> {
                x = SensorManager.AXIS_MINUS_X;
                y = SensorManager.AXIS_MINUS_Y;
            }
            case Surface.ROTATION_270 -> {
                x = SensorManager.AXIS_MINUS_Y;
                y = SensorManager.AXIS_X;
            }
            default -> { }
        }
        if (SensorManager.remapCoordinateSystem(rotation, x, y, displayMatrix)) {
            SensorManager.getOrientation(displayMatrix, orientation);
            headingListener.accept((float) Math.toDegrees(orientation[0]));
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private static void lowPass(float[] input, float[] output, boolean initialized) {
        for (int axis = 0; axis < output.length; axis++) {
            output[axis] = initialized
                    ? output[axis] + Constants.COMPASS_LOW_PASS_ALPHA * (input[axis] - output[axis])
                    : input[axis];
        }
    }
}
