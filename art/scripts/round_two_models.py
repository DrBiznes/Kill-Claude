"""Ping, Pop-up and a stand-in for the Scraper, in the crew's style (docs/m1/models.md). No Blockbench needed.

    python3 art/scripts/round_two_models.py           needs Pillow
    python3 art/scripts/round_two_models.py --check   the exporter against what Blockbench wrote for the Token, Cursor and Spinner

Writes geometry, animations and textures, and art/models/<name>.bbmodel for whoever goes on in Blockbench. Edit this script, not
its output. Boxes and animation tables are in Blockbench's space and signs, as in crew_models.py, which has the palette and the tools.
"""
import json, sys
from crew_models import ROOT, TEX, MODELS as FIRST, IV, OR, ORL, S1, S3, Bone, Cube, bbmodel, grid, h, hold, layout, paint, screen

ON, OFF = (1, 1, 1), (0, 0, 0)
BACK, SINE, OUT, IN = 'easeOutBack', 'easeInOutSine', 'easeOutQuad', 'easeInQuad'
ASSETS = ROOT / 'src/main/resources/assets/killclaude'

def faces(names, length, spans):
    """Which of several faces shows: spans = [(from, name), ...], the first from 0. Swaps take one tick."""
    out = {n: [] for n in names}
    for i, (t, name) in enumerate(spans):
        for n in names:
            if t: out[n].append((round(t, 2), out[n][-1][1]))
            out[n].append((round(t + (.05 if t else 0), 2), ON if n == name else OFF))
    for n in names:
        if out[n][-1][0] < length: out[n].append((length, out[n][-1][1]))
    return {n: {'scale': k} for n, k in out.items()}

def shiver(axis, size, start, end, step=.05):
    """Rotation keys that shake about one axis."""
    ks, t, sign = [(0, OFF), (start, OFF)] if start else [(0, OFF)], start + step, 1
    while t < end - 1e-6:
        ks.append((round(t, 2), tuple(size * sign if i == axis else 0 for i in range(3)))); t += step; sign = -sign
    return ks + [(end, OFF)]

HURT = {'root': {'rotation': [(0, OFF), (.05, (5, 0, 8)), (.15, (-3, 0, -5)), (.25, OFF)], 'scale': [(0, ON), (.05, (1.2, .8, 1.2)), (.25, ON, BACK)]}}

# ---- Ping: hitbox 0.6 x 0.6 ------------------------------------------------------------------------------------------

def ping():
    calm = ["....", ".oo.", ".oo.", "...."]
    mad = ["oooo", "owwo", "owwo", "oooo"]
    tip = {f: (lambda im: im.putpixel((0, 0), OR)) for f in ('up', 'north', 'south', 'east', 'west')}
    B = [Bone('root', None, (0, 0, 0)),
         # A bead: a cube with its corners cut by a thinner, wider one each way.
         Bone('body', 'root', (0, 5, 0), [Cube((-3, 2, -3), (6, 6, 6), 'ivory'), Cube((-4, 3, -2), (8, 4, 4), 'oat'), Cube((-2, 1, -2), (4, 8, 4), 'oat')]),
         Bone('eye', 'body', (0, 5, -3), [Cube((-2, 3, -3.06), (4, 4, 0), 'dark', screen(calm, {'o': OR}), ['north'])]),
         Bone('eye_mad', 'body', (0, 5, -3), [Cube((-2, 3, -3.12), (4, 4, 0), 'dark', screen(mad, {'o': OR, 'w': h('FFF1DC')}), ['north'])]),
         # Its mistake: the antenna went on crooked.
         Bone('antenna', 'body', (0, 9, 0), [Cube((1, 9, 0), (1, 3, 1), 'slate'), Cube((1, 12, 0), (1, 1, 1), 'ivory', tip)]),
         Bone('ring', 'root', (0, 5, 0), [Cube((-6, 4, -7), (12, 1, 1), 'slate'), Cube((-6, 4, 6), (12, 1, 1), 'slate'),
                                          Cube((-7, 4, -6), (1, 1, 12), 'slate'), Cube((6, 4, -6), (1, 1, 12), 'ivory')])]
    return B

