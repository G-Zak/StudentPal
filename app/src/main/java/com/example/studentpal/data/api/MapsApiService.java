package com.example.studentpal.data.api;

import com.example.studentpal.data.api.models.PlaceResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface MapsApiService {
    @GET("api/v1/maps/nearby")
    Call<List<PlaceResponse>> nearby(@Query("lat") double lat, @Query("lng") double lng, @Query("category") String category);

    @GET("api/v1/maps/directions")
    Call<PlaceResponse> directions(@Query("placeId") String placeId);
}
