package com.motopulse.app.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.appcompat.app.AppCompatDelegate;

public enum ThemePreferences {
    AUTOMATIC("automatic", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
    LIGHT("light", AppCompatDelegate.MODE_NIGHT_NO),
    DARK("dark", AppCompatDelegate.MODE_NIGHT_YES);

    private static final String SETTINGS_FILE = "motopulse_settings";
    private static final String THEME_KEY = "theme";
    private static final String POCKET_MODE_KEY = "pocket_mode";
    private static int automaticNightMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;

    private final String storedValue;
    private final int nightMode;

    ThemePreferences(String storedValue, int nightMode) {
        this.storedValue = storedValue;
        this.nightMode = nightMode;
    }

    public static ThemePreferences read(Context context) {
        String saved = preferences(context).getString(THEME_KEY, AUTOMATIC.storedValue);
        for (ThemePreferences theme : values()) {
            if (theme.storedValue.equals(saved)) {
                return theme;
            }
        }
        return AUTOMATIC;
    }

    public void select(Context context) {
        Context application = context.getApplicationContext();
        preferences(application).edit().putString(THEME_KEY, storedValue).apply();
        // Let the toggle finish dispatching its checked-state callbacks before recreating the UI.
        new Handler(Looper.getMainLooper()).post(() -> read(application).apply("settings"));
    }

    public void apply(String caller) {
        int requested = this == AUTOMATIC ? automaticNightMode : nightMode;
        int previous = AppCompatDelegate.getDefaultNightMode();
        Log.i("MotoPulse", "event=setDefaultNightMode caller=" + caller + " preference=" + storedValue
                + " mode=" + requested + " previous=" + previous);
        AppCompatDelegate.setDefaultNightMode(requested);
    }

    public static boolean automaticThemeMatches(boolean dark) {
        return automaticNightMode == sensorNightMode(dark);
    }

    public static void applyAutomaticTheme(boolean dark) {
        automaticNightMode = sensorNightMode(dark);
        AUTOMATIC.apply("light_sensor");
    }

    private static int sensorNightMode(boolean dark) {
        return dark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
    }

    public static boolean pocketModeEnabled(Context context) {
        return preferences(context).getBoolean(POCKET_MODE_KEY, true);
    }

    public static void setPocketModeEnabled(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(POCKET_MODE_KEY, enabled).apply();
    }

    public static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(SETTINGS_FILE, Context.MODE_PRIVATE);
    }
}
