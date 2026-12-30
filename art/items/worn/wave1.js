// The first fourteen new passives of Items 2.0 (docs/m2b/items.md, "Worn on the body"). Loaded after kit.js, like pilot.js:
// node art/items/worn/kit_node.js wave1.js. Units are player pixels around the pinned point: x to the wearer's right,
// y up, -z forward. A piece that lies against the body has its back on z = 0.
(() => {
    const box = (from, to, mat, more = {}) => ({from, to, mat, ...more});
    const glow = {glow: true};
    const turned = (axis, angle, origin) => ({turn: [axis, angle, origin]});
    const bands = (letters) => (W, H) => Array.from({length: H}, (_, y) => letters[Math.floor(y * letters.length / H)].repeat(W));
    const stripes = (on, off) => (W, H) => Array.from({length: H}, () => Array.from({length: W}, (_, x) => x % 3 === 1 ? on : off).join(''));

    const items = {};

    // A heat sink, red hot from the bottom up, with the air shimmering over it.
    items.overheat = [
        box([-1.75, -2, -0.5], [1.75, 1.5, 0], 'S'),
        ...[-1.75, -0.75, 0.25, 1.25].map(x => box([x, -1.75, -1.75], [x + 0.5, 1.5, -0.5], 'r',
            {glow: true, flat: true, art: {all: bands('mmrray')}})),
        box([-1.75, -2.25, -1], [1.75, -1.75, 0], 'k'),
        box([-1.25, 1.75, -1.25], [-0.75, 2.5, -0.75], 'a', {glow: true, ...turned('z', 22.5)}),
        box([0.25, 2.25, -1.25], [0.75, 3, -0.75], 'A', {glow: true, ...turned('z', -22.5)}),
        box([1, 1.75, -1], [1.5, 2.25, -0.5], 'y', glow),
    ];

    // A first-place rosette with its two tails.
    items.first_impression = [
        box([-1.5, -0.25, -0.5], [1.5, 2.25, 0], 'y'),
        box([-1.25, -0.25, -0.45], [1.25, 2.25, -0.05], 'o', turned('z', 45)),
        box([-1, 0, -0.75], [1, 2, -0.5], 'Y', {art: {north: ['.BB.', '..B.', '..B.', '.BBB']}}),
        box([-1.25, -2.25, -0.35], [-0.25, 0, -0.1], 'r', turned('z', -22.5)),
        box([0.25, -2.25, -0.3], [1.25, 0, -0.05], 'r', turned('z', 22.5)),
    ];

    // A Leyden jar: a glass with a foil foot, a rod with a knob, and teal sparks leaving it.
    items.static_charge = [
        box([-1, -2.25, -1.75], [1, -0.5, -0.25], 'y', {art: {north: ['.Y..', '.Y..', '....', 'oooo']}}),
        box([-1, -0.5, -1.75], [1, 1, -0.25], 'C', {art: {north: ['.w..', '.wT.', '.T..']}}),
        box([-0.75, 1, -1.5], [0.75, 1.5, -0.5], 'b'),
        box([-0.25, 1.5, -1.25], [0.25, 2.25, -0.75], 'o'),
        box([-0.5, 2.25, -1.5], [0.5, 3.25, -0.5], 'y'),
        box([0.75, 2.25, -1.25], [2, 2.75, -0.75], 't', {glow: true, ...turned('z', 45)}),
        box([-2, 2, -1.25], [-0.75, 2.5, -0.75], 't', {glow: true, ...turned('z', -22.5)}),
        box([-0.25, 3.5, -1.25], [0.25, 4.25, -0.75], 'T', glow),
    ];

    // A clapper board gone frosty, its stick open.
    items.frost_byte = [
        box([-2, -2, -0.75], [2, 0.75, 0], 'n', {art: {north: ['CCCCCCCC', '.wwwww..', '........', '.www.ww.', '........']}}),
        box([-2, 0.75, -0.85], [2, 1.5, -0.1], 'k', {art: {north: stripes('w', 'k')}}),
        box([-2, 1.6, -0.8], [2, 2.35, -0.15], 'k', {art: {north: stripes('w', 'k')}, ...turned('z', -22.5, [2, 1.6, -0.5])}),
        box([1.25, -2.5, -1], [2.25, -1.5, -0.5], 'C', turned('z', 45)),
        box([-2.25, -0.25, -1], [-1.75, 0.5, -0.5], 'w', turned('z', 45)),
        box([0.5, -2.75, -0.75], [1, -2, -0.25], 'C'),
        box([-1.25, -2.5, -0.75], [-0.75, -2, -0.25], 'w'),
    ];

    // A gold memory chip with a heart on it.
    items.heap_space = [
        box([-1.75, -1.75, -0.6], [1.75, 1.75, 0], 'y'),
        box([-1.25, -1.25, -0.9], [1.25, 1.25, -0.6], 'k', {art: {north: ['.r.r.', 'rRrrr', 'rrrrr', '.rrr.', '..r..']}}),
        ...[-1.25, -0.25, 0.75].flatMap(x => [box([x, 1.75, -0.4], [x + 0.5, 2.25, -0.1], 'G'), box([x, -2.25, -0.4], [x + 0.5, -1.75, -0.1], 'G')]),
    ];

    // A save flag on its pole, strapped to the back and standing over the shoulder.
    items.checkpoint = [
        // A little flag planted: thick pole, gold knob, teal pennant.
        box([-1.75, -2.25, -1.25], [0, -1.5, 0], 'b'),
        box([-1.25, -1.5, -1], [-0.5, 1.5, -0.25], 'G'),
        box([-1.4, 1.5, -1.15], [-0.35, 2.25, -0.1], 'y'),
        box([-0.5, -0.25, -1], [1, 1.5, -0.25], 't', {glow: true, art: {sides: ['...', '.T.', 'TTT']}}),
        box([1, 0.25, -1], [1.75, 1, -0.25], 't', glow),
    ];

    // A test tube that passed: green in the bottom, a green tick before it.
    items.unit_test = [
        box([-0.75, -1.75, -1.5], [0.75, 0.25, -0.25], 'l', {glow: true, art: {north: ['...', '.L.', '...', '.L.']}}),
        box([-0.5, -2.25, -1.25], [0.5, -1.75, -0.5], 'e'),
        box([-0.75, 0.25, -1.5], [0.75, 2.25, -0.25], 'C', {art: {north: ['w..', 'w..', 'w..', '...']}}),
        box([-1, 2.25, -1.75], [1, 2.75, 0], 'w'),
        box([-0.5, 2.75, -1.25], [0.5, 3.5, -0.5], 'b'),
        box([-0.6, -0.9, -2.1], [1, -0.3, -1.75], 'L', {glow: true, ...turned('z', -45)}),
        box([0.2, -0.25, -2.15], [2.6, 0.35, -1.8], 'L', {glow: true, ...turned('z', 45)}),
    ];

    // A small bin with a ribbed side and a drop of red on it.
    items.mark_sweep = [
        box([-1.5, -0.5, -2], [1.5, 1.75, 0], 'g', {art: {north: stripes('s', '.')}}),
        box([-1.25, -2.25, -1.75], [1.25, -0.5, -0.25], 'g', {art: {north: stripes('s', '.')}}),
        box([-1.75, 1.75, -2.25], [1.75, 2.25, 0], 's'),
        box([-0.5, 2.25, -1.25], [0.5, 2.75, -0.75], 'S'),
        box([-0.5, -0.5, -2.35], [0.5, 0.5, -2], 'r', {glow: true, flat: true, art: {north: ['Rr', 'rr']}}),
        box([-0.35, 0, -2.3], [0.35, 0.7, -2.05], 'r', {glow: true, flat: true, ...turned('z', 45)}),
    ];

    // A shell: a brass foot, an orange body with the sign of a blast, a stepped nose.
    items.payload = [
        box([-1.25, -3, -2], [1.25, -2, 0], 'y'),
        box([-1, -2, -1.75], [1, 1.25, -0.25], 'a', {art: {north: ['....', '.Y..', '.YY.', 'YwwY', '.YY.', '..Y.', '....']}}),
        box([-1.25, -1.9, -2], [1.25, -1.5, 0], 'k'),
        box([-1.25, 0.75, -2], [1.25, 1.25, 0], 'k'),
        box([-0.75, 1.25, -1.5], [0.75, 2.25, -0.5], 'q'),
        box([-0.5, 2.25, -1.25], [0.5, 3, -0.75], 'r'),
    ];

    // A little table on a spring, with a teal mark to say which way it sends you.
    items.jump_table = [
        box([-2.5, 1.25, -2], [2.5, 2, 0], 'o', {art: {up: ['..........', '.tttttttt.', '..........', '..........']}}),
        box([-2.25, -1.5, -0.5], [-1.75, 1.25, 0], 'B'),
        box([1.75, -1.5, -0.5], [2.25, 1.25, 0], 'B'),
        box([-0.75, 0.55, -1.5], [0.75, 1.05, -0.25], 'G', turned('z', 22.5)),
        box([-0.75, -0.15, -1.5], [0.75, 0.35, -0.25], 'g', turned('z', -22.5)),
        box([-0.75, -0.85, -1.5], [0.75, -0.35, -0.25], 'G', turned('z', 22.5)),
        box([-1.25, -1.75, -1.75], [1.25, -1.25, 0], 's'),
        box([-1, 2, -1.5], [1, 2.25, -0.5], 't', glow),
    ];

    // A teal boomerang with a grip at its elbow: it comes back for the next one.
    items.return_call = [
        box([-0.9, -0.9, -0.85], [0.9, 0.9, -0.1], 't', {glow: true, ...turned('z', 45)}),
        box([-3.25, 0, -0.75], [0, 1.25, -0.2], 't', {glow: true, ...turned('z', -45, [0, 0.6, -0.5])}),
        box([0, 0, -0.75], [3.25, 1.25, -0.2], 't', {glow: true, ...turned('z', 45, [0, 0.6, -0.5])}),
        box([-2.5, 1.5, -0.9], [-1.75, 2.75, -0.05], 'G', turned('z', 45)),
        box([1.75, 1.5, -0.9], [2.5, 2.75, -0.05], 'G', turned('z', -45)),
        box([-2.9, 2.3, -0.8], [-2.15, 2.95, -0.15], 'T', glow),
        box([2.15, 2.3, -0.8], [2.9, 2.95, -0.15], 'T', glow),
    ];

    // A balance: a gold beam on a post, a pan hung from each end, a spark over each.
    items.load_balancer = [
        box([-0.25, -2.5, -0.75], [0.25, 1.75, -0.25], 'y'),
        box([-1.25, -3, -1.25], [1.25, -2.5, 0.25], 'o'),
        box([-3.25, 1.25, -0.75], [3.25, 1.75, -0.25], 'y'),
        box([-0.5, 1.75, -0.9], [0.5, 2.75, -0.1], 'Y', glow),
        ...[-3, 3].flatMap(x => [
            box([x - 0.25, -0.5, -0.65], [x + 0.25, 1.25, -0.35], 'G'),
            box([x - 1, -1, -1.25], [x + 1, -0.5, 0.25], 'y'),
            box([x - 0.6, -1.4, -0.9], [x + 0.6, -1, -0.1], 'o'),
            box([x - 0.35, -0.35, -0.85], [x + 0.35, 0.35, -0.15], 't', {glow: true, ...turned('z', 45, [x, 0, -0.5])}),
        ]),
    ];

    // The handle to pull when it has all gone wrong, in its hazard housing.
    items.exception_handler = [
        box([-1.75, -2.25, -0.5], [1.75, 2.25, 0], 'k'),
        box([-1.75, 1.25, -0.75], [1.75, 2.25, -0.5], 'y', {art: {north: (W, H) => Array.from({length: H}, (_, y) => Array.from({length: W}, (_, x) => (x + y) % 4 < 2 ? 'k' : 'y').join(''))}}),
        box([-1.25, -1.75, -0.75], [1.25, 0.75, -0.5], 'w'),
        box([-0.5, -1.25, -1.5], [0.5, 0.25, -0.75], 'm'),
        box([-1.75, -0.75, -2.25], [1.75, 0.25, -1.5], 'r', {glow: true, art: {north: ['RRRRRRR', 'rrrrrrr']}}),
        box([-2.1, -0.9, -2.35], [-1.75, 0.4, -1.4], 'm'),
        box([1.75, -0.9, -2.35], [2.1, 0.4, -1.4], 'm'),
    ];

    // A stopwatch with wings.
    items.hang_time = [
        box([-1.5, -1.5, -1], [1.5, 1.5, 0], 'y'),
        box([-1.25, -1.25, -0.95], [1.25, 1.25, -0.05], 'o', turned('z', 45)),
        box([-1.25, -1.25, -1.25], [1.25, 1.25, -1], 'w', {glow: true, art: {north: ['..k..', '..t..', '..ttk', '.....', '..k..']}}),
        box([-0.5, 1.75, -0.75], [0.5, 2.25, -0.25], 'G'),
        box([-0.75, 2.25, -1], [0.75, 2.75, 0], 'y'),
        ...[-1, 1].flatMap(s => {
            const x = (a, b) => s > 0 ? [a, b] : [-b, -a];
            const feather = (a, b, y0, y1, mat, lift) => box([x(a, b)[0], y0, -0.6], [x(a, b)[1], y1, -0.25], mat,
                {glow: true, ...turned('z', s * lift, [s * a, (y0 + y1) / 2, -0.4])});
            return [feather(1.5, 4, 0.5, 1.25, 'w', 22.5), feather(1.5, 3.5, -0.25, 0.5, 'C', 0), feather(1.5, 2.75, -1, -0.25, 'w', -22.5)];
        }),
    ];

    // Thin cards get depth and a painted edge.
    items.first_impression = window.kcWorn.card(items.first_impression, 2, 'B');
    items.heap_space = window.kcWorn.card(items.heap_space, 1.7, 'B');
    items.frost_byte = window.kcWorn.card(items.frost_byte, 2.2, 'x');

    window.kcPilot = items;
})();
