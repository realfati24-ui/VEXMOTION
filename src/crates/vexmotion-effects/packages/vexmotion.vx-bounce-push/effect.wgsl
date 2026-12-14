// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Bounce Push: see effect.toml.

struct Params { direction: f32, bounce: f32 }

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
    let p = clamp(progress, 0.0, 1.0);
    let c1 = 3.0 * params.bounce / 100.0;
    let q = p - 1.0;
    let t = 1.0 + (c1 + 1.0) * q * q * q + c1 * q * q;
    var way = vec2<f32>(-1.0, 0.0);
    if (params.direction > 2.5) {
        way = vec2<f32>(0.0, 1.0);
    } else if (params.direction > 1.5) {
        way = vec2<f32>(0.0, -1.0);
    } else if (params.direction > 0.5) {
        way = vec2<f32>(1.0, 0.0);
    }
    let next = uv + way * (1.0 - t);
    if (next.x >= 0.0 && next.x <= 1.0 && next.y >= 0.0 && next.y <= 1.0) {
        return to_at(next);
    }
    let old = uv - way * t;
    if (old.x >= 0.0 && old.x <= 1.0 && old.y >= 0.0 && old.y <= 1.0) {
        return from_at(old);
    }
    return vec4<f32>(0.02, 0.02, 0.03, 1.0);
}
