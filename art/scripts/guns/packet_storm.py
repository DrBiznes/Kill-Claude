"""Writes Packet Storm: a blunderbuss that ends in a mail slot, the envelopes it fires and the parcel of its express delivery (docs/m1b/gun_rework.md §6).

Run from anywhere: python3 art/scripts/guns/packet_storm.py   (needs Pillow)
"""
import math

from PIL import Image, ImageDraw

from gun_kit import LEFT, animations, cloth, drawn, fire, glow, keys, metal, paper, plastic, rubber, save, save_shot, save_sprite, sockets, wood

BLUE, BLUE_DARK, BRASS, BRASS_DARK, STEEL = metal((48, 84, 164)), metal((30, 52, 108)), metal((222, 172, 68)), metal((150, 110, 44)), metal((150, 156, 170))
WOOD, RED, BLACK, PAPER, KRAFT, ZAP = wood((124, 74, 40)), plastic((216, 52, 44)), rubber((34, 30, 38)), paper((244, 236, 214)), cloth((190, 142, 88)), glow((250, 236, 90))
INK = {"k": (20, 16, 26), "w": (236, 232, 214), "y": (250, 220, 80), "r": (196, 48, 40), "b": (50, 80, 160), "d": (172, 156, 126), "h": (196, 214, 250), "t": (120, 84, 46)}

# The side of the box: an eagle of a horn, and the white band a postbox has.
SIDE = drawn(BLUE, INK, fine=True,
             east=("..............", "..hhhhhhhhhh..", "..............", "...yyy.....y..", "..y...y...yy..", "..y...yyyyyy..", "...yyy.....y..", "..............", "wwwwwwwwwwwwww", ".............."),
             west=("..............", "..hhhhhhhhhh..", "..............", "..y.....yyy...", "..yy...y...y..", "..yyyyyy...y..", "..y.....yyy...", "..............", "wwwwwwwwwwwwww", ".............."))


def envelope(name, origin, turn):
    face = drawn(PAPER, INK, fine=True, up=("kkkkkk", "dkkkkd", "..dd..", "....r.", "......", "......"), south=("......", "......"))
    return (name, origin, [3, 1, 3], face, -0.12, [turn[0], turn[1], turn[2]])


BLUNDER = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("box", [-2, 1, -7], [4, 5, 7], SIDE, 0.1),
        # The round top of a postbox, in two steps.
        ("roof", [-2, 6, -7], [4, 1, 7], BLUE, -0.2), ("ridge", [-1, 7, -7], [2, 1, 7], BLUE_DARK, -0.35),
        ("hoop_front", [-3, 1, -7], [6, 5, 1], BRASS, -0.15), ("hoop_back", [-3, 1, -1], [6, 5, 1], BRASS, -0.15),
        ("neck", [-2, 2, -10], [4, 3, 3], BRASS_DARK, 0),
        ("flare", [-3, 1, -12], [6, 5, 2], BRASS, -0.2),
        # The mouth: a letter slot with a heavy frame.
        ("frame_up", [-4, 5, -14], [8, 1, 2], BRASS, -0.05), ("frame_down", [-4, 1, -14], [8, 1, 2], BRASS, -0.05),
        ("frame_left", [-4, 2, -14], [1, 3, 2], BRASS_DARK, -0.05), ("frame_right", [3, 2, -14], [1, 3, 2], BRASS_DARK, -0.05),
        ("slot", [-3, 2, -13], [6, 3, 1], drawn(BLACK, INK, fine=True, north=("............", ".kkkkkkkkkk.", ".kwwwwwwwwk.", ".kdwwwwwwdk.", ".kkkkkkkkkk.", "............")), 0),
        ("lamp", [-1, 6, -14], [2, 1, 1], ZAP, -0.25),
        ("wrist", [-1, 1, 0], [2, 3, 3], WOOD, 0.1), ("stock", [-1, 0, 3], [2, 4, 4], WOOD, 0.02), ("stock_end", [-1, -1, 7], [2, 6, 2], WOOD, 0.05), ("plate", [-1, -1, 9], [2, 6, 1], BRASS, -0.1),
        ("forewood", [-2, 0, -9], [4, 1, 9], WOOD, -0.05),
        ("trigger", [-1, -2, -3], [1, 2, 1], BRASS, -0.25), ("guard", [-1, -3, -5], [1, 1, 4], BRASS_DARK, -0.3), ("guard_front", [-1, -2, -5], [1, 2, 1], BRASS_DARK, -0.3),
        ("flag_pin", [2, 2, -2], [1, 2, 2], STEEL, -0.15),
    ]),
    # The flag says there is post. It kicks with every shot.
    "flag": ("gun", [3, 3, -1], None, [("pole", [3, 3, -2], [1, 6, 1], STEEL, -0.2), ("cloth", [3, 7, -5], [1, 2, 3], RED, -0.15)]),
    # Stamps along the roof: one more for every blast, and the fourth goes express.
    **{f"charge_{i + 1}": ("gun", [0, 7, -2], None, [(f"stamp_{i + 1}", [-1, 7.3, -2 - i * 1.6], [2, 1, 1], ZAP, -0.15)]) for i in range(4)},
    "grip": ("gun", [0, 2, 0], [18, 0, 0], [("handle", [-1, -4, -1], [2, 5, 3], WOOD, -0.02), ("handle_end", [-1, -5, -1], [2, 1, 3], BRASS, 0.05)]),
    # Post stuffed in on the left, ready to go.
    "magazine": ("gun", [-3, 4, -4], None, [envelope("post_a", [-5, 3, -5], [0, 0, 62]), envelope("post_b", [-5, 4, -4], [8, 14, 48]), envelope("post_c", [-5, 2, -6], [-6, -12, 74]),
                                            ("satchel", [-4, 1, -6], [2, 2, 5], cloth((150, 98, 56)), -0.05), ("buckle", [-5, 1, -4], [1, 1, 1], BRASS, -0.2)]),
}

