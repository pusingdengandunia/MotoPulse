package com.motopulse.app.ui;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.motopulse.app.R;
import com.motopulse.app.data.GeminiRequestException;
import com.motopulse.app.data.MechanicRepository;
import com.motopulse.app.data.Motorcycle;
import com.motopulse.app.data.MotoPulseDatabase;
import com.motopulse.app.data.Trip;
import com.motopulse.app.domain.ChatMessage;
import com.motopulse.app.domain.ChatReply;
import com.motopulse.app.service.TripRuntime;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

public final class MechanicViewModel extends AndroidViewModel {
    private static final Pattern WORKSHOP_TOPIC = Pattern.compile(
            "\\b(rem|kampas|cakram|kelistrikan|aki|korslet\\w*|busi|bahan bakar|bensin|tangki|injektor|karburator)\\b",
            Pattern.CASE_INSENSITIVE);

    enum Status { READY, LOADING, ERROR }

    private final MotoPulseDatabase database;
    private final MechanicRepository repository;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final List<ChatMessage> transcript = new ArrayList<>();
    private final List<ChatMessage> completed = new ArrayList<>();
    private ChatMessage pending;
    private int errorMessage = R.string.mechanic_error;
    private final MutableLiveData<Status> status = new MutableLiveData<>(Status.READY);
    private final MutableLiveData<List<ChatMessage>> messages =
            new MutableLiveData<>(Collections.emptyList());
    private final LiveData<Trip> unfinished;

    public MechanicViewModel(@NonNull Application application) {
        super(application);
        database = MotoPulseDatabase.getInstance(application);
        repository = new MechanicRepository(database);
        unfinished = database.tripDao().observeUnfinished();
    }

    LiveData<Motorcycle> motorcycle() { return database.garageDao().observeMotorcycle(Motorcycle.ACTIVE_ID); }
    LiveData<Trip> latestTrip() { return database.tripDao().observeLatestFinished(); }
    LiveData<Trip> unfinished() { return unfinished; }
    LiveData<Status> status() { return status; }
    LiveData<List<ChatMessage>> messages() { return messages; }
    int errorMessage() { return errorMessage; }

    boolean tripLocked() {
        return !unfinished.isInitialized() || unfinished.getValue() != null || TripRuntime.isEngaged();
    }

    boolean send(String text) {
        String question = text.trim();
        if (tripLocked() || status.getValue() == Status.LOADING || question.isEmpty()) {
            return false;
        }
        pending = new ChatMessage(true, question);
        transcript.add(pending);
        publishTranscript();
        request();
        return true;
    }

    void retry() {
        if (!tripLocked() && status.getValue() == Status.ERROR && pending != null) {
            request();
        }
    }

    private void request() {
        ChatMessage question = pending;
        List<ChatMessage> context = new ArrayList<>(completed);
        context.add(question);
        status.setValue(Status.LOADING);
        executor.execute(() -> {
            try {
                ChatMessage reply = new ChatMessage(false, displayReply(question.text(), repository.answer(context)));
                main.post(() -> {
                    completed.add(question);
                    completed.add(reply);
                    transcript.add(reply);
                    pending = null;
                    publishTranscript();
                    status.setValue(Status.READY);
                });
            } catch (GeminiRequestException exception) {
                String http = exception.httpCode() == 0 ? "none" : Integer.toString(exception.httpCode());
                fail(http, exception.getMessage(), errorFor(exception.kind()));
            } catch (IOException | RuntimeException exception) {
                fail("none", "local chat preparation failed", R.string.mechanic_error);
            }
        });
    }

    private void fail(String http, String description, int message) {
        Log.w("MotoPulse", "event=mechanic_chat_failed http=" + http + " reason=" + description);
        main.post(() -> {
            errorMessage = message;
            status.setValue(Status.ERROR);
        });
    }

    private static int errorFor(GeminiRequestException.Kind kind) {
        return switch (kind) {
            case QUOTA -> R.string.mechanic_error_quota;
            case TIMEOUT -> R.string.mechanic_error_timeout;
            case CONNECTION -> R.string.mechanic_error_connection;
            case ACCESS, MODEL -> R.string.mechanic_error_access;
            default -> R.string.mechanic_error;
        };
    }

    private String displayReply(String question, ChatReply reply) {
        if (WORKSHOP_TOPIC.matcher(question).find() || WORKSHOP_TOPIC.matcher(reply.text()).find()) {
            return reply.text() + "\n\n" + getApplication().getString(R.string.mechanic_workshop);
        }
        return reply.text();
    }

    private void publishTranscript() {
        messages.setValue(Collections.unmodifiableList(new ArrayList<>(transcript)));
    }

    @Override
    protected void onCleared() {
        executor.shutdownNow();
        main.removeCallbacksAndMessages(null);
    }
}
