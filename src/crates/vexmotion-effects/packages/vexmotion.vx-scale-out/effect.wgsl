// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Scale Out: see effect.toml.

struct Params { spin: f32, shadow: f32 }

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
    let t = vx_ease(progress);
    let k = max(1.0 - t, 0.001);
    let a = params.spin * DEG * t;
    let c = cos(a);
    let s = sin(a);
    let p = (uv - vec2<f32>(0.5)) * vec2<f32>(asp, 1.0);
    let q = vec2<f32>(c * p.x + s * p.y, -s * p.x + c * p.y) / k;
    let o = q / vec2<f32>(asp, 1.0) + vec2<f32>(0.5);
    let back = to_at((uv - vec2<f32>(0.5)) / (1.15 - 0.15 * t) + vec2<f32>(0.5));
    if (o.x >= 0.0 && o.x <= 1.0 && o.y >= 0.0 && o.y <= 1.0) {
        return from_at(o);
    }
    let edge = max(abs(q.x) / (asp * 0.5), abs(q.y) / 0.5);
    let shade = 1.0 - params.shadow / 100.0 * 0.6 * (1.0 - smoothstep(1.0, 1.35, edge));
    return vec4<f32>(back.rgb * shade, back.a);
}