LETTER = drawn(PAPER, INK, fine=True, up=("kkkkkkkkkkkk", "kdwwwwwwwwdk", "kwdwwwwwwdwk", "kwwdwwwwdwwk", "kwwwdrrdwwwk", "kwwwwrrwwwwk", "kwwwwwwwwwwk", "kkkkkkkkkkkk"),
               down=("kkkkkkkkkkkk", "kwwwwwwwwrbk", "kwwwwwwwwbrk", "kwwwwwwwwwwk", "kwwttttwwwwk", "kwwtttwwwwwk", "kwwwwwwwwwwk", "kkkkkkkkkkkk"))
SHOT = {"letter": ("root", [0, 0, 0], None, [("paper", [-3, -0.5, -2], [6, 1, 4], LETTER, -0.05)])}
TIED = drawn(KRAFT, INK, fine=True, **{f: ("....rr....", "....rr....", "....rr....", "....rr....", "rrrrrrrrrr", "rrrrrrrrrr", "....rr....", "....rr....", "....rr....", "....rr....") for f in ("up", "down", "east", "west", "north", "south")})
PARCEL = {"parcel": ("root", [0, 0, 0], None, [("box", [-2.5, -2.5, -2.5], [5, 5, 5], TIED, 0), ("spark_a", [2.5, 0, -0.5], [2, 1, 1], ZAP, -0.2), ("spark_b", [-4.5, 0, -0.5], [2, 1, 1], ZAP, -0.2),
                                                ("spark_c", [-0.5, 2.5, -0.5], [1, 2, 1], ZAP, -0.2)])}


def bolt(pen, a, b, rng_seed, colour, width=1):
    mid = [(a[0] + b[0]) / 2 + (-1) ** rng_seed * 2.5, (a[1] + b[1]) / 2 - (-1) ** rng_seed * 2]
    pen.line([a, tuple(mid), b], fill=colour, width=width)


def zap():
    """A letter that arrives: a yellow star of lightning and scraps of paper."""
    frames = []
    for f in range(4):
        img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
        pen = ImageDraw.Draw(img)
        r = 7 + f * 3
        for i in range(5):
            a = i * 2 * math.pi / 5 + f * 0.7
            if f < 3:
                bolt(pen, (16, 16), (16 + math.cos(a) * r, 16 + math.sin(a) * r), i + f, (250, 232, 80, 255), 2 if f < 2 else 1)
        if f < 2:
            pen.ellipse([13, 13, 19, 19], fill=(255, 255, 235, 255))
        for i in range(6):
            a, far = i + 0.5, 4 + f * 3
            x, y = 16 + math.cos(a) * far, 16 + math.sin(a) * far + f * f * 0.5
            pen.polygon([(x - 2, y - 1), (x + 1, y - 2), (x + 2, y + 1), (x - 1, y + 2)], fill=(244, 236, 214, 255 - f * 40), outline=(150, 136, 110, 255 - f * 40))
        frames.append(img)
    return frames


def scrap():
    img = Image.new("RGBA", (10, 10), (0, 0, 0, 0))
    pen = ImageDraw.Draw(img)
    pen.rectangle([0, 2, 9, 8], fill=(244, 236, 214, 255), outline=(110, 98, 86, 255))
    pen.line([0, 2, 5, 5, 9, 2], fill=(110, 98, 86, 255))
    pen.point((7, 7), fill=(196, 48, 40, 255))
    return [img]


def fired(arms):
    return fire(arms, 0.45, 16, 3.5, flag={"rotation": keys({0: [0, 0, 0], 0.08: [55, 0, 0], 0.25: [-12, 0, 0], 0.45: [0, 0, 0]})})


if __name__ == "__main__":
    save("packet_storm", BLUNDER, sockets(3.5, -14.5, 8), animations(LEFT, fired, 1.5, [-6, -6, 4]), detail=2)
    save_shot("packet_storm", "letter", SHOT, detail=2)
    save_shot("packet_storm", "parcel", PARCEL, detail=2)
    save_sprite("packet_storm", "zap", zap())
    save_sprite("packet_storm", "scrap", scrap())
