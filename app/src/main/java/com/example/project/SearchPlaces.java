package com.example.project;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.inputmethod.InputMethodManager;
import android.view.View;
import android.widget.Button;
import android.widget.RelativeLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.mancj.materialsearchbar.MaterialSearchBar;
import com.mancj.materialsearchbar.adapter.SuggestionsAdapter;

import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.views.MapController;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SearchPlaces extends AppCompatActivity {

    private MapView map;
    private MyLocationNewOverlay mLocationOverlay;
    private MaterialSearchBar materialSearchBar;
    private SpeechRecognizer speechRecognizer;

    private Button screenReaderBackBtn, screenReaderMicBtn, goToButton, buildingsButton;

    private static final int PERMISSIONS_REQUEST_LOCATION = 1;
    private static final int PERMISSIONS_REQUEST_RECOGNIZER = 6;

    private GeoPoint lastKnownLocation;

    private static final String SHARED_PREFS = "sharedPrefs";
    private static final String LANGUAGE = "Ar";
    private String currentLanguage;

    private List<GeoPoint> searchResults = new ArrayList<>();
    private List<String> searchNames = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        currentLanguage = loadLanguage();
        Configuration.getInstance().setUserAgentValue(getPackageName());
        setContentView(R.layout.activity_search_places);

        map = findViewById(R.id.map);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setBuiltInZoomControls(true);
        map.setMultiTouchControls(true);

        MapController mapController = (MapController) map.getController();
        mapController.setZoom(18.0);

        materialSearchBar = findViewById(R.id.searchBar);
        screenReaderBackBtn = findViewById(R.id.whiteButton);
        screenReaderMicBtn = findViewById(R.id.Microphone);
        goToButton = findViewById(R.id.goToButton);
        buildingsButton = findViewById(R.id.buildingsButton);

        // Translate UI if Arabic
        if (currentLanguage.equals("Ar")) {
            goToButton.setText("أذهب إلى");
            buildingsButton.setText("مباني الجامعة");
            materialSearchBar.setHint("إبحث عن مكان");
            materialSearchBar.setPlaceHolder("إبحث عن مكان");
            screenReaderBackBtn.setContentDescription("الرجوع");
        }

        setupSpeechRecognizer();
        checkLocationPermission();
        checkAudioPermission();

        // Location overlay
        mLocationOverlay = new MyLocationNewOverlay(new GpsMyLocationProvider(this), map);
        mLocationOverlay.enableMyLocation();
        map.getOverlays().add(mLocationOverlay);
        lastKnownLocation = mLocationOverlay.getMyLocation();

        screenReaderBackBtn.setOnClickListener(v -> materialSearchBar.closeSearch());
        screenReaderMicBtn.setOnClickListener(v -> openVoiceRecognizer());

        setupSearchBarListeners();

        // Go To button moves to map center
        goToButton.setOnClickListener(v -> {
            if (lastKnownLocation != null) mapController.setCenter(lastKnownLocation);
        });

        // Buildings button example
        buildingsButton.setOnClickListener(v -> {
            GeoPoint uni = new GeoPoint(35.504, 10.762); // Example university coordinates
            mapController.setCenter(uni);
        });
    }

    private String loadLanguage() {
        SharedPreferences prefs = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
        return prefs.getString(LANGUAGE, "Ar");
    }

    private void setupSpeechRecognizer() {
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle bundle) {}
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float v) {}
            @Override public void onBufferReceived(byte[] bytes) {}
            @Override public void onEndOfSpeech() {}
            @Override public void onError(int i) {}
            @Override
            public void onResults(Bundle bundle) {
                ArrayList<String> data = bundle.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (data != null && !data.isEmpty()) {
                    materialSearchBar.openSearch();
                    materialSearchBar.setText(data.get(0));
                    fetchPlaceSuggestions(data.get(0));
                }
            }
            @Override public void onPartialResults(Bundle bundle) {}
            @Override public void onEvent(int i, Bundle bundle) {}
        });
    }

    private void openVoiceRecognizer() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLanguage.equals("Ar") ? "ar-EG" : Locale.ENGLISH);
        speechRecognizer.startListening(intent);
    }

    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    PERMISSIONS_REQUEST_LOCATION);
        }
    }

    private void checkAudioPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.RECORD_AUDIO}, PERMISSIONS_REQUEST_RECOGNIZER);
            }
        }
    }

    private void setupSearchBarListeners() {
        materialSearchBar.setOnSearchActionListener(new MaterialSearchBar.OnSearchActionListener() {
            @Override
            public void onSearchStateChanged(boolean enabled) {}
            @Override
            public void onSearchConfirmed(CharSequence text) {
                fetchPlaceSuggestions(text.toString());
            }
            @Override
            public void onButtonClicked(int buttonCode) {}
        });

        materialSearchBar.addTextChangeListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { fetchPlaceSuggestions(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });

        materialSearchBar.setSuggestionsClickListener(new SuggestionsAdapter.OnItemViewClickListener() {
            @Override
            public void OnItemClickListener(int position, View v) {
                if (position >= searchResults.size()) return;
                GeoPoint target = searchResults.get(position);
                map.getController().setCenter(target);

                // Distance calculation
                if (lastKnownLocation != null) {
                    double distance = lastKnownLocation.distanceToAsDouble(target);
                    Intent intent = new Intent(SearchPlaces.this, TripInformation.class);
                    intent.putExtra("PlaceName", searchNames.get(position));
                    intent.putExtra("Distance", (int) distance);
                    intent.putExtra("Latitude", target.getLatitude());
                    intent.putExtra("Longitude", target.getLongitude());
                    startActivity(intent);
                }

                materialSearchBar.clearSuggestions();
                hideKeyboard();
            }

            @Override
            public void OnItemDeleteListener(int position, View v) {}
        });
    }

    private void fetchPlaceSuggestions(String query) {
        if (query.isEmpty()) return;

        new Thread(() -> {
            try {
                String urlStr = "https://nominatim.openstreetmap.org/search?q=" + query + "&format=json&addressdetails=1&limit=5";
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", getPackageName());
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();

                JSONArray results = new JSONArray(sb.toString());
                searchResults.clear();
                searchNames.clear();
                List<String> suggestions = new ArrayList<>();

                for (int i = 0; i < results.length(); i++) {
                    JSONObject place = results.getJSONObject(i);
                    double lat = place.getDouble("lat");
                    double lon = place.getDouble("lon");
                    String displayName = place.getString("display_name");

                    searchResults.add(new GeoPoint(lat, lon));
                    searchNames.add(displayName);
                    suggestions.add(displayName);
                }

                runOnUiThread(() -> {
                    materialSearchBar.updateLastSuggestions(suggestions);
                    if (!materialSearchBar.isSuggestionsVisible()) materialSearchBar.showSuggestionsList();
                });

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(materialSearchBar.getWindowToken(), InputMethodManager.HIDE_IMPLICIT_ONLY);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (speechRecognizer != null) speechRecognizer.destroy();
    }
}
