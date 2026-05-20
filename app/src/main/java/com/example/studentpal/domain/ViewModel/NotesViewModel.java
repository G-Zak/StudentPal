package com.example.studentpal.domain.ViewModel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.studentpal.data.api.NotesApiClient;
import com.example.studentpal.data.api.NotesApiService;
import com.example.studentpal.data.repository.FirestoreNotesRepository;
import com.example.studentpal.domain.model.NoteModel;
import com.example.studentpal.domain.model.NotesResponse;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NotesViewModel extends ViewModel {

    public interface ActionCallback {
        void onSuccess();
        void onError(@NonNull String message);
    }

    private final NotesApiService apiService = NotesApiClient.service();
    private final FirestoreNotesRepository firestoreRepo = new FirestoreNotesRepository();
    private final MutableLiveData<List<NoteModel>> notes = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>();
    private final MutableLiveData<String> message = new MutableLiveData<>(null);

    public LiveData<List<NoteModel>> getNotes() { return notes; }
    public LiveData<Boolean> getLoading() { return loading; }
    public LiveData<String> getMessage() { return message; }

    public void refreshNotes() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            message.postValue("Sign in to load your notes");
            notes.postValue(new ArrayList<>());
            loading.postValue(false);
            return;
        }

        loading.postValue(true);
        // Try Firestore first (always reliable)
        firestoreRepo.loadNotes(new FirestoreNotesRepository.LoadCallback() {
            @Override
            public void onSuccess(@NonNull List<NoteModel> noteList) {
                loading.postValue(false);
                notes.postValue(noteList);
                // Also try to sync from backend in background (non-blocking)
                tryBackendSync(user);
            }

            @Override
            public void onError(@NonNull String error) {
                loading.postValue(false);
                notes.postValue(new ArrayList<>());
                message.postValue(error);
            }
        });
    }

    private void tryBackendSync(FirebaseUser user) {
        user.getIdToken(false)
                .addOnSuccessListener(tokenResult -> {
                    if (tokenResult.getToken() == null) return;
                    apiService.getNotes("Bearer " + tokenResult.getToken())
                            .enqueue(new Callback<NotesResponse>() {
                                @Override
                                public void onResponse(@NonNull Call<NotesResponse> call,
                                                       @NonNull Response<NotesResponse> response) {
                                    // Backend sync is optional - do not update UI from here
                                    // Firestore is the source of truth
                                }

                                @Override
                                public void onFailure(@NonNull Call<NotesResponse> call, @NonNull Throwable t) {
                                    // Backend unavailable — that's OK, Firestore is primary
                                }
                            });
                });
    }

    public void deleteNote(@NonNull String noteId, @NonNull ActionCallback callback) {
        // Delete from Firestore
        firestoreRepo.deleteNote(noteId, new FirestoreNotesRepository.DeleteCallback() {
            @Override
            public void onSuccess() {
                callback.onSuccess();
            }

            @Override
            public void onError(@NonNull String error) {
                callback.onError(error);
            }
        });
    }

    public void publishMessage(@NonNull String value) {
        message.postValue(value);
    }
}