def ping_anims():
    F = lambda l, *s: faces(['eye', 'eye_mad'], l, s)
    spin = lambda l, turns: [(round(l * i / 4, 3), (0, 90 * i * turns, 0)) for i in range(5)]
    bob = lambda l, a: {'position': [(0, OFF), (l / 2, (0, a, 0), SINE), (l, OFF, SINE)]}
    sway = lambda l: {'rotation': [(0, OFF), (l / 4, (0, 0, 10), SINE), (l * 3 / 4, (0, 0, -10), SINE), (l, OFF, SINE)]}
    return {
        'idle': (2, 'loop', {'body': bob(2, 1), 'ring': {'rotation': spin(2, 1), **bob(2, 1)}, 'antenna': sway(2), **F(2, (0, 'eye'))}),
        'move': (.8, 'loop', {'body': {**bob(.8, 1), 'rotation': hold((-12, 0, 0), 0, .8)}, 'ring': {'rotation': spin(.8, 1), **bob(.8, 1)},
                              'antenna': {'rotation': hold((-20, 0, 0), 0, .8)}, **F(.8, (0, 'eye'))}),
        # The ring stops and tips up round the eye like a sight.
        'telegraph_shot': (.5, 'hold', {'ring': {'rotation': [(0, OFF), (.2, (90, 0, 0), BACK), (.5, (90, 0, 0))], 'position': [(0, OFF), (.2, (0, 0, -3), OUT), (.5, (0, 0, -5))],
                                                 'scale': [(0, ON), (.2, ON), (.5, (.6, .6, .6), IN)]},
                                        'body': {'position': [(0, OFF), (.5, (0, 0, 2), OUT)], 'scale': [(0, ON), (.5, (1.2, 1.2, 1.2), IN)]},
                                        'antenna': {'rotation': shiver(2, 14, .1, .5)}, **F(.5, (0, 'eye'), (.1, 'eye_mad'))}),
        'attack_shot': (.3, 'once', {'ring': {'rotation': [(0, (90, 0, 0)), (.1, (90, 0, 0)), (.3, OFF, OUT)], 'position': [(0, (0, 0, -5)), (.05, (0, 0, -8)), (.3, OFF, OUT)],
                                              'scale': [(0, (.6, .6, .6)), (.05, (1.3, 1.3, 1.3)), (.3, ON)]},
                                     'body': {'position': [(0, (0, 0, 2)), (.05, (0, 0, 5)), (.3, OFF, OUT)], 'scale': [(0, (1.2, 1.2, 1.2)), (.05, (.85, .85, .85)), (.3, ON, BACK)]},
                                     **F(.3, (0, 'eye_mad'), (.2, 'eye'))}),
        'hurt': (.25, 'once', HURT),
        'death': (.6, 'hold', {'root': {'rotation': [(0, OFF), (.4, (0, 0, 200), IN), (.6, (0, 0, 220))], 'position': [(0, OFF), (.1, (0, 2, 0), OUT), (.45, (0, -10, 0), IN), (.6, (0, -10, 0))],
                                        'scale': [(0, ON), (.4, ON), (.6, OFF, IN)]},
                               'ring': {'position': [(0, OFF), (.4, (0, 9, 0), OUT), (.6, (0, 9, 0))], 'scale': [(0, ON), (.3, (1.5, 1.5, 1.5)), (.5, OFF), (.6, OFF)]}, **F(.6, (0, 'eye'))}),
        'spawn': (.8, 'once', {'root': {'scale': [(0, OFF), (.4, ON, BACK), (.8, ON)]}, 'ring': {'scale': [(0, OFF), (.4, OFF), (.7, ON, BACK), (.8, ON)], 'rotation': [(0, OFF), (.8, (0, 360, 0), 'easeOutCubic')]},
                               **F(.8, (0, 'eye'))}),
    }

# ---- Pop-up: hitbox 0.9 x 0.8 ----------------------------------------------------------------------------------------

def pop_up():
    calm = ["............", "...ii..ii...", "...ii..ii...", "............", "...i....i...", "....iiii....", "............"]
    mad = ["............", "..oo....oo..", "...oo..oo...", "............", "....oooo....", "...o....o...", "............"]
    def bar(im):
        for x in (1, 3): im.putpixel((x, 1), IV)
    cross = {f: (lambda im: grid(im, 0, 0, ["o.o", ".o.", "o.o"], {'o': IV, '.': OR})) for f in ('north', 'south')}
    def label(im): grid(im, 1, 0, ["#.##", "#.#."], {'#': S1})
    return [Bone('root', None, (0, 0, 0)),
            Bone('window', 'root', (0, 6, 0), [Cube((-7, 1, -1), (14, 9, 2), 'ivory')]),
            Bone('face', 'window', (0, 6, -1), [Cube((-6, 2, -1.06), (12, 7, 0), 'dark', screen(calm, {'i': IV}), ['north'])]),
            Bone('face_mad', 'window', (0, 6, -1), [Cube((-6, 2, -1.12), (12, 7, 0), 'dark', screen(mad, {'o': OR}), ['north'])]),
            Bone('bar', 'window', (0, 10, 0), [Cube((-7, 10, -2), (11, 3, 4), 'slate', {'north': bar})]),
            Bone('cross', 'window', (5.5, 11.5, 0), [Cube((4, 10, -2), (3, 3, 4), 'orange', cross)]),
            # Its mistake: two buttons, and both say OK. One of them is from the wrong box.
            Bone('button_left', 'window', (-3, 0, 0), [Cube((-6, -1, -2), (5, 2, 2), 'oat', {'north': label})]),
            Bone('button_right', 'window', (3, 0, 0), [Cube((1, -1, -2), (5, 2, 2), 'grey', {'north': label})])]

