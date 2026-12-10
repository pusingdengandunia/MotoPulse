package com.motopulse.app.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.motopulse.app.R;
import com.motopulse.app.databinding.FragmentPrivacyBinding;

public final class PrivacyFragment extends Fragment {
    public PrivacyFragment() {
        super(R.layout.fragment_privacy);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        FragmentPrivacyBinding binding = FragmentPrivacyBinding.bind(view);
        binding.topBar.topTitle.setText(R.string.privacy);
        binding.topBar.backButton.setOnClickListener(button ->
                NavHostFragment.findNavController(this).navigateUp());
    }
}
