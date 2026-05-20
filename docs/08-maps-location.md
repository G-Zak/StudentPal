# 08 - Cartes et Géolocalisation

## 🗺️ Vue d'ensemble

Le système de cartes utilise **Google Maps SDK** pour afficher des lieux d'étude (bibliothèques, cafés, espaces de coworking) avec géolocalisation et recherche.

## 🏗️ Architecture

```
EventsFragment (Tab Layout)
       ↓
   Maps Tab
       ↓
ExploreFragment
       ↓
┌──────────────────────────────┐
│  Google Map                  │
│  - User Location (Blue Dot)  │
│  - Study Places (Markers)    │
│  - Search Bar                │
│  - Category Chips            │
└──────────────────────────────┘
       ↓
Places API / Mock Data
```

## 📦 Configuration

### build.gradle (app)

```gradle
dependencies {
    // Google Maps
    implementation 'com.google.android.gms:play-services-maps:18.2.0'
    implementation 'com.google.android.gms:play-services-location:21.0.1'
    
    // Places API (optionnel)
    implementation 'com.google.android.libraries.places:places:3.3.0'
}
```

### local.properties

```properties
MAPS_API_KEY=YOUR_GOOGLE_MAPS_API_KEY
```

### AndroidManifest.xml

```xml
<manifest>
    <!-- Permissions -->
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
    <uses-permission android:name="android.permission.INTERNET" />
    
    <application>
        <!-- Google Maps API Key -->
        <meta-data
            android:name="com.google.android.geo.API_KEY"
            android:value="${MAPS_API_KEY}" />
    </application>
</manifest>
```

## 📱 ExploreFragment

### Layout - fragment_explore.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.coordinatorlayout.widget.CoordinatorLayout 
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/home_bg">

    <!-- Map Container -->
    <com.google.android.material.card.MaterialCardView
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:layout_margin="16dp"
        app:cardCornerRadius="16dp"
        app:cardElevation="4dp">
        
        <fragment
            android:id="@+id/mapFragment"
            android:name="com.google.android.gms.maps.SupportMapFragment"
            android:layout_width="match_parent"
            android:layout_height="match_parent" />
    </com.google.android.material.card.MaterialCardView>

    <!-- Search Bar -->
    <com.google.android.material.card.MaterialCardView
        android:id="@+id/searchCard"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_margin="16dp"
        app:cardCornerRadius="28dp"
        app:cardElevation="8dp">
        
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="horizontal"
            android:padding="12dp"
            android:gravity="center_vertical">
            
            <ImageView
                android:layout_width="24dp"
                android:layout_height="24dp"
                android:src="@drawable/ic_search"
                android:layout_marginStart="8dp"
                android:contentDescription="@string/search" />
            
            <EditText
                android:id="@+id/searchEditText"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:layout_marginStart="12dp"
                android:background="@null"
                android:hint="@string/search_study_places"
                android:inputType="text"
                android:maxLines="1" />
        </LinearLayout>
    </com.google.android.material.card.MaterialCardView>

    <!-- Category Chips -->
    <HorizontalScrollView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="80dp"
        android:layout_marginStart="16dp"
        android:layout_marginEnd="16dp"
        android:scrollbars="none">
        
        <com.google.android.material.chip.ChipGroup
            android:id="@+id/categoryChipGroup"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            app:singleSelection="true"
            app:selectionRequired="false">
            
            <com.google.android.material.chip.Chip
                android:id="@+id/chipAll"
                style="@style/Widget.Material3.Chip.Filter"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="📚 All"
                android:checked="true" />
            
            <com.google.android.material.chip.Chip
                android:id="@+id/chipLibraries"
                style="@style/Widget.Material3.Chip.Filter"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="📖 Libraries" />
            
            <com.google.android.material.chip.Chip
                android:id="@+id/chipCafes"
                style="@style/Widget.Material3.Chip.Filter"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="☕ Cafés" />
            
            <com.google.android.material.chip.Chip
                android:id="@+id/chipCoworking"
                style="@style/Widget.Material3.Chip.Filter"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="💼 Coworking" />
        </com.google.android.material.chip.ChipGroup>
    </HorizontalScrollView>

    <!-- Loading Indicator -->
    <ProgressBar
        android:id="@+id/mapLoadingProgress"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="center"
        android:visibility="gone" />

    <!-- My Location Button -->
    <com.google.android.material.floatingactionbutton.FloatingActionButton
        android:id="@+id/fabMyLocation"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="bottom|end"
        android:layout_margin="16dp"
        android:src="@drawable/ic_my_location"
        android:contentDescription="@string/my_location"
        app:tint="@color/white" />
</androidx.coordinatorlayout.widget.CoordinatorLayout>
```

### ExploreFragment.java

```java
public class ExploreFragment extends Fragment implements OnMapReadyCallback {
    private static final String TAG = "ExploreFragment";
    private static final int LOCATION_PERMISSION_CODE = 200;
    
