"""A player skin, drawn by code: vanilla's layout, one body in Claude's terracotta, and clothes to put on it.
Used by claude_skins.py (the hub) and shopkeeper_skins.py (the layers)."""
import os, random
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "../../src/main/resources/assets/killclaude/textures/entity")
SKIN, DARK, INK = (217, 119, 87), (189, 96, 67), (43, 33, 30)
CREAM, BROWN = (240, 230, 211), (92, 64, 51)


def box(u, v, w, h, d):
    """Vanilla's box unwrap: face -> x, y, width, height."""
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


HEAD, HAT = box(0, 0, 8, 8, 8), box(32, 0, 8, 8, 8)
BODY, COAT = box(16, 16, 8, 12, 4), box(16, 32, 8, 12, 4)
RARM, RSLEEVE, LARM, LSLEEVE = box(40, 16, 4, 12, 4), box(40, 32, 4, 12, 4), box(32, 48, 4, 12, 4), box(48, 48, 4, 12, 4)
RLEG, LLEG = box(0, 16, 4, 12, 4), box(16, 48, 4, 12, 4)
SIDES = ("right", "front", "left", "back")


class Skin:
    def __init__(self, name):
        self.name, self.im, self.rng = name, Image.new("RGBA", (64, 64)), random.Random(name.replace("_off", ""))

    def px(self, part, face, x, y, c, noise=5):
        fx, fy, w, h = part[face]
        if 0 <= x < w and 0 <= y < h:
            n = self.rng.randint(-noise, noise)
            self.im.putpixel((fx + x, fy + y), tuple(max(0, min(255, k + n)) for k in c) + (255,))

    def fill(self, part, c, y0=0, y1=99, faces=SIDES + ("top", "bottom")):
        for f in faces:
            _, _, w, h = part[f]
            if f == "top" and y0 > 0 or f == "bottom" and y1 < 12 and part is not HEAD:
                continue
            flat = f in ("top", "bottom")
            for y in range(0 if flat else y0, h if flat else min(h, y1)):
                for x in range(w):
                    k = 1 if flat else 1.05 - 0.12 * y / h
                    self.px(part, f, x, y, tuple(int(v * k) for v in c))

    def base(self, shirt, trousers, shoes=BROWN, sleeves=None, cuff=9):
        self.fill(HEAD, SKIN)
        for x in range(8):
            self.px(HEAD, "bottom", x, 7, DARK)
        for x in (2, 5):
            for y in (3, 4):
                self.px(HEAD, "front", x, y, INK, 0)
        for x in (3, 4):
            self.px(HEAD, "front", x, 6, INK, 0)
        self.fill(BODY, shirt)
        for arm in (RARM, LARM):
            self.fill(arm, SKIN)
            self.fill(arm, sleeves or shirt, 0, cuff)
        for leg in (RLEG, LLEG):
            self.fill(leg, trousers)
            self.fill(leg, shoes, 9, 12)
        return self

    def apron(self, c):
        for y in range(3, 12):
            for x in range(1, 7):
                self.px(COAT, "front", x, y, c)
        for y in range(0, 3):
            self.px(COAT, "front", 1, y, c), self.px(COAT, "front", 6, y, c)
        for x in range(8):
            self.px(COAT, "back", x, 6, c)
        return self

    def coat(self, c, trim):
        for f in ("right", "left", "back"):
            w = COAT[f][2]
            for y in range(12):
                for x in range(w):
                    self.px(COAT, f, x, y, trim if y == 11 else c)
        for y in range(12):
            for x in (0, 1, 6, 7):
                self.px(COAT, "front", x, y, trim if x in (1, 6) or y == 11 else c)
        return self

    def belt(self, c, buckle):
        for f in SIDES:
            for x in range(BODY[f][2]):
                self.px(BODY, f, x, 10, c)
        self.px(BODY, "front", 3, 10, buckle), self.px(BODY, "front", 4, 10, buckle)
        return self

    def hat(self, c, band=None, rows=3):
        self.fill(HAT, c, 0, rows, SIDES + ("top",))
        for f in SIDES if band else ():
            for x in range(8):
                self.px(HAT, f, x, rows - 1, band)
        return self

    def scarf(self, c):
        for f in SIDES:
            for x in range(COAT[f][2]):
                self.px(COAT, f, x, 0, c), self.px(COAT, f, x, 1, c)
        for y in range(2, 6):
            self.px(COAT, "front", 5, y, c)
        return self

    def glasses(self, c):
        for x in (1, 2, 3, 4, 5, 6):
            self.px(HAT, "front", x, 5 if x not in (3, 4) else 3, c, 0)
        for x in (1, 6):
            for y in (3, 4):
                self.px(HAT, "front", x, y, c, 0)
        return self

    def off(self):
        """Renovated: one eye has slid, the smile kept going, and one sleeve was never coloured in."""
        fx, fy, _, _ = HEAD["front"]
        for y in range(2, 8):
            for x in range(1, 8):
                self.px(HEAD, "front", x, y, SKIN)
        for x, y in ((2, 3), (2, 4), (5, 2), (5, 3), (6, 5), (3, 6), (4, 6), (5, 6)):
            self.px(HEAD, "front", x, y, INK, 0)
        self.fill(LARM, (128, 130, 132), 0, 12)
        for x in range(4, 8):
            for y in range(6, 12):
                self.px(BODY, "back", x, y, (128, 130, 132))
        return self

    def eyes(self):
        """Eyes that blink and look, for the Just Expressions pack (docs/MOTION.md §4a). It draws an eye over the face from pixels in a
        corner of the skin that is never shown: a socket, a pupil, a lid. Only a whole eye in its usual place gets one, so an eye that
        has slid stays as it is. The face under it loses its ink, or it would show when the lid comes down."""
        fx, fy, _, _ = HEAD["front"]
        # Face column, the column beside it for the colour of the skin there, then the columns of socket and pupil up in the corner.
        for x, beside, socket, pupil in ((2, 1, 28, 29), (5, 6, 31, 30)):
            if any(self.im.getpixel((fx + x, fy + y))[:3] != INK for y in (3, 4)):
                continue
            for y in (3, 4):
                skin = self.im.getpixel((fx + beside, fy + y))
                self.im.putpixel((fx + x, fy + y), skin)
                self.im.putpixel((socket, y + 3), skin), self.im.putpixel((pupil, y + 3), INK + (255,))
            for u in (socket, pupil):
                self.im.putpixel((u, 5), tuple(k * 23 // 25 for k in skin[:3]) + (255,))
        return self

    def save(self, folder="claude"):
        if self.name != "dummy":  # crosses for eyes, which stay still
            self.eyes()
        os.makedirs(os.path.join(OUT, folder), exist_ok=True)
        self.im.save(os.path.join(OUT, folder, self.name + ".png"))
