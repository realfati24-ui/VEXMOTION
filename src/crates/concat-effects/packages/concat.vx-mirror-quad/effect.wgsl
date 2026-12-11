// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Mirror Quad: see effect.toml.

struct Params { mode: f32, x: f32, y: f32 }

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
    let c = vec2<f32>(params.x, params.y) / 100.0;
    var q = uv;
    if (params.mode < 1.5) {
        if (params.mode < 0.5) {
            q.x = c.x - abs(uv.x - c.x);
        } else {
            q.y = c.y - abs(uv.y - c.y);
        }
    } else {
        q = c - abs(uv - c);
    }
    return vx_straight(vx_at(q));
}
