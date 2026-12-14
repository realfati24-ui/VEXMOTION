# SPDX-License-Identifier: AGPL-3.0-or-later
# SPDX-FileCopyrightText: 2026 Jareer Abdullah
"""Blur and sharpen, colour correction, keys and mattes."""
from alight_core import am, N, E, LIB

PC = [N("cx", "Centre X", 0, 100, 50, "%", animate=False), N("cy", "Centre Y", 0, 100, 50, "%", animate=False)]

# ------------------------------------------------------------------ Blur
am("gaussian-blur", "Gaussian Blur", "Blur", "Softens the picture evenly in every direction.",
   [N("radius", "Blur", 0, 30, 4, "%")],
   "    return vx_straight(blur_at(uv, rad2(params.radius), false));", pre=LIB, card={"radius": 6})

am("box-blur", "Box Blur", "Blur", "A square-edged blur: quick, flat and even.",
   [N("radius", "Blur", 0, 30, 4, "%")],
   """
    let r = rad2(params.radius);
    var acc = vec4<f32>(0.0);
    for (var j = -2; j <= 2; j++) {
        for (var i = -2; i <= 2; i++) {
            acc += vx_at(uv + vec2<f32>(f32(i), f32(j)) * r * 0.5);
        }
    }
    return vx_straight(acc / 25.0);""", pre=LIB, card={"radius": 6})

am("precise-box-blur", "Precise Box Blur", "Blur", "A box blur with finer steps, smoother at large sizes.",
   [N("radius", "Blur", 0, 30, 4, "%")],
   """
    let r = rad2(params.radius);
    var acc = vec4<f32>(0.0);
    for (var j = -4; j <= 4; j++) {
        for (var i = -4; i <= 4; i++) {
            acc += vx_at(uv + vec2<f32>(f32(i), f32(j)) * r * 0.25);
        }
    }
    return vx_straight(acc / 81.0);""", pre=LIB, card={"radius": 6})

am("directional-blur", "Directional Blur", "Blur", "Smears the picture along a line at any angle.",
   [N("length", "Length", 0, 40, 6, "%"), N("angle", "Angle", -180, 180, 0, "°")],
   """
    let a = params.angle * DEG;
    let d = vec2<f32>(cos(a) / vx_aspect(), sin(a)) * params.length / 100.0;
    var acc = vec4<f32>(0.0);
    for (var i = 0; i < 24; i++) {
        acc += vx_at(uv + d * (f32(i) / 23.0 - 0.5));
    }
    return vx_straight(acc / 24.0);""", pre=LIB, card={"length": 12, "angle": 20})

am("zoom-blur", "Zoom Blur", "Blur", "Streaks the picture toward or away from a point.",
   [N("amount", "Amount", 0, 60, 12, "%")] + PC,
   """
    let c = vec2<f32>(params.cx, params.cy) / 100.0;
    var acc = vec4<f32>(0.0);
    for (var i = 0; i < 24; i++) {
        acc += vx_at(c + (uv - c) * (1.0 - f32(i) / 23.0 * params.amount / 100.0));
    }
    return vx_straight(acc / 24.0);""", pre=LIB, card={"amount": 25})

am("spin-blur", "Spin Blur", "Blur", "Spins the picture around a point as it blurs.",
   [N("angle", "Angle", 0, 90, 12, "°")] + PC,
   """
    let c = vec2<f32>(params.cx, params.cy) / 100.0;
    let asp = vx_aspect();
    var acc = vec4<f32>(0.0);
    for (var i = 0; i < 24; i++) {
        let a = (f32(i) / 23.0 - 0.5) * params.angle * DEG;
        let q = vx_rot((uv - c) * vec2<f32>(asp, 1.0), a) / vec2<f32>(asp, 1.0);
        acc += vx_at(c + q);
    }
    return vx_straight(acc / 24.0);""", pre=LIB, card={"angle": 30})

