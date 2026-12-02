/*
 * Generates the model-based spell VFX assets:
 *   - geo/entity/vfx/*.geo.json        (Bedrock 1.12 geometry for GeckoLib)
 *   - animations/entity/vfx/spell_vfx.animation.json (placeholder; motion is code-driven)
 *   - textures/entity/vfx/*.png        (64x64 RGBA glow textures)
 *
 * The models are deliberately hollow cages / thin ribbons so they read as
 * bright spell energy without ever becoming an opaque wall in front of the
 * player's camera. All textures are white so the renderer can tint them with
 * the caster's faction/house colour.
 *
 * Run from the project root:  node tools/gen_vfx_assets.js
 */
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');

const ROOT = path.resolve(__dirname, '..');
const ASSETS = path.join(ROOT, 'src', 'main', 'resources', 'assets', 'arcane_clash');
const GEO_DIR = path.join(ASSETS, 'geo', 'entity', 'vfx');
const ANIM_DIR = path.join(ASSETS, 'animations', 'entity', 'vfx');
const TEX_DIR = path.join(ASSETS, 'textures', 'entity', 'vfx');

for (const dir of [GEO_DIR, ANIM_DIR, TEX_DIR]) {
    fs.mkdirSync(dir, { recursive: true });
}

const DEG = 180 / Math.PI;
const TEX = 64;

/* ------------------------------------------------------------------ */
/* Bedrock geometry helpers                                           */
/* ------------------------------------------------------------------ */

function faceUV() {
    const uv = {};
    for (const face of ['north', 'east', 'south', 'west', 'up', 'down']) {
        uv[face] = { uv: [0, 0], uv_size: [TEX, TEX] };
    }
    return uv;
}

function cube(origin, size, opts = {}) {
    const out = { origin, size, uv: faceUV() };
    if (opts.pivot) out.pivot = opts.pivot;
    if (opts.rotation) out.rotation = opts.rotation;
    if (opts.inflate !== undefined) out.inflate = opts.inflate;
    return out;
}

function bead(x, y, z, s) {
    return cube([x - s / 2, y - s / 2, z - s / 2], [s, s, s]);
}

function bone(name, parent, pivot, cubes) {
    const out = { name, pivot };
    if (parent) out.parent = parent;
    if (cubes && cubes.length) out.cubes = cubes;
    return out;
}

function geo(identifier, bones, bounds = 16) {
    return {
        format_version: '1.12.0',
        'minecraft:geometry': [{
            description: {
                identifier,
                texture_width: TEX,
                texture_height: TEX,
                visible_bounds_width: bounds,
                visible_bounds_height: bounds,
                visible_bounds_offset: [0, bounds / 2, 0]
            },
            bones
        }]
    };
}

/** A horizontal ring made of tangent glowing segments. */
function ringBone(name, parent, radius, count, y, thickness, height, lengthScale = 1.08) {
    const cubes = [];
    const length = (2 * Math.PI * radius / count) * lengthScale;
    for (let i = 0; i < count; i++) {
        const a = (2 * Math.PI * i) / count;
        const cx = Math.cos(a) * radius;
        const cz = Math.sin(a) * radius;
        cubes.push(cube(
            [cx - thickness / 2, y - height / 2, cz - length / 2],
            [thickness, height, length],
            { pivot: [cx, y, cz], rotation: [0, -a * DEG, 0] }
        ));
    }
    return bone(name, parent, [0, y, 0], cubes);
}

/** Appends a continuous ring of tangent ribbon segments. */
function ringCubes(cubes, radius, count, y, thickness, height) {
    const length = (2 * Math.PI * radius / count) * 1.12;
    for (let i = 0; i < count; i++) {
        const a = (2 * Math.PI * i) / count;
        const cx = Math.cos(a) * radius;
        const cz = Math.sin(a) * radius;
        cubes.push(cube(
            [cx - thickness / 2, y - height / 2, cz - length / 2],
            [thickness, height, length],
            { pivot: [cx, y, cz], rotation: [0, -a * DEG, 0] }
        ));
    }
}

/** A ring of small glowing beads (no rotation needed). */
function beadRing(cubes, radius, y, count, size) {
    for (let i = 0; i < count; i++) {
        const a = (2 * Math.PI * i) / count;
        cubes.push(bead(Math.cos(a) * radius, y, Math.sin(a) * radius, size));
    }
}

/* ------------------------------------------------------------------ */
/* Models                                                             */
/* ------------------------------------------------------------------ */

