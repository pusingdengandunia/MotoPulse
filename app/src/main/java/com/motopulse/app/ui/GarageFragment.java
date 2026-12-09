package com.motopulse.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.motopulse.app.R;
import com.motopulse.app.data.ServiceRecord;
import com.motopulse.app.databinding.FragmentGarageBinding;
import com.motopulse.app.databinding.ItemServiceRecordBinding;

import java.time.LocalDate;
import java.util.List;

public final class GarageFragment extends Fragment {
    public GarageFragment() {
        super(R.layout.fragment_garage);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        FragmentGarageBinding binding = FragmentGarageBinding.bind(view);
        NavController nav = NavHostFragment.findNavController(this);
        binding.historyButton.setOnClickListener(button -> nav.navigate(R.id.tripHistoryFragment));
        binding.settingsButton.setOnClickListener(button -> nav.navigate(R.id.settingsFragment));
        binding.createProfileButton.setOnClickListener(button -> nav.navigate(R.id.motorcycleProfileFragment));
        binding.editButton.setOnClickListener(button -> {
            Bundle args = new Bundle();
            args.putBoolean(MotorcycleProfileFragment.EDIT_PROFILE, true);
            nav.navigate(R.id.motorcycleProfileFragment, args);
        });
        binding.recordServiceButton.setOnClickListener(button -> {
            String tag = RecordServiceSheet.class.getSimpleName();
            if (getChildFragmentManager().findFragmentByTag(tag) == null) {
                new RecordServiceSheet().showNow(getChildFragmentManager(), tag);
            }
        });

        GarageViewModel model = new ViewModelProvider(this).get(GarageViewModel.class);
        model.motorcycle().observe(getViewLifecycleOwner(), motorcycle -> {
            binding.emptyState.setVisibility(motorcycle == null ? View.VISIBLE : View.GONE);
            binding.profileContent.setVisibility(motorcycle == null ? View.GONE : View.VISIBLE);
            binding.profileSummary.setVisibility(motorcycle == null ? View.GONE : View.VISIBLE);
            if (motorcycle != null) {
                binding.profileSummary.setText(getString(R.string.garage_profile_summary, motorcycle.name,
                        GarageText.kilometers(motorcycle.currentOdometerKm, true)));
                binding.motorcycleName.setText(motorcycle.name);
                binding.motorcycleType.setText(getString(R.string.type_format,
                        getString(GarageText.typeLabel(motorcycle.type))));
                binding.odometer.setText(GarageText.kilometers(motorcycle.currentOdometerKm, true));
            }
        });
        model.history().observe(getViewLifecycleOwner(), records -> showServiceHistory(binding, records));
    }

    private void showServiceHistory(FragmentGarageBinding binding, List<ServiceRecord> records) {
        binding.serviceRows.removeAllViews();
        binding.serviceEmpty.setVisibility(records.isEmpty() ? View.VISIBLE : View.GONE);
        binding.serviceCount.setText(getResources().getQuantityString(R.plurals.service_count,
                records.size(), records.size()));
        LayoutInflater inflater = getLayoutInflater();
        for (int index = 0; index < records.size(); index++) {
            ServiceRecord record = records.get(index);
            ItemServiceRecordBinding row = ItemServiceRecordBinding.inflate(inflater, binding.serviceRows, false);
            row.rowDivider.setVisibility(index == 0 ? View.GONE : View.VISIBLE);
            row.component.setText(GarageText.componentLabel(record.component));
            row.date.setText(GarageText.date(LocalDate.ofEpochDay(record.date)));
            row.odometer.setText(getString(R.string.km_format, GarageText.kilometers(record.odometerKm, true)));
            binding.serviceRows.addView(row.getRoot());
        }
    }
}
