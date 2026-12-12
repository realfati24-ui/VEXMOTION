// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Burn Dissolve: see effect.toml.

struct Params { scale: f32, edge: f32 }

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
    let w = params.edge / 100.0;
    let n = vx_noise(uv * vec2<f32>(params.scale * asp, params.scale)) * 0.65 + vx_noise(uv * vec2<f32>(params.scale * asp, params.scale) * 2.3) * 0.35;
    let thr = clamp(progress, 0.0, 1.0) * (1.0 + w);
    let gone = step(n, thr - w);
    let band = step(n, thr) * (1.0 - gone);
    let base = mix(from_at(uv), to_at(uv), gone);
    let glow = mix(vec3<f32>(1.0, 0.25, 0.02), vec3<f32>(1.0, 0.8, 0.3), clamp((thr - n) / max(w, 0.001), 0.0, 1.0));
    return vec4<f32>(mix(base.rgb, glow * 1.2, band * 0.92), base.a);
}