am("lens-blur", "Lens Blur", "Blur", "A camera-lens blur: bright points open into soft discs.",
   [N("radius", "Size", 0, 20, 4, "%"), N("boost", "Highlights", 0, 100, 50, "%")],
   """
    let r = rad2(params.radius);
    var acc = vec4<f32>(0.0);
    var wsum = 0.0;
    for (var i = 0; i < 40; i++) {
        let t = (f32(i) + 0.5) / 40.0;
        let a = f32(i) * 2.3999632;
        let p = uv + vec2<f32>(cos(a), sin(a)) * sqrt(t) * r;
        let s = vx_at(p);
        let w = 1.0 + params.boost / 25.0 * pow(vx_luma(s.rgb), 3.0);
        acc += s * w;
        wsum += w;
    }
    return vx_straight(acc / wsum);""", pre=LIB, card={"radius": 6, "boost": 90})

am("inner-blur", "Inner Blur", "Blur", "Blurs the picture without letting it bleed past its own edges.",
   [N("radius", "Blur", 0, 30, 4, "%")],
   """
    let r = rad2(params.radius);
    let b = blur_at(uv, r, true);
    let c = vx_in(uv);
    let rgb = b.rgb / max(b.a, 0.0001);
    return vec4<f32>(rgb, c.a);""", pre=LIB, card={"radius": 8})

am("mask-blur", "Mask Blur", "Blur", "Softens the layer's edge, leaving its colours alone.",
   [N("radius", "Blur", 0, 30, 3, "%")],
   """
    let c = vx_straight(vx_in(uv));
    let b = blur_at(uv, rad2(params.radius), true);
    return vec4<f32>(c.rgb, b.a);""", pre=LIB, card={"radius": 8})

am("feather", "Feather", "Blur", "Fades the layer's edges into transparency.",
   [N("amount", "Feather", 0, 30, 6, "%")],
   """
    let c = vx_straight(vx_in(uv));
    let b = blur_at(uv, rad2(params.amount), true).a;
    return vec4<f32>(c.rgb, c.a * smoothstep(0.3, 0.95, b));""", pre=LIB, card={"amount": 12})

am("smooth-edges", "Smooth Edges", "Blur", "Rounds off ragged edges of the layer's matte.",
   [N("radius", "Smoothing", 0, 10, 1.5, "%"), N("sharp", "Edge sharpness", 0, 100, 60, "%")],
   """
    let c = vx_straight(vx_in(uv));
    let b = blur_at(uv, rad2(params.radius), true).a;
    let k = mix(0.5, 0.05, params.sharp / 100.0);
    return vec4<f32>(c.rgb, smoothstep(0.5 - k, 0.5 + k, b));""", pre=LIB)

am("sharpen", "Sharpen", "Blur", "Brings out fine detail and edges.",
   [N("amount", "Amount", 0, 300, 100, "%"), N("radius", "Radius", 0, 3, 0.4, "%")],
   """
    let c = pic(uv);
    let b = vx_straight(blur_at(uv, rad2(params.radius), false));
    return vec4<f32>(max(c.rgb + (c.rgb - b.rgb) * params.amount / 100.0, vec3<f32>(0.0)), c.a);""", pre=LIB, card={"amount": 250, "radius": 0.6})

am("unsharp-mask", "Unsharp Mask", "Blur", "Sharpens only where the detail is strong enough.",
   [N("amount", "Amount", 0, 300, 120, "%"), N("radius", "Radius", 0, 3, 0.5, "%"), N("threshold", "Threshold", 0, 50, 4, "%")],
   """
    let c = pic(uv);
    let b = vx_straight(blur_at(uv, rad2(params.radius), false));
    let d = c.rgb - b.rgb;
    let m = smoothstep(0.0, params.threshold / 100.0 + 0.0001, abs(vx_luma(d)));
    return vec4<f32>(max(c.rgb + d * params.amount / 100.0 * m, vec3<f32>(0.0)), c.a);""", pre=LIB, card={"amount": 250})

