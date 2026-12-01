package mi.tiktokmi;

import android.content.SharedPreferences;
import java.util.Iterator;
import java.util.Map;
import org.json.JSONObject;

/**
 * TikTok W: export, import and reset of the TikTok W settings (every "w_" key)
 * and the watch history, as one JSON document. The app-lock hash and salt are
 * never exported. Local only.
 */
final class BackupCenter {

    private BackupCenter() {}

    static final int SCHEMA = 1;

    static boolean exported(String key) {
        return key != null && key.startsWith(WPrefs.PREFIX)
                && !key.equals(AppLock.HASH) && !key.equals(AppLock.SALT);
    }

    static String export() {
        try {
            JSONObject root = new JSONObject().put("app", "TikTok W").put("schema", SCHEMA);
            JSONObject settings = new JSONObject();
            SharedPreferences prefs = WPrefs.prefs();
            if (prefs != null) for (Map.Entry<String, ?> e : prefs.getAll().entrySet())
                if (exported(e.getKey())) settings.put(e.getKey(), e.getValue());
            root.put("settings", settings);
            root.put("history", new org.json.JSONArray(WatchHistory.export()));
            return root.toString(2);
        } catch (Throwable t) {
            return "{}";
        }
    }

    /** Applies the settings of an export; returns how many were applied, -1 for a bad file. */
    static int restore(String json) {
        try {
            JSONObject root = new JSONObject(json);
            if (!"TikTok W".equals(root.optString("app"))) return -1;
            JSONObject settings = root.optJSONObject("settings");
            SharedPreferences prefs = WPrefs.prefs();
            if (settings == null || prefs == null) return -1;
            SharedPreferences.Editor edit = prefs.edit();
            int n = 0;
            for (Iterator<String> keys = settings.keys(); keys.hasNext(); ) {
                String key = keys.next();
                if (!exported(key)) continue;
                Object value = settings.get(key);
                if (value instanceof Boolean) edit.putBoolean(key, (Boolean) value);
                else if (value instanceof Integer) edit.putInt(key, (Integer) value);
                else if (value instanceof Long) edit.putLong(key, (Long) value);
                else edit.putString(key, String.valueOf(value));
                n++;
            }
            edit.apply();
            return n;
        } catch (Throwable t) {
            return -1;
        }
    }

    /** Removes every TikTok W setting (including the app lock) and the history. */
    static void reset() {
        SharedPreferences prefs = WPrefs.prefs();
        if (prefs != null) {
            SharedPreferences.Editor edit = prefs.edit();
            for (String key : prefs.getAll().keySet()) if (key.startsWith(WPrefs.PREFIX)) edit.remove(key);
            edit.apply();
        }
        WatchHistory.clear();
    }
}