function ringGeo() {
    const bones = [];
    bones.push(bone('root', null, [0, 0, 0]));
    bones.push(ringBone('outer', 'root', 16, 40, 0, 1.7, 0.45, 1.12));
    bones.push(ringBone('inner', 'root', 10.5, 28, 0, 1.3, 0.38, 1.15));

    // Floating runes between the two rings.
    const runes = [];
    for (let i = 0; i < 8; i++) {
        const a = (2 * Math.PI * i) / 8 + Math.PI / 8;
        const r = 13.2;
        const cx = Math.cos(a) * r;
        const cz = Math.sin(a) * r;
        runes.push(cube(
            [cx - 0.9, -0.18, cz - 0.9],
            [1.8, 0.35, 1.8],
            { pivot: [cx, 0, cz], rotation: [0, -a * DEG + 45, 0] }
        ));
    }
    bones.push(bone('runes', 'root', [0, 0, 0], runes));

    // Centre seal.
    bones.push(bone('core', 'root', [0, 0, 0], [
        cube([-1.3, -0.2, -1.3], [2.6, 0.4, 2.6], { pivot: [0, 0, 0], rotation: [0, 45, 0] })
    ]));
    return geo('geometry.spell_ring', bones, 8);
}

function beamGeo() {
    const beamCubes = [];
    // Bright bead chain along the axis: reads as a solid energy line even when
    // you are looking straight down the beam.
    const corePoints = 24;
    for (let k = 0; k < corePoints; k++) {
        beamCubes.push(bead(0, 0, -16.0 * (k / (corePoints - 1)), 1.5));
    }
    // Three helical strands around the core so the beam has volume and can be
    // seen from any angle, not just edge-on like a flat ribbon.
    const strands = 3;
    const strandPoints = 28;
    for (let s = 0; s < strands; s++) {
        for (let k = 0; k < strandPoints; k++) {
            const t = k / (strandPoints - 1);
            const a = s * (2 * Math.PI / strands) + t * Math.PI * 4.0;
            beamCubes.push(bead(Math.cos(a) * 2.2, Math.sin(a) * 2.2, -16.0 * t, 1.0));
        }
    }

    const tip = [];
    for (let i = 0; i < 6; i++) {
        const a = (2 * Math.PI * i) / 6;
        tip.push(bead(Math.cos(a) * 2.0, Math.sin(a) * 2.0, 0, 1.0));
    }
    tip.push(bead(0, 0, 0, 2.0));

    const muzzle = [];
    for (let i = 0; i < 8; i++) {
        const a = (2 * Math.PI * i) / 8;
        muzzle.push(bead(Math.cos(a) * 1.6, Math.sin(a) * 1.6, 0, 0.7));
    }

    return geo('geometry.spell_beam', [
        bone('root', null, [0, 0, 0]),
        bone('beam', 'root', [0, 0, 0], beamCubes),
        bone('tip', 'root', [0, 0, 0], tip),
        bone('muzzle', 'root', [0, 0, 0], muzzle)
    ], 8);
}

function shieldGeo() {
    const bones = [
        bone('root', null, [0, 0, 0]),
        ringBone('ring_low', 'root', 19, 24, 2, 1.3, 0.42, 1.12),
        ringBone('ring_mid', 'root', 20, 24, 20, 1.3, 0.42, 1.12),
        ringBone('ring_high', 'root', 19, 24, 38, 1.3, 0.42, 1.12)
    ];

    const ribs = [];
    for (let i = 0; i < 10; i++) {
        const a = (2 * Math.PI * i) / 10;
        const cx = Math.cos(a) * 20;
        const cz = Math.sin(a) * 20;
        ribs.push(cube(
            [cx - 0.32, 2, cz - 0.32],
            [0.64, 36, 0.64],
            { pivot: [cx, 20, cz], rotation: [0, -a * DEG, 0] }
        ));
    }
    bones.push(bone('ribs', 'root', [0, 0, 0], ribs));

    const core = [];
    for (let i = 0; i < 6; i++) {
        const a = (2 * Math.PI * i) / 6;
        core.push(bead(Math.cos(a) * 2.4, 20, Math.sin(a) * 2.4, 0.9));
    }
    core.push(cube([-1.4, 18.6, -1.4], [2.8, 2.8, 2.8], { pivot: [0, 20, 0], rotation: [45, 45, 0] }));
    bones.push(bone('core', 'root', [0, 20, 0], core));
    return geo('geometry.spell_shield', bones, 8);
}

