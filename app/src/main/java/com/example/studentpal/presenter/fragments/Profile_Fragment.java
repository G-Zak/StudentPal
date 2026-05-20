package com.example.studentpal.presenter.fragments;

import android.app.Activity;
import android.Manifest;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.example.studentpal.Login;
import com.example.studentpal.R;
import com.example.studentpal.domain.adapter.ProfileBadgeAdapter;
import com.example.studentpal.domain.adapter.ProfileMiniCourseAdapter;
import com.example.studentpal.presenter.activity.InterestSelectionActivity;
import com.example.studentpal.presenter.activity.ProfileCameraActivity;
import com.example.studentpal.util.IoUtils;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.Timestamp;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import com.github.mikephil.charting.charts.RadarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.RadarData;
import com.github.mikephil.charting.data.RadarDataSet;
import com.github.mikephil.charting.data.RadarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import com.yalantis.ucrop.UCrop;

import java.io.File;
import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public class Profile_Fragment extends Fragment {

    private static final String PREFS_NAME = "StudentPalPrefs";
    private static final String PROFILE_PHOTO_PATH = "profile_photo_path";
    private static final String PREF_REMOTE_AVATAR_URL = "profile_avatar_remote_url";
    private static final String PREF_REMINDER_ON = "profile_reminder_on";
    private static final String PREF_REMINDER_HOUR = "profile_reminder_hour";
    private static final String PREF_REMINDER_MIN = "profile_reminder_min";
    private static final int PERMISSION_REQUEST_CODE = 100;
    private static final int MAX_RADAR_AXES = 8;
    private static final int COURSE_FETCH_CHUNK = 10;

    private ShapeableImageView profileAvatar;
    private FloatingActionButton profileCameraFab;
    private TextView profileDisplayName;
    private TextView profileEmail;
    private TextView profileUniversityCity;
    private TextView profileFieldOfStudy;
    private TextView statCoursesEnrolled;
    private TextView statStepsCompleted;
    private TextView statQuizzesPassed;
    private TextView statDayStreak;
    private RadarChart skillsRadarChart;
    private RecyclerView recyclerInProgress;
    private RecyclerView recyclerBadges;
    private TextView textInProgressEmpty;
    private TextView textBadgesEmpty;
    private View rowReminder;
    private TextView profileReminderTime;
    private SwitchMaterial switchReminders;
    private TextView rowEditInterests;
    private MaterialButton profileLogoutButton;

    private SharedPreferences sharedPreferences;
    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore db;
    private final Gson gson = new Gson();

    private ActivityResultLauncher<PickVisualMediaRequest> pickVisualLauncher;
    private ActivityResultLauncher<Intent> uCropLauncher;
    private ActivityResultLauncher<Intent> profileCameraLauncher;
    private ActivityResultLauncher<Intent> editInterestsLauncher;
    private ActivityResultLauncher<String>  galleryLauncher;
    private ActivityResultLauncher<Uri>     takePictureLauncher;
    private Uri cameraOutputUri;

    private final ProfileMiniCourseAdapter miniCourseAdapter = new ProfileMiniCourseAdapter();
    private final ProfileBadgeAdapter badgeAdapter = new ProfileBadgeAdapter();

    private List<String> lastKnownInterests = new ArrayList<>();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        firebaseAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        sharedPreferences = requireActivity().getSharedPreferences(PREFS_NAME, requireActivity().MODE_PRIVATE);

        pickVisualLauncher = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    if (uri != null) startAvatarCrop(uri);
                });

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null && isAdded()) startAvatarCrop(uri);
                });

        takePictureLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (Boolean.TRUE.equals(success) && cameraOutputUri != null && isAdded()) {
                        startAvatarCrop(cameraOutputUri);
                    }
                });

        uCropLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (!isAdded()) return;
                    if (result.getResultCode() != Activity.RESULT_OK || result.getData() == null) {
                        return;
                    }
                    Uri output = UCrop.getOutput(result.getData());
                    if (output != null) {
                        onAvatarCropped(output);
                    }
                });

        profileCameraLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (!isAdded()) return;
                    if (result.getResultCode() != Activity.RESULT_OK) {
                        return;
                    }
                    Intent data = result.getData();
                    if (data == null) {
                        Toast.makeText(requireContext(), "No image captured", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Uri uri = data.getData();
                    if (uri == null) {
                        try {
                            String extra = data.getStringExtra(ProfileCameraActivity.EXTRA_OUTPUT_URI);
                            if (extra != null && !extra.isEmpty()) {
                                uri = Uri.parse(extra);
                            }
                        } catch (Exception e) {
                            Toast.makeText(requireContext(), "Failed to get image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            return;
                        }
                    }
                    if (uri != null) {
                        startAvatarCrop(uri);
                    } else {
                        Toast.makeText(requireContext(), "Failed to capture image", Toast.LENGTH_SHORT).show();
                    }
                });

        editInterestsLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (!isAdded()) return;
                    loadUserDocumentAndAggregates();
                });
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bindViews(view);
        setupRecyclerViews(view);
        setupRadarChartShell();
        setupReminderUi();
        bindActions();

        // Avatar card wiring
        com.example.studentpal.view.AvatarCanvasView profileMiniAvatar =
                view.findViewById(R.id.profileMiniAvatar);
        TextView profileAvatarMoodLabel = view.findViewById(R.id.profileAvatarMoodLabel);
        com.google.android.material.button.MaterialButton btnOpenAvatar =
                view.findViewById(R.id.btnOpenAvatar);

        if (btnOpenAvatar != null) {
            btnOpenAvatar.setOnClickListener(v ->
                    startActivity(new Intent(requireContext(),
                            com.example.studentpal.presenter.activity.AvatarActivity.class)));
        }
        if (profileAvatarMoodLabel != null) {
            com.example.studentpal.presenter.activity.AvatarManager.getInstance()
                    .getMoodLiveData().observe(getViewLifecycleOwner(), mood -> {
                        if (!isAdded() || mood == null) return;
                        switch (mood) {
                            case HAPPY:     profileAvatarMoodLabel.setText("😊 Happy");     break;
                            case SAD:       profileAvatarMoodLabel.setText("😢 Sad");       break;
                            case SURPRISED: profileAvatarMoodLabel.setText("😲 Surprised"); break;
                            case THINKING:  profileAvatarMoodLabel.setText("🤔 Thinking");  break;
                            default:        profileAvatarMoodLabel.setText("😐 Neutral");   break;
                        }
                    });
        }
        if (profileMiniAvatar != null) {
            com.example.studentpal.presenter.activity.AvatarManager.getInstance()
                    .getMoodLiveData().observe(getViewLifecycleOwner(), mood -> {
                        if (!isAdded() || mood == null) return;
                        switch (mood) {
                            case HAPPY:
                                profileMiniAvatar.setAvatarState(0.9f,0.9f,0.9f,0.3f,0.3f,0f,"happy");
                                break;
                            case SAD:
                                profileMiniAvatar.setAvatarState(-0.7f,0.6f,0.6f,-0.6f,-0.6f,0f,"sad");
                                break;
                            case SURPRISED:
                                profileMiniAvatar.setAvatarState(0.1f,1f,1f,0.9f,0.9f,0.75f,"surprised");
                                break;
                            case THINKING:
                                profileMiniAvatar.setAvatarState(-0.1f,0.7f,0.7f,-0.4f,-0.4f,0f,"thinking");
                                break;
                            default:
                                profileMiniAvatar.setAvatarState(0.1f,0.85f,0.85f,0f,0f,0f,"neutral");
                                break;
                        }
                    });
        }

        loadLocalReminderUi();
        loadProfilePhoto();
        loadUserDocumentAndAggregates();
    }

    private void bindViews(View view) {
        profileAvatar = view.findViewById(R.id.profileAvatar);
        profileCameraFab = view.findViewById(R.id.profileCameraFab);
        profileDisplayName = view.findViewById(R.id.profileDisplayName);
        profileEmail = view.findViewById(R.id.profileEmail);
        profileUniversityCity = view.findViewById(R.id.profileUniversityCity);
        profileFieldOfStudy = view.findViewById(R.id.profileFieldOfStudy);
        statCoursesEnrolled = view.findViewById(R.id.statCoursesEnrolled);
        statStepsCompleted = view.findViewById(R.id.statStepsCompleted);
        statQuizzesPassed = view.findViewById(R.id.statQuizzesPassed);
        statDayStreak = view.findViewById(R.id.statDayStreak);
        skillsRadarChart = view.findViewById(R.id.skillsRadarChart);
        recyclerInProgress = view.findViewById(R.id.recyclerInProgress);
        recyclerBadges = view.findViewById(R.id.recyclerBadges);
        textInProgressEmpty = view.findViewById(R.id.textInProgressEmpty);
        textBadgesEmpty = view.findViewById(R.id.textBadgesEmpty);
        rowReminder = view.findViewById(R.id.rowReminder);
        profileReminderTime = view.findViewById(R.id.profileReminderTime);
        switchReminders = view.findViewById(R.id.switchReminders);
        rowEditInterests = view.findViewById(R.id.rowEditInterests);
        profileLogoutButton = view.findViewById(R.id.profileLogoutButton);
    }

    private void setupRecyclerViews(View view) {
        recyclerInProgress.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        recyclerInProgress.setAdapter(miniCourseAdapter);

        recyclerBadges.setLayoutManager(new GridLayoutManager(requireContext(), 3));
        recyclerBadges.setAdapter(badgeAdapter);
    }

    private void setupRadarChartShell() {
        skillsRadarChart.getDescription().setEnabled(false);
        skillsRadarChart.setWebLineWidth(1f);
        int web = ContextCompat.getColor(requireContext(), R.color.auth_divider);
        skillsRadarChart.setWebColor(web);
        skillsRadarChart.setWebLineWidthInner(1f);
        skillsRadarChart.setWebColorInner(web);
        skillsRadarChart.setRotationEnabled(false);
        skillsRadarChart.getLegend().setEnabled(false);
        skillsRadarChart.setTouchEnabled(false);

        XAxis xAxis = skillsRadarChart.getXAxis();
        xAxis.setTextSize(10f);
        xAxis.setYOffset(4f);
        xAxis.setXOffset(4f);
        xAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.home_text_secondary));

        com.github.mikephil.charting.components.YAxis yAxis = skillsRadarChart.getYAxis();
        yAxis.setAxisMinimum(0f);
        yAxis.setAxisMaximum(100f);
        yAxis.setLabelCount(5, false);
        yAxis.setDrawLabels(true);
        yAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.home_text_secondary));
    }

    private void setupReminderUi() {
        switchReminders.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean(PREF_REMINDER_ON, isChecked).apply();
            updateReminderTimeLabel();
        });

        rowReminder.setOnClickListener(v -> {
            int h = sharedPreferences.getInt(PREF_REMINDER_HOUR, 9);
            int m = sharedPreferences.getInt(PREF_REMINDER_MIN, 0);
            TimePickerDialog dlg = new TimePickerDialog(requireContext(), (picker, hour, minute) -> {
                sharedPreferences.edit()
                        .putInt(PREF_REMINDER_HOUR, hour)
                        .putInt(PREF_REMINDER_MIN, minute)
                        .apply();
                updateReminderTimeLabel();
            }, h, m, false);
            dlg.show();
        });
    }

    private void loadLocalReminderUi() {
        switchReminders.setChecked(sharedPreferences.getBoolean(PREF_REMINDER_ON, false));
        updateReminderTimeLabel();
    }

    private void updateReminderTimeLabel() {
        int h = sharedPreferences.getInt(PREF_REMINDER_HOUR, 9);
        int m = sharedPreferences.getInt(PREF_REMINDER_MIN, 0);
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, h);
        cal.set(Calendar.MINUTE, m);
        String t = SimpleDateFormat.getTimeInstance(SimpleDateFormat.SHORT, Locale.getDefault())
                .format(cal.getTime());
        profileReminderTime.setText(t);
    }

    private void bindActions() {
        profileCameraFab.setOnClickListener(v -> showPhotoPickerBottomSheet());
        rowEditInterests.setOnClickListener(v -> openEditInterests());
        profileLogoutButton.setOnClickListener(v -> logout());
    }

    private void openEditInterests() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(requireContext(), R.string.login_to_add_courses, Toast.LENGTH_SHORT).show();
            return;
        }
        List<String> pre = lastKnownInterests.isEmpty() ? loadInterestsFromPrefs() : lastKnownInterests;
        String json = gson.toJson(pre);
        Intent intent = new Intent(requireContext(), InterestSelectionActivity.class);
        intent.putExtra(InterestSelectionActivity.EXTRA_EDIT_MODE, true);
        intent.putExtra(InterestSelectionActivity.EXTRA_PRESELECTED_JSON, json);
        editInterestsLauncher.launch(intent);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadUserDocumentAndAggregates();
    }

    private void loadUserDocumentAndAggregates() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) {
            profileEmail.setText("");
            bindGuestHeader();
            clearStatsAndCharts();
            return;
        }

        profileEmail.setText(user.getEmail() != null ? user.getEmail() : "");

        db.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(userDoc -> {
                    if (!isAdded()) return;
                    bindHeaderFromFirestore(userDoc, user);
                    lastKnownInterests = getInterestsFromDoc(userDoc);
                    if (lastKnownInterests.isEmpty()) {
                        lastKnownInterests = loadInterestsFromPrefs();
                    }
                    loadAggregatesForUid(user.getUid());
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    bindGuestHeader();
                    lastKnownInterests = loadInterestsFromPrefs();
                    loadAggregatesForUid(user.getUid());
                });
    }

    private void bindGuestHeader() {
        profileDisplayName.setText(R.string.app_name);
        profileUniversityCity.setText("");
        profileFieldOfStudy.setText("");
    }

    private void bindHeaderFromFirestore(DocumentSnapshot doc, FirebaseUser user) {
        String name = doc.getString("fullName");
        if (name == null || name.isEmpty()) name = doc.getString("name");
        if (name == null || name.isEmpty()) name = user.getDisplayName();
        if (name == null || name.isEmpty()) {
            if (user.getEmail() != null && !user.getEmail().isEmpty()) {
                name = user.getEmail().split("@")[0];
            }
        }
        if (name == null || name.isEmpty()) name = getString(R.string.app_name);
        profileDisplayName.setText(name);

        String uni = doc.getString("university");
        String city = doc.getString("city");
        String uniCity = "";
        if (uni != null && !uni.isEmpty() && city != null && !city.isEmpty()) {
            uniCity = uni + " · " + city;
        } else if (uni != null && !uni.isEmpty()) {
            uniCity = uni;
        } else if (city != null && !city.isEmpty()) {
            uniCity = city;
        }
        profileUniversityCity.setText(uniCity);

        String field = doc.getString("fieldOfStudy");
        if (field == null || field.isEmpty()) field = doc.getString("field");
        profileFieldOfStudy.setText(field != null ? field : "");
    }

    @SuppressWarnings("unchecked")
    private List<String> getInterestsFromDoc(DocumentSnapshot doc) {
        if (!doc.exists()) return new ArrayList<>();
        Object raw = doc.get("interests");
        if (raw instanceof List) {
            List<?> list = (List<?>) raw;
            List<String> out = new ArrayList<>();
            for (Object o : list) if (o instanceof String) out.add((String) o);
            return out;
        }
        return new ArrayList<>();
    }

    private List<String> loadInterestsFromPrefs() {
        Type type = new TypeToken<List<String>>() {}.getType();
        String json = sharedPreferences.getString("user_interests", "[]");
        List<String> list = gson.fromJson(json, type);
        return list != null ? list : new ArrayList<>();
    }

    private void clearStatsAndCharts() {
        statCoursesEnrolled.setText("0");
        statStepsCompleted.setText("0");
        statQuizzesPassed.setText("0");
        statDayStreak.setText("0");
        miniCourseAdapter.submit(new ArrayList<>());
        badgeAdapter.submit(new ArrayList<>());
        textInProgressEmpty.setVisibility(View.VISIBLE);
        textBadgesEmpty.setVisibility(View.VISIBLE);
        recyclerInProgress.setVisibility(View.GONE);
        recyclerBadges.setVisibility(View.GONE);
        updateRadarChart(Collections.emptyList(), new float[0]);
    }

    private void loadAggregatesForUid(String uid) {
        db.collection("users").document(uid).collection("enrolledCourses").get()
                .addOnSuccessListener(enrollSnap -> {
                    if (!isAdded()) return;
                    List<String> courseIds = new ArrayList<>();
                    for (DocumentSnapshot d : enrollSnap.getDocuments()) {
                        courseIds.add(d.getId());
                    }

                    db.collection("users").document(uid).collection("progress").get()
                            .addOnSuccessListener(progSnap -> {
                                if (!isAdded()) return;
                                Map<String, Integer> completedByCourse = new HashMap<>();
                                for (QueryDocumentSnapshot p : progSnap) {
                                    completedByCourse.put(p.getId(), countCompletedSteps(p));
                                }

                                db.collection("users").document(uid).collection("quizAttempts").get()
                                        .addOnSuccessListener(quizSnap -> {
                                            if (!isAdded()) return;
                                            int passedCount = 0;
                                            for (QueryDocumentSnapshot q : quizSnap) {
                                                if (Boolean.TRUE.equals(q.getBoolean("passed"))) {
                                                    passedCount++;
                                                }
                                            }
                                            final int quizzesPassedFinal = passedCount;

                                            db.collection("users").document(uid).collection("progressLog").get()
                                                    .addOnSuccessListener(logSnap -> {
                                                        if (!isAdded()) return;
                                                        final int streakFinal = computeStreak(logSnap);
                                                        final int enrolledFinal = enrollSnap.size();
                                                        fetchCoursesByIds(courseIds, courseMap ->
                                                                renderAggregates(courseIds, completedByCourse,
                                                                        enrolledFinal, quizzesPassedFinal, streakFinal,
                                                                        courseMap));
                                                    })
                                                    .addOnFailureListener(e -> {
                                                        if (!isAdded()) return;
                                                        final int enrolledFinal = enrollSnap.size();
                                                        fetchCoursesByIds(courseIds, courseMap ->
                                                                renderAggregates(courseIds, completedByCourse,
                                                                        enrolledFinal, quizzesPassedFinal, 0,
                                                                        courseMap));
                                                    });
                                        })
                                        .addOnFailureListener(e -> {
                                            if (!isAdded()) return;
                                            final int enrolledFinal = enrollSnap.size();
                                            fetchCoursesByIds(courseIds, courseMap ->
                                                    renderAggregates(courseIds, completedByCourse,
                                                            enrolledFinal, 0, 0, courseMap));
                                        });
                            })
                            .addOnFailureListener(e -> {
                                if (!isAdded()) return;
                                final int enrolledFinal = enrollSnap.size();
                                fetchCoursesByIds(courseIds, courseMap ->
                                        renderAggregates(courseIds, new HashMap<>(), enrolledFinal, 0, 0,
                                                courseMap));
                            });
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    renderAggregates(new ArrayList<>(), new HashMap<>(), 0, 0, 0, new HashMap<>());
                });
    }

    private static int countCompletedSteps(DocumentSnapshot p) {
        Object raw = p.get("completedSteps");
        if (raw instanceof List) return ((List<?>) raw).size();
        return 0;
    }

    private int computeStreak(QuerySnapshot logSnap) {
        Set<LocalDate> days = new HashSet<>();
        ZoneId z = ZoneId.systemDefault();
        for (DocumentSnapshot doc : logSnap.getDocuments()) {
            LocalDate day = null;
            try {
                day = LocalDate.parse(doc.getId());
            } catch (Exception ignored) {
            }
            if (day == null) {
                Timestamp ts = doc.getTimestamp("at");
                if (ts != null) {
                    day = ts.toDate().toInstant().atZone(z).toLocalDate();
                }
            }
            if (day != null) days.add(day);
        }
        if (days.isEmpty()) return 0;
        LocalDate anchor = Collections.max(days);
        int streak = 0;
        LocalDate d = anchor;
        while (days.contains(d)) {
            streak++;
            d = d.minusDays(1);
        }
        return streak;
    }

    private void fetchCoursesByIds(List<String> ids, Consumer<Map<String, DocumentSnapshot>> onDone) {
        Map<String, DocumentSnapshot> acc = new HashMap<>();
        if (ids == null || ids.isEmpty()) {
            onDone.accept(acc);
            return;
        }
        fetchCoursesChunk(ids, 0, acc, onDone);
    }

    private void fetchCoursesChunk(List<String> ids, int start,
                                   Map<String, DocumentSnapshot> acc,
                                   Consumer<Map<String, DocumentSnapshot>> onDone) {
        int end = Math.min(start + COURSE_FETCH_CHUNK, ids.size());
        List<String> sub = new ArrayList<>(ids.subList(start, end));
        db.collection("courses").whereIn(FieldPath.documentId(), sub).get()
                .addOnSuccessListener(snap -> {
                    if (!isAdded()) return;
                    for (QueryDocumentSnapshot d : snap) acc.put(d.getId(), d);
                    if (end >= ids.size()) onDone.accept(acc);
                    else fetchCoursesChunk(ids, end, acc, onDone);
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    if (end >= ids.size()) onDone.accept(acc);
                    else fetchCoursesChunk(ids, end, acc, onDone);
                });
    }

    private void renderAggregates(List<String> courseIds,
                                  Map<String, Integer> completedByCourse,
                                  int enrolledCount,
                                  int quizzesPassed,
                                  int streak,
                                  Map<String, DocumentSnapshot> courseMap) {
        if (!isAdded()) return;

        statCoursesEnrolled.setText(String.valueOf(enrolledCount));

        int totalStepsDone = 0;
        for (int c : completedByCourse.values()) {
            totalStepsDone += c;
        }
        statStepsCompleted.setText(String.valueOf(totalStepsDone));
        statQuizzesPassed.setText(String.valueOf(quizzesPassed));
        statDayStreak.setText(String.valueOf(streak));

        List<String> radarInterests = new ArrayList<>();
        int n = Math.min(MAX_RADAR_AXES, lastKnownInterests.size());
        for (int i = 0; i < n; i++) radarInterests.add(lastKnownInterests.get(i));

        float[] radarValues = computeRadarPercents(radarInterests, courseIds, completedByCourse, courseMap);
        updateRadarChart(radarInterests, radarValues);

        List<ProfileMiniCourseAdapter.Item> inProgress = new ArrayList<>();
        List<ProfileBadgeAdapter.Item> badges = new ArrayList<>();

        for (String cid : courseIds) {
            DocumentSnapshot cdoc = courseMap.get(cid);
            String title = cdoc != null ? cdoc.getString("title") : null;
            if (title == null || title.isEmpty()) title = humanizeCourseId(cid);
            String emoji = cdoc != null ? cdoc.getString("emoji") : null;
            int total = totalStepsForCourse(cdoc);
            int done = completedByCourse.containsKey(cid) ? completedByCourse.get(cid) : 0;
            int pct = total == 0 ? 0 : Math.min(100, Math.round((done * 100f) / total));
            boolean complete = total > 0 && done >= total;

            badges.add(new ProfileBadgeAdapter.Item(title, emoji, complete));
            if (!complete) {
                inProgress.add(new ProfileMiniCourseAdapter.Item(title, emoji, pct));
            }
        }

        // If no in-progress courses, show suggested mock courses
        if (inProgress.isEmpty()) {
            List<com.example.studentpal.domain.CourseModel> mockCourses = com.example.studentpal.data.MockCourses.getAll();
            for (int i = 0; i < Math.min(3, mockCourses.size()); i++) {
                com.example.studentpal.domain.CourseModel mc = mockCourses.get(i);
                inProgress.add(new ProfileMiniCourseAdapter.Item(mc.getTitle(), mc.getEmoji(), 0));
            }
        }

        miniCourseAdapter.submit(inProgress);
        badgeAdapter.submit(badges);

        boolean inProgEmpty = inProgress.isEmpty();
        textInProgressEmpty.setVisibility(inProgEmpty ? View.VISIBLE : View.GONE);
        recyclerInProgress.setVisibility(inProgEmpty ? View.GONE : View.VISIBLE);

        boolean badgesEmpty = badges.isEmpty();
        textBadgesEmpty.setVisibility(badgesEmpty ? View.VISIBLE : View.GONE);
        recyclerBadges.setVisibility(badgesEmpty ? View.GONE : View.VISIBLE);
    }

    private static String humanizeCourseId(String id) {
        if (id == null) return "";
        return id.replace('_', ' ');
    }

    private static int totalStepsForCourse(DocumentSnapshot cdoc) {
        if (cdoc == null || !cdoc.exists()) return 0;
        Object lp = cdoc.get("learningPath");
        if (lp instanceof List) return Math.max(1, ((List<?>) lp).size());
        return 6;
    }

    private static String categoryOf(DocumentSnapshot cdoc) {
        if (cdoc == null || !cdoc.exists()) return "";
        String cat = cdoc.getString("category");
        return cat != null ? cat : "";
    }

    private static boolean interestMatchesCourse(String interest, String category) {
        if (interest == null || category == null) return false;
        String i = interest.trim().toLowerCase(Locale.US);
        String c = category.trim().toLowerCase(Locale.US);
        if (i.isEmpty() || c.isEmpty()) return false;
        return i.equals(c) || i.contains(c) || c.contains(i);
    }

    private float[] computeRadarPercents(List<String> interests,
                                         List<String> courseIds,
                                         Map<String, Integer> completedByCourse,
                                         Map<String, DocumentSnapshot> courseMap) {
        float[] vals = new float[interests.size()];
        for (int ix = 0; ix < interests.size(); ix++) {
            String interest = interests.get(ix);
            long total = 0;
            long done = 0;
            for (String cid : courseIds) {
                DocumentSnapshot cdoc = courseMap.get(cid);
                String cat = categoryOf(cdoc);
                if (!interestMatchesCourse(interest, cat)) continue;
                int t = totalStepsForCourse(cdoc);
                int d = completedByCourse.containsKey(cid) ? completedByCourse.get(cid) : 0;
                total += t;
                done += Math.min(d, t);
            }
            float pct = total == 0 ? 0f : (100f * done) / total;
            vals[ix] = Math.min(100f, pct);
        }
        return vals;
    }

    private void updateRadarChart(List<String> interests, float[] values) {
        if (!isAdded()) return;
        if (interests.isEmpty()) {
            skillsRadarChart.clear();
            skillsRadarChart.invalidate();
            return;
        }
        List<RadarEntry> entries = new ArrayList<>();
        for (float v : values) entries.add(new RadarEntry(v));

        int primary = ContextCompat.getColor(requireContext(), R.color.colorPrimaryNew);
        RadarDataSet set = new RadarDataSet(entries, "");
        set.setColor(primary);
        set.setFillColor(primary);
        set.setDrawFilled(true);
        set.setFillAlpha(90);
        set.setLineWidth(2f);
        set.setDrawHighlightCircleEnabled(false);
        set.setDrawValues(true);
        set.setValueTextSize(9f);
        set.setValueTextColor(ContextCompat.getColor(requireContext(), R.color.home_text_primary));

        RadarData data = new RadarData(set);
        skillsRadarChart.setData(data);

        String[] labels = new String[interests.size()];
        for (int i = 0; i < interests.size(); i++) {
            String s = interests.get(i);
            if (s.length() > 12) s = s.substring(0, 11) + "…";
            labels[i] = s;
        }
        skillsRadarChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        skillsRadarChart.invalidate();
    }

    private void showPhotoPickerBottomSheet() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(requireContext());
        View bottomSheetView = LayoutInflater.from(requireContext())
                .inflate(R.layout.bottom_sheet_photo_picker, null);
        bottomSheetDialog.setContentView(bottomSheetView);

        bottomSheetView.findViewById(R.id.takePhotoOption).setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            requestCameraPermissionForProfile();
        });

        bottomSheetView.findViewById(R.id.chooseFromGalleryOption).setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            galleryLauncher.launch("image/*");
        });

        bottomSheetView.findViewById(R.id.removePhotoOption).setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            removeProfilePhoto();
        });

        bottomSheetDialog.show();
    }

    private void requestCameraPermissionForProfile() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchProfileCamera();
        } else {
            if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
                showCameraPermissionRationale();
            } else {
                requestPermissions(new String[]{Manifest.permission.CAMERA}, PERMISSION_REQUEST_CODE);
            }
        }
    }

    private void showCameraPermissionRationale() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Camera Permission")
                .setMessage("We need camera access to take profile photos. Please grant the permission.")
                .setPositiveButton("Allow", (dialog, which) ->
                        requestPermissions(new String[]{Manifest.permission.CAMERA}, PERMISSION_REQUEST_CODE))
                .setNegativeButton("Deny", (dialog, which) -> {
                    dialog.dismiss();
                    Toast.makeText(requireContext(), "Permission denied", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchProfileCamera();
            } else {
                Toast.makeText(requireContext(), "Camera permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void launchProfileCamera() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            requestCameraPermissionForProfile();
            return;
        }
        try {
            java.io.File photoFile = new java.io.File(requireContext().getCacheDir(),
                    "profile_photo_" + System.currentTimeMillis() + ".jpg");
            String authority = requireContext().getPackageName() + ".fileprovider";
            cameraOutputUri = androidx.core.content.FileProvider.getUriForFile(
                    requireContext(), authority, photoFile);
            takePictureLauncher.launch(cameraOutputUri);
        } catch (Exception e) {
            Toast.makeText(requireContext(),
                    "Cannot start camera: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Saves the image from sourceUri directly into internal storage, then displays it.
     * UCrop is intentionally bypassed here to avoid the 'activity not found' crash —
     * Glide applies a CircleCrop transform for display instead.
     */
    private void startAvatarCrop(Uri sourceUri) {
        if (!isAdded() || sourceUri == null) return;
        try {
            File dir = new File(requireContext().getFilesDir(), "profile_photos");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, "avatar.jpg");
            IoUtils.copyUriToFile(requireContext(), sourceUri, out);
            String abs = out.getAbsolutePath();
            sharedPreferences.edit().putString(PROFILE_PHOTO_PATH, abs).apply();
            // Display immediately with circle crop
            if (isAdded()) {
                Glide.with(requireContext())
                        .load(out)
                        .transform(new CircleCrop())
                        .into(profileAvatar);
            }
            uploadAvatarToFirebase(out);
            Toast.makeText(requireContext(), "Profile photo updated", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(requireContext(),
                    "Could not save photo: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void onAvatarCropped(Uri croppedUri) {
        try {
            File dir = new File(requireContext().getFilesDir(), "profile_photos");
            if (!dir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dir.mkdirs();
            }
            File out = new File(dir, "avatar.jpg");
            IoUtils.copyUriToFile(requireContext(), croppedUri, out);
            String abs = out.getAbsolutePath();
            sharedPreferences.edit().putString(PROFILE_PHOTO_PATH, abs).apply();
            loadPhotoIntoAvatar(Uri.fromFile(out));
            uploadAvatarToFirebase(out);
        } catch (Exception e) {
            Toast.makeText(requireContext(),
                    e.getMessage() != null ? e.getMessage() : "Could not save photo",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void uploadAvatarToFirebase(File file) {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) return;
        Uri localUri = Uri.fromFile(file);
        StorageReference ref = FirebaseStorage.getInstance().getReference()
                .child("avatars")
                .child(user.getUid() + ".jpg");
        ref.putFile(localUri)
                .addOnSuccessListener(ts -> ref.getDownloadUrl()
                        .addOnSuccessListener(downloadUri -> sharedPreferences.edit()
                                .putString(PREF_REMOTE_AVATAR_URL, downloadUri.toString())
                                .apply())
                        .addOnFailureListener(e -> { /* ignore */ }))
                .addOnFailureListener(e -> { /* ignore */ });
    }

    private void removeProfilePhoto() {
        sharedPreferences.edit()
                .remove(PROFILE_PHOTO_PATH)
                .remove(PREF_REMOTE_AVATAR_URL)
                .apply();
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user != null) {
            FirebaseStorage.getInstance().getReference()
                    .child("avatars")
                    .child(user.getUid() + ".jpg")
                    .delete();
        }
        File f = new File(requireContext().getFilesDir(), "profile_photos/avatar.jpg");
        if (f.exists()) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
        loadAvatarInitials();
        Toast.makeText(requireContext(), R.string.photo_removed, Toast.LENGTH_SHORT).show();
    }

    private void loadProfilePhoto() {
        String path = sharedPreferences.getString(PROFILE_PHOTO_PATH, null);
        if (path != null && !path.isEmpty()) {
            File f = new File(path);
            if (f.exists()) {
                Glide.with(this).load(f).transform(new CircleCrop()).into(profileAvatar);
                return;
            }
            try {
                Uri u = Uri.parse(path);
                Glide.with(this).load(u).transform(new CircleCrop()).into(profileAvatar);
                return;
            } catch (Exception ignored) {
            }
        }
        String remote = sharedPreferences.getString(PREF_REMOTE_AVATAR_URL, null);
        if (remote != null && !remote.isEmpty()) {
            Glide.with(this).load(remote).transform(new CircleCrop()).into(profileAvatar);
            return;
        }
        FirebaseUser u = firebaseAuth.getCurrentUser();
        if (u != null) {
            FirebaseStorage.getInstance().getReference()
                    .child("avatars")
                    .child(u.getUid() + ".jpg")
                    .getDownloadUrl()
                    .addOnSuccessListener(uri -> {
                        if (!isAdded()) return;
                        Glide.with(Profile_Fragment.this).load(uri).transform(new CircleCrop()).into(profileAvatar);
                    })
                    .addOnFailureListener(e -> loadAvatarInitials());
            return;
        }
        loadAvatarInitials();
    }

    private void loadAvatarInitials() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user != null && user.getEmail() != null && !user.getEmail().isEmpty()) {
            String initial = user.getEmail().substring(0, 1).toUpperCase(Locale.US);
            profileAvatar.setImageDrawable(new InitialAvatarDrawable(initial, 120));
        } else {
            profileAvatar.setImageDrawable(new InitialAvatarDrawable("?", 120));
        }
    }

    private void loadPhotoIntoAvatar(Uri photoUri) {
        Glide.with(this)
                .load(photoUri)
                .transform(new CircleCrop())
                .into(profileAvatar);
    }

    private void logout() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    firebaseAuth.signOut();
                    requireActivity().finishAffinity();
                    startActivity(new Intent(requireContext(), Login.class));
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }
}
