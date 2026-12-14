// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Tilt Shift: see effect.toml.

struct Params { focus: f32, band: f32, blur: f32 }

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

fn effect(uv: vec2<f32>) -> vec4<f32> {
    let asp = frame.size.x / max(frame.size.y, 1.0);
    let half_band = max(params.band / 200.0, 0.01);
    let k = clamp((abs(uv.y - params.focus / 100.0) - half_band) / half_band, 0.0, 1.0);
    let r = k * params.blur / max(frame.size.y, 1.0);
    var sum = vx_at(uv);
    for (var i = 0; i < 8; i++) {
        let a = f32(i) * 0.785398;
        let d = vec2<f32>(cos(a) / asp, sin(a));
        sum += vx_at(uv + d * r);
        sum += vx_at(uv + d * r * 0.5);
    }
    return vx_straight(sum / 17.0);
}
