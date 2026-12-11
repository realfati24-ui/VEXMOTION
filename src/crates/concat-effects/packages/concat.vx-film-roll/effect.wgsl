// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Film Roll: see effect.toml.

struct Params { gap: f32, direction: f32 }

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
    let gap = params.gap / 100.0;
    var y = uv.y;
    if (params.direction > 0.5) {
        y = 1.0 - y;
    }
    let yf = y + vx_ease(p) * (1.0 + gap);
    var uvf = vec2<f32>(uv.x, yf);
    var uvt = vec2<f32>(uv.x, yf - 1.0 - gap);
    if (params.direction > 0.5) {
        uvf.y = 1.0 - uvf.y;
        uvt.y = 1.0 - uvt.y;
    }
    if (yf < 1.0) {
        return from_at(uvf);
    }
    if (yf < 1.0 + gap) {
        let a = vx_aspect();
        let hx = fract(uv.x * a * 9.0);
        let hole = step(0.3, hx) * step(hx, 0.7);
        let band = (yf - 1.0) / max(gap, 0.001);
        let punch = hole * step(0.35, band) * step(band, 0.65);
        return vec4<f32>(vec3<f32>(0.02) + vec3<f32>(0.5) * punch, 1.0);
    }
    return to_at(uvt);
}
