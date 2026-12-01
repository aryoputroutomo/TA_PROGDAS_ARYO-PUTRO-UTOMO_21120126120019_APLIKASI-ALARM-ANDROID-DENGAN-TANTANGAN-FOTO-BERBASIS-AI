
package com.example.wakecheck;

import android.os.Bundle;
import android.content.Intent;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Queue;
import java.util.ArrayDeque;

public class MissionActivity extends AppCompatActivity {

    private ActivityResultLauncher<Intent> cameraLauncher;

    private TextView tvMissionDescription;

    private Queue<String> missionQueue;

    private int missionNumber = 0;

    private static final int TOTAL_MISSIONS = 5;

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

        tvMissionDescription =
                findViewById(R.id.tvMissionDescription);

        Button btnStopAlarm =
                findViewById(R.id.btnStopAlarm);

        Button btnTakePhoto =
                findViewById(R.id.btnTakePhoto);

        // Tombol stop disembunyikan
        btnStopAlarm.setVisibility(View.GONE);

        // Membuat antrean misi
        missionQueue = new ArrayDeque<>();

        missionQueue.offer("laptop");
        missionQueue.offer("chair");
        missionQueue.offer("mouse");
        missionQueue.offer("bottle");
        missionQueue.offer("cup");

        // Menerima hasil dari CameraActivity
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {

                    if (result.getResultCode() == RESULT_OK) {

                        // Hapus target hanya setelah berhasil
                        missionQueue.poll();

                        if (missionQueue.isEmpty()) {

                            tvMissionDescription.setText(
                                    "ALL MISSIONS COMPLETED!"
                            );

                            setResult(RESULT_OK);
                            finish();

                        } else {

                            launchNextMission();
                        }
                    }
                }
        );

        tvMissionDescription.setText(
                "WakeCheck Missions\n\n" +
                        "Complete all 5 missions to stop the alarm!"
        );

        btnTakePhoto.setText("START MISSION");

        btnTakePhoto.setOnClickListener(v -> {
            launchNextMission();
        });
    }

    private void launchNextMission() {

        // Mengambil target tanpa menghapusnya dari Queue
        String currentTarget = missionQueue.peek();

        if (currentTarget == null) {
            setResult(RESULT_OK);
            finish();
            return;
        }

        // Menghitung nomor misi berdasarkan isi Queue
        missionNumber = TOTAL_MISSIONS - missionQueue.size() + 1;

        tvMissionDescription.setText(
                "MISSION " + missionNumber + " OF " +
                        TOTAL_MISSIONS + "\n\n" +
                        "Find a " + currentTarget.toUpperCase() +
                        " to complete your mission!"
        );

        Intent intent = new Intent(
                MissionActivity.this,
                CameraActivity.class
        );

        intent.putExtra("missionTarget", currentTarget);
        intent.putExtra("missionNumber", missionNumber);
        intent.putExtra("totalMissions", TOTAL_MISSIONS);

        cameraLauncher.launch(intent);
    }
}
