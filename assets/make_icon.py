"""Make every TikTok W icon from the user's logo.

    python3 assets/make_icon.py [--check]

Reads assets/icon-source.png (a light logo on a plain dark ground) and writes:

* every PNG in icon_out/, at the size it already has (legacy launcher icons,
  round icons, the 512 master, the adaptive-icon layers, the 1024 pictures);
* site/icon-192.png, site/icon-512.png, site/apple-touch-icon.png;
* tiktokmi/artwork.py: the adaptive-icon layers as vectors (traced once here,
  so the build itself needs neither this script nor vtracer).

Pillow and vtracer are needed by this script only.
"""
import io
import os
import re
import sys

from PIL import Image, ImageChops, ImageDraw, ImageStat

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SOURCE = os.path.join(ROOT, "assets", "icon-source.png")
OUT = os.path.join(ROOT, "icon_out")
SITE = os.path.join(ROOT, "site")
ARTWORK = os.path.join(ROOT, "tiktokmi", "artwork.py")

VIEWPORT = 108
#: the logo's longer side as a share of the adaptive square: inside the
#: 72-unit safe zone (18..90), so no launcher mask cuts it
SAFE = 66 / 108
SUPER = 4
TRACE = 1024
MAX_PATHS = 64
MAX_DATA = 60000


