// The last batch of old passives made again (docs/m2b/items.md, "Worn on the body"): three Rares, then Commons. Loaded
// after kit.js: node art/items/worn/kit_node.js remake4.js. Units are player pixels around the pinned point: x to the
// wearer's right, y up, -z forward.
(() => {
    const box = (from, to, mat, more = {}) => ({from, to, mat, ...more});
    const glow = {glow: true};
    const turned = (axis, angle, origin) => ({turn: [axis, angle, origin]});

    const items = {};

    // Rare: the list of everything different, a coloured tick a line.
    items.regularization = [
        box([-2.25, -2.75, -0.5], [2.25, 2.75, 0], 'w'),
        box([1, 1.5, -0.75], [2.25, 2.75, -0.5], 'W'),
        ...[[1.5, 'r'], [0.25, 'c'], [-1, 'l'], [-2.25, 'y']].flatMap(([y, m]) => [
            box([-1.75, y, -0.8], [-1, y + 0.75, -0.5], m, glow),
            box([-0.5, y + 0.2, -0.65], [1.5, y + 0.55, -0.5], 's'),
        ]),
    ];

    // Rare: a drawer with a swap in and a swap out on its front.
    items.swap_space = [
        box([-2.5, -2, -1.25], [2.5, 2, 0], 'b'),
        box([-2.75, 1.5, -1.5], [2.75, 2.25, 0], 'B'),
        box([-2, -1.5, -1.5], [2, 1, -1.25], 'o'),
        box([-1.5, 0.1, -1.75], [0.75, 0.6, -1.5], 't', glow),
        box([0.5, -0.15, -1.8], [1.5, 0.85, -1.5], 'T', glow),
        box([-0.75, -1.1, -1.75], [1.5, -0.6, -1.5], 'a', glow),
        box([-1.5, -1.35, -1.8], [-0.5, -0.35, -1.5], 'A', glow),
    ];

    // Rare: a folded map with the way on it and what is still unopened marked in gold.
    items.site_map = [
        box([-2.75, -2.25, -0.75], [-0.9, 2.25, -0.25], 'w'),
        box([-0.9, -2.5, -0.5], [0.9, 2, 0], 'W'),
        box([0.9, -2.25, -0.75], [2.75, 2.25, -0.25], 'w'),
        box([-2.25, -1.5, -1], [-0.9, -1, -0.75], 'r'),
        box([-0.9, -0.6, -0.75], [0.25, -0.1, -0.5], 'r'),
        box([0.25, 0.1, -0.75], [1.5, 0.6, -0.5], 'r'),
        box([1.25, 0.6, -1.2], [2.25, 1.6, -0.75], 'y', glow),
        box([-2, 0.75, -0.9], [-1.5, 1.25, -0.75], 'c'),
    ];

    // Uncommon: a round arrow with a plus: the Hotfix loading again.
    items.hot_reload = [
        box([-1.25, 1.5, -0.6], [1.25, 2.1, 0], 'a', glow),
        box([-2.1, -1.25, -0.6], [-1.5, 1.25, 0], 'a'),
        box([-1.25, -2.1, -0.6], [1.25, -1.5, 0], 'a'),
        box([1.5, -1.25, -0.6], [2.1, 0, 0], 'a'),
        box([1.1, 0.5, -0.75], [2.4, 1.5, 0.1], 'A', glow),
        box([-0.9, -0.3, -0.9], [0.9, 0.3, -0.2], 'w'),
        box([-0.3, -0.9, -0.9], [0.3, 0.9, -0.2], 'w'),
    ];

    // Common: a gauge with its needle well over.
    items.high_confidence = [
        box([-2, -1.5, -0.6], [2, 1.25, 0], 'w'),
        box([-1.25, 1.25, -0.6], [1.25, 1.75, 0], 'w'),
        box([-2, -1.75, -0.75], [2, -1.25, 0], 's'),
        box([-1.75, -0.5, -0.75], [-1.25, 0.75, -0.6], 'r'),
        box([-0.75, 0.9, -0.75], [0.25, 1.4, -0.6], 'y'),
        box([0.75, 0.5, -0.75], [1.5, 1, -0.6], 'l'),
        box([-0.2, -1, -0.9], [0.2, 1, -0.6], 't', turned('z', -45, [0, -0.8, -0.75])),
    ];

    // Common: a little teal umbrella.
    items.grace_period = [
        box([-2, 0.25, -1], [2, 0.9, 0], 't'),
        box([-1.4, 0.9, -0.9], [1.4, 1.5, -0.1], 't'),
        box([-0.6, 1.5, -0.8], [0.6, 2, -0.2], 'T'),
        box([-0.2, -1.75, -0.65], [0.2, 0.25, -0.35], 'G'),
        box([-0.9, -2, -0.7], [0.2, -1.6, -0.3], 'b'),
        box([-0.9, -1.6, -0.7], [-0.55, -1.2, -0.3], 'b'),
    ];

    // Common: a small gold hoop hung by the ear.
    items.rounding_ring = [
        box([-0.3, 0.75, -0.55], [0.3, 1.75, -0.05], 'g'),
        box([-0.8, 0.4, -0.6], [0.8, 0.9, 0], 'y'),
        box([-0.8, -1.25, -0.6], [0.8, -0.75, 0], 'o'),
        box([-1.25, -0.75, -0.6], [-0.75, 0.4, 0], 'y'),
        box([0.75, -0.75, -0.6], [1.25, 0.4, 0], 'y'),
    ];

    // Common: a reading glass.
    items.close_reading = [
        box([-1, -0.25, -0.6], [1, 1.75, -0.1], 'C'),
        box([-1.25, 1.75, -0.7], [1.25, 2.1, 0], 's'),
        box([-1.25, -0.6, -0.7], [1.25, -0.25, 0], 's'),
        box([-1.5, -0.25, -0.7], [-1, 1.75, 0], 's'),
        box([1, -0.25, -0.7], [1.5, 1.75, 0], 's'),
        box([-0.6, 0.75, -0.75], [-0.1, 1.4, -0.6], 'w'),
        box([0.6, -1.9, -0.65], [1.2, -0.5, -0.05], 'b', turned('z', 45, [0.9, -0.6, -0.35])),
    ];

    // Common: three points in a list, on a small slip.
    items.bullet_points = [
        box([-1.9, -1.75, -0.4], [1.9, 1.75, 0], 's'),
        ...[0.75, -0.25, -1.25].flatMap((y, i) => [
            box([-1.5, y, -0.8], [-0.8, y + 0.6, -0.4], 'y'),
            box([-0.4, y + 0.1, -0.6], [i === 2 ? 0.75 : 1.5, y + 0.5, -0.4], 'w'),
        ]),
    ];

    // Common: a checked card with a wand laid over it.
    items.spell_check = [
        box([-1.75, -1.75, -0.4], [1.75, 1, 0], 'w'),
        box([-1.5, -0.5, -0.7], [-0.9, 0.1, -0.4], 'l'),
        box([-0.9, -1.1, -0.7], [-0.3, -0.5, -0.4], 'l'),
        box([-0.3, -0.5, -0.7], [0.3, 0.1, -0.4], 'l'),
        box([0.3, 0.1, -0.7], [0.9, 0.7, -0.4], 'l'),
        box([1.15, -1.25, -0.9], [1.65, 1.25, -0.45], 'v', turned('z', -22.5, [1.4, 0, -0.6])),
        box([1.55, 1.1, -1], [2.15, 1.75, -0.4], 'V'),
    ];

    // Common: an hourglass.
    items.lazy_loading = [
        box([-1.25, 1.5, -1.6], [1.25, 2, 0], 'o'),
        box([-1.25, -2, -1.6], [1.25, -1.5, 0], 'o'),
        box([-1, 0.6, -1.4], [1, 1.5, -0.2], 'C'),
        box([-0.5, 0.25, -1.15], [0.5, 0.6, -0.45], 'Y'),
        box([-0.25, -0.25, -1], [0.25, 0.25, -0.6], 'y'),
        box([-0.5, -0.6, -1.15], [0.5, -0.25, -0.45], 'C'),
        box([-1, -1.5, -1.4], [1, -0.6, -0.2], 'y'),
    ];

    // Common: a card with the short way on it, up and to the right.
    items.shortcut = [
        box([-1.75, -1.75, -0.5], [1.75, 1.75, 0], 'w'),
        box([-1.75, -1.75, -0.6], [1.75, -1.25, -0.5], 'g'),
        box([-1, -1, -0.75], [-0.4, -0.4, -0.5], 't'),
        box([-0.4, -0.4, -0.75], [0.2, 0.2, -0.5], 't'),
        box([0.2, 0.2, -0.75], [0.8, 0.8, -0.5], 't'),
        box([-0.1, 0.75, -0.85], [1.4, 1.25, -0.5], 'T'),
        box([0.9, -0.25, -0.85], [1.4, 0.75, -0.5], 'T'),
    ];

    // Drawn above as seen from the front, but the wearer's right is the viewer's left: turn these over so they read like their icons.
    const over = b => ({...b, from: [-b.to[0], b.from[1], b.from[2]], to: [-b.from[0], b.to[1], b.to[2]],
        ...(b.turn ? {turn: [b.turn[0], b.turn[0] === 'x' ? b.turn[1] : -b.turn[1], [-b.turn[2][0], b.turn[2][1], b.turn[2][2]]]} : {})});
    for (const id of 'regularization hot_reload high_confidence grace_period close_reading bullet_points spell_check shortcut'.split(' ')) items[id] = items[id].map(over);

    // Thin cards get depth and a painted edge.
    items.high_confidence = window.kcWorn.card(items.high_confidence, 1.6, 'g');
    items.bullet_points = window.kcWorn.card(items.bullet_points, 1.8, 'k');
    items.spell_check = window.kcWorn.card(items.spell_check, 1.5, 'g');
    items.shortcut = window.kcWorn.card(items.shortcut, 1.7, 'g');
    items.close_reading = window.kcWorn.card(items.close_reading, 1.8, 'k', true);
    items.rounding_ring = window.kcWorn.card(items.rounding_ring, 2.2, 'B', true);

    window.kcPilot = items;
})();
