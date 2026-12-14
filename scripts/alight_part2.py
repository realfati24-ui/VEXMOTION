# SPDX-License-Identifier: AGPL-3.0-or-later
# SPDX-FileCopyrightText: 2026 Jareer Abdullah
"""Glow and light."""
from alight_core import am, N, E, LIB

PC = [N("cx", "Centre X", 0, 100, 50, "%", animate=False), N("cy", "Centre Y", 0, 100, 50, "%", animate=False)]
GL = "Glow & Light"

LIB2 = LIB + """
// The bright parts of the picture, blurred: what a glow is made of.
fn glow_sample(uv: vec2<f32>, r: vec2<f32>, th: f32) -> vec3<f32> {
    var acc = vec3<f32>(0.0);
    var wsum = 0.0;
    for (var i = 0; i < 32; i++) {
        let t = (f32(i) + 0.5) / 32.0;
        let a = f32(i) * 2.3999632;
        let s = pic(uv + vec2<f32>(cos(a), sin(a)) * sqrt(t) * r);
        let m = smoothstep(th, th + 0.25, vx_luma(vx_enc(s.rgb)));
        let w = exp(-t * 1.5);
        acc += s.rgb * m * w * s.a;
        wsum += w;
    }
    return acc / wsum;
}
"""

am("glow", "Glow", GL, "The bright parts of the picture bloom outward.",
   [N("radius", "Radius", 0, 30, 6, "%"), N("power", "Intensity", 0, 300, 120, "%"), N("threshold", "Threshold", 0, 100, 50, "%")],
   """
    let c = pic(uv);
    let g = glow_sample(uv, rad2(params.radius), params.threshold / 100.0);
    return vec4<f32>(c.rgb + g * params.power / 100.0 * 0.9, max(c.a, vx_luma(g) * 0.5));""", pre=LIB2, card={"power": 120, "radius": 9, "threshold": 60})

am("soft-glow", "Soft Glow", GL, "A dreamy haze: the whole picture blurred over itself.",
   [N("radius", "Radius", 0, 30, 5, "%"), N("amount", "Amount", 0, 100, 60, "%")],
   """
    let c = pic(uv);
    let b = vx_straight(blur_at(uv, rad2(params.radius), false));
    let screen = vec3<f32>(1.0) - (vec3<f32>(1.0) - min(c.rgb, vec3<f32>(1.0))) * (vec3<f32>(1.0) - min(b.rgb, vec3<f32>(1.0)));
    return vec4<f32>(mix(c.rgb, screen, params.amount / 100.0), c.a);""", pre=LIB2, card={"radius": 8, "amount": 90})

am("light-glow", "Light Glow", GL, "A warm, coloured glow around the bright parts.",
   [N("radius", "Radius", 0, 30, 8, "%"), N("power", "Intensity", 0, 300, 120, "%"), N("hue", "Colour", 0, 360, 35, "°"),
    N("threshold", "Threshold", 0, 100, 45, "%")],
   """
    let c = pic(uv);
    let g = glow_sample(uv, rad2(params.radius), params.threshold / 100.0);
    let col = tint(params.hue, 70.0, 100.0);
    return vec4<f32>(c.rgb + vx_luma(g) * col * params.power / 100.0 * 1.2 + g * 0.3, c.a);""", pre=LIB2, card={"power": 50, "threshold": 60})

am("dark-glow", "Dark Glow", GL, "A dark halo around the bright parts, for weight and depth.",
   [N("radius", "Radius", 0, 30, 8, "%"), N("power", "Intensity", 0, 100, 60, "%"), N("threshold", "Threshold", 0, 100, 50, "%")],
   """
    let c = pic(uv);
    let g = glow_sample(uv, rad2(params.radius), params.threshold / 100.0);
    return vec4<f32>(c.rgb * (1.0 - clamp(vx_luma(g) * 2.0 * params.power / 100.0, 0.0, 0.9)), c.a);""", pre=LIB2, card={"power": 100, "radius": 10})

am("inner-glow", "Inner Glow", GL, "A glow just inside the layer's edge.",
   [N("radius", "Size", 0, 20, 5, "%"), N("power", "Intensity", 0, 300, 120, "%"), N("hue", "Colour", 0, 360, 190, "°")],
   """
    let c = vx_straight(vx_in(uv));
    let b = blur_at(uv, rad2(params.radius), true).a;
    let edge = clamp(1.0 - b, 0.0, 1.0) * 2.0 * c.a;
    return vec4<f32>(c.rgb + tint(params.hue, 80.0, 100.0) * edge * params.power / 100.0, c.a);""", pre=LIB2, card={"radius": 10})

