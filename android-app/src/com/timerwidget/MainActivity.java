package com.timerwidget;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;

public class MainActivity extends Activity {

    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Fullscreen, no status/nav bar - clean widget look
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setMediaPlaybackRequiresUserGesture(false);

        // JS bridge so the web widget can open/close the floating overlay
        webView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");

        // Load the bundled timer widget from assets
        webView.loadUrl("file:///android_asset/index.html");
    }

    /** Called from the web widget's FLOAT button. */
    class AndroidBridge {

        @JavascriptInterface
        public void openOverlay() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                    && !Settings.canDrawOverlays(MainActivity.this)) {
                // first ask the user to grant the overlay permission
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } else {
                startOverlay();
            }
        }

        @JavascriptInterface
        public void closeOverlay() {
            Intent intent = new Intent(MainActivity.this, OverlayService.class);
            intent.setAction("close");
            startService(intent);
        }
    }

    private void startOverlay() {
        Intent intent = new Intent(this, OverlayService.class);
        startService(intent);
    }
}
