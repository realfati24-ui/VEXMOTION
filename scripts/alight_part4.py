# SPDX-License-Identifier: AGPL-3.0-or-later
# SPDX-FileCopyrightText: 2026 Jareer Abdullah
"""Repeat and tile, stylize, generate."""
from alight_core import am, N, E, LIB

RT = "Repeat & Tile"
ST = "Stylize"
GE = "Generate"

LIB4 = LIB + """
// One transformed copy of the picture (premultiplied), transparent beyond its edges.
fn copy_at(uv: vec2<f32>, centre: vec2<f32>, off: vec2<f32>, sc: f32, rot: f32) -> vec4<f32> {
    let asp = vx_aspect();
    var q = (uv - centre - off) * vec2<f32>(asp, 1.0);
    q = vx_rot(q, -rot) / max(sc, 0.02);
    return vx_in(centre + q / vec2<f32>(asp, 1.0));
}

// A hexagon grid: (local position in the cell, the cell's centre), in a space where one cell is about 1 across.
fn hexcell(p: vec2<f32>) -> vec4<f32> {
    let s = vec2<f32>(1.0, 1.7320508);
    let h = s * 0.5;
    let a = vec2<f32>(vx_mod(p.x, s.x), vx_mod(p.y, s.y)) - h;
    let b = vec2<f32>(vx_mod(p.x - h.x, s.x), vx_mod(p.y - h.y, s.y)) - h;
    let gv = select(b, a, dot(a, a) < dot(b, b));
    return vec4<f32>(gv, p - gv);
}
"""

# ----------------------------------------------------------- Repeat & Tile
am("repeat", "Repeat", RT, "Stacks copies of the layer, each a little changed.",
   [N("count", "Copies", 1, 12, 6, step=1), N("dx", "Across", -50, 50, 6, "%"), N("dy", "Down", -50, 50, 4, "%"),
    N("scale", "Scale step", 50, 150, 92, "%"), N("turn", "Turn step", -45, 45, 4, "°"), N("fade", "Fade", 0, 100, 40, "%")],
   """
    let c = vec2<f32>(0.5);
    var acc = vec4<f32>(0.0);
    for (var i = 11; i >= 0; i--) {
        if (f32(i) < params.count) {
            let f = f32(i);
            let s = copy_at(uv, c, vec2<f32>(params.dx, params.dy) / 100.0 * f, pow(params.scale / 100.0, f), params.turn * DEG * f);
            acc = s * (1.0 - params.fade / 100.0 * f / max(params.count, 1.0)) + acc * (1.0 - s.a);
        }
    }
    return vx_straight(acc);""", pre=LIB4)

am("linear-repeat", "Linear Repeat", RT, "A row of copies marching in a straight line.",
   [N("count", "Copies", 1, 12, 5, step=1), N("spacing", "Spacing", 0, 80, 12, "%"), N("angle", "Angle", -180, 180, 0, "°"),
    N("scale", "Scale step", 50, 150, 95, "%"), N("fade", "Fade", 0, 100, 30, "%")],
   """
    var acc = vec4<f32>(0.0);
    let a = params.angle * DEG;
    let d = vec2<f32>(cos(a) / vx_aspect(), sin(a)) * params.spacing / 100.0;
    for (var i = 11; i >= 0; i--) {
        if (f32(i) < params.count) {
            let f = f32(i);
            let s = copy_at(uv, vec2<f32>(0.5), d * (f - (params.count - 1.0) * 0.5), pow(params.scale / 100.0, f) * 0.7, 0.0);
            acc = s * (1.0 - params.fade / 100.0 * f / max(params.count, 1.0)) + acc * (1.0 - s.a);
        }
    }
    return vx_straight(acc);""", pre=LIB4)

am("radial-repeat", "Radial Repeat", RT, "Copies arranged in a ring.",
   [N("count", "Copies", 1, 12, 6, step=1), N("radius", "Radius", 0, 50, 22, "%"), N("size", "Copy size", 10, 100, 40, "%"),
    N("spin", "Spin", -2, 2, 0.1), N("face", "Face out", 0, 100, 100, "%")],
   """
    var acc = vec4<f32>(0.0);
    for (var i = 11; i >= 0; i--) {
        if (f32(i) < params.count) {
            let a = 6.2831853 * f32(i) / params.count + frame.clip_time * params.spin * 6.2831853;
            let off = vec2<f32>(cos(a) / vx_aspect(), sin(a)) * params.radius / 100.0;
            let s = copy_at(uv, vec2<f32>(0.5), off, params.size / 100.0, (a + 1.5707963) * params.face / 100.0);
            acc = s + acc * (1.0 - s.a);
        }
    }
    return vx_straight(acc);""", pre=LIB4, moment=0.3)

