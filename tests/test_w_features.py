import hashlib
import pathlib
import re
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]
J = ROOT / 'inject/java/mi/tiktokmi'


def src(name):
    return (J / (name + '.java')).read_text(encoding='utf-8')


class WatchHistoryTest(unittest.TestCase):
    def test_off_by_default_and_hooked(self):
        s = src('WatchHistory')
        self.assertIn('WPrefs.on(WPrefs.HISTORY)', s)
        self.assertIn('if (post == null || (!history && !stats)) return;', s)
        self.assertIn('WatchHistory.seen(post)', src('VideoActions'))

    def test_local_only(self):
        s = src('WatchHistory')
        self.assertIn('w-history.json', s)
        self.assertNotIn('HttpURLConnection', s)
        self.assertIn('static void remove(String id)', s)
        self.assertIn('static List<Entry> find(String query, long from, long to)', s)


class AppLockHashTest(unittest.TestCase):
    def python_hash(self, salt, pin):
        return hashlib.sha256((salt + ':' + pin).encode('utf-8')).hexdigest()

    def test_rule_and_no_plain_pin(self):
        s = src('AppLock')
        self.assertIn('MessageDigest.getInstance("SHA-256")', s)
        self.assertIn('(salt + ":" + pin)', s)
        self.assertIn('SecureRandom', s)
        self.assertNotRegex(s, r'putString\([^)]*,\s*pin\)')
        self.assertEqual(len(self.python_hash('ab', '1234')), 64)

    def test_backup_never_exports_pin(self):
        s = src('BackupCenter')
        self.assertIn('!key.equals(AppLock.HASH)', s)
        self.assertIn('!key.equals(AppLock.SALT)', s)


class SwitchesTest(unittest.TestCase):
    def test_every_switch_in_settings_and_kyrgyz(self):
        settings = src('SettingsActivity')
        ky = src('KyText')
        self.assertIn('column.addView(wrap(wFeatures()))', settings)
        for key in ('W_HISTORY', 'W_STATS', 'W_FEED_FILTER', 'W_COMMENT_FILTER',
                    'W_TRANSLATE', 'W_APP_LOCK', 'W_OPEN_PROFILE', 'W_BACKUP'):
            self.assertIn('Text.' + key, settings)
            m = re.search(r'static final String ' + key + r' = pick\("([^"]+)"', src('Text'))
            self.assertIsNotNone(m, key)
            self.assertIn('add("' + m.group(1) + '"', ky, key)


if __name__ == '__main__':
    unittest.main()
