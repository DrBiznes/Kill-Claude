// The third batch of old passives made again (docs/m2b/items.md, "Worn on the body"): Uncommons and Commons, small and
// quiet. Those whose item goes off keep what it goes off from in the middle of the model, where effects start. Loaded
// after kit.js: node art/items/worn/kit_node.js remake3.js. Units are player pixels around the pinned point: x to the
// wearer's right, y up, -z forward.
(() => {
    const box = (from, to, mat, more = {}) => ({from, to, mat, ...more});
    const glow = {glow: true};
    const turned = (axis, angle, origin) => ({turn: [axis, angle, origin]});
    const lit = (axis, angle, origin) => ({glow: true, ...(angle ? turned(axis, angle, origin) : {})});

    const items = {};

    // Uncommon: a jumper wire arcing over a gap, its arrow coming down on the far side.
    items.skip_connection = [
        box([-2, -1.75, -0.9], [-1, -0.5, 0], 'a'),
        box([1, -1.75, -0.9], [2, -0.5, 0], 'a'),
        box([-0.4, -1.75, -0.7], [0.4, -0.75, 0], 's'),
        box([-1.75, -0.5, -0.75], [-1.25, 0.9, -0.25], 't', glow),
        box([-1.25, 0.9, -0.75], [1.25, 1.4, -0.25], 't', glow),
        box([1.25, 0, -0.75], [1.75, 0.9, -0.25], 't', glow),
        box([0.75, -0.25, -0.8], [2.25, 0.25, -0.2], 'T', glow),
    ];

    // Uncommon: a cloud held in the air between two bars.
    items.air_gap = [
        box([-2.25, 1.25, -1], [2.25, 2, 0], 'G'),
        box([-2.25, -2, -1], [2.25, -1.25, 0], 'G'),
        box([-1.75, -0.6, -1.1], [1.75, 0.3, 0], 'w', glow),
        box([-1, 0.3, -1], [0.5, 0.8, -0.1], 'w', glow),
    ];

    // Uncommon: the Tab key. The bolt leaves from the arrow in its middle.
    items.autocomplete = [
        box([-2.25, -1.75, -0.6], [2.25, 1.75, 0], 'g'),
        box([-2, -1.25, -1], [2, 1.5, -0.6], 'G'),
        box([-1.5, -0.25, -1.3], [0.75, 0.25, -1], 'k'),
        box([-0.5, -0.5, -1.5], [0.5, 0.5, -1.2], 't', glow),
        box([0.5, -0.75, -1.3], [1, 0.75, -1], 'k'),
        box([1.25, -0.9, -1.3], [1.6, 0.9, -1], 'k'),
    ];

    // Uncommon: a wrist plate with a small flame standing on it.
    items.firewall_bracelet = [
        box([-2, -2, -0.6], [2, -0.75, 0], 'o'),
        box([-2.2, -1.6, -0.75], [2.2, -1.15, -0.2], 'W'),
        box([-1.25, -0.75, -0.75], [1.25, 0.5, -0.1], 'a', glow),
        box([-0.75, 0.5, -0.7], [0.75, 1.5, -0.15], 'a', glow),
        box([-0.25, 1.5, -0.65], [0.5, 2.25, -0.2], 'A', glow),
        box([-0.5, -0.5, -0.95], [0.5, 0.75, -0.7], 'Y', glow),
    ];

    // Common: three error sheets, one behind the next. The mark goes off from the red line in the middle.
    items.stack_trace = [
        box([-0.75, 0, -0.4], [2, 2, 0], 'W'),
        box([-1.4, -0.75, -0.75], [1.35, 1.25, -0.4], 'G'),
        box([-2, -1.75, -1.1], [1, 0.5, -0.75], 'w'),
        box([-1.6, -0.5, -1.35], [0.4, 0, -1.1], 'r', glow),
        box([-1.6, -1.25, -1.2], [0, -0.9, -1.1], 's'),
    ];

    // Uncommon: a chart going up in flames: three bars, the flame over the tall middle one.
    items.burn_rate = [
        box([-2.25, -2.25, -0.75], [2.25, -1.75, 0], 'G'),
        box([-2.25, -1.75, -0.6], [-1.75, 1, 0], 'G'),
        box([-1.5, -1.75, -0.8], [-0.7, -0.5, -0.1], 'r'),
        box([-0.45, -1.75, -0.85], [0.45, 0.5, -0.1], 'r'),
        box([0.7, -1.75, -0.8], [1.5, -0.1, -0.1], 'r'),
        box([-0.6, 0.5, -1], [0.6, 1.5, -0.1], 'a', glow),
        box([-0.25, 1.5, -0.8], [0.35, 2.25, -0.2], 'A', glow),
        box([-0.3, 0.6, -1.2], [0.3, 1.1, -1], 'Y', glow),
    ];

    // Uncommon: the report itself, a page with the bug on it.
    items.bug_report = [
        box([-1.75, -2.25, -0.5], [1.75, 2.25, 0], 'w'),
        box([0.75, 1.25, -0.75], [1.75, 2.25, -0.5], 'W'),
        box([-1.25, 1.25, -0.6], [0.25, 1.75, -0.5], 's'),
        box([-0.75, -1.25, -0.9], [0.75, 0.25, -0.5], 'r'),
        box([-0.4, 0.25, -0.8], [0.4, 0.75, -0.5], 'k'),
        ...[-1, -0.3].flatMap(y => [box([-1.25, y, -0.65], [-0.75, y + 0.25, -0.5], 'k'), box([0.75, y, -0.65], [1.25, y + 0.25, -0.5], 'k')]),
    ];

    // Common: a round arrow going again, and the round it saves in the middle.
    items.retry = [
        box([-1.25, 1.25, -0.6], [1.25, 1.85, 0], 'l'),
        box([-1.85, -1.25, -0.6], [-1.25, 1.25, 0], 'l'),
        box([-1.25, -1.85, -0.6], [1.25, -1.25, 0], 'e'),
        box([1.25, -1.25, -0.6], [1.85, 0, 0], 'e'),
        box([1, 0.4, -0.7], [2.1, 1.25, 0.1], 'L'),
        box([-0.4, -0.75, -1], [0.4, 0.4, -0.2], 'y'),
        box([-0.25, 0.4, -0.9], [0.25, 0.85, -0.3], 'o'),
    ];

    // Uncommon: a red heart on its chain.
    items.heartbeat_pendant = [
        box([-1.25, 1, -0.4], [-0.75, 2.25, 0], 'G', turned('z', 22.5, [-1, 1.5, -0.2])),
        box([0.75, 1, -0.4], [1.25, 2.25, 0], 'G', turned('z', -22.5, [1, 1.5, -0.2])),
        box([-1.75, -0.25, -1], [-0.1, 1.25, 0], 'r', glow),
        box([0.1, -0.25, -1], [1.75, 1.25, 0], 'r', glow),
        box([-1.25, -1, -1], [1.25, 0.25, 0], 'r'),
        box([-0.6, -1.75, -0.95], [0.6, -1, -0.05], 'r'),
        box([-1.35, 0.5, -1.2], [-0.75, 1, -1], 'R', glow),
    ];

    // Uncommon: a four-leafed clover growing from a gold seed.
    items.lucky_seed = [
        ...[[-1.5, 0.5], [0.1, 0.5], [-1.5, 2], [0.1, 2]].map(([x, y], i) => box([x, y - 0.4, -0.6], [x + 1.4, y + 0.9, 0], i % 3 ? 'l' : 'L')),
        box([-0.2, -1.25, -0.45], [0.2, 0.5, -0.1], 'e'),
        box([-0.75, -2.25, -0.9], [0.75, -1.25, 0.1], 'y', glow),
    ];

    // Uncommon: two arrows chasing each other round a plus.
    items.positive_feedback = [
        box([-1.5, 1.25, -0.6], [1, 1.85, 0], 't', glow),
        box([-1.85, 0, -0.6], [-1.25, 1.25, 0], 't', glow),
        box([0.75, 0.75, -0.75], [1.75, 2.1, 0.1], 'T', glow),
        box([-1, -1.85, -0.6], [1.5, -1.25, 0], 'a'),
        box([1.25, -1.25, -0.6], [1.85, 0, 0], 'a'),
        box([-1.75, -2.1, -0.75], [-0.75, -0.75, 0.1], 'A'),
        box([-0.75, -0.25, -0.8], [0.75, 0.25, -0.1], 'w'),
        box([-0.25, -0.75, -0.8], [0.25, 0.75, -0.1], 'w'),
    ];

    // Common: the button: a grey plate and its orange dome.
    items.turbo_button = [
        box([-1.75, -1.75, -0.5], [1.75, 1.75, 0], 'G'),
        box([-1.4, -1.4, -0.65], [1.4, 1.4, -0.5], 'g'),
        box([-1, -0.75, -1.25], [1, 0.75, -0.65], 'a'),
        box([-0.75, -1, -1.25], [0.75, 1, -0.65], 'a'),
        box([-0.6, 0.1, -1.4], [0, 0.6, -1.25], 'A'),
    ];

    // Drawn above as seen from the front, but the wearer's right is the viewer's left: turn these over so they read like their icons.
    const over = b => ({...b, from: [-b.to[0], b.from[1], b.from[2]], to: [-b.from[0], b.to[1], b.to[2]],
        ...(b.turn ? {turn: [b.turn[0], b.turn[0] === 'x' ? b.turn[1] : -b.turn[1], [-b.turn[2][0], b.turn[2][1], b.turn[2][2]]]} : {})});
    for (const id of 'skip_connection autocomplete burn_rate bug_report retry'.split(' ')) items[id] = items[id].map(over);

    // Thin cards get depth and a painted edge.
    items.stack_trace = window.kcWorn.card(items.stack_trace, 1, 'g', true);

    window.kcPilot = items;
})();
