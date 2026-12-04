package com.ridefilter.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                pushNativeState();
            }
        });
        webView.addJavascriptInterface(new AndroidBridge(this), "AndroidBridge");
        webView.loadUrl("file:///android_asset/www/index.html");
        setContentView(webView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        pushNativeState();
    }

    private void pushNativeState() {
        if (webView == null) return;
        boolean enabled = isAccessibilityEnabled(this);
        SharedPreferences prefs = getSharedPreferences("RideFilterPrefs", MODE_PRIVATE);
        String lastEvent = prefs.getString("last_event", "Waiting for ride apps...");
        String escaped = lastEvent.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ");
        String js = "if(window.onNativeStatus){window.onNativeStatus(" + enabled + ", '" + escaped + "');}";
        webView.evaluateJavascript(js, null);
    }

    public static boolean isAccessibilityEnabled(Context context) {
        String expected = context.getPackageName() + "/" + RideFilterAccessibilityService.class.getName();
        int accessibilityEnabled = 0;
        try {
            accessibilityEnabled = Settings.Secure.getInt(
                context.getContentResolver(),
                Settings.Secure.ACCESSIBILITY_ENABLED
            );
        } catch (Settings.SettingNotFoundException ignored) {}
        if (accessibilityEnabled == 1) {
            String settingValue = Settings.Secure.getString(
                context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            );
            if (settingValue != null) {
                TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
                splitter.setString(settingValue);
                while (splitter.hasNext()) {
                    if (splitter.next().equalsIgnoreCase(expected)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static class AndroidBridge {
        private final Context ctx;
        AndroidBridge(Context ctx) { this.ctx = ctx; }

        @JavascriptInterface
        public void syncConfig(String jsonConfig) {
            SharedPreferences prefs = ctx.getSharedPreferences("RideFilterPrefs", Context.MODE_PRIVATE);
            prefs.edit().putString("config_json", jsonConfig).apply();
        }

        @JavascriptInterface
        public void openAccessibilitySettings() {
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(intent);
        }
    }
}
