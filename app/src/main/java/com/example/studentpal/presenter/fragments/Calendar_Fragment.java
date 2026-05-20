package com.example.studentpal.presenter.fragments;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.BuildConfig;
import com.example.studentpal.R;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.libraries.places.api.Places;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class Calendar_Fragment extends Fragment implements OnMapReadyCallback {

    private static final String TAG = "CalendarFragment";
    private static final String PREFS_NAME = "StudentPalPrefs";
    private static final int SEARCH_RADIUS_METERS = 2000;
    private static final int MAX_RESULTS = 10;
    private static final long REFRESH_THROTTLE_MS = 60_000L;

    private GoogleMap googleMap;
    private RecyclerView nearbyRecyclerView;
    private NearbySpotsAdapter nearbySpotsAdapter;
    private final List<StudySpot> studySpots = new ArrayList<>();

    private final OkHttpClient httpClient = new OkHttpClient();
    private final ExecutorService networkExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private FusedLocationProviderClient fusedLocationProviderClient;
    private SharedPreferences sharedPreferences;
    private ActivityResultLauncher<String> locationPermissionLauncher;
    private boolean mapInitStarted = false;
    private long lastLoadedAtMs = 0L;

    public Calendar_Fragment() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        loadCurrentLocationAndPlaces();
                    } else {
                        showCityFallbackMap();
                    }
                }
        );
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_calendar, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        sharedPreferences = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        nearbyRecyclerView = view.findViewById(R.id.nearbyRecyclerView);
        nearbySpotsAdapter = new NearbySpotsAdapter(studySpots, this::openDirections);
        nearbyRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        nearbyRecyclerView.setAdapter(nearbySpotsAdapter);
    }

    @Override
    public void onResume() {
        super.onResume();
        ensureMapInitialized();

        if (googleMap == null) {
            return;
        }

        long now = System.currentTimeMillis();
        if (!studySpots.isEmpty() && (now - lastLoadedAtMs) < REFRESH_THROTTLE_MS) {
            return;
        }

        checkPermissionAndLoad();
    }

    private void ensureMapInitialized() {
        if (mapInitStarted) {
            return;
        }
        mapInitStarted = true;

        if (!Places.isInitialized()) {
            String mapsApiKey = BuildConfig.MAPS_API_KEY;
            if (mapsApiKey != null && !mapsApiKey.trim().isEmpty()) {
                Places.initialize(requireContext().getApplicationContext(), mapsApiKey.trim());
            }
        }

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.calendarMapHost);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        studySpots.clear();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        networkExecutor.shutdownNow();
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        googleMap.getUiSettings().setMapToolbarEnabled(true);
        googleMap.setInfoWindowAdapter(new StudySpotInfoWindowAdapter());
        googleMap.setOnInfoWindowClickListener(marker -> {
            Object tag = marker.getTag();
            if (tag instanceof StudySpot) {
                StudySpot spot = (StudySpot) tag;
                saveFavoriteSpot(spot);
                Toast.makeText(requireContext(), "Saved as favorite: " + spot.name, Toast.LENGTH_SHORT).show();
            }
        });

        checkPermissionAndLoad();
    }

    private void checkPermissionAndLoad() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            googleMap.setMyLocationEnabled(true);
            loadCurrentLocationAndPlaces();
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    private void loadCurrentLocationAndPlaces() {
        try {
            googleMap.getUiSettings().setAllGesturesEnabled(true);
            fusedLocationProviderClient.getLastLocation()
                    .addOnSuccessListener(location -> {
                        if (location == null) {
                            showCityFallbackMap();
                            return;
                        }
                        LatLng userLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                        googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(userLatLng, 13.5f));
                        fetchNearbyStudySpots(location);
                    })
                    .addOnFailureListener(error -> {
                        Log.e(TAG, "Failed to get location", error);
                        showCityFallbackMap();
                    });
        } catch (SecurityException secEx) {
            Log.e(TAG, "Location permission missing at runtime", secEx);
            showCityFallbackMap();
        }
    }

    private void fetchNearbyStudySpots(@NonNull Location userLocation) {
        String key = BuildConfig.MAPS_API_KEY;
        if (key == null || key.trim().isEmpty()) {
            Toast.makeText(requireContext(), "Missing MAPS_API_KEY in local.properties", Toast.LENGTH_LONG).show();
            return;
        }

        networkExecutor.execute(() -> {
            List<StudySpot> merged = new ArrayList<>();
            merged.addAll(fetchNearbyByType(userLocation, "library", key.trim()));
            merged.addAll(fetchNearbyByType(userLocation, "cafe", key.trim()));

            merged.sort(Comparator.comparingDouble(spot -> spot.distanceMeters));

            List<StudySpot> deduplicated = new ArrayList<>();
            Set<String> seenPlaceIds = new HashSet<>();
            for (StudySpot spot : merged) {
                if (spot.placeId == null || seenPlaceIds.add(spot.placeId)) {
                    deduplicated.add(spot);
                }
                if (deduplicated.size() >= MAX_RESULTS) {
                    break;
                }
            }

            mainHandler.post(() -> renderStudySpots(deduplicated));
        });
    }

    private List<StudySpot> fetchNearbyByType(@NonNull Location userLocation, @NonNull String type, @NonNull String key) {
        List<StudySpot> results = new ArrayList<>();
        String url = "https://maps.googleapis.com/maps/api/place/nearbysearch/json" +
                "?location=" + userLocation.getLatitude() + "," + userLocation.getLongitude() +
                "&radius=" + SEARCH_RADIUS_METERS +
                "&type=" + type +
                "&key=" + key;

        Request request = new Request.Builder().url(url).build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                Log.e(TAG, "Nearby search failed. Type=" + type + " code=" + response.code());
                return results;
            }

            JSONObject root = new JSONObject(response.body().string());
            JSONArray placesArray = root.optJSONArray("results");
            if (placesArray == null) {
                return results;
            }

            for (int i = 0; i < placesArray.length(); i++) {
                JSONObject item = placesArray.optJSONObject(i);
                if (item == null) {
                    continue;
                }

                JSONObject geometry = item.optJSONObject("geometry");
                JSONObject locationObj = geometry != null ? geometry.optJSONObject("location") : null;
                if (locationObj == null) {
                    continue;
                }

                double lat = locationObj.optDouble("lat", Double.NaN);
                double lng = locationObj.optDouble("lng", Double.NaN);
                if (Double.isNaN(lat) || Double.isNaN(lng)) {
                    continue;
                }

                float[] distance = new float[1];
                Location.distanceBetween(userLocation.getLatitude(), userLocation.getLongitude(), lat, lng, distance);

                StudySpot spot = new StudySpot();
                spot.placeId = item.optString("place_id", null);
                spot.name = item.optString("name", "Unnamed place");
                spot.rating = (float) item.optDouble("rating", 0.0);
                spot.distanceMeters = distance[0];
                spot.latitude = lat;
                spot.longitude = lng;
                spot.type = type;

                results.add(spot);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error fetching nearby places for type=" + type, e);
        }

        return results;
    }

    private void renderStudySpots(@NonNull List<StudySpot> spots) {
        if (googleMap == null) {
            return;
        }

        studySpots.clear();
        studySpots.addAll(spots);
        nearbySpotsAdapter.notifyDataSetChanged();

        googleMap.clear();
        for (StudySpot spot : studySpots) {
            LatLng latLng = new LatLng(spot.latitude, spot.longitude);
            Marker marker = googleMap.addMarker(new MarkerOptions()
                    .position(latLng)
                    .title(spot.name)
                    .snippet((int) spot.distanceMeters + "m away • Rating " + spot.rating)
                    .icon(createMarkerIcon(spot.type)));
            if (marker != null) {
                marker.setTag(spot);
            }
        }

        lastLoadedAtMs = System.currentTimeMillis();
    }

    private void showCityFallbackMap() {
        String city = sharedPreferences.getString("user_city", "Your city");

        networkExecutor.execute(() -> {
            LatLng fallbackLatLng = geocodeCity(city);
            List<StudySpot> fallbackSpots = buildFallbackSpots(fallbackLatLng);

            mainHandler.post(() -> {
                if (googleMap == null) {
                    return;
                }
                googleMap.clear();
                googleMap.getUiSettings().setAllGesturesEnabled(false);
                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(fallbackLatLng, 12f));
                googleMap.addMarker(new MarkerOptions().position(fallbackLatLng).title(city + " (Location permission denied)"));
                renderStudySpots(fallbackSpots);
            });
        });
    }

    private LatLng geocodeCity(@Nullable String city) {
        if (city == null || city.trim().isEmpty()) {
            return new LatLng(36.8065, 10.1815);
        }

        try {
            Geocoder geocoder = new Geocoder(requireContext(), Locale.getDefault());
            List<Address> addresses = geocoder.getFromLocationName(city, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                return new LatLng(address.getLatitude(), address.getLongitude());
            }
        } catch (IOException e) {
            Log.e(TAG, "Geocoder lookup failed for city=" + city, e);
        }

        return new LatLng(36.8065, 10.1815);
    }

    private List<StudySpot> buildFallbackSpots(@NonNull LatLng cityCenter) {
        List<StudySpot> spots = new ArrayList<>();

        spots.add(StudySpot.fallback("City Library", 4.6f, 450f, cityCenter.latitude + 0.004, cityCenter.longitude + 0.003, "library"));
        spots.add(StudySpot.fallback("WiFi Cafe Hub", 4.4f, 900f, cityCenter.latitude - 0.003, cityCenter.longitude + 0.005, "cafe"));
        spots.add(StudySpot.fallback("Downtown Coworking", 4.7f, 1300f, cityCenter.latitude + 0.006, cityCenter.longitude - 0.004, "coworking"));

        Collections.sort(spots, Comparator.comparingDouble(spot -> spot.distanceMeters));
        return spots;
    }

    private BitmapDescriptor createMarkerIcon(@Nullable String type) {
        int size = (int) (48 * requireContext().getResources().getDisplayMetrics().density);
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        Paint circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        circlePaint.setColor("library".equals(type) ? Color.parseColor("#2E7D32") : Color.parseColor("#6D4C41"));
        canvas.drawCircle(size / 2f, size / 2f, size / 2.2f, circlePaint);

        Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        iconPaint.setColor(Color.WHITE);
        iconPaint.setTextAlign(Paint.Align.CENTER);
        iconPaint.setTextSize(size * 0.48f);
        String icon = "library".equals(type) ? "📚" : "☕";
        canvas.drawText(icon, size / 2f, size * 0.66f, iconPaint);

        return BitmapDescriptorFactory.fromBitmap(bitmap);
    }

    private void openDirections(@NonNull StudySpot spot) {
        Uri navUri = Uri.parse("google.navigation:q=" + spot.latitude + "," + spot.longitude + "&mode=w");
        Intent intent = new Intent(Intent.ACTION_VIEW, navUri);
        intent.setPackage("com.google.android.apps.maps");

        if (intent.resolveActivity(requireContext().getPackageManager()) != null) {
            startActivity(intent);
            return;
        }

        Uri webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + spot.latitude + "," + spot.longitude);
        startActivity(new Intent(Intent.ACTION_VIEW, webUri));
    }

    private void saveFavoriteSpot(@NonNull StudySpot spot) {
        Set<String> favorites = new HashSet<>(sharedPreferences.getStringSet("favorite_study_spots", new HashSet<>()));
        favorites.add(spot.name + "|" + spot.latitude + "|" + spot.longitude + "|" + spot.type);
        sharedPreferences.edit().putStringSet("favorite_study_spots", favorites).apply();
    }

    private class StudySpotInfoWindowAdapter implements GoogleMap.InfoWindowAdapter {

        @Override
        public View getInfoWindow(@NonNull Marker marker) {
            return null;
        }

        @Override
        public View getInfoContents(@NonNull Marker marker) {
            View view = LayoutInflater.from(requireContext()).inflate(R.layout.item_map_info_window, null, false);
            TextView infoTitle = view.findViewById(R.id.infoTitle);
            TextView infoSubtitle = view.findViewById(R.id.infoSubtitle);
            TextView infoStudyButton = view.findViewById(R.id.infoStudyButton);

            Object tag = marker.getTag();
            if (tag instanceof StudySpot) {
                StudySpot spot = (StudySpot) tag;
                infoTitle.setText(spot.name);
                infoSubtitle.setText((int) spot.distanceMeters + "m away • Rating " + spot.rating);
            } else {
                infoTitle.setText(marker.getTitle());
                infoSubtitle.setText(marker.getSnippet());
            }
            infoStudyButton.setText("Study here (tap card)");
            return view;
        }
    }

    private static class StudySpot {
        String placeId;
        String name;
        float rating;
        float distanceMeters;
        double latitude;
        double longitude;
        String type;

        static StudySpot fallback(String name, float rating, float distanceMeters, double lat, double lng, String type) {
            StudySpot spot = new StudySpot();
            spot.name = name;
            spot.rating = rating;
            spot.distanceMeters = distanceMeters;
            spot.latitude = lat;
            spot.longitude = lng;
            spot.type = type;
            return spot;
        }
    }

    private static class NearbySpotsAdapter extends RecyclerView.Adapter<NearbySpotsAdapter.SpotViewHolder> {

        interface OnDirectionsClickListener {
            void onDirectionsClick(StudySpot spot);
        }

        private final List<StudySpot> items;
        private final OnDirectionsClickListener onDirectionsClickListener;

        NearbySpotsAdapter(List<StudySpot> items, OnDirectionsClickListener listener) {
            this.items = items;
            this.onDirectionsClickListener = listener;
        }

        @NonNull
        @Override
        public SpotViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View itemView = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_study_spot, parent, false);
            return new SpotViewHolder(itemView);
        }

        @Override
        public void onBindViewHolder(@NonNull SpotViewHolder holder, int position) {
            StudySpot spot = items.get(position);
            holder.spotName.setText(spot.name);
            holder.spotDistance.setText((int) spot.distanceMeters + " m away");
            holder.spotRating.setRating(spot.rating > 0 ? spot.rating : 0f);
            holder.spotDirectionsButton.setOnClickListener(v -> onDirectionsClickListener.onDirectionsClick(spot));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class SpotViewHolder extends RecyclerView.ViewHolder {
            final TextView spotName;
            final TextView spotDistance;
            final RatingBar spotRating;
            final View spotDirectionsButton;

            SpotViewHolder(@NonNull View itemView) {
                super(itemView);
                spotName = itemView.findViewById(R.id.spotName);
                spotDistance = itemView.findViewById(R.id.spotDistance);
                spotRating = itemView.findViewById(R.id.spotRating);
                spotDirectionsButton = itemView.findViewById(R.id.spotDirectionsButton);
            }
        }
    }
}
