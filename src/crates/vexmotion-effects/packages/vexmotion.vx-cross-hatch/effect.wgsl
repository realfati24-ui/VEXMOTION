// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Cross Hatch: see effect.toml.

struct Params { size: f32, colour: f32 }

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
    let l = vx_luma(c.rgb);
    let p = uv * frame.size / max(params.size, 1.0);
    var ink = 0.0;
    if (l < 0.78) { ink = max(ink, step(0.55, fract(p.x + p.y))); }
    if (l < 0.55) { ink = max(ink, step(0.55, fract(p.x - p.y))); }
    if (l < 0.32) { ink = max(ink, step(0.55, fract(p.y * 1.4))); }
    let paper = 1.0 - ink * 0.88;
    let rgb = mix(vec3<f32>(paper), c.rgb * paper, params.colour / 100.0);
    return vec4<f32>(rgb, c.a);
}
