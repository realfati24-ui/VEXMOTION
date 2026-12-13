#!/usr/bin/env python3
# SPDX-License-Identifier: AGPL-3.0-or-later
# SPDX-FileCopyrightText: 2026 Jareer Abdullah
"""Writes the effect packages that carry the names and knobs of Alight Motion's
effects (https://guide.alightmotion.com/effects/) into
crates/concat-effects/packages/concat.am-<slug>/.

Run from src/:  python3 scripts/make_alight_effects.py

Each package is an `effect.toml` and an `effect.wgsl`: nothing in Rust names
them (build.rs lists the folders). Re-running rewrites the same folders.
"""
import os
import re
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
PACKAGES = os.path.join(ROOT, "crates", "concat-effects", "packages")
MELT = os.path.join(PACKAGES, "concat.vx-melt", "effect.wgsl")

# The helpers every package of the picture family carries, taken from a
# package that already loads, up to the shader's own `effect`.
def prelude():
    text = open(MELT, encoding="utf-8").read()
    start = text.index("const DEG")
    end = text.index("fn effect(")
    return text[start:end].rstrip() + "\n"

EXTRA = """
fn am_mod2(x: vec2<f32>, y: vec2<f32>) -> vec2<f32> {
    return x - y * floor(x / y);
}

fn am_luma_at(uv: vec2<f32>) -> f32 {
    let s = vx_straight(vx_at(uv));
    return vx_luma(vx_enc(s.rgb));
}

// Adds light to a premultiplied picture; the result is straight.
fn am_add(base: vec4<f32>, add: vec3<f32>) -> vec4<f32> {
    let a = clamp(base.a + max(add.r, max(add.g, add.b)) * (1.0 - base.a), 0.0, 1.0);
    return vec4<f32>((base.rgb + add) / max(a, 0.000001), a);
}

fn am_kelvin(k: f32) -> vec3<f32> {
    let t = clamp(k, 1000.0, 40000.0) / 100.0;
    var r = 255.0;
    var g = 0.0;
    var b = 255.0;
    if (t <= 66.0) {
        g = 99.4708025861 * log(t) - 161.1195681661;
    } else {
        r = 329.698727446 * pow(t - 60.0, -0.1332047592);
        g = 288.1221695283 * pow(t - 60.0, -0.0755148492);
    }
    if (t < 66.0) {
        if (t <= 19.0) {
            b = 0.0;
        } else {
            b = 138.5177312231 * log(t - 10.0) - 305.0447927307;
        }
    }
    return clamp(vec3<f32>(r, g, b) / 255.0, vec3<f32>(0.0), vec3<f32>(1.0));
}

fn am_hex(p: vec2<f32>) -> vec2<f32> {
    let r = vec2<f32>(1.0, 1.7320508);
    let h = r * 0.5;
    let a = am_mod2(p, r) - h;
    let b = am_mod2(p - h, r) - h;
    if (dot(a, a) < dot(b, b)) {
        return p - a;
    }
    return p - b;
}
"""


def P(key, label, lo, hi, default, step=0.0, unit="", animate=True, kind="float", group=""):
    return dict(key=key, label=label, min=lo, max=hi, default=default, step=step,
                unit=unit, animate=animate, kind=kind, group=group)


def B(key, label, default):
    return P(key, label, 0, 1, default, 1, "", False, "bool")


CX = P("center_x", "Center X", 0, 100, 50, 1, "%")
CY = P("center_y", "Center Y", 0, 100, 50, 1, "%")

# slug, name, category, description, params, body, card params
E = []


def add(slug, name, category, description, params, body, card=None):
    E.append(dict(slug=slug, name=name, category=category, description=description,
                  params=params, body=body, card=card or {}))


PIX = "let c = vx_straight(vx_at(uv));\n    let e = vx_enc(c.rgb);\n"

add("brightness-contrast", "Brightness / Contrast", "Color",
    "Lightens or darkens the picture and widens or narrows its contrast.",
    [P("brightness", "Brightness", -100, 100, 0, 1, "%"), P("contrast", "Contrast", -100, 100, 0, 1, "%")],
    PIX + """    var o = e + vec3<f32>(params.brightness / 100.0);
    o = (o - vec3<f32>(0.5)) * (1.0 + params.contrast / 100.0) + vec3<f32>(0.5);
    return vec4<f32>(vx_dec(o), c.a);""",
    {"brightness": 15, "contrast": 35})