function domainGeo() {
    const cage = [];
    // Continuous latitude rings make the dome read as a real cage instead of
    // scattered dots.
    const latDegrees = [0, 22.5, 45, 67.5, 82.5];
    for (const latDeg of latDegrees) {
        const lat = latDeg / DEG;
        const r = Math.cos(lat) * 16;
        const y = Math.sin(lat) * 16;
        const count = Math.max(16, Math.round(48 * Math.cos(lat)));
        ringCubes(cage, r, count, y, 1.0, 0.4);
    }

    // Meridian ribs (quarter-circles in twelve vertical planes).
    for (let m = 0; m < 12; m++) {
        const phi = (2 * Math.PI * m) / 12;
        for (let k = 0; k <= 16; k++) {
            const t = (Math.PI / 2) * (k / 16);
            const r = Math.cos(t) * 16;
            cage.push(bead(Math.cos(phi) * r, Math.sin(t) * 16, Math.sin(phi) * r, 0.8));
        }
    }

    // Crown + drifting inner shards.
    cage.push(bead(0, 16.2, 0, 1.8));
    for (let i = 0; i < 8; i++) {
        const a = (2 * Math.PI * i) / 8;
        cage.push(bead(Math.cos(a) * 9.5, 8 + (i % 3) * 2.2, Math.sin(a) * 9.5, 1.0));
    }

    return geo('geometry.spell_domain', [
        bone('root', null, [0, 0, 0]),
        bone('cage', 'root', [0, 0, 0], cage)
    ], 24);
}

/**
 * Hermione's Absolute Domain Barrier: a layered ward dome. Compared with the
 * looser domain cage it reads as armour: three latitude bands, eight meridian
 * ribs, a horizon belt of sixteen rune plates, a hanging skirt and a crown,
 * plus a counter-rotating inner membrane and eight orbiting rune shards.
 */
function barrierGeo() {
    const shell = [];
    const lats = [12, 36, 60, 78];
    for (const latDeg of lats) {
        const lat = latDeg / DEG;
        const r = Math.cos(lat) * 16;
        const y = Math.sin(lat) * 16;
        const count = Math.max(18, Math.round(52 * Math.cos(lat)));
        ringCubes(shell, r, count, y, 1.0, 0.36);
    }
    for (let m = 0; m < 8; m++) {
        const phi = (2 * Math.PI * m) / 8;
        for (let k = 0; k <= 18; k++) {
            const t = (Math.PI / 2) * (k / 18);
            const r = Math.cos(t) * 16;
            shell.push(bead(Math.cos(phi) * r, Math.sin(t) * 16, Math.sin(phi) * r, 0.75));
        }
    }
    // Horizon rune belt.
    for (let i = 0; i < 16; i++) {
        const a = (2 * Math.PI * i) / 16;
        const x = Math.cos(a) * 16.6;
        const z = Math.sin(a) * 16.6;
        shell.push(cube([x - 1.1, 0.6, z - 0.12], [2.2, 3.2, 0.24],
            { pivot: [x, 2, z], rotation: [0, -a * DEG, 0] }));
    }
    // Hanging skirt that anchors the ward to the ground.
    for (let i = 0; i < 16; i++) {
        const a = (2 * Math.PI * i) / 16;
        const x = Math.cos(a) * 15.2;
        const z = Math.sin(a) * 15.2;
        shell.push(cube([x - 0.32, -3.2, z - 0.32], [0.64, 4.2, 0.64],
            { pivot: [x, 0, z], rotation: [0, -a * DEG, 0] }));
    }
    // Crown finial.
    shell.push(bead(0, 16.6, 0, 1.6));
    for (let i = 0; i < 4; i++) {
        const a = (2 * Math.PI * i) / 4;
        shell.push(cube([Math.cos(a) * 0.9 - 0.2, 17.2, Math.sin(a) * 0.9 - 0.2],
            [0.4, 3.2, 0.4]));
    }

    // Inner membrane, offset and counter-rotating against the shell.
    const inner = [];
    for (let m = 0; m < 8; m++) {
        const phi = (2 * Math.PI * m) / 8 + Math.PI / 8;
        for (let k = 0; k <= 14; k++) {
            const t = (Math.PI / 2) * (k / 14);
            const r = Math.cos(t) * 13.5;
            inner.push(bead(Math.cos(phi) * r, Math.sin(t) * 13.5, Math.sin(phi) * r, 0.9));
        }
    }

    // Orbiting rune shards at shoulder height.
    const runes = [];
    for (let i = 0; i < 8; i++) {
        const a = (2 * Math.PI * i) / 8;
        const x = Math.cos(a) * 11.5;
        const z = Math.sin(a) * 11.5;
        runes.push(cube([x - 0.45, 7.5, z - 0.45], [0.9, 1.8, 0.9],
            { pivot: [x, 8.4, z], rotation: [0, -a * DEG, 0] }));
    }

    return geo('geometry.spell_barrier', [
        bone('root', null, [0, 0, 0]),
        bone('shell', 'root', [0, 0, 0], shell),
        bone('inner', 'root', [0, 0, 0], inner),
        bone('runes', 'root', [0, 8.4, 0], runes)
    ], 24);
}

