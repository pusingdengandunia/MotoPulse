package com.motopulse.app.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;

import com.motopulse.app.R;
import com.motopulse.app.data.ComponentState;
import com.motopulse.app.data.HealthAnalysis;
import com.motopulse.app.data.Motorcycle;
import com.motopulse.app.data.ServiceRecord;
import com.motopulse.app.databinding.FragmentHealthBinding;
import com.motopulse.app.databinding.ItemHealthComponentBinding;
import com.motopulse.app.domain.Component;
import com.motopulse.app.domain.HealthEstimate;
import com.motopulse.app.domain.MotorcycleType;
import com.motopulse.app.domain.ServiceDistance;
import com.motopulse.app.util.Constants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class HealthFragment extends Fragment {
    private FragmentHealthBinding binding;
    private final Map<Component, ItemHealthComponentBinding> rows = new EnumMap<>(Component.class);
    private Motorcycle motorcycle;
    private List<ServiceRecord> services = Collections.emptyList();
    private List<ComponentState> components = Collections.emptyList();
    private HealthAnalysis latest;
    private LiveData<Boolean> running;

    public HealthFragment() {
        super(R.layout.fragment_health);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentHealthBinding.bind(view);
        HealthViewModel model = new ViewModelProvider(this).get(HealthViewModel.class);
        for (Component component : Component.values()) {
            ItemHealthComponentBinding row = ItemHealthComponentBinding.inflate(getLayoutInflater(), binding.components, true);
            row.divider.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
            rows.put(component, row);
        }
        model.motorcycle().observe(getViewLifecycleOwner(), value -> {
            motorcycle = value;
            render();
        });
        model.history().observe(getViewLifecycleOwner(), value -> {
            services = value;
            render();
        });
        model.components().observe(getViewLifecycleOwner(), value -> {
            components = value;
            render();
        });
        model.latest().observe(getViewLifecycleOwner(), value -> {
            latest = value;
            if (running != null) {
                running.removeObservers(getViewLifecycleOwner());
            }
            running = value == null ? null : model.running(value.tripId);
            if (running != null) {
                running.observe(getViewLifecycleOwner(), ignored -> render());
            }
            render();
        });
        binding.retry.setOnClickListener(button -> {
            if (latest != null) {
                model.analyze(latest.tripId, true);
            }
        });
        binding.recordService.setOnClickListener(button -> {
            String tag = RecordServiceSheet.class.getSimpleName();
            if (getChildFragmentManager().findFragmentByTag(tag) == null) {
                new RecordServiceSheet().showNow(getChildFragmentManager(), tag);
            }
        });
    }

    private void render() {
        binding.empty.setVisibility(motorcycle == null ? View.VISIBLE : View.GONE);
        binding.dashboard.setVisibility(motorcycle == null ? View.GONE : View.VISIBLE);
        if (motorcycle == null) {
            binding.motorcycle.setText("");
            return;
        }
        binding.motorcycle.setText(motorcycle.name);
        binding.odometer.setText(TripText.distance(requireContext(), motorcycle.currentOdometerKm));
        boolean loading = running != null && Boolean.TRUE.equals(running.getValue());
        boolean fallback = latest != null && latest.fallback;
        if (loading || fallback || latest == null) {
            binding.advice.setText(loading ? R.string.health_loading
                    : fallback ? R.string.health_fallback : R.string.health_waiting);
        } else {
            binding.advice.setText(latest.summary);
        }
        binding.retry.setVisibility(fallback && !loading ? View.VISIBLE : View.GONE);

        List<String> critical = new ArrayList<>();
        for (Component component : Component.values()) {
            double distance = ServiceDistance.sinceService(motorcycle.currentOdometerKm,
                    motorcycle.baseOdometerKm, serviceOdometer(component));
            HealthEstimate estimate = HealthEstimate.local(distance,
                    Constants.serviceIntervalKm(motorcycle.type, component));
            for (ComponentState stored : components) {
                if (stored.component == component && Double.compare(stored.kmSinceService, distance) == 0) {
                    estimate = new HealthEstimate(stored.healthPercent, stored.remainingKm, stored.advice);
                    break;
                }
            }
            String name = getString(component == Component.DRIVE
                    ? motorcycle.type == MotorcycleType.AUTOMATIC ? R.string.health_drive_belt : R.string.health_drive_chain
                    : GarageText.componentLabel(component));
            if (estimate.status() == HealthEstimate.Status.CRITICAL) {
                critical.add(name);
            }
            renderRow(rows.get(component), component, name, estimate);
        }
        binding.warning.setVisibility(critical.isEmpty() ? View.GONE : View.VISIBLE);
        binding.warning.setText(getString(R.string.health_critical_components, String.join(", ", critical)));
    }

    private Double serviceOdometer(Component component) {
        for (ServiceRecord record : services) {
            if (record.component == component) {
                return record.odometerKm;
            }
        }
        return null;
    }

    private void renderRow(ItemHealthComponentBinding row, Component component, String name, HealthEstimate estimate) {
        int tone = switch (estimate.status()) {
            case GOOD -> R.color.colorStatusGood;
            case WARNING -> R.color.colorStatusWarn;
            case CRITICAL -> R.color.colorStatusCritical;
        };
        int status = switch (estimate.status()) {
            case GOOD -> R.string.health_good;
            case WARNING -> R.string.health_warning;
            case CRITICAL -> R.string.health_service_now;
        };
        int textTone = switch (estimate.status()) {
            case GOOD -> R.color.colorStatusGoodText;
            case WARNING -> R.color.colorStatusWarnText;
            case CRITICAL -> R.color.colorStatusCriticalText;
        };
        int textColor = ContextCompat.getColor(requireContext(), textTone);
        row.name.setText(name);
        row.percent.setText(getString(R.string.health_percent, estimate.percent()));
        row.percent.setTextColor(textColor);
        row.status.setText(status);
        row.status.setTextColor(textColor);
        row.progress.setIndicatorColor(ContextCompat.getColor(requireContext(), tone));
        row.progress.setProgressCompat(estimate.percent(), false);
        row.remaining.setText(getString(R.string.health_remaining,
                TripText.distance(requireContext(), estimate.remainingKm())));
        String advice = estimate.advice();
        if (component == Component.TIRES) {
            String lower = advice.toLowerCase(Locale.forLanguageTag("id"));
            if (!lower.contains("usia") || !lower.contains("kedalaman alur")) {
                advice = advice.isEmpty() ? getString(R.string.health_tire_advice)
                        : advice + " " + getString(R.string.health_tire_advice);
            }
        }
        row.advice.setText(advice);
        row.advice.setVisibility(advice.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        rows.clear();
        running = null;
        super.onDestroyView();
    }
}
