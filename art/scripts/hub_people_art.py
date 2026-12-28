"""Paints the skins of the hub's people, the letter and the envelopes on the post office's counter (docs/HUB_PEOPLE.md):
python3 art/scripts/hub_people_art.py. *_off are the ones in the first hub."""
from skinkit import *


def sonnet5(n): return Skin(n).base((236, 226, 202), (70, 78, 92), cuff=11).coat((48, 104, 92), (226, 184, 90)).scarf((214, 92, 76))
def sonnet45(n): return Skin(n).base((112, 128, 168), (72, 76, 96), cuff=5).apron((240, 230, 211)).glasses((58, 44, 40))
def haiku45(n): return Skin(n).base((240, 190, 84), (92, 112, 88), shoes=(214, 92, 76), cuff=3).hat((214, 92, 76), (250, 226, 150), 2)
def postmaster(n): return Skin(n).base((226, 232, 240), (44, 58, 92), cuff=11).coat((58, 78, 128), (226, 184, 90)).hat((58, 78, 128), (226, 184, 90), 3)
def mailman(n): return Skin(n).base((240, 230, 211), (72, 66, 62), shoes=(217, 119, 87), cuff=5).belt(BROWN, (226, 184, 90)).coat((64, 58, 56), (217, 119, 87))
def greeter(n): return Skin(n).base((236, 236, 230), (64, 88, 116), cuff=7).scarf((217, 119, 87)).hat((236, 236, 230), (64, 88, 116), 2)
def scorekeeper(n): return Skin(n).base((206, 176, 120), (84, 72, 60), cuff=5).belt(BROWN, (220, 220, 226)).hat((120, 150, 96), (84, 104, 66), 2)

def rancher(n): return Skin(n).base((186, 72, 58), (72, 92, 132), shoes=(96, 66, 44), cuff=9).apron((72, 92, 132)).hat((224, 190, 114), (184, 150, 79), 3)
def tinkerer(n): return Skin(n).base((228, 214, 184), (76, 88, 110), cuff=4).apron((120, 82, 54)).belt(BROWN, (212, 164, 82)).glasses((212, 164, 82))
def curator(n): return Skin(n).base((236, 230, 218), (72, 62, 78), cuff=11).coat((104, 72, 96), (214, 180, 120)).glasses((58, 44, 40))
def storekeeper(n): return Skin(n).base((196, 206, 178), (92, 74, 58), cuff=4).apron((72, 104, 88)).belt(BROWN, (212, 164, 82))
def lighthouse_keeper(n): return Skin(n).base((236, 232, 222), (44, 54, 76), cuff=11).coat((232, 186, 64), (196, 148, 44)).hat((44, 54, 76), (232, 186, 64), 2)


for make in (sonnet5, sonnet45, haiku45, postmaster, mailman, greeter, scorekeeper, tinkerer, curator, storekeeper, lighthouse_keeper, rancher):
    make(make.__name__).save()
    make(make.__name__ + "_off").off().save()


def mythos():
    """Bald on top, white hair round it, a robe down to the ground. His beard is a model of its own (world/hub/people/client/Beard)."""
    white, robe, trim = (236, 234, 228), (74, 70, 104), (212, 176, 96)
    k = Skin("mythos").base(robe, robe, shoes=(120, 92, 64), cuff=11).belt((196, 180, 140), (196, 180, 140))
    for f in ("right", "left", "back"):
        for y in range(2 if f == "back" else 3, 8):
            for x in range(8):
                if f == "back" or (x < 5 if f == "right" else x > 2):
                    k.px(HAT, f, x, y, white, 9)
    for f in SIDES:
        for x in range(COAT[f][2]):
            k.px(COAT, f, x, 0, trim), k.px(COAT, f, x, 11, trim)
    for leg in (RLEG, LLEG):
        for f in SIDES:
            for x in range(4):
                k.px(leg, f, x, 8, trim)
    k.save()
    # Strands: columns of a shade each, darker towards the ends.
    beard, rng = Image.new("RGBA", (32, 32)), random.Random(7)
    shade = [rng.randint(-20, 4) for _ in range(32)]
    for y in range(32):
        for x in range(32):
            n = shade[x] + rng.randint(-4, 4) - (6 if y % 8 > 5 else 0)
            beard.putpixel((x, y), tuple(max(0, min(255, c + n)) for c in white) + (255,))
    beard.save(os.path.join(OUT, "claude", "mythos_beard.png"))