add("color-temperature", "Color Temperature", "Color",
    "Lights the picture as if by a source of another colour temperature, taking the original as 6500 K.",
    [P("temperature", "Temperature", 1000, 40000, 6500, 100, "K"), P("strength", "Strength", 0, 100, 100, 1, "%")],
    """let c = vx_straight(vx_at(uv));
    let gain = am_kelvin(params.temperature) / max(am_kelvin(6500.0), vec3<f32>(0.001));
    let lit = c.rgb * gain;
    return vec4<f32>(mix(c.rgb, lit, params.strength / 100.0), c.a);""",
    {"temperature": 3200})

add("hue-shift", "Hue Shift", "Color",
    "Turns every colour round the colour wheel by an angle.",
    [P("hue", "Hue", -180, 180, 0, 1, "°")],
    PIX + """    var h = vx_hsv(e);
    h.x = fract(h.x + params.hue / 360.0 + 1.0);
    return vec4<f32>(vx_dec(vx_rgb(h)), c.a);""",
    {"hue": 90})

add("highlights-and-shadows", "Highlights and Shadows", "Color",
    "Lifts or deepens the light and dark parts of the picture on their own.",
    [P("highlights", "Highlights", -100, 100, 0, 1, "%"), P("shadows", "Shadows", -100, 100, 0, 1, "%")],
    PIX + """    let l = vx_luma(e);
    let dark = 1.0 - smoothstep(0.0, 0.5, l);
    let light = smoothstep(0.5, 1.0, l);
    let o = e + vec3<f32>(params.shadows / 100.0 * 0.5 * dark + params.highlights / 100.0 * 0.5 * light);
    return vec4<f32>(vx_dec(o), c.a);""",
    {"shadows": 60, "highlights": -40})

add("colorize", "Colorize", "Color",
    "Paints the picture in one hue, keeping its light and dark.",
    [P("hue", "Hue", 0, 360, 200, 1, "°"), P("saturation", "Saturation", 0, 100, 60, 1, "%"),
     P("strength", "Strength", 0, 100, 100, 1, "%")],
    PIX + """    let l = clamp(vx_luma(e), 0.0, 1.0);
    let tint = vx_rgb(vec3<f32>(fract(params.hue / 360.0), params.saturation / 100.0, 1.0));
    var painted = tint * clamp(l * 1.25, 0.0, 1.0);
    painted = mix(painted, vec3<f32>(1.0), smoothstep(0.8, 1.0, l));
    return vec4<f32>(vx_dec(mix(e, painted, params.strength / 100.0)), c.a);""",
    {"hue": 28})

add("spot-color", "Spot Color", "Color",
    "Keeps one range of hues and turns everything else grey.",
    [P("hue", "Hue", 0, 360, 0, 1, "°"), P("range", "Range", 0, 180, 30, 1, "°"),
     P("softness", "Softness", 0, 100, 30, 1, "%")],
    PIX + """    let h = vx_hsv(e);
    var dh = abs(h.x * 360.0 - params.hue);
    dh = min(dh, 360.0 - dh);
    let keep = 1.0 - smoothstep(params.range, params.range + params.softness * 1.8 + 0.001, dh);
    let grey = vec3<f32>(vx_luma(e));
    return vec4<f32>(vx_dec(mix(grey, e, keep)), c.a);""",
    {"hue": 10})

add("solid-color", "Solid Color", "Color",
    "Fills the layer's shape with one flat colour.",
    [P("hue", "Hue", 0, 360, 0, 1, "°"), P("saturation", "Saturation", 0, 100, 0, 1, "%"),
     P("lightness", "Lightness", 0, 100, 100, 1, "%")],
    """let c = vx_straight(vx_at(uv));
    let fill = vx_rgb(vec3<f32>(fract(params.hue / 360.0), params.saturation / 100.0, params.lightness / 100.0));
    return vec4<f32>(vx_dec(fill), c.a);""",
    {"hue": 340, "saturation": 80, "lightness": 90})

add("gradient-overlay", "Gradient Overlay", "Color",
    "Lays a two-colour gradient over the picture.",
    [P("hue_a", "Start hue", 0, 360, 330, 1, "°"), P("hue_b", "End hue", 0, 360, 210, 1, "°"),
     P("angle", "Angle", -180, 180, 90, 1, "°"), P("opacity", "Opacity", 0, 100, 50, 1, "%")],
    PIX + """    let a = params.angle * DEG;
    let t = clamp(dot(uv - vec2<f32>(0.5), vec2<f32>(cos(a), sin(a))) + 0.5, 0.0, 1.0);
    let ca = vx_rgb(vec3<f32>(fract(params.hue_a / 360.0), 0.85, 1.0));
    let cb = vx_rgb(vec3<f32>(fract(params.hue_b / 360.0), 0.85, 1.0));
    return vec4<f32>(vx_dec(mix(e, mix(ca, cb, t), params.opacity / 100.0)), c.a);""",
    {"opacity": 60})

