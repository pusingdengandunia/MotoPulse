package com.motopulse.app.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public enum ThemePreferences {
    AUTOMATIC("automatic", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
    LIGHT("light", AppCompatDelegate.MODE_NIGHT_NO),
    DARK("dark", AppCompatDelegate.MODE_NIGHT_YES);

    private static final String SETTINGS_FILE = "motopulse_settings";
    private static final String THEME_KEY = "theme";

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
        preferences(context).edit().putString(THEME_KEY, storedValue).apply();
        apply();
    }

    public void apply() {
        AppCompatDelegate.setDefaultNightMode(nightMode);
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(SETTINGS_FILE, Context.MODE_PRIVATE);
    }
}
