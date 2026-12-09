package com.motopulse.app.ui;

import android.os.Bundle;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.motopulse.app.R;
import com.motopulse.app.data.Motorcycle;
import com.motopulse.app.databinding.FragmentMotorcycleProfileBinding;
import com.motopulse.app.domain.MotorcycleType;
import com.motopulse.app.util.Constants;

import java.util.regex.Pattern;

public final class MotorcycleProfileFragment extends Fragment {
    static final String EDIT_PROFILE = "editProfile";
    private static final String PREFILLED = "prefilled";
    private static final Pattern ODOMETER = Pattern.compile(
            "[0-9]+(?:[,.][0-9]{1," + Constants.ODOMETER_DECIMAL_PLACES + "})?");
    private boolean prefilled;

    public MotorcycleProfileFragment() {
        super(R.layout.fragment_motorcycle_profile);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        FragmentMotorcycleProfileBinding binding = FragmentMotorcycleProfileBinding.bind(view);
        NavController nav = NavHostFragment.findNavController(this);
        boolean editing = requireArguments().getBoolean(EDIT_PROFILE);
        prefilled = savedInstanceState != null && savedInstanceState.getBoolean(PREFILLED);
        binding.topBar.topTitle.setText(editing ? R.string.edit_profile : R.string.create_profile);
        binding.topBar.backButton.setOnClickListener(button -> closeForm(nav, false));
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        closeForm(nav, false);
                    }
                });
        if (editing) {
            binding.odometerInputLayout.setHint(getString(R.string.odometer_current));
        }

        GarageViewModel model = new ViewModelProvider(this).get(GarageViewModel.class);
        LiveData<Motorcycle> motorcycleData = new ViewModelProvider(requireActivity())
                .get(GarageViewModel.class).motorcycle();
        motorcycleData.observe(getViewLifecycleOwner(), motorcycle -> {
            if (editing && !prefilled && motorcycle != null) {
                binding.nameInput.setText(motorcycle.name);
                binding.typeGroup.check(switch (motorcycle.type) {
                    case AUTOMATIC -> R.id.type_automatic;
                    case UNDERBONE -> R.id.type_underbone;
                    case SPORT -> R.id.type_sport;
                });
                binding.odometerInput.setText(GarageText.kilometers(motorcycle.currentOdometerKm, false));
                prefilled = true;
            }
            if (motorcycle != null && model.saveState().getValue() == GarageViewModel.SaveState.SAVED) {
                closeForm(nav, true);
            }
        });
        model.saveState().observe(getViewLifecycleOwner(), state -> {
            binding.saveButton.setEnabled(state != GarageViewModel.SaveState.SAVING
                    && state != GarageViewModel.SaveState.SAVED);
            binding.saveError.setVisibility(state == GarageViewModel.SaveState.FAILED ? View.VISIBLE : View.GONE);
            if (state == GarageViewModel.SaveState.SAVED && motorcycleData.getValue() != null) {
                closeForm(nav, true);
            }
        });
        binding.saveButton.setOnClickListener(button -> {
            String name = String.valueOf(binding.nameInput.getText()).trim();
            int selected = binding.typeGroup.getCheckedRadioButtonId();
            MotorcycleType type = null;
            if (selected == R.id.type_automatic) {
                type = MotorcycleType.AUTOMATIC;
            } else if (selected == R.id.type_underbone) {
                type = MotorcycleType.UNDERBONE;
            } else if (selected == R.id.type_sport) {
                type = MotorcycleType.SPORT;
            }
            String input = String.valueOf(binding.odometerInput.getText()).trim();
            double odometer = ODOMETER.matcher(input).matches()
                    ? Double.parseDouble(input.replace(',', '.')) : Double.NaN;
            binding.nameInputLayout.setError(name.isEmpty() ? getString(R.string.error_name_required) : null);
            binding.typeError.setVisibility(type == null ? View.VISIBLE : View.GONE);
            binding.odometerInputLayout.setError(Double.isFinite(odometer) ? null : getString(R.string.error_odometer));
            if (!name.isEmpty() && type != null && Double.isFinite(odometer)) {
                model.saveMotorcycle(name, type, odometer);
            }
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(PREFILLED, prefilled);
    }

    private void closeForm(NavController nav, boolean saved) {
        if (nav.getCurrentDestination() == null || nav.getCurrentDestination().getId() != R.id.motorcycleProfileFragment) {
            return;
        }
        NavBackStackEntry previous = nav.getPreviousBackStackEntry();
        if (!saved && previous != null && previous.getDestination().getId() == R.id.trackingFragment) {
            NavOptions options = new NavOptions.Builder().setPopUpTo(R.id.trackingFragment, false).build();
            nav.navigate(R.id.garageFragment, null, options);
        } else {
            nav.navigateUp();
        }
    }
}
