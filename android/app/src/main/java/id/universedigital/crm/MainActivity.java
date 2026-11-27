package id.universedigital.crm;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

/**
 * Universe CRM for Android: a full-screen WebView around the live web app.
 * The CRM itself is served from GitHub Pages, so every update to the site
 * reaches the app without a new APK.
 */
public class MainActivity extends Activity {

    static final String HOST = "edvanusd.github.io";
    static final String START_URL = "https://" + HOST + "/universe-crm/";
    static final int BG_LIGHT = Color.parseColor("#F3EEE7");
    static final int BG_DARK = Color.parseColor("#141210");

    private FrameLayout root;
    private WebView web;
    private Boolean pageDark = null;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        root = new FrameLayout(this);
        setContentView(root);

        if (Build.VERSION.SDK_INT >= 30) {
            // Draw behind the system bars and pad the content by their size,
            // the same on every Android version from 11 up.
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                Insets ime = insets.getInsets(WindowInsets.Type.ime());
                v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
                return WindowInsets.CONSUMED;
            });
        }

        createWebView();
        applyBars();

        if (state == null || web.restoreState(state) == null) web.loadUrl(START_URL);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void createWebView() {
        web = new WebView(this);
        web.setBackgroundColor(isDark() ? BG_DARK : BG_LIGHT);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setTextZoom(100);
        s.setSupportMultipleWindows(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setUserAgentString(s.getUserAgentString() + " UniverseCRMApp/" + BuildConfig.VERSION_NAME);

        web.addJavascriptInterface(new Bridge(), "UniverseAndroid");
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new Client());
        web.setDownloadListener((url, ua, cd, mime, len) -> openOutside(Uri.parse(url)));

        root.addView(web, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    /** Links to the CRM stay in the app; everything else (email, phone, WhatsApp, other sites) opens outside. */
    private class Client extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
            Uri u = req.getUrl();
            if ("https".equals(u.getScheme()) && HOST.equalsIgnoreCase(u.getHost())) return false;
            openOutside(u);
            return true;
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest req, WebResourceError err) {
            if (req.isForMainFrame()) showOffline();
        }

        @Override
        public void doUpdateVisitedHistory(WebView view, String url, boolean isReload) {
            // The offline screen is not a page to go back to.
            if (url != null && url.startsWith("https://" + HOST)) view.clearHistory();
        }

        @Override
        public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
            // The page crashed or was killed to save memory: start a fresh WebView instead of closing the app.
            root.removeView(web);
            web.destroy();
            createWebView();
            web.loadUrl(START_URL);
            return true;
        }
    }

    private void openOutside(Uri u) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, u));
        } catch (ActivityNotFoundException ignored) {
            // nothing on the phone can open it
        }
    }

    private void showOffline() {
        boolean dark = isDark();
        String bg = dark ? "#141210" : "#F3EEE7", ink = dark ? "#F2EEE8" : "#16171B", sub = dark ? "#A9A49C" : "#7E8189";
        String btnBg = dark ? "#F2EEE8" : "#16171B", btnInk = dark ? "#16171B" : "#FFFFFF";
        String html = "<!doctype html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<style>html,body{margin:0;height:100%;background:" + bg + ";color:" + ink + ";font-family:sans-serif}"
                + "main{min-height:100%;display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center;padding:24px;box-sizing:border-box}"
                + "h1{font-size:22px;font-weight:600;margin:18px 0 8px}p{color:" + sub + ";font-size:15px;line-height:1.5;margin:0 0 24px;max-width:30ch}"
                + "button{border:0;border-radius:999px;padding:14px 28px;font-size:15px;font-weight:600;background:" + btnBg + ";color:" + btnInk + "}"
                + ".dot{width:64px;height:64px;border-radius:50%;background:" + (dark ? "#2A2622" : "#E9E1D5") + ";display:grid;place-items:center;font-size:28px}</style></head>"
                + "<body><main><div class='dot'>&#x2601;</div><h1>Tidak ada koneksi</h1>"
                + "<p>Universe CRM butuh internet untuk memuat data. Periksa koneksi Anda, lalu coba lagi.</p>"
                + "<button onclick='UniverseAndroid.retry()'>Coba lagi</button></main></body></html>";
        web.loadDataWithBaseURL(null, html, "text/html", "utf-8", null);
    }

    /** Called from the page: window.UniverseAndroid.* */
    private class Bridge {
        @JavascriptInterface
        public void retry() {
            runOnUiThread(() -> web.loadUrl(START_URL));
        }

        @JavascriptInterface
        public void setTheme(String theme) {
            runOnUiThread(() -> {
                pageDark = "dark".equals(theme);
                applyBars();
            });
        }

        @JavascriptInterface
        public void print(String name) {
            runOnUiThread(() -> {
                String job = (name == null || name.trim().isEmpty()) ? "Universe CRM" : name.trim();
                PrintManager pm = (PrintManager) getSystemService(PRINT_SERVICE);
                if (pm == null) return;
                PrintAttributes attrs = new PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .build();
                pm.print(job, web.createPrintDocumentAdapter(job), attrs);
            });
        }
    }

    private boolean isDark() {
        if (pageDark != null) return pageDark;
        int mode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    /** Status and navigation bars take the page's background, with icons readable on it. */
    @SuppressWarnings("deprecation")
    private void applyBars() {
        boolean dark = isDark();
        int bg = dark ? BG_DARK : BG_LIGHT;
        Window w = getWindow();
        root.setBackgroundColor(bg);
        w.getDecorView().setBackgroundColor(bg);
        if (web != null) web.setBackgroundColor(bg);
        w.setStatusBarColor(bg);
        w.setNavigationBarColor(bg);
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = w.getInsetsController();
            if (c != null) {
                int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                c.setSystemBarsAppearance(dark ? 0 : light, light);
            }
        } else {
            View d = w.getDecorView();
            int f = d.getSystemUiVisibility();
            f = dark ? (f & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR) : (f | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
            if (Build.VERSION.SDK_INT >= 26) {
                f = dark ? (f & ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR) : (f | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
            }
            d.setSystemUiVisibility(f);
        }
    }

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        applyBars();
    }

    /** Back closes menus, windows and forms in the page first, then goes back a page, then leaves the app. */
    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        web.evaluateJavascript("(function(){try{return !!(window.__androidBack&&window.__androidBack())}catch(e){return false}})()", r -> {
            if ("true".equals(r)) return;
            if (web.canGoBack()) web.goBack();
            else moveTaskToBack(true);
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
    }

    @Override
    protected void onPause() {
        web.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
