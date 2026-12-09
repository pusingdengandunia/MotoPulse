package com.motopulse.app.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.motopulse.app.data.MotoPulseDatabase;
import com.motopulse.app.data.TrackPoint;
import com.motopulse.app.data.Trip;
import com.motopulse.app.data.TripDao;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class TripHistoryViewModel extends AndroidViewModel {
    private final TripDao dao;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final MutableLiveData<Boolean> deletion = new MutableLiveData<>();
    private boolean deleting;

    public TripHistoryViewModel(@NonNull Application application) {
        super(application);
        dao = MotoPulseDatabase.getInstance(application).tripDao();
    }

    LiveData<List<Trip>> trips() { return dao.observeTrips(); }
    LiveData<List<TrackPoint>> historyRoutes() { return dao.observeFinishedTrackPoints(); }
    LiveData<Trip> trip(long id) { return dao.observeTrip(id); }
    LiveData<List<TrackPoint>> points(long id) { return dao.observeTrackPoints(id); }
    LiveData<Boolean> deletion() { return deletion; }

    void clearDeletion() {
        deleting = false;
        deletion.setValue(null);
    }

    void delete(long id) {
        if (deleting) {
            return;
        }
        deleting = true;
        worker.execute(() -> {
            try {
                deletion.postValue(dao.deleteFinished(id) > 0);
            } catch (RuntimeException exception) {
                deletion.postValue(false);
            }
        });
    }

    @Override
    protected void onCleared() {
        worker.shutdown();
    }
}
