package com.example;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.example.data.SessionManager;
import com.example.util.EdgeToEdgeHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

/**
 * Assignment 4 - Embedded Mini-Browser using Android WebView:
 * Supports both an embedded offline HTML botanical guide (assets/flora_guide.html)
 * and live web browsing with URL bar, Back, Forward, Reload, and progress indicator.
 */
public class WebGuideActivity extends AppCompatActivity {

    public static final String EXTRA_URL = "extra_url";
    private static final String LOCAL_GUIDE_URL = "file:///android_asset/flora_guide.html";
    private static final String WIKI_BOTANY_URL = "https://en.m.wikipedia.org/wiki/Botany";
    private static final String WIKI_HOUSEPLANTS_URL = "https://en.m.wikipedia.org/wiki/Houseplant";

    private WebView webView;
    private EditText etUrl;
    private LinearProgressIndicator progressBar;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        new SessionManager(this).applySavedTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_web_guide);
        EdgeToEdgeHelper.enableAndApplyInsets(this, findViewById(R.id.webview_root));

        MaterialToolbar toolbar = findViewById(R.id.toolbar_webview);
        toolbar.setNavigationOnClickListener(v -> finish());

        webView = findViewById(R.id.web_view_guide);
        etUrl = findViewById(R.id.et_browser_url);
        progressBar = findViewById(R.id.progress_webview);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (isAllowedUrl(url)) {
                    etUrl.setText(url);
                    return false;
                }
                Toast.makeText(WebGuideActivity.this, "Blocked unsupported URL scheme.", Toast.LENGTH_SHORT).show();
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                etUrl.setText(url);
                progressBar.setVisibility(View.GONE);
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress < 100) {
                    progressBar.setVisibility(View.VISIBLE);
                    progressBar.setProgress(newProgress);
                } else {
                    progressBar.setVisibility(View.GONE);
                }
            }
        });

        MaterialButton btnGo = findViewById(R.id.btn_browser_go);
        btnGo.setOnClickListener(v -> navigateToInputUrl());

        etUrl.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) {
                navigateToInputUrl();
                return true;
            }
            return false;
        });

        findViewById(R.id.chip_web_home).setOnClickListener(v -> loadSafeUrl(LOCAL_GUIDE_URL));
        findViewById(R.id.chip_web_botany).setOnClickListener(v -> loadSafeUrl(WIKI_BOTANY_URL));
        findViewById(R.id.chip_web_houseplants).setOnClickListener(v -> loadSafeUrl(WIKI_HOUSEPLANTS_URL));
        findViewById(R.id.chip_web_back).setOnClickListener(v -> {
            if (webView.canGoBack()) webView.goBack();
        });
        findViewById(R.id.chip_web_forward).setOnClickListener(v -> {
            if (webView.canGoForward()) webView.goForward();
        });
        findViewById(R.id.chip_web_reload).setOnClickListener(v -> webView.reload());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        String initialUrl = getIntent().getStringExtra(EXTRA_URL);
        if (!TextUtils.isEmpty(initialUrl) && isAllowedUrl(initialUrl)) {
            loadSafeUrl(initialUrl);
        } else {
            loadSafeUrl(LOCAL_GUIDE_URL);
        }
    }

    private void navigateToInputUrl() {
        String raw = etUrl.getText() != null ? etUrl.getText().toString().trim() : "";
        if (TextUtils.isEmpty(raw)) return;
        if (!raw.startsWith("http://") && !raw.startsWith("https://") && !raw.equals(LOCAL_GUIDE_URL)) {
            raw = "https://" + raw;
        }
        loadSafeUrl(raw);
    }

    private void loadSafeUrl(String url) {
        if (!isAllowedUrl(url)) {
            Toast.makeText(this, "Only https:// or built-in guide URLs are supported.", Toast.LENGTH_SHORT).show();
            return;
        }
        etUrl.setText(url);
        webView.loadUrl(url);
    }

    private boolean isAllowedUrl(String url) {
        return url != null && (url.startsWith("https://") || url.startsWith("http://") || url.equals(LOCAL_GUIDE_URL));
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }
}
