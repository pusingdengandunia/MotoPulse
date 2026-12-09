package com.motopulse.app.ui;

import com.motopulse.app.util.Constants;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public final class SensorUxTest {
    @Test
    public void lightKeepsCurrentThemeThroughoutTheHysteresisBand() {
        float dark = Constants.DARK_THEME_LUX_THRESHOLD;
        float light = Constants.LIGHT_THEME_LUX_THRESHOLD;
        assertEquals(Boolean.TRUE, SensorUxController.darkTarget(dark - 1));
        assertNull(SensorUxController.darkTarget(dark));
        assertNull(SensorUxController.darkTarget((dark + light) / 2));
        assertNull(SensorUxController.darkTarget(light));
        assertEquals(Boolean.FALSE, SensorUxController.darkTarget(light + 1));
        assertNull(SensorUxController.darkTarget(Float.NaN));
    }

    @Test
    public void repeatedLightSamplesDoNotRestartTheThreeSecondHold() {
        SensorHold<Boolean> hold = new SensorHold<>(Constants.LIGHT_THEME_HOLD_MILLIS);
        assertTrue(hold.update(Boolean.TRUE, 100));
        assertFalse(hold.update(Boolean.TRUE, 1800));
        assertNull(hold.ready(3099));
        assertEquals(Boolean.TRUE, hold.ready(3100));
    }

    @Test
    public void lightReturningToBandAndPocketInterruptionCancelPendingChanges() {
        SensorHold<Boolean> hold = new SensorHold<>(Constants.LIGHT_THEME_HOLD_MILLIS);
        hold.update(Boolean.TRUE, 0);
        hold.update(null, 2900);
        assertNull(hold.ready(3000));
        hold.update(Boolean.FALSE, 3200);
        hold.reset();
        assertNull(hold.ready(6200));
        hold.update(Boolean.FALSE, 6300);
        assertNull(hold.ready(9299));
        assertEquals(Boolean.FALSE, hold.ready(9300));
    }

    @Test
    public void uncoverOrPauseClearsThePocketHoldImmediately() {
        SensorHold<Boolean> hold = new SensorHold<>(Constants.POCKET_MODE_HOLD_MILLIS);
        hold.update(Boolean.TRUE, 0);
        assertNull(hold.ready(1999));
        hold.reset();
        assertNull(hold.ready(2000));
        hold.update(Boolean.TRUE, 3100);
        assertNull(hold.ready(5099));
        assertEquals(Boolean.TRUE, hold.ready(5100));
        hold.reset();
        assertNull(hold.ready(5100));
    }
}