add("four-color-gradient", "Four-color Gradient", "Color",
    "Lays a gradient of four corner colours over the picture.",
    [P("hue_top_left", "Top left hue", 0, 360, 0, 1, "°"), P("hue_top_right", "Top right hue", 0, 360, 60, 1, "°"),
     P("hue_bottom_left", "Bottom left hue", 0, 360, 240, 1, "°"), P("hue_bottom_right", "Bottom right hue", 0, 360, 300, 1, "°"),
     P("opacity", "Opacity", 0, 100, 60, 1, "%")],
    PIX + """    let tl = vx_rgb(vec3<f32>(fract(params.hue_top_left / 360.0), 0.8, 1.0));
    let tr = vx_rgb(vec3<f32>(fract(params.hue_top_right / 360.0), 0.8, 1.0));
    let bl = vx_rgb(vec3<f32>(fract(params.hue_bottom_left / 360.0), 0.8, 1.0));
    let br = vx_rgb(vec3<f32>(fract(params.hue_bottom_right / 360.0), 0.8, 1.0));
    let g = mix(mix(tl, tr, uv.x), mix(bl, br, uv.x), uv.y);
    return vec4<f32>(vx_dec(mix(e, g, params.opacity / 100.0)), c.a);""")

add("threshold", "Threshold", "Stylize",
    "Turns the picture to pure black and white around a brightness level.",
    [P("level", "Level", 0, 100, 50, 1, "%"), P("softness", "Softness", 0, 50, 0, 1, "%")],
    PIX + """    let l = vx_luma(e);
    let lv = params.level / 100.0;
    let s = params.softness / 100.0;
    let v = smoothstep(lv - s, lv + s + 0.0005, l);
    return vec4<f32>(vx_dec(vec3<f32>(v)), c.a);""")

add("find-edges", "Find Edges", "Stylize",
    "Draws only the outlines where the picture changes sharply.",
    [P("strength", "Strength", 0, 300, 100, 1, "%"), B("invert", "Invert", 0)],
    """let px = 1.0 / frame.size;
    let tl = am_luma_at(uv + vec2<f32>(-px.x, -px.y));
    let tc = am_luma_at(uv + vec2<f32>(0.0, -px.y));
    let tr = am_luma_at(uv + vec2<f32>(px.x, -px.y));
    let ml = am_luma_at(uv + vec2<f32>(-px.x, 0.0));
    let mr = am_luma_at(uv + vec2<f32>(px.x, 0.0));
    let bl = am_luma_at(uv + vec2<f32>(-px.x, px.y));
    let bc = am_luma_at(uv + vec2<f32>(0.0, px.y));
    let br = am_luma_at(uv + vec2<f32>(px.x, px.y));
    let gx = (tr + 2.0 * mr + br) - (tl + 2.0 * ml + bl);
    let gy = (bl + 2.0 * bc + br) - (tl + 2.0 * tc + tr);
    let edge = clamp(length(vec2<f32>(gx, gy)) * params.strength / 100.0, 0.0, 1.0);
    let v = mix(edge, 1.0 - edge, params.invert);
    let c = vx_straight(vx_at(uv));
    return vec4<f32>(vx_dec(vec3<f32>(v)), c.a);""")

add("voronoi-cells", "Voronoi Cells", "Stylize",
    "Breaks the picture into irregular flat cells, like stained glass.",
    [P("scale", "Scale", 2, 60, 12, 1), P("randomness", "Randomness", 0, 100, 100, 1, "%")],
    """let p = vec2<f32>(uv.x * vx_aspect(), uv.y) * params.scale;
    let ip = floor(p);
    let fp = fract(p);
    var best = 8.0;
    var centre = ip;
    for (var j: i32 = -1; j <= 1; j = j + 1) {
        for (var i: i32 = -1; i <= 1; i = i + 1) {
            let g = vec2<f32>(f32(i), f32(j));
            let o = vec2<f32>(vx_hash(ip + g), vx_hash(ip + g + vec2<f32>(37.0, 17.0)));
            let o2 = mix(vec2<f32>(0.5), o, params.randomness / 100.0);
            let r = g + o2 - fp;
            let d = dot(r, r);
            if (d < best) {
                best = d;
                centre = ip + g + o2;
            }
        }
    }
    let src = vec2<f32>(centre.x / vx_aspect(), centre.y) / params.scale;
    return vx_straight(vx_at(src));""",
    {"scale": 10})

add("hexagon-tiling", "Hexagon Tiling", "Stylize",
    "Makes the picture out of flat hexagonal tiles.",
    [P("size", "Tiles across", 4, 100, 16, 1)],
    """let ar = vx_aspect();
    let p = vec2<f32>(uv.x * ar, uv.y) * params.size;
    let centre = am_hex(p);
    let src = vec2<f32>(centre.x / ar, centre.y) / params.size;
    return vx_straight(vx_at(src));""",
    {"size": 12})

