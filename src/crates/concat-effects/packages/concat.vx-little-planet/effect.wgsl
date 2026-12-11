// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Little Planet: see effect.toml.

struct Params { zoom: f32, rotation: f32, spin: f32 }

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
    let p = (uv - vec2<f32>(0.5)) * vec2<f32>(asp, 1.0);
    let r = length(p) * 2.0 / (params.zoom / 100.0);
    let a = atan2(p.y, p.x) + (params.rotation + frame.clip_time * params.spin) * DEG;
    let o = vec2<f32>(fract(a / TAU + 0.5), clamp(1.0 - r, 0.0, 1.0));
    return vx_straight(vx_at(o));
}
