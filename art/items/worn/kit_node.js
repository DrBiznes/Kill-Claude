// Runs kit.js and a script of items without Blockbench, with stand-ins for the few things of Blockbench that it uses. The
// painting and packing are kit.js's own. A .bbmodel that exists keeps its settings and gets the new cubes and texture.
//
//     node art/items/worn/kit_node.js pilot.js [<id> ...]
'use strict';
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');
const crypto = require('crypto');

const ROOT = path.resolve(__dirname, '../../..').replace(/\\/g, '/');

function png(width, height, rgba) {
    const chunk = (type, data) => {
        const body = Buffer.concat([Buffer.from(type), data]);
        const out = Buffer.alloc(body.length + 8);
        out.writeUInt32BE(data.length, 0);
        body.copy(out, 4);
        out.writeUInt32BE(zlib.crc32(body), body.length + 4);
        return out;
    };
    const header = Buffer.alloc(13);
    header.writeUInt32BE(width, 0);
    header.writeUInt32BE(height, 4);
    header.set([8, 6, 0, 0, 0], 8);
    const rows = [];
    for (let y = 0; y < height; y++) rows.push(Buffer.from([0]), rgba.subarray(y * width * 4, (y + 1) * width * 4));
    return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', header),
        chunk('IDAT', zlib.deflateSync(Buffer.concat(rows))), chunk('IEND', Buffer.alloc(0))]);
}

const document = {
    createElement: () => {
        const canvas = {width: 0, height: 0, pixels: null};
        const context = {
            fillStyle: '',
            fillRect(x, y) {
                canvas.pixels ||= Buffer.alloc(canvas.width * canvas.height * 4);
                const [r, g, b] = context.fillStyle.match(/\d+/g).map(Number);
                canvas.pixels.set([r, g, b, 255], (y * canvas.width + x) * 4);
            }
        };
        canvas.getContext = () => context;
        canvas.toDataURL = () => 'data:image/png;base64,' + png(canvas.width, canvas.height, canvas.pixels).toString('base64');
        return canvas;
    }
};

let project, texture, cubes;
const uuid = () => crypto.randomUUID();
class Texture {
    constructor(options) { Object.assign(this, options, {uuid: uuid()}); texture = this; }
    fromDataURL(url) { this.source = url; return this; }
    add() { return this; }
}
class Cube {
    constructor(options) {
        Object.assign(this, options, {uuid: uuid(), faces: {}});
        for (const face of ['north', 'east', 'south', 'west', 'up', 'down']) this.faces[face] = {extend(data) { Object.assign(this, data); }};
    }
    init() { cubes.push(this); return this; }
}
const newProject = () => { project = {}; cubes = []; global.Project = project; };

// The fields Blockbench 5 writes for a cube.
function cubeData(c) {
    const faces = Object.fromEntries(Object.entries(c.faces).map(([name, f]) => [name, {uv: f.uv, texture: 0}]));
    const turned = c.rotation.some(a => a !== 0);
    return {name: c.name, box_uv: false, render_order: 'default', rescale: false, locked: false, shade_direction_override: '',
        light_emission: 0, export: true, scope: 0, allow_mirror_modeling: true, from: c.from, to: c.to, autouv: 0, color: 0,
        ...(turned ? {rotation: c.rotation} : {}), origin: c.origin, faces, type: 'cube', uuid: c.uuid};
}

const Codecs = {project: {compile() {
    const file = `${ROOT}/art/items/worn/${project.name}.bbmodel`;
    const old = fs.existsSync(file) ? JSON.parse(fs.readFileSync(file, 'utf8')) : null;
    const base = old || {meta: {format_version: '5.0', model_format: 'java_block', box_uv: false}, name: project.name, ambientocclusion: true, groups: [],
        textures: [{name: texture.name, folder: texture.folder, namespace: texture.namespace, id: '0', internal: true, uuid: texture.uuid}]};
    const size = project.texture_width;
    base.resolution = {width: size, height: size};
    base.elements = cubes.map(cubeData);
    base.outliner = cubes.map(c => c.uuid);
    Object.assign(base.textures[0], {uv_width: size, uv_height: size, source: texture.source});
    return JSON.stringify(base);
}}};

Object.assign(global, {document, Texture, Cube, newProject, Codecs, Formats: {java_block: {}}, ModelProject: {all: []},
    Canvas: {updateAll() {}}, window: global, requireNativeModule: require});

const load = file => eval(fs.readFileSync(path.join(__dirname, file), 'utf8').replace(
    /const ROOT = '[^']*';/, `const ROOT = '${ROOT}';`));
const [script, ...ids] = process.argv.slice(2);
load('kit.js');
load(script);
for (const [id, list] of Object.entries(global.kcPilot)) {
    if (!ids.length || ids.includes(id)) console.log(JSON.stringify(global.kcWorn.build(id, list)));
}