PAT_BLEND = """    let c = vx_straight(vx_at(uv));
    let tone = vx_dec(vec3<f32>(params.shade / 100.0));
    return vec4<f32>(mix(c.rgb, tone, m * params.strength / 100.0), c.a);"""

add("stripes", "Stripes", "Stylize",
    "Lays stripes of one grey over the picture.",
    [P("width", "Width", 1, 200, 20, 1, "px"), P("angle", "Angle", -90, 90, 45, 1, "°"),
     P("shade", "Shade", 0, 100, 0, 1, "%"), P("strength", "Strength", 0, 100, 50, 1, "%")],
    """let a = params.angle * DEG;
    let p = (uv.x * vx_aspect() * cos(a) + uv.y * sin(a)) * frame.size.y / params.width;
    let m = step(0.5, fract(p));
""" + PAT_BLEND)

add("checker", "Checker", "Stylize",
    "Lays a chequerboard of one grey over the picture.",
    [P("size", "Size", 4, 300, 60, 1, "px"), P("shade", "Shade", 0, 100, 0, 1, "%"),
     P("strength", "Strength", 0, 100, 50, 1, "%")],
    """let q = floor(vec2<f32>(uv.x * vx_aspect(), uv.y) * frame.size.y / params.size);
    let m = vx_mod(q.x + q.y, 2.0);
""" + PAT_BLEND)

add("grid", "Grid", "Stylize",
    "Draws grid lines over the picture.",
    [P("size", "Size", 8, 300, 80, 1, "px"), P("line_width", "Line width", 1, 20, 2, 0.5, "px"),
     P("shade", "Shade", 0, 100, 100, 1, "%"), P("strength", "Strength", 0, 100, 80, 1, "%")],
    """let f = fract(vec2<f32>(uv.x * vx_aspect(), uv.y) * frame.size.y / params.size);
    let d = min(min(f.x, 1.0 - f.x), min(f.y, 1.0 - f.y));
    let m = 1.0 - step(params.line_width / params.size, d);
""" + PAT_BLEND)

add("dots", "Dots", "Stylize",
    "Lays a field of dots of one grey over the picture.",
    [P("size", "Spacing", 6, 300, 40, 1, "px"), P("radius", "Dot size", 1, 100, 40, 1, "%"),
     P("shade", "Shade", 0, 100, 0, 1, "%"), P("strength", "Strength", 0, 100, 60, 1, "%")],
    """let f = fract(vec2<f32>(uv.x * vx_aspect(), uv.y) * frame.size.y / params.size) - vec2<f32>(0.5);
    let m = 1.0 - step(params.radius / 100.0 * 0.5, length(f));
""" + PAT_BLEND)

add("box-blur", "Box Blur", "Blur",
    "Blurs the picture by averaging a square around each point.",
    [P("radius", "Radius", 0, 60, 10, 0.5, "px")],
    """let px = 1.0 / frame.size;
    var acc = vec4<f32>(0.0);
    for (var j: i32 = -4; j <= 4; j = j + 1) {
        for (var i: i32 = -4; i <= 4; i = i + 1) {
            acc = acc + vx_at(uv + vec2<f32>(f32(i), f32(j)) * px * params.radius * 0.25);
        }
    }
    return vx_straight(acc / 81.0);""",
    {"radius": 24})

add("unsharp-mask", "Unsharp Mask", "Basic",
    "Sharpens by adding back the difference between the picture and a blurred copy.",
    [P("radius", "Radius", 0, 20, 3, 0.5, "px"), P("amount", "Amount", 0, 300, 100, 1, "%")],
    """let px = 1.0 / frame.size;
    var acc = vec4<f32>(0.0);
    for (var j: i32 = -2; j <= 2; j = j + 1) {
        for (var i: i32 = -2; i <= 2; i = i + 1) {
            acc = acc + vx_at(uv + vec2<f32>(f32(i), f32(j)) * px * params.radius * 0.5);
        }
    }
    let blur = vx_straight(acc / 25.0);
    let c = vx_straight(vx_at(uv));
    let o = vx_enc(c.rgb) + (vx_enc(c.rgb) - vx_enc(blur.rgb)) * params.amount / 100.0;
    return vec4<f32>(vx_dec(o), c.a);""",
    {"amount": 200})

STREAK = """    let acc_t = f32(i) / 16.0;
"""

