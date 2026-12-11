"""Generator for the VEXMOTION phase 3i packages.

Each package is one Python dict; `emit` writes its folder under
concat-effects/packages/, so nothing in Rust names it (build.rs lists the
folders). Shaders are written once here, validated with naga 30.0.1 (the
version the engine locks) and drawn once on a software Vulkan device to pin
the probes in fixtures.toml.
"""
import pathlib, textwrap

PKG = pathlib.Path('/home/claude/work/Concat-main/src/crates/concat-effects/packages')

HEADER_TOML = "# SPDX-License-Identifier: AGPL-3.0-or-later\n# SPDX-FileCopyrightText: 2026 Jareer Abdullah\n\n"
HEADER_WGSL = "// SPDX-License-Identifier: AGPL-3.0-or-later\n// SPDX-FileCopyrightText: 2026 Jareer Abdullah\n\n"

# What every picture effect gets in front of its own code. All names carry a
# `vx_` prefix so none can collide with the host's helpers (sample, hash,
# luma, contrast, saturation ... see concat-effects/src/shader.rs).
EFFECT_HELP = """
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
"""

# A transition has no `sample_premultiplied`, no clip time: only the two
# pictures, the size, the time and the progress.
TRANSITION_HELP = """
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
"""


def num(x):
    if isinstance(x, bool):
        return 'true' if x else 'false'
    if float(x) == int(x):
        return str(int(x))
    return repr(round(float(x), 6))


def P(key, label, lo, hi, default, step=1, unit=None, animate=False):
    return dict(key=key, label=label, min=lo, max=hi, default=default, step=step, unit=unit, animate=animate)


def E(key, label, labels, default=0):
    return dict(key=key, label=label, enum=labels, default=default)


def toml_of(pkg):
    kind = pkg['kind']
    out = [HEADER_TOML, 'format = 2\n\n[effect]\n']
    out.append(f'id = "{pkg["id"]}"\nname = "{pkg["name"]}"\nkind = "{kind}"\n')
    out.append(f'category = "{pkg["category"]}"\norder = {pkg["order"]}\n')
    out.append(f'description = "{pkg["description"]}"\n')
    for p in pkg.get('params', []):
        out.append('\n[[param]]\n')
        out.append(f'key = "{p["key"]}"\nlabel = "{p["label"]}"\n')
        if 'enum' in p:
            n = len(p['enum'])
            out.append('type = "enum"\n')
            out.append('values = [' + ', '.join(str(i) for i in range(n)) + ']\n')
            out.append('labels = [' + ', '.join(f'"{l}"' for l in p['enum']) + ']\n')
            out.append(f'min = 0\nmax = {n - 1}\ndefault = {p["default"]}\n')
        else:
            if p.get('unit'):
                out.append(f'unit = "{p["unit"]}"\n')
            out.append(f'min = {num(p["min"])}\nmax = {num(p["max"])}\nstep = {num(p["step"])}\ndefault = {num(p["default"])}\n')
            if p.get('animate'):
                out.append('animate = true\n')
    if kind == 'transition':
        out.append('\n[transition]\n')
        if pkg.get('xfade'):
            out.append(f'xfade = "{pkg["xfade"]}"\n')
        out.append('entry = "effect.wgsl"\n')
        out.append(f'\n[card]\nprogress = {num(pkg.get("card", 0.5))}\n')
    else:
        out.append('\n[wgsl]\nentry = "effect.wgsl"\n')
        out.append(f'\n[card]\nmoment = {num(pkg.get("card", 0.6))}\n')
    return ''.join(out)


def wgsl_of(pkg):
    params = pkg.get('params', [])
    fields = ', '.join(f'{p["key"]}: f32' for p in params)
    head = HEADER_WGSL + f'// {pkg["name"]}: see effect.toml.\n\n'
    help_ = TRANSITION_HELP if pkg['kind'] == 'transition' else EFFECT_HELP
    body = textwrap.dedent(pkg['wgsl']).strip('\n')
    return head + f'struct Params {{ {fields} }}\n' + help_ + '\n' + body + '\n'


def emit(pkg):
    d = PKG / pkg['id']
    d.mkdir(parents=True, exist_ok=True)
    (d / 'effect.toml').write_text(toml_of(pkg))
    (d / 'effect.wgsl').write_text(wgsl_of(pkg))
    return d
