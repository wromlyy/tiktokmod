package mi.tiktokmi;

/**
 * TikTok W Media Inspector: resolution, duration, bit rate and format of the
 * current video, read from TikTok's own Video model (no network).
 */
final class MediaInspector {

    private MediaInspector() {}

    static final class Info {
        final int width, height;
        final long durationMs, bitRate;
        final String format;
        Info(int width, int height, long durationMs, long bitRate, String format) {
            this.width = width; this.height = height; this.durationMs = durationMs; this.bitRate = bitRate; this.format = format;
        }
    }

    static Info of(Object post) {
        Object video = post == null ? null : NativeRead.get(post, "getVideo");
        if (video == null) return null;
        int width = (int) NativeRead.number(NativeRead.get(video, "getWidth"));
        int height = (int) NativeRead.number(NativeRead.get(video, "getHeight"));
        long duration = NativeRead.number(NativeRead.get(video, "getDuration"));
        long bitRate = NativeRead.number(NativeRead.get(video, "getBitRate"));
        Object ratio = NativeRead.get(video, "getRatio");
        return new Info(width, height, duration, bitRate, ratio == null ? "mp4" : "mp4 " + ratio);
    }

    /** Pure: one readable line, e.g. "1080×1920 · 0:15 · 2.4 Mbit/s · mp4". */
    static String describe(int width, int height, long durationMs, long bitRate, String format) {
        StringBuilder out = new StringBuilder();
        if (width > 0 && height > 0) out.append(width).append('×').append(height);
        if (durationMs > 0) {
            long s = durationMs / 1000;
            if (out.length() > 0) out.append(" · ");
            out.append(s / 60).append(':').append(s % 60 < 10 ? "0" : "").append(s % 60);
        }
        if (bitRate > 0) {
            if (out.length() > 0) out.append(" · ");
            out.append(String.format(java.util.Locale.US, "%.1f Mbit/s", bitRate / 1_000_000.0));
        }
        if (format != null && format.length() > 0) {
            if (out.length() > 0) out.append(" · ");
            out.append(format);
        }
        return out.toString();
    }

    static String describe(Object post) {
        Info info = of(post);
        return info == null ? "" : describe(info.width, info.height, info.durationMs, info.bitRate, info.format);
    }
}
