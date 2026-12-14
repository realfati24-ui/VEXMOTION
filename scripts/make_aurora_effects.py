#!/usr/bin/env python3
# SPDX-License-Identifier: AGPL-3.0-or-later
# SPDX-FileCopyrightText: 2026 Jareer Abdullah
"""Writes the "Aurora" batch of effect packages (vexmotion.vx-*) into
src/crates/vexmotion-effects/packages/.

Each package is a folder with effect.toml and effect.wgsl, the same format as
the earlier vexmotion.vx-* batches. Re-running overwrites the same folders.

    python3 scripts/make_aurora_effects.py
"""
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PACKAGES = ROOT / "src" / "crates" / "vexmotion-effects" / "packages"

SPDX = (
    "// SPDX-License-Identifier: AGPL-3.0-or-later\n"
    "// SPDX-FileCopyrightText: 2026 Jareer Abdullah\n"
)
SPDX_TOML = SPDX.replace("//", "#")

HELPERS = """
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

fn vx_mod(x: f32, y: f32) -> f32 {
    return x - y * floor(x / y);
}

fn vx_enc(c: vec3<f32>) -> vec3<f32> {
    return pow(max(c, vec3<f32>(0.0)), vec3<f32>(0.45454545));
}

fn vx_dec(c: vec3<f32>) -> vec3<f32> {
    return pow(max(c, vec3<f32>(0.0)), vec3<f32>(2.2));
}

fn vx_rot(p: vec2<f32>, a: f32) -> vec2<f32> {
    let s = sin(a);
    let c = cos(a);
    return vec2<f32>(p.x * c - p.y * s, p.x * s + p.y * c);
}

fn vx_noise(p: vec2<f32>) -> f32 {
    let i = floor(p);
    let f = fract(p);
    let u = f * f * (vec2<f32>(3.0) - 2.0 * f);
    let a = vx_hash(i);
    let b = vx_hash(i + vec2<f32>(1.0, 0.0));
    let c = vx_hash(i + vec2<f32>(0.0, 1.0));
    let d = vx_hash(i + vec2<f32>(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

fn vx_hsv(c: vec3<f32>) -> vec3<f32> {
    let k = vec4<f32>(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
    let p = mix(vec4<f32>(c.bg, k.wz), vec4<f32>(c.gb, k.xy), step(c.b, c.g));
    let q = mix(vec4<f32>(p.xyw, c.r), vec4<f32>(c.r, p.yzx), step(p.x, c.r));
    let d = q.x - min(q.w, q.y);
    let e = 1.0e-10;
    return vec3<f32>(abs(q.z + (q.w - q.y) / (6.0 * d + e)), d / (q.x + e), q.x);
}

fn vx_rgb(c: vec3<f32>) -> vec3<f32> {
    let k = vec4<f32>(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
    let p = abs(fract(c.xxx + k.xyz) * 6.0 - k.www);
    return c.z * mix(k.xxx, clamp(p - k.xxx, vec3<f32>(0.0), vec3<f32>(1.0)), c.y);
}

fn vx_aspect() -> f32 {
    return frame.size.x / max(frame.size.y, 1.0);
}
"""


def P(key, label, lo, hi, step, default, unit=None, animate=True):
    return dict(key=key, label=label, min=lo, max=hi, step=step, default=default, unit=unit, animate=animate)


def E(key, label, labels, default=0):
    return dict(key=key, label=label, enum=labels, default=default)


EFFECTS = []


def fx(slug, name, category, description, params, body, moment=0.6):
    EFFECTS.append(dict(slug=slug, name=name, category=category, description=description,
                        params=params, body=body, moment=moment))


def num(v):
    if isinstance(v, float) and v == int(v):
        return str(int(v))
    return repr(v)


def write_toml(index, e):
    out = [SPDX_TOML, "format = 2\n\n[effect]\n"]
    out.append(f'id = "vexmotion.{e.get("prefix", "vx-")}{e["slug"]}"\n')
    out.append(f'name = "{e["name"]}"\n')
    out.append('kind = "effect"\n')
    out.append(f'category = "{e["category"]}"\n')
    out.append(f"order = {200 + index}\n")
    out.append(f'description = "{e["description"]}"\n')
    for p in e["params"]:
        out.append("\n[[param]]\n")
        out.append(f'key = "{p["key"]}"\n')
        out.append(f'label = "{p["label"]}"\n')
        if "enum" in p:
            n = len(p["enum"])
            out.append('type = "enum"\n')
            out.append("values = [" + ", ".join(str(i) for i in range(n)) + "]\n")
            out.append("labels = [" + ", ".join(f'"{x}"' for x in p["enum"]) + "]\n")
            out.append("min = 0\n")
            out.append(f"max = {n - 1}\n")
            out.append(f"default = {p['default']}\n")
        else:
            if p["unit"]:
                out.append(f'unit = "{p["unit"]}"\n')
            out.append(f"min = {num(p['min'])}\n")
            out.append(f"max = {num(p['max'])}\n")
            out.append(f"step = {num(p['step'])}\n")
            out.append(f"default = {num(p['default'])}\n")
            if p["animate"]:
                out.append("animate = true\n")
    out.append('\n[wgsl]\nentry = "effect.wgsl"\n')
    moment, knobs = CARDS.get(e["slug"], (None, {}))
    out.append(f'\n[card]\nmoment = {moment if moment is not None else e["moment"]}\n')
    if knobs:
        out.append("params = { " + ", ".join(f"{k} = {v}" for k, v in knobs.items()) + " }\n")
    return "".join(out)


def write_wgsl(e):
    fields = ", ".join(f"{p['key']}: f32" for p in e["params"])
    return (
        SPDX
        + f"\n// {e['name']}: see effect.toml.\n\n"
        + f"struct Params {{ {fields} }}\n"
        + HELPERS
        + e.get("pre", "")
        + "\nfn effect(uv: vec2<f32>) -> vec4<f32> {\n"
        + e["body"].strip("\n")
        + "\n}\n"
    )


# ---------------------------------------------------------------- Blur
fx("zoom-blur", "Zoom Blur", "Blur",
   "Streaks the picture outward from a point, as if the camera were punching in.",
   [P("amount", "Amount", 0, 40, 0.5, 12, "%"), P("cx", "Centre X", 0, 100, 1, 50, "%", False),
    P("cy", "Centre Y", 0, 100, 1, 50, "%", False)],
   """
    let c = vec2<f32>(params.cx, params.cy) / 100.0;
    var acc = vec4<f32>(0.0);
    for (var i = 0; i < 16; i++) {
        let k = f32(i) / 15.0;
        let s = 1.0 - k * params.amount / 100.0;
        acc += vx_at(c + (uv - c) * s);
    }
    return vx_straight(acc / 16.0);
""")

