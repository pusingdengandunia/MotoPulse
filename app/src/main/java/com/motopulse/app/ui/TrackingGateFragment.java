package com.motopulse.app.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;

import com.motopulse.app.R;

public final class TrackingGateFragment extends PlaceholderFragment {
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        NavController nav = NavHostFragment.findNavController(this);
        GarageViewModel model = new ViewModelProvider(requireActivity()).get(GarageViewModel.class);
        model.motorcycle().observe(getViewLifecycleOwner(), motorcycle -> {
            NavDestination destination = nav.getCurrentDestination();
            if (motorcycle == null && destination != null && destination.getId() == R.id.trackingFragment) {
                nav.navigate(R.id.motorcycleProfileFragment);
            }
        });
    }
}
