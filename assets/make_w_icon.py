"""Draw TikTok W's own icon: a white W on the W blue (#3D8BFF).

    python3 assets/make_w_icon.py

TikTok W's note icon belongs to its author (ADDITIONAL-TERMS section 3), so
TikTok W ships this one instead. The W is the same polygon as
`tiktokmi/artwork.py` GLYPH, drawn in the 108-unit adaptive-icon square and
kept inside the 72-unit safe zone (18..90). Every PNG in icon_out/ is rewritten
at the size it already has, so the build reads them exactly as before.
"""
import os
import sys

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, ROOT)
from tiktokmi import artwork  # noqa: E402

BLUE = (0x3D, 0x8B, 0xFF, 255)
WHITE = (255, 255, 255, 255)
SUPER = 4


def glyph_points(size):
    k = size / 108.0
    return [(x * k, y * k) for x, y in artwork.W_POINTS]


def render(size, background, mask=None):
    big = size * SUPER
    image = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    if background:
        if mask == "round":
            draw.ellipse((0, 0, big - 1, big - 1), fill=BLUE)
        elif mask == "square":
            draw.rounded_rectangle((0, 0, big - 1, big - 1), radius=big * 0.18, fill=BLUE)
        else:
            draw.rectangle((0, 0, big, big), fill=BLUE)
    if background is not None:
        draw.polygon(glyph_points(big), fill=WHITE)
    return image.resize((size, size), Image.LANCZOS)


def main():
    out = os.path.join(ROOT, "icon_out")
    written = 0
    for folder, _dirs, files in os.walk(out):
        for name in files:
            if not name.endswith(".png"):
                continue
            path = os.path.join(folder, name)
            with Image.open(path) as old:
                size = old.size[0]
            if name == "ic_launcher_background.png":
                image = Image.new("RGBA", (size, size), BLUE)
            elif name == "ic_launcher_foreground.png" or name.endswith("-glyph.png"):
                image = render(size, False)
            elif "round" in name:
                image = render(size, True, "round")
            elif name.startswith("margyt-1024"):
                image = render(size, True)
            else:
                image = render(size, True, "square")
            image.save(path, optimize=True)
            written += 1
    print("icons written:", written)


if __name__ == "__main__":
    main()