# --------------------------------------------------------- Color Correct
CC = "Color Correct"
am("brightness-contrast", "Brightness / Contrast", CC, "Lightens or darkens, and widens or narrows the range.",
   [N("brightness", "Brightness", -100, 100, 15, "%"), N("contrast", "Contrast", -100, 100, 20, "%")],
   """
    let c = pic(uv);
    var e = vx_enc(c.rgb);
    e = (e - vec3<f32>(0.5)) * (1.0 + params.contrast / 100.0) + vec3<f32>(0.5 + params.brightness / 200.0);
    return vec4<f32>(vx_dec(clamp(e, vec3<f32>(0.0), vec3<f32>(1.0))), c.a);""", pre=LIB, card={"brightness": 20, "contrast": 45})

am("exposure-gamma", "Exposure / Gamma", CC, "Exposure in stops, and the mid-tones' gamma.",
   [N("exposure", "Exposure", -4, 4, 0.5, "EV"), N("gamma", "Gamma", 0.2, 3, 1)],
   """
    let c = pic(uv);
    let e = c.rgb * exp2(params.exposure);
    return vec4<f32>(pow(max(e, vec3<f32>(0.0)), vec3<f32>(1.0 / max(params.gamma, 0.05))), c.a);""", pre=LIB, card={"exposure": 1, "gamma": 1.4})

am("highlights-shadows", "Highlights and Shadows", CC, "Pulls the brightest parts down and the darkest up, or the reverse.",
   [N("shadows", "Shadows", -100, 100, 40, "%"), N("highlights", "Highlights", -100, 100, -30, "%")],
   """
    let c = pic(uv);
    let e = vx_enc(c.rgb);
    let l = vx_luma(e);
    let ws = (1.0 - l) * (1.0 - l);
    let wh = l * l;
    let o = e + vec3<f32>(params.shadows / 100.0 * 0.35 * ws + params.highlights / 100.0 * 0.35 * wh);
    return vec4<f32>(vx_dec(clamp(o, vec3<f32>(0.0), vec3<f32>(1.0))), c.a);""", pre=LIB, card={"shadows": 80, "highlights": -60})

am("saturation-vibrance", "Saturation / Vibrance", CC, "How rich the colours are; vibrance spares the strong ones.",
   [N("saturation", "Saturation", -100, 100, 30, "%"), N("vibrance", "Vibrance", -100, 100, 30, "%")],
   """
    let c = pic(uv);
    let e = vx_enc(c.rgb);
    let l = vx_luma(e);
    let s = max(e.r, max(e.g, e.b)) - min(e.r, min(e.g, e.b));
    let k = (1.0 + params.saturation / 100.0) * (1.0 + params.vibrance / 100.0 * (1.0 - clamp(s * 1.5, 0.0, 1.0)));
    return vec4<f32>(vx_dec(clamp(vec3<f32>(l) + (e - vec3<f32>(l)) * k, vec3<f32>(0.0), vec3<f32>(1.0))), c.a);""", pre=LIB, card={"saturation": 60, "vibrance": 60})

am("hue-shift", "Hue Shift", CC, "Turns every colour around the colour wheel.",
   [N("hue", "Hue", -180, 180, 90, "°")],
   """
    let c = pic(uv);
    var h = vx_hsv(clamp(vx_enc(c.rgb), vec3<f32>(0.0), vec3<f32>(1.0)));
    h.x = fract(h.x + params.hue / 360.0);
    return vec4<f32>(vx_dec(vx_rgb(h)), c.a);""", pre=LIB)

am("color-temperature", "Color Temperature", CC, "Warms the picture toward orange or cools it toward blue.",
   [N("temperature", "Temperature", -100, 100, 40, "%"), N("tint", "Tint", -100, 100, 0, "%")],
   """
    let c = pic(uv);
    let t = params.temperature / 100.0;
    let g = params.tint / 100.0;
    return vec4<f32>(c.rgb * vec3<f32>(1.0 + 0.3 * t + 0.1 * g, 1.0 - 0.15 * g, 1.0 - 0.3 * t + 0.1 * g), c.a);""", pre=LIB, card={"temperature": 80})

