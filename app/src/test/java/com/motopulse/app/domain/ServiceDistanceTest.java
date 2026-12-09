package com.motopulse.app.domain;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public final class ServiceDistanceTest {
    private static final double TOLERANCE = 0.000001;

    @Test
    public void usesInitialOdometerWhenComponentHasNoService() {
        assertEquals(480.25, ServiceDistance.sinceService(12480.25, 12000, null), TOLERANCE);
    }

    @Test
    public void usesEachComponentsLastServiceOdometer() {
        assertEquals(880, ServiceDistance.sinceService(12480, 10000, 11600.0), TOLERANCE);
        assertEquals(280, ServiceDistance.sinceService(12480, 10000, 12200.0), TOLERANCE);
    }

    @Test
    public void recordingServiceAtCurrentOdometerResetsDistance() {
        assertEquals(0, ServiceDistance.sinceService(12480, 10000, 12480.0), TOLERANCE);
    }

    @Test
    public void manualCorrectionBelowAnchorClampsDistanceToZero() {
        assertEquals(0, ServiceDistance.sinceService(11500, 10000, 11600.0), TOLERANCE);
        assertEquals(0, ServiceDistance.sinceService(9500, 10000, null), TOLERANCE);
    }
}
