"""A stand-in for The Catherine Wheel (docs/BOSSES.md section 20): the bones, names, sizes and lengths of its brief, in plain boxes.

    python3 art/scripts/catherine_wheel.py      needs Pillow

Writes geometry, animations and textures. The Blockbench model replaces all of it, and then this script goes.
"""
import json
from pathlib import Path
from PIL import Image

ASSETS = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/killclaude'
NAME, HUB = 'catherine_wheel', [0, 24, 0]
SWATCHES = {'slate': '3B3B40', 'orange': 'D97757', 'ivory': 'F0EEE6', 'lime': '9BC53D', 'dark': '24242A', 'bamboo': 'D9B95B', 'spark': 'FFC46B'}
MAD = ['................', '.oo..........oo.', '..ooo......ooo..', '....oo....oo....', '................', '.....oooooo.....', '....oo....oo....', '................']
GLAD = ['................', '...ii......ii...', '..i..i....i..i..', '................', '...i........i...', '....i......i....', '.....iiiiii.....', '................']


def cube(origin, size, colour, turn=None):
    uv = [list(SWATCHES).index(colour) * 8 + 2, 2]
    out = {'origin': origin, 'size': size, 'uv': {f: {'uv': uv, 'uv_size': [4, 4]} for f in ('north', 'south', 'east', 'west', 'up', 'down')}}
    if turn is not None: out |= {'pivot': HUB, 'rotation': [turn, 0, 0]}
    return out


def face(row, lift):
    """On both sides of the hub, so that it looks at you from either."""
    def side(x, name): return {'origin': [x, 20, -8], 'size': [0, 8, 16], 'uv': {name: {'uv': [0, row], 'uv_size': [16, 8]}}}
    return [side(6 + lift, 'west'), side(-6 - lift, 'east')]


def rocket(turn):
    """Tied to the rim along its way, so that it pushes the wheel round."""
    return [cube([-7, 40, -7], [3, 5, 12], 'ivory', turn), cube([4, 40, -7], [3, 5, 12], 'ivory', turn),
            cube([-7, 41, -11], [3, 3, 4], 'lime', turn), cube([4, 41, -11], [3, 3, 4], 'lime', turn)]


BONES = [
    ('root', None, [0, 0, 0], []),
    ('tilt', 'root', [0, 0, 0], []),
    ('wheel', 'tilt', HUB, [cube([-4, 43, -9], [8, 4, 18], 'slate' if k % 2 else 'orange', k * 45) for k in range(8)] + [cube([-1.5, 24, -1.5], [3, 20, 3], 'bamboo', k * 90) for k in range(4)]),
    ('box_1a', 'wheel', HUB, rocket(0)), ('box_1b', 'wheel', HUB, rocket(180)),
    ('box_2a', 'wheel', HUB, rocket(90)), ('box_2b', 'wheel', HUB, rocket(270)),
    ('hub', 'tilt', HUB, [cube([-6, 18, -9], [12, 12, 18], 'dark'), cube([-5, 16, -7], [10, 16, 14], 'dark')]),
    ('face', 'hub', HUB, face(16, .1)), ('face_glad', 'hub', HUB, face(24, .2)),
    ('box_3', 'hub', HUB, [cube([-6.5, 29, -10], [13, 3, 20], 'slate'), cube([-6.5, 16, -10], [13, 3, 20], 'slate')]),
]

ON, OFF = [1, 1, 1], [0, 0, 0]


def keys(*ks): return {str(float(t)): {'vector': v} for t, v in ks}


def roll(length, turns, start=0): return {'wheel': {'rotation': keys((0, [start, 0, 0]), (length, [start + 360 * turns, 0, 0]))}}


def lean(*ks): return {'tilt': {'rotation': keys(*[(t, [0, 0, d]) for t, d in ks])}}