    private GoogleMap googleMap;
    private FusedLocationProviderClient fusedLocationClient;
    private EditText searchEditText;
    private ChipGroup categoryChipGroup;
    private ProgressBar mapLoadingProgress;
    private FloatingActionButton fabMyLocation;
    
    private List<StudyPlace> studyPlaces = new ArrayList<>();
    private String selectedCategory = "All";
    
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(
            requireActivity()
        );
    }
    
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_explore, container, false);
    }
    
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        initViews(view);
        initMap();
        setupListeners();
        loadMockStudyPlaces();
    }
    
    private void initViews(View view) {
        searchEditText = view.findViewById(R.id.searchEditText);
        categoryChipGroup = view.findViewById(R.id.categoryChipGroup);
        mapLoadingProgress = view.findViewById(R.id.mapLoadingProgress);
        fabMyLocation = view.findViewById(R.id.fabMyLocation);
    }
    
    private void initMap() {
        mapLoadingProgress.setVisibility(View.VISIBLE);
        
        SupportMapFragment mapFragment = (SupportMapFragment) 
            getChildFragmentManager().findFragmentById(R.id.mapFragment);
        
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        } else {
            Log.e(TAG, "Map fragment is null");
            Toast.makeText(requireContext(), 
                "Failed to load map", 
                Toast.LENGTH_SHORT).show();
        }
    }
    
    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        Log.d(TAG, "Map is ready");
        this.googleMap = map;
        
        // Configuration de la carte
        googleMap.getUiSettings().setZoomControlsEnabled(true);
        googleMap.getUiSettings().setCompassEnabled(true);
        googleMap.getUiSettings().setMyLocationButtonEnabled(false); // Custom button
        googleMap.getUiSettings().setMapToolbarEnabled(true);
        googleMap.getUiSettings().setZoomGesturesEnabled(true);
        googleMap.getUiSettings().setScrollGesturesEnabled(true);
        googleMap.getUiSettings().setTiltGesturesEnabled(true);
        googleMap.getUiSettings().setRotateGesturesEnabled(true);
        
        // Style de la carte
        try {
            boolean success = googleMap.setMapStyle(
                MapStyleOptions.loadRawResourceStyle(
                    requireContext(), 
                    R.raw.map_style
                )
            );
            if (!success) {
                Log.e(TAG, "Style parsing failed");
            }
        } catch (Resources.NotFoundException e) {
            Log.e(TAG, "Can't find style", e);
        }
        
        mapLoadingProgress.setVisibility(View.GONE);
        
        // Demander la permission de localisation
        checkLocationPermission();
        
        // Afficher les marqueurs
        displayStudyPlaces();
        
        // Position par défaut (Paris)
        LatLng defaultLocation = new LatLng(48.8566, 2.3522);
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultLocation, 12));
        
        Toast.makeText(requireContext(), 
            "Map loaded successfully", 
            Toast.LENGTH_SHORT).show();
    }
    
    private void setupListeners() {
        // Search
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterStudyPlaces(s.toString());
            }
            
            @Override
            public void afterTextChanged(Editable s) {}
        });
        
        // Category chips
        categoryChipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                selectedCategory = "All";
            } else {
                int checkedId = checkedIds.get(0);
                Chip chip = group.findViewById(checkedId);
                if (chip != null) {
                    selectedCategory = chip.getText().toString().split(" ")[1];
                }
            }
            filterStudyPlaces(searchEditText.getText().toString());
        });
        
        // My location button
        fabMyLocation.setOnClickListener(v -> moveToMyLocation());
    }
    
    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(requireContext(), 
                Manifest.permission.ACCESS_FINE_LOCATION) 
                == PackageManager.PERMISSION_GRANTED) {
            enableMyLocation();
        } else {
            requestPermissions(
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                LOCATION_PERMISSION_CODE
            );
        }
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                          @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                enableMyLocation();
            } else {
                Toast.makeText(requireContext(), 
                    "Location permission denied", 
                    Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    @SuppressLint("MissingPermission")
    private void enableMyLocation() {
        if (googleMap != null) {
            googleMap.setMyLocationEnabled(true);
            moveToMyLocation();
        }
    }
    
    @SuppressLint("MissingPermission")
    private void moveToMyLocation() {
        fusedLocationClient.getLastLocation()
            .addOnSuccessListener(location -> {
                if (location != null && googleMap != null) {
                    LatLng myLocation = new LatLng(
                        location.getLatitude(), 
                        location.getLongitude()
                    );
                    googleMap.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(myLocation, 15)
                    );
                } else {
                    Toast.makeText(requireContext(), 
                        "Unable to get current location", 
                        Toast.LENGTH_SHORT).show();
                }
            })
            .addOnFailureListener(e -> {
                Toast.makeText(requireContext(), 
                    "Failed to get location: " + e.getMessage(), 
                    Toast.LENGTH_SHORT).show();
            });
    }
    
    private void loadMockStudyPlaces() {
        studyPlaces.clear();
        
        // Bibliothèques
        studyPlaces.add(new StudyPlace(
            "Bibliothèque Nationale",
            "Libraries",
            48.8338, 2.3765,
            "Large national library with extensive collections",
            4.5f
        ));
        
        studyPlaces.add(new StudyPlace(
            "Bibliothèque Sainte-Geneviève",
            "Libraries",
            48.8467, 2.3456,
            "Historic library near Panthéon",
            4.7f
        ));
        
        // Cafés
        studyPlaces.add(new StudyPlace(
            "Café de Flore",
            "Cafés",
            48.8542, 2.3320,
            "Famous café with WiFi and quiet atmosphere",
            4.3f
        ));
        
        studyPlaces.add(new StudyPlace(
            "Shakespeare and Company Café",
            "Cafés",
            48.8525, 2.3470,
            "Bookstore café perfect for studying",
            4.6f
        ));
        
        // Coworking
        studyPlaces.add(new StudyPlace(
            "WeWork Opéra",
            "Coworking",
            48.8708, 2.3314,
            "Modern coworking space with all amenities",
            4.4f
        ));
        
        studyPlaces.add(new StudyPlace(
            "Anticafé Beaubourg",
            "Coworking",
            48.8606, 2.3522,
            "Pay-per-hour coworking café",
            4.2f
        ));
        
        displayStudyPlaces();
    }
    
    private void displayStudyPlaces() {
        if (googleMap == null) return;
        
        googleMap.clear();
        
        for (StudyPlace place : studyPlaces) {
            if (shouldDisplayPlace(place)) {
                LatLng position = new LatLng(place.latitude, place.longitude);
                
                MarkerOptions markerOptions = new MarkerOptions()
                    .position(position)
                    .title(place.name)
                    .snippet(place.description)
                    .icon(getMarkerIcon(place.category));
                
                Marker marker = googleMap.addMarker(markerOptions);
                if (marker != null) {
                    marker.setTag(place);
                }
            }
        }
        
        // Info window personnalisé
        googleMap.setInfoWindowAdapter(new GoogleMap.InfoWindowAdapter() {
            @Override
            public View getInfoWindow(@NonNull Marker marker) {
                return null;
            }
            
            @Override
            public View getInfoContents(@NonNull Marker marker) {
                View view = LayoutInflater.from(requireContext())
                    .inflate(R.layout.custom_info_window, null);
                
                TextView titleText = view.findViewById(R.id.infoTitle);
                TextView snippetText = view.findViewById(R.id.infoSnippet);
                RatingBar ratingBar = view.findViewById(R.id.infoRating);
                
                titleText.setText(marker.getTitle());
                snippetText.setText(marker.getSnippet());
                
                StudyPlace place = (StudyPlace) marker.getTag();
                if (place != null) {
                    ratingBar.setRating(place.rating);
                }
                
                return view;
            }
        });
    }
    
    private boolean shouldDisplayPlace(StudyPlace place) {
        // Filtre par catégorie
        if (!selectedCategory.equals("All") && !place.category.equals(selectedCategory)) {
            return false;
        }
        
        // Filtre par recherche
        String query = searchEditText.getText().toString().toLowerCase();
        if (!query.isEmpty()) {
            return place.name.toLowerCase().contains(query) ||
                   place.description.toLowerCase().contains(query);
        }
        
        return true;
    }
    
    private void filterStudyPlaces(String query) {
        displayStudyPlaces();
    }
    
    private BitmapDescriptor getMarkerIcon(String category) {
        int iconRes;
        switch (category) {
            case "Libraries":
                iconRes = R.drawable.ic_library_marker;
                break;
            case "Cafés":
                iconRes = R.drawable.ic_cafe_marker;
                break;
            case "Coworking":
                iconRes = R.drawable.ic_coworking_marker;
                break;
            default:
                iconRes = R.drawable.ic_place_marker;
        }
        
        return BitmapDescriptorFactory.fromResource(iconRes);
    }
    
    // Modèle de données
    private static class StudyPlace {
        String name;
        String category;
        double latitude;
        double longitude;
        String description;
        float rating;
        
        StudyPlace(String name, String category, double lat, double lng, 
                   String description, float rating) {
            this.name = name;
            this.category = category;
            this.latitude = lat;
            this.longitude = lng;
            this.description = description;
            this.rating = rating;
        }
    }
}
```

## 🎨 Style de Carte Personnalisé

### res/raw/map_style.json

```json
[
  {
    "featureType": "poi",
    "elementType": "labels",
    "stylers": [
      {
        "visibility": "off"
      }
    ]
  },
  {
    "featureType": "transit",
    "elementType": "labels",
    "stylers": [
      {
        "visibility": "off"
      }
    ]
  }
]
```

---

**Prochaine section** : [API Événements](./09-events-api.md)