am("edge-glow", "Edge Glow", GL, "Outlines the picture's edges with a glow.",
   [N("radius", "Radius", 0, 10, 2, "%"), N("power", "Intensity", 0, 300, 150, "%"), N("hue", "Colour", 0, 360, 330, "°")],
   """
    let c = pic(uv);
    let px = rad2(params.radius * 0.5);
    let gx = vx_luma(pic(uv + vec2<f32>(px.x, 0.0)).rgb) - vx_luma(pic(uv - vec2<f32>(px.x, 0.0)).rgb);
    let gy = vx_luma(pic(uv + vec2<f32>(0.0, px.y)).rgb) - vx_luma(pic(uv - vec2<f32>(0.0, px.y)).rgb);
    let e = clamp(length(vec2<f32>(gx, gy)) * 6.0, 0.0, 1.0);
    return vec4<f32>(c.rgb * 0.7 + tint(params.hue, 80.0, 100.0) * e * params.power / 100.0 * 2.0, c.a);""", pre=LIB2)

am("glow-scan", "Glow Scan", GL, "A band of light sweeps across the picture.",
   [N("width", "Width", 1, 50, 12, "%"), N("power", "Intensity", 0, 300, 150, "%"), N("angle", "Angle", -180, 180, 20, "°"),
    N("speed", "Speed", 0, 4, 0.6)],
   """
    let c = pic(uv);
    let a = params.angle * DEG;
    let p = dot(uv - vec2<f32>(0.5), vec2<f32>(cos(a), sin(a))) + 0.5;
    let pos = vx_mod(frame.clip_time * params.speed, 1.6) - 0.3;
    let d = (p - pos) / (params.width / 100.0);
    let band = exp(-d * d);
    return vec4<f32>(c.rgb * (1.0 + band * params.power / 100.0 * 2.0) + vec3<f32>(band * 0.15), c.a);""", pre=LIB2, moment=0.7)

am("lens-flare", "Lens Flare", GL, "A bright sun with streaks and lens ghosts.",
   [N("power", "Intensity", 0, 200, 100, "%"), N("px", "Position X", 0, 100, 72, "%", animate=False),
    N("py", "Position Y", 0, 100, 28, "%", animate=False), N("hue", "Colour", 0, 360, 40, "°")],
   """
    let c = pic(uv);
    let asp = vx_aspect();
    let s = vec2<f32>(params.px, params.py) / 100.0;
    let d = (uv - s) * vec2<f32>(asp, 1.0);
    let r = length(d);
    let col = tint(params.hue, 40.0, 100.0);
    let core = exp(-r * 14.0);
    let streak = exp(-abs(d.y) * 40.0) * exp(-abs(d.x) * 1.8) * 0.6;
    let axis = (vec2<f32>(0.5) - s) * vec2<f32>(asp, 1.0);
    var ghosts = 0.0;
    for (var i = 1; i < 4; i++) {
        let g = s * vec2<f32>(asp, 1.0) + axis * f32(i) * 0.7;
        let gd = length(uv * vec2<f32>(asp, 1.0) - g) / (0.045 * f32(i));
        ghosts += exp(-gd * gd) * 0.25;
    }
    return vec4<f32>(c.rgb + (col * (core * 1.6 + streak) + vec3<f32>(0.5, 0.7, 1.0) * ghosts) * params.power / 100.0, c.a);""", pre=LIB2)

am("rays", "Rays", GL, "Shafts of light stream out from a point behind the bright parts.",
   [N("length", "Length", 0, 100, 50, "%"), N("power", "Intensity", 0, 300, 120, "%"), N("threshold", "Threshold", 0, 100, 55, "%")] + PC,
   """
    let c = pic(uv);
    let o = vec2<f32>(params.cx, params.cy) / 100.0;
    var acc = vec3<f32>(0.0);
    for (var i = 1; i <= 24; i++) {
        let s = pic(o + (uv - o) * (1.0 - f32(i) / 24.0 * params.length / 100.0));
        acc += s.rgb * smoothstep(params.threshold / 100.0, 1.0, vx_luma(vx_enc(s.rgb))) * (1.0 - f32(i) / 28.0);
    }
    return vec4<f32>(c.rgb + acc / 24.0 * params.power / 100.0 * 1.2, c.a);""", pre=LIB2, card={"length": 60, "power": 100})

