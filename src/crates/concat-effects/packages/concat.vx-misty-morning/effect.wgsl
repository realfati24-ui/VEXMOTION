// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Misty Morning: see effect.toml.

struct Params { amount: f32, warmth: f32, fade: f32 }

fn effect(uv: vec2<f32>) -> vec4<f32> {
    let c = sample(uv);
    var x = (c.rgb - vec3<f32>(0.5)) * 0.8 + vec3<f32>(0.5);
    let l = dot(x, vec3<f32>(0.2126, 0.7152, 0.0722));
    x = vec3<f32>(l) + (x - vec3<f32>(l)) * 0.75;
    let shadow_w = 1.0 - smoothstep(0.0, 0.65, l);
    let high_w = smoothstep(0.35, 1.0, l);
    x = x + vec3<f32>(0.03, 0.04, 0.06) * shadow_w + vec3<f32>(0.04, 0.05, 0.07) * high_w + vec3<f32>(0.04);
    let w = params.warmth / 100.0 * 0.25;
    x = x + vec3<f32>(w, w * 0.25, -w);
    let f = params.fade / 100.0;
    x = x * (1.0 - 0.14 * f) + vec3<f32>(0.14 * f);
    let d = length(uv - vec2<f32>(0.5));
    x = x * (1.0 - 0.1 * smoothstep(0.3, 0.95, d));
    return vec4<f32>(max(mix(c.rgb, x, params.amount / 100.0), vec3<f32>(0.0)), c.a);
}