fx("direction-blur", "Direction Blur", "Blur",
   "A straight smear along any angle, like a fast pan.",
   [P("amount", "Length", 0, 20, 0.2, 4, "%"), P("angle", "Angle", -180, 180, 1, 0, "°")],
   """
    let a = params.angle * DEG;
    let d = vec2<f32>(cos(a), sin(a)) * params.amount / 100.0;
    var acc = vec4<f32>(0.0);
    for (var i = 0; i < 16; i++) {
        let k = f32(i) / 15.0 - 0.5;
        acc += vx_at(uv + d * k);
    }
    return vx_straight(acc / 16.0);
""")

fx("dream-haze", "Dream Haze", "Blur",
   "A soft, lifted glow over the whole picture, like a diffusion filter.",
   [P("amount", "Amount", 0, 100, 1, 50, "%"), P("softness", "Softness", 1, 12, 0.5, 5, "%"),
    P("lift", "Lift", 0, 30, 1, 8, "%")],
   """
    let r = params.softness / 100.0;
    var acc = vx_at(uv);
    for (var i = 0; i < 12; i++) {
        let a = f32(i) * 0.5236;
        let ring = select(0.5, 1.0, i % 2 == 0);
        acc += vx_at(uv + vec2<f32>(cos(a), sin(a) * vx_aspect()) * r * ring);
    }
    let soft = vx_straight(acc / 13.0);
    let c = vx_straight(vx_at(uv));
    let hazy = soft.rgb + vec3<f32>(params.lift / 100.0) * (1.0 - soft.rgb);
    return vec4<f32>(mix(c.rgb, hazy, params.amount / 100.0), c.a);
""")

# ------------------------------------------------------------- Distort
fx("pinch", "Pinch", "Distort",
   "Squeezes the middle of the picture in, or pushes it out.",
   [P("amount", "Pinch", 0.3, 3, 0.05, 1.6), P("size", "Size", 10, 100, 1, 50, "%"),
    P("cx", "Centre X", 0, 100, 1, 50, "%", False), P("cy", "Centre Y", 0, 100, 1, 50, "%", False)],
   """
    let asp = vx_aspect();
    let c = vec2<f32>(params.cx, params.cy) / 100.0;
    let p = (uv - c) * vec2<f32>(asp, 1.0);
    let rad = params.size / 100.0;
    let r = length(p);
    if (r >= rad || r < 0.00001) {
        return vx_straight(vx_at(uv));
    }
    let k = pow(r / rad, params.amount);
    let q = normalize(p) * rad * k;
    return vx_straight(vx_at(c + q / vec2<f32>(asp, 1.0)));
""")

fx("twirl", "Twirl", "Distort",
   "Spins the picture into a whirlpool around a point.",
   [P("amount", "Twist", -720, 720, 5, 180, "°"), P("size", "Size", 10, 100, 1, 50, "%"),
    P("speed", "Spin", 0, 5, 0.1, 0), P("cx", "Centre X", 0, 100, 1, 50, "%", False),
    P("cy", "Centre Y", 0, 100, 1, 50, "%", False)],
   """
    let asp = vx_aspect();
    let c = vec2<f32>(params.cx, params.cy) / 100.0;
    let p = (uv - c) * vec2<f32>(asp, 1.0);
    let rad = params.size / 100.0;
    let r = length(p);
    let fall = clamp(1.0 - r / rad, 0.0, 1.0);
    let a = (params.amount * DEG + frame.clip_time * params.speed) * fall * fall;
    let q = vx_rot(p, a);
    return vx_straight(vx_at(c + q / vec2<f32>(asp, 1.0)));
""")

fx("fisheye", "Fisheye", "Distort",
   "Bends the whole frame like a wide fisheye lens, or the other way round.",
   [P("amount", "Bend", -100, 100, 1, 45, "%"), P("zoom", "Zoom", 80, 200, 1, 100, "%")],
   """
    let asp = vx_aspect();
    let p = (uv - vec2<f32>(0.5)) * vec2<f32>(asp, 1.0) * 100.0 / params.zoom;
    let r2 = dot(p, p);
    let q = p * (1.0 + params.amount / 100.0 * r2 * 2.0);
    return vx_straight(vx_at(q / vec2<f32>(asp, 1.0) + vec2<f32>(0.5)));
""")

fx("pond-ripple", "Pond Ripple", "Distort",
   "Rings spread out from a point, like a drop landing on water.",
   [P("amount", "Height", 0, 10, 0.1, 2, "%"), P("frequency", "Rings", 2, 60, 1, 24),
    P("speed", "Speed", 0, 5, 0.1, 1), P("cx", "Centre X", 0, 100, 1, 50, "%", False),
    P("cy", "Centre Y", 0, 100, 1, 50, "%", False)],
   """
    let asp = vx_aspect();
    let c = vec2<f32>(params.cx, params.cy) / 100.0;
    let p = (uv - c) * vec2<f32>(asp, 1.0);
    let r = length(p);
    let w = sin(r * params.frequency - frame.clip_time * params.speed * 6.0);
    let d = select(vec2<f32>(0.0), normalize(p), r > 0.00001);
    let o = d * w * params.amount / 100.0 * exp(-r * 1.5);
    return vx_straight(vx_at(uv + o / vec2<f32>(asp, 1.0)));
""")

fx("melt", "Melt", "Distort",
   "The picture drips downward in uneven streaks.",
   [P("amount", "Drip", 0, 30, 0.5, 8, "%"), P("frequency", "Streaks", 2, 40, 1, 12),
    P("speed", "Speed", 0, 5, 0.1, 0.6)],
   """
    let t = frame.clip_time * params.speed;
    let n = vx_noise(vec2<f32>(uv.x * params.frequency, t));
    let drip = n * params.amount / 100.0 * (0.4 + 0.6 * uv.y);
    return vx_straight(vx_at(vec2<f32>(uv.x, uv.y - drip)));
""")

fx("liquid-swirl", "Liquid Swirl", "Distort",
   "Slow, flowing warps move the picture like oil on water.",
   [P("amount", "Amount", 0, 10, 0.1, 2.5, "%"), P("scale", "Scale", 1, 12, 0.1, 4),
    P("speed", "Speed", 0, 4, 0.1, 0.8)],
   """
    let t = frame.clip_time * params.speed;
    let p = uv * params.scale;
    let dx = sin(p.y * 1.7 + t * 1.3) + sin(p.x * 2.3 - t * 0.9) * 0.5;
    let dy = cos(p.x * 1.9 - t * 1.1) + cos(p.y * 2.7 + t * 0.7) * 0.5;
    return vx_straight(vx_at(uv + vec2<f32>(dx, dy) * params.amount / 100.0));
""")

