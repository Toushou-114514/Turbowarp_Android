package app.turbowarp.android;

import androidx.appcompat.app.AppCompatActivity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class EditorActivity extends AppCompatActivity {

    public static final String EXTRA_PROJECT_ID = "project_id";
    private static final String ORIGIN = "https://tw.local";
    private static final String EXT_HOST = "extensions.turbowarp.org";
    private static final long EXT_CACHE_MAX = 64L * 1024 * 1024;
    // Paths bundled in assets/www/ext/ — served locally first so the editor's
    // built-in lab extensions work fully offline (issue #1).
    private static final java.util.Set<String> BUNDLED_EXT = new java.util.HashSet<>(java.util.Arrays.asList(
            "/lab/text.js",
            "/lab/video-sprites.js",
            "/turboloader/audiostream.js",
            "/meow.mp3",
            "/generated-metadata/extensions-v0.json"
    ));
    private static final Map<String, String> EXT_MIME = new HashMap<>();
    static {
        EXT_MIME.put("js", "application/javascript");
        EXT_MIME.put("json", "application/json");
        EXT_MIME.put("mp3", "audio/mpeg");
        EXT_MIME.put("css", "text/css");
        EXT_MIME.put("html", "text/html");
        EXT_MIME.put("svg", "image/svg+xml");
        EXT_MIME.put("png", "image/png");
        EXT_MIME.put("jpg", "image/jpeg");
        EXT_MIME.put("gif", "image/gif");
        EXT_MIME.put("wav", "audio/wav");
        EXT_MIME.put("wasm", "application/wasm");
        EXT_MIME.put("txt", "text/plain");
    }
    private static final ConcurrentHashMap<String, Object> EXT_LOCKS = new ConcurrentHashMap<>();

    private WebView web;
    private String projectId;
    private FileOutputStream saveStream;
    private File saveTmp;
    private long saveBytes;
    private boolean diagnosticShown;
    private String lastDiagnosticMsg;
    private String pendingTitle;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private ValueCallback<Uri[]> fileChooserCallback;
    private final List<String> consoleErrors = new ArrayList<>();
    private final LinkedHashSet<String> missingAssets = new LinkedHashSet<>();

    private static final Map<String, String> MIME = new HashMap<>();
    static {
        MIME.put("html", "text/html");
        MIME.put("js", "application/javascript");
        MIME.put("css", "text/css");
        MIME.put("json", "application/json");
        MIME.put("webmanifest", "application/manifest+json");
        MIME.put("svg", "image/svg+xml");
        MIME.put("png", "image/png");
        MIME.put("jpg", "image/jpeg");
        MIME.put("jpeg", "image/jpeg");
        MIME.put("gif", "image/gif");
        MIME.put("webp", "image/webp");
        MIME.put("ico", "image/x-icon");
        MIME.put("mp3", "audio/mpeg");
        MIME.put("wav", "audio/wav");
        MIME.put("ogg", "audio/ogg");
        MIME.put("woff", "font/woff");
        MIME.put("woff2", "font/woff2");
        MIME.put("ttf", "font/ttf");
        MIME.put("otf", "font/otf");
        MIME.put("wasm", "application/wasm");
        MIME.put("map", "application/json");
        MIME.put("txt", "text/plain");
    }

    @Override
    protected void attachBaseContext(Context base) {
        Context wrapped = Prefs.wrap(base);
        // Resolve DayNight before super.onCreate() so the activity inflates with
        // the correct light/dark resource set on the very first frame.
        Ui.syncNightMode(wrapped);
        super.attachBaseContext(wrapped);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.applyTheme(this);
        Window w = getWindow();
        w.setStatusBarColor(Ui.attrColor(this,
                com.google.android.material.R.attr.colorSurface, Ui.BG));
        w.setNavigationBarColor(Ui.attrColor(this,
                com.google.android.material.R.attr.colorSurfaceContainer, Ui.BG));
        int editorBg = Ui.attrColor(this,
                com.google.android.material.R.attr.colorSurface, Color.WHITE);

        projectId = getIntent().getStringExtra(EXTRA_PROJECT_ID);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(editorBg);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        if (Build.VERSION.SDK_INT >= 21) {
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }
        s.setUserAgentString(s.getUserAgentString() + " TurbowarpAndroid/1.1.1");

        web.setBackgroundColor(editorBg);
        web.addJavascriptInterface(new Bridge(), "TWAndroid");
        web.setWebViewClient(new Client());
        web.setWebChromeClient(new Chrome());
        if (Build.VERSION.SDK_INT >= 19) WebView.setWebContentsDebuggingEnabled(true);

        root.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
        web.loadUrl(ORIGIN + "/index.html" + (projectId != null ? "?twload=1" : ""));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Preferences may have changed while the editor was in the background.
        Ui.applyTheme(this);
        if (web != null) {
            web.evaluateJavascript(
                    "if(window.__twReapplyFont)window.__twReapplyFont();"
                    + "if(window.__twRefreshAppearance)window.__twRefreshAppearance();", null);
        }
    }

    private class Client extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
            Uri u = req.getUrl();
            if (u == null || u.getHost() == null) return null;
            String host = u.getHost();
            // TurboWarp extension CDN: serve bundled files locally first, then
            // a disk cache populated on first online fetch — so projects that
            // use a gallery/lab extension keep working offline (issue #1).
            if (EXT_HOST.equals(host)) {
                String p = u.getPath();
                if (p == null || p.isEmpty()) p = "/";
                return serveExtension(p, u);
            }
            if (!host.equals("tw.local")) return null;
            String path = u.getPath();
            if (path == null || path.isEmpty() || path.equals("/")) path = "/index.html";
            if (path.equals("/__local/project.sb3")) return serveLocalProject();
            // Bundled UI fonts requested by the injected @font-face rules in tw-android.js.
            if (path.startsWith("/__font/")) {
                return serveFont(path.substring("/__font/".length()));
            }
            if (path.equals("/addons")) path = "/addons.html";
            return serveAsset(path);
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
            Uri u = req.getUrl();
            if (u == null) return true;
            String host = u.getHost();
            if (host == null) return true;

            // 把 Scratch/TurboWarp 静态资源（角色、音效、扩展、字体等）留在 WebView
            // 内加载，否则外发到系统浏览器就会导致“角色素材加载不出来”。
            if (host.equals("tw.local")
                    || host.endsWith(".scratch.mit.edu")
                    || host.endsWith("scratch.mit.edu")
                    || host.endsWith("cloudflare.com")
                    || host.endsWith("cloudflarestorage.com")
                    || host.endsWith("gstatic.com")
                    || host.endsWith("githubusercontent.com")
                    || host.endsWith("turbowarp.org")
                    || host.endsWith("boomlings.com")
                    || host.endsWith("ytimg.com")) {
                return false;
            }
            // 其它外部 http/https 链接（用户点击的网址）才外发到系统浏览器。
            String scheme = u.getScheme();
            if ("http".equals(scheme) || "https".equals(scheme)) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, u));
                } catch (ActivityNotFoundException e) {
                    Logx.e("openlink", e);
                }
                return true;
            }
            return true;
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            if (projectId != null) {
                view.evaluateJavascript("window.__twLoad && window.__twLoad();", null);
            }
        }
    }

    // ---- Extension CDN (extensions.turbowarp.org) ---------------------------

    private File extCacheDir() {
        File d = new File(getCacheDir(), "ext-cache");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private static String extensionCacheKey(Uri u) {
        String path = u.getPath() == null ? "/" : u.getPath();
        return u.getQuery() == null ? path : path + "?" + u.getQuery();
    }

    private File extCacheFile(String cacheKey) {
        return new File(extCacheDir(), hashPath(cacheKey));
    }

    private static String hashPath(String value) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(value.hashCode());
        }
    }

    private static String extMimeFor(String path) {
        int dot = path.lastIndexOf('.');
        if (dot >= 0) {
            String ext = path.substring(dot + 1).toLowerCase(Locale.US);
            String m = EXT_MIME.get(ext);
            if (m != null) return m;
        }
        if (path.endsWith("/") || path.endsWith(".html")) return "text/html";
        return "application/octet-stream";
    }

    private static boolean isTextMime(String mime) {
        return mime.startsWith("text/") || mime.contains("javascript")
                || mime.contains("json") || mime.contains("xml");
    }

    private WebResourceResponse extResponse(String mime, InputStream in, long len) {
        boolean text = isTextMime(mime);
        WebResourceResponse r = new WebResourceResponse(mime, text ? "utf-8" : null, in);
        if (Build.VERSION.SDK_INT >= 21) {
            Map<String, String> h = new HashMap<>();
            h.put("Cache-Control", "public, max-age=86400");
            h.put("Access-Control-Allow-Origin", "*");
            h.put("Access-Control-Allow-Headers", "*");
            if (len >= 0) h.put("Content-Length", Long.toString(len));
            r.setResponseHeaders(h);
        }
        return r;
    }

    private WebResourceResponse serveBundledExt(String path) {
        String rel = "www/ext" + path;
        try {
            InputStream in = getAssets().open(rel);
            return extResponse(extMimeFor(path), in, assetSize(rel));
        } catch (IOException e) {
            return null;
        }
    }

    private WebResourceResponse serveCachedExt(String path, Uri u) {
        File f = extCacheFile(extensionCacheKey(u));
        if (!f.exists() || f.length() == 0) return null;
        try {
            return extResponse(extMimeFor(path), new FileInputStream(f), f.length());
        } catch (Exception e) {
            Logx.e("serveCachedExt", e);
            return null;
        }
    }

    private void pruneExtCache() {
        try {
            File d = extCacheDir();
            File[] files = d.listFiles();
            if (files == null) return;
            long total = 0;
            for (File f : files) total += f.length();
            if (total <= EXT_CACHE_MAX) return;
            java.util.Arrays.sort(files, new java.util.Comparator<File>() {
                @Override public int compare(File a, File b) {
                    return Long.compare(a.lastModified(), b.lastModified());
                }
            });
            for (File f : files) {
                if (total <= EXT_CACHE_MAX) break;
                long len = f.length();
                if (f.delete()) total -= len;
            }
        } catch (Exception e) {
            Logx.e("pruneExtCache", e);
        }
    }

    private WebResourceResponse fetchAndServeExt(String path, Uri u) {
        String key = extensionCacheKey(u);
        Object lock = EXT_LOCKS.computeIfAbsent(key, k -> new Object());
        synchronized (lock) {
            // Re-check cache: a concurrent request may have just filled it.
            WebResourceResponse cached = serveCachedExt(path, u);
            if (cached != null) return cached;
            HttpURLConnection conn = null;
            File tmp = null;
            try {
                String urlStr = "https://" + EXT_HOST + path
                        + (u.getQuery() != null ? "?" + u.getQuery() : "");
                conn = (HttpURLConnection) new URL(urlStr).openConnection();
                conn.setConnectTimeout(20000);
                conn.setReadTimeout(60000);
                conn.setInstanceFollowRedirects(true);
                conn.setRequestProperty("User-Agent",
                        "Mozilla/5.0 (Linux; Android) TurbowarpAndroid/1.1.1");
                conn.setRequestProperty("Accept", "*/*");
                Map<String, String> reqHeaders = null;
                try { reqHeaders = reqHeadersOf(u); } catch (Exception ignored) { }
                if (reqHeaders != null) {
                    for (Map.Entry<String, String> e : reqHeaders.entrySet()) {
                        conn.setRequestProperty(e.getKey(), e.getValue());
                    }
                }
                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) {
                    Logx.d("ext fetch " + code + " " + path);
                    return null; // let WebView surface the network error
                }
                String ctype = conn.getContentType();
                String mime = ctype != null && !ctype.isEmpty()
                        ? ctype.split(";", 2)[0].trim().toLowerCase(Locale.US)
                        : extMimeFor(path);
                // Map .js served as text/plain/octet-stream to javascript so
                // module/cross-origin extension scripts execute correctly.
                if (path.endsWith(".js")
                        && !mime.contains("javascript") && !mime.contains("ecmascript")) {
                    mime = "application/javascript";
                }
                File dest = extCacheFile(key);
                tmp = new File(extCacheDir(), dest.getName() + ".tmp");
                long total = 0;
                try (InputStream in = conn.getInputStream();
                     OutputStream out = new FileOutputStream(tmp)) {
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        total += n;
                        if (total > 32L * 1024 * 1024) {
                            // Too large to cache: abort and serve streaming via cache miss.
                            Logx.d("ext too large, not caching: " + path);
                            return null;
                        }
                    }
                }
                if (total == 0) return null;
                // Keep file pristine (no headers); mime is derived from path.
                if (!tmp.renameTo(dest)) {
                    dest.delete();
                    tmp.renameTo(dest);
                }
                tmp = null;
                pruneExtCache();
                return extResponse(mime, new FileInputStream(dest), dest.length());
            } catch (Exception e) {
                Logx.e("fetchExt", e);
                return null;
            } finally {
                if (conn != null) conn.disconnect();
                if (tmp != null && tmp.exists()) tmp.delete();
            }
        }
    }

    private Map<String, String> reqHeadersOf(Uri u) { return null; }

    private WebResourceResponse serveExtension(String path, Uri u) {
        // A: bundled built-in extensions work offline out of the box.
        if (BUNDLED_EXT.contains(path)) {
            WebResourceResponse r = serveBundledExt(path);
            if (r != null) return r;
        }
        // B: disk cache is keyed by the complete URL (path + query), so
        // cache-busting parameters no longer disable offline extension loading.
        WebResourceResponse cached = serveCachedExt(path, u);
        if (cached != null) return cached;
        // Online: fetch, cache, serve. On failure the WebView reports the error.
        return fetchAndServeExt(path, u);
    }

    private WebResourceResponse serveLocalProject() {
        if (projectId == null) return notFound();
        Store.Project p = Store.get(this, projectId);
        if (p == null) return notFound();
        File f = p.projectFile(this);
        if (!f.exists()) return notFound();
        try {
            WebResourceResponse r = new WebResourceResponse("application/octet-stream", null,
                    new FileInputStream(f));
            if (Build.VERSION.SDK_INT >= 21) {
                Map<String, String> h = new HashMap<>();
                h.put("Cache-Control", "no-store");
                r.setResponseHeaders(h);
            }
            return r;
        } catch (Exception e) {
            Logx.e("serveLocal", e);
            return notFound();
        }
    }

    /**
     * Serve one bundled UI font from assets/fonts/. Only bundled names
     * (Ui.isBundledFont) or downloaded Google-font cache files are reachable,
     * so the route cannot be used to read arbitrary assets.
     */
    private WebResourceResponse serveFont(String name) {
        try {
            InputStream in;
            String base = name.startsWith("g_") ? null : name.replaceFirst("\\.ttf$", "");
            if (Ui.isBundledFont(base)) in = getAssets().open("fonts/" + base + ".ttf");
            else if (name.startsWith("g_")) {
                // Downloaded Google Font, cached under filesDir/cache/fonts.
                java.io.File f = new java.io.File(Ui.fontDir(this), name);
                if (!f.exists()) return notFound();
                in = new FileInputStream(f);
            } else return notFound();
            WebResourceResponse r = new WebResourceResponse("font/ttf", null, in);
            Map<String, String> h = new HashMap<>();
            h.put("Cache-Control", "no-cache");
            h.put("Access-Control-Allow-Origin", "*");
            r.setResponseHeaders(h);
            return r;
        } catch (Exception e) {
            Logx.e("serveFont", e);
            return notFound();
        }
    }

    private WebResourceResponse serveAsset(String path) {
        String rel = path.startsWith("/") ? path.substring(1) : path;
        try {
            InputStream in = getAssets().open("www/" + rel);
            String mime = "application/octet-stream";
            int dot = rel.lastIndexOf('.');
            if (dot >= 0) {
                String ext = rel.substring(dot + 1).toLowerCase(Locale.US);
                String m = MIME.get(ext);
                if (m != null) mime = m;
            }
            boolean text = mime.startsWith("text/") || mime.contains("javascript")
                    || mime.contains("json") || mime.contains("xml");
            WebResourceResponse r = new WebResourceResponse(mime, text ? "utf-8" : null, in);
            Map<String, String> h = new HashMap<>();
            h.put("Cache-Control", "no-cache");
            // Advertise the length so the WebView can report progress on large
            // bundles (editor chunks are multi-megabyte).
            long len = assetSize("www/" + rel);
            if (len >= 0) h.put("Content-Length", Long.toString(len));
            r.setResponseHeaders(h);
            return r;
        } catch (IOException e) {
            synchronized (missingAssets) {
                if (missingAssets.size() < 200) missingAssets.add(rel);
            }
            return notFound();
        }
    }

    /** Byte length of a packaged asset, or -1 when it cannot be determined. */
    private long assetSize(String name) {
        android.content.res.AssetFileDescriptor fd = null;
        try {
            fd = getAssets().openFd(name);
            return fd.getLength();
        } catch (Exception ignored) {
            return -1;
        } finally {
            if (fd != null) try { fd.close(); } catch (Exception ignored) { }
        }
    }

    private WebResourceResponse notFound() {
        if (Build.VERSION.SDK_INT >= 21) {
            return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found",
                    new HashMap<String, String>(), new ByteArrayInputStream(new byte[0]));
        }
        return new WebResourceResponse("text/plain", "utf-8",
                new ByteArrayInputStream(new byte[0]));
    }

    private class Chrome extends WebChromeClient {
        @Override
        public boolean onConsoleMessage(ConsoleMessage m) {
            String line = m.messageLevel() + ": " + m.message()
                    + " @" + m.sourceId() + ":" + m.lineNumber();
            Logx.d("console " + line);
            if (m.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                synchronized (consoleErrors) {
                    if (consoleErrors.size() < 40) consoleErrors.add(line);
                }
            }
            return true;
        }

        @Override
        public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb,
                                         FileChooserParams params) {
            if (fileChooserCallback != null) fileChooserCallback.onReceiveValue(null);
            fileChooserCallback = cb;
            try {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                startActivityForResult(i, 3001);
                return true;
            } catch (Exception e) {
                Logx.e("chooser", e);
                fileChooserCallback = null;
                return false;
            }
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 3001) {
            Uri[] out = null;
            if (res == RESULT_OK && data != null && data.getData() != null) {
                out = new Uri[]{data.getData()};
            }
            if (fileChooserCallback != null) {
                fileChooserCallback.onReceiveValue(out);
                fileChooserCallback = null;
            }
        }
    }

    private void toast(final String s) {
        ui.post(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(EditorActivity.this, s, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String nextTitle() {
        return getString(R.string.untitled_prefix) + " " + (Store.list(this).size() + 1);
    }

    private void moveFile(File from, File to) {
        to.getParentFile().mkdirs();
        if (to.exists()) to.delete();
        if (!from.renameTo(to)) {
            byte[] d = Store.readAll(from);
            if (d != null) Store.writeAll(to, d);
            from.delete();
        }
    }

    private void showDiagnostics(final String msg) {
        ui.post(new Runnable() {
            @Override
            public void run() {
                if (isFinishing()) return;
                // Allow a later, different problem to surface again: remember the
                // last message shown instead of a one-shot latch.
                if (msg.equals(lastDiagnosticMsg)) return;
                lastDiagnosticMsg = msg;
                StringBuilder sb = new StringBuilder(msg).append("\n\n");
                synchronized (missingAssets) {
                    if (!missingAssets.isEmpty()) {
                        sb.append("Missing assets (").append(missingAssets.size()).append("):\n");
                        int i = 0;
                        for (String m : missingAssets) {
                            if (i++ >= 8) { sb.append("  ...\n"); break; }
                            sb.append("  ").append(m).append('\n');
                        }
                        sb.append('\n');
                    }
                }
                synchronized (consoleErrors) {
                    if (!consoleErrors.isEmpty()) {
                        sb.append("Console errors:\n");
                        int i = 0;
                        for (String e : consoleErrors) {
                            if (i++ >= 6) { sb.append("  ...\n"); break; }
                            sb.append("  ").append(e).append('\n');
                        }
                    }
                }
                TextView tv = Ui.text(EditorActivity.this, sb.toString(), 12, Ui.TEXT, false);
                tv.setTextIsSelectable(true);
                int pad = Ui.dp(EditorActivity.this, 18);
                tv.setPadding(pad, pad, pad, pad);
                android.widget.ScrollView sv = new android.widget.ScrollView(EditorActivity.this);
                sv.addView(tv);
                Ui.dialog(EditorActivity.this)
                        .setTitle("编辑器问题 / Editor problem")
                        .setView(sv)
                        .setPositiveButton("OK", null)
                        .show();
            }
        });
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) {
            String u = web.getUrl();
            if (u != null && !u.endsWith("/index.html") && !u.contains("twload=1")) {
                web.goBack();
                return;
            }
        }
        finish();
    }

    @Override
    protected void onDestroy() {
        try {
            if (saveStream != null) saveStream.close();
        } catch (Exception ignored) {
        }
        if (web != null) {
            web.loadUrl("about:blank");
            web.destroy();
        }
        super.onDestroy();
    }

    /** JS -> native bridge. Called on the JavaBridge thread. */
    private class Bridge {
        @JavascriptInterface
        public void log(String msg) {
            Logx.d("js: " + msg);
        }

        @JavascriptInterface
        public void toast(String msg) {
            EditorActivity.this.toast(msg);
        }

        @JavascriptInterface
        public void back() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    onBackPressed();
                }
            });
        }

        @JavascriptInterface
        public void reportProblem(String msg) {
            showDiagnostics(msg);
        }

        @JavascriptInterface
        public String label(String key) {
            if ("save".equals(key)) return getString(R.string.action_save);
            if ("saving".equals(key)) return getString(R.string.saving);
            if ("failed".equals(key)) return getString(R.string.save_failed);
            if ("notready".equals(key)) return getString(R.string.not_ready);
            if ("loadfailed".equals(key)) return getString(R.string.load_failed);
            return "";
        }

        @JavascriptInterface
        public String locale() {
            return Prefs.localeTag(EditorActivity.this);
        }

        @JavascriptInterface
        public String accent() {
            // Return the effective colour (Monet or manual) so the editor
            // accent matches the app chrome.
            return String.format("#%06X", 0xFFFFFF & Ui.attrColor(EditorActivity.this,
                    com.google.android.material.R.attr.colorPrimary, Ui.ACCENT));
        }

        @JavascriptInterface
        public String dark() {
            return Ui.isDark(EditorActivity.this) ? "1" : "0";
        }

        @JavascriptInterface
        public String highContrast() {
            return Prefs.highContrast(EditorActivity.this) ? "1" : "0";
        }

        @JavascriptInterface
        public String font() {
            return Prefs.font(EditorActivity.this);
        }

        /**
         * Local-only font bridge. JavaScript interfaces run on the WebView/UI
         * thread, so downloading here would ANR the editor. Settings downloads
         * and caches the font before persisting the selection.
         */
        @JavascriptInterface
        public String ensureFont() {
            String key = Prefs.font(EditorActivity.this);
            if (key == null || !key.startsWith("g:")) return "";
            java.io.File f = FontRepo.cachedFile(EditorActivity.this, key);
            if (f == null) return "";
            return FontRepo.fileName(key) + "?v=" + FontRepo.fontVersion(f);
        }

        @JavascriptInterface
        public String projectTitle() {
            if (projectId == null) return nextTitle();
            Store.Project p = Store.get(EditorActivity.this, projectId);
            return p == null ? nextTitle() : p.title;
        }

        @JavascriptInterface
        public void setTitle(String title) {
            if (title == null) return;
            String t = title.trim();
            if (t.isEmpty()) return;
            if (projectId == null) {
                pendingTitle = t;
            } else if (!t.equals(projectTitle())) {
                Store.rename(EditorActivity.this, projectId, t);
            }
        }

        @JavascriptInterface
        public synchronized void startSave(String title) {
            try {
                if (saveStream != null) {
                    try { saveStream.close(); } catch (Exception ignored) { }
                }
                if (title != null && !title.trim().isEmpty()) pendingTitle = title.trim();
                saveTmp = new File(getCacheDir(), "saving.sb3");
                saveStream = new FileOutputStream(saveTmp);
                saveBytes = 0;
            } catch (Exception e) {
                Logx.e("startSave", e);
                saveStream = null;
            }
        }

        @JavascriptInterface
        public synchronized void chunk(String b64) {
            if (saveStream == null) return;
            try {
                byte[] d = Base64.decode(b64, Base64.DEFAULT);
                saveStream.write(d);
                saveBytes += d.length;
            } catch (Exception e) {
                Logx.e("chunk", e);
            }
        }

        @JavascriptInterface
        public synchronized void endSave(String thumbDataUrl) {
            try {
                if (saveStream == null) {
                    toast(getString(R.string.save_failed));
                    return;
                }
                saveStream.close();
                saveStream = null;
                if (saveBytes == 0) {
                    toast(getString(R.string.save_failed));
                    return;
                }
                String wanted = pendingTitle != null && !pendingTitle.trim().isEmpty()
                        ? pendingTitle.trim() : nextTitle();
                if (projectId == null) {
                    String id = Store.newId();
                    Store.Project p = Store.upsert(EditorActivity.this, id, wanted);
                    moveFile(saveTmp, p.projectFile(EditorActivity.this));
                    projectId = id;
                } else {
                    Store.Project p = Store.get(EditorActivity.this, projectId);
                    if (p == null) p = Store.upsert(EditorActivity.this, projectId, wanted);
                    moveFile(saveTmp, p.projectFile(EditorActivity.this));
                    Store.upsert(EditorActivity.this, projectId, p.title);
                }
                Store.setLastProject(EditorActivity.this, projectId);
                if (thumbDataUrl != null && thumbDataUrl.startsWith("data:image")) {
                    int comma = thumbDataUrl.indexOf(',');
                    if (comma > 0) {
                        byte[] png = Base64.decode(thumbDataUrl.substring(comma + 1), Base64.DEFAULT);
                        Store.Project p2 = Store.get(EditorActivity.this, projectId);
                        if (p2 != null) Store.writeAll(p2.thumbFile(EditorActivity.this), png);
                    }
                }
                toast(getString(R.string.saved));
            } catch (Exception e) {
                Logx.e("endSave", e);
                toast(getString(R.string.save_failed));
            }
        }
    }
}