am("scatter-repeat", "Scatter Repeat", RT, "Copies scattered at random over the frame.",
   [N("count", "Copies", 1, 12, 9, step=1), N("spread", "Spread", 0, 50, 30, "%"), N("size", "Size", 10, 100, 35, "%"),
    N("turn", "Random turn", 0, 180, 40, "°"), N("seed", "Seed", 0, 50, 3, step=1)],
   """
    var acc = vec4<f32>(0.0);
    for (var i = 11; i >= 0; i--) {
        if (f32(i) < params.count) {
            let h = hash2(vec2<f32>(f32(i), params.seed));
            let off = (h - vec2<f32>(0.5)) * 2.0 * params.spread / 100.0;
            let r = (vx_hash(vec2<f32>(f32(i), params.seed + 9.0)) - 0.5) * 2.0 * params.turn * DEG;
            let s = copy_at(uv, vec2<f32>(0.5), off, params.size / 100.0 * (0.7 + 0.6 * h.x), r);
            acc = s + acc * (1.0 - s.a);
        }
    }
    return vx_straight(acc);""", pre=LIB4)

am("grid-repeat", "Grid Repeat", RT, "Fills the frame with a grid of whole copies.",
   [N("cols", "Columns", 1, 12, 3, step=1), N("rows", "Rows", 1, 12, 3, step=1), N("gap", "Gap", 0, 30, 3, "%")],
   """
    let g = vec2<f32>(params.cols, params.rows);
    let f = fract(uv * g);
    let m = params.gap / 100.0 * 0.5;
    let inside = step(m, f.x) * step(f.x, 1.0 - m) * step(m, f.y) * step(f.y, 1.0 - m);
    let q = (f - vec2<f32>(m)) / (1.0 - 2.0 * m);
    return vx_straight(vx_in(q) * inside);""", pre=LIB4)

am("tiles", "Tiles", RT, "Repeats the picture as tiles, flipped or plain.",
   [N("count", "Tiles across", 1, 12, 3, step=1), E("mirror", "Alternate tiles", ["Plain", "Mirrored"])],
   """
    let g = uv * params.count;
    var f = fract(g);
    if (params.mirror > 0.5) {
        let id = floor(g);
        if (vx_mod(id.x, 2.0) > 0.5) { f.x = 1.0 - f.x; }
        if (vx_mod(id.y, 2.0) > 0.5) { f.y = 1.0 - f.y; }
    }
    return pic(f);""", pre=LIB4)

am("tile-rotate", "Tile Rotate", RT, "Tiles, each turned by a different quarter.",
   [N("count", "Tiles across", 1, 12, 4, step=1), N("seed", "Seed", 0, 50, 2, step=1), N("spin", "Spin tiles", 0, 100, 0, "%")],
   """
    let g = uv * params.count;
    let id = floor(g);
    var f = fract(g) - vec2<f32>(0.5);
    let k = floor(vx_hash(id + vec2<f32>(params.seed)) * 4.0) * 1.5707963 + params.spin / 100.0 * frame.clip_time;
    f = vx_rot(f, k);
    return pic(f + vec2<f32>(0.5));""", pre=LIB4, moment=0.3)

am("tile-shift", "Tile Shift", RT, "Tiles with every other row shifted aside.",
   [N("count", "Tiles across", 1, 12, 4, step=1), N("shift", "Shift", 0, 100, 50, "%"), N("slide", "Slide", -2, 2, 0.2)],
   """
    var g = uv * params.count;
    let row = floor(g.y);
    let sh = select(0.0, params.shift / 100.0, vx_mod(row, 2.0) > 0.5);
    g.x = g.x + sh + frame.clip_time * params.slide * select(-1.0, 1.0, vx_mod(row, 2.0) > 0.5);
    return pic(fract(g));""", pre=LIB4, moment=0.5)

am("hexagon-tiling", "Hexagon Tiling", RT, "The picture repeated in a honeycomb of hexagons.",
   [N("size", "Cells across", 2, 20, 5, step=0.5), N("gap", "Gap", 0, 30, 4, "%")],
   """
    let p = vec2<f32>(uv.x * vx_aspect(), uv.y) * params.size;
    let h = hexcell(p);
    let d = max(abs(h.x) * 0.8660254 + abs(h.y) * 0.5, abs(h.y)) * 2.0;
    let m = 1.0 - smoothstep(1.0 - params.gap / 100.0, 1.0 - params.gap / 100.0 + 0.02, d);
    let s = pic(h.xy * 0.9 + vec2<f32>(0.5));
    return vec4<f32>(s.rgb, s.a * m);""", pre=LIB4)

