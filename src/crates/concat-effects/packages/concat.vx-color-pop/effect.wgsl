// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Colour Pop: see effect.toml.

struct Params { hue: f32, range: f32, softness: f32 }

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
    let y = dot(c.rgb, vec3<f32>(0.299, 0.587, 0.114));
    let i = dot(c.rgb, vec3<f32>(0.596, -0.274, -0.322));
    let q = dot(c.rgb, vec3<f32>(0.211, -0.523, 0.312));
    let ang = atan2(q, i);
    let target_angle = params.hue * DEG;
    let diff = abs(fract((ang - target_angle) / TAU + 0.5) - 0.5) * 360.0;
    let strong = length(vec2<f32>(i, q));
    let edge = max(params.range, 1.0);
    let keep = (1.0 - smoothstep(edge * (1.0 - params.softness / 100.0 * 0.9), edge, diff)) * smoothstep(0.02, 0.1, strong);
    return vec4<f32>(mix(vec3<f32>(y), c.rgb, keep), c.a);
}
