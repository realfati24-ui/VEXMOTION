// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Tile Repeat: see effect.toml.

struct Params { tiles: f32, style: f32 }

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
    let n = max(round(params.tiles), 1.0);
    let p = uv * n;
    var f = fract(p);
    if (params.style > 0.5) {
        let cell = floor(p);
        let flip = vec2<f32>(select(0.0, 1.0, fract(cell.x * 0.5) > 0.25), select(0.0, 1.0, fract(cell.y * 0.5) > 0.25));
        f = mix(f, vec2<f32>(1.0) - f, flip);
    }
    return vx_straight(vx_at(f));
}
