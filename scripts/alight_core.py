#!/usr/bin/env python3
# SPDX-License-Identifier: AGPL-3.0-or-later
# SPDX-FileCopyrightText: 2026 Jareer Abdullah
"""Shared pieces for the effect set modelled on Alight Motion's effects
(`vexmotion.fx-*`): the registry, the knob helper, and a small shader library.
The effects themselves are in alight_part*.py; make_alight_effects.py writes
them. Each is written from scratch as one picture shader; the names follow
the familiar set so a person finds what they know."""
import make_aurora_effects as base
from make_aurora_effects import P, E, PACKAGES, write_toml, write_wgsl

EFFECTS = []
CARDS = {}


def N(key, label, lo, hi, default, unit=None, step=None, animate=True):
    if step is None:
        span = hi - lo
        step = 1 if span >= 100 else 0.5 if span >= 10 else 0.05 if span >= 1 else 0.01
    return P(key, label, lo, hi, step, default, unit, animate)


def am(slug, name, category, description, params, body, pre="", moment=0.9, card=None):
    EFFECTS.append(dict(slug=slug, name=name, category=category, description=description,
                        params=params, body=body, pre=pre, moment=moment, prefix="fx-"))
    if card or moment != 0.9:
        CARDS[slug] = (moment, card or {})


# The shared shader library: pulled into a package's `pre` where it is used.
LIB = """
fn rad2(percent: f32) -> vec2<f32> {
    return vec2<f32>(percent / 100.0 / vx_aspect(), percent / 100.0);
}

// The picture, transparent beyond its own edges.
fn vx_in(uv: vec2<f32>) -> vec4<f32> {
    let inside = step(0.0, uv.x) * step(uv.x, 1.0) * step(0.0, uv.y) * step(uv.y, 1.0);
    return sample_premultiplied(clamp(uv, vec2<f32>(0.0), vec2<f32>(1.0))) * inside;
}

// A soft, round blur of radius r (in uv), 25 taps, premultiplied. With `open`
// set the picture is transparent past its edges, so a blur pulls them in.
fn blur_at(uv: vec2<f32>, r: vec2<f32>, open: bool) -> vec4<f32> {
    var acc = select(vx_at(uv), vx_in(uv), open) * 0.16;
    var wsum = 0.16;
    for (var ring = 1; ring <= 3; ring++) {
        let fr = f32(ring) / 3.0;
        let w = exp(-fr * fr * 2.0);
        for (var i = 0; i < 8; i++) {
            let a = (f32(i) + f32(ring) * 0.5) * 0.7853982;
            let p = uv + vec2<f32>(cos(a), sin(a)) * r * fr;
            acc += select(vx_at(p), vx_in(p), open) * w;
            wsum += w;
        }
    }
    return acc / wsum;
}

// A colour from hue (degrees), saturation and brightness (percent), in linear light.
fn tint(h: f32, s: f32, v: f32) -> vec3<f32> {
    return vx_dec(vx_rgb(vec3<f32>(fract(h / 360.0), clamp(s / 100.0, 0.0, 1.0), clamp(v / 100.0, 0.0, 1.0))));
}

fn fbm(p: vec2<f32>) -> f32 {
    var v = 0.0;
    var a = 0.5;
    var q = p;
    for (var i = 0; i < 5; i++) {
        v += a * vx_noise(q);
        q = q * 2.03 + vec2<f32>(17.1, 9.2);
        a *= 0.5;
    }
    return v;
}

fn hash2(p: vec2<f32>) -> vec2<f32> {
    return vec2<f32>(vx_hash(p), vx_hash(p + vec2<f32>(41.3, 17.7)));
}

// The picture's colour, straight, at uv.
fn pic(uv: vec2<f32>) -> vec4<f32> {
    return vx_straight(vx_at(uv));
}
"""
