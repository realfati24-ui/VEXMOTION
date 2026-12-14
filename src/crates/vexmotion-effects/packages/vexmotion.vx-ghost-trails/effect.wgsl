// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Ghost Trails: see effect.toml.

struct Params { spread: f32, angle: f32, fade: f32 }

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
    let a = params.angle * DEG;
    let dir = vec2<f32>(cos(a), sin(a) * asp) * params.spread / 100.0;
    var sum = vx_at(uv);
    var wsum = 1.0;
    for (var i = 1; i <= 6; i++) {
        let w = pow(params.fade / 100.0, f32(i));
        sum += vx_at(uv - dir * f32(i) / 6.0) * w;
        wsum += w;
    }
    return vx_straight(sum / wsum);
}
