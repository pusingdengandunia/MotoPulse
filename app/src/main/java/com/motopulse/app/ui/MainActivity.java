package com.motopulse.app.ui;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Lifecycle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.motopulse.app.R;
import com.motopulse.app.data.MotoPulseDatabase;
import com.motopulse.app.data.Trip;
import com.motopulse.app.service.TripRuntime;
import com.motopulse.app.databinding.ActivityMainBinding;

import java.util.Locale;

public final class MainActivity extends AppCompatActivity {
    private NavController tripNavigation;
    private Trip unfinishedTrip;
    private long offeredRecoveryId;
    private AlertDialog recoveryDialog;
    @Override
    protected void attachBaseContext(Context newBase) {
        Configuration localized = new Configuration(newBase.getResources().getConfiguration());
        Locale indonesian = Locale.forLanguageTag("id-ID");
        localized.setLocale(indonesian);
        // Material's date picker also formats accessible day labels via the process locale.
        Locale.setDefault(indonesian);
        super.attachBaseContext(newBase.createConfigurationContext(localized));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        boolean light = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                != Configuration.UI_MODE_NIGHT_YES;
        var bars = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        bars.setAppearanceLightStatusBars(light);
        bars.setAppearanceLightNavigationBars(light);

        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            var safe = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(binding.getRoot());

        NavHostFragment host = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host);
        if (host == null) {
            throw new IllegalStateException("Navigation host is missing");
        }
        NavController controller = host.getNavController();
        tripNavigation = controller;
        NavigationUI.setupWithNavController(binding.bottomNavigation, controller);
        controller.addOnDestinationChangedListener((ignored, destination, args) -> {
            int id = destination.getId();
            boolean mainTab = id == R.id.trackingFragment || id == R.id.healthFragment
                    || id == R.id.mechanicFragment || id == R.id.garageFragment;
            binding.navigationContainer.setVisibility(mainTab ? View.VISIBLE : View.GONE);
        });
        MotoPulseDatabase.getInstance(this).tripDao().observeUnfinished().observe(this, trip -> {
            unfinishedTrip = trip;
            offerTripRecovery(false);
        });
        TripRuntime.state().observe(this, state -> offerTripRecovery(false));
        TripRuntime.starting().observe(this, state -> offerTripRecovery(false));
        TripRuntime.summary().observe(this, summary -> showPendingSummary());
        TripRuntime.failure().observe(this, failure -> {
            if (Boolean.TRUE.equals(failure)) {
                TripRuntime.consumeFailure();
                Toast.makeText(this, R.string.trip_start_failed, Toast.LENGTH_LONG).show();
            }
        });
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

    boolean offerTripRecovery(boolean explicit) {
        if (unfinishedTrip == null || TripRuntime.isEngaged()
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
        if (summary == null || tripNavigation == null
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
