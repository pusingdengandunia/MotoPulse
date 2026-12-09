package com.motopulse.app.ui;

import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.android.gms.maps.GoogleMapOptions;
import com.google.android.gms.maps.SupportMapFragment;

import java.util.function.Consumer;

public final class LifecycleSafeMapFragment extends SupportMapFragment {
    static LifecycleSafeMapFragment create() {
        // Keep the SDK's own argument format for view-scoped map rendering.
        Bundle arguments = SupportMapFragment.newInstance(
                new GoogleMapOptions().useViewLifecycleInFragment(true)).getArguments();
        LifecycleSafeMapFragment fragment = new LifecycleSafeMapFragment();
        fragment.setArguments(arguments);
        return fragment;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        saveSdkState(outState, super::onSaveInstanceState);
    }

    static void saveSdkState(Bundle outState, Consumer<Bundle> save) {
        Bundle snapshot = new Bundle(outState);
        try {
            save.accept(snapshot);
        } catch (RuntimeException exception) {
            // The Maps renderer may have lost its surface before FragmentManager saves the stack.
            String message = exception.getMessage();
            if (message == null || !message.startsWith("Map is not ready to invoke map.onSaveInstanceState()")) {
                throw exception;
            }
            Log.w("MotoPulse", "event=map_state_skipped reason=renderer_not_ready");
            return;
        }
        outState.putAll(snapshot);
    }
}