# ----------------------------------------------------- Split & Mirror
fx("kaleidoscope", "Kaleidoscope", "Split & Mirror",
   "Folds the picture into mirrored wedges around the centre.",
   [P("segments", "Segments", 2, 16, 1, 6), P("rotation", "Rotation", -180, 180, 1, 0, "°"),
    P("spin", "Spin", 0, 5, 0.1, 0.2), P("zoom", "Zoom", 50, 400, 1, 180, "%")],
   """
    let asp = vx_aspect();
    let p = (uv - vec2<f32>(0.5)) * vec2<f32>(asp, 1.0);
    let r = length(p);
    let seg = TAU / max(params.segments, 1.0);
    var a = atan2(p.y, p.x) + params.rotation * DEG + frame.clip_time * params.spin;
    a = vx_mod(a, seg);
    a = abs(a - seg * 0.5);
    let q = vec2<f32>(cos(a), sin(a)) * r * 100.0 / params.zoom;
    return vx_straight(vx_at(q / vec2<f32>(asp, 1.0) + vec2<f32>(0.5)));
""")

fx("mirror-horizon", "Mirror Horizon", "Split & Mirror",
   "Reflects the picture below a horizon line, fading as it goes down.",
   [P("horizon", "Horizon", 20, 80, 1, 50, "%", False), P("fade", "Fade", 0, 100, 1, 55, "%"),
    P("ripple", "Ripple", 0, 5, 0.1, 0.6)],
   """
    let h = params.horizon / 100.0;
    if (uv.y < h) {
        return vx_straight(vx_at(uv));
    }
    let d = uv.y - h;
    let wob = sin(d * 90.0 - frame.clip_time * 3.0) * params.ripple / 400.0 * d;
    let src = vec2<f32>(uv.x + wob, h - d);
    let c = vx_straight(vx_at(src));
    let k = 1.0 - clamp(d / max(1.0 - h, 0.0001), 0.0, 1.0) * params.fade / 100.0;
    return vec4<f32>(c.rgb * k, c.a);
""")

fx("split-slide", "Split Slide", "Split & Mirror",
   "Two halves of the picture slide against each other up and down.",
   [P("amount", "Offset", 0, 50, 0.5, 12, "%"), P("speed", "Speed", 0, 5, 0.1, 1),
    P("angle", "Cut angle", -45, 45, 1, 0, "°")],
   """
    let t = sin(frame.clip_time * params.speed * 2.0);
    let a = params.angle * DEG;
    let side = (uv.x - 0.5) * cos(a) + (uv.y - 0.5) * sin(a) * 0.5;
    let dir = select(-1.0, 1.0, side > 0.0);
    return vx_straight(vx_at(vec2<f32>(uv.x, uv.y + dir * t * params.amount / 100.0)));
""")

# --------------------------------------------------------------- Glitch
fx("vhs-tracking", "VHS Tracking", "Glitch",
   "Wobbling bands, colour bleed and a rolling tracking bar, like a worn tape.",
   [P("amount", "Amount", 0, 100, 1, 40, "%"), P("bands", "Bands", 4, 60, 1, 24),
    P("speed", "Speed", 0, 5, 0.1, 1)],
   """
    let t = floor(frame.clip_time * params.speed * 12.0);
    let band = floor(uv.y * params.bands);
    let n = vx_hash(vec2<f32>(band, t)) - 0.5;
    let on = step(0.78, vx_hash(vec2<f32>(band * 1.7, t * 0.3)));
    let shift = n * on * params.amount / 100.0 * 0.12;
    let bar = smoothstep(0.0, 0.04, abs(vx_mod(uv.y - frame.clip_time * params.speed * 0.15, 1.0) - 0.5) - 0.46);
    let o = vec2<f32>(shift + (1.0 - bar) * 0.01 * params.amount / 100.0, 0.0);
    let r = vx_straight(vx_at(uv + o + vec2<f32>(0.004 * params.amount / 100.0, 0.0)));
    let g = vx_straight(vx_at(uv + o));
    let b = vx_straight(vx_at(uv + o - vec2<f32>(0.004 * params.amount / 100.0, 0.0)));
    return vec4<f32>(r.r, g.g, b.b, g.a);
""")

fx("scanline-tear", "Scanline Tear", "Glitch",
   "Thin lines of the picture tear sideways at random moments.",
   [P("amount", "Tear", 0, 40, 0.5, 10, "%"), P("lines", "Lines", 1, 12, 1, 4),
    P("speed", "Speed", 0, 5, 0.1, 1)],
   """
    let t = floor(frame.clip_time * params.speed * 10.0);
    var shift = 0.0;
    for (var i = 0; i < 12; i++) {
        if (f32(i) < params.lines) {
            let y = vx_hash(vec2<f32>(f32(i) + 1.0, t));
            let h = 0.004 + 0.02 * vx_hash(vec2<f32>(f32(i), t + 7.0));
            if (abs(uv.y - y) < h) {
                shift += (vx_hash(vec2<f32>(t, f32(i) * 3.1)) - 0.5) * params.amount / 50.0;
            }
        }
    }
    return vx_straight(vx_at(vec2<f32>(uv.x + shift, uv.y)));
""")

fx("digital-noise", "Digital Noise", "Glitch",
   "Blocky coloured static flickers over the picture.",
   [P("amount", "Amount", 0, 100, 1, 25, "%"), P("size", "Block size", 2, 60, 1, 16, "px"),
    P("speed", "Speed", 0, 5, 0.1, 1)],
   """
    let c = vx_straight(vx_at(uv));
    let cell = floor(uv * frame.size / params.size);
    let t = floor(frame.clip_time * params.speed * 15.0);
    let h = vx_hash(cell + vec2<f32>(t, t * 0.37));
    let on = step(1.0 - params.amount / 100.0 * 0.35, h);
    let col = vec3<f32>(vx_hash(cell + vec2<f32>(1.0, t)), vx_hash(cell + vec2<f32>(2.0, t)), vx_hash(cell + vec2<f32>(3.0, t)));
    return vec4<f32>(mix(c.rgb, vx_dec(col), on * 0.8), c.a);
""")

fx("glitch-echo", "Glitch Echo", "Glitch",
   "Ghost copies in red and cyan trail behind the picture and jump on the beat.",
   [P("amount", "Distance", 0, 20, 0.2, 4, "%"), P("jump", "Jump", 0, 100, 1, 50, "%"),
    P("speed", "Speed", 0, 5, 0.1, 1)],
   """
    let t = floor(frame.clip_time * params.speed * 8.0);
    let j = (vx_hash(vec2<f32>(t, 3.0)) - 0.5) * params.jump / 100.0;
    let d = vec2<f32>(params.amount / 100.0 + j * 0.1, j * 0.03);
    let c = vx_straight(vx_at(uv));
    let a = vx_straight(vx_at(uv - d));
    let b = vx_straight(vx_at(uv + d));
    return vec4<f32>(max(c.r * 0.7, a.r), max(c.g * 0.7, b.g * 0.9), max(c.b * 0.7, b.b), max(c.a, max(a.a, b.a)));
""")

