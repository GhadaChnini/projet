package com.example.project;

import androidx.appcompat.app.AppCompatActivity;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.example.project.R;

import org.osmdroid.util.GeoPoint;

import java.io.IOException;
import java.util.Locale;

public class TripInformation extends AppCompatActivity {

    // primary attributes
    private String name;
    private String type;
    private int distance = -1;
    private String direction;
    private double lat = -1;
    private double lng = -1;
    private int delayBetweenDistanceDirectionTTS = 15000; // delay for text to speech
    private TextToSpeech mTTS;
    private String LANGUAGE = "Ar";

    // helper attributes
    private boolean trigger;
    private Handler handler = new Handler();
    private Runnable runnable;
    private int delayAfterName;
    private TextView distanceText;
    public static final String SHARED_PREFS = "sharedPrefs";
    private String sp;
    private String url;
    private MediaPlayer mediaPlayer;

    private double currentLat = -1;
    private double currentLng = -1;

    private LocationManager locationManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        LanguageHelper.setLocale(this, LanguageHelper.loadLanguage(this));
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trip_information);

        // translation
        if(loadData().equals("En")){
            getSupportActionBar().setTitle("Trip Information");
        } else {
            getSupportActionBar().setTitle("معلومات الرحلة");
            Button carBtn = findViewById(R.id.CarBtn);
            Button WalkBtn = findViewById(R.id.WalkBtn);
            carBtn.setText("سيارة");
            WalkBtn.setText("سيرا");
        }

        // change color of action bar
        getSupportActionBar().setBackgroundDrawable(new ColorDrawable(getResources().getColor(R.color.blueWosool)));

        TextView nameText = findViewById(R.id.nameText);
        TextView typeText = findViewById(R.id.typeText);
        distanceText = findViewById(R.id.distanceText);

        // grab data from previous activity
        name = getIntent().getStringExtra("PlaceName");
        type = getIntent().getStringExtra("typeOfPlace");
        distance = getIntent().getIntExtra("Distance", -1);
        direction = getIntent().getStringExtra("Direction");
        lat = getIntent().getDoubleExtra("Latitude", -1);
        lng = getIntent().getDoubleExtra("Longitude", -1);

        // set text views
        nameText.setText(name != null ? name : "");
        typeText.setText(type != null ? type : "");

        // setup location manager
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        requestLocationUpdates();

        // initialize Text-to-Speech
        mTTS = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = mTTS.setLanguage(Locale.ENGLISH);
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.e("TTS", "Language not supported");
                } else {
                    speak(0); // initial speech
                    Log.e("TTS", "TTS initialized successfully");
                }
            } else {
                Log.e("TTS", "Initialization failed");
            }
        });
    }

    // request location updates
    @SuppressLint("MissingPermission")
    private void requestLocationUpdates() {
        locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000, 1, new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                currentLat = location.getLatitude();
                currentLng = location.getLongitude();
                updateDistanceAndDirection();
            }
        });
    }

    // update distance and direction
    private void updateDistanceAndDirection() {
        if (currentLat != -1 && currentLng != -1 && lat != -1 && lng != -1) {
            float[] results = new float[1];
            Location.distanceBetween(currentLat, currentLng, lat, lng, results);
            distance = (int) results[0];

            direction = computeBearing(currentLat, currentLng, lat, lng);

            if (loadData().equals("Ar")) {
                direction = translateDirectionToArabic(direction);
                distanceText.setText(distance + " متر الى " + direction);
            } else {
                distanceText.setText(distance + " meters to the " + direction);
            }
        }
    }

    // compute bearing between two points
    private String computeBearing(double startLat, double startLng, double endLat, double endLng) {
        double lat1 = Math.toRadians(startLat);
        double lat2 = Math.toRadians(endLat);
        double deltaLng = Math.toRadians(endLng - startLng);

        double y = Math.sin(deltaLng) * Math.cos(lat2);
        double x = Math.cos(lat1) * Math.sin(lat2) -
                Math.sin(lat1) * Math.cos(lat2) * Math.cos(deltaLng);
        double brng = Math.toDegrees(Math.atan2(y, x));
        brng = (brng + 360) % 360;
        return ComputeDirection((float) brng);
    }

    private String translateDirectionToArabic(String dir) {
        switch (dir) {
            case "North": return "الشمال";
            case "Northeast": return "الشمال الشرقي";
            case "East": return "الشرق";
            case "Southeast": return "الجنوب الشرقي";
            case "South": return "الجنوب";
            case "Southwest": return "الجنوب الغربي";
            case "West": return "الغرب";
            case "Northwest": return "الشمال الغربي";
            default: return dir;
        }
    }

    // car button pressed
    public void carBtn(View view){
        Uri gmmIntentUri = Uri.parse("geo:" + lat + "," + lng + "?q=" + lat + "," + lng + "(Destination)&mode=d");
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
        mapIntent.setPackage("com.google.android.apps.maps");
        if (mapIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(mapIntent);
        } else {
            Toast.makeText(this, "Please install Google Maps", Toast.LENGTH_LONG).show();
        }
    }

    // walk button pressed
    public void walkBtn(View view){
        Uri gmmIntentUri = Uri.parse("geo:" + lat + "," + lng + "?q=" + lat + "," + lng + "(Destination)&mode=w");
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
        mapIntent.setPackage("com.google.android.apps.maps");
        if (mapIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(mapIntent);
        } else {
            Toast.makeText(this, "Please install Google Maps", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.postDelayed(runnable = new Runnable() {
            @Override
            public void run() {
                handler.postDelayed(runnable, delayBetweenDistanceDirectionTTS);
                updateDistanceAndDirection();
                speak(1);
            }
        }, delayBetweenDistanceDirectionTTS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mTTS != null) mTTS.stop();
        if (handler != null) handler.removeCallbacks(runnable);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (mTTS != null) mTTS.stop();
        if (handler != null) handler.removeCallbacks(runnable);
        if (mediaPlayer != null) mediaPlayer.stop();
    }

    @Override
    protected void onDestroy() {
        if (mTTS != null) {
            mTTS.stop();
            mTTS.shutdown();
        }
        if (handler != null) handler.removeCallbacks(runnable);
        if (mediaPlayer != null) mediaPlayer.stop();
        super.onDestroy();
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

    // speak method
    public void speak(int Case){
        trigger = false;
        if (loadData().equals("Ar")) {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo netInfo = cm.getActiveNetworkInfo();
            boolean isOnline = netInfo != null && netInfo.isConnectedOrConnecting();
            if(Case ==0){
                sp = name + " " + type + " " + distance + " متر الى " + direction;
                if (isOnline) new SpeechText().execute();
            } else if (Case ==1){
                sp = distance + " متر الى " + direction;
                if (isOnline) new SpeechText().execute();
            }
        } else {
            if (Case ==0) {
                sp = name + " " + type;
                trigger = true;
                ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
                NetworkInfo netInfo = cm.getActiveNetworkInfo();
                boolean isOnline = netInfo != null && netInfo.isConnectedOrConnecting();
                if (isOnline) new SpeechText().execute();
            } else if (Case == 1) {
                mTTS.speak(distance + " meters to the " + direction, TextToSpeech.QUEUE_FLUSH, null);
            }
        }
    }

    private class SpeechText extends AsyncTask<Void, Void, Void> {
        @Override
        protected Void doInBackground(Void... voids) {
            try {
                fetchJsonResponse(sp);
            } catch (Exception e) { e.printStackTrace(); }
            if(trigger){
                try { Thread.sleep(delayAfterName); } catch (InterruptedException e) { e.printStackTrace(); }
                mTTS.speak(distance + " meters to the " + direction, TextToSpeech.QUEUE_FLUSH, null);
            }
            return null;
        }
    }

    private void fetchJsonResponse(final String speech) {
        AudioManager audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        url = "https://translate.google.com.vn/translate_tts?ie=UTF-8&q=" + speech + "&tl=ar&client=tw-ob";
        mediaPlayer = new MediaPlayer();
        mediaPlayer.setAudioStreamType(AudioManager.STREAM_MUSIC);
        try {
            mediaPlayer.setDataSource(url);
            mediaPlayer.prepare();
            delayAfterName = mediaPlayer.getDuration();
            mediaPlayer.start();
        } catch (IOException e) { e.printStackTrace(); }
    }

    public String loadData() {
        SharedPreferences sharedPreferences = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
        return sharedPreferences.getString(LANGUAGE, "Ar");
    }

}
