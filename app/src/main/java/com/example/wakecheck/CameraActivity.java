
package com.example.wakecheck;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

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

public class CameraActivity extends AppCompatActivity {

    private PreviewView viewFinder;
    private ImageCapture imageCapture;

    private String missionTarget;

    private ActivityResultLauncher<String> cameraPermissionLauncher;
    private ActivityResultLauncher<Intent> photoPreviewLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_camera);

        viewFinder = findViewById(R.id.viewFinder);

        missionTarget = getIntent().getStringExtra("missionTarget");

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
                        Toast.makeText(this,
                                "Izin kamera diperlukan",
                                Toast.LENGTH_SHORT).show();
                        finish();
                    }
                }
        );

        Button btnBackCamera = findViewById(R.id.btnBackCamera);
        View btnCapturePhoto = findViewById(R.id.btnCapturePhoto);

        btnBackCamera.setOnClickListener(v -> finish());

        btnCapturePhoto.setOnClickListener(v -> takePhoto());

        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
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
                Toast.makeText(this,
                        "Gagal membuka kamera",
                        Toast.LENGTH_SHORT).show();
            }

        }, ContextCompat.getMainExecutor(this));
    }

    private void takePhoto() {

        if (imageCapture == null) {
            Toast.makeText(this,
                    "Kamera belum siap",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        File photoDirectory =
                getExternalFilesDir(Environment.DIRECTORY_PICTURES);

        if (photoDirectory == null) {
            photoDirectory = getFilesDir();
        }

        if (!photoDirectory.exists() && !photoDirectory.mkdirs()) {
            Toast.makeText(this,
                    "Gagal membuat folder foto",
                    Toast.LENGTH_SHORT).show();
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
                        Toast.makeText(CameraActivity.this,
                                "Gagal mengambil foto",
                                Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }
}