am("hexagon-array", "Hexagon Array", RT, "The picture rebuilt from flat-coloured hexagons.",
   [N("size", "Cells across", 4, 60, 18, step=1), N("gap", "Gap", 0, 30, 6, "%")],
   """
    let asp = vx_aspect();
    let p = vec2<f32>(uv.x * asp, uv.y) * params.size;
    let h = hexcell(p);
    let centre = vec2<f32>(h.z / asp, h.w) / params.size;
    let d = max(abs(h.x) * 0.8660254 + abs(h.y) * 0.5, abs(h.y)) * 2.0;
    let m = 1.0 - smoothstep(1.0 - params.gap / 100.0, 1.0 - params.gap / 100.0 + 0.04, d);
    let s = pic(centre);
    return vec4<f32>(s.rgb, s.a * m);""", pre=LIB4)

am("hexagon-tile-rotate", "Hexagon Tile Rotate", RT, "Hexagonal tiles, each turned a different way.",
   [N("size", "Cells across", 2, 20, 5, step=0.5), N("seed", "Seed", 0, 50, 4, step=1), N("spin", "Spin", 0, 3, 0)],
   """
    let p = vec2<f32>(uv.x * vx_aspect(), uv.y) * params.size;
    let h = hexcell(p);
    let k = floor(vx_hash(h.zw + vec2<f32>(params.seed)) * 6.0) * 1.0471976 + frame.clip_time * params.spin;
    return pic(vx_rot(h.xy * 0.9, k) + vec2<f32>(0.5));""", pre=LIB4, moment=0.3)

am("hexagon-tile-shift", "Hexagon Tile Shift", RT, "Hexagonal tiles, each showing a different patch.",
   [N("size", "Cells across", 2, 20, 5, step=0.5), N("shift", "Shift", 0, 100, 60, "%"), N("seed", "Seed", 0, 50, 4, step=1)],
   """
    let p = vec2<f32>(uv.x * vx_aspect(), uv.y) * params.size;
    let h = hexcell(p);
    let o = (hash2(h.zw + vec2<f32>(params.seed)) - vec2<f32>(0.5)) * params.shift / 100.0;
    return pic(h.xy * 0.9 + vec2<f32>(0.5) + o);""", pre=LIB4)

am("mosaic", "Mosaic", RT, "The picture rebuilt from flat squares, with a thin gap.",
   [N("size", "Squares across", 4, 100, 24, step=1), N("gap", "Gap", 0, 40, 8, "%")],
   """
    let g = vec2<f32>(params.size, params.size / vx_aspect());
    let id = floor(uv * g);
    let f = fract(uv * g);
    let m = params.gap / 200.0;
    let inside = step(m, f.x) * step(f.x, 1.0 - m) * step(m, f.y) * step(f.y, 1.0 - m);
    let s = pic((id + vec2<f32>(0.5)) / g);
    return vec4<f32>(s.rgb, s.a * inside);""", pre=LIB4)

am("pixelate", "Pixelate", RT, "Turns the picture into big square pixels.",
   [N("size", "Pixel size", 1, 80, 14, "px", step=1)],
   """
    let cell = vec2<f32>(params.size) / max(frame.size, vec2<f32>(1.0));
    return pic((floor(uv / cell) + vec2<f32>(0.5)) * cell);""", pre=LIB4)

# ------------------------------------------------------------------ Stylize
am("halftone-dots", "Halftone Dots", ST, "The picture printed as a grid of dots.",
   [N("size", "Dot size", 3, 60, 12, "px", step=1), N("angle", "Angle", 0, 90, 45, "°"), N("colour", "Colour", 0, 100, 100, "%")],
   """
    let c = pic(uv);
    let q = vx_rot(uv * frame.size, params.angle * DEG);
    let cell = floor(q / params.size) + vec2<f32>(0.5);
    let centre = vx_rot(cell * params.size, -params.angle * DEG) / frame.size;
    let s = pic(centre);
    let l = vx_luma(vx_enc(s.rgb));
    let d = length(fract(q / params.size) - vec2<f32>(0.5));
    let m = 1.0 - smoothstep(sqrt(max(1.0 - l, 0.0)) * 0.7 - 0.05, sqrt(max(1.0 - l, 0.0)) * 0.7 + 0.05, d);
    let ink = mix(vec3<f32>(0.02), vx_dec(vx_enc(s.rgb) * 0.9), params.colour / 100.0);
    return vec4<f32>(mix(vec3<f32>(0.9), ink, m), c.a);""", pre=LIB4)

