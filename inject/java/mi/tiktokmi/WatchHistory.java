package mi.tiktokmi;

import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * TikTok W: the videos you have watched, kept only on the phone (files/w-history.json),
 * and how many and for how long per day. Off by default; when the switch is off
 * {@link #seen} returns at once and nothing is written. No network.
 */
final class WatchHistory {

    private WatchHistory() {}

    static final int MOST = 2000;
    /** Time on one video is counted up to this, so a phone left on the table does not inflate the stats. */
    static final long LONGEST_MS = 10L * 60 * 1000;

    static final class Entry {
        final String id, author, desc;
        final long at;
        Entry(String id, String author, String desc, long at) {
            this.id = id; this.author = author == null ? "" : author; this.desc = desc == null ? "" : desc; this.at = at;
        }
    }

    private static final Object LOCK = new Object();
    private static List<Entry> entries;
    private static String lastId;
    private static long lastAt;

    /** Called when a post becomes the current one (VideoActions.selected). */
    static void seen(Object post) {
        boolean history = WPrefs.on(WPrefs.HISTORY) && !WPrefs.on(WPrefs.HISTORY_PAUSED);
        boolean stats = WPrefs.on(WPrefs.STATS);
        if (post == null || (!history && !stats)) return;
        try {
            String id = NativeRead.aid(post);
            if (id == null || id.equals(lastId)) return;
            long now = System.currentTimeMillis();
            if (stats) countTime(lastAt == 0 ? 0 : Math.min(LONGEST_MS, now - lastAt), now);
            lastId = id;
            lastAt = now;
            if (!history) return;
            Object author = NativeRead.get(post, "getAuthor");
            Object name = author == null ? null : NativeRead.get(author, "getUniqueId");
            Object desc = NativeRead.get(post, "getDesc");
            add(new Entry(id, name == null ? "" : String.valueOf(name), desc == null ? "" : String.valueOf(desc), now));
        } catch (Throwable ignored) {
            // history is a convenience; the feed must never fail because of it
        }
    }

    static String day(long at) {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date(at));
    }

    private static void countTime(long spent, long now) {
        String key = "w_stats_" + day(now);
        android.content.SharedPreferences prefs = WPrefs.prefs();
        if (prefs == null) return;
        prefs.edit().putInt(key + "_n", prefs.getInt(key + "_n", 0) + 1)
                .putLong(key + "_ms", prefs.getLong(key + "_ms", 0) + Math.max(0, spent)).apply();
    }

    static int countOn(long at) {
        android.content.SharedPreferences prefs = WPrefs.prefs();
        return prefs == null ? 0 : prefs.getInt("w_stats_" + day(at) + "_n", 0);
    }

    static long millisOn(long at) {
        android.content.SharedPreferences prefs = WPrefs.prefs();
        return prefs == null ? 0 : prefs.getLong("w_stats_" + day(at) + "_ms", 0);
    }

    private static void add(Entry entry) {
        synchronized (LOCK) {
            List<Entry> all = load();
            for (int i = all.size() - 1; i >= 0; i--) if (all.get(i).id.equals(entry.id)) all.remove(i);
            all.add(0, entry);
            while (all.size() > MOST) all.remove(all.size() - 1);
            save(all);
        }
    }

    /** Newest first; query matches author or description (case-insensitive); from/to are millis, 0 = open. */
    static List<Entry> find(String query, long from, long to) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Entry> out = new ArrayList<Entry>();
        synchronized (LOCK) {
            for (Entry e : load()) {
                if (from > 0 && e.at < from) continue;
                if (to > 0 && e.at > to) continue;
                if (q.length() > 0 && !e.author.toLowerCase(Locale.ROOT).contains(q)
                        && !e.desc.toLowerCase(Locale.ROOT).contains(q)) continue;
                out.add(e);
            }
        }
        return out;
    }

    static void remove(String id) {
        synchronized (LOCK) {
            List<Entry> all = load();
            for (int i = all.size() - 1; i >= 0; i--) if (all.get(i).id.equals(id)) all.remove(i);
            save(all);
        }
    }

    static void clear() {
        synchronized (LOCK) { entries = new ArrayList<Entry>(); save(entries); }
    }

    private static File file() {
        Context context = Margy.context();
        return context == null ? null : new File(context.getFilesDir(), "w-history.json");
    }

    private static List<Entry> load() {
        if (entries != null) return entries;
        entries = new ArrayList<Entry>();
        File file = file();
        if (file == null || !file.isFile()) return entries;
        try {
            FileInputStream in = new FileInputStream(file);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) > 0; ) bytes.write(buffer, 0, n);
            in.close();
            JSONArray array = new JSONArray(bytes.toString("UTF-8"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject one = array.getJSONObject(i);
                entries.add(new Entry(one.optString("id"), one.optString("author"), one.optString("desc"), one.optLong("at")));
            }
        } catch (Throwable ignored) {
            entries = new ArrayList<Entry>();
        }
        return entries;
    }

    /** The history as JSON, for the backup centre. */
    static String export() {
        JSONArray array = new JSONArray();
        synchronized (LOCK) {
            try {
                for (Entry e : load()) array.put(new JSONObject().put("id", e.id).put("author", e.author).put("desc", e.desc).put("at", e.at));
            } catch (Throwable ignored) {}
        }
        return array.toString();
    }

    private static void save(List<Entry> all) {
        File file = file();
        if (file == null) return;
        final String json;
        try {
            JSONArray array = new JSONArray();
            for (Entry e : all) array.put(new JSONObject().put("id", e.id).put("author", e.author).put("desc", e.desc).put("at", e.at));
            json = array.toString();
        } catch (Throwable t) {
            return;
        }
        final File target = file;
        new Thread(() -> {
            try {
                File temp = new File(target.getPath() + ".tmp");
                FileOutputStream out = new FileOutputStream(temp);
                out.write(json.getBytes("UTF-8"));
                out.close();
                if (!temp.renameTo(target)) target.delete();
                temp.renameTo(target);
            } catch (Throwable ignored) {}
        }, "w-history").start();
    }
}
