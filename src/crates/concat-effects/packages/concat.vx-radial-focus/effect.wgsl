// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Radial Focus: see effect.toml.

struct Params { clear: f32, blur: f32, x: f32, y: f32 }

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
    let asp = frame.size.x / max(frame.size.y, 1.0);
    let d = length((uv - vec2<f32>(params.x, params.y) / 100.0) * vec2<f32>(asp, 1.0));
    let k = smoothstep(params.clear / 100.0, params.clear / 100.0 + 0.4, d);
    let r = k * params.blur / max(frame.size.y, 1.0);
    var sum = vx_at(uv);
    for (var i = 0; i < 12; i++) {
        let a = f32(i) * 0.523599;
        sum += vx_at(uv + vec2<f32>(cos(a) / asp, sin(a)) * r);
    }
    return vx_straight(sum / 13.0);
}