am("halftone-lines", "Halftone Lines", ST, "The picture printed as lines that swell with the dark.",
   [N("size", "Line spacing", 3, 60, 10, "px", step=1), N("angle", "Angle", 0, 180, 45, "°"), N("colour", "Colour", 0, 100, 60, "%")],
   """
    let c = pic(uv);
    let q = vx_rot(uv * frame.size, params.angle * DEG);
    let l = vx_luma(vx_enc(c.rgb));
    let d = abs(fract(q.y / params.size) - 0.5) * 2.0;
    let w = 1.0 - l;
    let m = 1.0 - smoothstep(w - 0.1, w + 0.1, d);
    let ink = mix(vec3<f32>(0.02), vx_dec(vx_enc(c.rgb) * 0.85), params.colour / 100.0);
    return vec4<f32>(mix(vec3<f32>(0.92), ink, m), c.a);""", pre=LIB4)

am("cmyk-halftone-dots", "CMYK Halftone Dots", ST, "Four screens of cyan, magenta, yellow and black dots, as in print.",
   [N("size", "Dot size", 3, 40, 9, "px", step=1), N("angle", "Screen angle", 0, 90, 15, "°")],
   """
    let c = pic(uv);
    let e = vx_enc(c.rgb);
    let k = 1.0 - max(e.r, max(e.g, e.b));
    let cmy = (vec3<f32>(1.0) - e - vec3<f32>(k)) / max(1.0 - k, 0.0001);
    var paper = vec3<f32>(0.96);
    let angs = vec4<f32>(15.0, 75.0, 0.0, 45.0) + vec4<f32>(params.angle - 15.0);
    var ink = array<vec3<f32>, 4>(vec3<f32>(0.0, 0.68, 0.94), vec3<f32>(0.93, 0.0, 0.55), vec3<f32>(1.0, 0.95, 0.0), vec3<f32>(0.05));
    var cov = array<f32, 4>(cmy.x, cmy.y, cmy.z, k);
    for (var i = 0; i < 4; i++) {
        let a = angs[i] * DEG;
        let q = vx_rot(uv * frame.size, a) / params.size;
        let d = length(fract(q) - vec2<f32>(0.5)) * 2.0;
        let m = 1.0 - smoothstep(sqrt(cov[i]) - 0.15, sqrt(cov[i]) + 0.05, d);
        paper = paper * mix(vec3<f32>(1.0), ink[i], m);
    }
    return vec4<f32>(vx_dec(paper), c.a);""", pre=LIB4)

am("dots", "Dots", ST, "A grid of dots laid over the picture.",
   [N("size", "Spacing", 3, 80, 20, "px", step=1), N("radius", "Dot size", 5, 100, 35, "%"), N("hue", "Colour", 0, 360, 0, "°"),
    N("amount", "Amount", 0, 100, 60, "%")],
   """
    let c = pic(uv);
    let d = length(fract(uv * frame.size / params.size) - vec2<f32>(0.5)) * 2.0;
    let m = 1.0 - smoothstep(params.radius / 100.0, params.radius / 100.0 + 0.1, d);
    let col = select(tint(params.hue, 80.0, 100.0), vec3<f32>(1.0), params.hue < 1.0);
    return vec4<f32>(mix(c.rgb, col, m * params.amount / 100.0), c.a);""", pre=LIB4)

am("grid", "Grid", ST, "Lines of a grid laid over the picture.",
   [N("cols", "Columns", 1, 40, 8, step=1), N("width", "Line width", 0.1, 10, 1.5, "px"), N("hue", "Colour", 0, 360, 0, "°"), N("amount", "Amount", 0, 100, 70, "%")],
   """
    let c = pic(uv);
    let g = vec2<f32>(params.cols, params.cols / vx_aspect());
    let f = abs(fract(uv * g) - vec2<f32>(0.5)) * 2.0;
    let w = params.width / min(frame.size.x, frame.size.y) * max(g.x, g.y) * 2.0;
    let m = max(smoothstep(1.0 - w, 1.0, f.x), smoothstep(1.0 - w, 1.0, f.y));
    let col = select(tint(params.hue, 80.0, 100.0), vec3<f32>(1.0), params.hue < 1.0);
    return vec4<f32>(mix(c.rgb, col, m * params.amount / 100.0), c.a);""", pre=LIB4)

