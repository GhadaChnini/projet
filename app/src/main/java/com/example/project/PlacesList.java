package com.example.project;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;

import org.osmdroid.util.GeoPoint;

import java.util.ArrayList;
import java.util.List;

public class PlacesList extends AppCompatActivity {

    private int flag;
    private int typeActionBar;
    private ArrayList<String> buildingsNames = new ArrayList<>();
    private ArrayList<Double> lats = new ArrayList<>();
    private ArrayList<Double> lngs = new ArrayList<>();
    private ArrayList<Integer> distances = new ArrayList<>();
    private ArrayList<String> types = new ArrayList<>();
    private ArrayList<String> directions = new ArrayList<>();
    private final String LANGUAGE = "Ar";
    private final String SHARED_PREFS = "sharedPrefs";
    public static ArrayList<PlaceDetail> places = new ArrayList<>();
    private ListView buildingsList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        LanguageHelper.setLocale(this, LanguageHelper.loadLanguage(this));
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_places_list);

        buildingsList = findViewById(R.id.BuildingsList);

        getSupportActionBar().setBackgroundDrawable(
                new ColorDrawable(getResources().getColor(R.color.blueWosool))
        );

        flag = getIntent().getIntExtra("flag", -3);

        if (flag == 0) {
            buildingsNames = getIntent().getStringArrayListExtra("BuildingNames");
            typeActionBar = getIntent().getIntExtra("typeActionBar", -3);
        } else {
            buildingsNames = getIntent().getStringArrayListExtra("BuildingNames");
            lats = (ArrayList<Double>) getIntent().getSerializableExtra("lats");
            lngs = (ArrayList<Double>) getIntent().getSerializableExtra("lngs");
            types = getIntent().getStringArrayListExtra("types");
            distances = getIntent().getIntegerArrayListExtra("distances");
            directions = getIntent().getStringArrayListExtra("directions");
            typeActionBar = getIntent().getIntExtra("typeActionBar", -3);
        }

        setActionBarTitle();

        if (flag == 0) setUniversityBuildingsList();
        else setNearbyPlaces();
    }

    private void setActionBarTitle() {
        String language = loadData();
        String title = "";
        if (language.equals("En")) {
            switch (typeActionBar) {
                case 0 -> title = "Nearby restaurants";
                case 1 -> title = "Nearby hospitals";
                case 2 -> title = "Nearby parkings";
                case 3 -> title = "Nearby colleges";
                case 4 -> title = "Nearby mosques";
                case 5 -> title = "Nearby cafes";
                case 6 -> title = "Nearby ATMs";
                case 7 -> title = "Nearby libraries";
                case -2 -> title = "University buildings";
            }
        } else {
            switch (typeActionBar) {
                case 0 -> title = "المطاعم القريبة";
                case 1 -> title = "المستشفيات القريبة";
                case 2 -> title = "مواقف السيارات القريبة";
                case 3 -> title = "الكليات القريبة";
                case 4 -> title = "المساجد القريبة";
                case 5 -> title = "المقاهي المجاورة";
                case 6 -> title = "أجهزة الصراف الآلي القريبة";
                case 7 -> title = "المكتبات القريبة";
                case -2 -> title = "مباني الجامعة";
            }
        }
        getSupportActionBar().setTitle(title);
    }

    private void setUniversityBuildingsList() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, buildingsNames);
        buildingsList.setAdapter(adapter);

        buildingsList.setOnItemClickListener((adapterView, view, i, l) -> {
            Intent intent = new Intent(getApplicationContext(), TripInformation.class);
            intent.putExtra("PlaceName", buildingsNames.get(i));
            intent.putExtra("typeOfPlace", "University Building");
            // For demo: default lat/lng if not provided
            if (!lats.isEmpty() && !lngs.isEmpty()) {
                intent.putExtra("Latitude", lats.get(i));
                intent.putExtra("Longitude", lngs.get(i));
            }
            intent.putExtra("Distance", 0); // optional: calculate from HomeMaps.mLastKnownLocation
            intent.putExtra("Direction", "");
            startActivity(intent);
        });
    }

    private void setNearbyPlaces() {
        // distances can be calculated manually using GeoPoint.distanceTo()
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, buildingsNames);
        buildingsList.setAdapter(adapter);

        buildingsList.setOnItemClickListener((adapterView, view, i, l) -> {
            Intent intent = new Intent(getApplicationContext(), TripInformation.class);
            intent.putExtra("PlaceName", buildingsNames.get(i));
            intent.putExtra("Distance", distances.isEmpty() ? 0 : distances.get(i));
            intent.putExtra("Latitude", lats.get(i));
            intent.putExtra("Longitude", lngs.get(i));
            intent.putExtra("typeOfPlace", types.isEmpty() ? "" : types.get(i));
            intent.putExtra("Direction", directions.isEmpty() ? "" : directions.get(i));
            startActivity(intent);
        });
    }

    public String loadData() {
        SharedPreferences prefs = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
        return prefs.getString(LANGUAGE, "Ar");
    }
}
