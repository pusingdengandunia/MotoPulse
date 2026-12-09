package com.motopulse.app.ui;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.motopulse.app.R;
import com.motopulse.app.databinding.ActivityMainBinding;

import java.util.Locale;

public final class MainActivity extends AppCompatActivity {
    @Override
    protected void attachBaseContext(Context newBase) {
        Configuration localized = new Configuration(newBase.getResources().getConfiguration());
        Locale indonesian = Locale.forLanguageTag("id-ID");
        localized.setLocale(indonesian);
        // Material's date picker also formats accessible day labels via the process locale.
        Locale.setDefault(indonesian);
        super.attachBaseContext(newBase.createConfigurationContext(localized));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        boolean light = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                != Configuration.UI_MODE_NIGHT_YES;
        var bars = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        bars.setAppearanceLightStatusBars(light);
        bars.setAppearanceLightNavigationBars(light);

        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            var safe = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(binding.getRoot());

        NavHostFragment host = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host);
        if (host == null) {
            throw new IllegalStateException("Navigation host is missing");
        }
        NavController controller = host.getNavController();
        NavigationUI.setupWithNavController(binding.bottomNavigation, controller);
        controller.addOnDestinationChangedListener((ignored, destination, args) -> {
            int id = destination.getId();
            boolean mainTab = id == R.id.trackingFragment || id == R.id.healthFragment
                    || id == R.id.mechanicFragment || id == R.id.garageFragment;
            binding.navigationContainer.setVisibility(mainTab ? View.VISIBLE : View.GONE);
        });
    }
}
