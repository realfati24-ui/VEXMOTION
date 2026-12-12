// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Heat Haze: see effect.toml.

struct Params { amount: f32, scale: f32, speed: f32 }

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
    let t = frame.clip_time * params.speed;
    var o = uv;
    o.x += sin(uv.y * params.scale * 3.0 + t * 4.0) * cos(uv.x * params.scale + t * 2.3) * params.amount / 100.0;
    o.y += sin(uv.x * params.scale * 2.0 - t * 3.1) * params.amount / 200.0;
    return vx_straight(vx_at(o));
}
