package com.motopulse.app.ui;

import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.GoogleMapOptions;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.MapStyleOptions;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.motopulse.app.R;
import com.motopulse.app.data.TrackPoint;
import com.motopulse.app.data.Trip;
import com.motopulse.app.databinding.FragmentTripOverviewBinding;

import java.util.Collections;
import java.util.List;

public final class TripOverviewFragment extends Fragment {
    private final TripMapRoute routeLayer = new TripMapRoute();
    private FragmentTripOverviewBinding binding;
    private GoogleMap map;
    private List<TrackPoint> points = Collections.emptyList();
    private boolean fitted;
    private boolean mapRequested;

    public TripOverviewFragment() {
        super(R.layout.fragment_trip_overview);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentTripOverviewBinding.bind(view);
        NavController nav = NavHostFragment.findNavController(this);
        boolean summary = nav.getCurrentDestination() != null
                && nav.getCurrentDestination().getId() == R.id.tripSummaryFragment;
        long id = requireArguments().getLong("tripId");
        binding.topBar.topTitle.setText(summary ? R.string.trip_summary : R.string.trip_detail);
        binding.topBar.backButton.setOnClickListener(button -> nav.navigateUp());
        binding.distanceHero.setVisibility(summary ? View.VISIBLE : View.GONE);
        binding.analysisCard.setVisibility(summary ? View.VISIBLE : View.GONE);
        binding.done.setVisibility(summary ? View.VISIBLE : View.GONE);
        binding.timeCard.setVisibility(summary ? View.GONE : View.VISIBLE);
        binding.deleteTrip.setVisibility(summary ? View.GONE : View.VISIBLE);
        binding.deleteTrip.setEnabled(false);
        if (summary) {
            observeAnalysis(id, nav);
        }
        binding.routeFrame.getLayoutParams().height = getResources().getDimensionPixelSize(
                summary ? R.dimen.trip_route_preview_height : R.dimen.trip_route_detail_height);

        TripHistoryViewModel model = new ViewModelProvider(this).get(TripHistoryViewModel.class);
        model.trip(id).observe(getViewLifecycleOwner(), trip -> {
            if (trip != null) {
                renderTrip(trip, summary);
                binding.deleteTrip.setEnabled(true);
            } else {
                binding.deleteTrip.setEnabled(false);
            }
        });
        model.points(id).observe(getViewLifecycleOwner(), route -> {
            points = route;
            requestMapIfNeeded();
            renderRoute();
        });
        model.deletion().observe(getViewLifecycleOwner(), success -> {
            if (success != null) {
                model.clearDeletion();
                if (success) {
                    nav.navigateUp();
                } else {
                    binding.deleteTrip.setEnabled(true);
                    Toast.makeText(requireContext(), R.string.trip_delete_error, Toast.LENGTH_SHORT).show();
                }
            }
        });
        binding.tripRouteMap.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> renderRoute());
        binding.done.setOnClickListener(button -> {
            if (!nav.popBackStack(R.id.trackingFragment, false)) {
                nav.navigate(R.id.trackingFragment, null, new NavOptions.Builder()
                        .setPopUpTo(R.id.tripSummaryFragment, true).setLaunchSingleTop(true).build());
            }
        });
        binding.deleteTrip.setOnClickListener(button -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.trip_delete_title).setMessage(R.string.trip_delete_message)
                .setNegativeButton(R.string.trip_cancel, null)
                .setPositiveButton(R.string.trip_delete, (dialog, which) -> {
                    binding.deleteTrip.setEnabled(false);
                    model.delete(id);
                }).show());
    }

    private void observeAnalysis(long id, NavController nav) {
        HealthViewModel model = new ViewModelProvider(this).get(HealthViewModel.class);
        var analysis = model.analysis(id);
        var running = model.running(id);
        Runnable render = () -> {
            var result = analysis.getValue();
            boolean loading = Boolean.TRUE.equals(running.getValue());
            boolean failed = !loading && (result == null || result.fallback);
            binding.analysisProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
            binding.analysisRetry.setVisibility(failed ? View.VISIBLE : View.GONE);
            if (loading || failed) {
                binding.analysisText.setText(loading ? R.string.health_loading
                        : result == null ? R.string.health_unavailable : R.string.health_fallback);
            } else {
                binding.analysisText.setText(result.summary);
            }
        };
        model.analyze(id, false);
        analysis.observe(getViewLifecycleOwner(), ignored -> render.run());
        running.observe(getViewLifecycleOwner(), ignored -> render.run());
        binding.analysisRetry.setOnClickListener(button -> model.analyze(id, true));
        binding.analysisDashboard.setOnClickListener(button -> nav.navigate(R.id.healthFragment, null,
                new NavOptions.Builder().setPopUpTo(R.id.tripSummaryFragment, true)
                        .setLaunchSingleTop(true).build()));
    }

    @Override
    public void onResume() {
        super.onResume();
        requestMapIfNeeded();
    }

    @Override
    public void onDestroyView() {
        routeLayer.clear();
        map = null;
        binding = null;
        fitted = false;
        mapRequested = false;
        points = Collections.emptyList();
        super.onDestroyView();
    }

    private void renderTrip(Trip trip, boolean summary) {
        String distance = TripText.distance(requireContext(), trip.distanceKm);
        String duration = TripText.duration(trip.durationSec);
        String average = TripText.speed(requireContext(), trip.avgSpeedKmh);
        String max = TripText.speed(requireContext(), trip.maxSpeedKmh);

        if (summary) {
            binding.totalDistance.setText(distance);
            metric(binding.metricLabel1, binding.metricValue1, R.string.tracking_duration, duration);
            metric(binding.metricLabel2, binding.metricValue2, R.string.tracking_average, average);
            metric(binding.metricLabel3, binding.metricValue3, R.string.trip_max, max);
            metric(binding.metricLabel4, binding.metricValue4, R.string.trip_new_odometer,
                    requireArguments().getString("odometer", ""));
        } else {
            metric(binding.metricLabel1, binding.metricValue1, R.string.tracking_distance, distance);
            metric(binding.metricLabel2, binding.metricValue2, R.string.tracking_duration, duration);
            metric(binding.metricLabel3, binding.metricValue3, R.string.tracking_average, average);
            metric(binding.metricLabel4, binding.metricValue4, R.string.trip_max, max);
            binding.startTime.setText(TripText.time(trip.startTime));
            binding.endTime.setText(trip.endTime == null ? "" : TripText.time(trip.endTime));
        }
    }

    private void requestMapIfNeeded() {
        if (binding == null || points.isEmpty() || mapRequested || getChildFragmentManager().isStateSaved()
                || !TrackingGateFragment.hasMapsKey(requireContext())
                || GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(requireContext())
                        != ConnectionResult.SUCCESS) {
            return;
        }
        mapRequested = true;
        SupportMapFragment fragment = (SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.trip_route_map);
        if (fragment == null) {
            fragment = SupportMapFragment.newInstance(new GoogleMapOptions().useViewLifecycleInFragment(true));
            getChildFragmentManager().beginTransaction()
                    .add(R.id.trip_route_map, fragment).commitNow();
        }
        FragmentTripOverviewBinding current = binding;
        fragment.getMapAsync(ready -> {
            if (current != binding) {
                return;
            }
            map = ready;
            boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                    == Configuration.UI_MODE_NIGHT_YES;
            map.setMapStyle(dark ? MapStyleOptions.loadRawResourceStyle(requireContext(),
                    R.raw.tracking_map_dark) : null);
            map.getUiSettings().setMapToolbarEnabled(false);
            renderRoute();
        });
    }

    private void renderRoute() {
        if (binding == null || map == null) {
            return;
        }
        binding.noRoute.setVisibility(points.isEmpty() ? View.VISIBLE : View.GONE);
        routeLayer.show(requireContext(), map, points);
        if (!fitted && !points.isEmpty() && binding.tripRouteMap.getWidth() > 0
                && binding.tripRouteMap.getHeight() > 0) {
            routeLayer.fit(map, binding.tripRouteMap, points);
            fitted = true;
        }
    }

    private static void metric(TextView label, TextView value, int title, String contents) {
        label.setText(title);
        value.setText(contents);
    }
}