def pop_up_anims():
    F = lambda l, *s: faces(['face', 'face_mad'], l, s)
    big, flat = (1.25, 1.25, 1.25), (1.7, .1, 1.7)
    blink = lambda a, b, step: [(0, ON)] + [(round(a + i * step, 2), (1.5, 1.5, 1.5) if i % 2 == 0 else ON) for i in range(int((b - a) / step))] + [(b, (1.5, 1.5, 1.5))]
    # Closing a window: it folds to a line and the line to a dot.
    gone = {'root': {'scale': [(0, ON), (.1, big, OUT), (.2, flat, IN), (.35, OFF, IN), (.6, OFF)]}}
    return {
        'idle': (3, 'loop', {'window': {'position': [(0, OFF), (.75, (0, 1, 0), SINE), (2.25, (0, -1, 0), SINE), (3, OFF, SINE)], 'rotation': [(0, OFF), (1, (0, 8, 3), SINE), (2, (0, -8, -3), SINE), (3, OFF, SINE)]},
                             'button_left': {'position': [(0, OFF), (2, OFF), (2.1, (0, 0, 1)), (2.3, OFF), (3, OFF)]}, **F(3, (0, 'face'))}),
        'move': (1, 'loop', {'window': {'rotation': [(0, (-10, 0, 0)), (.25, (-10, 0, 5), SINE), (.75, (-10, 0, -5), SINE), (1, (-10, 0, 0), SINE)], 'position': [(0, OFF), (.5, (0, 1, 0), SINE), (1, OFF, SINE)]}, **F(1, (0, 'face'))}),
        'telegraph_burst': (.8, 'hold', {'window': {'rotation': shiver(2, 6, .1, .8), 'scale': [(0, ON), (.1, (.9, .9, .9)), (.8, big, IN)]}, 'cross': {'scale': blink(.1, .8, .1)}, **F(.8, (0, 'face'), (.05, 'face_mad'))}),
        'attack_burst': (.35, 'hold', {'root': {'scale': [(0, big), (.05, (1.5, 1.5, 1.5)), (.2, flat, IN), (.35, OFF, IN)]}, **F(.35, (0, 'face_mad'))}),
        'hurt': (.25, 'once', HURT),
        'death': (.6, 'hold', {**gone, **F(.6, (0, 'face_mad'))}),
        # It opens the way it closes.
        'spawn': (.8, 'once', {'root': {'scale': [(0, OFF), (.2, (1.2, .05, 1.2), OUT), (.5, ON, BACK), (.8, ON)]}, 'cross': {'scale': [(0, OFF), (.5, OFF), (.7, ON, BACK), (.8, ON)]}, **F(.8, (0, 'face'))}),
    }

# ---- Scraper, a stand-in: hitbox 1.2 x 1.1. Blockbench job A1 replaces it (docs/ENEMIES.md 8) ------------------------

WHEELS = {'wheel_1': (-8, -4), 'wheel_2': (6, -4), 'wheel_3': (-8, 4), 'wheel_4': (6, 4)}