function impactGeo() {
    const spikes = [];
    // Horizontal star.
    for (let i = 0; i < 12; i++) {
        const a = (2 * Math.PI * i) / 12;
        for (let k = 1; k <= 5; k++) {
            const d = k * 1.9;
            spikes.push(bead(Math.cos(a) * d, 0, Math.sin(a) * d, 0.75 - k * 0.05));
        }
    }
    // Vertical and diagonal flicks.
    for (let k = 1; k <= 4; k++) {
        spikes.push(bead(0, k * 1.9, 0, 0.6));
        spikes.push(bead(0, -k * 1.9, 0, 0.6));
    }
    for (let i = 0; i < 8; i++) {
        const a = (2 * Math.PI * i) / 8;
        const d = 5.2;
        spikes.push(bead(Math.cos(a) * d, 3.2, Math.sin(a) * d, 0.5));
        spikes.push(bead(Math.cos(a) * d, -3.2, Math.sin(a) * d, 0.5));
    }

    const ring = [];
    beadRing(ring, 8, 0, 20, 0.65);

    return geo('geometry.spell_impact', [
        bone('root', null, [0, 0, 0]),
        bone('spikes', 'root', [0, 0, 0], spikes),
        bone('ring', 'root', [0, 0, 0], ring),
        bone('core', 'root', [0, 0, 0], [
            cube([-1.6, -1.6, -1.6], [3.2, 3.2, 3.2], { pivot: [0, 0, 0], rotation: [45, 45, 0] })
        ])
    ], 8);
}

function auraGeo() {
    // Three dense helical ribbons: this reads as swirling energy rather than
    // a handful of floating cubes.
    const swirl = [];
    const ribbons = 3;
    const points = 24;
    for (let ribbon = 0; ribbon < ribbons; ribbon++) {
        for (let k = 0; k < points; k++) {
            const t = k / (points - 1);
            const a = ribbon * (2 * Math.PI / ribbons) + t * Math.PI * 3.4;
            const r = 12 + Math.sin(t * Math.PI * 2.0 + ribbon) * 1.2;
            swirl.push(bead(Math.cos(a) * r, 1.0 + t * 30.0, Math.sin(a) * r, 1.25));
        }
    }
    const rings = [];
    ringCubes(rings, 12.8, 40, 1, 1.1, 0.4);
    ringCubes(rings, 12.2, 40, 16, 1.1, 0.4);
    ringCubes(rings, 11.6, 40, 31, 1.1, 0.4);
    return geo('geometry.spell_aura', [
        bone('root', null, [0, 0, 0]),
        bone('swirl', 'root', [0, 1, 0], swirl),
        bone('rings', 'root', [0, 0, 0], rings)
    ], 8);
}

function pillarGeo() {
    const cage = [];
    for (let ribbon = 0; ribbon < 8; ribbon++) {
        for (let k = 0; k < 13; k++) {
            const a = ribbon * (Math.PI / 4) + k * 0.1;
            const r = 16 + Math.sin(k * 0.9 + ribbon) * 1.4;
            cage.push(bead(Math.cos(a) * r, k * 8, Math.sin(a) * r, 1.1));
        }
    }
    for (const y of [0, 32, 64, 96]) {
        beadRing(cage, 16, y, 26, 0.9);
    }
    cage.push(cube([-2.2, 94.8, -2.2], [4.4, 4.4, 4.4], { pivot: [0, 96, 0], rotation: [45, 45, 0] }));
    cage.push(cube([-1.7, 0, -1.7], [3.4, 3.4, 3.4], { pivot: [0, 0, 0], rotation: [45, 45, 0] }));
    return geo('geometry.spell_pillar', [
        bone('root', null, [0, 0, 0]),
        bone('cage', 'root', [0, 0, 0], cage)
    ], 32);
}

function runeGeo() {
    const seal = [];
    // Outer ring in the XY plane (local +Z is the seal normal).
    for (let i = 0; i < 40; i++) {
        const a = (2 * Math.PI * i) / 40;
        seal.push(bead(Math.cos(a) * 16, Math.sin(a) * 16, 0, 1.1));
    }
    for (let i = 0; i < 24; i++) {
        const a = (2 * Math.PI * i) / 24;
        seal.push(bead(Math.cos(a) * 9.5, Math.sin(a) * 9.5, 0, 0.8));
    }
    for (let i = 0; i < 6; i++) {
        const a = (2 * Math.PI * i) / 6 + Math.PI / 6;
        seal.push(cube([Math.cos(a) * 12.8 - 0.9, Math.sin(a) * 12.8 - 0.9, -0.18],
            [1.8, 1.8, 0.35], { pivot: [Math.cos(a) * 12.8, Math.sin(a) * 12.8, 0], rotation: [0, 0, a * DEG + 45] }));
    }
    // Four spokes.
    for (let i = 0; i < 4; i++) {
        const a = (2 * Math.PI * i) / 4;
        seal.push(cube([Math.cos(a) * 2.5 - 0.4, Math.sin(a) * 2.5 - 0.4, -0.18],
            [0.8, 13, 0.35], { pivot: [0, 0, 0], rotation: [0, 0, a * DEG] }));
    }
    seal.push(cube([-1.5, -1.5, -0.22], [3.0, 3.0, 0.45], { pivot: [0, 0, 0], rotation: [0, 0, 45] }));
    return geo('geometry.spell_rune', [
        bone('root', null, [0, 0, 0]),
        bone('seal', 'root', [0, 0, 0], seal)
    ], 8);
}

