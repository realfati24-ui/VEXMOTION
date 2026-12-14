// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Polaroid Frame: see effect.toml.

struct Params { border: f32, bottom: f32, paper: f32 }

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
    let b = params.border / 100.0;
    let bt = params.bottom / 100.0;
    var paper = vec3<f32>(0.97, 0.97, 0.95);
    if (params.paper > 1.5) {
        paper = vec3<f32>(0.06, 0.06, 0.07);
    } else if (params.paper > 0.5) {
        paper = vec3<f32>(0.96, 0.92, 0.82);
    }
    let size = vec2<f32>(max(1.0 - 2.0 * b, 0.05), max(1.0 - 2.0 * b - bt, 0.05));
    let o = (uv - vec2<f32>(b, b)) / size;
    if (o.x < 0.0 || o.x > 1.0 || o.y < 0.0 || o.y > 1.0) {
        return vec4<f32>(paper, 1.0);
    }
    let c = vx_straight(vx_at(o));
    return vec4<f32>(mix(paper, c.rgb, c.a), 1.0);
}
