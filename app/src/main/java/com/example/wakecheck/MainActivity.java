
package com.example.wakecheck;

import android.annotation.SuppressLint;
import android.os.Build;
import android.os.Bundle;
import android.app.TimePickerDialog;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.Manifest;
import android.content.pm.PackageManager;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private SharedPreferences preferences;
    private int selectedHour = 7;
    private int selectedMinute = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        preferences = getSharedPreferences(
                "WakeCheckPrefs",
                MODE_PRIVATE
        );

        selectedHour = preferences.getInt("alarmHour", 7);
        selectedMinute = preferences.getInt("alarmMinute", 0);

        // Permission notifikasi Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    100
            );
        }

        Button btnSetAlarm = findViewById(R.id.btnSetAlarm);
        Button btnMission = findViewById(R.id.btnMission);
        TextView tvAlarmTime = findViewById(R.id.tvAlarmTime);

        // Menampilkan waktu alarm tersimpan
        updateAlarmTime(tvAlarmTime);

        // Tombol SET ALARM
        btnSetAlarm.setOnClickListener(v -> {

            new TimePickerDialog(
                    MainActivity.this,
                    (view, hourOfDay, minute) -> {

                        String selectedTime = String.format(
                                Locale.getDefault(),
                                "%02d:%02d",
                                hourOfDay,
                                minute
                        );

                        selectedHour = hourOfDay;
                        selectedMinute = minute;

                        // Simpan waktu alarm
                        preferences.edit()
                                .putInt("alarmHour", selectedHour)
                                .putInt("alarmMinute", selectedMinute)
                                .apply();

                        tvAlarmTime.setText(selectedTime);

                        // Jadwalkan alarm
                        setAlarm(selectedHour, selectedMinute);

                        Toast.makeText(
                                MainActivity.this,
                                "Jam alarm dipilih: " + selectedTime,
                                Toast.LENGTH_SHORT
                        ).show();

                    },
                    selectedHour,
                    selectedMinute,
                    true
            ).show();
        });

        // Tombol MISSION PREVIEW
        btnMission.setOnClickListener(v -> {

            Toast.makeText(
                    MainActivity.this,
                    "Misi WakeCheck segera hadir!",
                    Toast.LENGTH_SHORT
            ).show();

        });
    }

    // Memperbarui tampilan jam
    private void updateAlarmTime(TextView tvAlarmTime) {

        String savedTime = String.format(
                Locale.getDefault(),
                "%02d:%02d",
                selectedHour,
                selectedMinute
        );

        tvAlarmTime.setText(savedTime);
    }

    // Menjadwalkan alarm
    @SuppressLint("ScheduleExactAlarm")
    private void setAlarm(int hour, int minute) {

        AlarmManager alarmManager =
                (AlarmManager) getSystemService(ALARM_SERVICE);

        if (alarmManager == null) {

            Toast.makeText(
                    this,
                    "AlarmManager tidak tersedia!",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        Intent intent = new Intent(
                this,
                AlarmReceiver.class
        );

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                        PendingIntent.FLAG_IMMUTABLE
        );

        Calendar calendar = Calendar.getInstance();

        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);

        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

            if (!alarmManager.canScheduleExactAlarms()) {

                Toast.makeText(
                        this,
                        "Izin alarm tepat belum diberikan!",
                        Toast.LENGTH_LONG
                ).show();

                return;
            }

            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.getTimeInMillis(),
                    pendingIntent
            );

        } else {

            alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    calendar.getTimeInMillis(),
                    pendingIntent
            );
        }

        Toast.makeText(
                this,
                "Alarm berhasil dijadwalkan!",
                Toast.LENGTH_LONG
        ).show();
    }
}
