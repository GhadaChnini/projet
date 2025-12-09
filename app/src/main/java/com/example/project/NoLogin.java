package com.example.project;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class NoLogin extends AppCompatActivity {

    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    public static final String SHARED_PREFS = "sharedPrefs";
    public static final String LANGUAGE = "Ar";
    private long pressedTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        LanguageHelper.setLocale(this, LanguageHelper.loadLanguage(this));
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_no_login);
        getSupportActionBar().hide();

        if(loadData().equals("En")) {
            Button button2 = findViewById(R.id.b2);
            Button button3 = findViewById(R.id.b3);
            Button button4 = findViewById(R.id.b4);
            Button button6 = findViewById(R.id.b6);

            button2.setAllCaps(false);
            button3.setAllCaps(false);
            button4.setAllCaps(false);
            button6.setAllCaps(false);

            button2.setText("  Maps");
            button3.setText("  Dialog");
            button4.setText("  Emergency call");
            button6.setText("  Contact Us");

            button2.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.map, 0);
            button3.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.communicate, 0);
            button4.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.video_call, 0);
            button6.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.contact, 0);
        }
    }

    // Button actions
    public void map(View view) {
        startActivity(new Intent(this, HomeMaps.class));
    }

    public void communicate(View view) {
        startActivity(new Intent(this, Conversation.class));
    }

    public void assistanceVideoCall(View view) {
        getLocation();
        Intent duo = new Intent("com.google.android.apps.tachyon.action.CALL");
        duo.setData(Uri.parse("tel:0114696414"));
        duo.setPackage("com.google.android.apps.tachyon");
        startActivity(Intent.createChooser(duo, "Duo is not installed."));
    }

    public void feedbackForm(View view) {
        startActivity(new Intent(this, FeedBack.class));
    }

    public void changeLanguage(View view){
        String currentLanguage = loadData();
        saveData(currentLanguage);
        finish();
        startActivity(getIntent());
    }

    @Override
    public void onBackPressed() {
        if (pressedTime + 2000 > System.currentTimeMillis()) {
            super.onBackPressed();
            finish();
        } else {
            String msg = loadData().equals("En") ? "Press back again to exit" : "إضغط مره اخرى للخروج";
            Toast.makeText(getBaseContext(), msg, Toast.LENGTH_SHORT).show();
        }
        pressedTime = System.currentTimeMillis();
    }

    // Location using LocationManager
    void getLocation() {
        LocationManager locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1001);
            return;
        }

        locationManager.requestSingleUpdate(LocationManager.GPS_PROVIDER, new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location location) {
                if (location != null) {
                    double lat = location.getLatitude();
                    double lng = location.getLongitude();
                    Log.d("TAG", "Location: " + lat + ", " + lng);

                    String googleMap = "http://www.google.com/maps/place/" + lat + "," + lng;
                    Map<String, String> data = new HashMap<>();
                    data.put("Location", googleMap);

                    Date date = new Date();
                    String docId = "(" + (date.getYear() + 1900) + "-" + (date.getMonth() + 1) + "-" + date.getDate() + ")"
                            + "(" + date.getHours() + "-" + date.getMinutes() + "-" + date.getSeconds() + ")";

                    db.collection("noneUsers").document(docId).set(data, SetOptions.merge());
                }
            }

            @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
            @Override public void onProviderEnabled(@NonNull String provider) {}
            @Override public void onProviderDisabled(@NonNull String provider) {}
        }, Looper.getMainLooper());
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == 1001 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            getLocation();
        }
    }

    // Language helper
    public void saveData(String currentLanguage) {
        SharedPreferences sharedPreferences = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(LANGUAGE, currentLanguage.equals("Ar") ? "En" : "Ar");
        editor.apply();
    }

    public String loadData() {
        SharedPreferences sharedPreferences = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
        return sharedPreferences.getString(LANGUAGE, "Ar");
    }
}