def scraper():
    calm = ["..........", ".ii....ii.", ".ii....ii.", ".........."]
    mad = ["oo......oo", ".oo....oo.", "..oo..oo..", ".........."]
    out = ["i.i....i.i", ".i......i.", "i.i....i.i", "...iiii..."]
    def edge(im):
        w, hh = im.size
        for x in range(w):
            for y in (hh - 2, hh - 1): im.putpixel((x, y), OR if (x + y) % 4 < 2 else S1)
    hub = {f: (lambda im: grid(im, 1, 1, ["ii", "ii"], {'i': S3})) for f in ('east', 'west')}
    B = [Bone('root', None, (0, 0, 0)), Bone('rig', 'root', (0, 0, 0)),
         Bone('body', 'rig', (0, 4, 1), [Cube((-6, 3, -5), (12, 8, 12), 'ivory'), Cube((-5, 11, 0), (10, 2, 6), 'oat'), Cube((3, 13, 4), (2, 3, 2), 'slate')]),
         Bone('blade', 'rig', (0, 3, -6), [Cube((-10, 0, -9), (20, 7, 2), 'gold', {'north': edge}), Cube((-10, 0, -10), (20, 1, 1), 'slate'), Cube((-5, 2, -7), (2, 2, 3), 'slate'), Cube((3, 2, -7), (2, 2, 3), 'slate')])]
    for n, rows, key, z in (('face', calm, {'i': IV}, -5.06), ('face_mad', mad, {'o': OR}, -5.12), ('face_out', out, {'i': IV}, -5.18)):
        B.append(Bone(n, 'body', (0, 9, -5), [Cube((-5, 7, z), (10, 4, 0), 'dark', screen(rows, key), ['north'])]))
    for n, (x, z) in WHEELS.items(): B.append(Bone(n, 'rig', (x + 1, 2, z + 2), [Cube((x, 0, z), (2, 4, 4), 'dark', hub)]))
    # Its mistake: a fifth wheel, on its back, turning along with the others.
    B.append(Bone('wheel_5', 'body', (-2, 15, 3), [Cube((-3, 13, 1), (2, 4, 4), 'ivory', hub)]))
    return B

def scraper_anims():
    F = lambda l, *s: faces(['face', 'face_mad', 'face_out'], l, s)
    roll = lambda l, turns: {n: {'rotation': [(0, OFF), (l, (-360 * turns, 0, 0))]} for n in (*WHEELS, 'wheel_5')}
    up, down = (-22, 0, 0), (6, 0, 0)
    return {
        'idle': (2, 'loop', {'body': {'position': [(0, OFF), (1, (0, .5, 0), SINE), (2, OFF, SINE)]}, 'blade': {'rotation': [(0, OFF), (1.4, OFF), (1.5, (-8, 0, 0)), (1.6, OFF), (2, OFF)]}, **F(2, (0, 'face'))}),
        'move': (.6, 'loop', {'body': {'position': [(0, OFF), (.15, (0, .7, 0)), (.3, OFF), (.45, (0, .7, 0)), (.6, OFF)]}, 'blade': {'rotation': hold((-10, 0, 0), 0, .6)}, **roll(.6, 1), **F(.6, (0, 'face'))}),
        # Rolls back, blade down, and the wheels spin on the spot.
        'telegraph_ram': (1, 'hold', {'rig': {'position': [(0, OFF), (.4, (0, 0, 5), OUT), (1, (0, 0, 6))]}, 'body': {'rotation': [(0, OFF), (.4, (-7, 0, 0), OUT), (1, (-9, 0, 0))], 'position': shiver(1, .7, .4, 1)},
                                      'blade': {'rotation': [(0, OFF), (.2, up, OUT), (.45, down, BACK), (1, down)]}, **roll(1, 5), **F(1, (0, 'face'), (.1, 'face_mad'))}),
        'attack_ram': (.4, 'loop', {'body': {'rotation': hold((6, 0, 0), 0, .4), 'position': [(0, OFF), (.1, (0, .8, 0)), (.2, OFF), (.3, (0, .8, 0)), (.4, OFF)]}, 'blade': {'rotation': hold(down, 0, .4)}, **roll(.4, 2), **F(.4, (0, 'face_mad'))}),
        'dazed': (2, 'loop', {'body': {'rotation': [(0, (0, 0, 5)), (.5, (4, 0, 0), SINE), (1, (0, 0, -5), SINE), (1.5, (-4, 0, 0), SINE), (2, (0, 0, 5), SINE)]}, 'blade': {'rotation': [(0, (-28, 0, 0)), (1, (-24, 0, 0), SINE), (2, (-28, 0, 0), SINE)]},
                              'wheel_5': {'rotation': [(0, OFF), (2, (-360, 0, 0))]}, **F(2, (0, 'face_out'))}),
        'hurt': (.25, 'once', {'root': {'rotation': [(0, OFF), (.05, (3, 0, 4)), (.15, (-2, 0, -2)), (.25, OFF)], 'scale': [(0, ON), (.05, (1.08, .9, 1.08)), (.25, ON, BACK)]}}),
        'death': (.6, 'hold', {'root': {'scale': [(0, ON), (.4, ON), (.6, OFF, IN)]}, 'body': {'position': [(0, OFF), (.1, (0, 4, 0), OUT), (.3, (0, -3, 0), IN), (.6, (0, -3, 0))], 'rotation': [(0, OFF), (.3, (0, 0, 14)), (.6, (0, 0, 14))]},
                               'blade': {'rotation': [(0, OFF), (.3, (70, 0, 0), IN), (.6, (70, 0, 0))]},
                               **{n: {'position': [(0, OFF), (.35, ((-7 if x < 0 else 7), 0, 0), OUT), (.6, ((-7 if x < 0 else 7), 0, 0))], 'rotation': [(0, OFF), (.35, (0, 0, 90 if x < 0 else -90)), (.6, (0, 0, 90 if x < 0 else -90))]} for n, (x, z) in WHEELS.items()},
                               **F(.6, (0, 'face_out'))}),
        'spawn': (.8, 'once', {'root': {'scale': [(0, OFF), (.4, ON, BACK), (.8, ON)]}, 'rig': {'position': [(0, (0, 0, 8)), (.5, OFF, 'easeOutCubic'), (.8, OFF)]}, 'blade': {'rotation': [(0, up), (.5, up), (.7, OFF, BACK), (.8, OFF)]}, **F(.8, (0, 'face'))}),
    }

