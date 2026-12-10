package com.motopulse.app.data;

import android.content.Context;
import android.content.SharedPreferences;

public final class GuestSession {
    private static final String PREFERENCES = "motopulse_session";
    private static final String GUEST_ACCEPTED = "guest_accepted";
    private final SharedPreferences preferences;

    public GuestSession(Context context) {
        preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
    }

    public boolean isAccepted() {
        return preferences.getBoolean(GUEST_ACCEPTED, false);
    }

    public void accept() {
        preferences.edit().putBoolean(GUEST_ACCEPTED, true).apply();
    }
}