add("linear-streaks", "Linear Streaks", "Light",
    "Smears the bright parts of the picture into streaks along a line.",
    [P("streak_length", "Length", 0, 300, 100, 1, "px"), P("angle", "Angle", -180, 180, 0, 1, "°"),
     P("threshold", "Threshold", 0, 95, 60, 1, "%"), P("intensity", "Intensity", 0, 300, 100, 1, "%")],
    """let a = params.angle * DEG;
    let dir = vec2<f32>(cos(a) / frame.size.x, sin(a) / frame.size.y) * params.streak_length;
    let th = params.threshold / 100.0;
    var glow = vec3<f32>(0.0);
    for (var i: i32 = 1; i <= 16; i = i + 1) {
        let t = f32(i) / 16.0;
        let s = vx_straight(vx_at(uv - dir * t));
        let l = vx_luma(vx_enc(s.rgb));
        glow = glow + s.rgb * s.a * smoothstep(th, 1.0, l) * (1.0 - t);
    }
    return am_add(vx_at(uv), glow / 16.0 * 2.0 * params.intensity / 100.0);""",
    {"streak_length": 160, "threshold": 40})

add("zoom-streaks", "Zoom Streaks", "Light",
    "Smears the bright parts of the picture into streaks that run out from a centre.",
    [P("streak_length", "Length", 0, 100, 40, 1, "%"), P("threshold", "Threshold", 0, 95, 60, 1, "%"),
     P("intensity", "Intensity", 0, 300, 100, 1, "%"), CX, CY],
    """let ctr = vec2<f32>(params.center_x, params.center_y) / 100.0;
    let th = params.threshold / 100.0;
    var glow = vec3<f32>(0.0);
    for (var i: i32 = 1; i <= 16; i = i + 1) {
        let t = f32(i) / 16.0 * params.streak_length / 100.0;
        let s = vx_straight(vx_at(ctr + (uv - ctr) * (1.0 - t)));
        let l = vx_luma(vx_enc(s.rgb));
        glow = glow + s.rgb * s.a * smoothstep(th, 1.0, l) * (1.0 - t);
    }
    return am_add(vx_at(uv), glow / 16.0 * 2.0 * params.intensity / 100.0);""",
    {"streak_length": 60, "threshold": 40})

add("long-shadow", "Long Shadow", "Light",
    "Casts a long, straight, flat shadow from the layer.",
    [P("shadow_length", "Length", 0, 400, 120, 1, "px"), P("angle", "Angle", -180, 180, 45, 1, "°"),
     P("opacity", "Opacity", 0, 100, 60, 1, "%")],
    """let a = params.angle * DEG;
    let dir = vec2<f32>(cos(a) / frame.size.x, sin(a) / frame.size.y) * params.shadow_length;
    var reach = 0.0;
    for (var i: i32 = 1; i <= 32; i = i + 1) {
        let t = f32(i) / 32.0;
        reach = max(reach, vx_at(uv - dir * t).a);
    }
    let c = vx_at(uv);
    let shadow = reach * params.opacity / 100.0 * (1.0 - c.a);
    return vx_straight(vec4<f32>(c.rgb, c.a + shadow));""",
    {"shadow_length": 200})

add("noise", "Noise", "Film",
    "Adds grain to the picture.",
    [P("amount", "Amount", 0, 100, 25, 1, "%"), P("size", "Size", 1, 20, 1, 0.5, "px")],
    PIX + """    let cell = floor(uv * frame.size / params.size);
    let n = vx_hash(cell + vec2<f32>(floor(frame.clip_time * 24.0) * 17.0, 3.0)) - 0.5;
    return vec4<f32>(vx_dec(e + vec3<f32>(n * params.amount / 100.0)), c.a);""",
    {"amount": 40})

add("pinch-bulge", "Pinch/Bulge", "Distort",
    "Pushes the picture out from a centre, or pulls it in.",
    [P("amount", "Amount", -100, 100, 50, 1, "%"), P("radius", "Radius", 1, 100, 50, 1, "%"), CX, CY],
    """let ar = vx_aspect();
    let ctr = vec2<f32>(params.center_x, params.center_y) / 100.0;
    var d = uv - ctr;
    d.x = d.x * ar;
    let r = length(d);
    let rad = max(params.radius / 100.0, 0.001);
    var src = uv;
    if (r < rad) {
        let k = r / rad;
        let p = 1.0 + params.amount / 100.0 * 0.8;
        let nd = d * (rad * pow(k, p) / max(r, 0.00001));
        src = ctr + vec2<f32>(nd.x / ar, nd.y);
    }
    return vx_straight(vx_at(src));""",
    {"amount": 70})

