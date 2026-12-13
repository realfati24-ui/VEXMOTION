// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Find Edges: see effect.toml. Made by scripts/make_alight_effects.py.

struct Params { strength: f32, invert: f32 }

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

fn am_mod2(x: vec2<f32>, y: vec2<f32>) -> vec2<f32> {
    return x - y * floor(x / y);
}

fn am_luma_at(uv: vec2<f32>) -> f32 {
    let s = vx_straight(vx_at(uv));
    return vx_luma(vx_enc(s.rgb));
}

// Adds light to a premultiplied picture; the result is straight.
fn am_add(base: vec4<f32>, add: vec3<f32>) -> vec4<f32> {
    let a = clamp(base.a + max(add.r, max(add.g, add.b)) * (1.0 - base.a), 0.0, 1.0);
    return vec4<f32>((base.rgb + add) / max(a, 0.000001), a);
}

fn am_kelvin(k: f32) -> vec3<f32> {
    let t = clamp(k, 1000.0, 40000.0) / 100.0;
    var r = 255.0;
    var g = 0.0;
    var b = 255.0;
    if (t <= 66.0) {
        g = 99.4708025861 * log(t) - 161.1195681661;
    } else {
        r = 329.698727446 * pow(t - 60.0, -0.1332047592);
        g = 288.1221695283 * pow(t - 60.0, -0.0755148492);
    }
    if (t < 66.0) {
        if (t <= 19.0) {
            b = 0.0;
        } else {
            b = 138.5177312231 * log(t - 10.0) - 305.0447927307;
        }
    }
    return clamp(vec3<f32>(r, g, b) / 255.0, vec3<f32>(0.0), vec3<f32>(1.0));
}

fn am_hex(p: vec2<f32>) -> vec2<f32> {
    let r = vec2<f32>(1.0, 1.7320508);
    let h = r * 0.5;
    let a = am_mod2(p, r) - h;
    let b = am_mod2(p - h, r) - h;
    if (dot(a, a) < dot(b, b)) {
        return p - a;
    }
    return p - b;
}

fn effect(uv: vec2<f32>) -> vec4<f32> {
    let px = 1.0 / frame.size;
    let tl = am_luma_at(uv + vec2<f32>(-px.x, -px.y));
    let tc = am_luma_at(uv + vec2<f32>(0.0, -px.y));
    let tr = am_luma_at(uv + vec2<f32>(px.x, -px.y));
    let ml = am_luma_at(uv + vec2<f32>(-px.x, 0.0));
    let mr = am_luma_at(uv + vec2<f32>(px.x, 0.0));
    let bl = am_luma_at(uv + vec2<f32>(-px.x, px.y));
    let bc = am_luma_at(uv + vec2<f32>(0.0, px.y));
    let br = am_luma_at(uv + vec2<f32>(px.x, px.y));
    let gx = (tr + 2.0 * mr + br) - (tl + 2.0 * ml + bl);
    let gy = (bl + 2.0 * bc + br) - (tl + 2.0 * tc + tr);
    let edge = clamp(length(vec2<f32>(gx, gy)) * params.strength / 100.0, 0.0, 1.0);
    let v = mix(edge, 1.0 - edge, params.invert);
    let c = vx_straight(vx_at(uv));
    return vec4<f32>(vx_dec(vec3<f32>(v)), c.a);
}
