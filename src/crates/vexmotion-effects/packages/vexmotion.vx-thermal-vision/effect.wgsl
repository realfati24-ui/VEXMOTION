// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Thermal Vision: see effect.toml.

struct Params { gain: f32 }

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
    let l = clamp(vx_luma(c.rgb) * params.gain / 100.0, 0.0, 1.0);
    var col = mix(vec3<f32>(0.0, 0.0, 0.15), vec3<f32>(0.4, 0.0, 0.6), smoothstep(0.0, 0.25, l));
    col = mix(col, vec3<f32>(0.95, 0.1, 0.1), smoothstep(0.25, 0.5, l));
    col = mix(col, vec3<f32>(1.0, 0.65, 0.0), smoothstep(0.5, 0.75, l));
    col = mix(col, vec3<f32>(1.0, 1.0, 0.8), smoothstep(0.75, 1.0, l));
    return vec4<f32>(col, c.a);
}
