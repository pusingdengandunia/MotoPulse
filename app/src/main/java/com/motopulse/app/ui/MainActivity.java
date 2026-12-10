package com.motopulse.app.ui;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Lifecycle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.motopulse.app.R;
import com.motopulse.app.data.MotoPulseDatabase;
import com.motopulse.app.data.GuestSession;
import com.motopulse.app.data.Trip;
import com.motopulse.app.service.TripRuntime;
import com.motopulse.app.databinding.ActivityMainBinding;

import java.util.Locale;

public final class MainActivity extends AppCompatActivity {
    private NavController tripNavigation;
    private GuestSession guestSession;
    private Trip unfinishedTrip;
    private long offeredRecoveryId;
    private AlertDialog recoveryDialog;
    private ActivityMainBinding binding;
    private SensorUxController sensors;
    private boolean pocketVisible;
    private float previousBrightness;
    private int previousVisibleBars;
    private int previousBarsBehavior;
    private boolean restoredState;
    private boolean savedState;

    @Override
    protected void attachBaseContext(Context newBase) {
        // Override the locale only. A snapshot would also pin uiMode and other system qualifiers.
        Configuration localized = new Configuration();
        Locale indonesian = Locale.forLanguageTag("id-ID");
        localized.setLocale(indonesian);
        // Material's date picker also formats accessible day labels via the process locale.
        Locale.setDefault(indonesian);
        super.attachBaseContext(newBase.createConfigurationContext(localized));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        restoredState = savedInstanceState != null;
        Log.i("MotoPulse", "event=theme_activity_create instance=" + activityId()
                + " savedInstanceState=" + restoredState);
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        boolean light = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                != Configuration.UI_MODE_NIGHT_YES;
        var bars = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        bars.setAppearanceLightStatusBars(light);
        bars.setAppearanceLightNavigationBars(light);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.mainRoot, (view, insets) -> {
            var safe = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(binding.getRoot());

        sensors = new SensorUxController(this, this::showPocketOverlay);

        NavHostFragment host = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host);
        if (host == null) {
            throw new IllegalStateException("Navigation host is missing");
        }
        NavController controller = host.getNavController();
        tripNavigation = controller;
        guestSession = new GuestSession(this);
        controller.setGraph(guestSession.isAccepted()
                ? R.navigation.main_navigation : R.navigation.guest_navigation);
        NavigationUI.setupWithNavController(binding.bottomNavigation, controller);
        controller.addOnDestinationChangedListener((ignored, destination, args) -> {
            int id = destination.getId();
            boolean mainTab = id == R.id.trackingFragment || id == R.id.healthFragment
                    || id == R.id.mechanicFragment || id == R.id.garageFragment;
            binding.navigationContainer.setVisibility(mainTab ? View.VISIBLE : View.GONE);
            sensors.setTrackingScreenVisible(id == R.id.trackingFragment);
        });
        MotoPulseDatabase.getInstance(this).tripDao().observeUnfinished().observe(this, trip -> {
            unfinishedTrip = trip;
            offerTripRecovery(false);
        });
        TripRuntime.state().observe(this, state -> {
            sensors.refresh();
            offerTripRecovery(false);
        });
        TripRuntime.starting().observe(this, state -> offerTripRecovery(false));
        TripRuntime.summary().observe(this, summary -> showPendingSummary());
        TripRuntime.failure().observe(this, failure -> {
            if (Boolean.TRUE.equals(failure)) {
                TripRuntime.consumeFailure();
                Toast.makeText(this, R.string.trip_start_failed, Toast.LENGTH_LONG).show();
            }
        });
        Log.i("MotoPulse", "event=theme_activity_ready instance=" + activityId()
                + " uiMode=" + nightMode(getResources().getConfiguration())
                + " destination=" + (controller.getCurrentDestination() == null
                        ? "pending" : controller.getCurrentDestination().getDisplayName())
                + " tripEngaged=" + TripRuntime.isEngaged());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        savedState = true;
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        Log.i("MotoPulse", "event=theme_activity_destroy instance=" + activityId()
                + " savedInstanceStateOnCreate=" + restoredState + " stateSaved=" + savedState
                + " changingConfiguration=" + isChangingConfigurations()
                + " tripEngaged=" + TripRuntime.isEngaged());
        super.onDestroy();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        Log.i("MotoPulse", "event=theme_configuration_changed instance=" + activityId()
                + " uiMode=" + nightMode(newConfig));
        super.onConfigurationChanged(newConfig);
    }

    private String activityId() {
        return Integer.toHexString(System.identityHashCode(this));
    }

    private static int nightMode(Configuration configuration) {
        return configuration.uiMode & Configuration.UI_MODE_NIGHT_MASK;
    }

    @Override
    protected void onResume() {
        super.onResume();
        sensors.resume();
    }

