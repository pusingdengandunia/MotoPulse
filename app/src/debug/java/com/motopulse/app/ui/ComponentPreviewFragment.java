package com.motopulse.app.ui;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.motopulse.app.R;
import com.motopulse.app.databinding.FragmentComponentPreviewBinding;
import com.motopulse.app.databinding.ItemThemePreviewBinding;

public final class ComponentPreviewFragment extends Fragment {
    public ComponentPreviewFragment() {
        super(R.layout.fragment_component_preview);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        FragmentComponentPreviewBinding binding = FragmentComponentPreviewBinding.bind(view);
        binding.topBar.topTitle.setText(R.string.component_preview);
        binding.topBar.backButton.setOnClickListener(button ->
                NavHostFragment.findNavController(this).navigateUp());

        addSample(binding, Configuration.UI_MODE_NIGHT_NO, R.string.theme_light);
        addSample(binding, Configuration.UI_MODE_NIGHT_YES, R.string.theme_dark);
    }

    private void addSample(FragmentComponentPreviewBinding binding, int nightMode,
            @StringRes int title) {
        Context context = requireContext();
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | nightMode;
        Context themed = new ContextThemeWrapper(context.createConfigurationContext(config),
                R.style.Theme_MotoPulse);
        LayoutInflater inflater = getLayoutInflater().cloneInContext(themed);
        ItemThemePreviewBinding sample = ItemThemePreviewBinding.inflate(inflater, binding.themeSamples, false);
        sample.sampleTopBar.topTitle.setText(title);
        sample.statusChip.statusLabel.setText(R.string.preview_gps);
        sample.serviceRow.component.setText(R.string.component_oil);
        sample.serviceRow.date.setText(R.string.preview_date);
        sample.serviceRow.odometer.setText(getString(R.string.km_format, getString(R.string.preview_odometer)));
        binding.themeSamples.addView(sample.getRoot());
    }
}