am("color-tune", "Color Tune", CC, "Adds or takes away red, green and blue.",
   [N("red", "Red", -100, 100, 25, "%"), N("green", "Green", -100, 100, 0, "%"), N("blue", "Blue", -100, 100, -25, "%")],
   """
    let c = pic(uv);
    let e = vx_enc(c.rgb) + vec3<f32>(params.red, params.green, params.blue) / 300.0;
    return vec4<f32>(vx_dec(clamp(e, vec3<f32>(0.0), vec3<f32>(1.0))), c.a);""", pre=LIB, card={"red": 60, "blue": -60})

am("colorize", "Colorize", CC, "Paints the picture in one colour, keeping its light and dark.",
   [N("hue", "Hue", 0, 360, 200, "°"), N("saturation", "Saturation", 0, 100, 70, "%"), N("amount", "Amount", 0, 100, 100, "%")],
   """
    let c = pic(uv);
    let l = vx_luma(vx_enc(c.rgb));
    let col = vx_dec(vx_rgb(vec3<f32>(fract(params.hue / 360.0), params.saturation / 100.0, clamp(l * 1.1, 0.0, 1.0))));
    return vec4<f32>(mix(c.rgb, col, params.amount / 100.0), c.a);""", pre=LIB)

am("invert", "Invert", CC, "Swaps every colour for its opposite.",
   [E("mode", "Mode", ["Colors", "Brightness only"]), N("amount", "Amount", 0, 100, 100, "%")],
   """
    let c = pic(uv);
    let e = vx_enc(c.rgb);
    var o = vec3<f32>(1.0) - e;
    if (params.mode > 0.5) {
        let h = vx_hsv(clamp(e, vec3<f32>(0.0), vec3<f32>(1.0)));
        o = vx_rgb(vec3<f32>(h.x, h.y, 1.0 - h.z));
    }
    return vec4<f32>(vx_dec(mix(e, o, params.amount / 100.0)), c.a);""", pre=LIB)

am("posterize", "Posterize", CC, "Flattens the colours into a few steps.",
   [N("levels", "Levels", 2, 32, 5, step=1)],
   """
    let c = pic(uv);
    let n = max(params.levels, 2.0);
    return vec4<f32>(vx_dec(floor(vx_enc(c.rgb) * n) / (n - 1.0) * (n - 1.0) / n + vec3<f32>(0.5 / n)), c.a);""", pre=LIB)

am("threshold", "Threshold", CC, "Turns the picture into black and white at a chosen brightness.",
   [N("level", "Level", 0, 100, 50, "%"), N("softness", "Softness", 0, 50, 2, "%")],
   """
    let c = pic(uv);
    let l = vx_luma(vx_enc(c.rgb));
    let k = params.softness / 100.0 + 0.001;
    let v = smoothstep(params.level / 100.0 - k, params.level / 100.0 + k, l);
    return vec4<f32>(vec3<f32>(v), c.a);""", pre=LIB)

am("hot-color", "Hot Color", CC, "Tames colours too bright or too rich to be safe on a screen.",
   [N("limit", "Limit", 50, 100, 80, "%"), N("sat", "Saturation limit", 0, 100, 70, "%")],
   """
    let c = pic(uv);
    var h = vx_hsv(clamp(vx_enc(c.rgb), vec3<f32>(0.0), vec3<f32>(1.0)));
    h.z = min(h.z, params.limit / 100.0);
    h.y = min(h.y, params.sat / 100.0);
    return vec4<f32>(vx_dec(vx_rgb(h)), c.a);""", pre=LIB, card={"limit": 60, "sat": 40})

am("gradient-map", "Gradient Map", CC, "Colours the picture by brightness, from a shadow colour to a highlight colour.",
   [N("shadow", "Shadow hue", 0, 360, 260, "°"), N("highlight", "Highlight hue", 0, 360, 40, "°"),
    N("sat", "Saturation", 0, 100, 80, "%"), N("amount", "Amount", 0, 100, 100, "%")],
   """
    let c = pic(uv);
    let l = clamp(vx_luma(vx_enc(c.rgb)), 0.0, 1.0);
    let lo = tint(params.shadow, params.sat, 18.0);
    let hi = tint(params.highlight, params.sat * 0.6, 100.0);
    return vec4<f32>(mix(c.rgb, mix(lo, hi, l), params.amount / 100.0), c.a);""", pre=LIB)

