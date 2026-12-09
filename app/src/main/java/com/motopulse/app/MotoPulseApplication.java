package com.motopulse.app;

import android.app.Application;

import com.motopulse.app.util.ThemePreferences;

public final class MotoPulseApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        ThemePreferences.read(this).apply("startup");
    }
}
