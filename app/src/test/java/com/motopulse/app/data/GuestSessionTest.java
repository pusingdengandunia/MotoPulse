package com.motopulse.app.data;

import android.app.Application;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = Application.class)
public final class GuestSessionTest {
    @Test
    public void freshInstallRequiresChoosingGuest() {
        assertFalse(new GuestSession(RuntimeEnvironment.getApplication()).isAccepted());
    }

    @Test
    public void acceptingGuestIsIdempotentAndReusedByNewSessionInstance() {
        var app = RuntimeEnvironment.getApplication();
        var session = new GuestSession(app);
        session.accept();
        session.accept();
        assertTrue(new GuestSession(app).isAccepted());
    }
}
