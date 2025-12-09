package com.example.project;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Locale;

public class Login extends AppCompatActivity {

    private EditText emailEditText, passwordEditText;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    public static final String SHARED_PREFS = "sharedPrefs";
    public static final String LANGUAGE = "Ar";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        LanguageHelper.setLocale(this, LanguageHelper.loadLanguage(this));
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        if (mAuth.getCurrentUser() != null) {
            goToHomePage();
            finish();
        }

        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);

        applyLanguage(loadData());
    }

    private void applyLanguage(String language) {
        Locale locale = language.equals("En") ? new Locale("en") : new Locale("ar");
        Locale.setDefault(locale);
        Configuration config = new Configuration();
        config.locale = locale;
        getBaseContext().getResources().updateConfiguration(config, getBaseContext().getResources().getDisplayMetrics());

        Button loginButton = findViewById(R.id.login);
        Button signUpButton = findViewById(R.id.signUp);
        Button NoLoginButton = findViewById(R.id.noLogin);
        TextView forgotButton = findViewById(R.id.forgot);
        ImageView languageButton = findViewById(R.id.language);

        if (language.equals("Ar")) {
            emailEditText.setHint("البريد الإلكتروني");
            passwordEditText.setHint("كلمة المرور");
            loginButton.setText("تسجيل الدخول");
            signUpButton.setText("إنشاء حساب");
            NoLoginButton.setText("الدخول بدون تسجيل");
            forgotButton.setText("هل نسيت كلمة المرور؟");
        } else {
            emailEditText.setHint("Email");
            passwordEditText.setHint("Password");
            loginButton.setText("Login");
            signUpButton.setText("Sign Up");
            NoLoginButton.setText("Guest Access");
            forgotButton.setText("Forgot Password?");
        }
    }

    public void login(View view) {
        String email = emailEditText.getText().toString();
        String password = passwordEditText.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this,
                    loadData().equals("En") ? "Please fill all fields" : "يرجى ملء جميع الحقول",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        String uid = mAuth.getCurrentUser().getUid();
                        db.collection("users").document(uid).get()
                                .addOnSuccessListener(documentSnapshot -> {
                                    Toast.makeText(this,
                                            loadData().equals("En") ? "Logged in successfully" : "تم تسجيل الدخول بنجاح",
                                            Toast.LENGTH_SHORT).show();
                                    goToHomePage();
                                });
                    } else {
                        Toast.makeText(this,
                                loadData().equals("En") ? "Email or password is wrong" : "البريد الإلكتروني أو كلمة المرور خطأ",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void goToHomePage() {
        startActivity(new Intent(this, Homepage.class));
        finish();
    }

    public void signUp(View view) {
        startActivity(new Intent(this, SignUp.class));
    }

    public void forgot(View view) {
        startActivity(new Intent(this, forgot.class));
    }

    public void noLogin(View view) {
        startActivity(new Intent(this, NoLogin.class));
    }

    public void changeLanguage(View view) {
        saveData(loadData());
        recreate(); // Refresh the activity properly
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
}
