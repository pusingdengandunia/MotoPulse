package com.motopulse.app.domain;

import java.util.concurrent.TimeUnit;

/** Active elapsed time measured against a monotonic clock supplied by the caller. */
public final class TripClock {
    private long accumulatedMillis;
    private long activeSince;
    private boolean active;

    public TripClock(long savedSeconds, TripStatus status, long now) {
        accumulatedMillis = TimeUnit.SECONDS.toMillis(savedSeconds);
        active = status == TripStatus.ACTIVE;
        activeSince = now;
    }

    public void pause(long now) {
        accumulatedMillis = elapsedMillis(now);
        active = false;
    }

    public void resume(long now) {
        if (!active) {
            activeSince = now;
            active = true;
        }
    }

    public long elapsedSeconds(long now) {
        return TimeUnit.MILLISECONDS.toSeconds(elapsedMillis(now));
    }

    private long elapsedMillis(long now) {
        return accumulatedMillis + (active ? now - activeSince : 0);
    }
}
