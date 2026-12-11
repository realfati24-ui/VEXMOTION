// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Burn Dissolve: see effect.toml.

struct Params { grain: f32, edge: f32, heat: f32 }

const VX_PI: f32 = 3.14159265;
const VX_TAU: f32 = 6.28318531;
const VX_DEG: f32 = 0.017453293;

fn vx_aspect() -> f32 {
    return frame.size.x / frame.size.y;
}

fn vx_ease(t: f32) -> f32 {
    let q = clamp(t, 0.0, 1.0);
    return q * q * (3.0 - 2.0 * q);
}

fn vx_out_cubic(t: f32) -> f32 {
    let q = 1.0 - clamp(t, 0.0, 1.0);
    return 1.0 - q * q * q;
}

fn vx_back(t: f32, s: f32) -> f32 {
    let q = clamp(t, 0.0, 1.0) - 1.0;
    return 1.0 + (s + 1.0) * q * q * q + s * q * q;
}

// A point folded back into the picture, as a mirror at each edge would.
fn vx_fold(uv: vec2<f32>) -> vec2<f32> {
    let m = abs(uv - 2.0 * floor(uv * 0.5 + vec2<f32>(0.5)));
    return clamp(m, vec2<f32>(0.0), vec2<f32>(1.0));
}

// Two straight-alpha pictures mixed by `m`, through premultiplied light.
fn vx_mix(a: vec4<f32>, b: vec4<f32>, m: f32) -> vec4<f32> {
    let pa = vec4<f32>(a.rgb * a.a, a.a);
    let pb = vec4<f32>(b.rgb * b.a, b.a);
    let r = mix(pa, pb, clamp(m, 0.0, 1.0));
    return vec4<f32>(r.rgb / max(r.a, 0.000001), r.a);
}

fn vx_noise(p: vec2<f32>, seed: f32) -> f32 {
    let i = floor(p);
    let f = fract(p);
    let u = f * f * (3.0 - 2.0 * f);
    let a = hash(i, seed);
    let b = hash(i + vec2<f32>(1.0, 0.0), seed);
    let c = hash(i + vec2<f32>(0.0, 1.0), seed);
    let d = hash(i + vec2<f32>(1.0, 1.0), seed);
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
    let p = clamp(progress, 0.0, 1.0);
    let a = vx_aspect();
    let g = vec2<f32>(uv.x * a, uv.y) * params.grain;
    let n = 0.55 * vx_noise(g, 5.0) + 0.3 * vx_noise(g * 2.1, 6.0) + 0.15 * vx_noise(g * 4.3, 7.0);
    let w = max(params.edge / 100.0, 0.01);
    let reach = p * (1.0 + w) - n;
    let f = from_at(uv);
    let t = to_at(uv);
    var c = vx_mix(f, t, smoothstep(w * 0.6, w, reach));
    if (reach > 0.0 && reach < w) {
        let band = sin(VX_PI * reach / w);
        let fire = mix(vec3<f32>(1.0, 0.25, 0.03), vec3<f32>(1.0, 0.85, 0.35), band);
        let charred = 1.0 - smoothstep(0.0, w * 0.5, reach) * 0.7;
        c = vec4<f32>(c.rgb * charred + fire * band * params.heat / 100.0 * 1.2, c.a);
    }
    return c;
}
