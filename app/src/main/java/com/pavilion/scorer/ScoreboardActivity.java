package com.pavilion.scorer;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.webkit.WebViewAssetLoader;

import org.json.JSONObject;

/**
 * Big-screen scoreboard. Open it on the TV (for example from the Samsung DeX
 * app list as "Pavilion Scoreboard") while the scorer runs on the phone.
 * The scorer pushes the latest scoreboard data here after every ball.
 */
public class ScoreboardActivity extends Activity {

    private static final String URL =
            "https://appassets.androidplatform.net/assets/scoreboard.html";

    // Latest scoreboard JSON from the scorer, kept so a freshly opened
    // scoreboard shows the current match straight away.
    private static String latest = "";
    private static ScoreboardActivity current;

    private WebView webView;

    static void publish(String json) {
        latest = json == null ? "" : json;
        final ScoreboardActivity a = current;
        if (a == null || a.webView == null) return;
        final String js = "window.sb&&window.sb(JSON.parse(" + JSONObject.quote(latest) + "))";
        a.webView.post(() -> a.webView.evaluateJavascript(js, null));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        current = this;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#0B1316"));
        setContentView(webView);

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
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public String latest() {
                return latest;
            }
        }, "PavilionSB");

        webView.loadUrl(URL);
    }

    @Override
    protected void onResume() {
        super.onResume();
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat c =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        c.hide(WindowInsetsCompat.Type.systemBars());
        c.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    }

    @Override
    protected void onDestroy() {
        if (current == this) current = null;
        if (webView != null) webView.destroy();
        super.onDestroy();
    }
}