am("checker", "Checker", ST, "A checkerboard laid over the picture.",
   [N("size", "Squares across", 2, 40, 10, step=1), N("amount", "Amount", 0, 100, 50, "%"), N("hue", "Colour", 0, 360, 220, "°")],
   """
    let c = pic(uv);
    let g = floor(vec2<f32>(uv.x * params.size, uv.y * params.size / vx_aspect()));
    let on = vx_mod(g.x + g.y, 2.0);
    return vec4<f32>(mix(c.rgb, tint(params.hue, 70.0, 100.0), on * params.amount / 100.0), c.a);""", pre=LIB4)

am("stripes", "Stripes", ST, "Stripes laid over the picture.",
   [N("count", "Stripes", 1, 60, 12, step=1), N("angle", "Angle", -180, 180, 45, "°"), N("amount", "Amount", 0, 100, 50, "%"),
    N("hue", "Colour", 0, 360, 330, "°"), N("speed", "Slide", -3, 3, 0)],
   """
    let c = pic(uv);
    let a = params.angle * DEG;
    let p = dot(uv - vec2<f32>(0.5), vec2<f32>(cos(a), sin(a))) * params.count + frame.clip_time * params.speed;
    let on = step(0.5, fract(p));
    return vec4<f32>(mix(c.rgb, tint(params.hue, 75.0, 100.0), on * params.amount / 100.0), c.a);""", pre=LIB4, moment=0.5)

am("noise", "Noise", ST, "Grain, in colour or in grey.",
   [N("amount", "Amount", 0, 100, 30, "%"), N("size", "Grain size", 1, 8, 1.5, "px"), E("kind", "Grain", ["Grey", "Colour"]), N("speed", "Speed", 0, 30, 12)],
   """
    let c = pic(uv);
    let t = floor(frame.clip_time * params.speed);
    let p = floor(uv * frame.size / params.size) + vec2<f32>(t * 13.0, t * 7.0);
    var n = vec3<f32>(vx_hash(p) - 0.5);
    if (params.kind > 0.5) { n = vec3<f32>(vx_hash(p) - 0.5, vx_hash(p + vec2<f32>(3.0, 1.0)) - 0.5, vx_hash(p + vec2<f32>(7.0, 5.0)) - 0.5); }
    return vec4<f32>(vx_dec(clamp(vx_enc(c.rgb) + n * params.amount / 100.0, vec3<f32>(0.0), vec3<f32>(1.0))), c.a);""", pre=LIB4)

am("block-noise", "Block Noise", ST, "Blocky digital noise over the picture.",
   [N("amount", "Amount", 0, 100, 40, "%"), N("size", "Block size", 1, 40, 12, "px", step=1), N("speed", "Speed", 0, 30, 10)],
   """
    let c = pic(uv);
    let t = floor(frame.clip_time * params.speed);
    let id = floor(uv * frame.size / params.size);
    let n = vx_hash(id + vec2<f32>(t * 3.0, t));
    let col = vec3<f32>(vx_hash(id + vec2<f32>(1.0, t)), vx_hash(id + vec2<f32>(2.0, t)), vx_hash(id + vec2<f32>(3.0, t)));
    return vec4<f32>(mix(c.rgb, vx_dec(col), step(1.0 - params.amount / 100.0 * 0.5, n)), c.a);""", pre=LIB4, moment=0.4)

am("block-dissolve", "Block Dissolve", ST, "The layer dissolves away in blocks.",
   [N("progress", "Progress", 0, 100, 50, "%"), N("size", "Block size", 1, 40, 12, "%"), N("soft", "Edge", 0, 50, 10, "%")],
   """
    let c = vx_straight(vx_in(uv));
    let id = floor(uv * 100.0 / max(params.size, 1.0));
    let n = vx_hash(id);
    let k = params.soft / 100.0 + 0.001;
    let t = params.progress / 100.0 * (1.0 + k) ;
    return vec4<f32>(c.rgb, c.a * smoothstep(t - k, t, n + 0.0) );""", pre=LIB4)

am("dissolve", "Dissolve", ST, "The layer dissolves away in a cloud of grain.",
   [N("progress", "Progress", 0, 100, 50, "%"), N("grain", "Grain size", 1, 20, 3, "px"), N("soft", "Edge", 0, 50, 10, "%")],
   """
    let c = vx_straight(vx_in(uv));
    let n = fbm(floor(uv * frame.size / params.grain) * 0.05) * 0.5 + vx_hash(floor(uv * frame.size / params.grain)) * 0.5;
    let k = params.soft / 100.0 + 0.001;
    let t = params.progress / 100.0 * (1.0 + k);
    return vec4<f32>(c.rgb, c.a * smoothstep(t - k, t, n));""", pre=LIB4)

