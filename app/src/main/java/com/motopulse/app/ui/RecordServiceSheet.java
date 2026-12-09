package com.motopulse.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.motopulse.app.R;
import com.motopulse.app.databinding.SheetRecordServiceBinding;
import com.motopulse.app.domain.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.EnumSet;

public final class RecordServiceSheet extends BottomSheetDialogFragment {
    private static final String DATE_STATE = "serviceDate";
    private static final String DATE_PICKER_TAG = "serviceDatePicker";
    private LocalDate date;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        return SheetRecordServiceBinding.inflate(inflater, container, false).getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SheetRecordServiceBinding binding = SheetRecordServiceBinding.bind(view);
        date = savedInstanceState == null ? LocalDate.now()
                : LocalDate.ofEpochDay(savedInstanceState.getLong(DATE_STATE));
        binding.dateButton.setText(GarageText.date(date));
        binding.closeButton.setOnClickListener(button -> dismiss());

        var restoredPicker = getChildFragmentManager().findFragmentByTag(DATE_PICKER_TAG);
        if (restoredPicker instanceof MaterialDatePicker<?> picker) {
            picker.clearOnPositiveButtonClickListeners();
            picker.addOnPositiveButtonClickListener(value -> selectDate((Long) value, binding));
        }
        binding.dateButton.setOnClickListener(button -> {
            if (getChildFragmentManager().findFragmentByTag(DATE_PICKER_TAG) != null) {
                return;
            }
            long endOfToday = LocalDate.now().plusDays(1).atStartOfDay()
                    .toInstant(ZoneOffset.UTC).minusMillis(1).toEpochMilli();
            CalendarConstraints constraints = new CalendarConstraints.Builder()
                    .setValidator(DateValidatorPointBackward.before(endOfToday))
                    .build();
            MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                    .setTitleText(R.string.service_date)
                    .setSelection(date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
                    .setCalendarConstraints(constraints)
                    .build();
            picker.addOnPositiveButtonClickListener(value -> selectDate(value, binding));
            picker.show(getChildFragmentManager(), DATE_PICKER_TAG);
        });

        GarageViewModel model = new ViewModelProvider(this).get(GarageViewModel.class);
        model.saveState().observe(getViewLifecycleOwner(), state -> {
            boolean saving = state == GarageViewModel.SaveState.SAVING;
            binding.saveButton.setEnabled(!saving);
            binding.closeButton.setEnabled(!saving);
            setCancelable(!saving);
            if (state == GarageViewModel.SaveState.SAVED) {
                dismiss();
            } else if (state == GarageViewModel.SaveState.BEFORE_LAST_SERVICE) {
                showError(binding, R.string.error_service_before_latest);
            } else if (state == GarageViewModel.SaveState.FAILED) {
                showError(binding, R.string.error_save);
            }
        });
        binding.saveButton.setOnClickListener(button -> {
            EnumSet<Component> components = EnumSet.noneOf(Component.class);
            if (binding.engineOil.isChecked()) {
                components.add(Component.ENGINE_OIL);
            }
            if (binding.brakePads.isChecked()) {
                components.add(Component.BRAKE_PADS);
            }
            if (binding.drive.isChecked()) {
                components.add(Component.DRIVE);
            }
            if (binding.tires.isChecked()) {
                components.add(Component.TIRES);
            }
            if (components.isEmpty()) {
                showError(binding, R.string.error_components);
            } else if (date.isAfter(LocalDate.now())) {
                showError(binding, R.string.error_service_date);
            } else {
                binding.error.setVisibility(View.GONE);
                model.recordService(components, date);
            }
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(DATE_STATE, date.toEpochDay());
    }

    private void selectDate(long utcMillis, SheetRecordServiceBinding binding) {
        date = Instant.ofEpochMilli(utcMillis).atOffset(ZoneOffset.UTC).toLocalDate();
        binding.dateButton.setText(GarageText.date(date));
    }

    private void showError(SheetRecordServiceBinding binding, int message) {
        binding.error.setText(message);
        binding.error.setVisibility(View.VISIBLE);
    }
}