am("radial-rays", "Radial Rays", GL, "A fan of rays from a point, turning slowly.",
   [N("count", "Rays", 3, 40, 14, step=1), N("power", "Intensity", 0, 100, 40, "%"), N("hue", "Colour", 0, 360, 45, "°"),
    N("speed", "Speed", 0, 3, 0.2)] + PC,
   """
    let c = pic(uv);
    let p = (uv - vec2<f32>(params.cx, params.cy) / 100.0) * vec2<f32>(vx_aspect(), 1.0);
    let a = atan2(p.y, p.x) + frame.clip_time * params.speed;
    let ray = pow(0.5 + 0.5 * cos(a * params.count), 3.0) * exp(-length(p) * 1.5);
    return vec4<f32>(c.rgb + tint(params.hue, 60.0, 100.0) * ray * params.power / 100.0, c.a);""", pre=LIB2, moment=0.5)

am("vignette", "Vignette", GL, "Darkens the corners to draw the eye to the middle.",
   [N("amount", "Amount", 0, 100, 60, "%"), N("size", "Size", 10, 100, 55, "%"), N("soft", "Softness", 1, 100, 60, "%"),
    N("round", "Roundness", 0, 100, 50, "%")],
   """
    let c = pic(uv);
    let p = (uv - vec2<f32>(0.5)) * vec2<f32>(mix(1.0, vx_aspect(), params.round / 100.0), 1.0);
    let d = length(p) * 1.4;
    let v = smoothstep(params.size / 100.0, params.size / 100.0 + params.soft / 100.0 + 0.01, d);
    return vec4<f32>(c.rgb * (1.0 - v * params.amount / 100.0), c.a);""", pre=LIB2)

am("long-shadow", "Long Shadow", GL, "A long, straight shadow cast from the layer's shape.",
   [N("length", "Length", 0, 100, 40, "%"), N("angle", "Angle", -180, 180, 45, "°"), N("opacity", "Opacity", 0, 100, 70, "%"),
    N("hue", "Colour", 0, 360, 240, "°")],
   """
    let c = vx_in(uv);
    let a = params.angle * DEG;
    let d = vec2<f32>(cos(a) / vx_aspect(), sin(a)) * params.length / 100.0;
    var m = 0.0;
    for (var i = 1; i <= 32; i++) {
        m = max(m, vx_in(uv - d * f32(i) / 32.0).a * (1.0 - f32(i) / 40.0));
    }
    let sh = vec4<f32>(tint(params.hue, 60.0, 12.0), 1.0) * m * params.opacity / 100.0;
    return vx_straight(c + sh * (1.0 - c.a));""", pre=LIB2, card={"length": 50})

am("radial-shadow", "Radial Shadow", GL, "A shadow thrown outward from a point.",
   [N("length", "Length", 0, 100, 35, "%"), N("opacity", "Opacity", 0, 100, 70, "%")] + PC,
   """
    let c = vx_in(uv);
    let o = vec2<f32>(params.cx, params.cy) / 100.0;
    var m = 0.0;
    for (var i = 1; i <= 32; i++) {
        m = max(m, vx_in(o + (uv - o) * (1.0 - f32(i) / 32.0 * params.length / 100.0)).a * (1.0 - f32(i) / 40.0));
    }
    return vx_straight(c + vec4<f32>(vec3<f32>(0.02), 1.0) * m * params.opacity / 100.0 * (1.0 - c.a));""", pre=LIB2, card={"length": 50})

am("linear-streaks", "Linear Streaks", GL, "The bright parts streak along a line.",
   [N("length", "Length", 0, 60, 20, "%"), N("angle", "Angle", -180, 180, 0, "°"), N("power", "Intensity", 0, 300, 120, "%"),
    N("threshold", "Threshold", 0, 100, 55, "%")],
   """
    let c = pic(uv);
    let a = params.angle * DEG;
    let d = vec2<f32>(cos(a) / vx_aspect(), sin(a)) * params.length / 100.0;
    var acc = vec3<f32>(0.0);
    for (var i = -12; i <= 12; i++) {
        let s = pic(uv + d * f32(i) / 12.0);
        acc += s.rgb * smoothstep(params.threshold / 100.0, 1.0, vx_luma(vx_enc(s.rgb))) * (1.0 - abs(f32(i)) / 14.0);
    }
    return vec4<f32>(c.rgb + acc / 12.0 * params.power / 100.0, c.a);""", pre=LIB2, card={"length": 40})