SHUT, OPEN = {'face_glad': {'scale': keys((0, OFF))}}, {'face': {'scale': keys((0, OFF))}}
ANIMATIONS = {
    'idle': (3, True, roll(3, .25) | lean((0, 0), (.75, 3), (2.25, -3), (3, 0)) | SHUT),
    'move': (1.2, True, roll(1.2, 1) | lean((0, 5), (1.2, 5)) | SHUT),
    'spawn': (2, None, {'root': {'scale': keys((0, OFF), (.8, ON), (2, ON))}} | roll(2, 3) | SHUT),
    'telegraph_sparks': (.6, 'hold', roll(.6, .5) | lean((0, 5), (.3, -12), (.6, -12)) | SHUT),
    'attack_sparks': (.5, None, roll(.5, .5) | lean((0, -12), (.1, 14), (.5, 5)) | SHUT),
    'telegraph_turn': (.8, 'hold', {'wheel': {'rotation': keys((0, OFF), (.2, [60, 0, 0]), (.8, [40, 0, 0]))}} | lean((0, 5), (.2, -8), (.8, 8)) | SHUT),
    'attack_turn': (.4, None, roll(.4, .5) | SHUT),
    'telegraph_dash': (1.2, 'hold', roll(1.2, 4) | lean((0, 0), (1.2, 0)) | SHUT),
    'attack_dash': (.4, True, roll(.4, 1) | SHUT),
    'strain': (1, True, lean((0, 20), (.5, 26), (1, 20)) | SHUT),
    'yanked': (.5, True, lean((0, -20), (.25, 20), (.5, -20)) | SHUT),
    'stunned': (2, True, lean((0, 28), (.5, 24), (1, 30), (1.5, 25), (2, 28)) | roll(2, .25) | SHUT),
    'break': (1.5, None, lean(*[(round(.1 * i, 1), 28 + (4 if i % 2 else -4)) for i in range(9)], (1, 0), (1.5, 0)) | SHUT),
    'hurt': (.25, None, {'root': {'scale': keys((0, ON), (.05, [1.06, .94, 1.06]), (.25, ON))}}),
    'freed': (3, None, roll(3, 1) | lean((0, 28), (1, 0), (3, 0)) | OPEN),
    'happy': (4, True, roll(4, .5) | lean((0, 0), (1, 8), (3, -8), (4, 0)) | OPEN),
    'death': (.6, 'hold', {'root': {'scale': keys((0, ON), (.6, OFF))}} | SHUT),
}


def main():
    bones = [{'name': n, **({'parent': p} if p else {}), 'pivot': at, **({'cubes': c} if c else {})} for n, p, at, c in BONES]
    geo = {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {'identifier': f'geometry.{NAME}', 'texture_width': 64, 'texture_height': 64, 'visible_bounds_width': 5,
            'visible_bounds_height': 5, 'visible_bounds_offset': [0, 1.5, 0]}, 'bones': bones}]}
    loops = {True: {'loop': True}, 'hold': {'loop': 'hold_on_last_frame'}, None: {}}
    anims = {'format_version': '1.8.0', 'animations': {n: {**loops[loop], 'animation_length': length, 'bones': b} for n, (length, loop, b) in ANIMATIONS.items()}, 'geckolib_format_version': 2}
    tex, glow = Image.new('RGBA', (64, 64)), Image.new('RGBA', (64, 64))
    rgb = lambda code: tuple(bytes.fromhex(code)) + (255,)
    for i, (name, code) in enumerate(SWATCHES.items()):
        tex.paste(rgb(code), (i * 8, 0, i * 8 + 8, 8))
        if name == 'lime': glow.paste(rgb(code), (i * 8, 0, i * 8 + 8, 8))
    for row, rows, colour in ((16, MAD, rgb('FF8A4C')), (24, GLAD, rgb('F0EEE6'))):
        for y, line in enumerate(rows):
            for x, dot in enumerate(line):
                tex.putpixel((x, row + y), rgb(SWATCHES['dark']) if dot == '.' else colour)
                if dot != '.': glow.putpixel((x, row + y), colour)
    (ASSETS / f'geo/entity/{NAME}.geo.json').write_text(json.dumps(geo, indent='\t') + '\n', newline='\n')
    (ASSETS / f'animations/entity/{NAME}.animation.json').write_text(json.dumps(anims, indent='\t') + '\n', newline='\n')
    tex.save(ASSETS / f'textures/entity/{NAME}.png')
    glow.save(ASSETS / f'textures/entity/{NAME}_glowmask.png')


if __name__ == '__main__':
    main()
