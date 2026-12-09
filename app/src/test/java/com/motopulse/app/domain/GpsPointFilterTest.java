package com.motopulse.app.domain;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public final class GpsPointFilterTest {
    @Test
    public void filtersAccuracyDriftAndReportedStop() {
        GpsPointFilter filter = new GpsPointFilter();
        assertNull(filter.accept(fix(0, 25.1f, 2f, 1000)));
        assertEquals(0, filter.accept(fix(0, 25f, 2f, 2000)).meters(), 0);
        assertNull(filter.accept(fix(0.00001, 5, 2f, 3000)));
        assertNull(filter.accept(fix(0.00010, 5, 0f, 4000)));
        assertEquals(11.12, filter.accept(fix(0.00010, 5, 2f, 5000)).meters(), 0.02);
    }

    @Test
    public void estimatesUnavailableSpeedAndSkipsOutOfOrderSamples() {
        GpsPointFilter filter = new GpsPointFilter();
        assertNull(filter.accept(fix(0, 5, null, 1000)));
        assertNotNull(filter.accept(fix(0.00005, 5, null, 3000)));
        assertNull(filter.accept(fix(0.001, 5, 2f, 2000)));
    }

    @Test
    public void afterPauseUsesNewAnchorWithoutAddingGap() {
        GpsPointFilter filter = new GpsPointFilter();
        filter.accept(fix(0, 5, 2f, 1000));
        filter.reset();
        assertEquals(0, filter.accept(fix(1, 5, 2f, 2000)).meters(), 0);
    }

    @Test
    public void calculatesDistanceAverageAndRoundHalfUp() {
        assertEquals(111.195, TripDistance.meters(0, 0, 0.001, 0), 0.01);
        assertEquals(50, TripDistance.averageSpeedKmh(1, 72), 0.001);
        assertEquals(0, TripDistance.averageSpeedKmh(1, 0), 0);
        assertEquals(1.24, TripDistance.roundKilometers(1.235), 0.001);
    }

    private static GpsPointFilter.Fix fix(double lat, float accuracy, Float speed, long time) {
        return new GpsPointFilter.Fix(lat, 0, accuracy, speed, time);
    }
}