/* ------------------------------------------------------------------ */
/* PNG writer + textures                                              */
/* ------------------------------------------------------------------ */

const CRC_TABLE = (() => {
    const table = new Int32Array(256);
    for (let n = 0; n < 256; n++) {
        let c = n;
        for (let k = 0; k < 8; k++) {
            c = (c & 1) ? (0xEDB88320 ^ (c >>> 1)) : (c >>> 1);
        }
        table[n] = c;
    }
    return table;
})();

function crc32(buf) {
    let c = 0xFFFFFFFF;
    for (let i = 0; i < buf.length; i++) {
        c = CRC_TABLE[(c ^ buf[i]) & 0xFF] ^ (c >>> 8);
    }
    return (c ^ 0xFFFFFFFF) >>> 0;
}

function encodePng(width, height, rgba) {
    const stride = width * 4;
    const raw = Buffer.alloc((stride + 1) * height);
    for (let y = 0; y < height; y++) {
        raw[y * (stride + 1)] = 0;
        rgba.copy(raw, y * (stride + 1) + 1, y * stride, (y + 1) * stride);
    }
    const idat = zlib.deflateSync(raw, { level: 9 });
    const signature = Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]);

    const chunk = (type, data) => {
        const len = Buffer.alloc(4);
        len.writeUInt32BE(data.length, 0);
        const name = Buffer.from(type, 'ascii');
        const crc = Buffer.alloc(4);
        crc.writeUInt32BE(crc32(Buffer.concat([name, data])), 0);
        return Buffer.concat([len, name, data, crc]);
    };

    const ihdr = Buffer.alloc(13);
    ihdr.writeUInt32BE(width, 0);
    ihdr.writeUInt32BE(height, 4);
    ihdr[8] = 8;   // bit depth
    ihdr[9] = 6;   // RGBA
    ihdr[10] = 0;  // compression
    ihdr[11] = 0;  // filter
    ihdr[12] = 0;  // interlace

    return Buffer.concat([signature, chunk('IHDR', ihdr), chunk('IDAT', idat), chunk('IEND', Buffer.alloc(0))]);
}

function smoothstep(edge0, edge1, x) {
    const t = Math.max(0, Math.min(1, (x - edge0) / (edge1 - edge0)));
    return t * t * (3 - 2 * t);
}

function near(line, width) {
    return Math.exp(-(line * line) / (width * width));
}

function lineDist(v, count) {
    const f = v * count;
    return Math.abs(f - Math.round(f)) / count;
}

/** Keep a strong alpha floor so every visible model face reads clearly. */
function bright(value) {
    return 0.58 + 0.42 * Math.max(0, Math.min(1, value));
}

