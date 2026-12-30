// The second batch of old passives made again (docs/m2b/items.md, "Worn on the body"): the old Legendary and the Rares, each
// the object its icon shows. Loaded after kit.js: node art/items/worn/kit_node.js remake2.js. Units are player pixels around
// the pinned point: x to the wearer's right, y up, -z forward.
(() => {
    const box = (from, to, mat, more = {}) => ({from, to, mat, ...more});
    const glow = {glow: true};
    const turned = (axis, angle, origin) => ({turn: [axis, angle, origin]});
    const lit = (axis, angle, origin) => ({glow: true, ...(angle ? turned(axis, angle, origin) : {})});

    const items = {};

    // Legendary: two great cherries on their stalks, lit, with a leaf.
    const cherry = (x, y, z) => [
        box([x - 1.6, y - 1.1, z - 1.1], [x + 1.6, y + 1.1, z + 1.1], 'r', glow),
        box([x - 1.1, y - 1.6, z - 1.1], [x + 1.1, y + 1.6, z + 1.1], 'r', glow),
        box([x - 1.1, y - 1.1, z - 1.6], [x + 1.1, y + 1.1, z + 1.1], 'r', glow),
        box([x - 0.9, y + 0.25, z - 1.85], [x - 0.15, y + 1, z - 1.6], 'R', glow),
    ];
    items.cherry_pick = [
        ...cherry(-1.9, -2, 0), ...cherry(1.9, -2.5, 0.2),
        box([-1.4, -0.5, -0.25], [-0.9, 2.25, 0.25], 'e', turned('z', -22.5, [-1.15, 0.9, 0])),
        box([0.9, -1, -0.15], [1.4, 2.25, 0.35], 'e', turned('z', 22.5, [1.15, 0.6, 0])),
        box([-0.75, 1.75, -0.4], [0.75, 2.75, 0.4], 'e'),
        box([0.5, 2.25, -0.35], [3, 3.5, 0.35], 'l', lit('z', 22.5, [1.75, 2.9, 0])),
        box([1.5, 3, -0.3], [2.75, 3.75, 0.3], 'L', glow),
    ];

    // The watching eye: a white ball, a teal iris that looks ahead, and a drop of its light.
    items.attention_head = [
        box([-2, -1.5, -1.5], [2, 1.5, 1.5], 'w', {glow: true}),
        box([-1.5, -2, -1.5], [1.5, 2, 1.5], 'w', {glow: true}),
        box([-1.5, -1.5, -2], [1.5, 1.5, 2], 'G'),
        box([-1, -1, -2.3], [1, 1, -2], 't', glow),
        box([-0.5, -0.5, -2.55], [0.5, 0.5, -2.3], 'k'),
        box([0.25, 0.25, -2.65], [0.75, 0.75, -2.55], 'w', glow),
        box([1.75, -2.9, -0.4], [2.55, -2.1, 0.4], 't', lit('z', 45, [2.15, -2.5, 0])),
    ];

    // A crosshair in front of the right eye: a ring, four marks and a red point, with its band going round to the ear.
    items.zero_shot = [
        box([-1, 1.25, -0.75], [1, 1.75, -0.25], 'G'),
        box([-1, -1.75, -0.75], [1, -1.25, -0.25], 'G'),
        box([-1.75, -1, -0.75], [-1.25, 1, -0.25], 'G'),
        box([1.25, -1, -0.75], [1.75, 1, -0.25], 'G'),
        ...[[-1.25, -1.25], [0.75, -1.25], [-1.25, 0.75], [0.75, 0.75]].map(([x, y]) => box([x, y, -0.75], [x + 0.5, y + 0.5, -0.25], 'g')),
        box([-0.25, 1, -0.8], [0.25, 2.25, -0.3], 'w', glow),
        box([-0.25, -2.25, -0.8], [0.25, -1, -0.3], 'w', glow),
        box([1, -0.25, -0.8], [2.25, 0.25, -0.3], 'w', glow),
        box([-2, -0.25, -0.8], [-1, 0.25, -0.3], 'w', glow),
        box([-0.35, -0.35, -0.7], [0.35, 0.35, -0.3], 'r', glow),
        box([1.75, -0.25, -0.25], [2.5, 0.25, 0.1], 'k'),
        box([2.1, -0.25, 0], [2.5, 0.25, 4], 'k'),
    ];

    // A chip cracked in two, the red of memory_leak coming out of it in drops.
    items.segfault = [
        box([-2, -0.75, -0.75], [-0.15, 2.25, 0], 'k'),
        box([0.15, -1, -0.75], [2, 2, 0], 'k'),
        box([-1.6, -0.35, -1], [-0.35, 1.85, -0.75], 's', {art: {north: ['...', '.rr', '..r', '...']}}),
        box([0.35, -0.6, -1], [1.6, 1.6, -0.75], 's', {art: {north: ['...', 'rr.', 'r..', '...']}}),
        box([-0.25, 0.75, -1.1], [0.25, 2.5, -0.5], 'R', lit('z', -22.5, [0, 1.6, -0.8])),
        box([-0.25, -0.5, -1.15], [0.25, 1, -0.55], 'r', lit('z', 22.5, [0, 0.25, -0.8])),
        box([-0.35, -1.75, -1.1], [0.35, -0.25, -0.5], 'r', glow),
        box([-0.6, -2.75, -1.2], [0.6, -1.75, -0.4], 'r', {glow: true, art: {north: ['R.', '..']}}),
        box([1.1, -2.25, -0.9], [1.6, -1.5, -0.4], 'm', glow),
        box([-1.6, -1.75, -0.9], [-1.1, -1, -0.4], 'r', glow),
    ];

    // A red weight of stored hurt on its rod, and the teal arrow that sends it back.
    items.backprop = [
        box([0.25, 0.5, -1.25], [2, 2.25, 0], 'r', {glow: true, art: {north: ['Rr..', '....', '....', '...m']}}),
        box([-2, 1.1, -0.75], [0.25, 1.6, -0.25], 'm'),
        box([0.9, -1.5, -0.8], [1.5, 0.5, -0.2], 't', glow),
        box([-1.25, -1.5, -0.85], [1.5, -0.75, -0.15], 't', glow),
        box([-2.1, -1.5, -0.9], [-0.6, -0.75, -0.1], 'T', lit('z', 45, [-1.6, -1.1, -0.5])),
        box([-2.1, -1.5, -0.9], [-0.6, -0.75, -0.1], 'T', lit('z', -45, [-1.6, -1.1, -0.5])),
    ];

    // A breaker: a white box with its red switch, a gold lug, and sparks off the top.
    items.circuit_breaker = [
        box([-1.75, -2.25, -0.9], [1.25, 2, 0], 'G'),
        box([-1.25, -1.75, -1.1], [0.75, 1.5, -0.9], 'W'),
        box([-0.85, -1.25, -1.35], [0.35, 1.1, -1.1], 'k'),
        box([-0.75, 0, -1.9], [0.25, 1, -1.35], 'r', glow),
        box([-0.5, -2, -1.2], [0, -1.5, -0.9], 't', glow),
        box([1.25, -2, -0.6], [2, 0, -0.1], 'y'),
        box([0.9, 2, -0.7], [1.5, 3.25, -0.25], 'Y', lit('z', -45, [1.2, 2.6, -0.5])),
        box([1.6, 2.6, -0.7], [2.2, 3.6, -0.25], 'y', lit('z', 45, [1.9, 3.1, -0.5])),
    ];

    // Gold chains down to a dark stone with a teal drop set in it.
    items.failover_necklace = [
        ...[-1, 1].flatMap(s => [
            box([s * 2.4 - 0.25, 0.5, -0.5], [s * 2.4 + 0.25, 1.75, 0], 'y', turned('z', s * -22.5)),
            box([s * 1.55 - 0.25, -0.5, -0.55], [s * 1.55 + 0.25, 1, 0], 'Y', {glow: true, ...turned('z', s * -45)}),
        ]),
        box([-1.25, -1.75, -0.8], [1.25, -0.25, 0], 's'),
        box([-0.8, -2.25, -0.75], [0.8, -1.75, 0], 'k'),
        box([-0.6, -1.6, -1.2], [0.6, -0.4, -0.8], 't', lit('z', 45, [0, -1, -1])),
        box([-0.25, -0.6, -0.9], [0.25, 0, -0.5], 'Y', glow),
    ];

    // A sprout in its pot: not done growing.
    items.pretraining = [
        box([-1.25, -2.25, -1.25], [1.25, -0.25, 1.25], 'a'),
        box([-1.6, -0.5, -1.6], [1.6, 0.25, 1.6], 'A'),
        box([-1.1, 0.25, -1.1], [1.1, 0.5, 1.1], 'B'),
        box([-0.25, 0.5, -0.25], [0.25, 2, 0.25], 'e'),
        box([-2, 1.75, -0.6], [-0.1, 2.5, 0.6], 'l', lit('z', -22.5, [-0.1, 2, 0])),
        box([0.1, 1.75, -0.6], [2, 2.5, 0.6], 'l', lit('z', 22.5, [0.1, 2, 0])),
        box([-1.75, 2.4, -0.3], [-1, 2.8, 0.3], 'L', glow),
        box([1, 2.4, -0.3], [1.75, 2.8, 0.3], 'L', glow),
    ];

    // A revolver in its holster, the grip up and ready.
    items.quick_draw = [
        box([-1.25, -3, -1.1], [0.75, 0.25, 0], 'b'),
        box([-1.4, -0.25, -1.25], [0.9, 0.5, 0], 'B'),
        box([-0.75, -3.75, -0.9], [0.25, -3, -0.2], 'g'),
        box([-1, 0.5, -1.2], [0.5, 1.75, -0.2], 'G'),
        box([-0.75, 0.75, -1.45], [0.25, 1.5, -1.2], 'g', {art: {north: ['kk']}}),
        box([0.25, 1.25, -1], [1.5, 2.75, -0.35], 'o', turned('z', -45, [0.5, 1.5, -0.7])),
        box([-1, 1.75, -0.8], [-0.5, 2.5, -0.4], 's'),
        box([-1.25, -1.5, -1.25], [0.75, -1, -1.1], 'y', glow),
    ];

    // A jar full of Tokens, corked, with a red band.
    items.token_limit = [
        box([-1.5, -2.25, -1.75], [1.5, 1, 0], 'y', {art: {north: ['oyYyoy', 'yoyoYo', 'YyoyYy', 'oyYooy', 'yoyyYo', 'oyoYyo']}}),
        box([-1.6, -2.5, -1.85], [1.6, -2.25, 0.1], 'C'),
        box([-1.6, 1, -1.85], [1.6, 1.4, 0.1], 'r'),
        box([-1.4, 1.4, -1.65], [1.4, 1.9, -0.1], 'G'),
        box([-1, 1.9, -1.35], [1, 2.5, -0.4], 'b'),
        box([-1.75, -1.5, -1.9], [-1.5, 0.5, -1.7], 'w', glow),
    ];

    // A block of ice with a dumbbell held fast in it.
    items.frozen_weights = [
        box([-2.25, -2.25, -0.75], [2.25, 2.25, 0], 'C', {glow: true, art: {north: ['wwCCCCCCC', 'wCCCCCCCC', 'CCCCCCCCC']}}),
        box([-2.5, -2.5, -0.6], [2.5, -2.25, 0], 'c'),
        box([2.25, -2.25, -0.6], [2.5, 2.25, 0], 'c'),
        box([-1, -0.25, -1.15], [1, 0.25, -0.75], 'g'),
        ...[-1, 1].flatMap(s => [
            box([s * 1.25 - 0.35, -1.25, -1.35], [s * 1.25 + 0.35, 1.25, -0.75], 's'),
            box([s * 1.85 - 0.25, -0.75, -1.25], [s * 1.85 + 0.25, 0.75, -0.75], 'k'),
        ]),
        box([1.4, 2.25, -0.6], [2.1, 3, -0.1], 'w', lit('z', 45, [1.75, 2.6, -0.35])),
    ];

    // A bucket with far more in it than it holds.
    items.overfitting = [
        box([-1.25, -2.25, -1.75], [1.25, -1.25, -0.25], 'n'),
        box([-1.5, -1.25, -2], [1.5, 0.5, 0], 'c'),
        box([-1.75, 0.5, -2.25], [1.75, 1, 0.1], 'C'),
        box([-1.4, 1, -1.9], [1.4, 1.75, -0.2], 'y', {glow: true, art: {north: ['yYoyYy']}}),
        box([-0.9, 1.75, -1.6], [0.6, 2.5, -0.4], 'y', glow),
        box([0.2, 1.75, -1.4], [1.3, 2.25, -0.5], 'Y', glow),
        box([1.6, -0.5, -1.3], [2.3, 0.2, -0.8], 'y', lit('z', 45, [1.95, -0.15, -1])),
        box([-2.3, -1.6, -1.2], [-1.7, -1, -0.7], 'Y', glow),
    ];

    window.kcPilot = items;
})();
