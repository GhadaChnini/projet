package com.example.project;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

public class HomeMaps extends AppCompatActivity {
    private TextToSpeech mTTS;
    private boolean isExplorerEnabled = false;
    private LocationManager locationManager;
    public static Location mLastKnownLocation;
    private String LANGUAGE = "Ar";

    private TextView ContentofExplorer;
    private Button explorerButton;
    public boolean mTaskRunning;
    public boolean cancel;
    public int delayAfterName;
    String sp;
    MediaPlayer mediaPlayer;
    String fullDistanceDirection;
    TextView myLocationTextView;
    public static final String SHARED_PREFS = "sharedPrefs";

    private MapView map;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        LanguageHelper.setLocale(this, LanguageHelper.loadLanguage(this));
        super.onCreate(savedInstanceState);
        setContentView(R.layout.content_home_maps);

        // osmdroid configuration
        Configuration.getInstance().setUserAgentValue(getPackageName());
        map = findViewById(R.id.map);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setBuiltInZoomControls(true);
        map.setMultiTouchControls(true);

        IMapController mapController = map.getController();
        mapController.setZoom(15);

        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        ContentofExplorer = findViewById(R.id.textViewContent);
        myLocationTextView = findViewById(R.id.textViewContent);
        explorerButton = findViewById(R.id.expButton);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1);
        } else {
            startLocationUpdates();
        }

        // TTS initialization
        mTTS = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = mTTS.setLanguage(Locale.ENGLISH);
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.e("TTS", "Language not supported");
                }
            }
        });

        // Translation for Arabic
        if (loadData().equals("Ar")) {
            setArabicText();
        }
    }

    private void setArabicText() {
        ((TextView)findViewById(R.id.restaurantBtn)).setText("المطاعم");
        ((TextView)findViewById(R.id.HospitalBtn)).setText("المستشفيات");
        ((TextView)findViewById(R.id.parkingBtn)).setText("المواقف");
        ((TextView)findViewById(R.id.CollegesBtn)).setText("الكليات");
        ((TextView)findViewById(R.id.mosqueBtn)).setText("المساجد");
        ((TextView)findViewById(R.id.cafeBtn)).setText("المقاهي");
        ((TextView)findViewById(R.id.atmBtn)).setText("الصرافات الآلية");
        ((TextView)findViewById(R.id.LibraryBtn)).setText("المكتبات");

        ((Button)findViewById(R.id.expButton)).setText("المستكشف");
        ((Button)findViewById(R.id.myLocationBtn)).setText("مكاني");
        ((Button)findViewById(R.id.SearchButton)).setText("البحث");
    }

    private void startLocationUpdates() {
        try {
            locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    10000,
                    0,
                    locationListener
            );
        } catch (SecurityException e) {
            e.printStackTrace();
        }
    }

    private final LocationListener locationListener = new LocationListener() {
        @Override
        public void onLocationChanged(@NonNull Location location) {
            mLastKnownLocation = location;
            GeoPoint current = new GeoPoint(location.getLatitude(), location.getLongitude());
            map.getController().setCenter(current);
        }
    };

    public void searchPlaceButton(View view) {
        stopAllAudio();
        isExplorerEnabled = false;
        startActivity(new Intent(this, SearchPlaces.class));
    }

    public void myLocationButton(View view) {
        stopAllAudio();
        isExplorerEnabled = false;
        new geocodeSet().execute();
    }

    public void explorerButton(View view) {
        stopAllAudio();
        isExplorerEnabled = true;

        if (mTaskRunning) {
            cancel = true;
            mTaskRunning = false;
        } else {
            String url = buildOverpassUrl(1500); // 1500 meters radius
            cancel = false;
            mTaskRunning = true;
            new placeTaskExplorer().execute(url);
        }
    }

    private void stopAllAudio() {
        if (mTTS != null) mTTS.stop();
        if (mediaPlayer != null) mediaPlayer.stop();
    }

    private String buildOverpassUrl(int radiusMeters) {
        double lat = mLastKnownLocation.getLatitude();
        double lon = mLastKnownLocation.getLongitude();
        return "https://overpass-api.de/api/interpreter?data=[out:json];" +
                "(node(around:" + radiusMeters + "," + lat + "," + lon + ")[amenity~\"restaurant|cafe|hospital|parking|university|library|atm|place_of_worship\"];" +
                "way(around:" + radiusMeters + "," + lat + "," + lon + ")[amenity~\"restaurant|cafe|hospital|parking|university|library|atm|place_of_worship\"];" +
                "rel(around:" + radiusMeters + "," + lat + "," + lon + ")[amenity~\"restaurant|cafe|hospital|parking|university|library|atm|place_of_worship\"];" +
                ");out center;";
    }

    private class placeTaskExplorer extends AsyncTask<String, Void, List<HashMap<String, String>>> {
        @Override
        protected List<HashMap<String, String>> doInBackground(String... strings) {
            List<HashMap<String, String>> places = new ArrayList<>();
            try {
                String data = downloadUrl(strings[0]);
                JSONObject object = new JSONObject(data);
                JSONArray elements = object.getJSONArray("elements");
                for (int i = 0; i < elements.length(); i++) {
                    JSONObject e = elements.getJSONObject(i);
                    HashMap<String, String> map = new HashMap<>();
                    double lat = e.has("lat") ? e.getDouble("lat") : e.getJSONObject("center").getDouble("lat");
                    double lon = e.has("lon") ? e.getDouble("lon") : e.getJSONObject("center").getDouble("lon");
                    map.put("lat", String.valueOf(lat));
                    map.put("lng", String.valueOf(lon));
                    map.put("name", e.getJSONObject("tags").optString("name", "Unknown"));
                    map.put("type", e.getJSONObject("tags").optString("amenity", "Unknown"));
                    places.add(map);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            return places;
        }

        @Override
        protected void onPostExecute(List<HashMap<String, String>> hashMaps) {
            fetchNearbyPlacesExplorer(hashMaps);
        }
    }

    private String downloadUrl(String string) throws IOException {
        URL url = new URL(string);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.connect();
        InputStream stream = connection.getInputStream();
        BufferedReader reader = new BufferedReader(new InputStreamReader(stream));
        StringBuilder builder = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            builder.append(line);
        }
        reader.close();
        return builder.toString();
    }

    private void fetchNearbyPlacesExplorer(List<HashMap<String, String>> hashMaps) {
        new Thread(() -> {
            for (HashMap<String, String> hashMap : hashMaps) {
                if (!isExplorerEnabled || cancel) break;

                double lat = Double.parseDouble(hashMap.get("lat"));
                double lon = Double.parseDouble(hashMap.get("lng"));
                String name = hashMap.get("name");

                float[] results = new float[1];
                Location.distanceBetween(mLastKnownLocation.getLatitude(), mLastKnownLocation.getLongitude(), lat, lon, results);
                int distance = (int) results[0];
                if (distance > 1500) continue;

                String direction = computeDirection(mLastKnownLocation.getLatitude(), mLastKnownLocation.getLongitude(), lat, lon);
                fullDistanceDirection = (loadData().equals("Ar")) ?
                        distance + " متر الى " + translateDirection(direction) :
                        distance + " meters to the " + direction;

                runOnUiThread(() -> ContentofExplorer.setText(name + "\n" + fullDistanceDirection));

                sp = name + " " + fullDistanceDirection;
                try {
                    fetchJsonResponse(sp);
                } catch (Exception e) {
                    e.printStackTrace();
                }

                try { Thread.sleep(delayAfterName); } catch (InterruptedException e) { e.printStackTrace(); }
            }
        }).start();
    }

    private String computeDirection(double lat1, double lon1, double lat2, double lon2) {
        float[] results = new float[3];
        Location.distanceBetween(lat1, lon1, lat2, lon2, results);
        double bearing = Math.toDegrees(Math.atan2(lon2 - lon1, lat2 - lat1));
        return HomeMaps.ComputeDirection((float) bearing);
    }

    private String translateDirection(String direction) {
        switch (direction) {
            case "North": return "الشمال";
            case "Northeast": return "الشمال الشرقي";
            case "East": return "الشرق";
            case "Southeast": return "الجنوب الشرقي";
            case "South": return "الجنوب";
            case "Southwest": return "الجنوب الغربي";
            case "West": return "الغرب";
            case "Northwest": return "الشمال الغربي";
            default: return direction;
        }
    }

    private void fetchJsonResponse(final String speech) {
        AudioManager audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        String url = "https://translate.google.com.vn/translate_tts?ie=UTF-8&q=" + speech + "&tl=ar&client=tw-ob";
        mediaPlayer = new MediaPlayer();
        mediaPlayer.setAudioStreamType(AudioManager.STREAM_MUSIC);
        try {
            mediaPlayer.setDataSource(url);
            mediaPlayer.prepare();
            delayAfterName = mediaPlayer.getDuration();
            mediaPlayer.start();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public class geocodeSet extends AsyncTask<Void,Integer,String> {
        @Override
        protected String doInBackground(Void... voids) {
            Geocoder geocoder = new Geocoder(HomeMaps.this, Locale.getDefault());
            String result = "";
            try {
                List<Address> list = geocoder.getFromLocation(
                        mLastKnownLocation.getLatitude(), mLastKnownLocation.getLongitude(), 1);
                if (list != null && list.size() > 0) {
                    Address address = list.get(0);
                    result = address.getAddressLine(0) + ", " + address.getLocality();
                }
            } catch (IOException e) {
                Log.e("TAG", "Impossible to connect to Geocoder", e);
            }
            return result;
        }

        @Override
        protected void onPostExecute(String s) {
            myLocationTextView.setText(s);
            mTTS.speak(s, TextToSpeech.QUEUE_FLUSH, null);
        }
    }

    public String loadData() {
        SharedPreferences sharedPreferences = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
        return sharedPreferences.getString(LANGUAGE, "Ar");
    }

    public static String ComputeDirection(float value){
        if((value>=337.5 && value<=360) || (value<22.5 && value>=0)) return "North";
        else if(value>=22.5 && value<67.5) return "Northeast";
        else if(value>=67.5 && value<112.5) return "East";
        else if(value>=112.5 && value<157.5) return "Southeast";
        else if(value>=157.5 && value<202.5) return "South";
        else if(value>=202.5 && value<247.5) return "Southwest";
        else if(value>=247.5 && value<292.5) return "West";
        else if(value>=292.5 && value<337.5) return "Northwest";
        return "error!";
    }

    @Override
    protected void onDestroy() {
        if (mTTS != null) { mTTS.stop(); mTTS.shutdown(); }
        if (mediaPlayer != null) mediaPlayer.stop();
        super.onDestroy();
    }
}
