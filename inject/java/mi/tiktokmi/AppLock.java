package mi.tiktokmi;

import android.content.SharedPreferences;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * TikTok W: a PIN for the app. Only a salted SHA-256 hash is stored (never the PIN),
 * in the mod's preferences. Off by default; with no PIN set nothing is locked.
 */
final class AppLock {

    private AppLock() {}

    static final String HASH = "w_app_lock_hash";
    static final String SALT = "w_app_lock_salt";
    static final int SHORTEST = 4;

    private static volatile boolean unlocked;

    static boolean isEnabled() {
        return WPrefs.on(WPrefs.APP_LOCK) && WPrefs.text(HASH, "").length() > 0;
    }

    /** Hex SHA-256 of salt + pin; pure, so it is tested on its own. */
    static String hash(String salt, String pin) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] out = digest.digest((salt + ":" + pin).getBytes("UTF-8"));
            StringBuilder hex = new StringBuilder();
            for (byte b : out) hex.append(String.format("%02x", b & 0xff));
            return hex.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    static boolean setPin(String pin) {
        if (pin == null || pin.length() < SHORTEST) return false;
        byte[] raw = new byte[16];
        new SecureRandom().nextBytes(raw);
        StringBuilder salt = new StringBuilder();
        for (byte b : raw) salt.append(String.format("%02x", b & 0xff));
        SharedPreferences prefs = WPrefs.prefs();
        if (prefs == null) return false;
        prefs.edit().putString(SALT, salt.toString()).putString(HASH, hash(salt.toString(), pin))
                .putBoolean(WPrefs.APP_LOCK, true).apply();
        unlocked = true;
        return true;
    }

    static boolean check(String pin) {
        String expected = WPrefs.text(HASH, "");
        boolean ok = pin != null && expected.length() > 0 && expected.equals(hash(WPrefs.text(SALT, ""), pin));
        if (ok) unlocked = true;
        return ok;
    }

    static void disable() {
        SharedPreferences prefs = WPrefs.prefs();
        if (prefs != null) prefs.edit().remove(HASH).remove(SALT).putBoolean(WPrefs.APP_LOCK, false).apply();
    }

    /** Whether the launch screen should ask for the PIN now. */
    static boolean needsUnlock() {
        return isEnabled() && !unlocked;
    }
}
