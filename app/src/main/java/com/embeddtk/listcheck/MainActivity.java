package com.embeddtk.listcheck;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import androidx.webkit.WebViewAssetLoader;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final String ORIGIN = "appassets.androidplatform.net";
    private static final String HOME = "https://" + ORIGIN + "/assets/index.html";
    private static final String LIST = "https://list.embeddtk.com/chasdei-slotfina.json";
    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private WebView web;
    private volatile boolean destroyed;
    private boolean scanning;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xff123b31);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(), insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
        web = new WebView(this);
        web.setBackgroundColor(0xffedf1ed);
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSupportMultipleWindows(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setTextZoom(100);
        WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if ("https".equals(uri.getScheme()) && ORIGIN.equals(uri.getHost()) && uri.getPath() != null && uri.getPath().startsWith("/assets/")) {
                    WebResourceResponse response = loader.shouldInterceptRequest(uri);
                    if (response != null) return response;
                }
                return new WebResourceResponse("text/plain", "UTF-8", 403, "Blocked", null, new ByteArrayInputStream(new byte[0]));
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                return !"https".equals(u.getScheme()) || !ORIGIN.equals(u.getHost()) || u.getPath() == null || !u.getPath().startsWith("/assets/");
            }
        });
        web.addJavascriptInterface(new NativeBridge(), "AndroidBridge");
        web.loadUrl(HOME);
    }

    private boolean trusted() { return web != null && web.getUrl() != null && web.getUrl().startsWith("https://" + ORIGIN + "/assets/"); }
    private String quote(String text) { return JSONObject.quote(text).replace("\u2028", "\\u2028").replace("\u2029", "\\u2029"); }
    private void callback(String script) {
        runOnUiThread(() -> { if (!destroyed && !isFinishing() && trusted()) web.evaluateJavascript(script, null); });
    }
    public final class NativeBridge {
        @JavascriptInterface public void scanBarcode() {
            runOnUiThread(() -> {
                if (destroyed || scanning || !trusted()) return;
                scanning = true;
                new IntentIntegrator(MainActivity.this)
                    .setCaptureActivity(DpadCaptureActivity.class)
                    .setDesiredBarcodeFormats("UPC_A", "EAN_13", "EAN_8")
                    .setOrientationLocked(false)
                    .setBeepEnabled(false)
                    .setPrompt("Left/Right: zoom | OK: light | Back: cancel")
                    .initiateScan();
            });
        }
        @JavascriptInterface public void fetchList(String requestId) {
            if (requestId == null || !requestId.matches("[0-9]{1,12}") || destroyed) return;
            runOnUiThread(() -> {
                if (destroyed || !trusted()) return;
                network.execute(() -> {
                    HttpsURLConnection connection = null;
                    try {
                        connection = (HttpsURLConnection) new URL(LIST).openConnection();
                        connection.setConnectTimeout(8000);
                        connection.setReadTimeout(8000);
                        connection.setInstanceFollowRedirects(false);
                        connection.setRequestProperty("Accept", "application/json");
                        connection.setRequestProperty("Cache-Control", "no-cache");
                        if (connection.getResponseCode() != 200) throw new Exception("List unavailable");
                        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                        try (InputStream input = connection.getInputStream()) {
                            byte[] chunk = new byte[8192]; int length;
                            while ((length = input.read(chunk)) != -1) {
                                if (buffer.size() + length > 2 * 1024 * 1024) throw new Exception("List too large");
                                buffer.write(chunk, 0, length);
                            }
                        }
                        String json = new String(buffer.toByteArray(), StandardCharsets.UTF_8);
                        callback("window.NativeListResult && window.NativeListResult(" + quote(requestId) + ",true," + quote(json) + ");");
                    } catch (Exception error) {
                        callback("window.NativeListResult && window.NativeListResult(" + quote(requestId) + ",false,\"List update unavailable\");");
                    } finally { if (connection != null) connection.disconnect(); }
                });
            });
        }
    }
    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null) {
            scanning = false;
            if (result.getContents() != null) callback("window.NativeBarcodeResult && window.NativeBarcodeResult(" + quote(result.getContents()) + ");");
        } else super.onActivityResult(requestCode, resultCode, data);
    }
    @Override public void onBackPressed() { if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed(); }
    @Override protected void onDestroy() {
        destroyed = true;
        network.shutdownNow();
        if (web != null) { web.removeJavascriptInterface("AndroidBridge"); web.destroy(); web = null; }
        super.onDestroy();
    }
}
