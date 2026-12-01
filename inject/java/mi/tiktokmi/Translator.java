package mi.tiktokmi;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * TikTok W: translate a caption, comment or bio into ru / ky / en.
 * Off by default. Results are kept in an LRU cache (files/w-tr-cache.json), so the
 * original stays available and the same text is never fetched twice. Failures are
 * silent (the original is shown) and logged to the Diary.
 */
final class Translator {

    private Translator() {}

    interface Done { void on(String translated, String original); }

    static final int CACHE = 500;
    static final String[] TARGETS = {"ru", "ky", "en"};

    private static final Object LOCK = new Object();
    private static LinkedHashMap<String, String> cache;

    static boolean isEnabled() { return WPrefs.on(WPrefs.TRANSLATE); }
    static boolean isAuto() { return isEnabled() && WPrefs.on(WPrefs.TRANSLATE_AUTO); }

    /** The target language: the setting, else the mod's language. */
    static String target() {
        String chosen = WPrefs.text(WPrefs.TRANSLATE_TO, "");
        if (chosen.length() > 0) return chosen;
        String mod = KyText.chosen();
        return mod == null || mod.length() == 0 ? "en" : mod;
    }

    static String key(String to, String text) { return to + "|" + text; }

    static String cached(String text) {
        synchronized (LOCK) { return load().get(key(target(), text)); }
    }

    /** Translates in the background and answers on the main thread. */
    static void translate(final String text, final Done done) {
        if (text == null || text.trim().length() == 0 || !isEnabled()) { done.on(text, text); return; }
        final String to = target();
        String hit = cached(text);
        if (hit != null) { done.on(hit, text); return; }
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            String result = text;
            try {
                result = fetch(text, to);
                synchronized (LOCK) {
                    LinkedHashMap<String, String> all = load();
                    all.put(key(to, text), result);
                    while (all.size() > CACHE) { Iterator<String> it = all.keySet().iterator(); it.next(); it.remove(); }
                    save(all);
                }
            } catch (Throwable t) {
                try { Diary.note("translate: " + t); } catch (Throwable ignored) {}
            }
            final String out = result;
            main.post(() -> done.on(out, text));
        }, "w-translate").start();
    }

    private static String fetch(String text, String to) throws Exception {
        URL url = new URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&dt=t&tl="
                + URLEncoder.encode(to, "UTF-8") + "&q=" + URLEncoder.encode(text, "UTF-8"));
        HttpURLConnection http = (HttpURLConnection) url.openConnection();
        http.setConnectTimeout(8000);
        http.setReadTimeout(8000);
        try {
            if (http.getResponseCode() != 200) throw new Exception("HTTP " + http.getResponseCode());
            return parse(read(http.getInputStream()));
        } finally {
            http.disconnect();
        }
    }

    /** Pure: joins the translated segments of a gtx answer. */
    static String parse(String body) throws Exception {
        JSONArray parts = new JSONArray(body).getJSONArray(0);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < parts.length(); i++) {
            JSONArray one = parts.optJSONArray(i);
            if (one != null && !one.isNull(0)) out.append(one.getString(0));
        }
        return out.toString();
    }

    private static String read(InputStream in) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int n; (n = in.read(buffer)) > 0; ) bytes.write(buffer, 0, n);
        in.close();
        return bytes.toString("UTF-8");
    }

    private static File file() {
        Context context = Margy.context();
        return context == null ? null : new File(context.getFilesDir(), "w-tr-cache.json");
    }

    private static LinkedHashMap<String, String> load() {
        if (cache != null) return cache;
        cache = new LinkedHashMap<String, String>(16, 0.75f, true);
        File file = file();
        if (file == null || !file.isFile()) return cache;
        try {
            JSONObject json = new JSONObject(read(new FileInputStream(file)));
            for (Iterator<String> keys = json.keys(); keys.hasNext(); ) { String k = keys.next(); cache.put(k, json.getString(k)); }
        } catch (Throwable ignored) {}
        return cache;
    }

    private static void save(Map<String, String> all) {
        File file = file();
        if (file == null) return;
        try {
            JSONObject json = new JSONObject();
            for (Map.Entry<String, String> e : all.entrySet()) json.put(e.getKey(), e.getValue());
            FileOutputStream out = new FileOutputStream(file);
            out.write(json.toString().getBytes("UTF-8"));
            out.close();
        } catch (Throwable ignored) {}
    }

    static void clearCache() {
        synchronized (LOCK) {
            cache = new LinkedHashMap<String, String>(16, 0.75f, true);
            File file = file();
            if (file != null) file.delete();
        }
    }
}