am("palette-map", "Palette Map", CC, "Reduces the picture to a four-colour palette by brightness.",
   [N("h1", "Colour 1", 0, 360, 250, "°"), N("h2", "Colour 2", 0, 360, 320, "°"),
    N("h3", "Colour 3", 0, 360, 30, "°"), N("h4", "Colour 4", 0, 360, 55, "°"), N("soft", "Softness", 0, 100, 20, "%")],
   """
    let c = pic(uv);
    let l = clamp(vx_luma(vx_enc(c.rgb)), 0.0, 1.0) * 3.0;
    let k = params.soft / 100.0 * 0.5 + 0.02;
    let p0 = tint(params.h1, 80.0, 20.0);
    let p1 = tint(params.h2, 75.0, 50.0);
    let p2 = tint(params.h3, 80.0, 85.0);
    let p3 = tint(params.h4, 40.0, 100.0);
    var o = p0;
    o = mix(o, p1, smoothstep(1.0 - k, 1.0 + k, l));
    o = mix(o, p2, smoothstep(2.0 - k, 2.0 + k, l));
    o = mix(o, p3, smoothstep(3.0 - k, 3.0 + k, l * 1.0 + 0.0));
    return vec4<f32>(o, c.a);""", pre=LIB)

am("spectral-map", "Spectral Map", CC, "Paints brightness as a rainbow.",
   [N("offset", "Start", 0, 360, 240, "°"), N("range", "Range", -360, 360, -240, "°"), N("amount", "Amount", 0, 100, 100, "%")],
   """
    let c = pic(uv);
    let l = clamp(vx_luma(vx_enc(c.rgb)), 0.0, 1.0);
    let col = vx_dec(vx_rgb(vec3<f32>(fract((params.offset + params.range * l) / 360.0), 0.9, 0.35 + 0.65 * l)));
    return vec4<f32>(mix(c.rgb, col, params.amount / 100.0), c.a);""", pre=LIB)

_CH = ["Red", "Green", "Blue", "Brightness", "Zero", "One"]
am("channel-remap-rgb", "Channel Remap (RGB)", CC, "Takes each output channel from any input channel.",
   [E("red", "Red from", _CH, 2), E("green", "Green from", _CH, 0), E("blue", "Blue from", _CH, 1)],
   """
    let c = pic(uv);
    let e = vx_enc(c.rgb);
    var src = array<f32, 6>(e.r, e.g, e.b, vx_luma(e), 0.0, 1.0);
    let o = vec3<f32>(src[u32(params.red)], src[u32(params.green)], src[u32(params.blue)]);
    return vec4<f32>(vx_dec(o), c.a);""", pre=LIB)

_HSV = ["Hue", "Saturation", "Value", "Zero", "One"]
am("channel-remap-hsv", "Channel Remap (HSV)", CC, "Takes hue, saturation and value from any of the three.",
   [E("hue", "Hue from", _HSV, 1), E("sat", "Saturation from", _HSV, 2), E("val", "Value from", _HSV, 0)],
   """
    let c = pic(uv);
    let h = vx_hsv(clamp(vx_enc(c.rgb), vec3<f32>(0.0), vec3<f32>(1.0)));
    var src = array<f32, 5>(h.x, h.y, h.z, 0.0, 1.0);
    let o = vec3<f32>(src[u32(params.hue)], src[u32(params.sat)], src[u32(params.val)]);
    return vec4<f32>(vx_dec(vx_rgb(o)), c.a);""", pre=LIB)

