package com.example.project;

import android.app.AlarmManager;
import android.app.DatePickerDialog;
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
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

public class EventEdit extends AppCompatActivity {

    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private DocumentReference eventRef;
    private EditText nameTextView;
    private Button date_timeButton;
    private Event event;

    public static final String SHARED_PREFS = "sharedPrefs";
    public static final String LANGUAGE = "Ar";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LanguageHelper.setLocale(this, LanguageHelper.loadLanguage(this));
        setContentView(R.layout.activity_event_edit);
        getSupportActionBar().hide();

        nameTextView = findViewById(R.id.name);
        date_timeButton = findViewById(R.id.date_time);
        event = (Event) getIntent().getSerializableExtra("event");

        updateDateTimeButton();

        date_timeButton.setOnClickListener(v -> showDatePicker());

        if (loadData().equals("En")) {
            nameTextView.setHint("Name of the reminder");
            Button saveBtn = findViewById(R.id.save);
            Button removeBtn = findViewById(R.id.remove);
            saveBtn.setAllCaps(false);
            removeBtn.setAllCaps(false);
            saveBtn.setText("Save");
            removeBtn.setText("Remove");
        }
    }

    private void updateDateTimeButton() {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd hh:mm a");
        date_timeButton.setText(formatter.format(event.getTime()));
        nameTextView.setText(event.getName());
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        cal.setTime(event.getTime());

        DatePickerDialog datePicker = new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    cal.set(Calendar.YEAR, year);
                    cal.set(Calendar.MONTH, month);
                    cal.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    showTimePicker(cal);
                },
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));

        datePicker.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        datePicker.show();
    }

    private void showTimePicker(Calendar cal) {
        boolean is24Hour = DateFormat.is24HourFormat(this);
        TimePickerDialog timePicker = new TimePickerDialog(this,
                (view, hourOfDay, minute) -> {
                    cal.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    cal.set(Calendar.MINUTE, minute);
                    cal.set(Calendar.SECOND, 0);
                    event.setTime(cal.getTime());
                    updateDateTimeButton();
                },
                cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), is24Hour);

        timePicker.show();
    }

    public void save(View view) {
        if (nameTextView.getText().toString().isEmpty()) {
            Toast.makeText(this, loadData().equals("En") ? "Name is empty" : "الإسم فارغ", Toast.LENGTH_SHORT).show();
            return;
        }

        event.setName(nameTextView.getText().toString());
        eventRef = db.document(getIntent().getStringExtra("path"));
        eventRef.set(event);

        cancelAlarm(event.getEventID());

        if (event.getTime().after(new Date())) {
            startAlarm(event);
        }

        Toast.makeText(this, loadData().equals("En") ? "Reminder updated" : "تم تعديل التذكير بنجاح", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, com.example.project.Calendar.class));
        finish();
    }

    private void startAlarm(Event event) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, AlertReceiver.class);
        intent.putExtra("name", event.getName());

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                event.getEventID(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        alarmManager.setExact(AlarmManager.RTC_WAKEUP, event.getTime().getTime(), pendingIntent);
    }

    private void cancelAlarm(int id) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, AlertReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, id, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarmManager.cancel(pendingIntent);
    }

    public void delete(View view) {
        cancelAlarm(event.getEventID());
        eventRef = db.document(getIntent().getStringExtra("path"));
        eventRef.delete();

        Toast.makeText(this, loadData().equals("En") ? "Reminder removed" : "تم إزالة التذكير بنجاح", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, com.example.project.Calendar.class));
        finish();
    }

    public String loadData() {
        return getSharedPreferences(SHARED_PREFS, MODE_PRIVATE).getString(LANGUAGE, "Ar");
    }

    @Override
    public void onBackPressed() {
        startActivity(new Intent(this, com.example.project.Calendar.class));
        finish();
    }
}