def load():
    image = Image.open(SOURCE).convert("RGB")
    w, h = image.size
    px = image.load()
    edge = ([px[x, 0] for x in range(w)] + [px[x, h - 1] for x in range(w)]
            + [px[0, y] for y in range(h)] + [px[w - 1, y] for y in range(h)])
    ground = tuple(round(sum(c[i] for c in edge) / len(edge)) for i in range(3))
    distance = ImageChops.difference(image, Image.new("RGB", image.size, ground)).convert("L")
    alpha = distance.point(lambda v: max(0, min(255, (v - 20) * 255 // 200)))
    solid = alpha.point(lambda v: 255 if v >= 250 else 0)
    ink = tuple(round(v) for v in ImageStat.Stat(image, mask=solid).mean)
    box = alpha.point(lambda v: 255 if v > 40 else 0).getbbox()
    logo = Image.new("RGBA", image.size, ink + (255,))
    logo.putalpha(alpha)
    # the square icons are drawn on a clean ground: the source's dark ground
    # carries faint noise, which would show as a not-quite-black field
    clean = Image.new("RGBA", image.size, ground + (255,))
    clean.alpha_composite(logo)
    return clean.convert("RGB"), ground, ink, logo.crop(box), box


def place(logo, size, share=SAFE):
    """The logo alone, on nothing, centred with its longer side = share of size."""
    scale = size * share / max(logo.size)
    small = logo.resize((max(1, round(logo.width * scale)), max(1, round(logo.height * scale))),
                        Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    canvas.alpha_composite(small, ((size - small.width) // 2, (size - small.height) // 2))
    return canvas


def masked(image, size, kind):
    """The square picture at size, cut to a rounded square or a circle."""
    big = size * SUPER
    mask = Image.new("L", (big, big), 0)
    draw = ImageDraw.Draw(mask)
    if kind == "round":
        draw.ellipse((0, 0, big - 1, big - 1), fill=255)
    else:
        draw.rounded_rectangle((0, 0, big - 1, big - 1), radius=big * 0.18, fill=255)
    out = image.convert("RGBA").resize((size, size), Image.LANCZOS)
    out.putalpha(mask.resize((size, size), Image.LANCZOS))
    return out


def rasters(source, ground, logo):
    written = 0
    for folder, _dirs, files in os.walk(OUT):
        for name in sorted(files):
            if not name.endswith(".png"):
                continue
            path = os.path.join(folder, name)
            with Image.open(path) as old:
                size = old.size[0]
            if name == "ic_launcher_background.png":
                image = Image.new("RGBA", (size, size), ground + (255,))
            elif name == "ic_launcher_foreground.png" or name.endswith("-glyph.png"):
                image = place(logo, size)
            elif "round" in name:
                image = masked(source, size, "round")
            elif name == "icon-1024.png":
                image = source.convert("RGBA").resize((size, size), Image.LANCZOS)
            else:
                image = masked(source, size, "square")
            image.save(path, optimize=True)
            written += 1
    os.makedirs(SITE, exist_ok=True)
    masked(source, 192, "square").save(os.path.join(SITE, "icon-192.png"), optimize=True)
    masked(source, 512, "square").save(os.path.join(SITE, "icon-512.png"), optimize=True)
    source.resize((180, 180), Image.LANCZOS).save(os.path.join(SITE, "apple-touch-icon.png"), optimize=True)
    return written


TOKEN = re.compile(r"[A-Za-z]|-?\d*\.?\d+(?:[eE][-+]?\d+)?")


def subpaths(d, dx, dy):
    """Polygons of one traced path (M/m L/l H/h V/v Z/z), made absolute, translate baked in."""
    out, current = [], []
    tokens = TOKEN.findall(d)
    command = None
    x = y = 0.0
    start = (0.0, 0.0)
    at = 0
    while at < len(tokens):
        token = tokens[at]
        if token.isalpha():
            if token not in "MmLlHhVvZz":
                raise SystemExit("unexpected path command %r from vtracer" % token)
            command = token
            at += 1
            if command in "Zz":
                if current:
                    out.append(current)
                current = []
                x, y = start
            continue
        if command in ("M", "m", "L", "l"):
            nx, ny = float(tokens[at]), float(tokens[at + 1])
            at += 2
            if command in "ml":
                nx, ny = x + nx, y + ny
            if command in "Mm":
                if current:
                    out.append(current)
                current = []
                start = (nx, ny)
                command = "L" if command == "M" else "l"   # later pairs are lines
            x, y = nx, ny
        elif command in ("H", "h"):
            value = float(tokens[at]); at += 1
            x = x + value if command == "h" else value
        elif command in ("V", "v"):
            value = float(tokens[at]); at += 1
            y = y + value if command == "v" else value
        else:
            raise SystemExit("number without a command in vtracer path")
        current.append((x + dx, y + dy))
    if current:
        out.append(current)
    return [ring for ring in out if len(ring) >= 3]


def trace(logo):
    import vtracer

    alpha = place(logo, TRACE).getchannel("A")
    binary = alpha.point(lambda v: 0 if v >= 128 else 255).convert("RGB")   # logo black
    buffer = io.BytesIO()
    binary.save(buffer, "PNG")
    if hasattr(vtracer, "convert_raw_image_to_svg"):   # vtracer 0.6 bindings
        svg = vtracer.convert_raw_image_to_svg(
            buffer.getvalue(), img_format="png", colormode="binary", mode="polygon",
            filter_speckle=8, corner_threshold=60, length_threshold=3.0, path_precision=2)
    else:                                                 # vtracer 1.x: Config + convert_bytes
        config = vtracer.Config.bw() if hasattr(vtracer.Config, "bw") else vtracer.Config()
        config.mode = "polygon"
        config.filter_speckle = 8
        config.corner_threshold = 60
        config.length_threshold = 3.0
        config.path_precision = 2
        svg = vtracer.convert_bytes(buffer.getvalue(), config, "png")
    with open("/tmp/icon_trace.svg", "w", encoding="utf-8") as handle:
        handle.write(svg)
    shapes = []
    for element in re.findall(r"<path[^>]*>", svg):
        d = re.search(r'\bd="([^"]+)"', element).group(1)
        move = re.search(r"translate\(([-\d.eE]+)[ ,]+([-\d.eE]+)\)", element)
        dx, dy = (float(move.group(1)), float(move.group(2))) if move else (0.0, 0.0)
        rings = subpaths(d, dx, dy)
        xs = [x for ring in rings for x, _ in ring]
        ys = [y for ring in rings for _, y in ring]
        if not xs or (max(xs) - min(xs) > TRACE * 0.98 and max(ys) - min(ys) > TRACE * 0.98):
            continue   # the ground, not the logo
        shapes.append(rings)
    return shapes, alpha


def number(value):
    text = ("%.2f" % value).rstrip("0").rstrip(".")
    return "0" if text in ("-0", "") else text


def path_data(rings):
    k = VIEWPORT / TRACE
    parts = []
    for ring in rings:
        points = ["%s,%s" % (number(x * k), number(y * k)) for x, y in ring]
        parts.append("M" + points[0] + " L" + " ".join(points[1:]) + "Z")
    return "".join(parts)


def grouped(shapes):
    """At most MAX_PATHS path elements: neighbours are joined when there are more."""
    data = [path_data(rings) for rings in shapes]
    while len(data) > MAX_PATHS:
        data = ["".join(data[at:at + 2]) for at in range(0, len(data), 2)]
    return data


def check(shapes, alpha):
    """How closely the traced rings, drawn even-odd, match the bitmap they came from."""
    drawn = Image.new("1", (TRACE, TRACE), 0)
    for rings in shapes:
        for ring in rings:
            one = Image.new("1", (TRACE, TRACE), 0)
            ImageDraw.Draw(one).polygon(ring, fill=1)
            drawn = ImageChops.logical_xor(drawn, one)
    truth = alpha.point(lambda v: 255 if v >= 128 else 0).convert("1")
    both = ImageChops.logical_and(drawn, truth).histogram()[255]
    either = ImageChops.logical_or(drawn, truth).histogram()[255]
    return both / max(1, either), drawn


def argb(rgb):
    return "0xFF%02X%02X%02X" % rgb


def write_artwork(ground, ink, data):
    glyph = "\n".join("    (INK, %r)," % d for d in data)
    text = '''"""What TikTok W looks like.

The icon is the user's logo (assets/icon-source.png). Its ground is the plain
colour around the logo; the logo is traced into the paths below, in a 108-unit
square (the adaptive-icon viewport), inside the middle 72 units -- the safe
zone no launcher mask cuts. Regenerate with assets/make_icon.py. The app's
accent stays the W blue.
"""

# --- generated by assets/make_icon.py ---
W_BLUE = 0xFF3D8BFF
GROUND = %(ground)s
INK = %(ink)s
WHITE = 0xFFFFFFFF
# The name the build and tests already use for the icon background colour.
MINT = GROUND

VIEWPORT = 108

BACKGROUND = [(MINT, "M0,0 h108 v108 h-108 z")]

GLYPH = [
%(glyph)s
]
# --- end of generated block ---

# for an icon that is one drawable rather than two layers
COMBINED = BACKGROUND + GLYPH

# the bitmap the legacy densities are scaled down from
MASTER_PNG = "icon_out/play/ic_launcher-512.png"
''' % {"ground": argb(ground), "ink": argb(ink), "glyph": glyph}
    with open(ARTWORK, "w", encoding="utf-8") as handle:
        handle.write(text)


def main():
    source, ground, ink, logo, box = load()
    print("source %dx%d, ground #%02X%02X%02X, ink #%02X%02X%02X, logo box %s"
          % ((source.width, source.height) + ground + ink + (box,)))
    print("pngs written:", rasters(source, ground, logo))
    shapes, alpha = trace(logo)
    score, drawn = check(shapes, alpha)
    data = grouped(shapes)
    total = sum(len(d) for d in data)
    print("traced shapes %d -> paths %d, path data %d bytes, IoU with the bitmap %.4f"
          % (len(shapes), len(data), total, score))
    if not data or total > MAX_DATA or score < 0.95:
        raise SystemExit("the trace is not good enough; artwork.py left alone")
    write_artwork(ground, ink, data)
    if "--check" in sys.argv:
        side = Image.new("RGB", (TRACE * 2, TRACE), (128, 128, 128))
        side.paste(alpha.convert("RGB"), (0, 0))
        side.paste(drawn.convert("RGB"), (TRACE, 0))
        side.save("/tmp/icon_check.png")
        print("side by side: /tmp/icon_check.png")


if __name__ == "__main__":
    main()
