// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// LED Screen: see effect.toml.

struct Params { cell: f32, gap: f32 }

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
    let cell = max(params.cell, 3.0);
    let grid = uv * frame.size / cell;
    let centre = (floor(grid) + vec2<f32>(0.5)) * cell / max(frame.size, vec2<f32>(1.0));
    let c = vx_straight(vx_at(centre));
    let d = length(fract(grid) - vec2<f32>(0.5)) * 2.0;
    let m = 1.0 - smoothstep(1.0 - params.gap / 100.0 - 0.15, 1.0 - params.gap / 100.0 + 0.05, d);
    return vec4<f32>(clamp(c.rgb * m * 1.25, vec3<f32>(0.0), vec3<f32>(1.0)), c.a);
}
