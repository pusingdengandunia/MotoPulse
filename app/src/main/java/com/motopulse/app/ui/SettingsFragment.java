package com.motopulse.app.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.motopulse.app.BuildConfig;
import com.motopulse.app.R;
import com.motopulse.app.databinding.FragmentSettingsBinding;
import com.motopulse.app.util.ThemePreferences;

public final class SettingsFragment extends Fragment {
    public SettingsFragment() {
        super(R.layout.fragment_settings);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        FragmentSettingsBinding binding = FragmentSettingsBinding.bind(view);
        NavController nav = NavHostFragment.findNavController(this);
        binding.topBar.topTitle.setText(R.string.settings);
        binding.topBar.backButton.setOnClickListener(button -> nav.navigateUp());

        binding.themeOptions.check(switch (ThemePreferences.read(requireContext())) {
            case AUTOMATIC -> R.id.theme_automatic;
            case LIGHT -> R.id.theme_light;
            case DARK -> R.id.theme_dark;
        });
        binding.themeOptions.addOnButtonCheckedListener((group, id, isChecked) -> {
            if (!isChecked) {
                return;
            }
            ThemePreferences selected = ThemePreferences.AUTOMATIC;
            if (id == R.id.theme_light) {
                selected = ThemePreferences.LIGHT;
            } else if (id == R.id.theme_dark) {
                selected = ThemePreferences.DARK;
            }
            selected.select(requireContext());
        });

        binding.pocketModeSwitch.setChecked(ThemePreferences.pocketModeEnabled(requireContext()));
        binding.pocketModeSwitch.setOnCheckedChangeListener((button, enabled) ->
                ThemePreferences.setPocketModeEnabled(requireContext(), enabled));
        binding.settingsVersion.setText(BuildConfig.VERSION_NAME);
        binding.privacyButton.setOnClickListener(button -> nav.navigate(R.id.privacyFragment));

        binding.foundationTools.inflateMenu(R.menu.foundation_tools);
        if (binding.foundationTools.getMenu().size() > 0) {
            binding.foundationTools.setVisibility(View.VISIBLE);
            binding.foundationTools.setNavigationItemSelectedListener(item -> {
                nav.navigate(item.getItemId());
                return true;
            });
        }
    }
}
