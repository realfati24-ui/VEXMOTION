// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Oil Paint: see effect.toml.

struct Params { radius: f32, sharp: f32 }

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
    let px = vec2<f32>(1.0) / max(frame.size, vec2<f32>(1.0));
    var best = 1.0e9;
    var out_rgb = vec3<f32>(0.0);
    var alpha = 0.0;
    for (var q = 0; q < 4; q++) {
        let sx = select(-1.0, 1.0, q % 2 == 1);
        let sy = select(-1.0, 1.0, q >= 2);
        var mean = vec3<f32>(0.0);
        var sq = 0.0;
        var a = 0.0;
        for (var j = 0; j < 3; j++) {
            for (var i = 0; i < 3; i++) {
                let o = vec2<f32>(f32(i) * sx, f32(j) * sy) * params.radius * 0.5 * px * 2.0;
                let s = vx_straight(vx_at(uv + o));
                mean += s.rgb;
                sq += dot(s.rgb, s.rgb);
                a += s.a;
            }
        }
        mean = mean / 9.0;
        let v = sq / 9.0 - dot(mean, mean);
        if (v < best) {
            best = v;
            out_rgb = mean;
            alpha = a / 9.0;
        }
    }
    let c = vx_straight(vx_at(uv));
    return vec4<f32>(mix(out_rgb, c.rgb, params.sharp / 100.0 * 0.4), alpha);
}
