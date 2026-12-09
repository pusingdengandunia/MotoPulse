package com.motopulse.app.ui;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.motopulse.app.R;
import com.motopulse.app.data.Motorcycle;
import com.motopulse.app.data.Trip;
import com.motopulse.app.databinding.FragmentMechanicBinding;
import com.motopulse.app.databinding.ItemMechanicMessageBinding;
import com.motopulse.app.domain.ChatMessage;
import com.motopulse.app.service.TripRuntime;

import java.util.List;

public final class MechanicFragment extends Fragment {
    private FragmentMechanicBinding binding;
    private MechanicViewModel model;
    private int rendered;
    private Motorcycle motorcycle;
    private Trip trip;
    private boolean locked;

    public MechanicFragment() {
        super(R.layout.fragment_mechanic);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentMechanicBinding.bind(view);
        model = new ViewModelProvider(requireActivity()).get(MechanicViewModel.class);
        var owner = getViewLifecycleOwner();
        model.motorcycle().observe(owner, value -> {
            motorcycle = value;
            renderContext();
        });
        model.latestTrip().observe(owner, value -> {
            trip = value;
            renderContext();
        });
        model.messages().observe(owner, this::renderMessages);
        model.status().observe(owner, ignored -> renderControls());
        model.unfinished().observe(owner, ignored -> renderControls());
        TripRuntime.state().observe(owner, ignored -> renderControls());
        TripRuntime.starting().observe(owner, ignored -> renderControls());
        binding.send.setOnClickListener(ignored -> sendInput());
        binding.input.setOnEditorActionListener((text, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEND) {
                return false;
            }
            sendInput();
            return true;
        });
        binding.brebet.setOnClickListener(ignored -> sendSuggestion(R.string.mechanic_brebet));
        binding.brakes.setOnClickListener(ignored -> sendSuggestion(R.string.mechanic_brakes));
        binding.oil.setOnClickListener(ignored -> sendSuggestion(R.string.mechanic_oil));
        binding.retry.setOnClickListener(ignored -> model.retry());
        renderControls();
    }

    private void sendInput() {
        if (model.send(binding.input.getText().toString())) {
            binding.input.getText().clear();
            dismissKeyboard();
        }
    }

    private void sendSuggestion(int label) {
        if (model.send(getString(label))) {
            dismissKeyboard();
        }
    }

    private void dismissKeyboard() {
        var controller = ViewCompat.getWindowInsetsController(binding.input);
        if (controller != null) {
            controller.hide(WindowInsetsCompat.Type.ime());
        }
        binding.input.clearFocus();
    }

    private void renderContext() {
        if (motorcycle == null) {
            binding.contextChip.setText(R.string.mechanic_no_profile);
            return;
        }
        String odometer = TripText.distance(requireContext(), motorcycle.currentOdometerKm);
        String latest = trip == null ? getString(R.string.mechanic_no_trip)
                : getString(R.string.mechanic_latest_trip, TripText.distance(requireContext(), trip.distanceKm));
        binding.contextChip.setText(getString(R.string.mechanic_context, motorcycle.name, odometer, latest));
    }

    private void renderMessages(List<ChatMessage> messages) {
        while (rendered < messages.size()) {
            ChatMessage message = messages.get(rendered++);
            ItemMechanicMessageBinding row = ItemMechanicMessageBinding.inflate(
                    getLayoutInflater(), binding.messages, false);
            row.messageLabel.setText(message.fromUser() ? R.string.mechanic_you : R.string.mechanic_title);
            row.messageText.setText(message.text());
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) row.getRoot().getLayoutParams();
            int gutter = getResources().getDimensionPixelSize(R.dimen.mechanic_bubble_gutter);
            if (message.fromUser()) {
                params.gravity = Gravity.END;
                params.setMarginStart(gutter);
                row.getRoot().setBackgroundResource(R.drawable.mechanic_user_bubble);
                int foreground = ContextCompat.getColor(requireContext(), R.color.colorOnAccent);
                row.messageLabel.setTextColor(foreground);
                row.messageText.setTextColor(foreground);
            } else {
                params.setMarginEnd(gutter);
            }
            row.getRoot().setLayoutParams(params);
            binding.messages.addView(row.getRoot());
        }
        scrollToLatest();
    }

    private void renderControls() {
        boolean block = model.tripLocked();
        if (block && !locked) {
            dismissKeyboard();
        }
        locked = block;
        MechanicViewModel.Status status = model.status().getValue();
        boolean loading = status == MechanicViewModel.Status.LOADING;
        boolean error = status == MechanicViewModel.Status.ERROR;
        binding.composer.setVisibility(block ? View.GONE : View.VISIBLE);
        binding.lockMessage.setVisibility(block && model.unfinished().isInitialized() ? View.VISIBLE : View.GONE);
        binding.send.setEnabled(!block && !loading);
        binding.input.setEnabled(!block && !loading);
        binding.brebet.setEnabled(!block && !loading);
        binding.brakes.setEnabled(!block && !loading);
        binding.oil.setEnabled(!block && !loading);
        binding.loading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.error.setVisibility(error ? View.VISIBLE : View.GONE);
        if (error) {
            binding.errorMessage.setText(model.errorMessage());
        }
        binding.retry.setEnabled(!block && error);
        if (loading || error) {
            scrollToLatest();
        }
    }

    private void scrollToLatest() {
        var scroll = binding.thread;
        scroll.post(() -> scroll.smoothScrollTo(0, scroll.getChildAt(0).getBottom()));
    }

    @Override
    public void onDestroyView() {
        binding = null;
        rendered = 0;
        locked = false;
        super.onDestroyView();
    }
}
