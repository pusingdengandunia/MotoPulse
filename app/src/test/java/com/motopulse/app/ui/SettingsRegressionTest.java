package com.motopulse.app.ui;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ContextThemeWrapper;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.navigation.fragment.NavHostFragment;
import androidx.lifecycle.MutableLiveData;

import com.motopulse.app.R;
import com.motopulse.app.databinding.FragmentSettingsBinding;
import com.motopulse.app.data.Trip;
import com.motopulse.app.domain.TripStatus;
import com.motopulse.app.service.TripRuntime;
import com.motopulse.app.util.ThemePreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public final class SettingsRegressionTest {
    @Test
    public void pocketSwitchMeasuresWithTextDisabledInBothThemes() {
        for (int mode : new int[]{Configuration.UI_MODE_NIGHT_NO, Configuration.UI_MODE_NIGHT_YES}) {
            Context app = RuntimeEnvironment.getApplication();
            Configuration config = new Configuration(app.getResources().getConfiguration());
            config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | mode;
            Context themed = new ContextThemeWrapper(app.createConfigurationContext(config),
                    R.style.Theme_MotoPulse);
            FragmentSettingsBinding binding = FragmentSettingsBinding.inflate(LayoutInflater.from(themed));
            var toggle = binding.pocketModeSwitch;
            assertFalse(toggle.getShowText());
            assertNotNull(toggle.getTextOn());
            assertNotNull(toggle.getTextOff());
            toggle.setChecked(true);
            binding.getRoot().measure(View.MeasureSpec.makeMeasureSpec(480, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.EXACTLY));
            assertEquals(ContextCompat.getColor(themed, R.color.colorAccent),
                    toggle.getTrackTintList().getColorForState(toggle.getDrawableState(), 0));
            toggle.setChecked(false);
            toggle.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        }
    }

    @Test
    public void threeThemeSelectionsReachAppCompatOnTheMainQueue() {
        Context context = RuntimeEnvironment.getApplication();
        try {
            assertTheme(context, ThemePreferences.DARK, AppCompatDelegate.MODE_NIGHT_YES);
            assertTheme(context, ThemePreferences.LIGHT, AppCompatDelegate.MODE_NIGHT_NO);
            assertTheme(context, ThemePreferences.AUTOMATIC, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        } finally {
            ThemePreferences.AUTOMATIC.select(context);
            shadowOf(Looper.getMainLooper()).idle();
        }
    }

    @Test
    public void choosingDarkFromSettingsRestoresDestinationAndActiveTripState() {
        Context app = RuntimeEnvironment.getApplication();
        ThemePreferences.LIGHT.select(app);
        shadowOf(Looper.getMainLooper()).idle();
        var runtime = (MutableLiveData<TripRuntime.State>) TripRuntime.state();
        var recording = new TripRuntime.State(
                new Trip(42, 100, null, 1, 60, 60, 60, TripStatus.ACTIVE), Collections.emptyList(), 0);
        runtime.setValue(recording);
        try (var activity = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity original = activity.get();
            var host = (NavHostFragment) original.getSupportFragmentManager().findFragmentById(R.id.nav_host);
            assertNotNull(host);
            assertEquals(R.id.loginFragment, host.getNavController().getCurrentDestination().getId());
            assertNotNull(original.findViewById(R.id.continue_as_guest));
            original.findViewById(R.id.continue_as_guest).performClick();
            host.getChildFragmentManager().executePendingTransactions();
            assertEquals(R.id.mainNavigation, host.getNavController().getGraph().getId());
            host.getNavController().navigate(R.id.settingsFragment);
            host.getChildFragmentManager().executePendingTransactions();
            var dark = original.findViewById(R.id.theme_dark);
            assertNotNull(dark);
            assertEquals(Configuration.UI_MODE_NIGHT_NO, original.getResources()
                    .getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK);
            dark.performClick();
            shadowOf(Looper.getMainLooper()).idle();

            MainActivity replacement = activity.get();
            assertNotSame(original, replacement);
            assertEquals(Configuration.UI_MODE_NIGHT_YES, replacement.getResources()
                    .getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK);
            var restored = (NavHostFragment) replacement.getSupportFragmentManager()
                    .findFragmentById(R.id.nav_host);
            assertNotNull(restored);
            assertNotNull(restored.getNavController().getCurrentDestination());
            assertEquals(R.id.settingsFragment, restored.getNavController().getCurrentDestination().getId());
            assertNotNull(replacement.findViewById(R.id.pocket_mode_switch));
            assertSame(recording, TripRuntime.state().getValue());
        } finally {
            runtime.setValue(null);
            ThemePreferences.AUTOMATIC.select(app);
            shadowOf(Looper.getMainLooper()).idle();
        }
    }

    private static void assertTheme(Context context, ThemePreferences theme, int expected) {
        theme.select(context);
        assertEquals(theme, ThemePreferences.read(context));
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals(expected, AppCompatDelegate.getDefaultNightMode());
    }
}