function textureAlpha(kind, u, v) {
    const du = Math.abs(u - 0.5) * 2;
    const dv = Math.abs(v - 0.5) * 2;
    const r = Math.min(1, Math.hypot(u - 0.5, v - 0.5) * 2);

    switch (kind) {
        case 'ring': {
            const band = Math.pow(1 - dv, 1.4);
            const streak = 0.76 + 0.24 * Math.pow(Math.sin(u * Math.PI * 10), 2);
            return bright(band * streak * 0.9);
        }
        case 'beam': {
            const cross = Math.pow(1 - du, 0.8) * Math.pow(1 - dv, 1.2);
            const core = Math.pow(1 - r, 2.2);
            return bright(cross * 0.75 + core * 0.7);
        }
        case 'shield': {
            const grid = Math.max(near(lineDist(u, 6), 0.022), near(lineDist(v, 6), 0.022));
            const glow = Math.pow(1 - r, 1.4) * 0.25;
            return bright(grid * 0.85 + glow);
        }
        case 'domain': {
            const web = Math.max(
                near(lineDist(u, 5), 0.016),
                near(lineDist(v, 5), 0.016),
                near(lineDist(u + v, 4), 0.02),
                near(lineDist(u - v, 4), 0.02)
            );
            return bright(web * 0.8 + Math.pow(1 - r, 1.2) * 0.22);
        }
        case 'barrier': {
            const streaks = 0.45 + 0.55 * Math.pow(Math.sin(u * Math.PI * 16), 2);
            const lattice = Math.max(
                near(lineDist(u, 10), 0.012),
                near(lineDist(v, 8), 0.022)
            );
            const soft = Math.pow(1 - r, 1.2) * 0.2;
            return bright(streaks * 0.4 + lattice * 0.45 + soft);
        }
        case 'impact': {
            const angle = Math.atan2(v - 0.5, u - 0.5);
            const spokes = 0.55 + 0.45 * Math.pow(Math.cos(angle * 8), 2);
            return bright(Math.pow(1 - r, 1.3) * spokes * 0.95);
        }
        case 'aura': {
            const streak = 0.5 + 0.5 * Math.pow(Math.sin(u * Math.PI * 14 + v * 9), 2);
            const vertical = 0.55 + 0.45 * (1 - dv);
            return bright(streak * vertical * 0.85);
        }
        case 'pillar': {
            const vertical = near(lineDist(u, 12), 0.018);
            const rings = near(lineDist(v, 5), 0.03);
            return bright(vertical * 0.75 + rings * 0.7 + Math.pow(1 - r, 2) * 0.25);
        }
        case 'rune': {
            const ring = Math.max(
                near(Math.abs(r - 0.42), 0.025),
                near(Math.abs(r - 0.72), 0.02)
            );
            const cross = Math.max(near(lineDist(u, 2), 0.01), near(lineDist(v, 2), 0.01));
            return bright(ring * 0.85 + cross * 0.6);
        }
        case 'patronus': {
            const streak = 0.55 + 0.45 * Math.pow(Math.sin(u * Math.PI * 9 + v * 5), 2);
            return bright(streak * 0.6 + Math.pow(1 - r, 1.2) * 0.6);
        }
        case 'shrine': {
            const grain = 0.5 + 0.5 * Math.pow(Math.sin(u * Math.PI * 20), 2);
            const beam = near(lineDist(v, 4), 0.04);
            return bright(grain * 0.6 + beam * 0.6);
        }
        case 'mahito_hands': {
            const veins = Math.max(near(lineDist(u + v, 3), 0.02),
                near(lineDist(u - v, 3), 0.02));
            return bright(0.5 + veins * 0.5);
        }
        case 'ratio_slash': {
            const diag = near(lineDist(u + v, 2), 0.02);
            const diag2 = near(lineDist(u - v, 2), 0.02);
            return bright(0.55 + Math.max(diag, diag2) * 0.45);
        }
        case 'nails': {
            return bright(0.5 + 0.5 * Math.pow(Math.sin(u * Math.PI * 6), 2));
        }
        case 'serpent': {
            const scales = Math.max(near(lineDist(u, 8), 0.03),
                near(lineDist(v, 8), 0.03));
            return bright(0.5 + scales * 0.5);
        }
        case 'skull': {
            const bone = Math.max(near(lineDist(u, 5), 0.04),
                near(lineDist(v, 5), 0.03));
            return bright(0.6 + bone * 0.4);
        }
        default:
            return 0.8;
    }
}

function makeTexture(kind) {
    const rgba = Buffer.alloc(TEX * TEX * 4);
    for (let y = 0; y < TEX; y++) {
        for (let x = 0; x < TEX; x++) {
            const u = (x + 0.5) / TEX;
            const v = (y + 0.5) / TEX;
            const alpha = Math.max(0, Math.min(1, textureAlpha(kind, u, v)));
            const i = (y * TEX + x) * 4;
            // Slightly cool-white so tinted colours stay readable.
            rgba[i] = 246;
            rgba[i + 1] = 248;
            rgba[i + 2] = 255;
            rgba[i + 3] = Math.round(alpha * 255);
        }
    }
    return encodePng(TEX, TEX, rgba);
}

/* ------------------------------------------------------------------ */
/* Character signature models                                         */
/* ------------------------------------------------------------------ */