add("spherize", "Spherize", "Distort",
    "Wraps the picture over a ball.",
    [P("amount", "Amount", -100, 100, 100, 1, "%"), P("radius", "Radius", 1, 100, 60, 1, "%"), CX, CY],
    """let ar = vx_aspect();
    let ctr = vec2<f32>(params.center_x, params.center_y) / 100.0;
    var d = uv - ctr;
    d.x = d.x * ar;
    let r = length(d);
    let rad = max(params.radius / 100.0, 0.001);
    var src = uv;
    if (r < rad) {
        let k = r / rad;
        let ball = 1.0 - sqrt(max(1.0 - k * k, 0.0));
        let s = k + params.amount / 100.0 * (ball - k);
        let nd = d * (rad * s / max(r, 0.00001));
        src = ctr + vec2<f32>(nd.x / ar, nd.y);
    }
    return vx_straight(vx_at(src));""")

add("squeeze", "Squeeze", "Distort",
    "Pinches the picture in at its middle, or swells it out.",
    [P("amount", "Amount", -100, 100, 50, 1, "%")],
    """let dy = (uv.y - 0.5) * 2.0;
    let k = 1.0 + params.amount / 100.0 * (1.0 - dy * dy) * 0.8;
    return vx_straight(vx_at(vec2<f32>(0.5 + (uv.x - 0.5) * k, uv.y)));""")

add("stretch-axis", "Stretch Axis", "Distort",
    "Stretches the picture along one line through a centre.",
    [P("stretch", "Stretch", 25, 400, 150, 1, "%"), P("angle", "Angle", -180, 180, 0, 1, "°"), CX, CY],
    """let ar = vx_aspect();
    let ctr = vec2<f32>(params.center_x, params.center_y) / 100.0;
    var d = uv - ctr;
    d.x = d.x * ar;
    let a = params.angle * DEG;
    d = vx_rot(d, -a);
    d.x = d.x / (params.stretch / 100.0);
    d = vx_rot(d, a);
    d.x = d.x / ar;
    return vx_straight(vx_at(ctr + d));""",
    {"stretch": 220})

add("polar-coordinates", "Polar Coordinates", "Distort",
    "Bends the picture round a centre, as if its width ran once round it.",
    [P("amount", "Amount", 0, 100, 100, 1, "%")],
    """var d = uv - vec2<f32>(0.5);
    d.x = d.x * vx_aspect();
    let polar = vec2<f32>(atan2(d.y, d.x) / TAU + 0.5, length(d) * 2.0);
    return vx_straight(vx_at(mix(uv, polar, params.amount / 100.0)));""")

add("circular-ripple", "Circular Ripple", "Distort",
    "Sends rings rippling out from a centre.",
    [P("amplitude", "Amplitude", 0, 60, 12, 0.5, "px"), P("wavelength", "Wavelength", 2, 400, 60, 1, "px"),
     P("speed", "Speed", -10, 10, 2, 0.1), CX, CY],
    """let ar = vx_aspect();
    let ctr = vec2<f32>(params.center_x, params.center_y) / 100.0;
    var d = uv - ctr;
    d.x = d.x * ar;
    let r = length(d);
    let dir = d / max(r, 0.00001);
    let w = sin(r * frame.size.y / params.wavelength * TAU - frame.clip_time * params.speed * TAU)
        * params.amplitude / frame.size.y;
    return vx_straight(vx_at(uv + vec2<f32>(dir.x / ar, dir.y) * w));""")

add("oscillate", "Oscillate", "Motion",
    "Swings the layer back and forth along a line or round an ellipse.",
    [P("amplitude_x", "Horizontal", 0, 300, 40, 1, "px"), P("amplitude_y", "Vertical", 0, 300, 0, 1, "px"),
     P("frequency", "Frequency", 0, 10, 1, 0.05, "Hz")],
    """let t = frame.clip_time * params.frequency * TAU;
    let off = vec2<f32>(params.amplitude_x * sin(t) / frame.size.x, params.amplitude_y * cos(t) / frame.size.y);
    let s = uv - off;
    if (s.x < 0.0 || s.x > 1.0 || s.y < 0.0 || s.y > 1.0) {
        return vec4<f32>(0.0);
    }
    return vx_straight(vx_at(s));""")

add("offset", "Offset", "Basic",
    "Slides the picture sideways or up and down, optionally wrapping round.",
    [P("shift_x", "X", -100, 100, 0, 1, "%"), P("shift_y", "Y", -100, 100, 0, 1, "%"), B("wrap_edges", "Wrap", 1)],
    """var s = uv - vec2<f32>(params.shift_x, params.shift_y) / 100.0;
    if (params.wrap_edges > 0.5) {
        s = fract(s);
    } else if (s.x < 0.0 || s.x > 1.0 || s.y < 0.0 || s.y > 1.0) {
        return vec4<f32>(0.0);
    }
    return vx_straight(vx_at(s));""",
    {"shift_x": 25})

