// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Frosted Glass: see effect.toml.

struct Params { amount: f32, grain: f32 }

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
    var sum = vec4<f32>(0.0);
    for (var i = 0; i < 10; i++) {
        let seed = uv * frame.size + vec2<f32>(f32(i) * 13.7, f32(i) * 5.3);
        let d = (vec2<f32>(vx_hash(seed), vx_hash(seed + vec2<f32>(31.0, 17.0))) - vec2<f32>(0.5)) * params.amount / max(frame.size, vec2<f32>(1.0));
        sum += vx_at(uv + d);
    }
    let c = vx_straight(sum / 10.0);
    let n = (vx_hash(uv * frame.size) - 0.5) * params.grain / 100.0 * 0.15;
    return vec4<f32>(clamp(c.rgb + vec3<f32>(n), vec3<f32>(0.0), vec3<f32>(1.0)), c.a);
}
