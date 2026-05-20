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
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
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
import com.example.studentpal.domain.adapter.ExploreFeedAdapter;
import com.example.studentpal.domain.adapter.ExploreFeedAdapter.EventCard;
import com.example.studentpal.domain.adapter.ExploreFeedAdapter.EventItem;
import com.example.studentpal.domain.adapter.ExploreFeedAdapter.FeedItem;
import com.example.studentpal.domain.adapter.ExploreFeedAdapter.PlaceCard;
import com.example.studentpal.domain.adapter.ExploreFeedAdapter.PlaceItem;
import com.example.studentpal.presenter.activity.EventDetailActivity;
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
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class ExploreFragment extends Fragment implements OnMapReadyCallback {

    private static final String TAG = "ExploreFragment";
    private static final String PREFS_NAME = "StudentPalPrefs";
    private static final int SEARCH_RADIUS_METERS = 2000;
    private static final int MAX_RESULTS = 15;

    private GoogleMap googleMap;
    private RecyclerView listRecyclerView;
    private EditText searchInput;
    private ChipGroup filterChips;
    private ExploreFeedAdapter feedAdapter;
    private View mapLoadingProgress;

    private final List<PlaceCard> placeCards = new ArrayList<>();
    private final List<EventCard> eventCards = new ArrayList<>();

    private final OkHttpClient httpClient = new OkHttpClient();
    private final ExecutorService networkExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private FusedLocationProviderClient fusedLocationProviderClient;
    private SharedPreferences sharedPreferences;
    private ActivityResultLauncher<String> locationPermissionLauncher;
    private boolean mapInitStarted = false;
    private LatLng currentLatLng;
    private String currentCity;
    private String searchQuery = "";
    private int selectedFilterId = R.id.chipAll;

    public ExploreFragment() {}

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
                        loadNearbyEvents();
                    }
                }
        );

        getChildFragmentManager().setFragmentResultListener(
                AddEventBottomSheetDialogFragment.RESULT_KEY,
                this,
                (requestKey, bundle) -> {
                    if (bundle != null && bundle.getBoolean(AddEventBottomSheetDialogFragment.RESULT_SAVED, false)) {
                        loadCurrentLocationAndPlaces();
                    }
                }
        );
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_explore, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sharedPreferences = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        currentCity = sharedPreferences.getString("user_city", "Casablanca");
        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        listRecyclerView = view.findViewById(R.id.listRecyclerView);
        searchInput = view.findViewById(R.id.exploreSearchInput);
        filterChips = view.findViewById(R.id.filterChips);
        mapLoadingProgress = view.findViewById(R.id.mapLoadingProgress);

        feedAdapter = new ExploreFeedAdapter();
        feedAdapter.setCallbacks(new ExploreFeedAdapter.Callbacks() {
            @Override
            public void onDirectionsRequested(@NonNull PlaceCard placeCard) {
                openDirections(placeCard);
            }

            @Override
            public void onSaveSpotRequested(@NonNull PlaceCard placeCard) {
                saveFavoriteSpot(placeCard);
            }

            @Override
            public void onOpenEventRequested(@NonNull EventCard eventCard) {
                openEventDetails(eventCard);
            }

            @Override
            public void onSaveEventRequested(@NonNull EventCard eventCard) {
                saveEvent(eventCard);
            }
        });

        listRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        listRecyclerView.setAdapter(feedAdapter);

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.US) : "";
                applyFeedFilter();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        filterChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            selectedFilterId = checkedIds.isEmpty() ? R.id.chipAll : checkedIds.get(0);
            applyFeedFilter();
        });

        view.findViewById(R.id.fabMyLocation).setOnClickListener(v -> centerOnCurrentLocation());
        view.findViewById(R.id.fabAddEvent).setOnClickListener(v -> showAddEventSheet());

        // Initialize map immediately
        ensureMapInitialized();
        applyFeedFilter();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (googleMap != null) {
            checkPermissionAndLoad();
        }
    }

    private void ensureMapInitialized() {
        if (mapInitStarted) return;
        mapInitStarted = true;

        if (!Places.isInitialized()) {
            String mapsApiKey = BuildConfig.MAPS_API_KEY;
            if (mapsApiKey != null && !mapsApiKey.trim().isEmpty()) {
                Places.initialize(requireContext().getApplicationContext(), mapsApiKey.trim());
                android.util.Log.d(TAG, "Places API initialized");
            } else {
                android.util.Log.w(TAG, "MAPS_API_KEY is missing");
            }
        }

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.exploreMapHost);
        if (mapFragment != null) {
            android.util.Log.d(TAG, "Requesting map async");
            mapFragment.getMapAsync(this);
        } else {
            android.util.Log.e(TAG, "Map fragment not found in layout");
        }
    }

    @Override
    public void onDestroyView() {
        mapInitStarted = false;
        googleMap = null;
        super.onDestroyView();
        placeCards.clear();
        eventCards.clear();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        networkExecutor.shutdownNow();
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        
        // Hide loading indicator
        if (mapLoadingProgress != null) {
            mapLoadingProgress.setVisibility(View.GONE);
        }
        
        // Configure map UI
        googleMap.getUiSettings().setMapToolbarEnabled(true);
        googleMap.getUiSettings().setZoomControlsEnabled(true);
        googleMap.getUiSettings().setMyLocationButtonEnabled(false); // We have custom button
        googleMap.getUiSettings().setCompassEnabled(true);
        googleMap.getUiSettings().setAllGesturesEnabled(true);
        
        // Set map style
        try {
            googleMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);
            googleMap.setBuildingsEnabled(true);
            googleMap.setIndoorEnabled(true);
        } catch (Exception e) {
            Log.e(TAG, "Error setting map style", e);
        }
        
        googleMap.setInfoWindowAdapter(new ExploreInfoWindowAdapter());
        googleMap.setOnInfoWindowClickListener(marker -> {
            Object tag = marker.getTag();
            if (tag instanceof PlaceCard) {
                saveFavoriteSpot((PlaceCard) tag);
            } else if (tag instanceof EventCard) {
                openEventDetails((EventCard) tag);
            }
        });
        
        android.util.Log.d(TAG, "Map ready and configured successfully");
        Toast.makeText(requireContext(), "Map loaded", Toast.LENGTH_SHORT).show();
        checkPermissionAndLoad();
    }

    private void checkPermissionAndLoad() {
        if (googleMap == null) {
            android.util.Log.w(TAG, "Map not ready yet");
            return;
        }
        
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            try {
                googleMap.setMyLocationEnabled(true);
                android.util.Log.d(TAG, "My location enabled on map");
            } catch (SecurityException e) {
                android.util.Log.e(TAG, "Security exception enabling location", e);
            }
            loadCurrentLocationAndPlaces();
        } else {
            android.util.Log.d(TAG, "Requesting location permission");
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    private void loadCurrentLocationAndPlaces() {
        if (googleMap == null) {
            android.util.Log.w(TAG, "Map not ready for loading location");
            return;
        }
        
        try {
            googleMap.getUiSettings().setAllGesturesEnabled(true);
            android.util.Log.d(TAG, "Getting last location...");
            
            fusedLocationProviderClient.getLastLocation()
                    .addOnSuccessListener(location -> {
                        if (location != null) {
                            currentLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                            android.util.Log.d(TAG, "Location found: " + currentLatLng.latitude + ", " + currentLatLng.longitude);
                            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 14f));
                            Toast.makeText(requireContext(), "Location found", Toast.LENGTH_SHORT).show();
                            fetchNearbyStudySpots(location);
                        } else {
                            android.util.Log.w(TAG, "Location is null, using fallback");
                            Toast.makeText(requireContext(), "Using default location", Toast.LENGTH_SHORT).show();
                            showCityFallbackMap();
                        }
                        loadNearbyEvents();
                    })
                    .addOnFailureListener(error -> {
                        Log.e(TAG, "Failed to get location", error);
                        Toast.makeText(requireContext(), "Could not get location", Toast.LENGTH_SHORT).show();
                        showCityFallbackMap();
                        loadNearbyEvents();
                    });
        } catch (SecurityException secEx) {
            Log.e(TAG, "Location permission missing", secEx);
            Toast.makeText(requireContext(), "Location permission needed", Toast.LENGTH_SHORT).show();
            showCityFallbackMap();
            loadNearbyEvents();
        }
    }

    private void fetchNearbyStudySpots(@NonNull Location userLocation) {
        String key = BuildConfig.MAPS_API_KEY;
        if (key == null || key.trim().isEmpty()) {
            Toast.makeText(requireContext(), "Missing MAPS_API_KEY", Toast.LENGTH_LONG).show();
            return;
        }

        networkExecutor.execute(() -> {
            List<PlaceCard> merged = new ArrayList<>();
            merged.addAll(fetchNearbyByType(userLocation, "library", key.trim()));
            merged.addAll(fetchNearbyByType(userLocation, "cafe", key.trim()));
            merged.addAll(fetchNearbyByType(userLocation, "coworking_space", key.trim()));

            merged.sort(Comparator.comparingDouble(place -> place.distanceMeters));
            List<PlaceCard> deduped = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (PlaceCard place : merged) {
                if (place.placeId == null || seen.add(place.placeId)) {
                    deduped.add(place);
                }
                if (deduped.size() >= MAX_RESULTS) {
                    break;
                }
            }

            mainHandler.post(() -> {
                placeCards.clear();
                placeCards.addAll(deduped);
                applyFeedFilter();
                renderMarkers();
            });
        });
    }

    private List<PlaceCard> fetchNearbyByType(@NonNull Location userLocation, @NonNull String type, @NonNull String key) {
        List<PlaceCard> results = new ArrayList<>();
        String url = "https://maps.googleapis.com/maps/api/place/nearbysearch/json"
                + "?location=" + userLocation.getLatitude() + "," + userLocation.getLongitude()
                + "&radius=" + SEARCH_RADIUS_METERS
                + "&type=" + type
                + "&key=" + key;
        Request request = new Request.Builder().url(url).build();
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) return results;
            JSONObject root = new JSONObject(response.body().string());
            JSONArray arr = root.optJSONArray("results");
            if (arr == null) return results;

            for (int i = 0; i < arr.length(); i++) {
                JSONObject item = arr.optJSONObject(i);
                if (item == null) continue;
                JSONObject geometry = item.optJSONObject("geometry");
                JSONObject loc = geometry != null ? geometry.optJSONObject("location") : null;
                if (loc == null) continue;
                double lat = loc.optDouble("lat", Double.NaN);
                double lng = loc.optDouble("lng", Double.NaN);
                if (Double.isNaN(lat) || Double.isNaN(lng)) continue;

                float[] distance = new float[1];
                Location.distanceBetween(userLocation.getLatitude(), userLocation.getLongitude(), lat, lng, distance);
                String placeId = item.optString("place_id", item.optString("name", type) + "_" + i);
                String name = item.optString("name", "Unnamed");
                float rating = (float) item.optDouble("rating", 0.0);
                results.add(new PlaceCard(placeId, name, rating, distance[0], lat, lng, type));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error fetching nearby", e);
        }
        return results;
    }

    private void loadNearbyEvents() {
        String city = currentCity != null && !currentCity.trim().isEmpty()
                ? currentCity.trim()
                : sharedPreferences.getString("user_city", "Casablanca");

        FirebaseFirestore.getInstance().collection("events")
                .whereEqualTo("city", city)
                .whereGreaterThanOrEqualTo("date", new Timestamp(new Date()))
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<EventCard> loadedEvents = new ArrayList<>();
                    for (com.google.firebase.firestore.QueryDocumentSnapshot doc : snapshot) {
                        loadedEvents.add(mapEventDocument(doc));
                    }
                    eventCards.clear();
                    eventCards.addAll(loadedEvents);
                    applyFeedFilter();
                    renderMarkers();
                })
                .addOnFailureListener(error -> Log.w(TAG, "Failed to load events", error));
    }

    private EventCard mapEventDocument(@NonNull com.google.firebase.firestore.QueryDocumentSnapshot doc) {
        String id = doc.getId();
        String title = stringField(doc, "name", "title");
        String type = stringField(doc, "type", "categoryName");
        String description = stringField(doc, "description");
        String city = stringField(doc, "city");
        String venueName = stringField(doc, "venueName", "venue");
        String venueAddress = stringField(doc, "venueAddress");
        String url = stringField(doc, "url");
        boolean free = doc.contains("free") ? Boolean.TRUE.equals(doc.getBoolean("free")) : doc.getDouble("price") == null;
        String price = stringField(doc, "price");
        int attendees = doc.getLong("interestedCount") != null ? doc.getLong("interestedCount").intValue() : 0;
        double lat = doc.getDouble("lat") != null ? doc.getDouble("lat") : 0d;
        double lng = doc.getDouble("lng") != null ? doc.getDouble("lng") : 0d;
        String formattedDate = formatDateValue(doc.get("date"));

        if (venueName == null || venueName.isEmpty()) {
            venueName = city;
        }

        return new EventCard(id, title, description, formattedDate, venueName, venueAddress, url, free, price, attendees, type, lat, lng, city);
    }

    private String stringField(@NonNull com.google.firebase.firestore.DocumentSnapshot doc, String... keys) {
        for (String key : keys) {
            String value = doc.getString(key);
            if (value != null && !value.trim().isEmpty()) {
                return value;
            }
        }
        return "";
    }

    @Nullable
    private String formatDateValue(@Nullable Object rawValue) {
        if (rawValue == null) return "";
        if (rawValue instanceof Timestamp) {
            Date date = ((Timestamp) rawValue).toDate();
            return new SimpleDateFormat("EEE, d MMM · HH:mm", Locale.getDefault()).format(date);
        }
        if (rawValue instanceof Date) {
            return new SimpleDateFormat("EEE, d MMM · HH:mm", Locale.getDefault()).format((Date) rawValue);
        }
        if (rawValue instanceof String) {
            String value = ((String) rawValue).trim();
            if (value.isEmpty()) return "";
            try {
                Date parsed = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).parse(value);
                if (parsed != null) {
                    return new SimpleDateFormat("EEE, d MMM · HH:mm", Locale.getDefault()).format(parsed);
                }
            } catch (ParseException ignored) {
            }
            return value;
        }
        return String.valueOf(rawValue);
    }

    private void applyFeedFilter() {
        List<FeedItem> filtered = new ArrayList<>();
        String query = searchQuery != null ? searchQuery.trim().toLowerCase(Locale.US) : "";
        boolean showPlaces = selectedFilterId == R.id.chipAll || selectedFilterId == R.id.chipLibraries
                || selectedFilterId == R.id.chipCafes || selectedFilterId == R.id.chipCoworking;
        boolean showEvents = selectedFilterId == R.id.chipAll || selectedFilterId == R.id.chipEvents;

        if (showPlaces) {
            String filterType = filterTypeForChip(selectedFilterId);
            List<PlaceCard> sortedPlaces = new ArrayList<>(placeCards);
            sortedPlaces.sort(Comparator.comparingDouble(place -> place.distanceMeters));
            for (PlaceCard place : sortedPlaces) {
                if (!filterMatches(place, query)) continue;
                if (!filterType.isEmpty() && !filterType.equalsIgnoreCase(place.type)) continue;
                filtered.add(new PlaceItem(place));
            }
        }

        if (showEvents) {
            for (EventCard event : eventCards) {
                if (filterMatches(event, query)) {
                    filtered.add(new EventItem(event));
                }
            }
        }

        if (feedAdapter != null) {
            feedAdapter.submitItems(filtered);
        }
    }

    private String filterTypeForChip(int chipId) {
        if (chipId == R.id.chipLibraries) return "library";
        if (chipId == R.id.chipCafes) return "cafe";
        if (chipId == R.id.chipCoworking) return "coworking_space";
        return "";
    }

    private boolean filterMatches(@NonNull PlaceCard placeCard, @NonNull String query) {
        if (query.isEmpty()) return true;
        String haystack = (placeCard.name + " " + placeCard.type).toLowerCase(Locale.US);
        return haystack.contains(query);
    }

    private boolean filterMatches(@NonNull EventCard eventCard, @NonNull String query) {
        if (query.isEmpty()) return true;
        String haystack = ((eventCard.title != null ? eventCard.title : "") + " "
                + (eventCard.categoryName != null ? eventCard.categoryName : "") + " "
                + (eventCard.venueName != null ? eventCard.venueName : "") + " "
                + (eventCard.city != null ? eventCard.city : "")).toLowerCase(Locale.US);
        return haystack.contains(query);
    }

    private void renderMarkers() {
        if (googleMap == null) return;
        googleMap.clear();

        for (PlaceCard place : placeCards) {
            LatLng latLng = new LatLng(place.latitude, place.longitude);
            Marker marker = googleMap.addMarker(new MarkerOptions()
                    .position(latLng)
                    .title(place.name)
                    .snippet(Math.round(place.distanceMeters) + "m away")
                    .icon(createMarkerIcon(place.type)));
            if (marker != null) {
                marker.setTag(place);
            }
        }

        for (EventCard event : eventCards) {
            if (event.latitude == 0d && event.longitude == 0d) continue;
            LatLng latLng = new LatLng(event.latitude, event.longitude);
            Marker marker = googleMap.addMarker(new MarkerOptions()
                    .position(latLng)
                    .title(event.title)
                    .snippet(event.startFormatted != null && !event.startFormatted.isEmpty() ? event.startFormatted : event.city)
                    .icon(createEventMarker()));
            if (marker != null) {
                marker.setTag(event);
            }
        }

        if (currentLatLng != null) {
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 14f));
        }
    }

    private void centerOnCurrentLocation() {
        if (googleMap == null) {
            Toast.makeText(requireContext(), "Map not ready", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (currentLatLng == null) {
            Toast.makeText(requireContext(), "Location not available yet", Toast.LENGTH_SHORT).show();
            // Try to get location again
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED) {
                loadCurrentLocationAndPlaces();
            }
            return;
        }
        
        googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15f));
        Toast.makeText(requireContext(), "Centered on your location", Toast.LENGTH_SHORT).show();
    }

    private void showAddEventSheet() {
        double lat = currentLatLng != null ? currentLatLng.latitude : 0d;
        double lng = currentLatLng != null ? currentLatLng.longitude : 0d;
        AddEventBottomSheetDialogFragment.newInstance(lat, lng, currentCity)
                .show(getChildFragmentManager(), "addEventSheet");
    }

    private void showCityFallbackMap() {
        String city = currentCity != null && !currentCity.trim().isEmpty()
                ? currentCity.trim()
                : sharedPreferences.getString("user_city", "Casablanca");
        networkExecutor.execute(() -> {
            LatLng fallback = geocodeCity(city);
            mainHandler.post(() -> {
                if (googleMap == null) return;
                currentLatLng = fallback;
                googleMap.getUiSettings().setAllGesturesEnabled(true);
                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(fallback, 12f));
                googleMap.addMarker(new MarkerOptions().position(fallback).title(city));
            });
        });
    }

    private LatLng geocodeCity(@Nullable String city) {
        if (city == null || city.trim().isEmpty()) return new LatLng(36.8065, 10.1815);
        try {
            Geocoder geocoder = new Geocoder(requireContext(), Locale.getDefault());
            List<Address> addresses = geocoder.getFromLocationName(city, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                return new LatLng(address.getLatitude(), address.getLongitude());
            }
        } catch (IOException e) {
            Log.e(TAG, "Geocode failed", e);
        }
        return new LatLng(36.8065, 10.1815);
    }

    private BitmapDescriptor createMarkerIcon(@Nullable String type) {
        int size = (int) (48 * requireContext().getResources().getDisplayMetrics().density);
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        int color = "library".equals(type) ? Color.parseColor("#2E7D32")
                : ("cafe".equals(type) ? Color.parseColor("#FFA000") : Color.parseColor("#009688"));
        circlePaint.setColor(color);
        canvas.drawCircle(size / 2f, size / 2f, size / 2.2f, circlePaint);

        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(size * 0.48f);
        String icon = "library".equals(type) ? "📚" : "☕";
        if ("coworking_space".equals(type)) icon = "💻";
        canvas.drawText(icon, size / 2f, size * 0.66f, textPaint);
        return BitmapDescriptorFactory.fromBitmap(bitmap);
    }

    private BitmapDescriptor createEventMarker() {
        int size = (int) (48 * requireContext().getResources().getDisplayMetrics().density);
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        circlePaint.setColor(Color.parseColor("#FFD54F"));
        canvas.drawCircle(size / 2f, size / 2f, size / 2.2f, circlePaint);

        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.BLACK);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(size * 0.5f);
        canvas.drawText("⭐", size / 2f, size * 0.68f, textPaint);
        return BitmapDescriptorFactory.fromBitmap(bitmap);
    }

    private void openDirections(@NonNull PlaceCard placeCard) {
        Uri navUri = Uri.parse("google.navigation:q=" + placeCard.latitude + "," + placeCard.longitude + "&mode=w");
        Intent intent = new Intent(Intent.ACTION_VIEW, navUri);
        intent.setPackage("com.google.android.apps.maps");

        if (intent.resolveActivity(requireContext().getPackageManager()) != null) {
            startActivity(intent);
            return;
        }

        Uri webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + placeCard.latitude + "," + placeCard.longitude);
        startActivity(new Intent(Intent.ACTION_VIEW, webUri));
    }

    private void saveFavoriteSpot(@NonNull PlaceCard placeCard) {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(requireContext(), "Sign in to save spots", Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("name", placeCard.name);
        data.put("lat", placeCard.latitude);
        data.put("lng", placeCard.longitude);
        data.put("type", placeCard.type);
        data.put("savedAt", FieldValue.serverTimestamp());

        FirebaseFirestore.getInstance().collection("users").document(uid)
                .collection("savedSpots").document(placeCard.placeId)
                .set(data, SetOptions.merge())
                .addOnSuccessListener(v -> Toast.makeText(requireContext(), "Saved spot", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(error -> Toast.makeText(requireContext(), "Could not save spot", Toast.LENGTH_SHORT).show());

        Set<String> favorites = new HashSet<>(sharedPreferences.getStringSet("favorite_study_spots", new HashSet<>()));
        favorites.add(placeCard.name + "|" + placeCard.latitude + "|" + placeCard.longitude + "|" + placeCard.type);
        sharedPreferences.edit().putStringSet("favorite_study_spots", favorites).apply();
    }

    private void saveEvent(@NonNull EventCard eventCard) {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(requireContext(), "Sign in to save events", Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", eventCard.id);
        data.put("title", eventCard.title);
        data.put("url", eventCard.url);
        data.put("date", eventCard.startFormatted);
        data.put("venue", eventCard.venueName);
        data.put("savedAt", FieldValue.serverTimestamp());

        String docId = eventCard.id != null && !eventCard.id.isEmpty() ? eventCard.id : eventCard.title;
        FirebaseFirestore.getInstance().collection("users").document(uid)
                .collection("savedEvents").document(docId)
                .set(data, SetOptions.merge())
                .addOnSuccessListener(v -> Toast.makeText(requireContext(), "Saved event", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(error -> Toast.makeText(requireContext(), "Could not save event", Toast.LENGTH_SHORT).show());
    }

    private void openEventDetails(@NonNull EventCard eventCard) {
        Intent intent = new Intent(requireContext(), EventDetailActivity.class);
        intent.putExtra(EventDetailActivity.EXTRA_EVENT_JSON, new com.google.gson.Gson().toJson(eventCard));
        startActivity(intent);
    }

    private void renderInfoWindow(@NonNull View root, @NonNull Object tag) {
        View button = root.findViewById(R.id.infoStudyButton);
        if (tag instanceof PlaceCard) {
            PlaceCard place = (PlaceCard) tag;
            ((android.widget.TextView) root.findViewById(R.id.infoTitle)).setText(place.name);
            ((android.widget.TextView) root.findViewById(R.id.infoSubtitle)).setText(Math.round(place.distanceMeters) + "m away • " + placeLabel(place.type));
            ((android.widget.TextView) button).setText("Save spot");
        } else if (tag instanceof EventCard) {
            EventCard event = (EventCard) tag;
            ((android.widget.TextView) root.findViewById(R.id.infoTitle)).setText(event.title);
            ((android.widget.TextView) root.findViewById(R.id.infoSubtitle)).setText((event.startFormatted != null && !event.startFormatted.isEmpty() ? event.startFormatted : "Event") + " • " + (event.venueName != null ? event.venueName : "Casablanca"));
            ((android.widget.TextView) button).setText("Open event");
        }
    }

    private String placeLabel(@Nullable String type) {
        if (type == null) return "Open";
        String normalized = type.toLowerCase(Locale.US);
        if (normalized.contains("library")) return "Library";
        if (normalized.contains("cafe")) return "Cafe";
        if (normalized.contains("cowork")) return "Coworking";
        return "Open";
    }

    private class ExploreInfoWindowAdapter implements GoogleMap.InfoWindowAdapter {
        @Override
        public View getInfoWindow(@NonNull Marker marker) {
            return null;
        }

        @Override
        public View getInfoContents(@NonNull Marker marker) {
            View view = LayoutInflater.from(requireContext()).inflate(R.layout.item_map_info_window, null, false);
            Object tag = marker.getTag();
            if (tag != null) {
                renderInfoWindow(view, tag);
            } else {
                ((android.widget.TextView) view.findViewById(R.id.infoTitle)).setText(marker.getTitle());
                ((android.widget.TextView) view.findViewById(R.id.infoSubtitle)).setText(marker.getSnippet());
                ((android.widget.TextView) view.findViewById(R.id.infoStudyButton)).setText("Save spot");
            }
            return view;
        }
    }
}