# ---------------------------------------------------------------- Retro
fx("halftone", "Halftone", "Retro",
   "Prints the picture as a grid of dots, like a comic or newspaper.",
   [P("size", "Dot size", 4, 60, 1, 14, "px"), P("angle", "Angle", 0, 90, 1, 45, "°"),
    P("colour", "Colour", 0, 100, 1, 100, "%"), P("paper", "Paper", 0, 100, 1, 90, "%")],
   """
    let c = vx_straight(vx_at(uv));
    let px = uv * frame.size;
    let q = vx_rot(px, params.angle * DEG);
    let cell = floor(q / params.size) + vec2<f32>(0.5);
    let centre = vx_rot(cell * params.size, -params.angle * DEG) / frame.size;
    let s = vx_straight(vx_at(centre));
    let l = vx_luma(vx_enc(s.rgb));
    let d = length(fract(q / params.size) - vec2<f32>(0.5));
    let r = sqrt(max(1.0 - l, 0.0)) * 0.7;
    let dot_mask = 1.0 - smoothstep(r - 0.05, r + 0.05, d);
    let ink = mix(vec3<f32>(0.02), vx_dec(vx_enc(s.rgb) * 0.9), params.colour / 100.0);
    let paper = vec3<f32>(params.paper / 100.0);
    return vec4<f32>(mix(paper, ink, dot_mask), c.a);
""")

fx("pixelate", "Pixelate", "Retro",
   "Turns the picture into big square pixels.",
   [P("size", "Pixel size", 2, 80, 1, 12, "px")],
   """
    let cell = params.size / max(frame.size, vec2<f32>(1.0));
    let q = (floor(uv / cell) + vec2<f32>(0.5)) * cell;
    return vx_straight(vx_at(q));
""")

fx("dither", "Dither", "Retro",
   "Limits the colours and breaks the steps up with a fine dither pattern.",
   [P("levels", "Levels", 2, 16, 1, 4), P("spread", "Spread", 0, 100, 1, 60, "%"),
    P("size", "Grain", 1, 6, 1, 2, "px")],
   """
    let c = vx_straight(vx_at(uv));
    let p = floor(uv * frame.size / params.size);
    let th = fract(dot(p, vec2<f32>(0.7548776662, 0.56984029))) - 0.5;
    let e = vx_enc(c.rgb) + vec3<f32>(th * params.spread / 100.0 / max(params.levels - 1.0, 1.0));
    let n = max(params.levels - 1.0, 1.0);
    let q = floor(clamp(e, vec3<f32>(0.0), vec3<f32>(1.0)) * n + vec3<f32>(0.5)) / n;
    return vec4<f32>(vx_dec(q), c.a);
""")

fx("posterize", "Posterize", "Retro",
   "Flattens the colours into a few bold steps.",
   [P("levels", "Levels", 2, 12, 1, 5), P("edge", "Edge softness", 0, 100, 1, 0, "%")],
   """
    let c = vx_straight(vx_at(uv));
    let e = vx_enc(c.rgb);
    let n = max(params.levels, 2.0);
    let q = round(e * (n - 1.0)) / (n - 1.0);
    return vec4<f32>(vx_dec(mix(q, e, params.edge / 100.0)), c.a);
""")

# ----------------------------------------------------------------- Film
fx("film-grain", "Film Grain", "Film",
   "Fine moving grain, strongest in the mid-tones, like stock film.",
   [P("amount", "Amount", 0, 100, 1, 30, "%"), P("size", "Size", 1, 6, 0.5, 1.5, "px"),
    P("speed", "Speed", 0, 5, 0.1, 1)],
   """
    let c = vx_straight(vx_at(uv));
    let t = floor(frame.clip_time * params.speed * 24.0);
    let p = floor(uv * frame.size / params.size);
    let n = vx_hash(p + vec2<f32>(t * 17.0, t * 5.0)) - 0.5;
    let l = vx_luma(vx_enc(c.rgb));
    let w = 1.0 - abs(l - 0.5) * 1.6;
    let e = vx_enc(c.rgb) + vec3<f32>(n * params.amount / 100.0 * 0.45 * max(w, 0.15));
    return vec4<f32>(vx_dec(e), c.a);
""")

fx("dust-scratches", "Dust & Scratches", "Film",
   "Specks, hairs and vertical scratches flicker past like worn film.",
   [P("amount", "Amount", 0, 100, 1, 50, "%"), P("scratches", "Scratches", 0, 100, 1, 40, "%"),
    P("speed", "Speed", 0, 5, 0.1, 1)],
   """
    let c = vx_straight(vx_at(uv));
    let t = floor(frame.clip_time * params.speed * 12.0);
    let cell = floor(uv * vec2<f32>(60.0, 34.0));
    let h = vx_hash(cell + vec2<f32>(t * 3.0, t));
    let speck = step(1.0 - params.amount / 100.0 * 0.02, h);
    let x = vx_hash(vec2<f32>(t, 9.0));
    let sc = (1.0 - smoothstep(0.0, 0.0015, abs(uv.x - x))) * step(0.5, vx_hash(vec2<f32>(t, 4.0))) * params.scratches / 100.0;
    let light = max(speck, sc);
    return vec4<f32>(mix(c.rgb, vec3<f32>(1.0), light * 0.7), c.a);
""")

fx("film-burn", "Film Burn", "Film",
   "A hot orange burn flares from the edge, like film caught in the gate.",
   [P("amount", "Burn", 0, 100, 1, 60, "%"), P("speed", "Speed", 0, 4, 0.1, 0.7),
    P("side", "Side", 0, 100, 1, 100, "%", False)],
   """
    let c = vx_straight(vx_at(uv));
    let t = frame.clip_time * params.speed;
    let pulse = 0.5 + 0.5 * sin(t * 2.3) * sin(t * 0.7 + 1.0);
    let edge = mix(uv.x, 1.0 - uv.x, step(params.side, 50.0));
    let n = vx_noise(vec2<f32>(uv.y * 6.0, t * 1.5));
    let k = smoothstep(0.55 - 0.45 * pulse * params.amount / 100.0, 1.0, edge + (n - 0.5) * 0.35);
    let burn = mix(vec3<f32>(1.0, 0.25, 0.02), vec3<f32>(1.0, 0.85, 0.35), k * k);
    return vec4<f32>(c.rgb + burn * k * params.amount / 100.0 * 1.4, c.a);
""")

