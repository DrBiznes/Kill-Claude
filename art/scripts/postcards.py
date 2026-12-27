"""The postcards at the ranch (docs/SUBAGENTS.md §5): pictures of the levels, made small, with few colours and a white edge.

First: ./gradlew levelViews -Plevel=terraces -Pviews=hero,tower,harbour,observatory
       ./gradlew levelViews -Plevel=sandbox -Pviews=hero,boat,hourglass,bucket
A new postcard is one line here, one in subagent/Postcard and its title in the language file.
"""
import os

from PIL import Image, ImageEnhance

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
VIEWS = os.path.join(ROOT, "build/room-review/views")
OUT = os.path.join(ROOT, "src/main/resources/assets/killclaude/textures/gui/postcard")
CARDS = {
    "terraces_view": "terraces/hero", "terraces_tower": "terraces/tower", "terraces_harbour": "terraces/harbour", "terraces_observatory": "terraces/observatory",
    "sandbox_view": "sandbox/hero", "sandbox_boat": "sandbox/boat", "sandbox_hourglass": "sandbox/hourglass", "sandbox_bucket": "sandbox/bucket",
}
SIZE, EDGE = (136, 80), 4

os.makedirs(OUT, exist_ok=True)
for name, view in CARDS.items():
    wide, high = SIZE[0] - 2 * EDGE, SIZE[1] - 2 * EDGE
    picture = Image.open(os.path.join(VIEWS, view + ".png")).convert("RGB").resize((wide, high), Image.LANCZOS)
    picture = ImageEnhance.Color(ImageEnhance.Contrast(picture).enhance(1.08)).enhance(1.25).quantize(40, dither=Image.Dither.NONE).convert("RGB")
    card = Image.new("RGB", SIZE, (246, 240, 226))
    card.paste(picture, (EDGE, EDGE))
    card.save(os.path.join(OUT, name + ".png"))
