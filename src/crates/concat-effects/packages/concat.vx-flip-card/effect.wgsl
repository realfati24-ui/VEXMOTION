// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Flip Card: see effect.toml.

struct Params { axis: f32, shade: f32 }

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

fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
    let p = clamp(progress, 0.0, 1.0);
    let s = cos(p * VX_PI);
    let k = max(abs(s), 0.0001);
    var q = uv - vec2<f32>(0.5);
    if (params.axis < 0.5) {
        q.x = q.x / k;
    } else {
        q.y = q.y / k;
    }
    q = q + vec2<f32>(0.5);
    let inside = q.x >= 0.0 && q.x <= 1.0 && q.y >= 0.0 && q.y <= 1.0;
    var c = vec4<f32>(0.0, 0.0, 0.0, 1.0);
    if (inside) {
        if (s > 0.0) {
            c = from_at(q);
        } else {
            c = to_at(q);
        }
        let lit = mix(1.0, k, params.shade / 100.0);
        c = vec4<f32>(c.rgb * lit, c.a);
    }
    return c;
}
