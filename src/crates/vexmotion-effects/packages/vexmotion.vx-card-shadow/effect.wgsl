// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Card Shadow: see effect.toml.

struct Params { scale: f32, radius: f32, shadow: f32, blur: f32 }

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

fn vx_hue(h: f32) -> vec3<f32> {
    return clamp(abs(fract(vec3<f32>(h) + vec3<f32>(1.0, 0.666667, 0.333333)) * 6.0 - vec3<f32>(3.0)) - vec3<f32>(1.0), vec3<f32>(0.0), vec3<f32>(1.0));
}

fn rounded(p: vec2<f32>, b: vec2<f32>, r: f32) -> f32 {
    let q = abs(p) - (b - vec2<f32>(r));
    return length(max(q, vec2<f32>(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

fn effect(uv: vec2<f32>) -> vec4<f32> {
    let asp = frame.size.x / max(frame.size.y, 1.0);
    let s = params.scale / 100.0;
    let r = clamp(params.radius / 100.0, 0.0, 0.5) * s;
    let p = (uv - vec2<f32>(0.5)) * vec2<f32>(asp, 1.0);
    let b = vec2<f32>(asp * 0.5, 0.5) * s;
    let px = 1.0 / max(frame.size.y, 1.0);
    let d = rounded(p, b, r);
    let card = clamp(0.5 - d / px, 0.0, 1.0);
    let sd = rounded(p - vec2<f32>(0.0, 0.025), b, r);
    let sh = (1.0 - smoothstep(0.0, params.blur / 100.0, sd)) * params.shadow / 100.0 * 0.8;
    let o = (uv - vec2<f32>(0.5)) / s + vec2<f32>(0.5);
    let c = vx_straight(vx_at(clamp(o, vec2<f32>(0.0), vec2<f32>(1.0))));
    let ca = card * c.a;
    let oa = ca + sh * (1.0 - ca);
    return vec4<f32>(c.rgb * ca / max(oa, 0.000001), oa);
}
