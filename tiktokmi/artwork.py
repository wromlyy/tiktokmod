"""What TikTok W looks like.

The W blue is `#3D8BFF`; the glyph is a white W. It is drawn in a 108-unit
square, the same viewport an adaptive icon uses, and all of it sits inside the
middle 72 units -- the safe zone, the part no launcher mask can cut off.
TikTok W's mint note belongs to its author (ADDITIONAL-TERMS section 3), so it
is not used. `assets/make_w_icon.py` draws the PNGs in icon_out/ from W_POINTS.
"""

W_BLUE = 0xFF3D8BFF
# The name the build and tests already use for the icon background colour.
MINT = W_BLUE
INK = 0xFF0B1F3A
WHITE = 0xFFFFFFFF

VIEWPORT = 108

BACKGROUND = [(MINT, "M0,0 h108 v108 h-108 z")]

# The W: two outer strokes and a raised middle, stroke about 9 units.
W_POINTS = [
    (28, 34), (37, 34), (43, 58), (50, 38), (58, 38), (65, 58), (71, 34),
    (80, 34), (70, 74), (61, 74), (54, 52), (47, 74), (38, 74),
]

_NOTE = "M" + " L".join("%d,%d" % point for point in W_POINTS) + " Z"

GLYPH = [(WHITE, _NOTE)]

# for an icon that is one drawable rather than two layers
COMBINED = BACKGROUND + GLYPH

# the bitmap the legacy densities are scaled down from
MASTER_PNG = "icon_out/play/ic_launcher-512.png"
