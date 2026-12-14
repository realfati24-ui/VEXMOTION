// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Emboss: see effect.toml.

struct Params { strength: f32, angle: f32, colour: f32 }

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
    let a = params.angle * DEG;
    let px = vec2<f32>(cos(a), sin(a)) / max(frame.size, vec2<f32>(1.0)) * 1.5;
    let c = vx_straight(vx_at(uv));
    let hi = vx_luma(vx_straight(vx_at(uv + px)).rgb);
    let lo = vx_luma(vx_straight(vx_at(uv - px)).rgb);
    let g = clamp(0.5 + (hi - lo) * params.strength / 100.0, 0.0, 1.0);
    let rgb = mix(vec3<f32>(g), c.rgb * g * 2.0, params.colour / 100.0);
    return vec4<f32>(clamp(rgb, vec3<f32>(0.0), vec3<f32>(1.0)), c.a);
}