/** Harry: a glowing stag Patronus that gallops forward. */
function patronusGeo() {
    const body = [
        cube([-2.5, 9.5, -5], [5, 5, 10]),      // torso
        cube([-1.5, 10, -6.5], [3, 6, 3]),       // neck
        cube([-2, 12.5, -10], [4, 5, 4]),        // head
        cube([-2.4, 7.0, -10.5], [4.8, 1.2, 2]), // muzzle
        cube([-1, 12, 5], [2, 2, 3])             // tail
    ];
    // Antlers.
    for (const a of [
        [-2.3, 17, -8.5, 0.6, 5, 0.6], [-2.3, 20, -8.5, 0.6, 3, 0.6],
        [-3.4, 21, -8.5, 2.6, 0.6, 0.6],
        [2.3, 17, -8.5, 0.6, 5, 0.6], [2.3, 20, -8.5, 0.6, 3, 0.6],
        [1.4, 21, -8.5, 2.6, 0.6, 0.6]
    ]) {
        body.push(cube([a[0], a[1], a[2]], [a[3], a[4], a[5]]));
    }

    const bones = [
        bone('root', null, [0, 0, 0]),
        bone('body', 'root', [0, 12, 0], body)
    ];
    for (const [name, x, z] of [
        ['leg_fl', -2, -4], ['leg_fr', 2, -4],
        ['leg_bl', -2, 4], ['leg_br', 2, 4]
    ]) {
        bones.push(bone(name, 'root', [x, 10, z], [
            cube([x - 0.4, 2, z - 0.4], [0.8, 8, 0.8]),
            cube([x - 0.4, 0, z - 0.4], [0.8, 2, 0.8])
        ]));
    }
    return geo('geometry.spell_patronus', bones, 8);
}

/** Sukuna: a crimson torii-like shrine gate with rotating cleave slashes. */
function shrineGeo() {
    const gate = [
        cube([-20, 0, -2], [5, 44, 5]),      // left pillar
        cube([15, 0, -2], [5, 44, 5]),       // right pillar
        cube([-24, 44, -2], [48, 5, 5]),     // top beam
        cube([-20, 38, -1.5], [40, 3, 4]),   // second beam
        cube([-26, 49, -3], [52, 2, 6]),     // roof
        cube([-27, 51, -2.5], [4, 3, 5]),    // roof tip L
        cube([23, 51, -2.5], [4, 3, 5]),     // roof tip R
        cube([-3, 51, -2], [6, 6, 4])        // central skull crest
    ];
    for (let i = 0; i < 6; i++) {
        gate.push(bead(-18 + i * 7, 40, -2, 0.8));
    }
    const slashes = [];
    for (const angle of [25, -25, 65, -65]) {
        slashes.push(cube([-20, 23.2, -5], [40, 1.6, 0.6],
            { pivot: [0, 24, 0], rotation: [0, 0, angle] }));
    }
    return geo('geometry.spell_shrine', [
        bone('root', null, [0, 0, 0]),
        bone('gate', 'root', [0, 0, 0], gate),
        bone('slashes', 'root', [0, 24, 0], slashes)
    ], 32);
}

/** Mahito: two oversized hands rising from the ground. */
function mahitoHandsGeo() {
    function hand(sign) {
        const x = sign * 10;
        const palm = cube([x - 4, 0, -1.5], [8, 12, 3]);
        const arm = cube([x - 4, -24, -1.5], [8, 24, 3]);
        const fingers = [];
        for (let i = 0; i < 4; i++) {
            const fx = x - 3.5 + i * 2.4;
            fingers.push(cube([fx - 0.6, 12, -1], [1.2, 8, 2]));
        }
        fingers.push(cube([x + sign * 4.2, 5, -1], [1.5, 6, 2])); // thumb
        return { palm, arm, fingers };
    }
    const left = hand(-1);
    const right = hand(1);
    return geo('geometry.spell_mahito_hands', [
        bone('root', null, [0, 0, 0]),
        bone('left_hand', 'root', [-10, 0, 0], [left.palm, left.arm]),
        bone('left_fingers', 'left_hand', [-10, 12, 0], left.fingers),
        bone('right_hand', 'root', [10, 0, 0], [right.palm, right.arm]),
        bone('right_fingers', 'right_hand', [10, 12, 0], right.fingers)
    ], 16);
}

/** Nanami: a 7:3 ratio cross-slash seal. */
function ratioSlashGeo() {
    const blades = [
        cube([-1.3, -24, -0.3], [2.6, 48, 0.6]),
        cube([-24, -1.3, -0.3], [48, 2.6, 0.6]),
        cube([-24, -0.8, -0.3], [48, 1.6, 0.5],
            { pivot: [0, 0, 0], rotation: [0, 0, 45] })
    ];
    const markers = [
        cube([-1.8, 7.8, -0.45], [3.6, 3.6, 0.9],
            { pivot: [0, 9.6, 0], rotation: [0, 0, 45] }),
        bead(0, 9.6, 0, 2.0)
    ];
    return geo('geometry.spell_ratio_slash', [
        bone('root', null, [0, 0, 0]),
        bone('blades', 'root', [0, 0, 0], blades),
        bone('markers', 'root', [0, 0, 0], markers)
    ], 16);
}

