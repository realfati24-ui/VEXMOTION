// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Gradient Map: see effect.toml.

struct Params { palette: f32, amount: f32 }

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
    let c = vx_straight(vx_at(uv));
    let l = clamp(vx_luma(c.rgb), 0.0, 1.0);
    var a = vec3<f32>(0.10, 0.02, 0.25);
    var b = vec3<f32>(0.95, 0.30, 0.25);
    var d = vec3<f32>(1.0, 0.90, 0.55);
    if (params.palette > 3.5) {
        a = vec3<f32>(0.05, 0.0, 0.0);
        b = vec3<f32>(0.80, 0.15, 0.02);
        d = vec3<f32>(1.0, 0.85, 0.30);
    } else if (params.palette > 2.5) {
        a = vec3<f32>(0.20, 0.05, 0.40);
        b = vec3<f32>(1.0, 0.35, 0.65);
        d = vec3<f32>(0.70, 0.95, 1.0);
    } else if (params.palette > 1.5) {
        a = vec3<f32>(0.02, 0.10, 0.06);
        b = vec3<f32>(0.20, 0.60, 0.30);
        d = vec3<f32>(0.90, 1.0, 0.70);
    } else if (params.palette > 0.5) {
        a = vec3<f32>(0.0, 0.05, 0.20);
        b = vec3<f32>(0.0, 0.50, 0.75);
        d = vec3<f32>(0.85, 1.0, 1.0);
    }
    let m = mix(mix(a, b, smoothstep(0.0, 0.5, l)), d, smoothstep(0.5, 1.0, l));
    return vec4<f32>(mix(c.rgb, m, params.amount / 100.0), c.a);
}
