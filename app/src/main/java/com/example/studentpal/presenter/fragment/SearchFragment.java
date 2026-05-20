package com.example.studentpal.presenter.fragment;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.R;
import com.example.studentpal.data.api.ApiClient;
import com.example.studentpal.data.api.MapsApiService;
import com.example.studentpal.data.api.models.PlaceResponse;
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
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SearchFragment extends Fragment implements OnMapReadyCallback {

    private static final int REQ_PERM_LOCATION = 101;

    private FusedLocationProviderClient fused;
    private GoogleMap map;
    private double currentLat = 0;
    private double currentLng = 0;
    private MapsApiService mapsService;

    private RecyclerView recycler;
    private TextView emptyState;
    private ChipGroup chipGroup;
    private List<PlaceResponse> places = new ArrayList<>();
    private PlacesAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_search, container, false);
        fused = LocationServices.getFusedLocationProviderClient(requireContext());
        mapsService = ApiClient.mapsService();

        recycler = v.findViewById(R.id.recycler_places);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new PlacesAdapter();
        recycler.setAdapter(adapter);

        emptyState = v.findViewById(R.id.empty_state);
        chipGroup = v.findViewById(R.id.chipGroupCategories);

        chipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            Chip c = group.findViewById(checkedId);
            if (c != null) {
                String category = mapChipToCategory(c.getId());
                loadPlacesForCategory(category, currentLat, currentLng);
            }
        });

        SupportMapFragment mapFragment = (SupportMapFragment)getChildFragmentManager().findFragmentById(R.id.map_fragment);
        if (mapFragment != null) mapFragment.getMapAsync(this);

        requestLocationAndLoad();

        return v;
    }

    private String mapChipToCategory(int id){
        if (id == R.id.chip_cafes) return "cafes";
        if (id == R.id.chip_coworking) return "coworking";
        if (id == R.id.chip_schools) return "schools";
        if (id == R.id.chip_all) return "all";
        return "libraries";
    }

    private void requestLocationAndLoad(){
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED){
            if (shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)){
                new AlertDialog.Builder(requireContext())
                        .setTitle("Location required")
                        .setMessage("StudentPal shows nearby places using your location. Please allow access.")
                        .setPositiveButton("Allow", (d, w) -> requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQ_PERM_LOCATION))
                        .setNegativeButton("Cancel", (d, w) -> useSavedCity())
                        .show();
            } else {
                requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQ_PERM_LOCATION);
            }
            return;
        }

        fused.getCurrentLocation(com.google.android.gms.location.Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener(loc -> {
                    if (loc != null) {
                        currentLat = loc.getLatitude();
                        currentLng = loc.getLongitude();
                        if (map != null) {
                            map.animateCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(currentLat, currentLng), 14f));
                        }
                        Chip c = getView().findViewById(chipGroup.getCheckedChipId());
                        String category = mapChipToCategory(c != null ? c.getId() : R.id.chip_libraries);
                        loadPlacesForCategory(category, currentLat, currentLng);
                    }
                })
                .addOnFailureListener(e -> useSavedCity());
    }

    private void useSavedCity(){
        SharedPreferences sp = requireActivity().getSharedPreferences("studentpal", 0);
        double lat = Double.longBitsToDouble(sp.getLong("city_lat_bits", Double.doubleToLongBits(36.7)));
        double lng = Double.longBitsToDouble(sp.getLong("city_lng_bits", Double.doubleToLongBits(3.0)));
        currentLat = lat; currentLng = lng;
        if (map != null) map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(currentLat, currentLng), 12f));
        Chip c = getView().findViewById(chipGroup.getCheckedChipId());
        String category = mapChipToCategory(c != null ? c.getId() : R.id.chip_libraries);
        loadPlacesForCategory(category, currentLat, currentLng);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERM_LOCATION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                requestLocationAndLoad();
            } else {
                useSavedCity();
            }
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        this.map = googleMap;
        this.map.getUiSettings().setMyLocationButtonEnabled(true);
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            try { this.map.setMyLocationEnabled(true); } catch (Exception ignored){}
        }
        this.map.setOnMarkerClickListener(marker -> {
            marker.showInfoWindow();
            return true;
        });
    }

    private void loadPlacesForCategory(String category, double lat, double lng){
        if (mapsService == null) mapsService = ApiClient.mapsService();
        mapsService.nearby(lat, lng, category).enqueue(new Callback<List<PlaceResponse>>() {
            @Override
            public void onResponse(Call<List<PlaceResponse>> call, Response<List<PlaceResponse>> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    showEmpty(true);
                    return;
                }
                places.clear();
                places.addAll(response.body());
                adapter.notifyDataSetChanged();
                showEmpty(places.isEmpty());
                updateMapMarkers();
            }

            @Override
            public void onFailure(Call<List<PlaceResponse>> call, Throwable t) {
                showEmpty(true);
            }
        });
    }

    private void showEmpty(boolean empty){
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void updateMapMarkers(){
        if (map == null) return;
        map.clear();
        for (PlaceResponse p : places){
            BitmapDescriptor icon = BitmapDescriptorFactory.fromBitmap(makeMarkerBitmap(p.category, p.name));
            MarkerOptions mo = new MarkerOptions()
                    .position(new LatLng(p.lat, p.lng))
                    .title(p.name)
                    .icon(icon);
            Marker m = map.addMarker(mo);
            if (m != null) m.setTag(p.placeId);
        }
    }

    private Bitmap makeMarkerBitmap(String category, String emojiText){
        int size = 80;
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int color = 0xFF9E9E9E;
        if ("libraries".equals(category)) color = 0xFF4CAF50; // green
        if ("cafes".equals(category)) color = 0xFFFFC107; // amber
        if ("coworking".equals(category)) color = 0xFF009688; // teal
        if ("schools".equals(category)) color = 0xFF2196F3; // blue
        p.setColor(color);
        c.drawCircle(size/2f, size/2f, size/2f, p);

        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setColor(0xFF000000);
        t.setTextSize(36f);
        t.setTypeface(Typeface.DEFAULT);
        Rect r = new Rect();
        String text = emojiText != null && emojiText.length() > 0 ? String.valueOf(emojiText.charAt(0)) : "📍";
        t.getTextBounds(text, 0, text.length(), r);
        float x = size/2f - r.width()/2f - r.left;
        float y = size/2f + r.height()/2f - r.bottom;
        c.drawText(text, x, y, t);

        return bmp;
    }

    // Simple adapter and viewholder
    private class PlacesAdapter extends RecyclerView.Adapter<PlacesAdapter.VH> {

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_place_card, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            PlaceResponse p = places.get(position);
            holder.name.setText(p.name);
            holder.address.setText(p.address);
            holder.distance.setText(String.format("%d m", (int)p.distance));
            holder.rating.setText(String.format("★ %.1f", p.rating > 0 ? p.rating : 0.0));
            holder.openBadge.setText(p.openNow ? "Open" : "Closed");
            holder.iconEmoji.setText(choiceEmojiForCategory(p.category));
            holder.btnDirections.setOnClickListener(v -> {
                String uri = String.format("https://www.google.com/maps/dir/?api=1&destination=%f,%f", p.lat, p.lng);
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
                startActivity(intent);
            });
            holder.itemView.setOnClickListener(v -> {
                if (map != null) map.animateCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(p.lat, p.lng), 16f));
            });
        }

        @Override
        public int getItemCount() { return places.size(); }

        class VH extends RecyclerView.ViewHolder{
            TextView name, address, distance, rating, openBadge, iconEmoji;
            View btnDirections;
            VH(View itemView){
                super(itemView);
                name = itemView.findViewById(R.id.place_name);
                address = itemView.findViewById(R.id.place_address);
                distance = itemView.findViewById(R.id.distance_badge);
                rating = itemView.findViewById(R.id.rating_stars);
                openBadge = itemView.findViewById(R.id.open_badge);
                iconEmoji = itemView.findViewById(R.id.icon_emoji);
                btnDirections = itemView.findViewById(R.id.btn_directions);
            }
        }
    }

    private String choiceEmojiForCategory(String category){
        if ("cafes".equals(category)) return "☕";
        if ("coworking".equals(category)) return "💻";
        if ("schools".equals(category)) return "🏫";
        return "📚";
    }
}
