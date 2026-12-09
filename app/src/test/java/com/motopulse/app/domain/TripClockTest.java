package com.motopulse.app.domain;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public final class TripClockTest {
    @Test
    public void pauseFreezesElapsedAndResumePreservesSubseconds() {
        TripClock clock = new TripClock(0, TripStatus.ACTIVE, 1000);
        clock.pause(2750);
        assertEquals(1, clock.elapsedSeconds(12000));
        clock.resume(12000);
        assertEquals(2, clock.elapsedSeconds(12250));
    }

    @Test
    public void recoveryOfActiveTripExcludesTimeSinceLastCheckpoint() {
        TripClock clock = new TripClock(15, TripStatus.ACTIVE, 400000);
        assertEquals(15, clock.elapsedSeconds(400000));
        assertEquals(18, clock.elapsedSeconds(403000));
    }

    @Test
    public void recoveryOfPausedTripStaysPausedUntilResume() {
        TripClock clock = new TripClock(15, TripStatus.PAUSED, 400000);
        assertEquals(15, clock.elapsedSeconds(420000));
        clock.resume(420000);
        assertEquals(17, clock.elapsedSeconds(422000));
    }
}
