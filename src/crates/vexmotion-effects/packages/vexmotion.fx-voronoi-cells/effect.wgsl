// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Voronoi Cells: see effect.toml.

struct Params { cells: f32, edge: f32, jitter: f32, speed: f32 }

const DEG: f32 = 0.017453293;
const TAU: f32 = 6.28318531;

fn vx_at(uv: vec2<f32>) -> vec4<f32> {
    return sample_premultiplied(clamp(uv, vec2<f32>(0.0), vec2<f32>(1.0)));
}

fn vx_straight(c: vec4<f32>) -> vec4<f32> {
    return vec4<f32>(c.rgb / max(c.a, 0.000001), c.a);
}

fn vx_luma(c: vec3<f32>) -> f32 {
    return dot(c, vec3<f32>(0.299, 0.587, 0.114));
}

fn vx_hash(p: vec2<f32>) -> f32 {
    return fract(sin(dot(p, vec2<f32>(127.1, 311.7))) * 43758.5453);
}

fn vx_mod(x: f32, y: f32) -> f32 {
    return x - y * floor(x / y);
}

fn vx_enc(c: vec3<f32>) -> vec3<f32> {
    return pow(max(c, vec3<f32>(0.0)), vec3<f32>(0.45454545));
}

fn vx_dec(c: vec3<f32>) -> vec3<f32> {
    return pow(max(c, vec3<f32>(0.0)), vec3<f32>(2.2));
}

fn vx_rot(p: vec2<f32>, a: f32) -> vec2<f32> {
    let s = sin(a);
    let c = cos(a);
    return vec2<f32>(p.x * c - p.y * s, p.x * s + p.y * c);
}

