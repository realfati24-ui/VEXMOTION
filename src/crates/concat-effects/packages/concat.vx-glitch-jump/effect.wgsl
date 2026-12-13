// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Glitch Jump: see effect.toml.

struct Params { amount: f32, speed: f32, chance: f32, blur: f32 }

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

const PIVOT: vec2<f32> = vec2<f32>(0.5, 0.5);

struct Pose { off: vec2<f32>, sc: vec2<f32>, rot: f32 }

fn pose(t: f32) -> Pose {
    let s = floor(t * params.speed * 8.0);
    let on = step(1.0 - params.chance / 100.0, vx_hash(vec2<f32>(s, 0.0)));
    let o = (vec2<f32>(vx_hash(vec2<f32>(s, 1.0)), vx_hash(vec2<f32>(s, 2.0))) - vec2<f32>(0.5)) * 2.0 * params.amount / 100.0;
    return Pose(o * on, vec2<f32>(1.0 + 0.1 * on * (vx_hash(vec2<f32>(s, 4.0)) - 0.5)), (vx_hash(vec2<f32>(s, 3.0)) - 0.5) * 6.0 * DEG * on);
}

fn effect(uv: vec2<f32>) -> vec4<f32> {
    let asp = vx_aspect();
    let shutter = params.blur / 100.0 * 0.09;
    var acc = vec4<f32>(0.0);
    for (var i = 0; i < 12; i++) {
        let k = f32(i) / 11.0;
        let p = pose(frame.clip_time - shutter * k);
        let sc = vec2<f32>(
            select(p.sc.x, 0.02, abs(p.sc.x) < 0.02),
            select(p.sc.y, 0.02, abs(p.sc.y) < 0.02),
        );
        var q = (uv - PIVOT - p.off) * vec2<f32>(asp, 1.0);
        q = vx_rot(q, -p.rot) / sc;
        let src = q / vec2<f32>(asp, 1.0) + PIVOT;
        let inside = step(0.0, src.x) * step(src.x, 1.0) * step(0.0, src.y) * step(src.y, 1.0);
        acc += sample_premultiplied(clamp(src, vec2<f32>(0.0), vec2<f32>(1.0))) * inside;
    }
    return vx_straight(acc / 12.0);
}
