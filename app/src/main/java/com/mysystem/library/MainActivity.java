package com.mysystem.library;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

/**
 * MY SYstem: تطبيق أندرويد بسيط بيفتح المكتبة بملء الشاشة (من غير شريط المتصفح).
 * بيحفظ عنوان السيرفر، ولو مش لاقيه بيظهر صفحة بسيطة تكتب فيها العنوان.
 */
public class MainActivity extends Activity {
    static final String DEFAULT_URL = "http://mysystem.local:8080";

    private WebView web;
    private FrameLayout root;
    private View customView;
    private WebChromeClient.CustomViewCallback customCallback;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("app", MODE_PRIVATE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#0f1115"));
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#0f1115"));
        root.addView(web, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        CookieManager.getInstance().setAcceptCookie(true);
        web.addJavascriptInterface(new Bridge(), "App");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    showConnectPage();
                }
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String u = request.getUrl().toString();
                if (u.startsWith(currentUrl())) {
                    return false;
                }
                try {  // أي رابط خارجي (زي سوندكلود) يتفتح في المتصفح
                    startActivity(new Intent(Intent.ACTION_VIEW, request.getUrl()));
                } catch (Exception ignored) {
                }
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                customView = view;
                customCallback = callback;
                web.setVisibility(View.GONE);
                root.addView(view, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
                immersive(true);
            }

            @Override
            public void onHideCustomView() {
                if (customView == null) {
                    return;
                }
                root.removeView(customView);
                customView = null;
                web.setVisibility(View.VISIBLE);
                if (customCallback != null) {
                    customCallback.onCustomViewHidden();
                }
                customCallback = null;
                immersive(false);
            }
        });

        web.loadUrl(currentUrl());
    }

    private String currentUrl() {
        return prefs.getString("url", DEFAULT_URL);
    }

    @SuppressWarnings("deprecation")
    private void immersive(boolean on) {
        View d = getWindow().getDecorView();
        if (on) {
            d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        } else {
            d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
        }
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;");
    }

    private void showConnectPage() {
        String html = "<html dir='rtl'><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<style>body{background:#0f1115;color:#eceef2;font-family:sans-serif;text-align:center;padding:28px}"
                + "h2{margin:6px 0}input{width:90%;max-width:420px;padding:14px;font-size:18px;border-radius:10px;border:1px solid #444;background:#1a1d24;color:#fff;direction:ltr;text-align:center}"
                + "button{margin:10px 4px;padding:14px 26px;font-size:18px;border:0;border-radius:10px;background:#4cc38a;color:#111;font-weight:bold}p{color:#9aa3b2;line-height:1.8}</style></head><body>"
                + "<h2>🎬 MY SYstem</h2><p>مش قادر أوصل للمكتبة.<br>اتأكد إن الكمبيوتر شغّال والمكتبة مفتوحة، والموبايل على نفس واي فاي البيت.</p>"
                + "<input id='u' value=\"" + esc(currentUrl()) + "\"><br>"
                + "<button onclick=\"App.save(document.getElementById('u').value)\">اتصال</button>"
                + "<p>مثال: http://mysystem.local:8080<br>أو بالرقم: http://192.168.1.20:8080</p></body></html>";
        web.loadDataWithBaseURL(null, html, "text/html", "utf-8", null);
    }

    @Override
    public void onBackPressed() {
        if (customView != null) {
            web.getWebChromeClient().onHideCustomView();
        } else if (web.canGoBack()) {
            web.goBack();
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("MY SYstem")
                    .setItems(new String[]{"خروج", "تغيير عنوان السيرفر"}, (dialog, which) -> {
                        if (which == 0) {
                            finish();
                        } else {
                            showConnectPage();
                        }
                    })
                    .show();
        }
    }

    public class Bridge {
        @JavascriptInterface
        public void save(String url) {
            String u = url == null ? "" : url.trim();
            if (u.isEmpty()) {
                return;
            }
            if (!u.startsWith("http://") && !u.startsWith("https://")) {
                u = "http://" + u;
            }
            while (u.endsWith("/")) {
                u = u.substring(0, u.length() - 1);
            }
            final String target = u;
            prefs.edit().putString("url", target).apply();
            runOnUiThread(() -> web.loadUrl(target));
        }
    }
}
