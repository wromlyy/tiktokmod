package mi.tiktokmi;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import java.util.ArrayList;
import java.util.List;

/**
 * TikTok W quick actions for the current video: copy its link, its id, the
 * author's id and nickname, open a profile by @id, and the recently visited
 * profiles (kept locally, at most 30).
 */
final class QuickActions {

    private QuickActions() {}

    static final int RECENT = 30;

    /** Pure: the public link of a video. */
    static String link(String author, String id) {
        if (id == null || id.length() == 0) return null;
        return author == null || author.length() == 0
                ? "https://www.tiktok.com/video/" + id
                : "https://www.tiktok.com/@" + author + "/video/" + id;
    }

    /** Pure: "@name", "name" or a profile link -> "name"; null when it is not a handle. */
    static String handle(String typed) {
        if (typed == null) return null;
        String s = typed.trim();
        int at = s.lastIndexOf("/@");
        if (at >= 0) s = s.substring(at + 2);
        if (s.startsWith("@")) s = s.substring(1);
        int cut = s.indexOf('/');
        if (cut >= 0) s = s.substring(0, cut);
        int q = s.indexOf('?');
        if (q >= 0) s = s.substring(0, q);
        return s.matches("[A-Za-z0-9._]{1,32}") ? s : null;
    }

    static String author(Object post) {
        Object author = post == null ? null : NativeRead.get(post, "getAuthor");
        Object name = author == null ? null : NativeRead.get(author, "getUniqueId");
        return name == null ? "" : String.valueOf(name);
    }

    static String nickname(Object post) {
        Object author = post == null ? null : NativeRead.get(post, "getAuthor");
        Object name = author == null ? null : NativeRead.get(author, "getNickname");
        return name == null ? "" : String.valueOf(name);
    }

    static boolean copy(Context context, String label, String text) {
        if (context == null || text == null || text.length() == 0) return false;
        ClipboardManager clip = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clip == null) return false;
        clip.setPrimaryClip(ClipData.newPlainText(label, text));
        return true;
    }

    static boolean copyLink(Context context, Object post) {
        return copy(context, "TikTok W", link(author(post), post == null ? null : NativeRead.aid(post)));
    }

    static void openProfile(Context context, String typed) {
        String name = handle(typed);
        if (context == null || name == null) return;
        remember(name);
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tiktok.com/@" + name));
        intent.setPackage(context.getPackageName());
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { context.startActivity(intent); } catch (Throwable ignored) {}
    }

    static void remember(String name) {
        if (name == null || name.length() == 0) return;
        List<String> all = recent();
        all.remove(name);
        all.add(0, name);
        while (all.size() > RECENT) all.remove(all.size() - 1);
        StringBuilder out = new StringBuilder();
        for (String one : all) { if (out.length() > 0) out.append('\n'); out.append(one); }
        WPrefs.put(WPrefs.RECENT_PROFILES, out.toString());
    }

    static List<String> recent() {
        List<String> out = new ArrayList<String>();
        for (String one : WPrefs.text(WPrefs.RECENT_PROFILES, "").split("\n")) if (one.trim().length() > 0) out.add(one.trim());
        return out;
    }
}