am("spin-streaks", "Spin Streaks", GL, "The bright parts streak in circles around a point.",
   [N("angle", "Angle", 0, 90, 25, "°"), N("power", "Intensity", 0, 300, 120, "%"), N("threshold", "Threshold", 0, 100, 55, "%")] + PC,
   """
    let c = pic(uv);
    let o = vec2<f32>(params.cx, params.cy) / 100.0;
    let asp = vx_aspect();
    var acc = vec3<f32>(0.0);
    for (var i = -12; i <= 12; i++) {
        let q = vx_rot((uv - o) * vec2<f32>(asp, 1.0), f32(i) / 12.0 * params.angle * DEG) / vec2<f32>(asp, 1.0);
        let s = pic(o + q);
        acc += s.rgb * smoothstep(params.threshold / 100.0, 1.0, vx_luma(vx_enc(s.rgb))) * (1.0 - abs(f32(i)) / 14.0);
    }
    return vec4<f32>(c.rgb + acc / 12.0 * params.power / 100.0, c.a);""", pre=LIB2, card={"angle": 40, "power": 60})

am("zoom-streaks", "Zoom Streaks", GL, "The bright parts streak toward a point.",
   [N("length", "Length", 0, 80, 30, "%"), N("power", "Intensity", 0, 300, 120, "%"), N("threshold", "Threshold", 0, 100, 55, "%")] + PC,
   """
    let c = pic(uv);
    let o = vec2<f32>(params.cx, params.cy) / 100.0;
    var acc = vec3<f32>(0.0);
    for (var i = 0; i < 24; i++) {
        let s = pic(o + (uv - o) * (1.0 - f32(i) / 23.0 * params.length / 100.0));
        acc += s.rgb * smoothstep(params.threshold / 100.0, 1.0, vx_luma(vx_enc(s.rgb))) * (1.0 - f32(i) / 28.0);
    }
    return vec4<f32>(c.rgb + acc / 24.0 * params.power / 100.0, c.a);""", pre=LIB2, card={"length": 50, "power": 60})

am("flicker", "Flicker", GL, "The picture's brightness flickers at random.",
   [N("amount", "Amount", 0, 100, 40, "%"), N("speed", "Speed", 0.5, 30, 12)],
   """
    let c = pic(uv);
    let t = floor(frame.clip_time * params.speed);
    return vec4<f32>(c.rgb * (1.0 - params.amount / 100.0 * vx_hash(vec2<f32>(t, 7.0))), c.a);""", pre=LIB2, card={"amount": 70}, moment=0.25)

am("blink", "Blink", GL, "The layer blinks on and off.",
   [N("rate", "Blinks per sec", 0.2, 12, 3), N("on", "Time on", 5, 95, 60, "%", animate=False)],
   """
    let c = vx_straight(vx_in(uv));
    let on = step(fract(frame.clip_time * params.rate), params.on / 100.0);
    return vec4<f32>(c.rgb, c.a * on);""", pre=LIB2, moment=0.1)

am("pulse-opacity", "Pulse Opacity", GL, "The layer's opacity swells and fades.",
   [N("depth", "Depth", 0, 100, 60, "%"), N("rate", "Pulses per sec", 0.1, 8, 1.5)],
   """
    let c = vx_straight(vx_in(uv));
    let k = 1.0 - params.depth / 100.0 * (0.5 - 0.5 * cos(6.2831853 * frame.clip_time * params.rate));
    return vec4<f32>(c.rgb, c.a * k);""", pre=LIB2, moment=0.3)

am("pulse-size", "Pulse Size", GL, "The layer swells and shrinks.",
   [N("depth", "Depth", 0, 50, 12, "%"), N("rate", "Pulses per sec", 0.1, 8, 1.5)],
   """
    let k = 1.0 + params.depth / 100.0 * sin(6.2831853 * frame.clip_time * params.rate);
    return vx_straight(vx_in((uv - vec2<f32>(0.5)) / k + vec2<f32>(0.5)));""", pre=LIB2, moment=0.17, card={"depth": 25})

am("fade-in-out", "Fade In/Out", GL, "Fades the layer in at its start and out at a time you pick.",
   [N("fade_in", "Fade in", 0, 5, 1, "s", animate=False), N("out_start", "Fade out from", 0, 60, 4, "s", animate=False),
    N("fade_out", "Fade out", 0, 5, 1, "s", animate=False)],
   """
    let c = vx_straight(vx_in(uv));
    let t = frame.clip_time;
    let a = smoothstep(0.0, max(params.fade_in, 0.001), t) * (1.0 - smoothstep(params.out_start, params.out_start + max(params.fade_out, 0.001), t));
    return vec4<f32>(c.rgb, c.a * a);""", pre=LIB2, moment=0.4, card={"fade_in": 1.2})
