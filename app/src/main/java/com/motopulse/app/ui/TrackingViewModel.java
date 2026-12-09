package com.motopulse.app.ui;

import android.hardware.GeomagneticField;
import android.location.Location;
import android.os.SystemClock;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.motopulse.app.domain.Heading;
import com.motopulse.app.util.Constants;

import java.util.concurrent.TimeUnit;

public final class TrackingViewModel extends ViewModel {
    private final Heading heading = new Heading();
    private final MutableLiveData<Position> position = new MutableLiveData<>();
    private final MutableLiveData<Boolean> following = new MutableLiveData<>(true);
    private Location fix;
    private Float compassHeading;
    private float declination;

    public LiveData<Position> position() {
        return position;
    }

    public LiveData<Boolean> following() {
        return following;
    }

    public void setFollowing(boolean follow) {
        if (isFollowing() != follow) {
            following.setValue(follow);
        }
    }

    public boolean isFollowing() {
        return Boolean.TRUE.equals(following.getValue());
    }

    public void onLocation(Location location) {
        if (!location.hasAccuracy() || !Float.isFinite(location.getAccuracy())
                || location.getAccuracy() > Constants.GPS_MAX_ACCURACY_METERS
                || ageMillis(location) >= Constants.GPS_FIX_MAX_AGE_MILLIS
                || (fix != null && location.getElapsedRealtimeNanos() <= fix.getElapsedRealtimeNanos())) {
            return;
        }
        fix = location;
        declination = new GeomagneticField((float) fix.getLatitude(), (float) fix.getLongitude(),
                (float) fix.getAltitude(), fix.getTime()).getDeclination();
        publishPosition();
    }

    public void onCompassHeading(float degrees) {
        compassHeading = degrees;
        publishPosition();
    }

    public long millisUntilFixExpires() {
        return fix == null ? 0L : Math.max(0L, Constants.GPS_FIX_MAX_AGE_MILLIS - ageMillis(fix));
    }

    public void clearFix() {
        if (fix != null) {
            fix = null;
            position.setValue(null);
        }
    }

    private void publishPosition() {
        if (fix == null) {
            return;
        }
        float speedKmh = fix.hasSpeed() ? fix.getSpeed() * Constants.METERS_PER_SECOND_TO_KMH : 0f;
        Float gpsBearing = fix.hasBearing() ? fix.getBearing() : null;
        Float trueCompassHeading = compassHeading == null ? null : compassHeading + declination;
        heading.update(speedKmh, gpsBearing, trueCompassHeading);
        position.setValue(new Position(fix.getLatitude(), fix.getLongitude(), heading.getDegrees()));
    }

    private static long ageMillis(Location location) {
        return TimeUnit.NANOSECONDS.toMillis(
                Math.max(0L, SystemClock.elapsedRealtimeNanos() - location.getElapsedRealtimeNanos()));
    }

    public record Position(double latitude, double longitude, Float headingDegrees) {
    }
}
