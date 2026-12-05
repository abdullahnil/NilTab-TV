package io.github.abdullahnil.niltabtv;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * NilTab TV: sayfayı (assets/index.html) tam ekran bir WebView'da açar.
 * - Kumandanın yön tuşları ve OK doğrudan sayfaya gider.
 * - Sayfa, NilTabAndroid.uygulamaAc(paket, web) ile yüklü uygulamaları açar (yoksa Google Play).
 * - Diyanet proxy'sine giden istekler burada, tarayıcı kısıtlaması (CORS) olmadan yapılır.
 * - Geri tuşu önce sayfaya sorulur (ayarlar açıksa kapatır), değilse uygulama kapanır.
 */
public class MainActivity extends Activity {

    private static final String SAYFA = "file:///android_asset/index.html";
    private static final String DIYANET_HOST = "nilsaver.abdullahnil.com";
    private WebView web;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        tamEkran();

        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#090a0f"));
        WebSettings ayar = web.getSettings();
        ayar.setJavaScriptEnabled(true);
        ayar.setDomStorageEnabled(true);
        ayar.setMediaPlaybackRequiresUserGesture(false);
        ayar.setAllowFileAccess(true);
        ayar.setLoadWithOverviewMode(true);
        ayar.setUseWideViewPort(true);
        ayar.setCacheMode(WebSettings.LOAD_DEFAULT);

        web.addJavascriptInterface(new Kopru(), "NilTabAndroid");
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String adres = request.getUrl().toString();
                if (adres.startsWith("file:///android_asset/")) return false;
                disaridaAc(adres);
                return true;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if ("GET".equals(request.getMethod()) && DIYANET_HOST.equals(u.getHost())) {
                    return diyanetIstegi(u.toString());
                }
                return null;
            }
        });

        setContentView(web);
        web.loadUrl(SAYFA);
        web.requestFocus();
    }

    /** Diyanet proxy'si tarayıcıdan gelmeyen isteklere izin verir; yanıt sayfaya CORS başlığıyla verilir. */
    private WebResourceResponse diyanetIstegi(String adres) {
        try {
            HttpURLConnection b = (HttpURLConnection) new URL(adres).openConnection();
            b.setConnectTimeout(10000);
            b.setReadTimeout(15000);
            b.setRequestProperty("Accept", "application/json");
            int kod = b.getResponseCode();
            InputStream girdi = kod >= 400 ? b.getErrorStream() : b.getInputStream();
            ByteArrayOutputStream cikti = new ByteArrayOutputStream();
            if (girdi != null) {
                byte[] tampon = new byte[8192];
                int n;
                while ((n = girdi.read(tampon)) > 0) cikti.write(tampon, 0, n);
                girdi.close();
            }
            Map<String, String> basliklar = new HashMap<>();
            basliklar.put("Access-Control-Allow-Origin", "*");
            String neden = b.getResponseMessage();
            return new WebResourceResponse("application/json", "utf-8", kod,
                    neden == null || neden.isEmpty() ? "OK" : neden, basliklar,
                    new ByteArrayInputStream(cikti.toByteArray()));
        } catch (Exception e) {
            return null;   // WebView normal yoldan dener (ve başarısız olursa sayfa hesaplamaya geçer)
        }
    }

    private void disaridaAc(String adres) {
        try {
            Intent i = adres.startsWith("intent:") ? Intent.parseUri(adres, Intent.URI_INTENT_SCHEME)
                    : new Intent(Intent.ACTION_VIEW, Uri.parse(adres));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            // açacak uygulama yok
        }
    }

    private class Kopru {
        @JavascriptInterface
        public String uygulamaAc(String paket, String webAdresi) {
            PackageManager pm = getPackageManager();
            Intent i = pm.getLeanbackLaunchIntentForPackage(paket);
            if (i == null) i = pm.getLaunchIntentForPackage(paket);
            if (i != null) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                final Intent acilacak = i;
                runOnUiThread(() -> startActivity(acilacak));
                return "acildi";
            }
            runOnUiThread(() -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + paket))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } catch (ActivityNotFoundException e) {
                    disaridaAc(webAdresi);
                }
            });
            return "magaza";
        }

        @JavascriptInterface
        public String surum() {
            return "1.0";
        }
    }

    private void tamEkran() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) tamEkran();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            web.evaluateJavascript("(window.niltabGeri ? window.niltabGeri() : false)", sonuc -> {
                if (!"true".equals(sonuc)) finish();
            });
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
    }

    @Override
    protected void onPause() {
        if (web != null) web.onPause();
        super.onPause();
    }
}
