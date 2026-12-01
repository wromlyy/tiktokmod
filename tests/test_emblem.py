"""The in-mod badge (Emblem.java) is the launcher foreground, byte for byte."""
import base64
import hashlib
import pathlib
import re
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]


def emblem_bytes():
    source = (ROOT / "inject/java/mi/tiktokmi/Emblem.java").read_text(encoding="utf-8")
    body = source.split("PNG =", 1)[1].split(";", 1)[0]
    # every quoted chunk, however short: the last one is usually under 76 chars
    return base64.b64decode("".join(re.findall(r'"([A-Za-z0-9+/=]*)"', body)))


class EmblemTest(unittest.TestCase):
    def test_emblem_is_the_xxhdpi_foreground(self):
        foreground = (ROOT / "icon_out/mipmap-xxhdpi/ic_launcher_foreground.png").read_bytes()
        emblem = emblem_bytes()
        self.assertEqual(len(emblem), len(foreground))
        self.assertEqual(hashlib.sha256(emblem).hexdigest(),
                         hashlib.sha256(foreground).hexdigest())


if __name__ == "__main__":
    unittest.main()
