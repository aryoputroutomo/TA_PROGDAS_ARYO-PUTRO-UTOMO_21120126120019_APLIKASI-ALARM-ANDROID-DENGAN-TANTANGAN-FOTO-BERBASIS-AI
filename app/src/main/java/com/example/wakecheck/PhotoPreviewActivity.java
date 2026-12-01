
package com.example.wakecheck;

import android.os.Bundle;
import android.content.Intent;
import android.widget.Button;
import android.widget.ImageView;
import android.net.Uri;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

public class PhotoPreviewActivity extends AppCompatActivity {

    private String photoPath;
    private String missionTarget;

    private ActivityResultLauncher<Intent> detectionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_photo_preview);

        ImageView ivPhotoPreview = findViewById(R.id.ivPhotoPreview);
        Button btnRetake = findViewById(R.id.btnRetake);
        Button btnContinue = findViewById(R.id.btnContinue);

        photoPath = getIntent().getStringExtra("photoPath");
        missionTarget = getIntent().getStringExtra("missionTarget");

        // Menerima hasil dari DetectionActivity
        detectionLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        setResult(RESULT_OK);
                        finish();
                    }
                }
        );

        if (photoPath != null) {
            ivPhotoPreview.setImageURI(
                    Uri.fromFile(new java.io.File(photoPath))
            );
        }

        btnRetake.setOnClickListener(v -> {
            finish();
        });

        btnContinue.setOnClickListener(v -> {

            Intent intent = new Intent(
                    PhotoPreviewActivity.this,
                    DetectionActivity.class
            );

            intent.putExtra("photoPath", photoPath);
            intent.putExtra("missionTarget", missionTarget);

            detectionLauncher.launch(intent);
        });
    }
}