add("tiles", "Tiles", "Split & Mirror",
    "Repeats the whole picture in a grid of tiles.",
    [P("columns", "Columns", 1, 20, 3, 1), P("rows", "Rows", 1, 20, 3, 1)],
    """return vx_straight(vx_at(fract(uv * vec2<f32>(params.columns, params.rows))));""")

add("flip-layer", "Flip Layer", "Split & Mirror",
    "Flips the layer across its middle, sideways, upside down or both.",
    [B("flip_horizontal", "Flip horizontally", 1), B("flip_vertical", "Flip vertically", 0)],
    """let x = select(uv.x, 1.0 - uv.x, params.flip_horizontal > 0.5);
    let y = select(uv.y, 1.0 - uv.y, params.flip_vertical > 0.5);
    return vx_straight(vx_at(vec2<f32>(x, y)));""")

add("spin", "Spin", "Motion",
    "Turns the layer round its middle, at a steady speed.",
    [P("speed", "Speed", -360, 360, 45, 1, "°/s"), P("angle", "Angle", -360, 360, 0, 1, "°")],
    """let a = (params.angle + frame.clip_time * params.speed) * DEG;
    var d = uv - vec2<f32>(0.5);
    d.x = d.x * vx_aspect();
    d = vx_rot(d, -a);
    d.x = d.x / vx_aspect();
    let s = d + vec2<f32>(0.5);
    if (s.x < 0.0 || s.x > 1.0 || s.y < 0.0 || s.y > 1.0) {
        return vec4<f32>(0.0);
    }
    return vx_straight(vx_at(s));""")

add("pulse-opacity", "Pulse Opacity", "Flash",
    "Fades the layer in and out in a steady beat.",
    [P("minimum", "Minimum", 0, 100, 20, 1, "%"), P("rate", "Rate", 0.1, 10, 1, 0.05, "Hz")],
    """let c = vx_straight(vx_at(uv));
    let k = mix(params.minimum / 100.0, 1.0, 0.5 + 0.5 * sin(frame.clip_time * params.rate * TAU));
    return vec4<f32>(c.rgb, c.a * k);""",
    {"minimum": 10})

add("pulse-size", "Pulse Size", "Motion",
    "Swells and shrinks the layer in a steady beat.",
    [P("amount", "Amount", 0, 50, 10, 0.5, "%"), P("rate", "Rate", 0.1, 10, 1, 0.05, "Hz")],
    """let s = 1.0 + params.amount / 100.0 * sin(frame.clip_time * params.rate * TAU);
    let p = vec2<f32>(0.5) + (uv - vec2<f32>(0.5)) / max(s, 0.05);
    if (p.x < 0.0 || p.x > 1.0 || p.y < 0.0 || p.y > 1.0) {
        return vec4<f32>(0.0);
    }
    return vx_straight(vx_at(p));""",
    {"amount": 25})

add("blink", "Blink", "Flash",
    "Switches the layer on and off.",
    [P("rate", "Rate", 0.1, 10, 2, 0.05, "Hz"), P("duty", "On time", 0, 100, 50, 1, "%")],
    """let c = vx_straight(vx_at(uv));
    let on = step(fract(frame.clip_time * params.rate), params.duty / 100.0);
    return vec4<f32>(c.rgb, c.a * on);""",
    {"duty": 60})

add("wipe", "Wipe", "Motion",
    "Reveals the layer with an edge that sweeps across it.",
    [P("progress", "Progress", 0, 100, 50, 0.5, "%"), P("angle", "Angle", -180, 180, 0, 1, "°"),
     P("feather", "Feather", 0, 50, 2, 0.5, "%")],
    """let c = vx_straight(vx_at(uv));
    let a = params.angle * DEG;
    let dir = vec2<f32>(cos(a), sin(a));
    let half_extent = max(abs(dir.x) * vx_aspect() * 0.5 + abs(dir.y) * 0.5, 0.0001);
    let t = dot(vec2<f32>((uv.x - 0.5) * vx_aspect(), uv.y - 0.5), dir) / half_extent * 0.5 + 0.5;
    let p = params.progress / 100.0;
    let f = max(params.feather / 100.0 * 0.5, 0.0005);
    let m = 1.0 - smoothstep(p - f, p + f, t);
    return vec4<f32>(c.rgb, c.a * m);""",
    {"progress": 50})

