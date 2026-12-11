// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Star Wipe: see effect.toml.

struct Params { turns: f32, points: f32 }

const VX_PI: f32 = 3.14159265;
const VX_TAU: f32 = 6.28318531;
const VX_DEG: f32 = 0.017453293;

fn vx_aspect() -> f32 {
    return frame.size.x / frame.size.y;
}

fn vx_ease(t: f32) -> f32 {
    let q = clamp(t, 0.0, 1.0);
    return q * q * (3.0 - 2.0 * q);
}

fn vx_out_cubic(t: f32) -> f32 {
    let q = 1.0 - clamp(t, 0.0, 1.0);
    return 1.0 - q * q * q;
}

fn vx_back(t: f32, s: f32) -> f32 {
    let q = clamp(t, 0.0, 1.0) - 1.0;
    return 1.0 + (s + 1.0) * q * q * q + s * q * q;
}

// A point folded back into the picture, as a mirror at each edge would.
fn vx_fold(uv: vec2<f32>) -> vec2<f32> {
    let m = abs(uv - 2.0 * floor(uv * 0.5 + vec2<f32>(0.5)));
    return clamp(m, vec2<f32>(0.0), vec2<f32>(1.0));
}

// Two straight-alpha pictures mixed by `m`, through premultiplied light.
fn vx_mix(a: vec4<f32>, b: vec4<f32>, m: f32) -> vec4<f32> {
    let pa = vec4<f32>(a.rgb * a.a, a.a);
    let pb = vec4<f32>(b.rgb * b.a, b.a);
    let r = mix(pa, pb, clamp(m, 0.0, 1.0));
    return vec4<f32>(r.rgb / max(r.a, 0.000001), r.a);
}

fn vx_noise(p: vec2<f32>, seed: f32) -> f32 {
    let i = floor(p);
    let f = fract(p);
    let u = f * f * (3.0 - 2.0 * f);
    let a = hash(i, seed);
    let b = hash(i + vec2<f32>(1.0, 0.0), seed);
    let c = hash(i + vec2<f32>(0.0, 1.0), seed);
    let d = hash(i + vec2<f32>(1.0, 1.0), seed);
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

fn vx_star(p: vec2<f32>, r: f32, rf: f32) -> f32 {
    let k1 = vec2<f32>(0.809016994375, -0.587785252292);
    let k2 = vec2<f32>(-k1.x, k1.y);
    var q = vec2<f32>(abs(p.x), p.y);
    q = q - 2.0 * max(dot(k1, q), 0.0) * k1;
    q = q - 2.0 * max(dot(k2, q), 0.0) * k2;
    q.x = abs(q.x);
    q.y = q.y - r;
    let ba = rf * vec2<f32>(-k1.y, k1.x) - vec2<f32>(0.0, 1.0);
    let h = clamp(dot(q, ba) / dot(ba, ba), 0.0, r);
    return length(q - ba * h) * sign(q.y * ba.x - q.x * ba.y);
}

fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
    let p = clamp(progress, 0.0, 1.0);
    let a = vx_aspect();
    let hyp = sqrt(a * a + 1.0);
    let rf = params.points / 100.0 + 0.2;
    let r = vx_ease(p) * 3.4 * hyp;
    let ang = params.turns * VX_TAU * p;
    var q = (uv - vec2<f32>(0.5)) * vec2<f32>(a, 1.0) * 2.0;
    q.y = -q.y;
    let c = cos(ang);
    let s = sin(ang);
    q = vec2<f32>(c * q.x - s * q.y, s * q.x + c * q.y);
    let d = vx_star(q, max(r, 0.0001), rf);
    var m = 1.0 - smoothstep(-0.01, 0.01, d);
    if (p >= 0.999) {
        m = 1.0;
    }
    return vx_mix(from_at(uv), to_at(uv), m);
}
