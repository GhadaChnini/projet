package com.example.project;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.animation.ScaleAnimation;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class Homepage extends AppCompatActivity {

    private FirebaseAuth mAuth = FirebaseAuth.getInstance();
    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private User user;

    public static final String SHARED_PREFS = "sharedPrefs";
    public static final String LANGUAGE = "Ar";
    private long pressedTime;

    private android.location.LocationManager locationManager;
    public static android.location.Location mLastKnownLocation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Apply saved language BEFORE setContentView
        applyLanguage(loadData());

        setContentView(R.layout.activity_homepage);
        getSupportActionBar().hide();

        locationManager = (android.location.LocationManager) getSystemService(Context.LOCATION_SERVICE);
        startLocationUpdates();

        addDynamicBlobs();
    }

    // ---------------- Language methods ----------------
    private void applyLanguage(String language) {
        Locale locale = language.equals("En") ? new Locale("en") : new Locale("ar");
        Locale.setDefault(locale);

        SharedPreferences sharedPreferences = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(LANGUAGE, language);
        editor.apply();
    }

    public void changeLanguage(View view) {
        String currentLanguage = loadData();
        saveData(currentLanguage);
        recreate(); // refresh activity
    }

    private void saveData(String currentLanguage) {
        SharedPreferences sharedPreferences = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(LANGUAGE, currentLanguage.equals("Ar") ? "En" : "Ar");
        editor.apply();
    }

    private String loadData() {
        SharedPreferences sharedPreferences = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
        return sharedPreferences.getString(LANGUAGE, "Ar");
    }

    // ---------------- Location ----------------
    private void startLocationUpdates() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1001);
        } else {
            try {
                locationManager.requestLocationUpdates(
                        android.location.LocationManager.GPS_PROVIDER,
                        10000,
                        0,
                        locationListener
                );
            } catch (SecurityException e) {
                e.printStackTrace();
            }
        }
    }

    private final android.location.LocationListener locationListener = location -> {
        mLastKnownLocation = location;
    };

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1001 && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startLocationUpdates();
        }
    }

    // ---------------- UI Buttons (Dynamic Blobs) ----------------
    private void addDynamicBlobs() {
        RelativeLayout container = findViewById(R.id.randomContainer);

        String[] labelsAr = {"الملف الشخصي","الخرائط","تواصل","مكالمة طارئة","التقويم","تواصل معنا"};
        String[] labelsEn = {"Profile","Maps","Communicate","Emergency Call","Calendar","Contact Us"};
        String[] labels = loadData().equals("En") ? labelsEn : labelsAr;

        int[][] positionsPercent = {
                {10, 12},  // Profile – top-left
                {60, 12},  // Maps – top-right
                {10, 45},  // Communicate – middle-left
                {55, 45},  // Emergency Call – middle-right
                {15, 70},  // Calendar – bottom-left
                {55, 70}   // Contact Us – bottom-right
        };


        SharedPreferences prefs = getSharedPreferences("blobPrefs", MODE_PRIVATE);
        Random random = new Random();

        container.post(() -> {
            int width = container.getWidth();
            int height = container.getHeight();

            for (int i = 0; i < labels.length; i++) {

                // --- Load or generate blob size ---
                int sizeDp = prefs.getInt("size_" + i, -1);
                if (sizeDp == -1) {
                    sizeDp = 130 + random.nextInt(60);
                    prefs.edit().putInt("size_" + i, sizeDp).apply();
                }
                int sizePx = dpToPx(sizeDp);

                // --- Load or generate blob color ---
                int r = prefs.getInt("r_" + i, -1);
                int g = prefs.getInt("g_" + i, -1);
                int b = prefs.getInt("b_" + i, -1);
                if (r == -1 || g == -1 || b == -1) {
                    r = 100 + random.nextInt(156);
                    g = 100 + random.nextInt(156);
                    b = 100 + random.nextInt(156);
                    prefs.edit()
                            .putInt("r_" + i, r)
                            .putInt("g_" + i, g)
                            .putInt("b_" + i, b)
                            .apply();
                }

                // --- Load or generate blob rotation ---
                float rotation = prefs.getFloat("rotation_" + i, -1);
                if (rotation == -1) {
                    rotation = random.nextInt(360);
                    prefs.edit().putFloat("rotation_" + i, rotation).apply();
                }

                // --- Dynamic Blob Shape ---
                ImageView blob = new ImageView(this);
                blob.setImageResource(R.drawable.blob);
                blob.setColorFilter(Color.rgb(r, g, b));
                blob.setRotation(rotation);

                RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(sizePx, sizePx);
                blob.setLayoutParams(params);

                int left = width * positionsPercent[i][0] / 100;
                int top = height * positionsPercent[i][1] / 100;
                blob.setX(left);
                blob.setY(top);

                // --- Label ---
                TextView label = new TextView(this);
                label.setText(labels[i]);
                label.setTextColor(Color.WHITE);
                label.setGravity(Gravity.CENTER);
                label.setTextSize(14);

                RelativeLayout.LayoutParams labelParams = new RelativeLayout.LayoutParams(sizePx, sizePx);
                label.setLayoutParams(labelParams);
                label.setX(left);
                label.setY(top);

                // --- Click listener ---
                int finalI = i;
                View.OnClickListener click = v -> {
                    ScaleAnimation anim = new ScaleAnimation(
                            1f, 0.95f, 1f, 0.95f,
                            ScaleAnimation.RELATIVE_TO_SELF, 0.5f,
                            ScaleAnimation.RELATIVE_TO_SELF, 0.5f
                    );
                    anim.setDuration(100);
                    anim.setRepeatCount(1);
                    anim.setRepeatMode(ScaleAnimation.REVERSE);
                    v.startAnimation(anim);

                    switch (finalI) {
                        case 0: personalProfile(); break;
                        case 1: openMaps(); break;
                        case 2: communicate(); break;
                        case 3: emergencyCall(); break;
                        case 4: openCalendar(); break;
                        case 5: feedbackForm(); break;
                    }
                };

                blob.setOnClickListener(click);
                label.setOnClickListener(click);

                container.addView(blob);
                container.addView(label);
            }
        });
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    // ---------------- Button methods ----------------
    public void signOut(View view) {
        mAuth.signOut();
        finish();
        startActivity(new Intent(this, Login.class));
    }

    public void personalProfile() {
        DocumentReference userRef = db.collection("users").document(FirebaseAuth.getInstance().getUid());
        userRef.get().addOnSuccessListener(documentSnapshot -> {
            user = documentSnapshot.toObject(User.class);
            Intent intent = new Intent(getApplicationContext(), PersonalProfile.class);
            intent.putExtra("user", user);
            startActivity(intent);
        });
    }

    public void openMaps() {
        startActivity(new Intent(this, HomeMaps.class));
    }

    public void communicate() {
        startActivity(new Intent(this, Conversation.class));
    }

    public void emergencyCall() {
        if (mLastKnownLocation != null) {
            String phone = "0114696414"; // fixed emergency number
            Intent callIntent = new Intent(Intent.ACTION_DIAL);
            callIntent.setData(android.net.Uri.parse("tel:" + phone));
            startActivity(callIntent);

            // Save last known location to Firestore
            String mapsUrl = "http://www.openstreetmap.org/?mlat=" +
                    mLastKnownLocation.getLatitude() + "&mlon=" +
                    mLastKnownLocation.getLongitude();
            Map<String, String> data = new HashMap<>();
            data.put("Last Location", mapsUrl);
            db.collection("users").document(FirebaseAuth.getInstance().getUid())
                    .set(data, SetOptions.merge());
        } else {
            Toast.makeText(this, "Location not available", Toast.LENGTH_SHORT).show();
        }
    }

    public void openCalendar() {
        startActivity(new Intent(this, Calendar.class));
    }

    public void feedbackForm() {
        startActivity(new Intent(this, FeedBack.class));
    }

    @Override
    public void onBackPressed() {
        if (pressedTime + 2000 > System.currentTimeMillis()) {
            super.onBackPressed();
            finish();
        } else {
            Toast.makeText(this,
                    loadData().equals("En") ? "Press back again to exit" : "إضغط مره اخرى للخروج",
                    Toast.LENGTH_SHORT).show();
        }
        pressedTime = System.currentTimeMillis();
    }
}
