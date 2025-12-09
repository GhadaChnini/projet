package com.example.project;

import androidx.appcompat.app.AppCompatActivity;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TimePicker;
import android.widget.Toast;

import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;

public class AddEvent extends AppCompatActivity {

    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private Button date_timeButton;
    private EditText Name;
    private Date date;
    private int eventID;
    private int H = 0;
    private int M = 0;

    public static final String SHARED_PREFS = "sharedPrefs";
    public static final String LANGUAGE = "Ar";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        LanguageHelper.setLocale(this, LanguageHelper.loadLanguage(this));
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_event);
        getSupportActionBar().hide();

        Name = findViewById(R.id.name);
        date_timeButton = findViewById(R.id.date_time);

        // Initialize date from Intent extras
        date = new Date();
        date.setYear(getIntent().getIntExtra("year", 0) - 1900);
        date.setMonth(getIntent().getIntExtra("month", 0));
        date.setDate(getIntent().getIntExtra("day", 0));
        date.setHours(0);
        date.setMinutes(0);

        // Set initial date on button
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd hh:mm a");
        date_timeButton.setText(formatter.format(date));

        date_timeButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                handleTimeButton();
            }
        });

        // Handle English language UI
        if (loadData().equals("En")) {
            Name.setHint("Name of the reminder");
            Button button = findViewById(R.id.save);
            button.setText("Save");
            button.setAllCaps(false);
        }
    }

    public void addEvent(View view) {
        if (Name.getText().toString().trim().isEmpty()) {
            if (loadData().equals("En")) {
                Toast.makeText(this, "Name is empty", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "الإسم فارغ", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        DocumentReference userRef = db.collection("users")
                .document(FirebaseAuth.getInstance().getUid());
        DocumentReference newEventRef = userRef.collection("Events").document();

        userRef.get().addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
            @Override
            public void onSuccess(DocumentSnapshot documentSnapshot) {
                User user = documentSnapshot.toObject(User.class);

                // If user doesn't exist, create a default user
                if (user == null) {
                    user = new User();
                    user.setNumOfEvent(0);
                    userRef.set(user);
                }

                eventID = user.getNumOfEvent();
                Event event = new Event(newEventRef.getId(), eventID, Name.getText().toString(), date);

                // Update user's event count
                userRef.update("numOfEvent", FieldValue.increment(1));
                newEventRef.set(event); // Add event to Firestore

                // Set alarm if the event is in the future
                Date now = new Date();
                if (date.after(now)) {
                    AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
                    Intent intent = new Intent(getApplication(), AlertReceiver.class);
                    intent.putExtra("name", event.getName());
                    PendingIntent pendingIntent = PendingIntent.getBroadcast(
                            getApplication(),
                            eventID,
                            intent,
                            PendingIntent.FLAG_IMMUTABLE
                    );
                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, event.getTime().getTime(), pendingIntent);
                }

                // Show success toast
                if (loadData().equals("En")) {
                    Toast.makeText(AddEvent.this, "Reminder has been added", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(AddEvent.this, "تم إضافة التذكير بنجاح", Toast.LENGTH_SHORT).show();
                }

                // Navigate back to Calendar
                Intent intent = new Intent(AddEvent.this, Calendar.class);
                startActivity(intent);
                finish();
            }
        });
    }

    private void handleTimeButton() {
        boolean is24HourFormat = DateFormat.is24HourFormat(this);

        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker timePicker, int hour, int minute) {
                        H = hour;
                        M = minute;
                        date.setHours(hour);
                        date.setMinutes(minute);
                        date.setSeconds(0);

                        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd hh:mm a");
                        date_timeButton.setText(formatter.format(date));
                    }
                },
                H,
                M,
                is24HourFormat
        );

        timePickerDialog.show();
    }

    public String loadData() {
        SharedPreferences sharedPreferences = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
        return sharedPreferences.getString(LANGUAGE, "Ar");
    }

    @Override
    public void onBackPressed() {
        Intent intent = new Intent(AddEvent.this, Calendar.class);
        startActivity(intent);
        finish();
    }
}
