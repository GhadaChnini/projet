package com.example.project;

import android.app.Application;
//import com.google.firebase.FirebaseApp;

public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Initialize Firebase here
       // FirebaseApp.initializeApp(this);
    }
}
