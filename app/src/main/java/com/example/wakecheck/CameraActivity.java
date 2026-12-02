
package com.example.wakecheck;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.util.concurrent.ExecutionException;
import java.util.Locale;

public class CameraActivity extends AppCompatActivity {

    private PreviewView viewFinder;
    private ImageCapture imageCapture;

    private String missionTarget;

    private int missionNumber;
    private int totalMissions;

    private TextView tvMissionProgress;
    private TextView tvMissionTarget;
    private TextView tvMissionInstruction;

    private ActivityResultLauncher<String> cameraPermissionLauncher;
    private ActivityResultLauncher<Intent> photoPreviewLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Mengunci tombol Back Android
        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        Toast.makeText(
                                CameraActivity.this,
                                "Selesaikan misi foto terlebih dahulu!",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );

        setContentView(R.layout.activity_camera);

        viewFinder = findViewById(R.id.viewFinder);

        // Menerima informasi misi dari MissionActivity
        missionTarget = getIntent().getStringExtra("missionTarget");

        missionNumber = getIntent().getIntExtra(
                "missionNumber", 1
        );

        totalMissions = getIntent().getIntExtra(
                "totalMissions", 5
        );

        // Menghubungkan komponen kartu misi
        tvMissionProgress = findViewById(R.id.tvMissionProgress);
        tvMissionTarget = findViewById(R.id.tvMissionTarget);
        tvMissionInstruction = findViewById(R.id.tvMissionInstruction);

        // Menampilkan informasi misi
        displayMissionInformation();

        // Menerima hasil dari PhotoPreviewActivity
        photoPreviewLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        setResult(RESULT_OK);
                        finish();
                    }
                }
        );

        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        startCamera();
                    } else {
                        Toast.makeText(
                                this,
                                "Izin kamera diperlukan. Aktifkan izin kamera untuk melanjutkan misi.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );

        Button btnBackCamera = findViewById(R.id.btnBackCamera);
        View btnCapturePhoto = findViewById(R.id.btnCapturePhoto);

        // Menyembunyikan tombol kembali
        btnBackCamera.setVisibility(View.GONE);

        // Tombol foto tetap berfungsi
        btnCapturePhoto.setOnClickListener(v -> {

            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED) {

                takePhoto();

            } else {
                cameraPermissionLauncher.launch(
                        Manifest.permission.CAMERA
                );
            }
        });

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED) {

            startCamera();

        } else {
            cameraPermissionLauncher.launch(
                    Manifest.permission.CAMERA
            );
        }
    }

    // Menampilkan informasi target pada kartu misi
    private void displayMissionInformation() {

        if (missionTarget == null || missionTarget.isEmpty()) {
            missionTarget = "laptop";
        }

        String targetName = missionTarget.toUpperCase(Locale.ROOT);

        tvMissionProgress.setText(
                "MISSION " + missionNumber + "/" + totalMissions
        );

        tvMissionTarget.setText(
                "FOTO " + targetName
        );

        String instruction;

        switch (missionTarget.toLowerCase(Locale.ROOT)) {

            case "laptop":
                instruction = "Arahkan kamera ke laptop, lalu ambil foto.";
                break;

            case "chair":
                instruction = "Arahkan kamera ke kursi, lalu ambil foto.";
                break;

            case "mouse":
                instruction = "Arahkan kamera ke mouse, lalu ambil foto.";
                break;

            case "bottle":
                instruction = "Arahkan kamera ke botol, lalu ambil foto.";
                break;

            case "cup":
                instruction = "Arahkan kamera ke cangkir, lalu ambil foto.";
                break;

            default:
                instruction = "Arahkan kamera ke " + targetName +
                        ", lalu ambil foto.";
                break;
        }

        tvMissionInstruction.setText(instruction);
    }

    private void startCamera() {

        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider =
                        cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();

                preview.setSurfaceProvider(
                        viewFinder.getSurfaceProvider()
                );

                imageCapture = new ImageCapture.Builder()
                        .setCaptureMode(
                                ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
                        )
                        .build();

                CameraSelector cameraSelector =
                        CameraSelector.DEFAULT_BACK_CAMERA;

                cameraProvider.unbindAll();

                cameraProvider.bindToLifecycle(
                        this,
                        cameraSelector,
                        preview,
                        imageCapture
                );

            } catch (ExecutionException | InterruptedException e) {
                Toast.makeText(
                        this,
                        "Gagal membuka kamera",
                        Toast.LENGTH_SHORT
                ).show();
            }

        }, ContextCompat.getMainExecutor(this));
    }

    private void takePhoto() {

        if (imageCapture == null) {
            Toast.makeText(
                    this,
                    "Kamera belum siap",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        File photoDirectory =
                getExternalFilesDir(Environment.DIRECTORY_PICTURES);

        if (photoDirectory == null) {
            photoDirectory = getFilesDir();
        }

        if (!photoDirectory.exists() && !photoDirectory.mkdirs()) {
            Toast.makeText(
                    this,
                    "Gagal membuat folder foto",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        File photoFile = new File(
                photoDirectory,
                "WakeCheck_" + System.currentTimeMillis() + ".jpg"
        );

        ImageCapture.OutputFileOptions outputOptions =
                new ImageCapture.OutputFileOptions.Builder(photoFile)
                        .build();

        imageCapture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageSavedCallback() {

                    @Override
                    public void onImageSaved(
                            ImageCapture.OutputFileResults outputFileResults) {

                        Intent intent = new Intent(
                                CameraActivity.this,
                                PhotoPreviewActivity.class
                        );

                        intent.putExtra(
                                "photoPath",
                                photoFile.getAbsolutePath()
                        );

                        intent.putExtra(
                                "missionTarget",
                                missionTarget
                        );

                        photoPreviewLauncher.launch(intent);
                    }

                    @Override
                    public void onError(ImageCaptureException exception) {
                        Toast.makeText(
                                CameraActivity.this,
                                "Gagal mengambil foto",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );
    }
}