fx("cinema-gate", "Cinema Gate", "Film",
   "A tiny weave and flicker, as if the film is running through a projector.",
   [P("weave", "Weave", 0, 100, 1, 40, "%"), P("flicker", "Flicker", 0, 100, 1, 30, "%"),
    P("speed", "Speed", 0, 5, 0.1, 1)],
   """
    let t = floor(frame.clip_time * params.speed * 24.0);
    let o = (vec2<f32>(vx_hash(vec2<f32>(t, 1.0)), vx_hash(vec2<f32>(t, 2.0))) - vec2<f32>(0.5)) * 0.006 * params.weave / 100.0;
    let c = vx_straight(vx_at(uv + o));
    let f = 1.0 + (vx_hash(vec2<f32>(t, 5.0)) - 0.5) * 0.25 * params.flicker / 100.0;
    return vec4<f32>(c.rgb * f, c.a);
""")

# ---------------------------------------------------------------- Light
fx("soft-glow", "Soft Glow", "Light",
   "Bright parts of the picture bloom into a soft, warm glow.",
   [P("amount", "Glow", 0, 200, 1, 70, "%"), P("radius", "Radius", 1, 15, 0.5, 6, "%"),
    P("threshold", "Threshold", 0, 100, 1, 55, "%")],
   """
    let c = vx_straight(vx_at(uv));
    let r = params.radius / 100.0;
    var acc = vec3<f32>(0.0);
    for (var i = 0; i < 16; i++) {
        let a = f32(i) * 0.3927;
        let ring = 0.35 + 0.65 * f32(i % 4) / 3.0;
        let s = vx_straight(vx_at(uv + vec2<f32>(cos(a), sin(a) * vx_aspect()) * r * ring));
        let l = vx_luma(vx_enc(s.rgb));
        acc += s.rgb * smoothstep(params.threshold / 100.0, 1.0, l);
    }
    return vec4<f32>(c.rgb + acc / 16.0 * params.amount / 100.0 * 2.0, c.a);
""")

fx("light-leak", "Light Leak", "Light",
   "Warm washes of light drift across the frame, like a leaking camera back.",
   [P("amount", "Amount", 0, 100, 1, 55, "%"), P("speed", "Speed", 0, 4, 0.1, 0.5),
    P("hue", "Warmth", 0, 100, 1, 30, "%", False)],
   """
    let c = vx_straight(vx_at(uv));
    let t = frame.clip_time * params.speed;
    let b1 = exp(-length((uv - vec2<f32>(0.1 + 0.2 * sin(t), 0.3 + 0.2 * cos(t * 0.8))) * vec2<f32>(1.6, 1.0)) * 3.0);
    let b2 = exp(-length((uv - vec2<f32>(0.9 - 0.2 * cos(t * 0.7), 0.7 + 0.2 * sin(t * 1.1))) * vec2<f32>(1.6, 1.0)) * 3.5);
    let warm = mix(vec3<f32>(1.0, 0.3, 0.1), vec3<f32>(1.0, 0.8, 0.2), params.hue / 100.0);
    let cool = vec3<f32>(1.0, 0.35, 0.55);
    let leak = warm * b1 + cool * b2 * 0.7;
    return vec4<f32>(c.rgb + leak * params.amount / 100.0, c.a);
""")

fx("neon-edge", "Neon Edge", "Light",
   "Outlines every edge in glowing neon, picked up from the picture's own colours.",
   [P("strength", "Glow", 0, 100, 1, 60, "%"), P("thickness", "Thickness", 0.5, 4, 0.1, 1.5, "px"),
    P("dim", "Dim picture", 0, 100, 1, 65, "%")],
   """
    let px = vec2<f32>(params.thickness) / max(frame.size, vec2<f32>(1.0));
    let c = vx_straight(vx_at(uv));
    let l0 = vx_luma(vx_straight(vx_at(uv + vec2<f32>(-px.x, 0.0))).rgb);
    let r0 = vx_luma(vx_straight(vx_at(uv + vec2<f32>(px.x, 0.0))).rgb);
    let t0 = vx_luma(vx_straight(vx_at(uv + vec2<f32>(0.0, -px.y))).rgb);
    let b0 = vx_luma(vx_straight(vx_at(uv + vec2<f32>(0.0, px.y))).rgb);
    let e = clamp(length(vec2<f32>(r0 - l0, b0 - t0)) * 6.0, 0.0, 1.0);
    let h = vx_hsv(clamp(c.rgb, vec3<f32>(0.0), vec3<f32>(1.0)));
    let neon = vx_rgb(vec3<f32>(h.x, 0.9, 1.0));
    let base = c.rgb * (1.0 - params.dim / 100.0);
    return vec4<f32>(base + neon * e * params.strength / 100.0 * 3.0, c.a);
""")

fx("sun-flare", "Sun Flare", "Light",
   "A bright sun with streaks and lens rings drifts across the frame.",
   [P("amount", "Strength", 0, 100, 1, 70, "%"), P("px", "Position X", 0, 100, 1, 75, "%", False),
    P("py", "Position Y", 0, 100, 1, 25, "%", False), P("drift", "Drift", 0, 5, 0.1, 0.4)],
   """
    let c = vx_straight(vx_at(uv));
    let asp = vx_aspect();
    let s = vec2<f32>(params.px / 100.0 + 0.05 * sin(frame.clip_time * params.drift), params.py / 100.0);
    let d = (uv - s) * vec2<f32>(asp, 1.0);
    let r = length(d);
    let core = exp(-r * 14.0);
    let streak = exp(-abs(d.y) * 40.0) * exp(-abs(d.x) * 1.8) * 0.6;
    let axis = (vec2<f32>(0.5) - s) * vec2<f32>(asp, 1.0);
    var ghosts = 0.0;
    for (var i = 1; i < 4; i++) {
        let g = s * vec2<f32>(asp, 1.0) + axis * f32(i) * 0.7;
        let gd = length((uv * vec2<f32>(asp, 1.0)) - g) / (0.04 * f32(i));
        ghosts += exp(-gd * gd) * 0.25;
    }
    let col = vec3<f32>(1.0, 0.82, 0.55) * (core * 1.6 + streak) + vec3<f32>(0.6, 0.8, 1.0) * ghosts;
    return vec4<f32>(c.rgb + col * params.amount / 100.0, c.a);
""")

