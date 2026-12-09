package com.motopulse.app.ui;

import android.app.Application;
import android.hardware.Sensor;
import android.hardware.SensorManager;

import com.motopulse.app.util.ThemePreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowSensor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE, application = Application.class)
public final class SensorPreferencesTest {
    @Test
    public void automaticLightListenerFollowsForegroundAndManualTheme() {
        Application app = RuntimeEnvironment.getApplication();
        var manager = shadowOf(app.getSystemService(SensorManager.class));
        manager.addSensor(ShadowSensor.newInstance(Sensor.TYPE_LIGHT));
        SensorUxController controller = new SensorUxController(app, visible -> {});
        assertFalse(manager.hasListener(controller));
        controller.resume();
        try {
            assertTrue(manager.hasListener(controller));
            ThemePreferences.DARK.select(app);
            assertEquals(ThemePreferences.DARK, ThemePreferences.read(app));
            assertFalse(manager.hasListener(controller));
            ThemePreferences.AUTOMATIC.select(app);
            assertTrue(manager.hasListener(controller));
        } finally {
            controller.pause();
            ThemePreferences.AUTOMATIC.select(app);
        }
        assertFalse(manager.hasListener(controller));
    }

    @Test
    public void pocketModeDefaultsOnAndPersistsTheSwitchPreference() {
        Application app = RuntimeEnvironment.getApplication();
        assertTrue(ThemePreferences.pocketModeEnabled(app));
        ThemePreferences.setPocketModeEnabled(app, false);
        assertFalse(ThemePreferences.pocketModeEnabled(app));
        ThemePreferences.setPocketModeEnabled(app, true);
        assertTrue(ThemePreferences.pocketModeEnabled(app));
    }
}