am("contour-gradient", "Contour Gradient", ST, "Smooth bands of colour following the picture's brightness.",
   [N("bands", "Bands", 2, 30, 8, step=1), N("hue", "Colour", 0, 360, 260, "°"), N("range", "Colour range", 0, 360, 120, "°"), N("amount", "Amount", 0, 100, 100, "%")],
   """
    let c = pic(uv);
    let l = clamp(vx_luma(vx_enc(c.rgb)), 0.0, 1.0);
    let b = fract(l * params.bands);
    let col = vx_dec(vx_rgb(vec3<f32>(fract((params.hue + params.range * b) / 360.0), 0.8, 0.35 + 0.65 * b)));
    return vec4<f32>(mix(c.rgb, col, params.amount / 100.0), c.a);""", pre=LIB4)

am("contour-lines", "Contour Lines", ST, "Map-style lines at steps of brightness.",
   [N("lines", "Lines", 2, 40, 12, step=1), N("width", "Line width", 0.2, 5, 1, "px"), N("amount", "Amount", 0, 100, 100, "%")],
   """
    let c = pic(uv);
    let l = clamp(vx_luma(vx_enc(c.rgb)), 0.0, 1.0) * params.lines;
    let px = vec2<f32>(1.0) / frame.size;
    let g = length(vec2<f32>(vx_luma(vx_enc(pic(uv + vec2<f32>(px.x, 0.0)).rgb)) - vx_luma(vx_enc(pic(uv - vec2<f32>(px.x, 0.0)).rgb)),
                              vx_luma(vx_enc(pic(uv + vec2<f32>(0.0, px.y)).rgb)) - vx_luma(vx_enc(pic(uv - vec2<f32>(0.0, px.y)).rgb)))) * params.lines + 0.001;
    let d = abs(fract(l) - 0.5) / g;
    let m = 1.0 - smoothstep(params.width * 0.5, params.width * 0.5 + 1.0, d * 0.5);
    return vec4<f32>(mix(c.rgb, vec3<f32>(0.02) * m + c.rgb * (1.0 - m) * 1.0, params.amount / 100.0 * m), c.a);""", pre=LIB4)

am("contour-strips", "Contour Strips", ST, "Alternating light and dark strips by brightness.",
   [N("strips", "Strips", 2, 40, 10, step=1), N("amount", "Amount", 0, 100, 80, "%")],
   """
    let c = pic(uv);
    let l = clamp(vx_luma(vx_enc(c.rgb)), 0.0, 1.0);
    let on = step(0.5, fract(l * params.strips * 0.5));
    return vec4<f32>(mix(c.rgb, c.rgb * (0.35 + 0.9 * on), params.amount / 100.0), c.a);""", pre=LIB4)

am("find-edges", "Find Edges", ST, "Draws only the edges of the picture.",
   [N("strength", "Strength", 0, 300, 120, "%"), N("width", "Width", 0.5, 4, 1, "px"), E("mode", "On", ["White", "Black"]), N("amount", "Amount", 0, 100, 100, "%")],
   """
    let c = pic(uv);
    let px = vec2<f32>(params.width) / frame.size;
    var gx = vec3<f32>(0.0);
    var gy = vec3<f32>(0.0);
    gx = pic(uv + vec2<f32>(px.x, 0.0)).rgb - pic(uv - vec2<f32>(px.x, 0.0)).rgb;
    gy = pic(uv + vec2<f32>(0.0, px.y)).rgb - pic(uv - vec2<f32>(0.0, px.y)).rgb;
    let e = clamp(length(vec2<f32>(vx_luma(gx), vx_luma(gy))) * params.strength / 20.0, 0.0, 1.0);
    var o = vec3<f32>(1.0 - e);
    if (params.mode > 0.5) { o = vec3<f32>(e); }
    return vec4<f32>(mix(c.rgb, o, params.amount / 100.0), c.a);""", pre=LIB4)

am("electric-edges", "Electric Edges", ST, "Edges crackle with neon energy.",
   [N("strength", "Strength", 0, 300, 140, "%"), N("hue", "Colour", 0, 360, 190, "°"), N("speed", "Crackle", 0, 10, 3), N("dim", "Dim picture", 0, 100, 70, "%")],
   """
    let c = pic(uv);
    let px = vec2<f32>(1.5) / frame.size;
    let gx = vx_luma(pic(uv + vec2<f32>(px.x, 0.0)).rgb) - vx_luma(pic(uv - vec2<f32>(px.x, 0.0)).rgb);
    let gy = vx_luma(pic(uv + vec2<f32>(0.0, px.y)).rgb) - vx_luma(pic(uv - vec2<f32>(0.0, px.y)).rgb);
    let e = clamp(length(vec2<f32>(gx, gy)) * params.strength / 15.0, 0.0, 1.0);
    let flick = 0.6 + 0.4 * vx_noise(uv * 40.0 + vec2<f32>(frame.clip_time * params.speed * 8.0, 0.0));
    return vec4<f32>(c.rgb * (1.0 - params.dim / 100.0) + tint(params.hue, 70.0, 100.0) * e * flick * 3.0, c.a);""", pre=LIB4, moment=0.5)