am("replace-color", "Replace Color", CC, "Swaps one colour in the picture for another.",
   [N("src_hue", "From hue", 0, 360, 30, "°"), N("dst_hue", "To hue", 0, 360, 200, "°"),
    N("range", "Range", 1, 90, 30, "°"), N("soft", "Softness", 0, 100, 40, "%")],
   """
    let c = pic(uv);
    var h = vx_hsv(clamp(vx_enc(c.rgb), vec3<f32>(0.0), vec3<f32>(1.0)));
    var d = abs(h.x * 360.0 - params.src_hue);
    d = min(d, 360.0 - d);
    let m = (1.0 - smoothstep(params.range * (1.0 - params.soft / 100.0), params.range, d)) * step(0.08, h.y);
    h.x = fract(mix(h.x, params.dst_hue / 360.0, m));
    return vec4<f32>(vx_dec(vx_rgb(h)), c.a);""", pre=LIB)

am("spot-color", "Spot Color", CC, "Keeps one colour and turns everything else grey.",
   [N("hue", "Keep hue", 0, 360, 10, "°"), N("range", "Range", 1, 90, 35, "°"), N("soft", "Softness", 0, 100, 40, "%")],
   """
    let c = pic(uv);
    let e = vx_enc(c.rgb);
    let h = vx_hsv(clamp(e, vec3<f32>(0.0), vec3<f32>(1.0)));
    var d = abs(h.x * 360.0 - params.hue);
    d = min(d, 360.0 - d);
    let keep = 1.0 - smoothstep(params.range * (1.0 - params.soft / 100.0), params.range, d);
    return vec4<f32>(vx_dec(mix(vec3<f32>(vx_luma(e)), e, keep)), c.a);""", pre=LIB)

am("iridescence", "Iridescence", CC, "A slow oil-slick sheen of shifting hues.",
   [N("amount", "Amount", 0, 100, 50, "%"), N("scale", "Scale", 0.2, 6, 1.5), N("speed", "Speed", 0, 4, 0.5)],
   """
    let c = pic(uv);
    let l = vx_luma(vx_enc(c.rgb));
    let t = frame.clip_time * params.speed;
    let h = fract((uv.x * 0.6 + uv.y * 0.4 + l * 0.8) * params.scale + t * 0.2);
    let sheen = vx_dec(vx_rgb(vec3<f32>(h, 0.6, 1.0)));
    return vec4<f32>(c.rgb * (1.0 - params.amount / 200.0) + sheen * params.amount / 100.0 * (0.2 + 0.8 * l), c.a);""", pre=LIB, moment=0.5)

am("gradient-overlay", "Gradient Overlay", CC, "Lays a two-colour gradient over the picture.",
   [N("h1", "Start hue", 0, 360, 330, "°"), N("h2", "End hue", 0, 360, 200, "°"), N("angle", "Angle", -180, 180, 90, "°"),
    N("amount", "Amount", 0, 100, 50, "%")],
   """
    let c = pic(uv);
    let a = params.angle * DEG;
    let t = clamp(dot(uv - vec2<f32>(0.5), vec2<f32>(cos(a), sin(a))) + 0.5, 0.0, 1.0);
    let g = mix(tint(params.h1, 85.0, 100.0), tint(params.h2, 85.0, 100.0), t);
    return vec4<f32>(mix(c.rgb, g, params.amount / 100.0), c.a);""", pre=LIB)

am("four-color-gradient", "Four-color Gradient", CC, "A gradient from four colours, one in each corner.",
   [N("h1", "Top left", 0, 360, 330, "°"), N("h2", "Top right", 0, 360, 40, "°"),
    N("h3", "Bottom left", 0, 360, 260, "°"), N("h4", "Bottom right", 0, 360, 190, "°"),
    N("amount", "Amount", 0, 100, 100, "%")],
   """
    let c = pic(uv);
    let top = mix(tint(params.h1, 80.0, 100.0), tint(params.h2, 80.0, 100.0), uv.x);
    let bottom = mix(tint(params.h3, 80.0, 100.0), tint(params.h4, 80.0, 100.0), uv.x);
    let g = mix(top, bottom, uv.y);
    return vec4<f32>(mix(c.rgb, g, params.amount / 100.0), max(c.a, params.amount / 100.0));""", pre=LIB)

