"""TikTok W: Kyrgyz (ru/ky/en) and the 'Mod language' setting, checked in the source."""
import pathlib
import re
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]
J = ROOT / "inject/java/mi/tiktokmi"


def read(name):
    return (J / name).read_text(encoding="utf-8")


class KyrgyzLanguage(unittest.TestCase):
    def test_setting_exists_with_four_choices(self):
        ky = read("KyText.java")
        self.assertIn('KEY = "w_language"', ky)
        self.assertRegex(ky, r'CHOICES\s*=\s*\{AUTO, RU, KY, EN\}')
        settings = read("SettingsActivity.java")
        self.assertIn("chooseModLanguage", settings)
        self.assertIn("Text.MOD_LANGUAGE", settings)

    def test_pick_and_local_fall_back_to_russian(self):
        text = read("Text.java")
        self.assertIn("if (KY) return KyText.of(russian);", text)
        self.assertIn("if (language == 3) return KyText.of(russian);", read("Local.java"))
        ky = read("KyText.java")
        # an untranslated line comes back as the Russian, never blank
        self.assertIn("return said == null ? russian : said;", ky)

    def test_locale_auto_maps_kyrgyz(self):
        ky = read("KyText.java")
        self.assertIn('if ("ky".equals(language)) return KY;', ky)
        self.assertIn('if ("uk".equals(language)) return "uk";', ky)

    def test_headings_translated_and_not_blank(self):
        ky = read("KyText.java")
        pairs = re.findall(r'add\("([^"]+)",\s*"([^"]*)"\)', ky)
        self.assertGreater(len(pairs), 40)
        for russian, kyrgyz in pairs:
            self.assertTrue(kyrgyz.strip(), russian)
        keys = {r for r, _ in pairs}
        for heading in ("Скачивание", "Просмотр", "История и статистика", "Комментарии и перевод",
                        "Приватность", "Интерфейс", "Данные", "О моде", "Язык мода"):
            self.assertIn(heading, keys)

    def test_ukrainian_strings_kept(self):
        self.assertIn('private static final boolean UK = "uk".equals(CHOSEN);', read("Text.java"))


if __name__ == "__main__":
    unittest.main()
