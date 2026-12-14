// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Glass Blocks: see effect.toml.

struct Params { size: f32, refraction: f32 }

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
    let cell_px = max(params.size, 4.0);
    let cells = uv * frame.size / cell_px;
    let cell_pos = fract(cells) - vec2<f32>(0.5);
    let cell_uv = vec2<f32>(cell_px) / max(frame.size, vec2<f32>(1.0));
    let o = uv - cell_pos * cell_uv * params.refraction / 50.0;
    let c = vx_straight(vx_at(o));
    let edge = max(abs(cell_pos.x), abs(cell_pos.y));
    let seam = smoothstep(0.44, 0.5, edge);
    return vec4<f32>(c.rgb * (1.0 - 0.4 * seam), c.a);
}
