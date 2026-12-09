package com.motopulse.app.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;

import com.motopulse.app.R;
import com.motopulse.app.databinding.FragmentPlaceholderBinding;

public class PlaceholderFragment extends Fragment {
    public PlaceholderFragment() {
        super(R.layout.fragment_placeholder);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        FragmentPlaceholderBinding binding = FragmentPlaceholderBinding.bind(view);
        NavController nav = NavHostFragment.findNavController(this);
        NavDestination destination = nav.getCurrentDestination();
        if (destination != null) {
            int id = destination.getId();
            boolean tab = id == R.id.trackingFragment || id == R.id.healthFragment
                    || id == R.id.mechanicFragment;
            binding.topBar.topTitle.setText(destination.getLabel());
            binding.topBar.backButton.setVisibility(tab ? View.GONE : View.VISIBLE);
        }
        binding.topBar.backButton.setOnClickListener(button -> nav.navigateUp());
    }
}
