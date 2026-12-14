// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Edge Outline: see effect.toml.

struct Params { strength: f32, thickness: f32, mode: f32 }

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
    let px = vec2<f32>(params.thickness) / max(frame.size, vec2<f32>(1.0));
    let tl = vx_luma(vx_straight(vx_at(uv + vec2<f32>(-px.x, -px.y))).rgb);
    let t0 = vx_luma(vx_straight(vx_at(uv + vec2<f32>(0.0, -px.y))).rgb);
    let tr = vx_luma(vx_straight(vx_at(uv + vec2<f32>(px.x, -px.y))).rgb);
    let l0 = vx_luma(vx_straight(vx_at(uv + vec2<f32>(-px.x, 0.0))).rgb);
    let r0 = vx_luma(vx_straight(vx_at(uv + vec2<f32>(px.x, 0.0))).rgb);
    let bl = vx_luma(vx_straight(vx_at(uv + vec2<f32>(-px.x, px.y))).rgb);
    let b0 = vx_luma(vx_straight(vx_at(uv + vec2<f32>(0.0, px.y))).rgb);
    let br = vx_luma(vx_straight(vx_at(uv + vec2<f32>(px.x, px.y))).rgb);
    let gx = (tr + 2.0 * r0 + br) - (tl + 2.0 * l0 + bl);
    let gy = (bl + 2.0 * b0 + br) - (tl + 2.0 * t0 + tr);
    let e = clamp(sqrt(gx * gx + gy * gy) * params.strength / 50.0, 0.0, 1.0);
    let c = vx_straight(vx_at(uv));
    var rgb = mix(c.rgb, vec3<f32>(1.0), e);
    if (params.mode > 1.5) {
        rgb = vec3<f32>(1.0 - e);
    } else if (params.mode > 0.5) {
        rgb = vec3<f32>(e);
    }
    return vec4<f32>(rgb, c.a);
}
