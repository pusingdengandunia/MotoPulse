package com.motopulse.app.ui;

import java.util.Objects;

final class SensorHold<T> {
    private final long durationMillis;
    private T candidate;
    private long startedAt;

    SensorHold(long durationMillis) {
        this.durationMillis = durationMillis;
    }

    boolean update(T value, long now) {
        if (Objects.equals(value, candidate)) {
            return false;
        }
        candidate = value;
        startedAt = now;
        return true;
    }

    long remaining(long now) {
        return candidate == null ? 0 : Math.max(0, durationMillis - (now - startedAt));
    }

    T ready(long now) {
        return remaining(now) == 0 ? candidate : null;
    }

    void reset() {
        candidate = null;
    }
}
