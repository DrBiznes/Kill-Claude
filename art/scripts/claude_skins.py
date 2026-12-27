"""Paints the hub's player skins (docs/HUB.md): python3 art/scripts/claude_skins.py
One body in Claude's terracotta, then clothes per person. *_off are the renovated ones."""
import os, random
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "../../src/main/resources/assets/killclaude/textures/entity/claude")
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

    def save(self):
        os.makedirs(OUT, exist_ok=True)
        self.im.save(os.path.join(OUT, self.name + ".png"))


def gardener(n): return Skin(n).base((122, 148, 96), (86, 94, 120), cuff=5).apron((88, 112, 70)).hat((222, 190, 118), (166, 84, 60), 2)
def baker(n): return Skin(n).base(CREAM, (120, 100, 88), cuff=6).apron((250, 248, 244)).hat((252, 250, 246), (226, 222, 214), 4)


gardener("gardener").save(), baker("baker").save()
gardener("gardener_off").off().save(), baker("baker_off").off().save()
Skin("host").base(CREAM, (74, 66, 82)).coat((176, 88, 62), (236, 200, 150)).scarf((246, 214, 150)).save()
Skin("librarian").base((226, 214, 190), (94, 72, 62)).coat((112, 84, 66), (84, 60, 48)).glasses((58, 44, 40)).save()
Skin("fisher").base((236, 226, 202), (64, 88, 116), cuff=4).apron((226, 184, 70)).hat((226, 184, 70), (190, 148, 48), 3).save()
Skin("stargazer").base((58, 60, 104), (44, 44, 72)).scarf((240, 214, 130)).hat((58, 60, 104), (240, 214, 130), 3).save()
Skin("archivist").base((198, 168, 122), (104, 80, 60)).belt(BROWN, (226, 184, 70)).hat((240, 196, 60), None, 3).save()
Skin("blade").base((72, 74, 86), (52, 48, 56)).belt(BROWN, (220, 220, 226)).scarf((190, 62, 54)).save()
Skin("revolver").base((224, 206, 176), (86, 66, 54)).coat((134, 90, 58), (100, 64, 42)).belt((60, 42, 34), (230, 190, 80)).hat((104, 70, 48), (56, 38, 30), 3).save()
Skin("wand").base((106, 78, 146), (74, 56, 108)).belt((226, 184, 90), (250, 226, 150)).hat((106, 78, 146), (226, 184, 90), 4).save()
Skin("chakram").base((66, 134, 128), (52, 72, 78), cuff=3).belt((190, 106, 80), (240, 200, 160)).hat((190, 106, 80), None, 2).save()

d = Skin("dummy")
for part in (HEAD, BODY, RARM, LARM, RLEG, LLEG):
    d.fill(part, (206, 172, 82))
    for f in SIDES:
        for y in range(1, part[f][3], 4):
            for x in range(part[f][2]):
                d.px(part, f, x, y, (150, 108, 58))
for y in range(2, 10):
    for x in range(8):
        r = max(abs(x - 3.5), abs(y - 5.5))
        d.px(BODY, "front", x, y, (200, 60, 50) if r < 1 or 2 < r < 3 else (238, 230, 214))
for x, y in ((1, 3), (2, 4), (2, 2), (1, 2), (2, 3), (5, 3), (6, 4), (6, 2), (5, 2), (6, 3)):
    d.px(HEAD, "front", x, y, INK, 0)
d.save()