fx("sparkle-stars", "Sparkle Stars", "Light",
   "Tiny stars twinkle on the brightest parts of the picture.",
   [P("amount", "Amount", 0, 100, 1, 60, "%"), P("size", "Cell size", 10, 80, 1, 30, "px"),
    P("speed", "Twinkle", 0, 5, 0.1, 1.5)],
   """
    let c = vx_straight(vx_at(uv));
    let cell = uv * frame.size / params.size;
    let id = floor(cell);
    let f = fract(cell) - vec2<f32>(0.5);
    let jitter = (vec2<f32>(vx_hash(id), vx_hash(id + vec2<f32>(5.0, 3.0))) - vec2<f32>(0.5)) * 0.5;
    let p = f - jitter;
    let centre = (id + vec2<f32>(0.5) + jitter) * params.size / frame.size;
    let l = vx_luma(vx_enc(vx_straight(vx_at(centre)).rgb));
    let tw = 0.5 + 0.5 * sin(frame.clip_time * params.speed * 4.0 + vx_hash(id) * TAU);
    let star = exp(-length(p) * 14.0) + 0.6 * (exp(-abs(p.x) * 40.0) * exp(-abs(p.y) * 5.0) + exp(-abs(p.y) * 40.0) * exp(-abs(p.x) * 5.0));
    let on = smoothstep(0.55, 0.9, l) * step(0.55, vx_hash(id + vec2<f32>(9.0, 1.0)));
    return vec4<f32>(c.rgb + vec3<f32>(1.0, 0.95, 0.85) * star * tw * on * params.amount / 100.0, c.a);
""")

fx("prism-split", "Prism Split", "Light",
   "Three tinted copies fan out like light through a glass prism.",
   [P("amount", "Spread", 0, 15, 0.1, 3, "%"), P("angle", "Angle", -180, 180, 1, 20, "°"),
    P("spin", "Spin", 0, 5, 0.1, 0.3)],
   """
    let a = params.angle * DEG + frame.clip_time * params.spin;
    let d = vec2<f32>(cos(a), sin(a)) * params.amount / 100.0;
    let r = vx_straight(vx_at(uv + d));
    let g = vx_straight(vx_at(uv));
    let b = vx_straight(vx_at(uv - d));
    return vec4<f32>(r.r, g.g, b.b, max(g.a, max(r.a, b.a)));
""")

# ---------------------------------------------------------------- Color
fx("vibrance", "Vibrance", "Color",
   "Boosts the dull colours first and leaves strong ones alone.",
   [P("amount", "Amount", -100, 100, 1, 50, "%"), P("contrast", "Contrast", -50, 50, 1, 0, "%")],
   """
    let c = vx_straight(vx_at(uv));
    let e = vx_enc(c.rgb);
    let l = vx_luma(e);
    let sat = max(e.r, max(e.g, e.b)) - min(e.r, min(e.g, e.b));
    let k = 1.0 + params.amount / 100.0 * (1.0 - clamp(sat * 1.5, 0.0, 1.0));
    var o = vec3<f32>(l) + (e - vec3<f32>(l)) * k;
    o = (o - vec3<f32>(0.5)) * (1.0 + params.contrast / 100.0) + vec3<f32>(0.5);
    return vec4<f32>(vx_dec(clamp(o, vec3<f32>(0.0), vec3<f32>(1.0))), c.a);
""")

fx("rainbow-sweep", "Rainbow Sweep", "Color",
   "A band of shifting hues rolls across the picture.",
   [P("amount", "Amount", 0, 100, 1, 55, "%"), P("scale", "Width", 0.2, 4, 0.1, 1),
    P("speed", "Speed", 0, 5, 0.1, 0.6), P("angle", "Angle", -90, 90, 1, 20, "°")],
   """
    let c = vx_straight(vx_at(uv));
    let a = params.angle * DEG;
    let x = uv.x * cos(a) + uv.y * sin(a);
    let h = fract(x * params.scale - frame.clip_time * params.speed * 0.2);
    let tint = vx_rgb(vec3<f32>(h, 0.85, 1.0));
    let l = vx_luma(vx_enc(c.rgb));
    let o = mix(c.rgb, vx_dec(vx_enc(tint) * (0.4 + 0.8 * l)), params.amount / 100.0);
    return vec4<f32>(o, c.a);
""")

fx("aurora-tint", "Aurora Tint", "Color",
   "Teal and violet light curtains shimmer over the picture.",
   [P("amount", "Amount", 0, 100, 1, 50, "%"), P("speed", "Speed", 0, 4, 0.1, 0.6),
    P("scale", "Scale", 0.5, 6, 0.1, 2)],
   """
    let c = vx_straight(vx_at(uv));
    let t = frame.clip_time * params.speed;
    let n = vx_noise(vec2<f32>(uv.x * params.scale * 2.0 + t, uv.y * params.scale * 0.6 - t * 0.4));
    let wave = 0.5 + 0.5 * sin(uv.x * params.scale * 5.0 + n * 4.0 + t * 2.0);
    let teal = vec3<f32>(0.1, 0.9, 0.7);
    let violet = vec3<f32>(0.55, 0.3, 1.0);
    let tint = mix(teal, violet, wave);
    let k = (1.0 - uv.y) * (0.4 + 0.6 * n) * params.amount / 100.0;
    let screen = vec3<f32>(1.0) - (vec3<f32>(1.0) - c.rgb) * (vec3<f32>(1.0) - tint * k);
    return vec4<f32>(screen, c.a);
""")

# -------------------------------------------------------------- Stylize
fx("oil-paint", "Oil Paint", "Stylize",
   "Smears the picture into flat, painterly brush patches.",
   [P("radius", "Brush", 1, 6, 1, 3, "px"), P("sharp", "Sharpness", 0, 100, 1, 50, "%")],
   """
    let px = vec2<f32>(1.0) / max(frame.size, vec2<f32>(1.0));
    var best = 1.0e9;
    var out_rgb = vec3<f32>(0.0);
    var alpha = 0.0;
    for (var q = 0; q < 4; q++) {
        let sx = select(-1.0, 1.0, q % 2 == 1);
        let sy = select(-1.0, 1.0, q >= 2);
        var mean = vec3<f32>(0.0);
        var sq = 0.0;
        var a = 0.0;
        for (var j = 0; j < 3; j++) {
            for (var i = 0; i < 3; i++) {
                let o = vec2<f32>(f32(i) * sx, f32(j) * sy) * params.radius * 0.5 * px * 2.0;
                let s = vx_straight(vx_at(uv + o));
                mean += s.rgb;
                sq += dot(s.rgb, s.rgb);
                a += s.a;
            }
        }
        mean = mean / 9.0;
        let v = sq / 9.0 - dot(mean, mean);
        if (v < best) {
            best = v;
            out_rgb = mean;
            alpha = a / 9.0;
        }
    }
    let c = vx_straight(vx_at(uv));
    return vec4<f32>(mix(out_rgb, c.rgb, params.sharp / 100.0 * 0.4), alpha);
""")

