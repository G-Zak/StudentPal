package com.example.studentpal.presenter;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.studentpal.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class City_Uni_selection extends AppCompatActivity {

    private static final String PREFS = "StudentPalPrefs";

    // ─── Views ───────────────────────────────────────────────────────────
    private AutoCompleteTextView actvCountry, actvCity, actvUniversity;
    private TextInputLayout tilCity, tilUniversity, tilUniversityOther;
    private TextInputEditText etUniversityOther;
    private ChipGroup chipGroupField;
    private MaterialButton btnContinue;

    // ─── State ───────────────────────────────────────────────────────────
    private String selectedCountry = "";
    private String selectedCity    = "";
    private String selectedUni     = "";
    private String selectedField   = "";

    // ─── Data maps ───────────────────────────────────────────────────────

    /** 50 countries */
    private static final List<String> COUNTRIES = Arrays.asList(
            "Afghanistan","Argentina","Australia","Belgium","Brazil","Canada","Chile",
            "China","Colombia","Czech Republic","Denmark","Egypt","Ethiopia","Finland",
            "France","Germany","Ghana","Greece","India","Indonesia","Iran","Iraq",
            "Italy","Japan","Jordan","Kenya","Malaysia","Mexico","Morocco","Netherlands",
            "New Zealand","Nigeria","Norway","Pakistan","Peru","Philippines","Poland",
            "Portugal","Russia","Saudi Arabia","South Africa","South Korea","Spain",
            "Sweden","Switzerland","Thailand","Turkey","United Kingdom","United States","Vietnam"
    );

    /** 20 cities per top-10 country, others use free-text */
    private static final Map<String, List<String>> COUNTRY_CITIES = new HashMap<String, List<String>>() {{
        put("United States", Arrays.asList("New York","Los Angeles","Chicago","Houston","Phoenix",
                "Philadelphia","San Antonio","San Diego","Dallas","San Jose",
                "Austin","Jacksonville","Fort Worth","Columbus","Charlotte",
                "Indianapolis","San Francisco","Seattle","Denver","Nashville"));
        put("United Kingdom", Arrays.asList("London","Birmingham","Manchester","Glasgow","Liverpool",
                "Leeds","Sheffield","Edinburgh","Bristol","Cardiff",
                "Leicester","Coventry","Bradford","Nottingham","Kingston upon Hull",
                "Belfast","Newcastle","Stoke-on-Trent","Southampton","Derby"));
        put("France", Arrays.asList("Paris","Marseille","Lyon","Toulouse","Nice",
                "Nantes","Montpellier","Strasbourg","Bordeaux","Lille",
                "Rennes","Reims","Saint-Étienne","Le Havre","Toulon",
                "Grenoble","Dijon","Angers","Nîmes","Villeurbanne"));
        put("Germany", Arrays.asList("Berlin","Hamburg","Munich","Cologne","Frankfurt",
                "Stuttgart","Düsseldorf","Leipzig","Dortmund","Essen",
                "Bremen","Dresden","Hanover","Nuremberg","Duisburg",
                "Bochum","Wuppertal","Bielefeld","Bonn","Münster"));
        put("India", Arrays.asList("Mumbai","Delhi","Bangalore","Hyderabad","Ahmedabad",
                "Chennai","Kolkata","Surat","Pune","Jaipur",
                "Lucknow","Kanpur","Nagpur","Indore","Thane",
                "Bhopal","Visakhapatnam","Pimpri-Chinchwad","Patna","Vadodara"));
        put("China", Arrays.asList("Shanghai","Beijing","Shenzhen","Guangzhou","Chengdu",
                "Tianjin","Wuhan","Dongguan","Xi'an","Hangzhou",
                "Foshan","Chongqing","Nanjing","Shenyang","Harbin",
                "Suzhou","Qingdao","Zhengzhou","Dalian","Jinan"));
        put("Brazil", Arrays.asList("São Paulo","Rio de Janeiro","Brasília","Salvador","Fortaleza",
                "Belo Horizonte","Manaus","Curitiba","Recife","Goiânia",
                "Belém","Porto Alegre","Guarulhos","Campinas","São Luís",
                "Maceió","Duque de Caxias","Natal","Teresina","Campo Grande"));
        put("Canada", Arrays.asList("Toronto","Montreal","Vancouver","Calgary","Edmonton",
                "Ottawa","Winnipeg","Quebec City","Hamilton","Kitchener",
                "London","Victoria","Halifax","Oshawa","Windsor",
                "Saskatoon","Regina","Sherbrooke","St. John's","Barrie"));
        put("Australia", Arrays.asList("Sydney","Melbourne","Brisbane","Perth","Adelaide",
                "Gold Coast","Canberra","Newcastle","Sunshine Coast","Wollongong",
                "Logan","Geelong","Hobart","Townsville","Cairns",
                "Toowoomba","Darwin","Ballarat","Bendigo","Launceston"));
        put("Morocco", Arrays.asList("Casablanca","Rabat","Fez","Marrakech","Agadir",
                "Tangier","Meknès","Oujda","Kenitra","Tetouan",
                "Safi","Mohammedia","El Jadida","Nador","Taza",
                "Settat","Béni Mellal","Khémisset","Fquih Ben Salah","Larache"));
    }};

    /** 100 major world universities */
    private static final List<String> UNIVERSITIES = Arrays.asList(
            "Harvard University","MIT","Stanford University","University of Oxford",
            "University of Cambridge","California Institute of Technology","ETH Zurich",
            "University of Chicago","Imperial College London","UCL",
            "Yale University","Princeton University","Johns Hopkins University",
            "University of Pennsylvania","Columbia University","Cornell University",
            "University of Toronto","University of Michigan","Duke University",
            "New York University","Northwestern University","Tsinghua University",
            "Peking University","National University of Singapore","University of Tokyo",
            "Kyoto University","Seoul National University","KAIST","POSTECH",
            "Australian National University","University of Melbourne","University of Sydney",
            "University of New South Wales","University of Queensland",
            "McGill University","University of British Columbia",
            "London School of Economics","King's College London","University of Edinburgh",
            "University of Manchester","University of Bristol","University of Warwick",
            "TU Munich","LMU Munich","Humboldt University of Berlin",
            "Heidelberg University","Free University of Berlin",
            "Paris Sciences et Lettres","Sorbonne University","Ecole Polytechnique",
            "ENS Paris","Sciences Po","INSEAD",
            "Delft University of Technology","University of Amsterdam","Leiden University",
            "KU Leuven","Ghent University","University of Copenhagen",
            "Uppsala University","Stockholm University","Lund University","KTH Royal Institute",
            "University of Helsinki","University of Zurich","EPFL",
            "University of Barcelona","Complutense University of Madrid","UAM Madrid",
            "University of Bologna","Sapienza University of Rome","Politecnico di Milano",
            "University of Lisbon","University of Porto",
            "University of Warsaw","Charles University Prague","Masaryk University",
            "Moscow State University","Saint Petersburg State University",
            "Ain Shams University","Cairo University","University of Cape Town",
            "University of the Witwatersrand","Stellenbosch University",
            "Indian Institute of Technology Bombay","IIT Delhi","IIT Madras",
            "IIT Bangalore","Indian Institute of Science","University of Delhi",
            "Jawaharlal Nehru University","Universidade de São Paulo",
            "UNICAMP","Pontifical Catholic University of Chile",
            "National Autonomous University of Mexico","Universidad de Buenos Aires",
            "University of Lagos","University of Nairobi","Makerere University",
            "Mohammed V University Rabat","Hassan II University Casablanca",
            "Al Akhawayn University","Other"
    );

    // ─────────────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_city_uni_selection);

        bindViews();
        setupWindowInsets();
        setupCountryDropdown();
        setupUniversityDropdown(new ArrayList<>(UNIVERSITIES));
        setupWatchers();
        setupFieldChips();
        updateContinueButton();
    }

    // ─── Bind ─────────────────────────────────────────────────────────────

    private void bindViews() {
        actvCountry        = findViewById(R.id.actv_country);
        actvCity           = findViewById(R.id.actv_city);
        actvUniversity     = findViewById(R.id.actv_university);
        tilCity            = findViewById(R.id.til_city);
        tilUniversity      = findViewById(R.id.til_university);
        tilUniversityOther = findViewById(R.id.til_university_other);
        etUniversityOther  = findViewById(R.id.et_university_other);
        chipGroupField     = findViewById(R.id.chip_group_field);
        btnContinue        = findViewById(R.id.btn_next_inArea);
        btnContinue.setOnClickListener(v -> handleContinue());
    }

    private void setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }

    // ─── Dropdowns ────────────────────────────────────────────────────────

    private void setupCountryDropdown() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, COUNTRIES);
        actvCountry.setAdapter(adapter);
        actvCountry.setOnItemClickListener((parent, view, pos, id) -> {
            selectedCountry = parent.getItemAtPosition(pos).toString();
            onCountrySelected(selectedCountry);
            updateContinueButton();
        });
    }

    private void onCountrySelected(String country) {
        selectedCity = "";
        selectedUni  = "";
        actvCity.setText("");
        actvUniversity.setText("");

        List<String> cities = COUNTRY_CITIES.get(country);
        if (cities != null) {
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_dropdown_item_1line, cities);
            actvCity.setAdapter(adapter);
            actvCity.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                    | android.text.InputType.TYPE_TEXT_FLAG_AUTO_COMPLETE);
        } else {
            // Free-text fallback for unlisted countries
            actvCity.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_dropdown_item_1line, new ArrayList<>()));
            actvCity.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                    | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        }
    }

    private void setupUniversityDropdown(List<String> unis) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, unis);
        actvUniversity.setAdapter(adapter);
        actvUniversity.setOnItemClickListener((parent, view, pos, id) -> {
            selectedUni = parent.getItemAtPosition(pos).toString();
            boolean isOther = "Other".equals(selectedUni);
            tilUniversityOther.setVisibility(isOther ? View.VISIBLE : View.GONE);
            updateContinueButton();
        });
    }

    // ─── Text watchers ────────────────────────────────────────────────────

    private void setupWatchers() {
        actvCity.addTextChangedListener(new SimpleWatcher() {
            @Override public void afterTextChanged(Editable s) {
                selectedCity = s.toString().trim();
                // Re-filter university list when city changes
                buildUniversityListForCity(selectedCity);
                updateContinueButton();
            }
        });

        actvUniversity.addTextChangedListener(new SimpleWatcher() {
            @Override public void afterTextChanged(Editable s) {
                String v = s.toString().trim();
                if (!"Other".equals(selectedUni)) {
                    // User may be typing freely — not yet confirmed by item click
                    selectedUni = v;
                    updateContinueButton();
                }
            }
        });

        etUniversityOther.addTextChangedListener(new SimpleWatcher() {
            @Override public void afterTextChanged(Editable s) {
                updateContinueButton();
            }
        });
    }

    /**
     * Rebuild university list: global 100 always present + city-specific hint at top.
     */
    private void buildUniversityListForCity(String city) {
        List<String> list = new ArrayList<>();
        // put any locally-matched items at the top (simple contains match)
        if (!TextUtils.isEmpty(city)) {
            for (String u : UNIVERSITIES) {
                if (u.toLowerCase().contains(city.toLowerCase()) && !"Other".equals(u)) {
                    list.add(u);
                }
            }
        }
        // Then add the full global list without duplicates
        for (String u : UNIVERSITIES) {
            if (!list.contains(u)) list.add(u);
        }
        setupUniversityDropdown(list);
    }

    // ─── Field chips ──────────────────────────────────────────────────────

    private void setupFieldChips() {
        chipGroupField.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                selectedField = "";
            } else {
                Chip chip = group.findViewById(checkedIds.get(0));
                selectedField = chip != null ? chip.getText().toString() : "";
            }
            updateContinueButton();
        });
    }

    // ─── Enable logic ─────────────────────────────────────────────────────

    private void updateContinueButton() {
        String uniValue = resolveUniversity();
        boolean ok = !selectedCountry.isEmpty()
                && !selectedCity.isEmpty()
                && !uniValue.isEmpty();
        btnContinue.setEnabled(ok);
        btnContinue.setAlpha(ok ? 1f : 0.55f);
    }

    private String resolveUniversity() {
        if ("Other".equals(selectedUni)) {
            return etUniversityOther.getText() != null
                    ? etUniversityOther.getText().toString().trim() : "";
        }
        return selectedUni;
    }

    // ─── Continue ─────────────────────────────────────────────────────────

    private void handleContinue() {
        String country = selectedCountry;
        String city    = selectedCity;
        String uni     = resolveUniversity();
        String field   = selectedField.isEmpty() ? "General" : selectedField;

        if (country.isEmpty() || city.isEmpty() || uni.isEmpty()) {
            Snackbar.make(findViewById(R.id.main),
                    "Please fill in your country, city and institution.", Snackbar.LENGTH_SHORT).show();
            return;
        }

        // Save to SharedPreferences
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        prefs.edit()
                .putString("user_country", country)
                .putString("user_city", city)
                .putString("user_university", uni)
                .putString("user_field", field)
                .apply();

        // Save to Firestore
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            Map<String, Object> data = new HashMap<>();
            data.put("country", country);
            data.put("city", city);
            data.put("university", uni);
            data.put("fieldOfStudy", field);

            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(user.getUid())
                    .set(data, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener(unused -> navigateNext())
                    .addOnFailureListener(e -> {
                        // Firestore failed but SharedPrefs succeeded — navigate anyway
                        navigateNext();
                    });
        } else {
            navigateNext();
        }
    }

    private void navigateNext() {
        Intent intent = new Intent(this, login2_choose_interest.class);
        startActivity(intent);
        finish();
    }

    // ─── Util ─────────────────────────────────────────────────────────────

    private abstract static class SimpleWatcher implements TextWatcher {
        @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
        @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}
    }
}