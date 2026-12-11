// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Anamorphic Streak: see effect.toml.

struct Params { threshold: f32, reach: f32, power: f32 }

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
    let base = vx_straight(vx_at(uv));
    var streak = 0.0;
    var w = 1.0;
    for (var i = 1; i <= 16; i++) {
        let d = f32(i) / 16.0 * params.reach / 100.0;
        let a = vx_luma(vx_straight(vx_at(uv + vec2<f32>(d, 0.0))).rgb);
        let b = vx_luma(vx_straight(vx_at(uv - vec2<f32>(d, 0.0))).rgb);
        streak += (max(a - params.threshold / 100.0, 0.0) + max(b - params.threshold / 100.0, 0.0)) * w;
        w *= 0.9;
    }
    let add = vec3<f32>(0.45, 0.65, 1.0) * streak * params.power / 100.0 * 0.35;
    return vec4<f32>(clamp(base.rgb + add, vec3<f32>(0.0), vec3<f32>(1.0)), base.a);
}
