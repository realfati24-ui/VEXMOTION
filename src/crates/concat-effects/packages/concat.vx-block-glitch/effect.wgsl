// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Block Glitch: see effect.toml.

struct Params { size: f32, amount: f32, rate: f32 }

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

fn effect(uv: vec2<f32>) -> vec4<f32> {
    let cell = floor(uv * frame.size / max(params.size, 4.0));
    let tick = floor(frame.clip_time * params.rate);
    let h = vx_hash(cell + vec2<f32>(tick * 7.1, tick * 3.3));
    let base = vx_at(uv);
    if (h > params.amount / 100.0 * 0.35) {
        return vx_straight(base);
    }
    let d = (vec2<f32>(vx_hash(cell + vec2<f32>(11.0, tick)), vx_hash(cell + vec2<f32>(23.0, tick))) - vec2<f32>(0.5)) * 0.2;
    let r = vx_at(uv + d * 1.3).r;
    let g = vx_at(uv + d).g;
    let b = vx_at(uv + d * 0.7).b;
    return vx_straight(vec4<f32>(r, g, b, base.a));
}
