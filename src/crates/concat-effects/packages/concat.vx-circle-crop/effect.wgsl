// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Circle Crop: see effect.toml.

struct Params { x: f32, y: f32, radius: f32, feather: f32, outside: f32 }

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
    let asp = frame.size.x / max(frame.size.y, 1.0);
    let c = vx_straight(vx_at(uv));
    let d = length((uv - vec2<f32>(params.x, params.y) / 100.0) * vec2<f32>(asp, 1.0));
    let r = params.radius / 100.0;
    let m = 1.0 - smoothstep(max(r - params.feather / 100.0, 0.0), r, d);
    if (params.outside > 0.5) {
        return vec4<f32>(c.rgb * mix(0.2, 1.0, m), c.a);
    }
    return vec4<f32>(c.rgb, c.a * m);
}
