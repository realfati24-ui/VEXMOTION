// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Checker Flip: see effect.toml.

struct Params { cells: f32, spread: f32 }

const PI: f32 = 3.14159265;
const TAU: f32 = 6.28318531;
const DEG: f32 = 0.017453293;

fn vx_hash(p: vec2<f32>) -> f32 {
    return fract(sin(dot(p, vec2<f32>(127.1, 311.7))) * 43758.5453);
}

fn vx_noise(p: vec2<f32>) -> f32 {
    let i = floor(p);
    let f = fract(p);
    let u = f * f * (3.0 - 2.0 * f);
    let a = vx_hash(i);
    let b = vx_hash(i + vec2<f32>(1.0, 0.0));
    let c = vx_hash(i + vec2<f32>(0.0, 1.0));
    let d = vx_hash(i + vec2<f32>(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

fn vx_hue(h: f32) -> vec3<f32> {
    return clamp(abs(fract(vec3<f32>(h) + vec3<f32>(1.0, 0.666667, 0.333333)) * 6.0 - vec3<f32>(3.0)) - vec3<f32>(1.0), vec3<f32>(0.0), vec3<f32>(1.0));
}

fn vx_ease(p: f32) -> f32 {
    let t = clamp(p, 0.0, 1.0);
    return t * t * (3.0 - 2.0 * t);
}

fn flip_cells(uv: vec2<f32>, progress: f32, delay: f32, stagger: f32, g: vec2<f32>, cells: vec2<f32>) -> vec4<f32> {
    let t = clamp((progress - delay * stagger) / max(1.0 - stagger, 0.05), 0.0, 1.0);
    let s = abs(cos(t * PI));
    let f = fract(uv * cells);
    let lx = (f.x - 0.5) / max(s, 0.03) + 0.5;
    if (lx < 0.0 || lx > 1.0) {
        return vec4<f32>(0.02, 0.02, 0.03, 1.0);
    }
    let q = (g + vec2<f32>(lx, f.y)) / cells;
    if (t < 0.5) {
        return from_at(q);
    }
    return to_at(q);
}

fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
    let asp = frame.size.x / max(frame.size.y, 1.0);
    let n = max(round(params.cells), 1.0);
    let cells = vec2<f32>(n, max(round(n / asp), 1.0));
    let g = floor(uv * cells);
    let delay = (g.x + g.y) / max(cells.x + cells.y - 2.0, 1.0);
    return flip_cells(uv, progress, delay, params.spread / 100.0 * 0.7, g, cells);
}
