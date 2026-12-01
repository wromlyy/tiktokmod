package mi.tiktokmi;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * TikTok W's own switches. They live in the mod's preferences file (Margy.PREFS)
 * under a "w_" prefix, so the backup and the reset can find all of them, and
 * every one of them is off until the user turns it on.
 */
final class WPrefs {

    private WPrefs() {}

    static final String PREFIX = "w_";

    static final String HISTORY = "w_watch_history";
    static final String HISTORY_PAUSED = "w_watch_history_paused";
    static final String STATS = "w_watch_stats";
    static final String FEED_FILTER = "w_feed_filter";
    static final String FEED_WORDS = "w_feed_words";
    static final String COMMENT_FILTER = "w_comment_filter";
    static final String COMMENT_WORDS = "w_comment_words";
    static final String TRANSLATE = "w_translate";
    static final String TRANSLATE_AUTO = "w_translate_auto";
    static final String TRANSLATE_TO = "w_translate_to";
    static final String APP_LOCK = "w_app_lock";
    static final String RECENT_PROFILES = "w_recent_profiles";
    static final String FAVORITE_AUTHORS = "w_favorite_authors";

    static SharedPreferences prefs() {
        Context context = Margy.context();
        return context == null ? null : context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE);
    }

    static boolean on(String key) {
        SharedPreferences prefs = prefs();
        return prefs != null && prefs.getBoolean(key, false);
    }

    static void set(String key, boolean value) {
        SharedPreferences prefs = prefs();
        if (prefs != null) prefs.edit().putBoolean(key, value).apply();
    }

    static String text(String key, String fallback) {
        SharedPreferences prefs = prefs();
        String value = prefs == null ? null : prefs.getString(key, fallback);
        return value == null ? fallback : value;
    }

    static void put(String key, String value) {
        SharedPreferences prefs = prefs();
        if (prefs != null) prefs.edit().putString(key, value).apply();
    }
}
