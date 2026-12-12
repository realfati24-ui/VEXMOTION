// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Blueprint: see effect.toml.

struct Params { strength: f32, grid: f32 }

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

fn vx_edges(uv: vec2<f32>, width: f32) -> f32 {
    let px = vec2<f32>(width) / max(frame.size, vec2<f32>(1.0));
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
    return clamp(sqrt(gx * gx + gy * gy) * 2.0, 0.0, 1.0);
}

fn effect(uv: vec2<f32>) -> vec4<f32> {
    let c = vx_straight(vx_at(uv));
    let e = clamp(vx_edges(uv, 1.2) * params.strength / 100.0, 0.0, 1.0);
    let cell = uv * frame.size / 24.0;
    let g = max(step(0.93, fract(cell.x)), step(0.93, fract(cell.y))) * params.grid / 100.0 * 0.25;
    let paper = vec3<f32>(0.05, 0.20, 0.50) + vec3<f32>(g);
    return vec4<f32>(mix(paper, vec3<f32>(0.95, 0.98, 1.0), e), c.a);
}
