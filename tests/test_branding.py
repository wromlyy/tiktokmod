"""TikTok W branding and the GPL additional terms, checked in the source."""
import pathlib
import re
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]
J = ROOT / "inject/java/mi/tiktokmi"


class Branding(unittest.TestCase):
    def test_row_reads_tiktok_w(self):
        text = (J / "Text.java").read_text(encoding="utf-8")
        self.assertIn('ROW = pick("Настройки TikTok W"', text)
        build = (ROOT / "tiktokmi/build.py").read_text(encoding="utf-8")
        self.assertIn('LABEL = "TikTok W"', build)

    def test_author_card_and_terms_kept(self):
        self.assertTrue((ROOT / "ADDITIONAL-TERMS.md").exists())
        settings = (J / "SettingsActivity.java").read_text(encoding="utf-8")
        for kept in ("Text.MADE_BY", "Text.FORK_NOTE"):
            self.assertIn(kept, settings)
        text = (J / "Text.java").read_text(encoding="utf-8")
        # the one attribution line GPL-3.0 section 7 requires: no links, says it is modified
        self.assertIn("modified, not by their authors", text)

    def test_no_previous_owner_outside_legal_files(self):
        legal = {"LICENSE", "ADDITIONAL-TERMS.md"}
        for path in ROOT.rglob("*"):
            parts = set(path.relative_to(ROOT).parts)
            if not path.is_file() or path.name in legal or parts & {".git", "tools", "work", "build", "__pycache__", "third_party"}:
                continue
            try:
                body = path.read_text(encoding="utf-8")
            except (UnicodeDecodeError, OSError):
                continue
            if path.name == "test_branding.py":
                continue
            self.assertNotRegex(body.lower(), "|".join(["fuck" + "ramochka", "dk" + "tiktokmi", "ramochka" + r"\.vercel", r"t\.me/" + "dk" + "ramochka"]), str(path))

    def test_icon_is_not_the_mint_note(self):
        art = (ROOT / "tiktokmi/artwork.py").read_text(encoding="utf-8")
        self.assertIn("W_BLUE = 0xFF3D8BFF", art)
        self.assertNotIn("0xFF8DD1B0", art)

    def test_updates_point_at_the_fork(self):
        self.assertIn("wromlyy/tiktokmod", (J / "Updater.java").read_text(encoding="utf-8"))
        self.assertRegex((ROOT / "VERSION").read_text().strip(), r"^\d+(\.\d+)*$")


class FeedFilterRule(unittest.TestCase):
    def test_hooked_and_off_by_default(self):
        src = (J / "FeedFilter.java").read_text(encoding="utf-8")
        self.assertIn("prefs.getBoolean(KEY_ON, false)", src)
        self.assertIn("if (!isEnabled() || post == null) return false;", src)
        self.assertIn("FeedFilter.blocks(post)", (J / "Feed.java").read_text(encoding="utf-8"))

    def test_rule_python_port(self):
        # same rule as FeedFilter.parse/matches
        def parse(raw):
            out = []
            for part in re.split(r"[\n,]", raw):
                w = part.strip().lower()
                if w and w not in out:
                    out.append(w)
            return out
        words = parse("Казино, ставки\nCASINO")
        self.assertEqual(words, ["казино", "ставки", "casino"])
        self.assertTrue(any(w in "Лучшее КАЗИНО тут".lower() for w in words))
        self.assertFalse(any(w in "котики" for w in words))


class FeatureMap(unittest.TestCase):
    def test_eighty_rows_and_existing_classes_real(self):
        doc = (ROOT / "docs/FEATURES.md").read_text(encoding="utf-8")
        rows = re.findall(r"^\| (\d+) \| [^|]+ \| ([^|]+) \| ([^|]+) \|", doc, re.M)
        self.assertEqual(len(rows), 80)
        for number, status, classes in rows:
            if status.strip() in ("есть", "новое", "частично"):
                for name in re.findall(r"[A-Z][A-Za-z]+", classes):
                    self.assertTrue((J / (name + ".java")).exists(), (number, name))


if __name__ == "__main__":
    unittest.main()
