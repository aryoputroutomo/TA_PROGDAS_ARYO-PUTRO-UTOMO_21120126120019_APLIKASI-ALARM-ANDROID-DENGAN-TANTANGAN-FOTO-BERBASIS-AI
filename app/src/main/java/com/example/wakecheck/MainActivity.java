
package com.example.wakecheck;

import android.os.Bundle;
import android.app.TimePickerDialog;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button btnSetAlarm = findViewById(R.id.btnSetAlarm);
        Button btnMission = findViewById(R.id.btnMission);
        TextView tvAlarmTime = findViewById(R.id.tvAlarmTime);

        btnSetAlarm.setOnClickListener(v -> {

            TimePickerDialog timePicker = new TimePickerDialog(
                    this,
                    (view, hourOfDay, minute) -> {

                        String selectedTime = String.format(
                                Locale.getDefault(),
                                "%02d:%02d",
                                hourOfDay,
                                minute
                        );

                        tvAlarmTime.setText(selectedTime);

                        Toast.makeText(this,
                                "Jam alarm dipilih: " + selectedTime,
                                Toast.LENGTH_SHORT).show();
                    },
                    7,
                    0,
                    true
            );

            timePicker.show();
        });

        btnMission.setOnClickListener(v -> {
            Toast.makeText(this,
                    "Misi WakeCheck segera hadir!",
                    Toast.LENGTH_SHORT).show();
        });
    }
}
