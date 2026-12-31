#!/usr/bin/env python3
"""Makes Claude's voice font (assets/killclaude/font/voice.json and voice.png) from ncenR10.pcf.gz beside this file:
New Century Schoolbook, 10 pixel, from X.Org's font-adobe-75dpi. Needs Pillow. Run it from anywhere."""
import gzip, json, struct
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
OUT = HERE.parents[1] / "src/main/resources/assets/killclaude"
SPACE = 4  # as wide as Minecraft's own


def load(path):
    """code point -> (ink width, ascent, descent, rows of 0/1), read from an X11 PCF file."""
    b = gzip.open(path).read()
    tables = {}
    for i in range(struct.unpack_from("<i", b, 4)[0]):
        kind, _, _, offset = struct.unpack_from("<4i", b, 8 + 16 * i)
        tables[kind] = offset

    def head(kind):
        o = tables[kind]
        f = struct.unpack_from("<I", b, o)[0]
        return o + 4, f, ">" if f & 4 else "<"

    o, f, e = head(4)  # metrics: left, right, advance, ascent, descent
    if f & 0x100:
        n = struct.unpack_from(e + "H", b, o)[0]
        metrics = [tuple(v - 128 for v in b[o + 2 + 5 * i:o + 7 + 5 * i]) for i in range(n)]
    else:
        n = struct.unpack_from(e + "i", b, o)[0]
        metrics = [struct.unpack_from(e + "5h", b, o + 4 + 12 * i) for i in range(n)]
    o, f, e = head(8)  # bitmaps
    n = struct.unpack_from(e + "i", b, o)[0]
    offsets = struct.unpack_from(e + "%di" % n, b, o + 4)
    data = o + 4 + 4 * n + 16
    pad, unit, msbit, msbyte = 1 << (f & 3), 1 << ((f >> 4) & 3), bool(f & 8), bool(f & 4)
    glyphs = []
    for (left, right, _, ascent, descent), at in zip(metrics, offsets):
        wide = right - left
        stride = ((wide + 7) // 8 + pad - 1) // pad * pad
        rows = []
        for y in range(ascent + descent):
            raw = bytearray(b[data + at + y * stride:data + at + (y + 1) * stride])
            if msbit != msbyte and unit > 1:
                for i in range(0, len(raw), unit):
                    raw[i:i + unit] = raw[i:i + unit][::-1]
            rows.append([(raw[x // 8] >> (7 - x % 8 if msbit else x % 8)) & 1 for x in range(wide)])
        glyphs.append((wide, ascent, descent, rows))
    o, f, e = head(32)  # encodings
    low2, high2, low1, high1, _ = struct.unpack_from(e + "5h", b, o)
    index = struct.unpack_from(e + "%dH" % ((high2 - low2 + 1) * (high1 - low1 + 1)), b, o + 10)
    out = {}
    for k, g in enumerate(index):
        if g != 0xFFFF:
            high, low = divmod(k, high2 - low2 + 1)
            out[(high + low1) * 256 + low + low2] = glyphs[g]
    return out


def main():
    inked = {}
    for code, (wide, ascent, descent, rows) in sorted(load(HERE / "ncenR10.pcf.gz").items()):
        columns = [x for x in range(wide) if any(row[x] for row in rows)]
        if code > 32 and columns:
            # Cut to the ink, so the game leaves one empty column after every letter, as with its own font.
            inked[code] = (ascent, [row[columns[0]:columns[-1] + 1] for row in rows])
    up = max(a for a, _ in inked.values())
    high = up + max(len(rows) - a for a, rows in inked.values())
    cell = max(len(rows[0]) for _, rows in inked.values())
    codes, per_row = list(inked), 32
    lines = [codes[i:i + per_row] for i in range(0, len(codes), per_row)]
    sheet = Image.new("RGBA", (cell * per_row, high * len(lines)), (0, 0, 0, 0))
    for j, line in enumerate(lines):
        for i, code in enumerate(line):
            ascent, rows = inked[code]
            for y, row in enumerate(rows):
                for x, on in enumerate(row):
                    if on:
                        sheet.putpixel((i * cell + x, j * high + up - ascent + y), (255, 255, 255, 255))
    (OUT / "textures/font").mkdir(parents=True, exist_ok=True)
    sheet.save(OUT / "textures/font/voice.png", optimize=True)
    font = {"providers": [
        {"type": "space", "advances": {" ": SPACE, "\u00a0": SPACE}},
        {"type": "bitmap", "file": "killclaude:font/voice.png", "height": high, "ascent": up,
         "chars": ["".join(map(chr, line)) + "\0" * (per_row - len(line)) for line in lines]},
        {"type": "reference", "id": "minecraft:default"},
    ]}
    (OUT / "font/voice.json").write_text(json.dumps(font, indent=1) + "\n")
    print(len(inked), "letters, cell", cell, "x", high, "ascent", up)


if __name__ == "__main__":
    main()