fx("pencil-sketch", "Pencil Sketch", "Stylize",
   "Redraws the picture as pencil lines on paper.",
   [P("strength", "Line strength", 0, 100, 1, 65, "%"), P("thickness", "Thickness", 0.5, 4, 0.1, 1.2, "px"),
    P("colour", "Colour", 0, 100, 1, 0, "%"), P("paper", "Paper tone", 0, 100, 1, 40, "%")],
   """
    let c = vx_straight(vx_at(uv));
    let px = vec2<f32>(params.thickness) / max(frame.size, vec2<f32>(1.0));
    let tl = vx_luma(vx_straight(vx_at(uv + vec2<f32>(-px.x, -px.y))).rgb);
    let tr = vx_luma(vx_straight(vx_at(uv + vec2<f32>(px.x, -px.y))).rgb);
    let bl = vx_luma(vx_straight(vx_at(uv + vec2<f32>(-px.x, px.y))).rgb);
    let br = vx_luma(vx_straight(vx_at(uv + vec2<f32>(px.x, px.y))).rgb);
    let e = clamp(length(vec2<f32>((tr + br) - (tl + bl), (bl + br) - (tl + tr))) * 4.0, 0.0, 1.0);
    let grain = vx_hash(floor(uv * frame.size * 0.5)) * 0.06;
    let paper = mix(vec3<f32>(1.0, 1.0, 1.0), vec3<f32>(0.92, 0.88, 0.78), params.paper / 100.0) - vec3<f32>(grain);
    let ink = paper * (1.0 - e * params.strength / 100.0);
    let o = mix(ink, ink * (vec3<f32>(0.4) + c.rgb * 1.2), params.colour / 100.0);
    return vec4<f32>(o, c.a);
""")

fx("pop-art", "Pop Art", "Stylize",
   "Four flat poster colours, picked by brightness, with bold black outlines.",
   [P("amount", "Amount", 0, 100, 1, 100, "%"), P("outline", "Outline", 0, 100, 1, 50, "%"),
    E("palette", "Palette", ["Pop", "Neon", "Cool"])],
   """
    let c = vx_straight(vx_at(uv));
    let l = vx_luma(vx_enc(c.rgb));
    var a = vec3<f32>(0.04, 0.03, 0.18);
    var b = vec3<f32>(0.85, 0.1, 0.25);
    var d = vec3<f32>(1.0, 0.8, 0.1);
    var e = vec3<f32>(1.0, 0.97, 0.88);
    if (params.palette > 1.5) {
        a = vec3<f32>(0.02, 0.1, 0.2); b = vec3<f32>(0.0, 0.6, 0.8); d = vec3<f32>(0.4, 0.9, 0.5); e = vec3<f32>(1.0, 1.0, 0.9);
    } else if (params.palette > 0.5) {
        a = vec3<f32>(0.1, 0.02, 0.2); b = vec3<f32>(0.9, 0.2, 0.6); d = vec3<f32>(0.2, 0.8, 1.0); e = vec3<f32>(1.0, 0.95, 0.5);
    }
    var col = a;
    if (l > 0.75) { col = e; } else if (l > 0.5) { col = d; } else if (l > 0.25) { col = b; }
    let px = vec2<f32>(1.5) / max(frame.size, vec2<f32>(1.0));
    let gx = vx_luma(vx_straight(vx_at(uv + vec2<f32>(px.x, 0.0))).rgb) - vx_luma(vx_straight(vx_at(uv - vec2<f32>(px.x, 0.0))).rgb);
    let gy = vx_luma(vx_straight(vx_at(uv + vec2<f32>(0.0, px.y))).rgb) - vx_luma(vx_straight(vx_at(uv - vec2<f32>(0.0, px.y))).rgb);
    let edge = clamp(length(vec2<f32>(gx, gy)) * 6.0, 0.0, 1.0) * params.outline / 100.0;
    let poster = mix(vx_dec(col), vec3<f32>(0.0), edge);
    return vec4<f32>(mix(c.rgb, poster, params.amount / 100.0), c.a);
""")

fx("tile-mosaic", "Tile Mosaic", "Stylize",
   "Rebuilds the picture from square tiles with thin grout between them.",
   [P("size", "Tile size", 6, 100, 1, 24, "px"), P("grout", "Grout", 0, 40, 1, 10, "%"),
    P("bevel", "Shine", 0, 100, 1, 40, "%")],
   """
    let cell = frame.size / params.size;
    let id = floor(uv * cell);
    let f = fract(uv * cell);
    let centre = (id + vec2<f32>(0.5)) / cell;
    let c = vx_straight(vx_at(centre));
    let g = params.grout / 200.0;
    let m = step(g, f.x) * step(f.x, 1.0 - g) * step(g, f.y) * step(f.y, 1.0 - g);
    let shine = (1.0 - f.x - f.y + 1.0) * 0.5 - 0.5;
    let lit = c.rgb * (1.0 + shine * params.bevel / 100.0 * 0.6);
    return vec4<f32>(mix(vec3<f32>(0.02) * c.a, lit, m), c.a);
""")

# ---------------------------------------------------------------- Shake
fx("earthquake", "Earthquake", "Shake",
   "Hard, random jolts that rattle the whole frame.",
   [P("amount", "Force", 0, 10, 0.1, 2.5, "%"), P("speed", "Speed", 0, 5, 0.1, 1),
    P("roll", "Roll", 0, 10, 0.1, 1, "°")],
   """
    let t = floor(frame.clip_time * params.speed * 30.0);
    let o = (vec2<f32>(vx_hash(vec2<f32>(t, 1.0)), vx_hash(vec2<f32>(t, 2.0))) - vec2<f32>(0.5)) * 2.0 * params.amount / 100.0;
    let r = (vx_hash(vec2<f32>(t, 3.0)) - 0.5) * 2.0 * params.roll * DEG;
    let asp = vx_aspect();
    let p = vx_rot((uv - vec2<f32>(0.5)) * vec2<f32>(asp, 1.0), r) / vec2<f32>(asp, 1.0) + vec2<f32>(0.5);
    return vx_straight(vx_at(p + o));
""")

fx("zoom-punch", "Zoom Punch", "Shake",
   "A quick punch-in on every beat that settles back out.",
   [P("amount", "Punch", 0, 50, 0.5, 12, "%"), P("bpm", "Beats per min", 30, 240, 1, 120, None, False),
    P("decay", "Settle", 1, 20, 0.5, 8)],
   """
    let beat = 60.0 / max(params.bpm, 1.0);
    let phase = vx_mod(frame.clip_time, beat);
    let k = 1.0 + params.amount / 100.0 * exp(-params.decay * phase / beat * 2.0);
    return vx_straight(vx_at((uv - vec2<f32>(0.5)) / k + vec2<f32>(0.5)));
""")

