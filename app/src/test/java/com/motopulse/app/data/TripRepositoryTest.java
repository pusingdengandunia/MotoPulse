package com.motopulse.app.data;

import android.app.Application;

import androidx.room.Room;

import com.motopulse.app.domain.MotorcycleType;
import com.motopulse.app.domain.TripStatus;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE, application = Application.class)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public final class TripRepositoryTest {
    private MotoPulseDatabase db;
    private TripRepository repository;

    @Before
    public void setUp() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(),
                MotoPulseDatabase.class).allowMainThreadQueries().build();
        repository = new TripRepository(db);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void recoversActiveAndPausedCheckpointsWithSavedRoute() {
        seedMotorcycle();
        long id = repository.start(1000).id;
        repository.checkpoint(trip(id, 0.2, TripStatus.ACTIVE), Collections.singletonList(point(id)));
        assertEquals(TripStatus.ACTIVE, repository.recover(id).status);
        repository.checkpoint(trip(id, 0.2, TripStatus.PAUSED), Collections.emptyList());
        Trip paused = repository.recover(id);
        assertEquals(TripStatus.PAUSED, paused.status);
        assertEquals(15, paused.durationSec);
        assertEquals(0.2, paused.distanceKm, 0.00001);
        assertEquals(1, repository.loadPoints(id).size());
    }

    @Test
    public void finishCommitsRoundedDistanceAndOdometerOnlyOnce() {
        seedMotorcycle();
        long id = repository.start(1000).id;
        Trip result = trip(id, 1.235, TripStatus.FINISHED);
        assertEquals(101.24, repository.finish(result, Collections.singletonList(point(id))), 0.00001);
        Trip stored = db.tripDao().loadTrip(id);
        assertEquals(TripStatus.FINISHED, stored.status);
        assertEquals(1.24, stored.distanceKm, 0.00001);
        assertEquals(1, repository.loadPoints(id).size());
        assertNull(repository.recover(id));
        assertNull(repository.finish(result, Collections.singletonList(point(id))));
        assertEquals(101.24, db.garageDao().loadMotorcycle(Motorcycle.ACTIVE_ID).currentOdometerKm, 0.00001);
        assertEquals(1, repository.loadPoints(id).size());
    }

    @Test
    public void finishRollsBackTripAndPointsIfOdometerCannotBeUpdated() {
        long id = db.tripDao().upsertTrip(trip(0, 0, TripStatus.ACTIVE));
        assertThrows(IllegalStateException.class, () ->
                repository.finish(trip(id, 1.235, TripStatus.FINISHED),
                        Collections.singletonList(point(id))));
        assertEquals(TripStatus.ACTIVE, db.tripDao().loadTrip(id).status);
        assertEquals(0, repository.loadPoints(id).size());
    }

    private void seedMotorcycle() {
        db.garageDao().upsertMotorcycle(new Motorcycle(Motorcycle.ACTIVE_ID, "Vario",
                MotorcycleType.AUTOMATIC, 100, 100));
    }

    private static Trip trip(long id, double distance, TripStatus status) {
        return new Trip(id, 1000, status == TripStatus.FINISHED ? 16000L : null,
                distance, 15, 0, 0, status);
    }

    private static TrackPoint point(long id) {
        return new TrackPoint(0, id, -7, 112, 5, 4, 90, 2000, 0);
    }
}
