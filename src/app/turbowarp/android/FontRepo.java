package app.turbowarp.android;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Live Google Fonts catalogue and atomic, collision-free ttf downloads. */
final class FontRepo {

    static final class Font {
        public String family;
        public String category;
        public String key;
        Font(String f, String c) { family = f; category = c; key = "g:" + f; }
    }

    private static final String UA = "Mozilla/5.0 (Linux; U; Android 4.0.3; "
            + "de-ch; HTC Sensation Build/IML74K) AppleWebKit/534.30 "
            + "(KHTML, like Gecko) Version/4.0 Mobile Safari/534.30";
    private static final String[] CATALOG_URLS = {
            "https://fonts.google.com/metadata/fonts",
            "https://raw.githubusercontent.com/google/fonts/main/metadata/fonts.json",
            "https://raw.githubusercontent.com/google/fonts/main/ofl/metadata/fonts.json"
    };
    private static final Pattern CSS_URL = Pattern.compile("url\\((https://[^)]+)\\)");
    private static final Object DOWNLOAD_LOCK = new Object();

    static Map<String, List<Font>> catalog() {
        for (String url : CATALOG_URLS) {
            try {
                byte[] b = http(url, "application/json");
                if (b == null || b.length == 0) continue;
                Map<String, List<Font>> parsed = parseCatalog(new String(b, StandardCharsets.UTF_8));
                if (!parsed.isEmpty()) return parsed;
            } catch (Exception ignored) { }
        }
        return Collections.emptyMap();
    }

    private static Map<String, List<Font>> parseCatalog(String json) {
        Map<String, List<Font>> out = new LinkedHashMap<>();
        try {
            String trimmed = json.trim();
            // Google metadata may be prefixed with an anti-XSSI guard.
            int start = trimmed.indexOf('{');
            int arrayStart = trimmed.indexOf('[');
            if (start < 0 && arrayStart < 0) return out;
            JSONArray arr;
            if (arrayStart >= 0 && (start < 0 || arrayStart < start)) {
                arr = new JSONArray(trimmed.substring(arrayStart));
            } else {
                JSONObject root = new JSONObject(trimmed.substring(start));
                if (root.has("familyMetadataList")) arr = root.getJSONArray("familyMetadataList");
                else if (root.has("items")) arr = root.getJSONArray("items");
                else if (root.has("fonts")) arr = root.getJSONArray("fonts");
                else return out;
            }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String fam = o.optString("family", o.optString("familyName", ""));
                if (fam.trim().isEmpty()) continue;
                String cat = normalizeCategory(o.optString("category", ""));
                List<Font> list = out.get(cat);
                if (list == null) { list = new ArrayList<>(); out.put(cat, list); }
                list.add(new Font(fam, cat));
            }
            Comparator<Font> byName = new Comparator<Font>() {
                @Override public int compare(Font a, Font b) {
                    return a.family.compareToIgnoreCase(b.family);
                }
            };
            for (List<Font> list : out.values()) Collections.sort(list, byName);
        } catch (Exception ignored) { }
        return out;
    }

    /** Local-only lookup; never performs network I/O. */
    static File cachedFile(Context c, String key) {
        if (key == null || !key.startsWith("g:")) return null;
        File f = new File(Ui.fontDir(c), fileName(key));
        return f.isFile() && f.length() > 0 ? f : null;
    }

    /** Download once, write to a temporary file, then atomically publish it. */
    static File fontFile(Context c, String key) {
        if (key == null || !key.startsWith("g:")) return null;
        synchronized (DOWNLOAD_LOCK) {
            File cached = cachedFile(c, key);
            if (cached != null) return cached;
            File dest = new File(Ui.fontDir(c), fileName(key));
            File tmp = new File(Ui.fontDir(c), dest.getName() + ".part");
            try {
                String family = key.substring(2);
                byte[] css = http(cssUrl(family), "text/css");
                if (css == null) return null;
                Matcher m = CSS_URL.matcher(new String(css, StandardCharsets.UTF_8));
                if (!m.find()) return null;
                byte[] data = http(m.group(1), "font/ttf");
                if (data == null || data.length < 4) return null;
                // Accept only actual sfnt fonts, never an HTML error page.
                if (!(data[0] == 0x00 && data[1] == 0x01 && data[2] == 0x00 && data[3] == 0x00)
                        && !(data[0] == 'O' && data[1] == 'T' && data[2] == 'T' && data[3] == 'O')
                        && !(data[0] == 't' && data[1] == 'r' && data[2] == 'u' && data[3] == 'e')) {
                    return null;
                }
                try (FileOutputStream os = new FileOutputStream(tmp)) {
                    os.write(data);
                    os.getFD().sync();
                }
                if (!tmp.renameTo(dest)) {
                    //noinspection ResultOfMethodCallIgnored
                    dest.delete();
                    if (!tmp.renameTo(dest)) return null;
                }
                return dest;
            } catch (Exception e) {
                Logx.e("FontRepo.fontFile", e);
                return null;
            } finally {
                if (tmp.exists()) tmp.delete();
            }
        }
    }

    static String fileName(String key) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(key.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder("gf_");
            for (int i = 0; i < 12; i++) sb.append(String.format(Locale.US, "%02x", digest[i]));
            return sb.append(".ttf").toString();
        } catch (Exception e) {
            return "gf_" + Integer.toHexString(key.hashCode()) + ".ttf";
        }
    }

    static String fontVersion(File f) {
        return f == null ? "0" : f.length() + "-" + f.lastModified();
    }

    private static String cssUrl(String family) {
        StringBuilder sb = new StringBuilder("https://fonts.googleapis.com/css2?family=");
        for (String part : family.trim().split("\\s+")) {
            if (sb.charAt(sb.length() - 1) != '=') sb.append('+');
            sb.append(part);
        }
        return sb.append("&display=swap").toString();
    }

    private static String normalizeCategory(String raw) {
        if (raw == null) return "其它 / Other";
        String r = raw.toLowerCase(Locale.US).trim();
        if (r.contains("sans")) return "无衬线 / Sans Serif";
        if (r.contains("serif")) return "衬线 / Serif";
        if (r.contains("mono")) return "等宽 / Monospace";
        if (r.contains("hand")) return "手写 / Handwriting";
        if (r.contains("display")) return "展示 / Display";
        return "其它 / Other";
    }

    private static byte[] http(String url, String accept) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestProperty("User-Agent", UA);
        c.setRequestProperty("Accept", accept);
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setInstanceFollowRedirects(true);
        InputStream in = null;
        try {
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) return null;
            in = c.getInputStream();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toByteArray();
        } finally {
            if (in != null) try { in.close(); } catch (Exception ignored) { }
            c.disconnect();
        }
    }
}
