// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Swirl Cut: see effect.toml.

struct Params { twist: f32 }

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
    let asp = frame.size.x / max(frame.size.y, 1.0);
    let t = clamp(progress, 0.0, 1.0);
    let p = (uv - vec2<f32>(0.5)) * vec2<f32>(asp, 1.0);
    let d = length(p);
    let a = params.twist * DEG * sin(t * PI) * (1.0 - clamp(d * 1.6, 0.0, 1.0));
    let c = cos(a);
    let s = sin(a);
    let q = vec2<f32>(c * p.x - s * p.y, s * p.x + c * p.y) / vec2<f32>(asp, 1.0) + vec2<f32>(0.5);
    return mix(from_at(q), to_at(q), vx_ease((t - 0.25) * 2.0));
}
