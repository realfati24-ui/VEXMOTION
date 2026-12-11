// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// God Rays: see effect.toml.

struct Params { x: f32, y: f32, reach: f32, power: f32, threshold: f32 }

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
    let src = vec2<f32>(params.x, params.y) / 100.0;
    let base = vx_straight(vx_at(uv));
    var rays = 0.0;
    var w = 1.0;
    for (var i = 1; i <= 24; i++) {
        let f = f32(i) / 24.0;
        let p = mix(uv, src, f * params.reach / 100.0);
        let l = vx_luma(vx_straight(vx_at(p)).rgb);
        rays += max(l - params.threshold / 100.0, 0.0) * w;
        w *= 0.93;
    }
    let add = vec3<f32>(1.0, 0.9, 0.7) * rays * params.power / 100.0 * 0.18;
    return vec4<f32>(clamp(base.rgb + add, vec3<f32>(0.0), vec3<f32>(1.0)), base.a);
}
