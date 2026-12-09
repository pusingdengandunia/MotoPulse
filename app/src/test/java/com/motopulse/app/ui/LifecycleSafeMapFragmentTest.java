package com.motopulse.app.ui;

import android.os.Bundle;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public final class LifecycleSafeMapFragmentTest {
    @Test
    public void temporarilyUnavailableRendererDoesNotAbortScreenStateSave() {
        Bundle state = new Bundle();
        state.putString("destination", "settings");
        LifecycleSafeMapFragment.saveSdkState(state, snapshot -> {
            snapshot.putString("map", "partial");
            throw new RuntimeException("Map is not ready to invoke map.onSaveInstanceState()");
        });
        assertEquals("settings", state.getString("destination"));
        assertFalse(state.containsKey("map"));
    }

    @Test
    public void readyRendererSavesStateAndUnrelatedFailuresArePropagated() {
        Bundle state = new Bundle();
        LifecycleSafeMapFragment.saveSdkState(state, snapshot -> snapshot.putString("map", "ready"));
        assertEquals("ready", state.getString("map"));
        assertThrows(IllegalStateException.class, () ->
                LifecycleSafeMapFragment.saveSdkState(state, snapshot -> {
                    throw new IllegalStateException("Unrelated map failure");
                }));
    }
}
