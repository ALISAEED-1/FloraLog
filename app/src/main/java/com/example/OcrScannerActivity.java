package com.example;

import android.content.ContentValues;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.data.SessionManager;
import com.example.provider.FloraContentProvider;
import com.example.util.EdgeToEdgeHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.IOException;

/**
 * Assignment 4 (Advanced Optional) - On-device Google ML Kit OCR Image-to-Text Scanner:
 * Uses the zero-permission Android Photo Picker (or a rendered sample nursery tag)
 * to extract plant care labels via ML Kit Text Recognition and save into FloraContentProvider.
 */
public class OcrScannerActivity extends AppCompatActivity {

    private ImageView ivPreview;
    private TextInputEditText etResult;
    private LinearProgressIndicator progressOcr;
    private TextRecognizer textRecognizer;

    private final ActivityResultLauncher<PickVisualMediaRequest> photoPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    runOcrOnUri(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        new SessionManager(this).applySavedTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ocr_scanner);
        EdgeToEdgeHelper.enableAndApplyInsets(this, findViewById(R.id.ocr_root));

        MaterialToolbar toolbar = findViewById(R.id.toolbar_ocr);
        toolbar.setNavigationOnClickListener(v -> finish());

        ivPreview = findViewById(R.id.iv_ocr_preview);
        etResult = findViewById(R.id.et_ocr_result);
        progressOcr = findViewById(R.id.progress_ocr);
        textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

        MaterialButton btnPick = findViewById(R.id.btn_pick_ocr_image);
        MaterialButton btnSample = findViewById(R.id.btn_scan_sample_tag);
        MaterialButton btnSave = findViewById(R.id.btn_save_ocr_plant);

        btnPick.setOnClickListener(v -> photoPickerLauncher.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()
        ));

        btnSample.setOnClickListener(v -> runOcrOnSampleTag());
        btnSave.setOnClickListener(v -> saveExtractedTextAsPlant());
    }

    private void runOcrOnUri(Uri imageUri) {
        ivPreview.setImageURI(imageUri);
        progressOcr.setVisibility(View.VISIBLE);
        try {
            InputImage image = InputImage.fromFilePath(this, imageUri);
            processInputImage(image);
        } catch (IOException e) {
            progressOcr.setVisibility(View.GONE);
            Toast.makeText(this, "Could not load selected image.", Toast.LENGTH_SHORT).show();
        }
    }

    private void runOcrOnSampleTag() {
        Bitmap tagBitmap = createSampleNurseryTagBitmap();
        ivPreview.setImageBitmap(tagBitmap);
        progressOcr.setVisibility(View.VISIBLE);
        InputImage image = InputImage.fromBitmap(tagBitmap, 0);
        processInputImage(image);
    }

    private void processInputImage(InputImage image) {
        textRecognizer.process(image)
                .addOnSuccessListener(visionText -> {
                    progressOcr.setVisibility(View.GONE);
                    String extracted = visionText.getText().trim();
                    if (extracted.isEmpty()) {
                        etResult.setText("");
                        Toast.makeText(this, "No readable text found in image.", Toast.LENGTH_SHORT).show();
                    } else {
                        etResult.setText(extracted);
                        Toast.makeText(this, "ML Kit OCR extracted text successfully!", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    progressOcr.setVisibility(View.GONE);
                    Toast.makeText(this, "OCR failed: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private Bitmap createSampleNurseryTagBitmap() {
        Bitmap bmp = Bitmap.createBitmap(900, 420, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Color.parseColor("#FAF8F2"));

        Paint border = new Paint();
        border.setColor(Color.parseColor("#2D5A3D"));
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(10f);
        canvas.drawRect(24, 24, 876, 396, border);

        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.parseColor("#18241C"));
        titlePaint.setTextSize(54f);
        titlePaint.setFakeBoldText(true);
        canvas.drawText("Rubber Plant", 64, 118, titlePaint);

        Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bodyPaint.setColor(Color.parseColor("#2D5A3D"));
        bodyPaint.setTextSize(38f);
        canvas.drawText("Ficus elastica", 64, 185, bodyPaint);
        bodyPaint.setColor(Color.parseColor("#333333"));
        canvas.drawText("Light: Bright Indirect Sun", 64, 255, bodyPaint);
        canvas.drawText("Water every 8 days when soil dries", 64, 325, bodyPaint);
        return bmp;
    }

    private void saveExtractedTextAsPlant() {
        String text = etResult.getText() != null ? etResult.getText().toString().trim() : "";
        if (TextUtils.isEmpty(text)) {
            Toast.makeText(this, "Scan a plant label first.", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] lines = text.split("\\r?\\n");
        String plantName = lines.length > 0 && !lines[0].trim().isEmpty() ? lines[0].trim() : "Scanned Plant";
        String species = lines.length > 1 && !lines[1].trim().isEmpty() ? lines[1].trim() : "OCR Imported";

        ContentValues cv = new ContentValues();
        cv.put("name", plantName);
        cv.put("species", species);
        cv.put("location", "Indoor Shelf");
        cv.put("sunlight", "Bright Indirect");
        cv.put("watering_days", 7);
        cv.put("last_watered_days_ago", 0);
        cv.put("notes", text);
        cv.put("is_favorite", 0);

        if (getContentResolver().insert(FloraContentProvider.CONTENT_URI_PLANTS, cv) != null) {
            Toast.makeText(this, getString(R.string.msg_plant_added, plantName), Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (textRecognizer != null) {
            textRecognizer.close();
        }
    }
}