am("clouds", "Clouds", GE, "Soft drifting clouds over the picture.",
   [N("amount", "Amount", 0, 100, 60, "%"), N("scale", "Scale", 0.5, 12, 3), N("speed", "Drift", 0, 3, 0.3), N("hue", "Tint", 0, 360, 210, "°")],
   """
    let c = pic(uv);
    let n = fbm(uv * params.scale + vec2<f32>(frame.clip_time * params.speed, 0.0));
    let cl = smoothstep(0.35, 0.8, n);
    let col = mix(vec3<f32>(1.0), tint(params.hue, 15.0, 100.0), 0.5);
    return vec4<f32>(mix(c.rgb, col, cl * params.amount / 100.0), c.a);""", pre=LIB4, moment=0.5)

am("turbulence", "Turbulence", GE, "Swirling, colourful turbulence over the picture.",
   [N("amount", "Amount", 0, 100, 50, "%"), N("scale", "Scale", 0.5, 10, 2.5), N("speed", "Evolution", 0, 3, 0.4), N("hue", "Colour", 0, 360, 280, "°")],
   """
    let c = pic(uv);
    let t = frame.clip_time * params.speed;
    let n = fbm(uv * params.scale + vec2<f32>(fbm(uv * params.scale * 2.0 + vec2<f32>(t, 0.0)), t * 0.7));
    let col = vx_dec(vx_rgb(vec3<f32>(fract(params.hue / 360.0 + n * 0.5), 0.8, 0.4 + 0.6 * n)));
    return vec4<f32>(mix(c.rgb, col, params.amount / 100.0), c.a);""", pre=LIB4, moment=0.5)

am("voronoi-cells", "Voronoi Cells", GE, "The picture rebuilt from irregular glass-like cells.",
   [N("cells", "Cells across", 3, 40, 12, step=1), N("edge", "Edge", 0, 100, 40, "%"), N("jitter", "Irregularity", 0, 100, 100, "%"), N("speed", "Drift", 0, 3, 0.3)],
   """
    let asp = vx_aspect();
    let p = vec2<f32>(uv.x * asp, uv.y) * params.cells;
    let id = floor(p);
    let f = fract(p);
    var best = 9.0;
    var second = 9.0;
    var bestc = vec2<f32>(0.0);
    for (var j = -1; j <= 1; j++) {
        for (var i = -1; i <= 1; i++) {
            let g = vec2<f32>(f32(i), f32(j));
            let h = hash2(id + g);
            let o = g + mix(vec2<f32>(0.5), vec2<f32>(0.5) + 0.5 * sin(h * 6.2831853 + frame.clip_time * params.speed), params.jitter / 100.0) - f;
            let d = dot(o, o);
            if (d < best) { second = best; best = d; bestc = id + g + vec2<f32>(0.5); }
            else if (d < second) { second = d; }
        }
    }
    let s = pic(vec2<f32>(bestc.x / asp, bestc.y) / params.cells);
    let edge = smoothstep(0.0, 0.08, sqrt(second) - sqrt(best));
    return vec4<f32>(s.rgb * mix(1.0, edge, params.edge / 100.0), s.a);""", pre=LIB4, moment=0.5)

am("simple-starfield", "Simple Starfield", GE, "Twinkling stars scattered over the picture.",
   [N("amount", "Stars", 0, 100, 50, "%"), N("size", "Size", 1, 10, 3, "px"), N("twinkle", "Twinkle", 0, 8, 2)],
   """
    let c = pic(uv);
    let cell = uv * frame.size / (params.size * 6.0);
    let id = floor(cell);
    let f = fract(cell) - vx_hash(id + vec2<f32>(3.0, 1.0)) * 0.6 - vec2<f32>(0.2);
    let on = step(1.0 - params.amount / 100.0 * 0.3, vx_hash(id));
    let tw = 0.6 + 0.4 * sin(frame.clip_time * params.twinkle * 3.0 + vx_hash(id) * 40.0);
    let s = exp(-length(f) * 12.0) * tw * on;
    return vec4<f32>(c.rgb + vec3<f32>(s), max(c.a, s));""", pre=LIB4, moment=0.5)

