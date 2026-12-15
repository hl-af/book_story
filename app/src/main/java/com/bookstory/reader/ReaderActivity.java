package com.bookstory.reader;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Collections;

public final class ReaderActivity extends Activity {
    // A stable origin keeps the pages' storage shared across screens and app launches.
    private static final String HOST = "appassets.androidplatform.net";
    private static final String HOME = "https://" + HOST + "/index.html";

    private WebView reader;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        reader = new WebView(this);
        reader.setBackgroundColor(0xfffafafa);
        WebSettings settings = reader.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setUseWideViewPort(true);
        settings.setTextZoom(100);
        reader.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return assetName(request.getUrl()) == null;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                String asset = assetName(request.getUrl());
                if (asset != null && "GET".equals(request.getMethod())) {
                    try {
                        return new WebResourceResponse("text/html", "UTF-8", getAssets().open(asset));
                    } catch (IOException ignored) {
                        // Respond locally even if a packaged resource is missing.
                    }
                }
                return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found",
                        Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
            }
        });
        setContentView(reader);
        if (savedInstanceState == null || reader.restoreState(savedInstanceState) == null) {
            reader.loadUrl(HOME);
        }
    }

    private static String assetName(Uri uri) {
        if (!"https".equals(uri.getScheme()) || !HOST.equals(uri.getEncodedAuthority())) {
            return null;
        }
        String path = uri.getEncodedPath();
        if ("/index.html".equals(path) || "/bookshelf.html".equals(path) || "/reading.html".equals(path)) {
            return path.substring(1);
        }
        return null;
    }

    @Override
    protected void onSaveInstanceState(Bundle output) {
        super.onSaveInstanceState(output);
        reader.saveState(output);
    }

    @Override
    public void onBackPressed() {
        // Let Android dismiss the keyboard first, then close an open panel before navigating.
        reader.evaluateJavascript(
                "(() => { const panel = document.querySelector('dialog[open]');"
                        + " if (!panel) return false; panel.close(); return true; })()",
                closed -> {
                    if (isFinishing() || isDestroyed() || "true".equals(closed)) {
                        return;
                    }
                    if (reader.canGoBack()) {
                        reader.goBack();
                    } else {
                        super.onBackPressed();
                    }
                });
    }

    @Override
    protected void onDestroy() {
        ((ViewGroup) reader.getParent()).removeView(reader);
        reader.destroy();
        super.onDestroy();
    }
}
