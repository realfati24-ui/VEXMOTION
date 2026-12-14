// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Night Vision: see effect.toml.

struct Params { gain: f32, noise: f32, vignette: f32 }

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

fn effect(uv: vec2<f32>) -> vec4<f32> {
    let c = vx_straight(vx_at(uv));
    let l = vx_luma(c.rgb) * params.gain / 100.0;
    let n = (vx_hash(uv * frame.size + vec2<f32>(frame.clip_time * 57.0)) - 0.5) * params.noise / 100.0;
    let v = 1.0 - params.vignette / 100.0 * clamp(length(uv - vec2<f32>(0.5)) * 1.5, 0.0, 1.0);
    let g = clamp(l + n, 0.0, 1.2) * v;
    return vec4<f32>(vec3<f32>(0.12, 1.0, 0.25) * g, c.a);
}
