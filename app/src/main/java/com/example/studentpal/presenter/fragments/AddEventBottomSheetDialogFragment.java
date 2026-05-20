package com.example.studentpal.presenter.fragments;

import android.app.Dialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.studentpal.R;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AddEventBottomSheetDialogFragment extends BottomSheetDialogFragment {

    public static final String RESULT_KEY = "add_event_result";
    public static final String RESULT_SAVED = "event_saved";
    private static final String ARG_LAT = "arg_lat";
    private static final String ARG_LNG = "arg_lng";
    private static final String ARG_CITY = "arg_city";

    public static AddEventBottomSheetDialogFragment newInstance(double lat, double lng, @Nullable String city) {
        AddEventBottomSheetDialogFragment fragment = new AddEventBottomSheetDialogFragment();
        Bundle args = new Bundle();
        args.putDouble(ARG_LAT, lat);
        args.putDouble(ARG_LNG, lng);
        args.putString(ARG_CITY, city);
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        return new BottomSheetDialog(requireContext(), R.style.BottomSheetDialogTheme);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_add_event, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextInputEditText titleInput = view.findViewById(R.id.addEventTitleInput);
        TextInputEditText typeInput = view.findViewById(R.id.addEventTypeInput);
        TextInputEditText descriptionInput = view.findViewById(R.id.addEventDescriptionInput);
        TextInputEditText venueInput = view.findViewById(R.id.addEventVenueInput);
        TextInputEditText cityInput = view.findViewById(R.id.addEventCityInput);
        TextInputEditText dateInput = view.findViewById(R.id.addEventDateInput);
        TextInputEditText latitudeInput = view.findViewById(R.id.addEventLatitudeInput);
        TextInputEditText longitudeInput = view.findViewById(R.id.addEventLongitudeInput);
        Button cancelButton = view.findViewById(R.id.addEventCancelButton);
        Button saveButton = view.findViewById(R.id.addEventSaveButton);

        Bundle args = getArguments();
        double lat = args != null ? args.getDouble(ARG_LAT, 0d) : 0d;
        double lng = args != null ? args.getDouble(ARG_LNG, 0d) : 0d;
        String city = args != null ? args.getString(ARG_CITY, "") : "";

        if (cityInput != null && !TextUtils.isEmpty(city)) {
            cityInput.setText(city);
        }
        if (latitudeInput != null && lat != 0d) {
            latitudeInput.setText(String.valueOf(lat));
        }
        if (longitudeInput != null && lng != 0d) {
            longitudeInput.setText(String.valueOf(lng));
        }

        cancelButton.setOnClickListener(v -> dismiss());
        saveButton.setOnClickListener(v -> saveEvent(titleInput, typeInput, descriptionInput, venueInput, cityInput, dateInput, latitudeInput, longitudeInput));
    }

    private void saveEvent(TextInputEditText titleInput,
                           TextInputEditText typeInput,
                           TextInputEditText descriptionInput,
                           TextInputEditText venueInput,
                           TextInputEditText cityInput,
                           TextInputEditText dateInput,
                           TextInputEditText latitudeInput,
                           TextInputEditText longitudeInput) {
        String title = textOf(titleInput);
        String type = textOf(typeInput);
        String description = textOf(descriptionInput);
        String venue = textOf(venueInput);
        String city = textOf(cityInput);
        String dateText = textOf(dateInput);
        String latitudeText = textOf(latitudeInput);
        String longitudeText = textOf(longitudeInput);

        if (title.isEmpty() || type.isEmpty()) {
            Toast.makeText(requireContext(), "Title and type are required", Toast.LENGTH_SHORT).show();
            return;
        }

        double latitude = parseDouble(latitudeText, 0d);
        double longitude = parseDouble(longitudeText, 0d);
        Timestamp date = parseTimestamp(dateText);
        if (date == null) {
            date = new Timestamp(new Date());
        }

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(requireContext(), "Sign in to create events", Toast.LENGTH_SHORT).show();
            return;
        }
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        Map<String, Object> event = new HashMap<>();
        event.put("name", title);
        event.put("type", type);
        event.put("description", description);
        event.put("venueName", venue);
        event.put("lat", latitude);
        event.put("lng", longitude);
        event.put("city", city);
        event.put("date", date);
        event.put("createdBy", uid);
        event.put("interestedCount", 0);
        event.put("createdAt", FieldValue.serverTimestamp());

        FirebaseFirestore.getInstance().collection("events")
                .add(event)
                .addOnSuccessListener(reference -> {
                    Bundle result = new Bundle();
                    result.putBoolean(RESULT_SAVED, true);
                    result.putString("eventId", reference.getId());
                    getParentFragmentManager().setFragmentResult(RESULT_KEY, result);
                    dismiss();
                })
                .addOnFailureListener(error -> Toast.makeText(requireContext(), "Could not create event", Toast.LENGTH_SHORT).show());
    }

    @NonNull
    private String textOf(@Nullable EditText editText) {
        CharSequence value = editText != null ? editText.getText() : null;
        return value != null ? value.toString().trim() : "";
    }

    private double parseDouble(@NonNull String value, double fallback) {
        if (TextUtils.isEmpty(value)) return fallback;
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    @Nullable
    private Timestamp parseTimestamp(@NonNull String value) {
        if (TextUtils.isEmpty(value)) return null;
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        try {
            Date parsed = format.parse(value);
            if (parsed == null) return null;
            return new Timestamp(parsed);
        } catch (ParseException ignored) {
            return null;
        }
    }
}