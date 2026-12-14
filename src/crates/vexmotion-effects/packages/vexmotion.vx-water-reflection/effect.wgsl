// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Water Reflection: see effect.toml.

struct Params { horizon: f32, ripple: f32, darkness: f32 }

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
    let h = params.horizon / 100.0;
    if (uv.y <= h) {
        return vx_straight(vx_at(uv));
    }
    let depth = uv.y - h;
    let t = frame.clip_time;
    let wob = sin(uv.y * 90.0 + t * 3.0) * params.ripple / 100.0 * depth * 4.0;
    let c = vx_straight(vx_at(vec2<f32>(uv.x + wob, 2.0 * h - uv.y)));
    let dim = 1.0 - params.darkness / 100.0 * clamp(depth * 2.0 + 0.2, 0.0, 1.0);
    return vec4<f32>(c.rgb * dim, c.a);
}
