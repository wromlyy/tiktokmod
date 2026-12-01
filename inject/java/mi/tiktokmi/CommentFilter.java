package mi.tiktokmi;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * TikTok W: hide comments that carry a listed word, and search the loaded ones.
 * Local only, off by default; off means every comment is shown untouched.
 */
final class CommentFilter {

    private CommentFilter() {}

    static boolean isEnabled() {
        return WPrefs.on(WPrefs.COMMENT_FILTER);
    }

    static void setEnabled(boolean on) {
        WPrefs.set(WPrefs.COMMENT_FILTER, on);
    }

    static List<String> words() {
        return FeedFilter.parse(WPrefs.text(WPrefs.COMMENT_WORDS, ""));
    }

    static void setWords(String raw) {
        List<String> parsed = FeedFilter.parse(raw);
        StringBuilder out = new StringBuilder();
        for (String w : parsed) { if (out.length() > 0) out.append('\n'); out.append(w); }
        WPrefs.put(WPrefs.COMMENT_WORDS, out.toString());
    }

    /** Whether a comment with this text is hidden. */
    static boolean hides(String text) {
        return isEnabled() && FeedFilter.matches(text, words());
    }

    /** The texts that contain the query, in their order (case-insensitive). */
    static List<String> search(List<String> texts, String query) {
        List<String> out = new ArrayList<String>();
        if (texts == null) return out;
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        for (String t : texts) if (t != null && (q.length() == 0 || t.toLowerCase(Locale.ROOT).contains(q))) out.add(t);
        return out;
    }
}