/** Nobara: a vertical seal of seven nails. */
function nailsGeo() {
    const nails = [];
    const count = 7;
    for (let i = 0; i < count; i++) {
        const a = (2 * Math.PI * i) / count;
        const cx = Math.cos(a) * 11.5;
        const cy = Math.sin(a) * 11.5;
        // Shaft, aligned radially by rotating the Y-long cube around Z.
        nails.push(cube([cx - 0.7, cy - 6.0, -0.3], [1.4, 12.0, 0.6],
            { pivot: [cx, cy, 0], rotation: [0, 0, a * DEG - 90] }));
        // Head and sharp inner tip.
        nails.push(bead(Math.cos(a) * 17.5, Math.sin(a) * 17.5, 0, 2.0));
        nails.push(bead(Math.cos(a) * 5.5, Math.sin(a) * 5.5, 0, 0.8));
    }
    nails.push(cube([-1.6, -1.6, -0.3], [3.2, 3.2, 0.6],
        { pivot: [0, 0, 0], rotation: [0, 0, 45] }));
    return geo('geometry.spell_nails', [
        bone('root', null, [0, 0, 0]),
        bone('nails', 'root', [0, 0, 0], nails)
    ], 16);
}

/** Lucius: a coiled serpent helix. */
function serpentGeo() {
    const coils = [];
    const points = 48;
    for (let k = 0; k < points; k++) {
        const t = k / (points - 1);
        const a = t * Math.PI * 2 * 3.0;
        coils.push(bead(Math.cos(a) * 12, 2 + t * 28, Math.sin(a) * 12, 1.8));
    }
    const head = [
        bead(0, 31, -3, 3.4),
        bead(-1.5, 31.5, -5, 1.2),
        bead(1.5, 31.5, -5, 1.2),
        cube([-0.8, 30, -7], [1.6, 1.6, 2],
            { pivot: [0, 31, -4], rotation: [20, 0, 0] })
    ];
    return geo('geometry.spell_serpent', [
        bone('root', null, [0, 0, 0]),
        bone('coils', 'root', [0, 0, 0], coils),
        bone('head', 'root', [0, 31, 0], head)
    ], 16);
}

/** Voldemort / Avada: a hollow skull emblem with a snake tongue. */
function skullGeo() {
    const skull = [
        cube([-5, 18, 0], [10, 3, 0.6]),
        cube([-7, 14, 0], [2, 7, 0.6]),
        cube([5, 14, 0], [2, 7, 0.6]),
        cube([-7, 10, 0], [2, 5, 0.6]),
        cube([5, 10, 0], [2, 5, 0.6]),
        cube([-5, 5, 0], [10, 3, 0.6]),
        cube([-5.5, 13, 0], [4, 0.8, 0.8]),
        cube([1.5, 13, 0], [4, 0.8, 0.8]),
        cube([-1.2, 10, 0], [2.4, 2.4, 0.8],
            { pivot: [0, 11.2, 0], rotation: [0, 0, 45] }),
        cube([-0.4, 0, 0], [0.8, 6, 0.4],
            { pivot: [0, 5, 0], rotation: [0, 0, 12] })
    ];
    for (let i = 0; i < 5; i++) {
        skull.push(cube([-4.4 + i * 2.0, 6.5, 0], [1.2, 2.0, 0.8]));
    }
    return geo('geometry.spell_skull', [
        bone('root', null, [0, 0, 0]),
        bone('skull', 'root', [0, 12, 0], skull)
    ], 8);
}

/* ------------------------------------------------------------------ */
/* Output                                                             */
/* ------------------------------------------------------------------ */

const models = {
    spell_ring: ringGeo(),
    spell_beam: beamGeo(),
    spell_shield: shieldGeo(),
    spell_domain: domainGeo(),
    spell_barrier: barrierGeo(),
    spell_impact: impactGeo(),
    spell_aura: auraGeo(),
    spell_pillar: pillarGeo(),
    spell_rune: runeGeo(),
    spell_patronus: patronusGeo(),
    spell_shrine: shrineGeo(),
    spell_mahito_hands: mahitoHandsGeo(),
    spell_ratio_slash: ratioSlashGeo(),
    spell_nails: nailsGeo(),
    spell_serpent: serpentGeo(),
    spell_skull: skullGeo()
};

for (const [name, model] of Object.entries(models)) {
    fs.writeFileSync(path.join(GEO_DIR, `${name}.geo.json`), JSON.stringify(model, null, 2));
    fs.writeFileSync(path.join(TEX_DIR, `${name}.png`), makeTexture(name.replace('spell_', '')));
}

fs.writeFileSync(path.join(ANIM_DIR, 'spell_vfx.animation.json'), JSON.stringify({
    format_version: '1.8.0',
    animations: {}
}, null, 2));

console.log('Generated VFX assets:');
for (const name of Object.keys(models)) {
    console.log(`  ${name}.geo.json  ${name}.png`);
}
console.log('  spell_vfx.animation.json');
