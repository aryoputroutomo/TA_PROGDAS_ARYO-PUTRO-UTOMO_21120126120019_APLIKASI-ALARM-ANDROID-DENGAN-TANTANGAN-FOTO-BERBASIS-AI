
package com.example.wakecheck;

import android.os.Bundle;
import android.content.Intent;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public class MissionActivity extends AppCompatActivity {

    private static final String MISSION_TARGET = "laptop";

    private ActivityResultLauncher<Intent> cameraLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_mission);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {
                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );

        // Menerima hasil dari CameraActivity
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        setResult(RESULT_OK);
                        finish();
                    }
                }
        );

        TextView tvMissionDescription =
                findViewById(R.id.tvMissionDescription);

        Button btnStopAlarm = findViewById(R.id.btnStopAlarm);
        Button btnTakePhoto = findViewById(R.id.btnTakePhoto);

        tvMissionDescription.setText(
                "Find a LAPTOP to complete your mission!"
        );

        btnTakePhoto.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MissionActivity.this,
                    CameraActivity.class
            );

            intent.putExtra("missionTarget", MISSION_TARGET);

            cameraLauncher.launch(intent);
        });

        btnStopAlarm.setOnClickListener(v -> {
            setResult(RESULT_OK);
            finish();
        });
    }
}