# ---- What Blockbench's exporter would write --------------------------------------------------------------------------

def num(v):
    v = round(v, 4)
    return int(v) if v == int(v) else v

def geometry(name, bones, box):
    out = []
    for b in bones:
        bone = {'name': b.n, **({'parent': b.p} if b.p else {}), 'pivot': [num(-b.piv[0]), num(b.piv[1]), num(b.piv[2])]}
        if b.c: bone['cubes'] = [{'origin': [num(-c.o[0] - c.sz[0]), num(c.o[1]), num(c.o[2])], 'size': [num(q) for q in c.sz], 'uv': list(c.uv)} for c in b.c]
        out.append(bone)
    return {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {'identifier': f'geometry.{name}', 'texture_width': 64, 'texture_height': 64, 'visible_bounds_width': box[0],
            'visible_bounds_height': box[1], 'visible_bounds_offset': [0, box[2], 0]}, 'bones': out}]}

def animation(anims):
    sign = {'rotation': (-1, -1, 1), 'position': (-1, 1, 1), 'scale': (1, 1, 1)}
    out = {}
    for name, (length, loop, tracks) in anims.items():
        a = {'loop': True} if loop == 'loop' else {'loop': 'hold_on_last_frame'} if loop == 'hold' else {}
        a['animation_length'] = num(length)
        a['bones'] = {}
        for bone, chans in tracks.items():
            a['bones'][bone] = {}
            for ch, keys in chans.items():
                ks = {}
                for t, v, *e in keys:
                    k = {'vector': [num(q * s) for q, s in zip(v, sign[ch])]}
                    if e: k['easing'] = e[0]
                    if e and e[0] == 'easeOutBack': k['easingArgs'] = [1]
                    ks[str(float(t))] = k
                a['bones'][bone][ch] = ks
        out[name] = a
    return {'format_version': '1.8.0', 'animations': out, 'geckolib_format_version': 2}

MODELS = {'ping': (ping, ping_anims, [2, 2, .5]), 'pop_up': (pop_up, pop_up_anims, [2, 2, .5]), 'scraper': (scraper, scraper_anims, [3, 2.5, .75])}

def check():
    def same(a, b):
        if isinstance(a, dict) and isinstance(b, dict): return a.keys() == b.keys() and all(same(a[k], b[k]) for k in a)
        if isinstance(a, list) and isinstance(b, list): return len(a) == len(b) and all(map(same, a, b))
        return abs(a - b) < 1e-3 if isinstance(a, (int, float)) and isinstance(b, (int, float)) else a == b
    for name, (build, anims, box) in FIRST.items():
        bones = build(); layout(bones)
        for mine, kind in ((geometry(name, bones, box), 'geo'), (animation(anims()), 'animation')):
            folder = 'geo' if kind == 'geo' else 'animations'
            theirs = json.loads((ASSETS / f'{folder}/entity/{name}.{kind}.json').read_text())
            print(name, kind, 'same' if same(mine, theirs) else 'DIFFERENT')

def main():
    for name, (build, anims, box) in MODELS.items():
        bones = build(); layout(bones); tex = paint(bones)
        (ROOT / f'art/models/{name}.bbmodel').write_text(json.dumps(bbmodel(name, bones, anims(), box, tex)), newline='\n')
        (ASSETS / f'geo/entity/{name}.geo.json').write_text(json.dumps(geometry(name, bones, box), indent='\t') + '\n', newline='\n')
        (ASSETS / f'animations/entity/{name}.animation.json').write_text(json.dumps(animation(anims()), indent='\t') + '\n', newline='\n')
        tex[0].save(TEX / f'{name}.png'); tex[1].save(TEX / f'{name}_glowmask.png')

if __name__ == '__main__':
    check() if '--check' in sys.argv else main()
