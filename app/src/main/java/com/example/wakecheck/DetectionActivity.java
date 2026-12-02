
package com.example.wakecheck;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DetectionActivity extends AppCompatActivity {

    private ImageView ivDetectionPhoto;
    private TextView tvDetectionStatus;
    private Button btnRetakeDetection;

    private String photoPath;
    private String missionTarget;

    private YOLODetector yoloDetector;

    private SharedPreferences missionPrefs;

    private ActivityResultLauncher<Intent> mathChallengeLauncher;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private static final int MAX_FAILED_ATTEMPTS = 3;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // BLOKIR TOMBOL BACK ANDROID
        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        Toast.makeText(
                                DetectionActivity.this,
                                "Selesaikan misi WakeCheck terlebih dahulu!",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );

        setContentView(R.layout.activity_detection);

        ivDetectionPhoto = findViewById(R.id.ivDetectionPhoto);
        tvDetectionStatus = findViewById(R.id.tvDetectionStatus);
        btnRetakeDetection = findViewById(R.id.btnRetakeDetection);

        btnRetakeDetection.setVisibility(Button.GONE);

        photoPath = getIntent().getStringExtra("photoPath");
        missionTarget = getIntent().getStringExtra("missionTarget");

        if (missionTarget == null || missionTarget.isEmpty()) {
            missionTarget = "laptop";
        }

        missionPrefs = getSharedPreferences(
                MissionActivity.PREF_NAME,
                MODE_PRIVATE
        );

        // TOMBOL AMBIL FOTO KEMBALI
        btnRetakeDetection.setOnClickListener(v -> {

            Intent intent = new Intent(
                    DetectionActivity.this,
                    CameraActivity.class
            );

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_CLEAR_TOP |
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
            );

            startActivity(intent);
            finish();
        });

        // MENERIMA HASIL MATH CHALLENGE
        mathChallengeLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {

                    if (result.getResultCode() == RESULT_OK) {

                        missionPrefs.edit()
                                .remove(
                                        MissionActivity.KEY_FAILED_PREFIX
                                                + missionTarget
                                )
                                .apply();

                        setResult(RESULT_OK);
                        finish();

                    } else {

                        tvDetectionStatus.setText(
                                "Math Challenge belum selesai.\n\n" +
                                        "Kamu masih bisa mencoba tantangan lagi."
                        );
                    }
                }
        );

        if (photoPath != null) {

            File photoFile = new File(photoPath);

            if (photoFile.exists()) {

                ivDetectionPhoto.setImageURI(
                        android.net.Uri.fromFile(photoFile)
                );

                tvDetectionStatus.setText(
                        "Target misi: " +
                                missionTarget.toUpperCase(Locale.ROOT) +
                                "\nFoto berhasil dimuat.\nMemuat model AI..."
                );

                loadYOLOModel();

            } else {

                tvDetectionStatus.setText("Foto tidak ditemukan.");
            }

        } else {

            tvDetectionStatus.setText("Tidak ada foto yang diterima.");
        }
    }

    private void loadYOLOModel() {

        executor.execute(() -> {

            try {

                yoloDetector = new YOLODetector(this);

                runOnUiThread(() -> {

                    if (!isFinishing() && !isDestroyed()) {

                        tvDetectionStatus.setText(
                                "Model YOLOv8n berhasil dimuat!\n\n" +
                                        "Memulai deteksi objek..."
                        );
                    }
                });

                runDetection();

            } catch (Exception e) {

                runOnUiThread(() -> {

                    if (!isFinishing() && !isDestroyed()) {

                        tvDetectionStatus.setText(
                                "Gagal memuat model AI:\n" +
                                        e.getMessage()
                        );
                    }
                });
            }
        });
    }

    private void runDetection() {

        Bitmap bitmap = null;

        try {

            bitmap = BitmapFactory.decodeFile(photoPath);

            if (bitmap == null) {
                throw new IOException("Gagal membaca foto.");
            }

            List<YOLODetector.Detection> results =
                    yoloDetector.detect(bitmap);

            Bitmap annotatedBitmap = drawDetectionBoxes(
                    bitmap,
                    results
            );

            // VALIDASI TARGET MISI

            boolean targetFound = false;

            for (YOLODetector.Detection detection : results) {

                if (detection.label.equalsIgnoreCase(missionTarget)) {
                    targetFound = true;
                    break;
                }
            }

            StringBuilder resultText = new StringBuilder();

            resultText.append("TARGET MISI: ")
                    .append(missionTarget.toUpperCase(Locale.ROOT))
                    .append("\n\n");

            if (targetFound) {

                resultText.append("MISI BERHASIL!\n")
                        .append("Target berhasil ditemukan.\n\n");

            } else {

                resultText.append("MISI BELUM BERHASIL.\n")
                        .append("Objek target belum ditemukan.\n\n");
            }

            if (results.isEmpty()) {

                resultText.append(
                        "TIDAK ADA OBJEK YANG TERDETEKSI.\n\n"
                );

            } else {

                resultText.append("OBJEK TERDETEKSI\n\n");

                for (int i = 0; i < results.size(); i++) {

                    YOLODetector.Detection detection =
                            results.get(i);

                    float confidence =
                            detection.confidence * 100f;

                    resultText.append(i + 1)
                            .append(". ")
                            .append(detection.label)
                            .append("\nConfidence: ")
                            .append(String.format(
                                    Locale.US,
                                    "%.2f%%",
                                    confidence
                            ))
                            .append("\n\n");
                }
            }

            final String finalResult = resultText.toString();
            final boolean missionCompleted = targetFound;

            runOnUiThread(() -> {

                if (!isFinishing() && !isDestroyed()) {

                    ivDetectionPhoto.setImageBitmap(
                            annotatedBitmap
                    );

                    tvDetectionStatus.setText(finalResult);

                    if (missionCompleted) {

                        // TARGET DITEMUKAN

                        btnRetakeDetection.setVisibility(Button.GONE);

                        missionPrefs.edit()
                                .remove(
                                        MissionActivity.KEY_FAILED_PREFIX
                                                + missionTarget
                                )
                                .apply();

                        Toast.makeText(
                                DetectionActivity.this,
                                "Misi berhasil!",
                                Toast.LENGTH_LONG
                        ).show();

                        setResult(RESULT_OK);

                        new Handler(Looper.getMainLooper()).postDelayed(
                                this::finish,
                                1500
                        );

                    } else {

                        // TARGET TIDAK DITEMUKAN

                        handleFailedAttempt();
                    }
                }
            });

        } catch (Exception e) {

            runOnUiThread(() -> {

                if (!isFinishing() && !isDestroyed()) {

                    tvDetectionStatus.setText(
                            "Deteksi gagal:\n" + e.getMessage()
                    );
                }
            });

        } finally {

            if (bitmap != null && !bitmap.isRecycled()) {
                bitmap.recycle();
            }
        }
    }

    private void handleFailedAttempt() {

        String key = MissionActivity.KEY_FAILED_PREFIX
                + missionTarget;

        int failedAttempts = missionPrefs.getInt(key, 0) + 1;

        missionPrefs.edit()
                .putInt(key, failedAttempts)
                .apply();

        if (failedAttempts >= MAX_FAILED_ATTEMPTS) {

            btnRetakeDetection.setVisibility(Button.GONE);

            tvDetectionStatus.setText(
                    "TARGET TIDAK DITEMUKAN.\n\n" +
                            "Kamu sudah gagal 3 kali.\n" +
                            "Beralih ke Math Challenge..."
            );

            new Handler(Looper.getMainLooper()).postDelayed(() -> {

                if (!isFinishing() && !isDestroyed()) {

                    Intent intent = new Intent(
                            DetectionActivity.this,
                            MathChallengeActivity.class
                    );

                    intent.putExtra("missionTarget", missionTarget);

                    mathChallengeLauncher.launch(intent);
                }

            }, 1200);

        } else {

            int remainingAttempts =
                    MAX_FAILED_ATTEMPTS - failedAttempts;

            tvDetectionStatus.setText(
                    "MISI BELUM BERHASIL.\n\n" +
                            "Objek target belum ditemukan.\n\n" +
                            "Percobaan gagal: " +
                            failedAttempts + "/" + MAX_FAILED_ATTEMPTS +
                            "\nKesempatan tersisa: " + remainingAttempts
            );

            // TAMPILKAN TOMBOL FOTO ULANG
            btnRetakeDetection.setVisibility(Button.VISIBLE);
        }
    }

    // MENGGAMBAR BOUNDING BOX PADA FOTO

    private Bitmap drawDetectionBoxes(
            Bitmap originalBitmap,
            List<YOLODetector.Detection> detections
    ) {

        Bitmap resultBitmap = originalBitmap.copy(
                Bitmap.Config.ARGB_8888,
                true
        );

        Canvas canvas = new Canvas(resultBitmap);

        Paint boxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        boxPaint.setColor(Color.rgb(85, 214, 232));
        boxPaint.setStyle(Paint.Style.STROKE);
        boxPaint.setStrokeWidth(
                Math.max(3f, originalBitmap.getWidth() * 0.004f)
        );

        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(
                Math.max(24f, originalBitmap.getWidth() * 0.035f)
        );
        textPaint.setStyle(Paint.Style.FILL);
        textPaint.setFakeBoldText(true);

        Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        backgroundPaint.setColor(Color.rgb(16, 24, 32));
        backgroundPaint.setStyle(Paint.Style.FILL);

        for (YOLODetector.Detection detection : detections) {

            RectF box = new RectF(
                    detection.x1,
                    detection.y1,
                    detection.x2,
                    detection.y2
            );

            canvas.drawRect(box, boxPaint);

            String label = String.format(
                    Locale.US,
                    "%s %.1f%%",
                    detection.label,
                    detection.confidence * 100f
            );

            float textWidth = textPaint.measureText(label);
            float textHeight = textPaint.getTextSize();

            float labelLeft = Math.max(0, box.left);
            float labelTop = Math.max(0, box.top - textHeight - 16);

            canvas.drawRect(
                    labelLeft,
                    labelTop,
                    labelLeft + textWidth + 20,
                    labelTop + textHeight + 16,
                    backgroundPaint
            );

            canvas.drawText(
                    label,
                    labelLeft + 10,
                    labelTop + textHeight + 4,
                    textPaint
            );
        }

        return resultBitmap;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        executor.execute(() -> {

            if (yoloDetector != null) {
                yoloDetector.close();
                yoloDetector = null;
            }
        });

        executor.shutdown();
    }
}
