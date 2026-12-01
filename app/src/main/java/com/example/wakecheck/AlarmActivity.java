
package com.example.wakecheck;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

public class AlarmActivity extends AppCompatActivity {

    private ActivityResultLauncher<Intent> missionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarm);

        missionLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        stopAlarm();
                        finish();
                    }
                }
        );

        Button btnStopAlarm = findViewById(R.id.btnStopAlarm);
        Button btnStartMission = findViewById(R.id.btnStartMission);

        btnStartMission.setOnClickListener(v -> {
            Intent intent = new Intent(
                    AlarmActivity.this,
                    MissionActivity.class
            );

            missionLauncher.launch(intent);
        });

        btnStopAlarm.setOnClickListener(v -> {
            stopAlarm();
            finish();
        });
    }

    private void stopAlarm() {
        Intent serviceIntent = new Intent(
                AlarmActivity.this,
                AlarmSoundService.class
        );

        stopService(serviceIntent);
    }
}
