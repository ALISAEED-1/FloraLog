package com.example;

import android.content.ContentValues;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.data.SessionManager;
import com.example.network.BotanicalApiClient;
import com.example.network.BotanicalApiService;
import com.example.provider.FloraContentProvider;
import com.example.util.EdgeToEdgeHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONObject;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Assignment 4 - REST Web Services Screen (Retrofit + OkHttp):
 * Fetches live botanical JSON profiles from the Wikimedia REST API,
 * displays formatted JSON matching Postman output, and saves results via FloraContentProvider.
 */
public class PlantLookupActivity extends AppCompatActivity {

    private TextInputEditText etQuery;
    private LinearProgressIndicator progressBar;
    private MaterialCardView cardResult;
    private TextView tvEndpointBadge;
    private TextView tvTitle;
    private TextView tvDescription;
    private TextView tvExtract;
    private TextView tvRawJson;

    private String lastTitle = "";
    private String lastDescription = "";
    private String lastExtract = "";
    private String lastArticleUrl = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        new SessionManager(this).applySavedTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_plant_lookup);
        EdgeToEdgeHelper.enableAndApplyInsets(this, findViewById(R.id.lookup_root));

        MaterialToolbar toolbar = findViewById(R.id.toolbar_lookup);
        toolbar.setNavigationOnClickListener(v -> finish());

        etQuery = findViewById(R.id.et_species_query);
        progressBar = findViewById(R.id.progress_api);
        cardResult = findViewById(R.id.card_api_result);
        tvEndpointBadge = findViewById(R.id.tv_api_endpoint_badge);
        tvTitle = findViewById(R.id.tv_api_title);
        tvDescription = findViewById(R.id.tv_api_description);
        tvExtract = findViewById(R.id.tv_api_extract);
        tvRawJson = findViewById(R.id.tv_api_raw_json);

        MaterialButton btnFetch = findViewById(R.id.btn_fetch_species);
        MaterialButton btnImport = findViewById(R.id.btn_import_plant);
        MaterialButton btnOpenWeb = findViewById(R.id.btn_open_in_webview);

        btnFetch.setOnClickListener(v -> {
            String query = etQuery.getText() != null ? etQuery.getText().toString().trim() : "";
            if (TextUtils.isEmpty(query)) {
                Toast.makeText(this, R.string.hint_species_query, Toast.LENGTH_SHORT).show();
                return;
            }
            fetchSpecies(query);
        });

        setupQuickChip(R.id.chip_monstera, "Monstera deliciosa");
        setupQuickChip(R.id.chip_aloe, "Aloe vera");
        setupQuickChip(R.id.chip_peace_lily, "Spathiphyllum");
        setupQuickChip(R.id.chip_lavender, "Lavandula");

        btnImport.setOnClickListener(v -> importCurrentPlantViaProvider());
        btnOpenWeb.setOnClickListener(v -> {
            Intent intent = new Intent(this, WebGuideActivity.class);
            if (!TextUtils.isEmpty(lastArticleUrl)) {
                intent.putExtra(WebGuideActivity.EXTRA_URL, lastArticleUrl);
            }
            startActivity(intent);
        });

        // Preload an initial species so the REST response is immediately demonstrable
        etQuery.setText("Monstera deliciosa");
        fetchSpecies("Monstera deliciosa");
    }

    private void setupQuickChip(int chipId, String query) {
        Chip chip = findViewById(chipId);
        chip.setOnClickListener(v -> {
            etQuery.setText(query);
            fetchSpecies(query);
        });
    }

    private void fetchSpecies(String rawQuery) {
        String normalizedPath = rawQuery.trim().replace(" ", "_");
        progressBar.setVisibility(View.VISIBLE);

        BotanicalApiService service = BotanicalApiClient.getService();
        service.getPlantSummary(normalizedPath).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                progressBar.setVisibility(View.GONE);
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(
                            PlantLookupActivity.this,
                            "REST API returned HTTP " + response.code() + " for '" + rawQuery + "'",
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }
                try {
                    String rawBody = response.body().string();
                    JSONObject json = new JSONObject(rawBody);
                    lastTitle = json.optString("title", rawQuery);
                    lastDescription = json.optString("description", "Botanical species");
                    lastExtract = json.optString("extract", "No botanical summary available.");

                    JSONObject contentUrls = json.optJSONObject("content_urls");
                    if (contentUrls != null) {
                        JSONObject mobile = contentUrls.optJSONObject("mobile");
                        if (mobile != null) {
                            lastArticleUrl = mobile.optString("page", "");
                        }
                    }

                    tvEndpointBadge.setText("GET HTTP " + response.code() + " • /page/summary/" + normalizedPath);
                    tvTitle.setText(lastTitle);
                    tvDescription.setText(lastDescription);
                    tvExtract.setText(lastExtract);

                    String prettyJson = json.toString(2);
                    if (prettyJson.length() > 900) {
                        prettyJson = prettyJson.substring(0, 900) + "\n…";
                    }
                    tvRawJson.setText(prettyJson);
                    cardResult.setVisibility(View.VISIBLE);
                } catch (Exception e) {
                    Toast.makeText(PlantLookupActivity.this, "Error parsing JSON response.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(
                        PlantLookupActivity.this,
                        "Network request failed (offline?): " + t.getLocalizedMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void importCurrentPlantViaProvider() {
        if (TextUtils.isEmpty(lastTitle)) return;

        ContentValues cv = new ContentValues();
        cv.put("name", lastTitle);
        cv.put("species", TextUtils.isEmpty(lastDescription) ? "Botanical Species" : lastDescription);
        cv.put("location", "Conservatory");
        cv.put("sunlight", "Bright Indirect");
        cv.put("watering_days", 7);
        cv.put("last_watered_days_ago", 0);
        String trimmedNotes = lastExtract.length() > 240 ? lastExtract.substring(0, 240) + "…" : lastExtract;
        cv.put("notes", trimmedNotes);
        cv.put("is_favorite", 0);

        if (getContentResolver().insert(FloraContentProvider.CONTENT_URI_PLANTS, cv) != null) {
            Toast.makeText(this, getString(R.string.msg_plant_added, lastTitle), Toast.LENGTH_SHORT).show();
        }
    }
}
