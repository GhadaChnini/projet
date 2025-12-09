package com.example.project;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class PersonalProfile extends AppCompatActivity {

    private EditText name, UniversityID, PhoneNumber, DisabilityType, Age;
    private String Gender = "";
    private String TypeOfDisability = "";
    private String DegreeOfDisability = "";
    private User user;
    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    public static final String SHARED_PREFS = "sharedPrefs";
    public static final String LANGUAGE = "Ar";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        LanguageHelper.setLocale(this, LanguageHelper.loadLanguage(this));
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_personal_profile);
        getSupportActionBar().hide();

        // Initialize views
        name = findViewById(R.id.name);
        UniversityID = findViewById(R.id.university_ID);
        PhoneNumber = findViewById(R.id.Phone_Number);
        DisabilityType = findViewById(R.id.DisabilityType);
        Age = findViewById(R.id.ageEditText);

        // Default spinner values
        String[] typeOfDisability = {"-", "سمعية", "بصرية", "حركية", "غير ذلك"};
        String[] degreeOfDisability = {"-", "شديدة", "متوسطة", "خفيفة"};
        String[] genders = {"ذكر", "أنثى"};

        // Language switch
        if (loadData().equals("En")) {
            typeOfDisability = new String[]{"-", "Hearing", "Vision", "Movement", "Other"};
            degreeOfDisability = new String[]{"-", "Strong", "Average", "Little"};
            genders = new String[]{"Male", "Female"};

            ((TextView) findViewById(R.id.header)).setText("Wosool\nPersonal Profile");
            ((TextView) findViewById(R.id.textName)).setText(" Name");
            ((TextView) findViewById(R.id.EditTextID)).setText(" University ID/Employee ID");
            ((TextView) findViewById(R.id.EditTextPhone)).setText(" Phone Number");
            ((TextView) findViewById(R.id.textView1)).setText("Type Of Disability");
            ((TextView) findViewById(R.id.degree)).setText("Degree Of Disability");
            ((TextView) findViewById(R.id.textViewGender)).setText("Gender");
            ((TextView) findViewById(R.id.textViewAge)).setText("Age");
            ((Button) findViewById(R.id.save)).setText("Save");
        }

        // Setup Spinners
        setupSpinner(R.id.spinner1, typeOfDisability);
        setupSpinner(R.id.spinner2, degreeOfDisability);
        setupSpinner(R.id.spinner3, genders);

        // Load user from intent first
        user = (User) getIntent().getSerializableExtra("user");

        if (user != null) {
            populateFields(user);
        } else {
            // If no user passed, fetch from Firestore
            String uid = FirebaseAuth.getInstance().getUid();
            if (uid != null) {
                db.collection("users").document(uid).get()
                        .addOnSuccessListener(documentSnapshot -> {
                            user = documentSnapshot.toObject(User.class);
                            if (user != null) populateFields(user);
                        })
                        .addOnFailureListener(e -> Toast.makeText(this, "Failed to load user", Toast.LENGTH_SHORT).show());
            }
        }

        // EditText listener
        DisabilityType.addTextChangedListener(new TextWatcher() {
            public void afterTextChanged(Editable s) {
                TypeOfDisability = DisabilityType.getText().toString();
            }
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
        });
    }

    private void populateFields(User user) {
        if (user.getName() != null) name.setText(user.getName());
        if (user.getPhoneN() != null) PhoneNumber.setText(user.getPhoneN());
        if (user.getUniversity_ID() != null) UniversityID.setText(user.getUniversity_ID());

        if (user.getType_of_Disability() != null) {
            switch (user.getType_of_Disability()) {
                case "-": setSpinnerSelection(R.id.spinner1, 0); break;
                case "سمعية":
                case "Hearing": setSpinnerSelection(R.id.spinner1, 1); break;
                case "بصرية":
                case "Vision": setSpinnerSelection(R.id.spinner1, 2); break;
                case "حركية":
                case "Movement": setSpinnerSelection(R.id.spinner1, 3); break;
                default:
                    setSpinnerSelection(R.id.spinner1, 4);
                    DisabilityType.setVisibility(View.VISIBLE);
                    DisabilityType.setText(user.getType_of_Disability());
                    break;
            }
        }

        if (user.getDegree_of_disability() != null) {
            switch (user.getDegree_of_disability()) {
                case "-": setSpinnerSelection(R.id.spinner2, 0); break;
                case "شديدة":
                case "Strong": setSpinnerSelection(R.id.spinner2, 1); break;
                case "متوسطة":
                case "Average": setSpinnerSelection(R.id.spinner2, 2); break;
                case "خفيفة":
                case "Little": setSpinnerSelection(R.id.spinner2, 3); break;
            }
        }

        if (user.getGender() != null) {
            setSpinnerSelection(R.id.spinner3, (user.getGender().equals("ذكر") || user.getGender().equals("Male")) ? 0 : 1);
        }

        Age.setText(String.valueOf(user.getAge()));
    }

    private void setupSpinner(int spinnerId, String[] values) {
        Spinner spinner = findViewById(spinnerId);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                String selected = parent.getItemAtPosition(position).toString();
                int parentId = parent.getId();

                if (parentId == R.id.spinner1) {
                    if (selected.equals("غير ذلك") || selected.equals("Other")) {
                        DisabilityType.setVisibility(View.VISIBLE);
                        TypeOfDisability = "";
                    } else {
                        TypeOfDisability = selected;
                        DisabilityType.setVisibility(View.GONE);
                    }
                } else if (parentId == R.id.spinner2) {
                    DegreeOfDisability = selected;
                } else if (parentId == R.id.spinner3) {
                    Gender = selected;
                }
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
    }

    private void setSpinnerSelection(int spinnerId, int position) {
        Spinner spinner = findViewById(spinnerId);
        spinner.setSelection(position);
    }

    public void save(View view) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        db.collection("users").document(uid).update(
                "name", name.getText().toString(),
                "phoneN", PhoneNumber.getText().toString(),
                "university_ID", UniversityID.getText().toString(),
                "type_of_Disability", TypeOfDisability.isEmpty() ? "-" : TypeOfDisability,
                "degree_of_disability", DegreeOfDisability,
                "age", Age.getText().toString().isEmpty() ? 0 : Integer.parseInt(Age.getText().toString()),
                "gender", Gender
        );

        Toast.makeText(this, loadData().equals("En") ? "Saved" : "تم الحفظ بنجاح", Toast.LENGTH_SHORT).show();
        onBackPressed();
    }

    public String loadData() {
        SharedPreferences sharedPreferences = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
        return sharedPreferences.getString(LANGUAGE, "Ar");
    }
}