def cloth():
    """What the hats are made of (world/hub/people/client/Hats): nearly white, as each box brings its color."""
    im, rng = Image.new("RGBA", (64, 32)), random.Random(11)
    for y in range(32):
        for x in range(64):
            v = 238 + rng.randint(-14, 14) - (10 if (x + y) % 4 == 0 else 0)
            im.putpixel((x, y), (v, v, v, 255))
    im.save(os.path.join(OUT, "claude", "hat_cloth.png"))


mythos()
cloth()

# The Old Town and the small finds: the renovation missed them, so there is one of each.
Skin("claude_2").base((168, 176, 184), (96, 104, 116), cuff=11).belt(BROWN, (200, 200, 206)).save()
Skin("opus_3").base((96, 72, 128), (58, 48, 78), cuff=11).coat((74, 54, 104), (214, 180, 120)).scarf((214, 180, 120)).save()
Skin("sonnet_35").base((132, 134, 138), (84, 86, 92), cuff=11).belt((70, 50, 36), (226, 184, 90)).hat((226, 184, 70), (190, 148, 48), 2).scarf((150, 44, 52)).save()
Skin("sonnet_37").base((206, 110, 60), (72, 88, 120), cuff=5).apron((132, 96, 62)).hat((244, 200, 60), (210, 160, 40), 2).save()
Skin("haiku").base((232, 224, 208), (112, 132, 104), cuff=7).scarf((112, 132, 104)).save()
Skin("opus_4").base((92, 116, 150), (70, 62, 56), cuff=7).coat((64, 82, 112), (226, 214, 190)).glasses((226, 184, 90)).save()
# He promised a blazer and a red tie.
Skin("claudius").base((240, 240, 236), (52, 56, 72), sleeves=(36, 48, 84), cuff=11).coat((36, 48, 84), (36, 48, 84)).scarf((196, 48, 44)).save()
Skin("bridge").base((192, 62, 44), (192, 62, 44), shoes=(120, 40, 30), cuff=11).belt((120, 40, 30), (226, 184, 90)).save()
Skin("lost").base((150, 132, 104), (98, 86, 72), cuff=5).belt(BROWN, (240, 230, 211)).hat((120, 124, 130), (250, 226, 120), 2).save()

PAPER, EDGE, FOLD, SEAL = (250, 247, 238), (190, 176, 152), (218, 206, 184), (217, 119, 87)
TEXTURES = os.path.join(OUT, "..")


def envelope(im, x0, y0, w, h):
    for y in range(h):
        for x in range(w):
            rim = x in (0, w - 1) or y in (0, h - 1)
            flap = abs((x + 0.5) - w / 2) * h * 0.55 / (w / 2)
            fold = abs(y + 0.5 - (h * 0.6 - flap)) < 0.6
            im.putpixel((x0 + x, y0 + y), (EDGE if rim else FOLD if fold else PAPER) + (255,))
    cx, cy = x0 + w // 2 - 1, y0 + int(h * 0.6) - 1
    for x, y in ((0, 0), (1, 0), (0, 1), (1, 1)):
        im.putpixel((cx + x, cy + y), SEAL + (255,))


letter = Image.new("RGBA", (16, 16))
envelope(letter, 1, 3, 14, 10)
letter.save(os.path.join(TEXTURES, "item/letter.png"))
# Top of the stack on the left half's rows 0 to 7, the paper edges of the pile under it.
stack = Image.new("RGBA", (16, 16), PAPER + (255,))
envelope(stack, 0, 0, 12, 8)
for y in range(8, 16):
    for x in range(16):
        stack.putpixel((x, y), (PAPER if y % 2 else EDGE) + (255,))
stack.save(os.path.join(TEXTURES, "block/envelopes.png"))
