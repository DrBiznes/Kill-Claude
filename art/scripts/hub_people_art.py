"""Paints the skins of the hub's people, the letter and the envelopes on the post office's counter (docs/HUB_PEOPLE.md):
python3 art/scripts/hub_people_art.py. *_off are the ones in the first hub."""
from skinkit import *


def fable(n): return Skin(n).base((236, 226, 202), (70, 78, 92), cuff=11).coat((48, 104, 92), (226, 184, 90)).scarf((214, 92, 76))
def sonnet45(n): return Skin(n).base((112, 128, 168), (72, 76, 96), cuff=5).apron((240, 230, 211)).glasses((58, 44, 40))
def haiku45(n): return Skin(n).base((240, 190, 84), (92, 112, 88), shoes=(214, 92, 76), cuff=3).hat((214, 92, 76), (250, 226, 150), 2)
def postmaster(n): return Skin(n).base((226, 232, 240), (44, 58, 92), cuff=11).coat((58, 78, 128), (226, 184, 90)).hat((58, 78, 128), (226, 184, 90), 3)
def greeter(n): return Skin(n).base((236, 236, 230), (64, 88, 116), cuff=7).scarf((217, 119, 87)).hat((236, 236, 230), (64, 88, 116), 2)
def scorekeeper(n): return Skin(n).base((206, 176, 120), (84, 72, 60), cuff=5).belt(BROWN, (220, 220, 226)).hat((120, 150, 96), (84, 104, 66), 2)


for make in (fable, sonnet45, haiku45, postmaster, greeter, scorekeeper):
    make(make.__name__).save()
    make(make.__name__ + "_off").off().save()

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
