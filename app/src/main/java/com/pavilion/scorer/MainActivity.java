package com.pavilion.scorer;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.view.Display;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.webkit.WebViewAssetLoader;

public class MainActivity extends Activity {

    // The scorer is served from a fixed https address inside the app, so its
    // saved matches (localStorage) persist between launches and the clipboard works.
    private static final String START_URL =
            "https://appassets.androidplatform.net/assets/index.html";

    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        // Serves the scoreboard to a browser (for example on the DeX screen).
        ScoreboardServer.start(name -> {
            try (InputStream in = getApplicationContext().getAssets().open(name)) {
                ByteArrayOutputStream b = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
                return b.toByteArray();
            }
        });

        webView = new WebView(this);
        webView.setBackgroundColor(getColor(R.color.bg));
        setContentView(webView);

        // Keep content clear of the status bar, navigation bar and keyboard.
        ViewCompat.setOnApplyWindowInsetsListener(webView, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout()
                            | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);

        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return loader.shouldInterceptRequest(request.getUrl());
            }
        });
        // Needed so the page's prompt()/alert() dialogs appear.
        webView.setWebChromeClient(new WebChromeClient());

        // WebView ignores window.print(), so the page calls PavilionApp.print()
        // instead, which opens Android's print screen (print or save as PDF).
        webView.addJavascriptInterface(new PrintBridge(), "PavilionApp");

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            webView.loadUrl(START_URL);
        }
    }

    private class PrintBridge {
        // The scorer calls this after every change with the scoreboard data.
        @JavascriptInterface
        public void scoreboard(String json) {
            ScoreboardActivity.publish(json);
            ScoreboardServer srv = ScoreboardServer.get();
            if (srv != null) srv.update(json);
        }

        // Addresses to open the scoreboard in a browser, one per line.
        @JavascriptInterface
        public String scoreboardLinks() {
            ScoreboardServer srv = ScoreboardServer.get();
            if (srv == null || srv.port() == 0) return "";
            StringBuilder b = new StringBuilder("http://localhost:" + srv.port());
            for (String ip : ScoreboardServer.lanAddresses()) {
                b.append("\nhttp://").append(ip).append(':').append(srv.port());
            }
            return b.toString();
        }

        // Opens the scoreboard on the TV (external display) if there is one,
        // otherwise on this screen.
        @JavascriptInterface
        public void openScoreboard() {
            runOnUiThread(() -> {
                Intent i = new Intent(MainActivity.this, ScoreboardActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    DisplayManager dm = (DisplayManager) getSystemService(Context.DISPLAY_SERVICE);
                    for (Display d : dm.getDisplays()) {
                        if (d.getDisplayId() != Display.DEFAULT_DISPLAY) {
                            ActivityOptions o = ActivityOptions.makeBasic();
                            o.setLaunchDisplayId(d.getDisplayId());
                            startActivity(i, o.toBundle());
                            return;
                        }
                    }
                } catch (RuntimeException e) {
                    // Could not use the other display; fall back to this one.
                }
                startActivity(i);
            });
        }

        @JavascriptInterface
        public void print(final String title) {
            runOnUiThread(() -> {
                String name = (title == null || title.isEmpty()) ? "Pavilion score sheet" : title;
                PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                PrintDocumentAdapter adapter = webView.createPrintDocumentAdapter(name);
                PrintAttributes attrs = new PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asLandscape())
                        .build();
                pm.print(name, adapter, attrs);
            });
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        webView.saveState(outState);
    }

    @Override
    protected void onDestroy() {
        if (webView != null) webView.destroy();
        super.onDestroy();
    }
}
