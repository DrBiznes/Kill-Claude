// The first ten worn items in the new way (docs/m2b/items.md, "Worn on the body"). Loaded after kit.js, inside Blockbench.
// Units are player pixels around the pinned point: x to the wearer's right, y up, -z forward. A face's art is drawn as
// someone looking at that face sees it, so on the north face the wearer's right is on the left.
(() => {
    const box = (from, to, mat, more = {}) => ({from, to, mat, ...more});
    const glow = {glow: true};
    const turned = (axis, angle, origin) => ({turn: [axis, angle, origin]});

    // A square ring round a limb; half is its inside.
    const ring = (half, y0, y1, thick, mat, more = {}) => {
        const a = half + thick;
        return [box([-a, y0, -a], [a, y1, -half], mat, more), box([-a, y0, half], [a, y1, a], mat, more),
            box([-a, y0, -half], [-half, y1, half], mat, more), box([half, y0, -half], [a, y1, half], mat, more)];
    };

    // Rows of one colour from the top of a face to its bottom, for fire and light.
    const bands = (letters) => (W, H) => Array.from({length: H}, (_, y) => letters[Math.floor(y * letters.length / H)].repeat(W));
    const fire = (letters) => ({glow: true, flat: true, art: {all: bands(letters)}});

    const items = {};

    // A monitor with a lot of empty space, standing on the head.
    items.headroom = [
        box([-2, 0, -1.5], [2, 0.5, 1.5], 's'),
        box([-0.75, 0.5, -0.25], [0.75, 2, 0.75], 'g'),
        box([-3.5, 1.5, -0.5], [3.5, 6.5, 0.5], 'G', {art: {south: ['', '', '..ssssssss..', '', '..ssssssss..', '', '..ssssssss..'].map(r => r.padEnd(14, '.'))}}),
        box([-3, 2.5, -0.75], [3, 6, -0.5], 'n', {glow: true, flat: true, art: {north: [
            'xxxxxxxxxxxx',
            'xcnnnnnnnnnn',
            'xnnnnnnnnnnn',
            'xnnnnnnnnnnn',
            'xnnnnnnnnnnn',
            'xnnnnnnnttnn',
            'xtTnnnnnnnnn']}}),
        box([-3.5, 6, -1], [3.5, 6.5, -0.5], 'G'),
        box([-3.5, 1.5, -1], [3.5, 2.5, -0.5], 'W', {art: {north: ['..............', '.gg.gg........']}}),
        box([-3.5, 2.5, -1], [-3, 6, -0.5], 'G'),
        box([3, 2.5, -1], [3.5, 6, -0.5], 'G'),
        box([2, 1.75, -1.25], [2.5, 2.25, -1], 't', glow),
        box([-2.5, 2, 0.5], [2.5, 5.5, 1.5], 'g', {art: {south: ['..........', '.SSSSSSSS.', '..........', '.SSSSSSSS.', '..........', '.SSSSSSSS.']}}),
        box([-1.5, 2.5, 1.5], [1.5, 4.5, 2], 's'),
    ];

    // A red lens over the left eye, with the circuit's steps running back to a chip on the temple.
    items.critical_path = [
        // Legendary: a great lens in its housing over one eye, a flare across it, on a long arm back to a lit box by the ear.
        box([-1.25, 1.75, -1], [1.25, 2.5, 0], 'k'),
        box([-1.25, -2.5, -1], [1.25, -1.75, 0], 'k'),
        box([1.75, -1.25, -1], [2.5, 1.25, 0], 'k'),
        box([-2.5, -1.25, -1], [-1.75, 1.25, 0], 'k'),
        ...[[-1, 1], [1, 1], [-1, -1], [1, -1]].map(([x, y]) => box([x * 1.5 - 0.5, y * 1.5 - 0.5, -0.95], [x * 1.5 + 0.5, y * 1.5 + 0.5, -0.05], 'S')),
        box([-1.75, -1.75, -0.6], [1.75, 1.75, -0.35], 'r', {glow: true, flat: true, art: {north: [
            'mrrrrrm', 'rrrrrrr', 'rrwwRrr', 'rrwRrrr', 'rrRrrrr', 'rrrrrrr', 'mrrrrrm']}}),
        box([-0.5, -0.5, -0.9], [0.5, 0.5, -0.6], 'R', glow),
        box([-0.2, -0.2, -1.1], [0.2, 0.2, -0.9], 'w', glow),
        box([2.5, -0.25, -0.75], [3.75, 0.25, -0.25], 'R', glow),
        box([-3.5, -0.25, -0.75], [-2.5, 0.25, -0.25], 'R', glow),
        box([-0.25, 2.5, -0.75], [0.25, 3.75, -0.25], 'R', glow),
        box([1.6, 2.1, -0.7], [3.4, 2.5, -0.3], 'w', {glow: true, ...turned('z', 45, [2, 2.3, -0.5])}),
        box([-3, 0.5, -0.75], [-2.25, 1.25, 7], 'd', {art: {west: ['tttttttttttt.']}}),
        box([-3.5, -0.25, 5], [-2.25, 2.25, 8], 'g', {art: {west: ['......', '.tttt.', '.tTTt.', '.tttt.', '......']}}),
        box([-3.25, 2.25, 6], [-2.75, 3.5, 6.5], 's'),
        box([-3.4, 3.5, 5.85], [-2.6, 4.1, 6.65], 't', glow),
    ];

    // A hook on a short dark cable: the hook is the object, big enough to read from behind.
    items.webhook = [
        box([-0.5, 1.5, -0.75], [0.5, 2.5, -0.25], 'k'),
        box([-1, 0.75, -0.9], [0.5, 1.75, -0.1], 'G', {art: {north: ['...', '.s.']}}),
        box([-0.75, -1.25, -0.9], [0.25, 0.75, -0.1], 't', glow),
        box([-0.5, -2, -0.85], [0.5, -1, -0.15], 't', {glow: true, ...turned('z', 45)}),
        box([0, -2.25, -0.9], [1.25, -1.25, -0.1], 't', glow),
        box([0.75, -2, -0.85], [1.75, -1, -0.15], 't', {glow: true, ...turned('z', 45)}),
        box([1, -1.25, -0.9], [2, 0.25, -0.1], 't', glow),
        box([1.25, 0.25, -0.75], [1.75, 0.75, -0.25], 'T', glow),
        box([0.5, -0.5, -0.75], [1.25, 0, -0.25], 'T', {glow: true, ...turned('z', -45, [1.1, -0.25, -0.5])}),
    ];

    // A boot band is a cuff that hugs the outer side of the shin, its ends turned round to the front and the back. A whole
    // ring ran into the other boot's and into everything on the front and back of both legs. side: 1 is the right leg.
    const cuff = (side, mat, dot) => {
        const x = (a, b) => side > 0 ? [a, b] : [-b, -a];
        const part = (x0, x1, z0, z1, more) => box([x(x0, x1)[0], -0.4, z0], [x(x0, x1)[1], 0.35, z1], mat, more);
        const ticks = {art: {sides: (W) => [Array.from({length: W}, (_, i) => i % 4 === 2 ? dot : '.').join('')]}};
        return [part(2, 2.5, -2.5, 2.5, ticks), part(1.25, 2, -2.5, -2, ticks), part(1.25, 2, 2, 2.5, ticks)];
    };

    // A gold cuff with a fire on it.
    items.warm_boot_band = [
        ...cuff(1, 'y', 'a'),
        box([2.5, -0.4, -1.25], [2.9, 0.35, 1.25], 'o'),
        box([2.4, 0, -1], [3.25, 0.9, 1], 'a', fire('ay')),
        box([2.6, 0.75, -0.75], [3.1, 1.35, 0.25], 'a', {...fire('ra'), ...turned('x', 22.5)}),
        box([2.65, 1.2, -0.25], [3.05, 1.75, 0.25], 'r', {...fire('ra'), ...turned('x', 22.5)}),
        box([2.6, 0.6, 0.6], [3.05, 1.4, 1.1], 'a', {...fire('ray'), ...turned('x', 22.5)}),
        box([3.2, -0.2, -0.6], [3.5, 0.75, 0.4], 'Y', fire('yY')),
        box([3.15, 0.75, -0.4], [3.4, 1.15, 0.1], 'y', fire('y')),
    ];

    // Its cold twin: a steel cuff with a crystal of ice and two shards.
    items.cold_boot_band = [
        ...cuff(-1, 'G', 'c'),
        box([-2.9, -0.4, -1.25], [-2.5, 0.35, 1.25], 's'),
        box([-3.5, -0.25, -0.5], [-2.75, 0.9, 0.5], 'C', {art: {west: ['.w', '.w', 'c.']}}),
        box([-3.35, 0.6, -0.35], [-2.85, 1.2, 0.35], 'C', {art: {all: ['w.', '..']}, ...turned('x', 45)}),
        box([-3.4, -0.1, -1.25], [-2.8, 0.85, -0.65], 'c', turned('x', -22.5)),
        box([-3.4, -0.1, 0.65], [-2.8, 0.75, 1.25], 'c', turned('x', 22.5)),
        box([-3.75, -0.25, -0.25], [-3.5, 0.5, 0.25], 'w', glow),
    ];

    // Three thoughts, each bigger than the one before, with a spark jumping between them.
    const thought = ([x, y, z], r, more = {}) => [
        box([x - r, y - r + 0.5, z - r + 0.5], [x + r, y + r - 0.5, z + r - 0.5], 'w', more),
        box([x - r + 0.5, y - r, z - r + 0.5], [x + r - 0.5, y + r, z + r - 0.5], 'w'),
        box([x - r + 0.5, y - r + 0.5, z - r], [x + r - 0.5, y + r - 0.5, z + r], 'w', more),
    ];
    items.chain_of_thought = [
        box([-0.75, 0, -0.75], [0.75, 1.5, 0.75], 'w'),
        ...thought([1.5, 3, 0.75], 1.25),
        ...thought([3.25, 5.75, 1.5], 1.75, {art: {south: ['.....', '.....', 't.t.t'], north: ['.....', '.....', 't.t.t']}}),
        box([0.2, 1.1, 0.1], [0.7, 2.1, 0.6], 't', {glow: true, ...turned('z', -45)}),
        box([0.5, 1.45, 0.1], [1, 1.95, 0.6], 'T', glow),
        box([1.9, 3.7, 0.9], [2.4, 4.7, 1.4], 't', {glow: true, ...turned('z', -45)}),
        box([2.2, 4.05, 0.9], [2.7, 4.55, 1.4], 'T', glow),
    ];

    // A round bomb on the chest, its fuse lit, with the burst it makes behind it.
    items.blast_radius = [
        // Legendary: a great banded bomb with its fuse alight, and the reach of the blast flaring out round it.
        box([-2.5, -1.75, -2.75], [2.5, 1.75, -0.25], 'k'),
        box([-1.75, -2.5, -2.75], [1.75, 2.5, -0.25], 'k'),
        box([-1.75, -1.75, -3.25], [1.75, 1.75, 0], 'k', {art: {north: ['ggs....', 'gs.....', 's......', '.......', '.......', '......x', '.....xx']}}),
        box([-2.65, -0.5, -2.9], [2.65, 0.5, -0.2], 'y', glow),
        box([-1.9, -1.9, -3.35], [1.9, -1.4, -2.9], 'o'),
        box([-4.25, -0.3, -0.45], [4.25, 0.3, -0.05], 'a', {glow: true, ...turned('z', 45)}),
        box([-4.25, -0.3, -0.4], [4.25, 0.3, 0], 'a', {glow: true, ...turned('z', -45)}),
        box([-1.25, 2.5, -2.25], [0.25, 3.25, -0.75], 'g'),
        box([-0.85, 3.25, -1.75], [-0.25, 4, -1.25], 'b'),
        box([-1.75, 3.75, -1.75], [-0.75, 4.35, -1.25], 'b', turned('z', -22.5, [-0.75, 4, -1.5])),
        box([-2.9, 3.7, -1.8], [-1.4, 5.2, -1.3], 'a', glow),
        box([-2.9, 3.7, -1.85], [-1.4, 5.2, -1.35], 'y', {glow: true, ...turned('z', 45)}),
        box([-2.5, 4.1, -2], [-1.8, 4.8, -1.85], 'w', glow),
    ];

    // A ring on one finger: a band a pixel wide, barely proud of the hand, and the blue stone that is what you see.
    items.checksum_ring = [
        box([-0.75, -0.25, -2.5], [0.75, 0.25, -2.25], 'G', {art: {north: ['s.s']}}),
        box([-0.5, -0.5, -2.75], [0.5, 0.5, -2.5], 's'),
        box([-0.5, -0.5, -3], [0.5, 0.5, -2.7], 'c', {glow: true, flat: true, art: {north: ['Cc', 'cn']}, ...turned('z', 45)}),
        box([-0.25, 0, -3.1], [0.25, 0.5, -3], 'C', glow),
    ];

    // A jointed tail that comes round on itself: its arrow points back at the one who wears it. Out behind is -z. Steel, with
    // teal only at the joints and the arrow: it is an Uncommon and leaves the bright things to the better ones.
    const joint = (z, y, r) => box([-r, y - r, z - 0.25], [r, y + r, z + 0.25], 't', glow);
    // One link along a line in the (z, y) plane; slopes are what the format allows: 0, 22.5, 45 and straight up.
    const link = (z0, y0, z1, y1, r, mat) => {
        const dz = z1 - z0, dy = y1 - y0, z = (z0 + z1) / 2, y = (y0 + y1) / 2;
        if (dz === 0) return box([-r, y - Math.abs(dy) / 2, z - r], [r, y + Math.abs(dy) / 2, z + r], mat);
        const length = Math.round(Math.hypot(dz, dy) * 4) / 4, raw = Math.round(Math.atan2(dy, -dz) * 180 / Math.PI / 22.5) * 22.5, angle = ((raw + 270) % 180) - 90;
        return box([-r, y - r, z - length / 2], [r, y + r, z + length / 2], mat, angle ? turned('x', angle) : {});
    };
    items.tail_call = [
        box([-1.25, -1, -0.5], [1.25, 1, 0], 's', {art: {north: ['.....', '.ggg.', '.....']}}),
        link(-0.25, 0, -1.75, -1.5, 0.55, 'g'),
        joint(-1.75, -1.5, 0.7),
        link(-1.75, -1.5, -3.75, -2.5, 0.5, 's'),
        joint(-3.75, -2.5, 0.65),
        link(-3.75, -2.5, -5.25, -2.5, 0.5, 'g'),
        joint(-5.25, -2.5, 0.6),
        link(-5.25, -2.5, -6.5, -1.25, 0.45, 's'),
        joint(-6.5, -1.25, 0.55),
        link(-6.5, -1.25, -6.5, 0.75, 0.4, 'g'),
        joint(-6.5, 0.75, 0.5),
        link(-6.5, 0.75, -5.25, 2, 0.4, 's'),
        joint(-5.25, 2, 0.5),
        link(-5.25, 2, -4.5, 2, 0.3, 'g'),
        box([-1.25, 1.25, -4.75], [1.25, 2.75, -4.25], 't', glow),
        box([-0.75, 1.5, -4.25], [0.75, 2.5, -3.75], 't', glow),
        box([-0.35, 1.75, -3.75], [0.35, 2.25, -3.25], 'T', glow),
    ];

    // A lightning bolt clipped to the outside of the boot.
    items.low_latency = [
        box([-0.5, 0.1, -0.75], [1, 2.7, 0], 'y', {glow: true, flat: true, art: {north: ['YYy', 'Yyy', 'Yyy', 'Yyy', 'yyy']}, ...turned('z', 22.5)}),
        box([-1.5, -0.4, -0.8], [1.25, 0.6, -0.05], 'y', {glow: true, flat: true, art: {north: ['YYYYYY', 'yyyyoo']}}),
        box([-0.95, -1.6, -0.75], [0.3, 0, 0], 'y', {glow: true, flat: true, art: {north: ['Yyy', 'Yyy', 'yyo']}, ...turned('z', 22.5)}),
        box([-0.3, -2.4, -0.7], [0.45, -1.4, -0.05], 'y', {glow: true, ...turned('z', 22.5)}),
        box([0.2, -2.8, -0.65], [0.7, -2.2, -0.1], 'o', turned('z', 22.5)),
        box([-1.15, 2.4, -0.7], [0.1, 2.9, -0.05], 'Y', glow),
    ];

    // Thin cards get depth and a painted edge.
    items.low_latency = window.kcWorn.card(items.low_latency, 2.2, 'B', true);

    window.kcPilot = items;
})();
