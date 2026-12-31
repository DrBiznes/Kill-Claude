"""Paints the hub's player skins (docs/HUB.md): python3 art/scripts/claude_skins.py
*_off are the renovated ones."""
from skinkit import *


def gardener(n): return Skin(n).base((122, 148, 96), (86, 94, 120), cuff=5).apron((88, 112, 70)).hat((222, 190, 118), (166, 84, 60), 2)
def baker(n): return Skin(n).base(CREAM, (120, 100, 88), cuff=6).apron((250, 248, 244)).hat((252, 250, 246), (226, 222, 214), 4)


gardener("gardener").save(), baker("baker").save()
gardener("gardener_off").off().save(), baker("baker_off").off().save()
Skin("host").base(CREAM, (74, 66, 82)).coat((176, 88, 62), (236, 200, 150)).scarf((246, 214, 150)).save()
# His face when it isn't his, for a moment (docs/FOLLOWER.md).
Skin("host_off").base(CREAM, (74, 66, 82)).coat((176, 88, 62), (236, 200, 150)).scarf((246, 214, 150)).off().save()
def stonekeeper(n):
    """The hood he found: moss on grey, down to the brow and round the cheeks."""
    hood, moss = (96, 104, 84), (110, 128, 72)
    s = Skin(n).base((112, 108, 98), (78, 74, 68), cuff=8).coat(hood, moss).scarf(moss).belt((92, 80, 60), (170, 160, 130))
    s.fill(HAT, hood, 0, 8, ("right", "left", "back", "top"))
    for x in range(8):
        for y in (0, 1):
            s.px(HAT, "front", x, y, hood if y == 0 else moss)
    for x in (0, 7):
        for y in range(2, 8):
            s.px(HAT, "front", x, y, hood)
    return s


stonekeeper("stonekeeper").save(), stonekeeper("stonekeeper_off").off().save()
Skin("librarian").base((226, 214, 190), (94, 72, 62)).coat((112, 84, 66), (84, 60, 48)).glasses((58, 44, 40)).save()
Skin("fisher").base((236, 226, 202), (64, 88, 116), cuff=4).apron((226, 184, 70)).hat((226, 184, 70), (190, 148, 48), 3).save()
Skin("stargazer").base((58, 60, 104), (44, 44, 72)).scarf((240, 214, 130)).hat((58, 60, 104), (240, 214, 130), 3).save()
Skin("archivist").base((198, 168, 122), (104, 80, 60)).belt(BROWN, (226, 184, 70)).hat((240, 196, 60), None, 3).save()
Skin("blade").base((72, 74, 86), (52, 48, 56)).belt(BROWN, (220, 220, 226)).scarf((190, 62, 54)).save()
Skin("revolver").base((224, 206, 176), (86, 66, 54)).coat((134, 90, 58), (100, 64, 42)).belt((60, 42, 34), (230, 190, 80)).hat((104, 70, 48), (56, 38, 30), 3).save()
Skin("wand").base((106, 78, 146), (74, 56, 108)).belt((226, 184, 90), (250, 226, 150)).hat((106, 78, 146), (226, 184, 90), 4).save()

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
