package com.rajai.assistant.camera;

import android.Manifest;
import android.content.pm.PackageManager;
import android.media.Image;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.google.mlkit.vision.face.FaceLandmark;
import com.rajai.assistant.R;
import com.rajai.assistant.prefs.RajPreferences;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FaceRecognitionActivity extends AppCompatActivity {

    private PreviewView previewView;
    private TextView statusText;
    private RajPreferences prefs;
    private ExecutorService cameraExecutor;
    private FaceDetector faceDetector;
    private volatile String latestFaceSignature = "";

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startCamera();
                } else {
                    statusText.setText(R.string.camera_permission_denied);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_face_recognition);

        previewView = findViewById(R.id.cameraPreview);
        statusText = findViewById(R.id.faceStatusText);
        Button btnEnroll = findViewById(R.id.btnEnrollFace);
        Button btnClear = findViewById(R.id.btnClearFace);

        prefs = new RajPreferences(this);
        cameraExecutor = Executors.newSingleThreadExecutor();

        FaceDetectorOptions options = new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .build();
        faceDetector = FaceDetection.getClient(options);

        btnEnroll.setOnClickListener(v -> {
            if (latestFaceSignature.isEmpty()) {
                Toast.makeText(this, "Look at camera first to capture face.", Toast.LENGTH_SHORT).show();
            } else {
                prefs.saveFaceProfile("Owner", latestFaceSignature);
                Toast.makeText(this, "Face saved locally.", Toast.LENGTH_SHORT).show();
            }
        });

        btnClear.setOnClickListener(v -> {
            prefs.clearFaceProfile();
            statusText.setText("Saved face data deleted.");
            finish();
        });

        verifyConsentAndStart();
    }

    private void verifyConsentAndStart() {
        if (prefs.hasFaceConsent()) {
            requestCameraAndStart();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Face Recognition Consent")
                .setMessage("RAJ AI processes camera frames locally on your device only. No face image is uploaded. Allow camera & face recognition?")
                .setCancelable(false)
                .setPositiveButton("Allow", (d, w) -> {
                    prefs.setFaceConsent(true);
                    requestCameraAndStart();
                })
                .setNegativeButton("Decline", (d, w) -> finish())
                .show();
    }

    private void requestCameraAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    @OptIn(markerClass = ExperimentalGetImage.class)
    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                ProcessCameraProvider provider = future.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                ImageAnalysis analysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                analysis.setAnalyzer(cameraExecutor, imageProxy -> {
                    Image mediaImage = imageProxy.getImage();
                    if (mediaImage != null) {
                        InputImage image = InputImage.fromMediaImage(
                                mediaImage, imageProxy.getImageInfo().getRotationDegrees());
                        faceDetector.process(image)
                                .addOnSuccessListener(faces -> {
                                    if (!faces.isEmpty()) {
                                        handleDetectedFace(faces.get(0));
                                    } else {
                                        runOnUiThread(() -> statusText.setText("No face detected."));
                                    }
                                })
                                .addOnCompleteListener(t -> imageProxy.close());
                    } else {
                        imageProxy.close();
                    }
                });

                provider.unbindAll();
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analysis);
            } catch (Exception e) {
                runOnUiThread(() -> statusText.setText("Camera error: " + e.getMessage()));
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void handleDetectedFace(Face face) {
        String sig = computeLandmarkSignature(face);
        latestFaceSignature = sig;

        String saved = prefs.getFaceSignature();
        if (!saved.isEmpty() && !sig.isEmpty() && isSimilarSignature(saved, sig)) {
            runOnUiThread(() -> statusText.setText("Recognized: " + prefs.getFaceOwner()));
        } else {
            runOnUiThread(() -> statusText.setText("Face detected (not enrolled yet)."));
        }
    }

    private String computeLandmarkSignature(Face face) {
        FaceLandmark leftEye = face.getLandmark(FaceLandmark.LEFT_EYE);
        FaceLandmark rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE);
        FaceLandmark nose = face.getLandmark(FaceLandmark.NOSE_BASE);
        if (leftEye == null || rightEye == null || nose == null) return "";

        float eyeDist = Math.abs(rightEye.getPosition().x - leftEye.getPosition().x);
        if (eyeDist < 1f) return "";
        float noseRatio = Math.abs(nose.getPosition().y - leftEye.getPosition().y) / eyeDist;
        return String.format(Locale.US, "%.2f", noseRatio);
    }

    private boolean isSimilarSignature(String a, String b) {
        try {
            return Math.abs(Float.parseFloat(a) - Float.parseFloat(b)) < 0.18f;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (faceDetector != null) faceDetector.close();
        if (cameraExecutor != null) cameraExecutor.shutdown();
    }
}