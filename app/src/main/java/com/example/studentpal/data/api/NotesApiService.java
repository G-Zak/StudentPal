package com.example.studentpal.data.api;

import com.example.studentpal.domain.model.CreateNoteRequest;
import com.example.studentpal.domain.model.DeleteNoteResponse;
import com.example.studentpal.domain.model.EnrolledCourseModel;
import com.example.studentpal.domain.model.NoteCreateResponse;
import com.example.studentpal.domain.model.NoteModel;
import com.example.studentpal.domain.model.NotesResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

public interface NotesApiService {
    @GET("api/v1/notes")
    Call<NotesResponse> getNotes(@Header("Authorization") String authorization);

    @GET("api/v1/notes/{id}")
    Call<NoteModel> getNote(@Header("Authorization") String authorization, @Path("id") String id);

    @GET("api/v1/progress")
    Call<List<EnrolledCourseModel>> getEnrolledCourses(@Header("Authorization") String authorization);

    @POST("api/v1/notes")
    Call<NoteCreateResponse> createNote(
            @Header("Authorization") String authorization,
            @Body CreateNoteRequest request
    );

    @PUT("api/v1/notes/{id}")
    Call<NoteModel> updateNote(
            @Header("Authorization") String authorization,
            @Path("id") String id,
            @Body CreateNoteRequest request
    );

    @DELETE("api/v1/notes/{id}")
    Call<DeleteNoteResponse> deleteNote(
            @Header("Authorization") String authorization,
            @Path("id") String id
    );
}