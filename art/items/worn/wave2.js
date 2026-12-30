// The twelve new passives of the second wave of Items 2.0 (docs/m2b/items.md, "Worn on the body"). Loaded after kit.js:
// node art/items/worn/kit_node.js wave2.js. Units are player pixels around the pinned point: x to the wearer's right,
// y up, -z forward. The Legendaries are made to be the largest and brightest things on the body.
(() => {
    const box = (from, to, mat, more = {}) => ({from, to, mat, ...more});
    const glow = {glow: true};
    const turned = (axis, angle, origin) => ({turn: [axis, angle, origin]});
    const bands = (letters) => (W, H) => Array.from({length: H}, (_, y) => letters[Math.floor(y * letters.length / H)].repeat(W));

    const items = {};

    // The last cartridge, ready on the thigh: a strap round the leg with three of them on its outer side.
    items.last_token = [
        box([-2.5, -0.5, -2.5], [2.5, 0.5, -2.05], 'b'),
        box([-2.5, -0.5, 2.05], [2.5, 0.5, 2.5], 'b'),
        box([-2.5, -0.5, -2.05], [-2.05, 0.5, 2.05], 'b'),
        box([2.05, -0.5, -2.05], [2.5, 0.5, 2.05], 'b'),
        ...[-1.4, 0, 1.4].flatMap((z, i) => [
            box([2.5, -1.5, z - 0.6], [3.5, 1.25, z + 0.6], 'y', i === 1 ? glow : {}),
            box([2.6, 1.25, z - 0.4], [3.4, 2.25, z + 0.4], 'Y', glow),
            box([2.4, -2, z - 0.65], [3.6, -1.5, z + 0.65], 'o'),
        ]),
    ];

    // A spiral into itself, violet outside and teal at the heart.
    items.recursion = [
        box([-2.25, 1.75, -0.6], [2.25, 2.25, -0.1], 'v', glow),
        box([1.75, -2.25, -0.6], [2.25, 1.75, -0.1], 'v', glow),
        box([-2.25, -2.25, -0.6], [1.75, -1.75, -0.1], 'v', glow),
        box([-2.25, -1.75, -0.6], [-1.75, 0.75, -0.1], 'v', glow),
        box([-1.75, 0.25, -0.8], [0.75, 0.75, -0.3], 'V', glow),
        box([0.25, -0.75, -0.8], [0.75, 0.25, -0.3], 'V', glow),
        box([-0.75, -0.75, -0.8], [0.25, -0.25, -0.3], 'V', glow),
        box([-0.6, -0.4, -1.2], [0.1, 0.3, -0.7], 't', {glow: true, ...turned('z', 45)}),
    ];

    // A red valve wheel on its stub of pipe: eight lengths of rim, four spokes.
    items.flush = [
        box([-0.9, 1.75, -1.75], [0.9, 2.5, -1.25], 'r'),
        box([-0.9, -2.5, -1.75], [0.9, -1.75, -1.25], 'r'),
        box([-2.5, -0.9, -1.75], [-1.75, 0.9, -1.25], 'r'),
        box([1.75, -0.9, -1.75], [2.5, 0.9, -1.25], 'r'),
        ...[[1, 1, -45], [-1, 1, 45], [1, -1, 45], [-1, -1, -45]].map(([x, y, turn]) =>
            box([x * 1.5 - 1, y * 1.5 - 0.375, -1.7], [x * 1.5 + 1, y * 1.5 + 0.375, -1.3], 'r', turned('z', turn))),
        box([-1.9, -0.25, -1.65], [1.9, 0.25, -1.35], 'm'),
        box([-0.25, -1.9, -1.6], [0.25, 1.9, -1.4], 'm'),
        box([-0.6, -0.6, -2], [0.6, 0.6, -1.2], 'G'),
        box([-0.5, -0.5, -1.25], [0.5, 0.5, 0], 'g'),
        box([-2.25, -1.5, -0.5], [2.25, 1.5, 0], 's'),
    ];

    // The arc a blade leaves: a crescent of steel, thick in the middle and thin at its ends, with a teal edge.
    const curve = (x, y, length, thick, turn, mat, more = {}) =>
        box([x - thick / 2, y - length / 2, -0.6], [x + thick / 2, y + length / 2, -0.15], mat, {...more, ...(turn ? turned('z', turn) : {})});
    items.follow_through = [
        curve(1.6, 0, 2.25, 1.5, 0, 'G'),
        curve(1.05, 1.75, 2, 1.1, 22.5, 'G'),
        curve(1.05, -1.75, 2, 1.1, -22.5, 'G'),
        curve(0, 3, 1.75, 0.75, 45, 'w'),
        curve(0, -3, 1.75, 0.75, -45, 'w'),
        curve(2.45, 0, 2.25, 0.5, 0, 't', glow),
        curve(1.8, 2.05, 2, 0.5, 22.5, 't', glow),
        curve(1.8, -2.05, 2, 0.5, -22.5, 't', glow),
        curve(0.45, 3.4, 1.5, 0.5, 45, 'T', glow),
        curve(0.45, -3.4, 1.5, 0.5, -45, 'T', glow),
        box([-2.25, 0.75, -0.5], [0, 1.1, -0.25], 'w'),
        box([-2.25, -1.1, -0.5], [0, -0.75, -0.25], 'w'),
    ];

    // A thermometer dial, the needle down in the blue.
    items.thermal_throttle = [
        box([-1.75, -0.25, -0.75], [1.75, 2.75, 0], 'g'),
        box([-1.5, 0, -0.7], [1.5, 2.5, -0.05], 's', turned('z', 45, [0, 1.25, -0.4])),
        box([-1.5, 0, -1], [1.5, 2.5, -0.75], 'w', {glow: true, art: {north: ['......', '.c..r.', 'cc....', '..cc..', '...kk.']}}),
        box([-0.5, -1.25, -0.75], [0.5, -0.25, -0.25], 'C'),
        box([-0.9, -2.75, -1], [0.9, -1.25, 0], 'c', {glow: true, art: {north: ['.C..', '.C..', '....']}}),
    ];

    // A gold key: a ring to hold, and a # for its bit.
    items.root_access = [
        box([-1.25, 2, -0.75], [1.25, 2.75, -0.25], 'y'),
        box([-1.25, 0.25, -0.75], [1.25, 1, -0.25], 'y'),
        box([-1.75, 0.75, -0.75], [-1, 2.25, -0.25], 'y'),
        box([1, 0.75, -0.75], [1.75, 2.25, -0.25], 'y'),
        box([-0.35, -2.25, -0.7], [0.35, 0.25, -0.3], 'Y', glow),
        box([-0.75, -3.75, -0.75], [-0.25, -1.75, -0.25], 'y'),
        box([0.25, -3.75, -0.75], [0.75, -1.75, -0.25], 'y'),
        box([-1.25, -2.5, -0.7], [1.25, -2, -0.3], 'y'),
        box([-1.25, -3.5, -0.7], [1.25, -3, -0.3], 'y'),
    ];

    // A brass pressure gauge with its needle in the red.
    items.under_load = [
        box([-2, -1.25, -0.75], [2, 1.75, 0], 'y'),
        box([-1.5, -1.75, -0.7], [1.5, 2.25, -0.05], 'o'),
        box([-1.5, -1.25, -1], [1.5, 1.75, -0.75], 'w', {glow: true, art: {north: ['rrr...', 'rr....', '.rk...', '..kk..', '...kk.', '......']}}),
        box([-0.25, 0, -1.25], [0.25, 0.5, -1], 'k'),
        box([-0.5, -2.75, -0.75], [0.5, -1.75, -0.25], 'g'),
        box([-1, -3.25, -1], [1, -2.75, 0], 's'),
        box([-2.25, -1, 0], [2.25, 1.5, 0.5], 's'),
    ];

    // A parcel, taped up in teal.
    items.package_manager = [
        box([-1.75, -1.5, -2.5], [1.75, 1.25, 0], 'o', {art: {north: ['.......', '.......', '.......', '.ww....', '.......']}}),
        box([-1.85, 1.25, -2.6], [1.85, 1.5, 0.1], 'b'),
        box([-0.35, -1.6, -2.65], [0.35, 1.6, 0.15], 't', glow),
        box([-1.9, -0.25, -2.6], [1.9, 0.25, 0.1], 't', glow),
        box([-1, 1.6, -1.5], [0, 2.1, -1], 't', {glow: true, ...turned('z', 22.5)}),
        box([0, 1.6, -1.5], [1, 2.1, -1], 't', {glow: true, ...turned('z', -22.5)}),
    ];

    // Legendary: a crown of jagged ice all round the head, tallest over the brow, the outer points leaning out.
    const shard = (x, z, h, mat, w = 1.25, lean = 0) => [
        box([x - w / 2, 1, z - w / 2], [x + w / 2, 1 + h * 0.6, z + w / 2], mat, {glow: true, ...(lean ? turned('z', lean, [x, 1, z]) : {})}),
        box([x - w / 4, 1 + h * 0.6, z - w / 4], [x + w / 4, 1 + h, z + w / 4], 'w', {glow: true, ...(lean ? turned('z', lean, [x, 1, z]) : {})}),
    ];
    items.deep_freeze = [
        box([-4.75, 0, -4.75], [4.75, 1.25, -4.1], 'c', glow),
        box([-4.75, 0, 4.1], [4.75, 1.25, 4.75], 'c', glow),
        box([-4.75, 0, -4.1], [-4.1, 1.25, 4.1], 'c', glow),
        box([4.1, 0, -4.1], [4.75, 1.25, 4.1], 'c', glow),
        ...shard(0, -4.4, 5.5, 'C', 1.75),
        ...shard(-2.25, -4.4, 2.5, 'c'), ...shard(2.25, -4.4, 2.5, 'c'),
        ...shard(-4.4, -4.4, 4.5, 'C', 1.5, 22.5), ...shard(4.4, -4.4, 4.5, 'C', 1.5, -22.5),
        ...shard(-4.4, 0, 3, 'c', 1.25, 22.5), ...shard(4.4, 0, 3, 'c', 1.25, -22.5),
        ...shard(-4.4, 4.4, 3.5, 'C', 1.25, 22.5), ...shard(4.4, 4.4, 3.5, 'C', 1.25, -22.5),
        ...shard(0, 4.4, 3, 'c'),
        box([-0.5, 0.1, -5.25], [0.5, 1.1, -4.75], 't', {glow: true, ...turned('z', 45, [0, 0.6, -5])}),
    ];

    // Legendary: a great coil on its foot, a lit ball on top and arcs thrown from it.
    const arc = (x0, x1, y0, y1, turn, mat = 'T') => box([x0, y0, -0.25], [x1, y1, 0.25], mat, {glow: true, ...turned('z', turn)});
    items.power_surge = [
        box([-2.25, -5, -2.25], [2.25, -4, 2.25], 's'),
        box([-0.75, -4, -0.75], [0.75, 1.5, 0.75], 'k'),
        ...[-3.5, -2.25, -1, 0.25].map(y => box([-1.6, y, -1.6], [1.6, y + 0.75, 1.6], 'y', {glow: true})),
        box([-1.25, 1.5, -1.25], [1.25, 4, 1.25], 't', {glow: true, art: {all: ['.....', '.TT..', '.Tw..', '.....', '.....']}}),
        box([-1.75, 2, -0.75], [1.75, 3.5, 0.75], 'T', glow),
        arc(1.75, 3.5, 2.75, 3.25, 45), arc(3, 3.5, 3.5, 5, -22.5, 'w'),
        arc(-3.5, -1.75, 2.25, 2.75, -22.5), arc(-4.25, -3, 1.5, 2, 45, 'w'),
        arc(-0.25, 0.25, 4, 5.25, 22.5), arc(0, 1.25, 5, 5.5, 45, 'w'),
        arc(1.5, 3, 0.75, 1.25, -45),
    ];

    // Legendary: a comet weight on the outside of each boot, point down and white hot, finned, the air streaming up off it.
    items.terminal_velocity = [
        // Legendary: a long heavy iron weight banded in gold, finned, with the air burning off above it. Slim, for the shin.
        box([-0.4, 1.5, -1], [0.4, 2.25, -0.25], 'G'),
        box([-0.75, 0.5, -1.25], [0.75, 1.5, 0], 's'),
        box([-1.25, -2.75, -1.5], [1.25, 0.5, 0], 's', {art: {north: ['.Y...', '.Y...', '.....', 'yyyyy', '.....', '.Y...']}}),
        box([-1.4, -0.25, -1.65], [1.4, 0.5, 0.1], 'y', glow),
        box([-1.4, -3, -1.65], [1.4, -2.25, 0.1], 'y', glow),
        box([-0.9, -3.75, -1.25], [0.9, -3, -0.25], 'a', glow),
        box([-0.45, -4.5, -1], [0.45, -3.75, -0.5], 'Y', glow),
        ...[-1, 1].map(n => box([n * 1.35 - 0.3, 0.25, -1], [n * 1.35 + 0.3, 3, -0.5], 'r', {glow: true, ...turned('z', -n * 22.5)})),
        box([-0.9, 2.5, -0.9], [-0.4, 4, -0.4], 'A', {glow: true, flat: true}),
        box([0.4, 2.75, -0.9], [0.9, 4.5, -0.4], 'A', {glow: true, flat: true}),
    ];

    // Legendary: one arrow, and beside it its ghost, a frame of the same shape.
    const arrow = (y, mat, edge, z) => [
        box([-3.5, y - 0.35, z - 0.3], [2.5, y + 0.35, z + 0.3], mat, glow),
        ...[[1.5, 1.6], [2.25, 1.15], [3, 0.7], [3.75, 0.3]].map(([x, h], i) =>
            box([x, y - h, z - 0.4], [x + 0.75, y + h, z + 0.4], i < 3 ? mat : edge, glow)),
        ...[-4, -3].flatMap(x => [
            box([x - 0.25, y + 0.15, z - 0.25], [x + 0.25, y + 1.6, z + 0.25], edge, {glow: true, ...turned('z', 45)}),
            box([x - 0.25, y - 1.6, z - 0.25], [x + 0.25, y - 0.15, z + 0.25], edge, {glow: true, ...turned('z', -45)}),
        ]),
    ];
    items.double_dispatch = [...arrow(1.75, 't', 'T', -0.5), ...arrow(-1.75, 'C', 'w', 0.25)];

    window.kcPilot = items;
})();
