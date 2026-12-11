// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Rain: see effect.toml.

struct Params { density: f32, speed: f32, slant: f32, power: f32, darken: f32 }

const VX_PI: f32 = 3.14159265;
const VX_TAU: f32 = 6.28318531;
const VX_DEG: f32 = 0.017453293;

fn vx_aspect() -> f32 {
    return frame.size.x / frame.size.y;
}

// How much of a pixel at `uv` lies inside the picture: 1 inside, 0 outside,
// a soft step over one pixel at the edge so a moved picture has no jaggies.
fn vx_cover(uv: vec2<f32>) -> f32 {
    let e = min(uv, vec2<f32>(1.0) - uv) * frame.size;
    return clamp(e.x + 0.5, 0.0, 1.0) * clamp(e.y + 0.5, 0.0, 1.0);
}

// The picture at `uv`, premultiplied, clear outside it.
fn vx_tap(uv: vec2<f32>) -> vec4<f32> {
    let c = vx_cover(uv);
    if (c <= 0.0) {
        return vec4<f32>(0.0);
    }
    return sample_premultiplied(clamp(uv, vec2<f32>(0.0), vec2<f32>(1.0))) * c;
}

// The picture at `uv`, premultiplied, its edge held where it is.
fn vx_held(uv: vec2<f32>) -> vec4<f32> {
    return sample_premultiplied(clamp(uv, vec2<f32>(0.0), vec2<f32>(1.0)));
}

fn vx_straight(c: vec4<f32>) -> vec4<f32> {
    return vec4<f32>(c.rgb / max(c.a, 0.000001), c.a);
}

// Where to read the picture so that it appears scaled, turned and moved
// about `pivot`: the inverse of that placement, aspect-correct.
fn vx_place(uv: vec2<f32>, scale: vec2<f32>, rot: f32, shift: vec2<f32>, pivot: vec2<f32>) -> vec2<f32> {
    let a = vx_aspect();
    var p = (uv - pivot - shift) * vec2<f32>(a, 1.0);
    let c = cos(rot);
    let s = sin(rot);
    p = vec2<f32>(c * p.x + s * p.y, -s * p.x + c * p.y);
    p = p / max(scale, vec2<f32>(0.0001));
    return vec2<f32>(p.x / a, p.y) + pivot;
}

fn vx_ease(t: f32) -> f32 {
    let q = clamp(t, 0.0, 1.0);
    return q * q * (3.0 - 2.0 * q);
}

fn vx_out_cubic(t: f32) -> f32 {
    let q = 1.0 - clamp(t, 0.0, 1.0);
    return 1.0 - q * q * q;
}

// Ease out with an overshoot of `s` (1.7 is the classic back).
fn vx_back(t: f32, s: f32) -> f32 {
    let q = clamp(t, 0.0, 1.0) - 1.0;
    return 1.0 + (s + 1.0) * q * q * q + s * q * q;
}

fn vx_bounce(t: f32) -> f32 {
    var x = clamp(t, 0.0, 1.0);
    if (x < 0.363636) {
        return 7.5625 * x * x;
    }
    if (x < 0.727273) {
        x = x - 0.545455;
        return 7.5625 * x * x + 0.75;
    }
    if (x < 0.909091) {
        x = x - 0.818182;
        return 7.5625 * x * x + 0.9375;
    }
    x = x - 0.954545;
    return 7.5625 * x * x + 0.984375;
}

fn vx_elastic(t: f32) -> f32 {
    let x = clamp(t, 0.0, 1.0);
    if (x <= 0.0) {
        return 0.0;
    }
    if (x >= 1.0) {
        return 1.0;
    }
    return pow(2.0, -10.0 * x) * sin((x * 10.0 - 0.75) * 2.0943951) + 1.0;
}

// A smooth value noise from the host's integer hash: the same on every GPU.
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

fn effect(uv: vec2<f32>) -> vec4<f32> {
    let c = sample(uv);
    let a = vx_aspect();
    var rain = 0.0;
    for (var l = 0; l < 2; l++) {
        let fl = f32(l);
        let cols = params.density * (1.0 + fl * 0.5);
        var q = vec2<f32>(uv.x * a + uv.y * params.slant * 0.5, uv.y) * vec2<f32>(cols, cols * 0.35);
        q.y = q.y - frame.clip_time * params.speed * (1.0 + fl * 0.5) * 2.0;
        let id = floor(q);
        let f = fract(q);
        let h1 = hash(id, fl + 1.0);
        let h2 = hash(id, fl + 7.0);
        let dx = abs(f.x - (0.2 + 0.6 * h1));
        let streak = smoothstep(0.07, 0.0, dx);
        let body = f.y * f.y * smoothstep(1.0, 0.9, f.y);
        rain += streak * body * step(0.55, h2);
    }
    let dim = 1.0 - params.darken / 100.0;
    let base = c.rgb * dim * vec3<f32>(0.92, 0.97, 1.04);
    let add = vec3<f32>(0.75, 0.85, 1.0) * clamp(rain, 0.0, 1.0) * params.power / 100.0;
    return vec4<f32>(base + add * c.a, c.a);
}
