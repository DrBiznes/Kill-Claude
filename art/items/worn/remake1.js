// The first batch of old passives made again, the ones whose old models did not fit their zone (docs/m2b/items.md, "Worn on
// the body"). Each is the object its icon shows. Loaded after kit.js: node art/items/worn/kit_node.js remake1.js. Units are
// player pixels around the pinned point: x to the wearer's right, y up, -z forward.
(() => {
    const box = (from, to, mat, more = {}) => ({from, to, mat, ...more});
    const glow = {glow: true};
    const turned = (axis, angle, origin) => ({turn: [axis, angle, origin]});
    const lit = (axis, angle, origin) => ({glow: true, ...(angle ? turned(axis, angle, origin) : {})});

    const items = {};

    // A memory chip on fire.
    items.warm_cache = [
        box([-2, -2.5, -0.75], [2, 0.75, 0], 's', {art: {north: ['........', '.kkkkkk.', '.kaaaak.', '.kaYYak.', '.kaaaak.', '.kkkkkk.']}}),
        box([-1.25, -1.75, -1], [1.25, 0, -0.75], 'a', {glow: true, art: {north: ['.....', '.YYY.', '.....']}}),
        ...[-1.5, -0.25, 1].map(x => box([x, -3.25, -0.5], [x + 0.5, -2.5, -0.1], 'g')),
        box([-1.75, 0.75, -0.6], [-0.75, 2, -0.1], 'a', glow),
        box([-0.6, 0.75, -0.7], [0.6, 2.75, -0.1], 'a', glow),
        box([0.75, 0.75, -0.6], [1.75, 1.75, -0.1], 'a', glow),
        box([-0.35, 2.5, -0.55], [0.35, 3.5, -0.2], 'Y', glow),
        box([-1.4, 1.75, -0.5], [-0.9, 2.75, -0.2], 'A', glow),
    ];

    // Legendary: a hazard sign that has blown its top, and set off the next.
    items.cascading_failure = [
        ...[[-3.75, 3.75], [-3, 3], [-2.25, 2.25], [-1.5, 1.5], [-0.75, 0.75]].map(([a, b], i) =>
            box([a, -3 + i * 1.25, -1], [b, -1.75 + i * 1.25, 0], 'y', {glow: true})),
        box([-4, -3.5, -1.15], [4, -3, 0.1], 'o'),
        box([-0.5, -0.75, -1.4], [0.5, 1.75, -1], 'k'),
        box([-0.5, -2.25, -1.4], [0.5, -1.25, -1], 'k'),
        box([1.75, 2.25, -0.85], [3, 3.5, -0.15], 'a', lit('z', 45, [2.4, 2.9, -0.5])),
        box([3, 0.75, -0.75], [3.75, 1.5, -0.25], 'r', glow),
        box([2.75, 4, -0.75], [3.5, 4.75, -0.25], 'Y', glow),
        box([-2.75, 2, -0.75], [-2, 2.75, -0.25], 'a', lit('z', 45, [-2.4, 2.4, -0.5])),
        box([-0.35, 3.25, -0.7], [0.35, 4.25, -0.3], 'Y', glow),
    ];

    // Legendary: a launcher pod with three missiles in a fan, one in and three out.
    const missile = (turn) => [
        box([-0.7, 0, -0.7], [0.7, 3.5, 0.7], 't', lit('z', turn, [0, -0.5, 0])),
        box([-0.9, 1, -0.9], [0.9, 1.6, 0.9], 'w', lit('z', turn, [0, -0.5, 0])),
        box([-0.5, 3.5, -0.5], [0.5, 4.5, 0.5], 'T', lit('z', turn, [0, -0.5, 0])),
        box([-0.25, 4.5, -0.25], [0.25, 5.25, 0.25], 'w', lit('z', turn, [0, -0.5, 0])),
    ];
    items.fan_out = [
        box([-2.25, -2.5, -1.75], [2.25, 0, 1.75], 'a', {glow: true, art: {north: ['.........', '.kk.k.kk.', '.kk.k.kk.', '.........', 'AAAAAAAAA']}}),
        box([-2.5, -3, -2], [2.5, -2.5, 2], 's'),
        box([-2.4, -0.25, -1.9], [2.4, 0.25, 1.9], 'q'),
        ...missile(0), ...missile(45), ...missile(-45),
    ];

    // Legendary: three bolts fanning out of a light left behind.
    const bolt = (turn) => [
        box([-0.35, 2, -0.35], [0.35, 3.25, 0.35], 'd', lit('z', turn, [0, 0, 0])),
        box([-0.7, 3.25, -0.6], [0.7, 5, 0.6], 't', lit('z', turn, [0, 0, 0])),
        box([-0.35, 5, -0.35], [0.35, 5.75, 0.35], 'w', lit('z', turn, [0, 0, 0])),
    ];
    items.orphan_process = [
        box([-1.25, -1.25, -1.25], [1.25, 1.25, 1.25], 'v', glow),
        box([-0.75, -0.75, -1.5], [0.75, 0.75, -1.25], 'V', glow),
        box([-1.75, -0.35, -0.35], [1.75, 0.35, 0.35], 'V', glow),
        box([-0.35, -1.75, -0.35], [0.35, 1.25, 0.35], 'V', glow),
        ...bolt(0),
        // The two low ones hang from their own side.
        ...[-1, 1].flatMap(s => [
            box([s * 1.4 - 0.35, -2.25, -0.35], [s * 1.4 + 0.35, -1, 0.35], 'd', lit('z', s * 45, [s * 1.4, -1.6, 0])),
            box([s * 2.75 - 0.7, -3.75, -0.6], [s * 2.75 + 0.7, -2, 0.6], 't', lit('z', s * 45, [s * 2.75, -2.9, 0])),
            box([s * 3.5 - 0.4, -4.1, -0.4], [s * 3.5 + 0.4, -3.3, 0.4], 'w', lit('z', s * 45, [s * 3.5, -3.7, 0])),
        ]),
    ];

    // Legendary: a storm mast on the back: a copper coil on a foot, a white cap, and lightning thrown to both sides.
    const arc = (x0, x1, y0, y1, turn, mat = 'T') => box([x0, y0, -1], [x1, y1, -0.5], mat, lit('z', turn));
    items.broadcast_storm = [
        box([-2.25, -4, -0.75], [2.25, -2.75, 0], 's'),
        box([-1.5, -2.75, -1.5], [1.5, -2, 0], 'g'),
        box([-0.6, -2, -1.35], [0.6, 3, -0.15], 'q'),
        ...[-1.5, -0.25, 1, 2.25].map(y => box([-1.25, y, -1.75], [1.25, y + 0.6, 0], 'a', glow)),
        box([-2, 3, -2], [2, 4, 0.25], 'G'),
        box([-1.25, 4, -1.5], [1.25, 4.75, -0.25], 'w', glow),
        box([-0.25, 4.75, -1], [0.25, 6, -0.5], 't', glow),
        arc(1.75, 3.5, 3.25, 3.75, 45), arc(3, 3.5, 3.9, 5.4, -22.5, 'w'),
        arc(-3.5, -1.75, 3.25, 3.75, -45), arc(-3.5, -3, 3.9, 5.4, 22.5, 'w'),
        arc(1.5, 3.25, 0.25, 0.75, -22.5), arc(3, 3.5, -0.75, 0.6, 22.5, 'w'),
        arc(-3.25, -1.5, 0.75, 1.25, 22.5), arc(-3.75, -3.25, -0.25, 1, -22.5, 'w'),
    ];

    // A clock that runs backwards, the violet arrow pointing the way back.
    items.rollback = [
        box([-1.75, -1.75, -0.75], [1.75, 1.75, 0], 'G'),
        box([-2.25, -1, -0.7], [2.25, 1, -0.05], 'g'),
        box([-1, -2.25, -0.7], [1, 2.25, -0.05], 'g'),
        box([-1.5, -1.5, -1], [1.5, 1.5, -0.75], 'w', {glow: true, art: {north: ['......', '..k...', '..k...', '..kkk.', '......', '......']}}),
        box([-2.6, 0.75, -1.1], [-1.1, 1.5, -0.6], 'v', glow),
        box([-2.6, 1.5, -1.1], [-1.85, 2.5, -0.6], 'V', glow),
        box([-0.5, 2.25, -0.6], [0.5, 2.9, -0.1], 's'),
    ];

    // A big heart that hands a small one on.
    const heart = (x, y, u, z, extra = {}) => [
        box([x - 2 * u, y, -z], [x - 0.25 * u, y + 1.5 * u, 0], 'r', {flat: true, ...extra}),
        box([x + 0.25 * u, y, -z], [x + 2 * u, y + 1.5 * u, 0], 'r', {flat: true, ...extra}),
        box([x - 2 * u, y - u, -z], [x + 2 * u, y, 0], 'r', {flat: true, ...extra}),
        box([x - 1.25 * u, y - 2 * u, -z], [x + 1.25 * u, y - u, 0], 'r', {flat: true, ...extra}),
        box([x - 0.5 * u, y - 2.75 * u, -z], [x + 0.5 * u, y - 2 * u, 0], 'r', {flat: true, ...extra}),
    ];
    items.backport = [
        ...heart(-0.4, 0.6, 1, 0.9),
        box([-1.9, 1.1, -1.15], [-1.15, 1.85, -0.9], 'R', glow),
        ...heart(1.2, -1.3, 0.55, 1.4, {glow: true}),
    ];

    // A gold wrist cuff with a red stone: the outer side of the wrist, not a whole ring.
    items.rate_limit_bracelet = [
        box([-2.1, -1, -0.6], [2.1, 1, 0], 'y'),
        box([-2.25, 0.75, -0.8], [2.25, 1.25, 0], 'Y', glow),
        box([-2.25, -1.25, -0.8], [2.25, -0.75, 0], 'o'),
        box([-0.75, -0.6, -1.1], [0.75, 0.6, -0.6], 'r', {glow: true, art: {north: ['rRr', 'rrr']}}),
    ];

    // A memory chip that drips red: where the bleeding starts.
    items.memory_leak = [
        box([-1.9, -0.5, -0.75], [1.9, 2.5, 0], 'k'),
        box([-1.5, -0.1, -1], [1.5, 2.1, -0.75], 's', {art: {north: ['......', '.rrrr.', '.rRrr.', '......']}}),
        ...[-1.5, -0.25, 1].map(x => box([x, 2.5, -0.5], [x + 0.5, 3.1, -0.1], 'g')),
        box([-1.25, -1, -1.1], [1.25, -0.4, -0.5], 'r', glow),
        box([-0.4, -2.25, -0.9], [0.4, -1, -0.4], 'r', glow),
        box([-0.75, -3.5, -1.15], [0.75, -2.25, -0.25], 'r', {glow: true, art: {north: ['R..', '...']}}),
        box([0.85, -1.9, -0.9], [1.35, -1, -0.4], 'r', glow),
        box([0.8, -3, -0.9], [1.4, -2.4, -0.4], 'm', glow),
    ];

    // A table on its way down, teal streaks over it and the floor cracked under it.
    items.drop_table = [
        box([-1.9, -0.25, -1.6], [1.9, 0.5, 0], 'o'),
        box([-1.75, -0.75, -1.45], [1.75, -0.25, -0.1], 'b'),
        ...[-1.6, 1.1].map(x => box([x, -2, -1.3], [x + 0.5, -0.75, -0.6], 'B')),
        ...[-1.1, 0.6].map(x => box([x, 0.9, -1], [x + 0.5, 2.25, -0.6], 't', glow)),
        box([-1.9, -2.6, -1.2], [-0.4, -2, 0], 'g'),
        box([0.2, -2.7, -1.2], [1.9, -2.1, 0], 's'),
    ];

    // An anklet band, and three hits that come smaller.
    items.backoff_anklet = [
        box([-2, -1.5, -0.7], [2, -0.25, 0], 'G', {art: {north: ['........', '.t....t.']}}),
        box([-1.9, -1.75, -0.85], [1.9, -1.5, 0], 'g'),
        box([-1.6, -0.25, -0.6], [-0.7, 2.25, -0.1], 'r', glow),
        box([-0.45, -0.25, -0.6], [0.45, 1.4, -0.1], 'r', glow),
        box([0.7, -0.25, -0.6], [1.6, 0.6, -0.1], 'r', glow),
    ];

    // A spring on a bit of wall, and the arrow that comes back off it.
    items.bounce_buffer = [
        box([-1.75, -1.75, -0.5], [1.75, 1.75, 0], 's', {art: {north: ['.......', 'ggg.ggg', '.......', 'g.ggg.g', '.......', 'ggg.ggg']}}),
        ...[-0.9, -1.5, -2.1].map(z => box([-1, -1, z - 0.25], [1, 1, z], 'y')),
        box([-0.35, -0.35, -2.1], [0.35, 0.35, -0.5], 'o'),
        box([-1.25, -0.1, -2.9], [0.25, 0.65, -2.4], 't', lit('z', 45, [-0.5, 0.25, -2.6])),
        box([-1.25, -0.65, -2.9], [0.25, 0.1, -2.4], 't', lit('z', -45, [-0.5, -0.25, -2.6])),
    ];

    // A slope on the toe of a boot, and the arrow running down it. One on each foot. Kept low: it is a toe cap.
    items.gradient_descent = [
        ...[0, 1, 2].map(i => box([-1.75, i * 0.5, -2 + i * 0.6], [1.75, (i + 1) * 0.5, 0], i % 2 ? 'v' : 'u', i === 2 ? glow : {})),
        box([-0.35, 1.5, -1], [0.35, 2, -0.25], 't', glow),
        box([-1, 0.75, -1.9], [1, 1.25, -1.4], 't', glow),
        box([-0.4, 0.15, -2.4], [0.4, 0.65, -1.9], 'T', glow),
    ];

    // A tuning dial, its mark in teal.
    items.fine_tune = [
        box([-1.25, -1.75, -0.75], [1.25, 1.75, 0], 'g'),
        box([-1.75, -1.25, -0.7], [1.75, 1.25, -0.05], 'g'),
        box([-1.2, -1.2, -1.4], [1.2, 1.2, -0.75], 'G'),
        box([-0.9, -0.9, -1.55], [0.9, 0.9, -1.4], 'W'),
        box([-0.2, -0.1, -1.75], [1.4, 0.4, -1.5], 't', lit('z', 45, [0, 0.15, -1.6])),
    ];

    // Thin chips get depth and a painted edge, so they don't vanish from the side.
    items.warm_cache = window.kcWorn.card(items.warm_cache, 1.7, 'S');
    items.memory_leak = window.kcWorn.card(items.memory_leak, 1.5, 'x');

    window.kcPilot = items;
})();
