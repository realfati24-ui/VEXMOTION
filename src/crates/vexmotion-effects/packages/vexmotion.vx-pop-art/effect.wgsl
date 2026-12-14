// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Pop Art: see effect.toml.

struct Params { amount: f32, outline: f32, palette: f32 }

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

fn vx_mod(x: f32, y: f32) -> f32 {
    return x - y * floor(x / y);
}

fn vx_enc(c: vec3<f32>) -> vec3<f32> {
    return pow(max(c, vec3<f32>(0.0)), vec3<f32>(0.45454545));
}

fn vx_dec(c: vec3<f32>) -> vec3<f32> {
    return pow(max(c, vec3<f32>(0.0)), vec3<f32>(2.2));
}

fn vx_rot(p: vec2<f32>, a: f32) -> vec2<f32> {
    let s = sin(a);
    let c = cos(a);
    return vec2<f32>(p.x * c - p.y * s, p.x * s + p.y * c);
}

fn vx_noise(p: vec2<f32>) -> f32 {
    let i = floor(p);
    let f = fract(p);
    let u = f * f * (vec2<f32>(3.0) - 2.0 * f);
    let a = vx_hash(i);
    let b = vx_hash(i + vec2<f32>(1.0, 0.0));
    let c = vx_hash(i + vec2<f32>(0.0, 1.0));
    let d = vx_hash(i + vec2<f32>(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

fn vx_hsv(c: vec3<f32>) -> vec3<f32> {
    let k = vec4<f32>(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
    let p = mix(vec4<f32>(c.bg, k.wz), vec4<f32>(c.gb, k.xy), step(c.b, c.g));
    let q = mix(vec4<f32>(p.xyw, c.r), vec4<f32>(c.r, p.yzx), step(p.x, c.r));
    let d = q.x - min(q.w, q.y);
    let e = 1.0e-10;
    return vec3<f32>(abs(q.z + (q.w - q.y) / (6.0 * d + e)), d / (q.x + e), q.x);
}

fn vx_rgb(c: vec3<f32>) -> vec3<f32> {
    let k = vec4<f32>(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
    let p = abs(fract(c.xxx + k.xyz) * 6.0 - k.www);
    return c.z * mix(k.xxx, clamp(p - k.xxx, vec3<f32>(0.0), vec3<f32>(1.0)), c.y);
}

fn vx_aspect() -> f32 {
    return frame.size.x / max(frame.size.y, 1.0);
}

fn effect(uv: vec2<f32>) -> vec4<f32> {
    let c = vx_straight(vx_at(uv));
    let l = vx_luma(vx_enc(c.rgb));
    var a = vec3<f32>(0.04, 0.03, 0.18);
    var b = vec3<f32>(0.85, 0.1, 0.25);
    var d = vec3<f32>(1.0, 0.8, 0.1);
    var e = vec3<f32>(1.0, 0.97, 0.88);
    if (params.palette > 1.5) {
        a = vec3<f32>(0.02, 0.1, 0.2); b = vec3<f32>(0.0, 0.6, 0.8); d = vec3<f32>(0.4, 0.9, 0.5); e = vec3<f32>(1.0, 1.0, 0.9);
    } else if (params.palette > 0.5) {
        a = vec3<f32>(0.1, 0.02, 0.2); b = vec3<f32>(0.9, 0.2, 0.6); d = vec3<f32>(0.2, 0.8, 1.0); e = vec3<f32>(1.0, 0.95, 0.5);
    }
    var col = a;
    if (l > 0.75) { col = e; } else if (l > 0.5) { col = d; } else if (l > 0.25) { col = b; }
    let px = vec2<f32>(1.5) / max(frame.size, vec2<f32>(1.0));
    let gx = vx_luma(vx_straight(vx_at(uv + vec2<f32>(px.x, 0.0))).rgb) - vx_luma(vx_straight(vx_at(uv - vec2<f32>(px.x, 0.0))).rgb);
    let gy = vx_luma(vx_straight(vx_at(uv + vec2<f32>(0.0, px.y))).rgb) - vx_luma(vx_straight(vx_at(uv - vec2<f32>(0.0, px.y))).rgb);
    let edge = clamp(length(vec2<f32>(gx, gy)) * 6.0, 0.0, 1.0) * params.outline / 100.0;
    let poster = mix(vx_dec(col), vec3<f32>(0.0), edge);
    return vec4<f32>(mix(c.rgb, poster, params.amount / 100.0), c.a);
}
