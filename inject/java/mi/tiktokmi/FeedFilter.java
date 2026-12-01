package mi.tiktokmi;

import android.content.Context;
import android.content.SharedPreferences;

import com.ss.android.ugc.aweme.feed.model.Aweme;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * TikTok W: posts whose caption carries a word you listed are left out of the
 * feed, next to the hashtag filter in Feed.unwanted. Local only; off by default,
 * and off means every post goes through untouched.
 */
final class FeedFilter {

    private FeedFilter() {}

    static final String KEY_ON = "w_feed_words_on";
    static final String KEY = "w_feed_words";
    static final int MOST = 60;

    private static volatile List<String> cached;
    private static volatile Boolean on;

    static boolean isEnabled() {
        Boolean known = on;
        if (known != null) return known;
        SharedPreferences prefs = prefs();
        if (prefs == null) return false;
        boolean value = prefs.getBoolean(KEY_ON, false);
        on = value;
        return value;
    }

    static void setEnabled(boolean enabled) {
        on = enabled;
        SharedPreferences prefs = prefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_ON, enabled).apply();
    }

    static List<String> words() {
        List<String> known = cached;
        if (known != null) return known;
        List<String> out = parse(prefs() == null ? "" : prefs().getString(KEY, ""));
        cached = out;
        return out;
    }

    static void setWords(String raw) {
        List<String> parsed = parse(raw);
        cached = parsed;
        SharedPreferences prefs = prefs();
        if (prefs != null) prefs.edit().putString(KEY, join(parsed)).apply();
    }

    /** One word or phrase per line or comma; trimmed, lower-cased, at most MOST. */
    static List<String> parse(String raw) {
        List<String> out = new ArrayList<String>();
        if (raw == null) return out;
        for (String part : raw.split("[\\n,]")) {
            String word = part.trim().toLowerCase(Locale.ROOT);
            if (word.length() > 0 && !out.contains(word) && out.size() < MOST) out.add(word);
        }
        return out;
    }

    private static String join(List<String> words) {
        StringBuilder out = new StringBuilder();
        for (String word : words) {
            if (out.length() > 0) out.append('\n');
            out.append(word);
        }
        return out.toString();
    }

    /** Pure rule, tested on its own: does this text carry any of the words? */
    static boolean matches(String text, List<String> words) {
        if (text == null || words == null || words.isEmpty()) return false;
        String lower = text.toLowerCase(Locale.ROOT);
        for (String word : words) if (word.length() > 0 && lower.contains(word)) return true;
        return false;
    }

    static boolean blocks(Aweme post) {
        if (!isEnabled() || post == null) return false;
        try {
            return matches(post.getDesc(), words());
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static SharedPreferences prefs() {
        try {
            Context context = Margy.context();
            return context == null ? null : context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