    @Override
    protected void onPause() {
        sensors.pause();
        super.onPause();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (pocketVisible) {
            return true;
        }
        return super.dispatchTouchEvent(event);
    }

    private void showPocketOverlay(boolean visible) {
        if (pocketVisible == visible) {
            return;
        }
        pocketVisible = visible;
        Log.i("MotoPulse", "event=pocket_overlay instance=" + activityId() + " visible=" + visible
                + " tripEngaged=" + TripRuntime.isEngaged());
        var window = getWindow();
        var attributes = window.getAttributes();
        var controller = WindowCompat.getInsetsController(window, window.getDecorView());
        int status = WindowInsetsCompat.Type.statusBars();
        int navigation = WindowInsetsCompat.Type.navigationBars();
        int bars = status | navigation;

        if (visible) {
            binding.mainRoot.cancelPendingInputEvents();
            var insets = ViewCompat.getRootWindowInsets(binding.getRoot());
            previousVisibleBars = insets == null || insets.isVisible(status) ? status : 0;
            if (insets == null || insets.isVisible(navigation)) {
                previousVisibleBars |= navigation;
            }
            previousBarsBehavior = controller.getSystemBarsBehavior();
            previousBrightness = attributes.screenBrightness;
            binding.pocketOverlay.setVisibility(View.VISIBLE);
            binding.mainRoot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            attributes.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_OFF;
            controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            controller.hide(WindowInsetsCompat.Type.ime());
            controller.hide(bars);
        } else {
            attributes.screenBrightness = previousBrightness;
            controller.setSystemBarsBehavior(previousBarsBehavior);
            controller.show(previousVisibleBars);
            binding.mainRoot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
            binding.pocketOverlay.setVisibility(View.GONE);
        }
        window.setAttributes(attributes);
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        getWindow().getDecorView().post(() -> {
            if (!isDestroyed()) {
                showPendingSummary();
                offerTripRecovery(false);
            }
        });
    }

    void continueAsGuest() {
        if (tripNavigation.getGraph().getId() != R.id.guestNavigation) {
            return;
        }
        guestSession.accept();
        tripNavigation.setGraph(R.navigation.main_navigation);
        showPendingSummary();
        offerTripRecovery(false);
    }

    boolean offerTripRecovery(boolean explicit) {
        if (!guestSession.isAccepted() || unfinishedTrip == null || TripRuntime.isEngaged()
                || isFinishing() || getSupportFragmentManager().isStateSaved()
                || (tripNavigation.getCurrentDestination() != null
                        && tripNavigation.getCurrentDestination().getId() == R.id.tripSummaryFragment)
                || TripRuntime.summary().getValue() != null
                || !getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
            return false;
        }
        if (recoveryDialog != null || (!explicit && offeredRecoveryId == unfinishedTrip.id)) {
            return true;
        }
        long id = unfinishedTrip.id;
        offeredRecoveryId = id;
        recoveryDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.trip_recover_title)
                .setMessage(R.string.trip_recover_detail)
                .setNegativeButton(R.string.trip_recover_later, null)
                .setPositiveButton(R.string.trip_resume, (dialog, which) -> {
                    if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                            == PackageManager.PERMISSION_GRANTED) {
                        if (tripNavigation.getCurrentDestination() != null
                                && tripNavigation.getCurrentDestination().getId() != R.id.trackingFragment) {
                            NavigationUI.onNavDestinationSelected(
                                    ((com.google.android.material.bottomnavigation.BottomNavigationView)
                                            findViewById(R.id.bottom_navigation)).getMenu().findItem(R.id.trackingFragment),
                                    tripNavigation);
                        }
                        TripRuntime.begin(this, id);
                    } else {
                        Toast.makeText(this, R.string.trip_recover_permission, Toast.LENGTH_LONG).show();
                        if (tripNavigation.getCurrentDestination() != null
                                && tripNavigation.getCurrentDestination().getId() != R.id.trackingFragment) {
                            tripNavigation.navigate(R.id.trackingFragment);
                        }
                    }
                }).create();
        recoveryDialog.setOnDismissListener(dialog -> recoveryDialog = null);
        recoveryDialog.show();
        return true;
    }

    private void showPendingSummary() {
        TripRuntime.Summary summary = TripRuntime.summary().getValue();
        if (summary == null || tripNavigation == null || !guestSession.isAccepted()
                || !getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)
                || getSupportFragmentManager().isStateSaved()) {
            return;
        }
        if (unfinishedTrip != null && unfinishedTrip.id == summary.tripId()) {
            unfinishedTrip = null;
        }
        Bundle args = new Bundle();
        args.putLong("tripId", summary.tripId());
        args.putString("odometer", TripText.distance(this, summary.odometerKm()));
        tripNavigation.navigate(R.id.tripSummaryFragment, args);
        TripRuntime.consumeSummary();
    }
}
