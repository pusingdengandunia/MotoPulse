package com.motopulse.app.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.motopulse.app.R;
import com.motopulse.app.data.TrackPoint;
import com.motopulse.app.data.Trip;
import com.motopulse.app.databinding.FragmentTripHistoryBinding;
import com.motopulse.app.databinding.ItemTripGroupBinding;
import com.motopulse.app.databinding.ItemTripHistoryBinding;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TripHistoryFragment extends Fragment {
    private List<Trip> trips = Collections.emptyList();
    private final Map<Long, List<TrackPoint>> routes = new HashMap<>();

    public TripHistoryFragment() {
        super(R.layout.fragment_trip_history);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        FragmentTripHistoryBinding binding = FragmentTripHistoryBinding.bind(view);
        NavController nav = NavHostFragment.findNavController(this);
        binding.topBar.topTitle.setText(R.string.trip_history);
        binding.topBar.backButton.setOnClickListener(button -> nav.navigateUp());
        binding.goTracking.setOnClickListener(button -> {
            if (!nav.popBackStack(R.id.trackingFragment, false)) {
                nav.navigate(R.id.trackingFragment, null,
                        new NavOptions.Builder().setLaunchSingleTop(true).build());
            }
        });
        TripHistoryViewModel model = new ViewModelProvider(this).get(TripHistoryViewModel.class);
        model.trips().observe(getViewLifecycleOwner(), data -> {
            trips = data;
            render(binding, nav);
        });
        model.historyRoutes().observe(getViewLifecycleOwner(), points -> {
            routes.clear();
            for (TrackPoint point : points) {
                routes.computeIfAbsent(point.tripId, ignored -> new ArrayList<>()).add(point);
            }
            render(binding, nav);
        });
    }

    private void render(FragmentTripHistoryBinding binding, NavController nav) {
        binding.tripGroups.removeAllViews();
        binding.emptyHistory.setVisibility(trips.isEmpty() ? View.VISIBLE : View.GONE);
        LocalDate currentDate = null;
        ItemTripGroupBinding group = null;
        for (Trip trip : trips) {
            LocalDate date = TripText.date(trip.startTime);
            if (!date.equals(currentDate)) {
                currentDate = date;
                group = ItemTripGroupBinding.inflate(getLayoutInflater(), binding.tripGroups, false);
                group.groupDate.setText(TripText.heading(requireContext(), date));
                binding.tripGroups.addView(group.getRoot());
            }
            ItemTripHistoryBinding row = ItemTripHistoryBinding.inflate(getLayoutInflater(), group.groupRows, false);
            row.tripDivider.setVisibility(group.groupRows.getChildCount() == 0 ? View.GONE : View.VISIBLE);
            row.distance.setText(TripText.distance(requireContext(), trip.distanceKm));
            row.metrics.setText(getString(R.string.trip_history_metrics, TripText.duration(trip.durationSec),
                    TripText.speed(requireContext(), trip.avgSpeedKmh)));
            row.time.setText(TripText.time(trip.endTime == null ? trip.startTime : trip.endTime));
            row.thumbnail.show(routes.getOrDefault(trip.id, Collections.emptyList()));
            row.tripRow.setOnClickListener(button -> {
                Bundle args = new Bundle();
                args.putLong("tripId", trip.id);
                nav.navigate(R.id.tripDetailFragment, args);
            });
            group.groupRows.addView(row.getRoot());
        }
    }
}