fn vx_noise(p: vec2<f32>) -> f32 {
    let i = floor(p);
    let f = fract(p);
    let u = f * f * (vec2<f32>(3.0) - 2.0 * f);
    let a = vx_hash(i);
    let b = vx_hash(i + vec2<f32>(1.0, 0.0));
    let c = vx_hash(i + vec2<f32>(0.0, 1.0));
    let d = vx_hash(i + vec2<f32>(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

fn vx_hsv(c: vec3<f32>) -> vec3<f32> {
    let k = vec4<f32>(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
    let p = mix(vec4<f32>(c.bg, k.wz), vec4<f32>(c.gb, k.xy), step(c.b, c.g));
    let q = mix(vec4<f32>(p.xyw, c.r), vec4<f32>(c.r, p.yzx), step(p.x, c.r));
    let d = q.x - min(q.w, q.y);
    let e = 1.0e-10;
    return vec3<f32>(abs(q.z + (q.w - q.y) / (6.0 * d + e)), d / (q.x + e), q.x);
}

fn vx_rgb(c: vec3<f32>) -> vec3<f32> {
    let k = vec4<f32>(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
    let p = abs(fract(c.xxx + k.xyz) * 6.0 - k.www);
    return c.z * mix(k.xxx, clamp(p - k.xxx, vec3<f32>(0.0), vec3<f32>(1.0)), c.y);
}

fn vx_aspect() -> f32 {
    return frame.size.x / max(frame.size.y, 1.0);
}

fn rad2(percent: f32) -> vec2<f32> {
    return vec2<f32>(percent / 100.0 / vx_aspect(), percent / 100.0);
}

// The picture, transparent beyond its own edges.
fn vx_in(uv: vec2<f32>) -> vec4<f32> {
    let inside = step(0.0, uv.x) * step(uv.x, 1.0) * step(0.0, uv.y) * step(uv.y, 1.0);
    return sample_premultiplied(clamp(uv, vec2<f32>(0.0), vec2<f32>(1.0))) * inside;
}

// A soft, round blur of radius r (in uv), 25 taps, premultiplied. With `open`
// set the picture is transparent past its edges, so a blur pulls them in.
fn blur_at(uv: vec2<f32>, r: vec2<f32>, open: bool) -> vec4<f32> {
    var acc = select(vx_at(uv), vx_in(uv), open) * 0.16;
    var wsum = 0.16;
    for (var ring = 1; ring <= 3; ring++) {
        let fr = f32(ring) / 3.0;
        let w = exp(-fr * fr * 2.0);
        for (var i = 0; i < 8; i++) {
            let a = (f32(i) + f32(ring) * 0.5) * 0.7853982;
            let p = uv + vec2<f32>(cos(a), sin(a)) * r * fr;
            acc += select(vx_at(p), vx_in(p), open) * w;
            wsum += w;
        }
    }
    return acc / wsum;
}

// A colour from hue (degrees), saturation and brightness (percent), in linear light.
fn tint(h: f32, s: f32, v: f32) -> vec3<f32> {
    return vx_dec(vx_rgb(vec3<f32>(fract(h / 360.0), clamp(s / 100.0, 0.0, 1.0), clamp(v / 100.0, 0.0, 1.0))));
}

fn fbm(p: vec2<f32>) -> f32 {
    var v = 0.0;
    var a = 0.5;
    var q = p;
    for (var i = 0; i < 5; i++) {
        v += a * vx_noise(q);
        q = q * 2.03 + vec2<f32>(17.1, 9.2);
        a *= 0.5;
    }
    return v;
}

fn hash2(p: vec2<f32>) -> vec2<f32> {
    return vec2<f32>(vx_hash(p), vx_hash(p + vec2<f32>(41.3, 17.7)));
}

// The picture's colour, straight, at uv.
fn pic(uv: vec2<f32>) -> vec4<f32> {
    return vx_straight(vx_at(uv));
}

// One transformed copy of the picture (premultiplied), transparent beyond its edges.
fn copy_at(uv: vec2<f32>, centre: vec2<f32>, off: vec2<f32>, sc: f32, rot: f32) -> vec4<f32> {
    let asp = vx_aspect();
    var q = (uv - centre - off) * vec2<f32>(asp, 1.0);
    q = vx_rot(q, -rot) / max(sc, 0.02);
    return vx_in(centre + q / vec2<f32>(asp, 1.0));
}

// A hexagon grid: (local position in the cell, the cell's centre), in a space where one cell is about 1 across.
fn hexcell(p: vec2<f32>) -> vec4<f32> {
    let s = vec2<f32>(1.0, 1.7320508);
    let h = s * 0.5;
    let a = vec2<f32>(vx_mod(p.x, s.x), vx_mod(p.y, s.y)) - h;
    let b = vec2<f32>(vx_mod(p.x - h.x, s.x), vx_mod(p.y - h.y, s.y)) - h;
    let gv = select(b, a, dot(a, a) < dot(b, b));
    return vec4<f32>(gv, p - gv);
}

fn effect(uv: vec2<f32>) -> vec4<f32> {
    let asp = vx_aspect();
    let p = vec2<f32>(uv.x * asp, uv.y) * params.cells;
    let id = floor(p);
    let f = fract(p);
    var best = 9.0;
    var second = 9.0;
    var bestc = vec2<f32>(0.0);
    for (var j = -1; j <= 1; j++) {
        for (var i = -1; i <= 1; i++) {
            let g = vec2<f32>(f32(i), f32(j));
            let h = hash2(id + g);
            let o = g + mix(vec2<f32>(0.5), vec2<f32>(0.5) + 0.5 * sin(h * 6.2831853 + frame.clip_time * params.speed), params.jitter / 100.0) - f;
            let d = dot(o, o);
            if (d < best) { second = best; best = d; bestc = id + g + vec2<f32>(0.5); }
            else if (d < second) { second = d; }
        }
    }
    let s = pic(vec2<f32>(bestc.x / asp, bestc.y) / params.cells);
    let edge = smoothstep(0.0, 0.08, sqrt(second) - sqrt(best));
    return vec4<f32>(s.rgb * mix(1.0, edge, params.edge / 100.0), s.a);
}
