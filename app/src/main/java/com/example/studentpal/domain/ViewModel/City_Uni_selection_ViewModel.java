package com.example.studentpal.domain.ViewModel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.MutableLiveData;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class City_Uni_selection_ViewModel extends ViewModel {

    private final Application application;
    private MutableLiveData<ArrayList<String>> cityListLiveData = new MutableLiveData<>();
    private MutableLiveData<ArrayList<String>> uniListLiveData = new MutableLiveData<>();

    public City_Uni_selection_ViewModel(@NonNull Application application) {
        this.application = application;
        loadCities();
        loadUniversities();
    }

    public LiveData<ArrayList<String>> getUniListLiveData() {
        return uniListLiveData;
    }

    public LiveData<ArrayList<String>> getCityListLiveData() {
        return cityListLiveData;
    }

    private void loadUniversities() {
        ArrayList<String> universities = new ArrayList<>();
        try {
            String json = loadJSONFromAssets(application, "universities.json");
            JSONArray jsonArray = new JSONArray(json);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject uniObject = jsonArray.getJSONObject(i);
                String uniName = uniObject.getString("Nom");
                universities.add(uniName);
            }
            uniListLiveData.postValue(universities); // Post the updated list to LiveData
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private void loadCities() {
        ArrayList<String> cities = new ArrayList<>();
        try {
            String json = loadJSONFromAssets(application, "moroccan_cities.json");
            JSONArray jsonArray = new JSONArray(json);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject cityObject = jsonArray.getJSONObject(i);
                String cityName = cityObject.getString("en");
                cities.add(cityName);
            }
            cityListLiveData.postValue(cities); // Post the updated list to LiveData
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private String loadJSONFromAssets(Application application, String fileName) {
        String json;
        try {
            InputStream is = application.getAssets().open(fileName);
            int size = is.available();
            byte[] buffer = new byte[size];
            is.read(buffer);
            is.close();
            json = new String(buffer, StandardCharsets.UTF_8);
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
        return json;
    }
}