package com.motopulse.app.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.motopulse.app.R;
import com.motopulse.app.databinding.FragmentGuestLoginBinding;

public final class GuestLoginFragment extends Fragment {
    public GuestLoginFragment() {
        super(R.layout.fragment_guest_login);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        FragmentGuestLoginBinding binding = FragmentGuestLoginBinding.bind(view);
        binding.continueAsGuest.setOnClickListener(button -> ((MainActivity) requireActivity()).continueAsGuest());
    }
}