add("radial-wipe", "Radial Wipe", "Motion",
    "Reveals the layer with an edge that sweeps round its middle like a clock hand.",
    [P("progress", "Progress", 0, 100, 50, 0.5, "%"), P("angle", "Start angle", -180, 180, 0, 1, "°"),
     P("feather", "Feather", 0, 50, 2, 0.5, "%")],
    """let c = vx_straight(vx_at(uv));
    var d = uv - vec2<f32>(0.5);
    d.x = d.x * vx_aspect();
    let t = fract(atan2(d.x, -d.y) / TAU + 1.0 - params.angle / 360.0);
    let p = params.progress / 100.0;
    let f = max(params.feather / 100.0 * 0.5, 0.0005);
    let m = 1.0 - smoothstep(p - f, p + f, t);
    return vec4<f32>(c.rgb, c.a * m);""",
    {"progress": 60})

add("rgb-split", "RGB Split", "Glitch",
    "Pulls the red and blue channels apart from the green.",
    [P("amount", "Amount", 0, 100, 12, 0.5, "px"), P("angle", "Angle", -180, 180, 0, 1, "°")],
    """let a = params.angle * DEG;
    let o = vec2<f32>(cos(a), sin(a)) * params.amount / frame.size;
    let r = vx_at(uv + o);
    let g = vx_at(uv);
    let b = vx_at(uv - o);
    return vx_straight(vec4<f32>(r.r, g.g, b.b, max(max(r.a, g.a), b.a)));""",
    {"amount": 24})


def fmt(v):
    if isinstance(v, bool):
        return "true" if v else "false"
    if float(v) == int(v):
        return str(int(v))
    return repr(float(v))


def toml_of(i, e):
    out = ["# SPDX-License-Identifier: AGPL-3.0-or-later",
           "# SPDX-FileCopyrightText: 2026 Jareer Abdullah",
           "format = 2", "", "[effect]",
           f'id = "concat.am-{e["slug"]}"', f'name = "{e["name"]}"', 'kind = "effect"',
           f'category = "{e["category"]}"', f"order = {400 + i}",
           f'description = "{e["description"]}"', ""]
    for p in e["params"]:
        out += ["[[param]]", f'key = "{p["key"]}"', f'label = "{p["label"]}"']
        if p["kind"] != "float":
            out.append(f'type = "{p["kind"]}"')
        if p["unit"]:
            out.append(f'unit = "{p["unit"]}"')
        out += [f'min = {fmt(p["min"])}', f'max = {fmt(p["max"])}']
        if p["step"]:
            out.append(f'step = {fmt(p["step"])}')
        out.append(f'default = {fmt(p["default"])}')
        if p["animate"]:
            out.append("animate = true")
        out.append("")
    out += ["[wgsl]", 'entry = "effect.wgsl"', "", "[card]", "moment = 0.6"]
    if e["card"]:
        inside = ", ".join(f"{k} = {fmt(v)}" for k, v in e["card"].items())
        out.append("params = { " + inside + " }")
    return "\n".join(out) + "\n"


def wgsl_of(e, shared):
    fields = ", ".join(f'{p["key"]}: f32' for p in e["params"])
    head = ("// SPDX-License-Identifier: AGPL-3.0-or-later\n"
            "// SPDX-FileCopyrightText: 2026 Jareer Abdullah\n\n"
            f'// {e["name"]}: see effect.toml. Made by scripts/make_alight_effects.py.\n\n'
            f"struct Params {{ {fields} }}\n\n")
    return head + shared + "\nfn effect(uv: vec2<f32>) -> vec4<f32> {\n    " + e["body"].strip() + "\n}\n"


def check(e):
    keys = [p["key"] for p in e["params"]]
    used = set(re.findall(r"params\.([a-z_]+)", e["body"]))
    assert used <= set(keys), (e["slug"], used - set(keys))
    assert len(keys) == len(set(keys)), e["slug"]
    for p in e["params"]:
        assert p["min"] <= p["default"] <= p["max"], (e["slug"], p["key"])
    for k, v in e["card"].items():
        p = next(q for q in e["params"] if q["key"] == k)
        assert p["min"] <= v <= p["max"], (e["slug"], k)
    body = e["body"]
    assert body.count("{") == body.count("}") and body.count("(") == body.count(")"), e["slug"]
    assert "return" in body, e["slug"]


def main():
    shared = prelude() + EXTRA
    slugs = [e["slug"] for e in E]
    assert len(slugs) == len(set(slugs))
    for i, e in enumerate(E):
        check(e)
        folder = os.path.join(PACKAGES, f"concat.am-{e['slug']}")
        os.makedirs(folder, exist_ok=True)
        with open(os.path.join(folder, "effect.toml"), "w", encoding="utf-8") as f:
            f.write(toml_of(i, e))
        with open(os.path.join(folder, "effect.wgsl"), "w", encoding="utf-8") as f:
            f.write(wgsl_of(e, shared))
    print(f"wrote {len(E)} packages")


if __name__ == "__main__":
    sys.exit(main())
