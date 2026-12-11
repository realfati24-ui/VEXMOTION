// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Whirl Zoom: see effect.toml.

struct Params { turns: f32, strength: f32 }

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

fn ease_in_out(p: f32) -> f32 {
    return p * p * (3.0 - 2.0 * p);
}

fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
    let p = clamp(progress, 0.0, 1.0);
    let st = params.strength / 100.0;
    let peak = log(1.0 + 2.0 * st);
    var amt = ease_in_out(clamp(p * 2.0, 0.0, 1.0));
    var side = 0;
    var sign_ = 1.0;
    if (p >= 0.5) {
        side = 1;
        amt = 1.0 - ease_in_out(clamp(p * 2.0 - 1.0, 0.0, 1.0));
        sign_ = -1.0;
    }
    let a = vx_aspect();
    let bell = sin(VX_PI * p);
    var acc = vec4<f32>(0.0);
    for (var i = 0; i < 12; i++) {
        let s = f32(i) / 11.0;
        let zoom = peak * amt * (1.0 - 0.35 * bell * s);
        let th = sign_ * params.turns * VX_DEG * amt * (1.0 - 0.35 * bell * s);
        var d = (uv - vec2<f32>(0.5)) * vec2<f32>(a, 1.0) * exp(-zoom);
        let c = cos(th);
        let sn = sin(th);
        d = vec2<f32>(c * d.x - sn * d.y, sn * d.x + c * d.y);
        let q = vx_fold(vec2<f32>(d.x / a, d.y) + vec2<f32>(0.5));
        var col = from_at(q);
        if (side == 1) {
            col = to_at(q);
        }
        acc += vec4<f32>(col.rgb * col.a, col.a);
    }
    let m = acc / 12.0;
    return vec4<f32>(m.rgb / max(m.a, 0.000001), m.a);
}
