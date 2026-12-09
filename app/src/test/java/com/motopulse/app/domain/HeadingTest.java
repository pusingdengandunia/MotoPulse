package com.motopulse.app.domain;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public final class HeadingTest {
    private static final float TOLERANCE = 0.001f;

    @Test
    public void usesCompassBelowThresholdAndGpsAtThreshold() {
        Heading stopped = new Heading();
        stopped.update(4.99f, 20f, 90f);
        assertEquals(90f, stopped.getDegrees(), TOLERANCE);
        Heading moving = new Heading();
        moving.update(5f, 20f, 90f);
        assertEquals(20f, moving.getDegrees(), TOLERANCE);
    }

    @Test
    public void smoothsAcrossNorthOnShortestArc() {
        Heading heading = new Heading();
        heading.update(0f, null, 350f);
        heading.update(5f, 10f, null);
        assertTrue(heading.getDegrees() > 350f);
        heading.update(5f, 10f, null);
        heading.update(5f, 10f, null);
        assertTrue(heading.getDegrees() < 10f);
    }

    @Test
    public void holdsLastHeadingWhenRequiredSourceIsUnavailable() {
        Heading heading = new Heading();
        heading.update(10f, null, 60f);
        assertNull(heading.getDegrees());
        heading.update(0f, null, 180f);
        heading.update(10f, null, 60f);
        assertEquals(180f, heading.getDegrees(), TOLERANCE);
    }
}