fx("roll-wobble", "Roll Wobble", "Shake",
   "The frame rocks side to side like a boat on the water.",
   [P("amount", "Angle", 0, 30, 0.5, 4, "°"), P("speed", "Speed", 0, 5, 0.1, 1),
    P("zoom", "Zoom fit", 100, 150, 1, 108, "%")],
   """
    let asp = vx_aspect();
    let r = sin(frame.clip_time * params.speed * 3.0) * params.amount * DEG;
    let p = vx_rot((uv - vec2<f32>(0.5)) * vec2<f32>(asp, 1.0), r) * 100.0 / params.zoom;
    return vx_straight(vx_at(p / vec2<f32>(asp, 1.0) + vec2<f32>(0.5)));
""")

# ---------------------------------------------------------------- Flash
fx("strobe", "Strobe", "Flash",
   "Rapid flashes of white or colour. Flashing light can trouble some viewers, so keep the rate low.",
   [P("amount", "Brightness", 0, 100, 1, 60, "%"), P("rate", "Flashes per sec", 1, 10, 0.5, 4),
    P("duty", "Flash length", 5, 50, 1, 20, "%", False), P("tint", "Tint", 0, 100, 1, 0, "%", False)],
   """
    let c = vx_straight(vx_at(uv));
    let ph = fract(frame.clip_time * params.rate);
    let on = 1.0 - smoothstep(params.duty / 100.0 * 0.6, params.duty / 100.0, ph);
    let col = mix(vec3<f32>(1.0), vec3<f32>(0.4, 0.8, 1.0), params.tint / 100.0);
    return vec4<f32>(mix(c.rgb, col, on * params.amount / 100.0), c.a);
""")

fx("lightning", "Lightning", "Flash",
   "Irregular, cold flashes of lightning flicker across the scene.",
   [P("amount", "Brightness", 0, 100, 1, 70, "%"), P("frequency", "Frequency", 0.2, 3, 0.1, 1),
    P("cool", "Cold tint", 0, 100, 1, 60, "%", False)],
   """
    let c = vx_straight(vx_at(uv));
    let t = frame.clip_time * params.frequency;
    let slot = floor(t);
    let local = fract(t);
    let fire = step(0.45, vx_hash(vec2<f32>(slot, 11.0)));
    let flick = (step(0.1, local) * (1.0 - step(0.16, local))) + (step(0.22, local) * (1.0 - step(0.3, local))) * 0.7;
    let k = fire * flick * params.amount / 100.0;
    let col = mix(vec3<f32>(1.0), vec3<f32>(0.7, 0.8, 1.0), params.cool / 100.0);
    return vec4<f32>(c.rgb * (1.0 - k * 0.3) + col * k, c.a);
""")

# ---------------------------------------------------------------- Basic
fx("heartbeat", "Heartbeat", "Basic",
   "The picture pulses twice, like a heartbeat, then rests.",
   [P("amount", "Pulse", 0, 30, 0.5, 6, "%"), P("rate", "Beats per min", 30, 180, 1, 72, None, False)],
   """
    let period = 60.0 / max(params.rate, 1.0);
    let ph = vx_mod(frame.clip_time, period) / period;
    let xa = (ph - 0.08) / 0.05;
    let xb = (ph - 0.28) / 0.06;
    let a = exp(-xa * xa);
    let b = exp(-xb * xb) * 0.75;
    let k = 1.0 + (a + b) * params.amount / 100.0;
    return vx_straight(vx_at((uv - vec2<f32>(0.5)) / k + vec2<f32>(0.5)));
""")

fx("float-bob", "Float Bob", "Basic",
   "The picture drifts up and down with a gentle tilt, as if it were floating.",
   [P("amount", "Height", 0, 20, 0.5, 3, "%"), P("tilt", "Tilt", 0, 15, 0.5, 2, "°"),
    P("speed", "Speed", 0, 5, 0.1, 1), P("zoom", "Zoom fit", 100, 130, 1, 106, "%")],
   """
    let asp = vx_aspect();
    let t = frame.clip_time * params.speed * 2.0;
    let dy = sin(t) * params.amount / 100.0;
    let r = sin(t * 0.5 + 1.0) * params.tilt * DEG;
    let p = vx_rot((uv - vec2<f32>(0.5, 0.5 + dy)) * vec2<f32>(asp, 1.0), r) * 100.0 / params.zoom;
    return vx_straight(vx_at(p / vec2<f32>(asp, 1.0) + vec2<f32>(0.5)));
""")

fx("slide-loop", "Slide Loop", "Basic",
   "The picture slides endlessly in one direction and wraps around.",
   [P("speed", "Speed", 0, 5, 0.1, 0.5), P("angle", "Direction", -180, 180, 1, 0, "°")],
   """
    let a = params.angle * DEG;
    let d = vec2<f32>(cos(a), sin(a)) * frame.clip_time * params.speed * 0.2;
    return vx_straight(vx_at(vec2<f32>(vx_mod(uv.x + d.x, 1.0), vx_mod(uv.y + d.y, 1.0))));
""")


# What each card shows, where the defaults show little at the card's moment:
# (moment in seconds, knob values over the defaults).
CARDS = {
    "fisheye": (None, {"amount": 70}),
    "earthquake": (0.6, {"amount": 6, "roll": 3}),
    "zoom-punch": (0.05, {"amount": 20}),
    "heartbeat": (0.07, {"amount": 14}),
    "float-bob": (0.8, {"amount": 8, "tilt": 6}),
    "roll-wobble": (0.52, {"amount": 10}),
    "slide-loop": (2.5, {"speed": 1.5}),
    "strobe": (0.02, {"amount": 45}),
    "lightning": (3.12, {"amount": 90}),
    "melt": (0.6, {"amount": 18}),
    "pond-ripple": (0.6, {"amount": 5, "frequency": 30}),
    "liquid-swirl": (None, {"amount": 5}),
    "light-leak": (None, {"amount": 90}),
    "vibrance": (None, {"amount": 100}),
    "film-grain": (None, {"amount": 70, "size": 2}),
    "dust-scratches": (0.79, {"amount": 100, "scratches": 90}),
    "vhs-tracking": (None, {"amount": 75}),
    "cinema-gate": (0.5, {"weave": 100, "flicker": 70}),
    "posterize": (None, {"levels": 4}),
}


def main():
    assert len({e["slug"] for e in EFFECTS}) == len(EFFECTS), "duplicate slug"
    for index, e in enumerate(EFFECTS):
        folder = PACKAGES / f"vexmotion.vx-{e['slug']}"
        folder.mkdir(parents=True, exist_ok=True)
        (folder / "effect.toml").write_text(write_toml(index, e))
        (folder / "effect.wgsl").write_text(write_wgsl(e))
    print(f"wrote {len(EFFECTS)} packages")


if __name__ == "__main__":
    main()
