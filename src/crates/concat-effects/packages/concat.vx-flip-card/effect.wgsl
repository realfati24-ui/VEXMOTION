// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Flip Card: see effect.toml.

struct Params { axis: f32 }

const PI: f32 = 3.14159265;
const TAU: f32 = 6.28318531;
const DEG: f32 = 0.017453293;

fn vx_hash(p: vec2<f32>) -> f32 {
    return fract(sin(dot(p, vec2<f32>(127.1, 311.7))) * 43758.5453);
}

fn vx_noise(p: vec2<f32>) -> f32 {
    let i = floor(p);
    let f = fract(p);
    let u = f * f * (3.0 - 2.0 * f);
    let a = vx_hash(i);
    let b = vx_hash(i + vec2<f32>(1.0, 0.0));
    let c = vx_hash(i + vec2<f32>(0.0, 1.0));
    let d = vx_hash(i + vec2<f32>(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

fn vx_hue(h: f32) -> vec3<f32> {
    return clamp(abs(fract(vec3<f32>(h) + vec3<f32>(1.0, 0.666667, 0.333333)) * 6.0 - vec3<f32>(3.0)) - vec3<f32>(1.0), vec3<f32>(0.0), vec3<f32>(1.0));
}

fn vx_ease(p: f32) -> f32 {
    let t = clamp(p, 0.0, 1.0);
    return t * t * (3.0 - 2.0 * t);
}

fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
    let t = clamp(progress, 0.0, 1.0);
    let s = max(abs(cos(t * PI)), 0.02);
    var o = vec2<f32>((uv.x - 0.5) / s + 0.5, (uv.y - 0.5) / (0.85 + 0.15 * s) + 0.5);
    if (params.axis > 0.5) {
        o = vec2<f32>((uv.x - 0.5) / (0.85 + 0.15 * s) + 0.5, (uv.y - 0.5) / s + 0.5);
    }
    if (o.x < 0.0 || o.x > 1.0 || o.y < 0.0 || o.y > 1.0) {
        return vec4<f32>(0.02, 0.02, 0.03, 1.0);
    }
    if (t < 0.5) {
        return from_at(o);
    }
    return to_at(o);
}
