// Builds a worn item inside Blockbench (docs/m2b/items.md, "Worn on the body"): a Java Block project, one texture per item,
// painted face by face at 2 texels per player pixel. Loaded with eval in Blockbench, or run by kit_node.js without it.
(() => {
    const fs = requireNativeModule('fs');
    const ROOT = 'C:/hackerman/Kill-Claude/.claude/worktrees/items-pipeline';
    const ASSETS = ROOT + '/src/main/resources/assets/killclaude';

    // The materials, by the letters of item_sprites.py, so a worn item matches its icon.
    const P = {
        k: [44, 42, 40], t: [31, 212, 192], T: [168, 255, 240], d: [22, 118, 108], r: [206, 62, 58], R: [246, 158, 142], m: [126, 32, 36],
        g: [156, 152, 144], G: [224, 219, 208], s: [94, 91, 85], S: [58, 57, 54], y: [236, 184, 72], Y: [253, 235, 172], o: [166, 108, 42],
        w: [250, 249, 245], W: [211, 201, 184], b: [122, 82, 56], B: [78, 54, 40], c: [98, 148, 212], C: [186, 214, 240], n: [48, 72, 124],
        a: [217, 119, 87], A: [246, 186, 150], q: [166, 79, 54], x: [31, 30, 29],
        l: [126, 186, 92], L: [194, 230, 150], e: [62, 112, 58], v: [156, 116, 204], V: [214, 190, 242], u: [88, 56, 130]
    };
    // Light, dark and edge of each material: what a face is shaded with.
    const RAMP = {
        k: ['s', 'x', 'S'], t: ['T', 'd', 'T'], d: ['t', 'x', 't'], r: ['R', 'm', 'R'], g: ['G', 's', 'G'], G: ['w', 'g', 'w'], s: ['g', 'S', 'g'],
        S: ['s', 'x', 's'], y: ['Y', 'o', 'Y'], Y: ['w', 'y', 'w'], o: ['y', 'B', 'y'], w: ['w', 'W', 'w'], W: ['w', 'g', 'w'], b: ['o', 'B', 'o'],
        B: ['b', 'x', 'b'], c: ['C', 'n', 'C'], C: ['w', 'c', 'w'], n: ['c', 'x', 'c'], a: ['A', 'q', 'A'], A: ['Y', 'a', 'Y'],
        q: ['a', 'm', 'a'], m: ['r', 'x', 'r'], l: ['L', 'e', 'L'], L: ['w', 'l', 'w'], e: ['l', 'x', 'l'], v: ['V', 'u', 'V'], V: ['w', 'v', 'w'], u: ['v', 'x', 'v']
    };
    const FACES = ['north', 'south', 'east', 'west', 'up', 'down'];
    const mix = (a, b, t) => a.map((v, i) => Math.round(v + (b[i] - v) * t));

    function sizeOf(c, face) {
        const [w, h, d] = [0, 1, 2].map(i => c.to[i] - c.from[i]);
        const [a, b] = face === 'north' || face === 'south' ? [w, h] : face === 'east' || face === 'west' ? [d, h] : [w, d];
        return [Math.max(1, Math.round(a * 2)), Math.max(1, Math.round(b * 2))];
    }

    // One face: the material, a lit top and left edge, a shaded bottom and right edge, then the details drawn over it.
    function paintFace(c, face, W, H) {
        const [light, dark] = RAMP[c.mat] || [c.mat, c.mat];
        let base = P[c.mat];
        if (face === 'down') base = mix(base, P[dark], 0.55);
        else if (face === 'south' || face === 'east' || face === 'west') base = mix(base, P[dark], 0.14);
        else if (face === 'up') base = mix(base, P[light], 0.22);
        const px = [];
        for (let y = 0; y < H; y++) {
            px.push([]);
            for (let x = 0; x < W; x++) {
                let col = base;
                if (!c.flat) {
                    if (H > 1 && y === 0) col = mix(base, P[light], 0.55);
                    else if (H > 1 && y === H - 1) col = mix(base, P[dark], 0.6);
                    else if (W > 2 && x === 0) col = mix(base, P[light], 0.25);
                    else if (W > 2 && x === W - 1) col = mix(base, P[dark], 0.35);
                }
                px[y].push(col);
            }
        }
        let art = c.art && (c.art[face] || (face !== 'up' && face !== 'down' && c.art.sides) || c.art.all);
        if (art) {
            const rows = typeof art === 'function' ? art(W, H) : art;
            const ox = Math.floor((W - rows[0].length) / 2), oy = Math.floor((H - rows.length) / 2);
            rows.forEach((row, j) => [...row].forEach((ch, i) => {
                const x = i + ox, y = j + oy;
                if (ch !== '.' && x >= 0 && y >= 0 && x < W && y < H) px[y][x] = P[ch];
            }));
        }
        return px;
    }

    // Shelf packing, tallest first. Faces that came out the same share their texels.
    function pack(faces, size) {
        const order = [...faces].sort((a, b) => b.H - a.H || b.W - a.W);
        const seen = new Map();
        let x = 0, y = 0, shelf = 0;
        for (const f of order) {
            const key = f.W + 'x' + f.H + JSON.stringify(f.px);
            if (seen.has(key)) { f.at = seen.get(key); continue; }
            if (x + f.W > size) { x = 0; y += shelf; shelf = 0; }
            if (f.W > size || y + f.H > size) return false;
            f.at = [x, y];
            f.first = true;
            seen.set(key, f.at);
            x += f.W;
            shelf = Math.max(shelf, f.H);
        }
        return true;
    }

    function build(id, cubes) {
        // The game throws the whole model out over one other angle.
        const odd = cubes.find(c => c.turn && ![-45, -22.5, 0, 22.5, 45].includes(c.turn[1]));
        if (odd) throw new Error(`${id}: a cube is turned ${odd.turn[1]} degrees`);
        const faces = [];
        cubes.forEach((c, i) => FACES.forEach(face => {
            const [W, H] = sizeOf(c, face);
            faces.push({i, face, W, H, px: paintFace(c, face, W, H)});
        }));
        const size = [32, 64, 128].find(s => { faces.forEach(f => { f.first = false; }); return pack(faces, s); });

        const canvas = document.createElement('canvas');
        canvas.width = canvas.height = size;
        const ctx = canvas.getContext('2d');
        faces.filter(f => f.first).forEach(f => f.px.forEach((row, y) => row.forEach((col, x) => {
            ctx.fillStyle = `rgb(${col})`;
            ctx.fillRect(f.at[0] + x, f.at[1] + y, 1, 1);
        })));

        ModelProject.all.filter(p => p.name === id).forEach(p => { p.select(); p.saved = true; p.close(true); });
        newProject(Formats.java_block);
        Project.name = id;
        Project.texture_width = Project.texture_height = size;
        const url = canvas.toDataURL('image/png');
        const tex = new Texture({name: id + '.png', folder: 'item/worn', namespace: 'killclaude'}).fromDataURL(url).add(false);
        tex.uv_width = tex.uv_height = size;
        const made = cubes.map((c, i) => {
            const from = c.from.map(v => v + 8), to = c.to.map(v => v + 8);
            const options = {name: c.name || id + '_' + i, from, to, box_uv: false, origin: [8, 8, 8], rotation: [0, 0, 0]};
            if (c.turn) {
                const [axis, angle, origin] = c.turn;
                options.rotation['xyz'.indexOf(axis)] = angle;
                options.origin = (origin || [0, 1, 2].map(k => (c.from[k] + c.to[k]) / 2)).map(v => v + 8);
            }
            const cube = new Cube(options).init();
            faces.filter(f => f.i === i).forEach(f => {
                cube.faces[f.face].extend({uv: [f.at[0], f.at[1], f.at[0] + f.W, f.at[1] + f.H], texture: tex.uuid});
            });
            return cube;
        });
        Canvas.updateAll();

        const unit = 16 / size, r = v => Math.round(v * 10000) / 10000;
        const elements = cubes.map((c, i) => {
            const e = {from: c.from.map(v => r(v + 8)), to: c.to.map(v => r(v + 8)), faces: {}};
            faces.filter(f => f.i === i).forEach(f => {
                e.faces[f.face] = {uv: [f.at[0], f.at[1], f.at[0] + f.W, f.at[1] + f.H].map(v => r(v * unit)), texture: '#all'};
            });
            if (c.turn) e.rotation = {angle: c.turn[1], axis: c.turn[0], origin: made[i].origin.map(r)};
            if (c.glow) e.neoforge_data = {block_light: 15, sky_light: 15};
            return e;
        });
        const path = `killclaude:item/worn/${id}`;
        fs.mkdirSync(ASSETS + '/textures/item/worn', {recursive: true});
        fs.writeFileSync(ASSETS + `/textures/item/worn/${id}.png`, url.split(',')[1], 'base64');
        fs.writeFileSync(ASSETS + `/models/worn/${id}.json`,
            JSON.stringify({texture_size: [size, size], textures: {all: path, particle: path}, elements}) + '\n');
        fs.mkdirSync(ROOT + '/art/items/worn/shots', {recursive: true});
        fs.writeFileSync(ROOT + `/art/items/worn/${id}.bbmodel`, Codecs.project.compile());
        return {id, cubes: cubes.length, size};
    }

    // A thin card made thick enough not to vanish from the side: every depth times f, and a painted edge round its widest
    // plate (round every piece with all, for a ring).
    function card(cubes, f, edge, all) {
        const fill = (W, H) => Array(H).fill(edge.repeat(W));
        const area = c => (c.to[0] - c.from[0]) * (c.to[1] - c.from[1]);
        const widest = cubes.reduce((a, b) => (area(b) > area(a) ? b : a));
        const z = p => [p[0], p[1], p[2] * f];
        return cubes.map(c => ({...c, from: z(c.from), to: z(c.to),
            ...(c.turn && c.turn[2] ? {turn: [c.turn[0], c.turn[1], z(c.turn[2])]} : {}),
            ...(all || c === widest ? {art: {...c.art, east: fill, west: fill, up: fill, down: fill}} : {})}));
    }

    window.kcWorn = {build, card};
})();
