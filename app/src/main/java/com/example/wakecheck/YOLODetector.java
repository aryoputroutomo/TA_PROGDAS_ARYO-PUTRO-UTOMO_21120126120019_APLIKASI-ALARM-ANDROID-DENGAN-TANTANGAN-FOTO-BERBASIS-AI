
package com.example.wakecheck;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.Log;

import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class YOLODetector {

    private static final int INPUT_SIZE = 640;
    private static final int NUM_CLASSES = 80;
    private static final int NUM_CANDIDATES = 8400;

    private static final float CONFIDENCE_THRESHOLD = 0.25f;
    private static final float NMS_THRESHOLD = 0.45f;

    private Interpreter interpreter;

    private static final String[] COCO_LABELS = {
            "person", "bicycle", "car", "motorcycle", "airplane",
            "bus", "train", "truck", "boat", "traffic light",
            "fire hydrant", "stop sign", "parking meter", "bench",
            "bird", "cat", "dog", "horse", "sheep",
            "cow", "elephant", "bear", "zebra", "giraffe",
            "backpack", "umbrella", "handbag", "tie", "suitcase",
            "frisbee", "skis", "snowboard", "sports ball", "kite",
            "baseball bat", "baseball glove", "skateboard",
            "surfboard", "tennis racket", "bottle",
            "wine glass", "cup", "fork", "knife", "spoon",
            "bowl", "banana", "apple", "sandwich", "orange",
            "broccoli", "carrot", "hot dog", "pizza", "donut",
            "cake", "chair", "couch", "potted plant", "bed",
            "dining table", "toilet", "tv", "laptop", "mouse",
            "remote", "keyboard", "cell phone", "microwave",
            "oven", "toaster", "sink", "refrigerator", "book",
            "clock", "vase", "scissors", "teddy bear",
            "hair drier", "toothbrush"
    };

    public YOLODetector(Context context) throws IOException {

        Interpreter.Options options = new Interpreter.Options();
        options.setNumThreads(4);

        MappedByteBuffer modelBuffer = loadModel(context);

        interpreter = new Interpreter(modelBuffer, options);

        Log.d("YOLO_INFO", "Input shape: " +
                java.util.Arrays.toString(
                        interpreter.getInputTensor(0).shape()
                ));

        Log.d("YOLO_INFO", "Input type: " +
                interpreter.getInputTensor(0).dataType());

        Log.d("YOLO_INFO", "Output shape: " +
                java.util.Arrays.toString(
                        interpreter.getOutputTensor(0).shape()
                ));

        Log.d("YOLO_INFO", "Output type: " +
                interpreter.getOutputTensor(0).dataType());
    }

    private MappedByteBuffer loadModel(Context context)
            throws IOException {

        AssetFileDescriptor fileDescriptor =
                context.getAssets().openFd("yolov8n.tflite");

        FileInputStream inputStream =
                new FileInputStream(fileDescriptor.getFileDescriptor());

        FileChannel fileChannel = inputStream.getChannel();

        long startOffset = fileDescriptor.getStartOffset();
        long declaredLength = fileDescriptor.getDeclaredLength();

        MappedByteBuffer modelBuffer = fileChannel.map(
                FileChannel.MapMode.READ_ONLY,
                startOffset,
                declaredLength
        );

        inputStream.close();
        fileDescriptor.close();

        return modelBuffer;
    }

    public String getTensorInfo() {

        if (interpreter == null) {
            return "Model belum tersedia.";
        }

        return "Input Shape: " +
                java.util.Arrays.toString(
                        interpreter.getInputTensor(0).shape()
                ) +
                "\nInput Type: " +
                interpreter.getInputTensor(0).dataType() +
                "\nOutput Shape: " +
                java.util.Arrays.toString(
                        interpreter.getOutputTensor(0).shape()
                ) +
                "\nOutput Type: " +
                interpreter.getOutputTensor(0).dataType();
    }

    public List<Detection> detect(Bitmap originalBitmap) {

        if (interpreter == null) {
            throw new IllegalStateException("Model belum dimuat.");
        }

        if (originalBitmap == null) {
            throw new IllegalArgumentException("Foto tidak tersedia.");
        }

        Bitmap inputBitmap = letterbox(originalBitmap);

        try {
            FloatBuffer inputBuffer = preprocess(inputBitmap);

            float[][][] output =
                    new float[1][NUM_CLASSES + 4][NUM_CANDIDATES];

            interpreter.run(inputBuffer, output);

            // DEBUG: CONFIDENCE TERTINGGI

            float maxConfidence = 0f;
            int bestClass = -1;
            int bestCandidate = -1;

            for (int i = 0; i < NUM_CANDIDATES; i++) {

                for (int c = 0; c < NUM_CLASSES; c++) {

                    float confidence = output[0][c + 4][i];

                    if (Float.isFinite(confidence)
                            && confidence > maxConfidence) {

                        maxConfidence = confidence;
                        bestClass = c;
                        bestCandidate = i;
                    }
                }
            }

            Log.d("YOLO_DEBUG",
                    "Max confidence: " + maxConfidence
                            + " | Class: " + bestClass
                            + " | Candidate: " + bestCandidate);

            // DEBUG: KOORDINAT KANDIDAT TERBAIK

            if (bestCandidate >= 0) {

                Log.d("YOLO_DEBUG",
                        "Raw Box: X=" + output[0][0][bestCandidate]
                                + " Y=" + output[0][1][bestCandidate]
                                + " W=" + output[0][2][bestCandidate]
                                + " H=" + output[0][3][bestCandidate]);
            }

            // PROSES DECODE

            List<Detection> detections =
                    decodeOutput(output, originalBitmap);

            Log.d("YOLO_DEBUG",
                    "Detections before NMS: " + detections.size());

            // PROSES NMS

            List<Detection> finalResults = applyNMS(detections);

            Log.d("YOLO_DEBUG",
                    "Detections after NMS: " + finalResults.size());

            return finalResults;

        } finally {
            inputBitmap.recycle();
        }
    }

    private Bitmap letterbox(Bitmap original) {

        int originalWidth = original.getWidth();
        int originalHeight = original.getHeight();

        float scale = Math.min(
                (float) INPUT_SIZE / originalWidth,
                (float) INPUT_SIZE / originalHeight
        );

        int newWidth = Math.round(originalWidth * scale);
        int newHeight = Math.round(originalHeight * scale);

        Bitmap resized = Bitmap.createScaledBitmap(
                original,
                newWidth,
                newHeight,
                true
        );

        Bitmap result = Bitmap.createBitmap(
                INPUT_SIZE,
                INPUT_SIZE,
                Bitmap.Config.ARGB_8888
        );

        Canvas canvas = new Canvas(result);
        canvas.drawColor(Color.rgb(114, 114, 114));

        float left = (INPUT_SIZE - newWidth) / 2f;
        float top = (INPUT_SIZE - newHeight) / 2f;

        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);

        canvas.drawBitmap(
                resized,
                null,
                new RectF(
                        left,
                        top,
                        left + newWidth,
                        top + newHeight
                ),
                paint
        );

        if (resized != original) {
            resized.recycle();
        }

        return result;
    }

    private FloatBuffer preprocess(Bitmap bitmap) {

        int[] pixels = new int[INPUT_SIZE * INPUT_SIZE];

        bitmap.getPixels(
                pixels,
                0,
                INPUT_SIZE,
                0,
                0,
                INPUT_SIZE,
                INPUT_SIZE
        );

        ByteBuffer byteBuffer = ByteBuffer.allocateDirect(
                1 * 3 * INPUT_SIZE * INPUT_SIZE * 4
        );

        byteBuffer.order(ByteOrder.nativeOrder());

        FloatBuffer inputBuffer = byteBuffer.asFloatBuffer();

        int planeSize = INPUT_SIZE * INPUT_SIZE;

        // CHANNEL RED

        for (int i = 0; i < planeSize; i++) {
            inputBuffer.put(
                    ((pixels[i] >> 16) & 0xFF) / 255.0f
            );
        }

        // CHANNEL GREEN

        for (int i = 0; i < planeSize; i++) {
            inputBuffer.put(
                    ((pixels[i] >> 8) & 0xFF) / 255.0f
            );
        }

        // CHANNEL BLUE

        for (int i = 0; i < planeSize; i++) {
            inputBuffer.put(
                    (pixels[i] & 0xFF) / 255.0f
            );
        }

        inputBuffer.rewind();

        return inputBuffer;
    }

    private List<Detection> decodeOutput(
            float[][][] output,
            Bitmap originalBitmap
    ) {

        List<Detection> detections = new ArrayList<>();

        int originalWidth = originalBitmap.getWidth();
        int originalHeight = originalBitmap.getHeight();

        float scale = Math.min(
                (float) INPUT_SIZE / originalWidth,
                (float) INPUT_SIZE / originalHeight
        );

        float resizedWidth = originalWidth * scale;
        float resizedHeight = originalHeight * scale;

        float padX = (INPUT_SIZE - resizedWidth) / 2f;
        float padY = (INPUT_SIZE - resizedHeight) / 2f;

        for (int i = 0; i < NUM_CANDIDATES; i++) {

            // KONVERSI KOORDINAT NORMALIZED KE PIXEL 640x640

            float centerX = output[0][0][i] * INPUT_SIZE;
            float centerY = output[0][1][i] * INPUT_SIZE;
            float width = output[0][2][i] * INPUT_SIZE;
            float height = output[0][3][i] * INPUT_SIZE;

            float maxConfidence = 0f;
            int classId = -1;

            for (int c = 0; c < NUM_CLASSES; c++) {

                float confidence = output[0][c + 4][i];

                if (Float.isFinite(confidence)
                        && confidence > maxConfidence) {

                    maxConfidence = confidence;
                    classId = c;
                }
            }

            if (classId == -1 ||
                    maxConfidence < CONFIDENCE_THRESHOLD) {
                continue;
            }

            // UBAH CENTER XYWH MENJADI KOORDINAT KOTAK

            float x1 = (centerX - width / 2f - padX) / scale;
            float y1 = (centerY - height / 2f - padY) / scale;
            float x2 = (centerX + width / 2f - padX) / scale;
            float y2 = (centerY + height / 2f - padY) / scale;

            // BATASI KOORDINAT SESUAI UKURAN FOTO

            x1 = Math.max(0, Math.min(x1, originalWidth));
            y1 = Math.max(0, Math.min(y1, originalHeight));
            x2 = Math.max(0, Math.min(x2, originalWidth));
            y2 = Math.max(0, Math.min(y2, originalHeight));

            if (x2 <= x1 || y2 <= y1) {
                continue;
            }

            detections.add(
                    new Detection(
                            classId,
                            COCO_LABELS[classId],
                            maxConfidence,
                            x1,
                            y1,
                            x2,
                            y2
                    )
            );
        }

        return detections;
    }

    private List<Detection> applyNMS(
            List<Detection> detections
    ) {

        Collections.sort(
                detections,
                (a, b) -> Float.compare(
                        b.confidence,
                        a.confidence
                )
        );

        List<Detection> results = new ArrayList<>();
        boolean[] removed = new boolean[detections.size()];

        for (int i = 0; i < detections.size(); i++) {

            if (removed[i]) {
                continue;
            }

            Detection current = detections.get(i);
            results.add(current);

            for (int j = i + 1; j < detections.size(); j++) {

                if (removed[j]) {
                    continue;
                }

                Detection next = detections.get(j);

                if (current.classId == next.classId) {

                    float iou = calculateIoU(current, next);

                    if (iou > NMS_THRESHOLD) {
                        removed[j] = true;
                    }
                }
            }
        }

        return results;
    }

    private float calculateIoU(
            Detection a,
            Detection b
    ) {

        float intersectionX1 = Math.max(a.x1, b.x1);
        float intersectionY1 = Math.max(a.y1, b.y1);

        float intersectionX2 = Math.min(a.x2, b.x2);
        float intersectionY2 = Math.min(a.y2, b.y2);

        float intersectionWidth = Math.max(
                0,
                intersectionX2 - intersectionX1
        );

        float intersectionHeight = Math.max(
                0,
                intersectionY2 - intersectionY1
        );

        float intersectionArea =
                intersectionWidth * intersectionHeight;

        float areaA =
                (a.x2 - a.x1) * (a.y2 - a.y1);

        float areaB =
                (b.x2 - b.x1) * (b.y2 - b.y1);

        float unionArea =
                areaA + areaB - intersectionArea;

        if (unionArea <= 0) {
            return 0;
        }

        return intersectionArea / unionArea;
    }

    public static class Detection {

        public final int classId;
        public final String label;
        public final float confidence;

        public final float x1;
        public final float y1;
        public final float x2;
        public final float y2;

        public Detection(
                int classId,
                String label,
                float confidence,
                float x1,
                float y1,
                float x2,
                float y2
        ) {

            this.classId = classId;
            this.label = label;
            this.confidence = confidence;

            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
        }
    }

    public void close() {

        if (interpreter != null) {
            interpreter.close();
            interpreter = null;
        }
    }
}
