package com.motopulse.app.data;

import android.Manifest;
import android.app.Application;
import android.app.NotificationManager;

import androidx.room.Room;

import com.motopulse.app.domain.Component;
import com.motopulse.app.domain.MotorcycleType;
import com.motopulse.app.domain.TripStatus;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = Application.class)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public final class HealthRepositoryTest {
    @Test
    public void offlineFallbackPersistsAndServiceRearmsTheAlert() {
        Application app = RuntimeEnvironment.getApplication();
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        MotoPulseDatabase database = Room.inMemoryDatabaseBuilder(app, MotoPulseDatabase.class)
                .allowMainThreadQueries().build();
        try {
            GarageRepository garage = new GarageRepository(database);
            garage.saveMotorcycle("Honda Vario", MotorcycleType.AUTOMATIC, 0);
            garage.saveMotorcycle("Honda Vario", MotorcycleType.AUTOMATIC, 2250);
            TripRepository trips = new TripRepository(database);
            long first = finishTrip(trips, 1000);
            HealthRepository repository = new HealthRepository(app, database, input -> {
                throw new IOException("offline");
            });
            repository.analyzeTrip(first, false, null);

            ComponentStateDao states = database.componentStateDao();
            assertTrue(states.loadAnalysis(first).fallback);
            ComponentState oil = states.load(Component.ENGINE_OIL);
            assertEquals(10, oil.healthPercent);
            assertEquals(250, oil.remainingKm, 0);
            assertEquals(0, oil.notifiedServiceId);
            assertNotNull(app.getSystemService(NotificationManager.class).getNotificationChannel("service_reminders"));

            repository.analyzeTrip(first, true, null);
            assertEquals(0, states.load(Component.ENGINE_OIL).notifiedServiceId);
            assertEquals(GarageRepository.ServiceResult.SAVED,
                    garage.recordService(EnumSet.of(Component.ENGINE_OIL), LocalDate.now()));
            assertNull(states.load(Component.ENGINE_OIL));

            garage.saveMotorcycle("Honda Vario", MotorcycleType.AUTOMATIC, 4500);
            long second = finishTrip(trips, 3000);
            repository.analyzeTrip(second, false, null);
            assertEquals(database.garageDao().latestService(Component.ENGINE_OIL).id,
                    states.load(Component.ENGINE_OIL).notifiedServiceId);
        } finally {
            database.close();
        }
    }

    private static long finishTrip(TripRepository repository, long start) {
        Trip trip = repository.start(start);
        repository.finish(new Trip(trip.id, start, start + 1000, 0, 1, 0, 0, TripStatus.FINISHED),
                Collections.emptyList());
        return trip.id;
    }
}