am("solid-color", "Solid Color", CC, "Fills the picture with one colour, keeping its shape.",
   [N("hue", "Hue", 0, 360, 350, "°"), N("sat", "Saturation", 0, 100, 85, "%"), N("light", "Brightness", 0, 100, 100, "%"),
    N("amount", "Amount", 0, 100, 100, "%")],
   """
    let c = pic(uv);
    return vec4<f32>(mix(c.rgb, tint(params.hue, params.sat, params.light), params.amount / 100.0), c.a);""", pre=LIB, card={"amount": 60})

am("fill-behind", "Fill Behind", CC, "Puts a colour behind the layer, filling its see-through parts.",
   [N("hue", "Hue", 0, 360, 220, "°"), N("sat", "Saturation", 0, 100, 70, "%"), N("light", "Brightness", 0, 100, 35, "%"),
    N("opacity", "Opacity", 0, 100, 100, "%")],
   """
    let c = vx_in(uv);
    let bg = tint(params.hue, params.sat, params.light) * (params.opacity / 100.0);
    let o = c + vec4<f32>(bg, params.opacity / 100.0) * (1.0 - c.a);
    return vx_straight(o);""", pre=LIB)

# ------------------------------------------------------------ Key & Matte
KM = "Key & Matte"
am("chroma-key", "Chroma Key", KM, "Takes out a colour, such as a green or blue screen.",
   [N("hue", "Key hue", 0, 360, 120, "°"), N("range", "Range", 1, 90, 35, "°"), N("soft", "Softness", 0, 100, 35, "%"),
    N("spill", "Spill removal", 0, 100, 50, "%")],
   """
    let c = pic(uv);
    let h = vx_hsv(clamp(vx_enc(c.rgb), vec3<f32>(0.0), vec3<f32>(1.0)));
    var d = abs(h.x * 360.0 - params.hue);
    d = min(d, 360.0 - d);
    let m = (1.0 - smoothstep(params.range * (1.0 - params.soft / 100.0), params.range, d)) * smoothstep(0.1, 0.35, h.y);
    var rgb = c.rgb;
    let spill = (1.0 - m) * (1.0 - smoothstep(params.range, params.range * 2.0, d)) * params.spill / 100.0;
    rgb = mix(rgb, vec3<f32>(vx_luma(rgb)), spill);
    return vec4<f32>(rgb, c.a * (1.0 - m));""", pre=LIB, card={"hue": 30, "range": 40})

am("luma-key", "Luma Key", KM, "Takes out the darkest or the brightest parts.",
   [N("level", "Level", 0, 100, 50, "%"), N("soft", "Softness", 0, 50, 8, "%"), E("keep", "Keep", ["Brights", "Darks"])],
   """
    let c = pic(uv);
    let l = vx_luma(vx_enc(c.rgb));
    let k = params.soft / 100.0 + 0.001;
    var a = smoothstep(params.level / 100.0 - k, params.level / 100.0 + k, l);
    if (params.keep > 0.5) { a = 1.0 - a; }
    return vec4<f32>(c.rgb, c.a * a);""", pre=LIB)

am("matte-choker", "Matte Choker", KM, "Shrinks or grows the layer's edge.",
   [N("choke", "Choke", -10, 10, 2, "%"), N("soft", "Edge softness", 0, 100, 30, "%")],
   """
    let c = vx_straight(vx_in(uv));
    let b = blur_at(uv, rad2(abs(params.choke) + 0.2), true).a;
    let k = params.soft / 200.0 + 0.02;
    let t = select(0.5 - 0.35 * (1.0 - exp(-params.choke * 0.4)), 0.5, params.choke == 0.0);
    var cut = 0.5;
    if (params.choke > 0.0) { cut = 0.85; } else if (params.choke < 0.0) { cut = 0.15; }
    return vec4<f32>(c.rgb, smoothstep(cut - k, cut + k, b));""", pre=LIB, card={"choke": 3})