am("starfield", "Starfield", GE, "Stars rushing toward you through space.",
   [N("speed", "Speed", 0, 3, 0.6), N("density", "Stars", 1, 100, 40, "%"), N("amount", "Amount", 0, 100, 100, "%")] + [N("cx", "Centre X", 0, 100, 50, "%", animate=False), N("cy", "Centre Y", 0, 100, 50, "%", animate=False)],
   """
    let c = pic(uv);
    let p = (uv - vec2<f32>(params.cx, params.cy) / 100.0) * vec2<f32>(vx_aspect(), 1.0);
    var acc = 0.0;
    for (var layer = 0; layer < 4; layer++) {
        let z = fract(frame.clip_time * params.speed * 0.3 + f32(layer) * 0.25);
        let q = p / max(z, 0.02) * 4.0;
        let id = floor(q);
        let f = fract(q) - vec2<f32>(0.5);
        let on = step(1.0 - params.density / 100.0 * 0.4, vx_hash(id + vec2<f32>(f32(layer) * 13.0)));
        acc += exp(-length(f) * 9.0 / max(z, 0.2)) * on * smoothstep(0.0, 0.2, z) * (1.0 - z);
    }
    return vec4<f32>(c.rgb * (1.0 - params.amount / 200.0) + vec3<f32>(acc) * params.amount / 100.0, max(c.a, acc));""", pre=LIB4, moment=0.5)

am("lightning", "Lightning", GE, "A crackling bolt of lightning strikes through the frame.",
   [N("width", "Width", 0.2, 6, 1.5, "%"), N("glow", "Glow", 0, 200, 100, "%"), N("hue", "Colour", 0, 360, 215, "°"), N("rate", "Strikes per sec", 0.2, 6, 1)],
   """
    let c = pic(uv);
    let t = floor(frame.clip_time * params.rate);
    let phase = fract(frame.clip_time * params.rate);
    let x0 = 0.25 + 0.5 * vx_hash(vec2<f32>(t, 1.0));
    let path = x0 + (fbm(vec2<f32>(uv.y * 9.0, t)) - 0.5) * 0.35 + sin(uv.y * 6.0 + t) * 0.03;
    let d = abs(uv.x - path) * vx_aspect();
    let core = exp(-d / (params.width / 100.0 * 0.5));
    let halo = exp(-d * 14.0) * params.glow / 100.0 * 0.6;
    let flash = 1.0 - smoothstep(0.0, 0.5, phase);
    let col = mix(vec3<f32>(1.0), tint(params.hue, 60.0, 100.0), 0.55);
    return vec4<f32>(c.rgb * (1.0 + flash * 0.3) + col * (core + halo) * flash * 2.0, max(c.a, core * flash));""", pre=LIB4, moment=0.1)

am("heart", "Heart", GE, "Cuts the picture into a heart.",
   [N("size", "Size", 10, 100, 60, "%"), N("soft", "Edge softness", 0, 30, 2, "%"), N("px", "Position X", 0, 100, 50, "%"), N("py", "Position Y", 0, 100, 50, "%")],
   """
    let c = pic(uv);
    var p = (uv - vec2<f32>(params.px, params.py) / 100.0) * vec2<f32>(vx_aspect(), 1.0) / (params.size / 100.0) * 2.0;
    p.y = -p.y + 0.5;
    let x = abs(p.x);
    let d = pow(x * x + p.y * p.y - 1.0, 3.0) - x * x * p.y * p.y * p.y;
    let k = params.soft / 100.0 * 0.5 + 0.005;
    return vec4<f32>(c.rgb, c.a * (1.0 - smoothstep(-k, k, d)));""", pre=LIB4)

am("star", "Star", GE, "Cuts the picture into a star.",
   [N("points", "Points", 3, 12, 5, step=1), N("size", "Size", 10, 100, 60, "%"), N("inner", "Sharpness", 5, 95, 45, "%"),
    N("soft", "Edge softness", 0, 30, 2, "%"), N("turn", "Turn", -180, 180, 0, "°")],
   """
    let c = pic(uv);
    let p = vx_rot((uv - vec2<f32>(0.5)) * vec2<f32>(vx_aspect(), 1.0), -params.turn * DEG - 1.5707963);
    let a = vx_mod(atan2(p.y, p.x), 6.2831853 / params.points) - 3.14159265 / params.points;
    let r = length(p);
    let edge = mix(params.inner / 100.0, 1.0, 0.5 + 0.5 * cos(a * params.points)) * params.size / 200.0;
    let k = params.soft / 100.0 * 0.2 + 0.003;
    return vec4<f32>(c.rgb, c.a * (1.0 - smoothstep(edge - k, edge + k, r)));""", pre=LIB4)
