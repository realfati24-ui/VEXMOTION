# SPDX-License-Identifier: AGPL-3.0-or-later
# SPDX-FileCopyrightText: 2026 Jareer Abdullah
"""Distort, warp and transform."""
from alight_core import am, N, E, LIB

PC = [N("cx", "Centre X", 0, 100, 50, "%", animate=False), N("cy", "Centre Y", 0, 100, 50, "%", animate=False)]
DI = "Distort"
TR = "Transform"
D = "    let asp = vx_aspect();\n    let c = vec2<f32>(params.cx, params.cy) / 100.0;\n    let p = (uv - c) * vec2<f32>(asp, 1.0);\n    let r = length(p);\n"
BACK = "/ vec2<f32>(asp, 1.0)"

am("bend", "Bend", DI, "Bows the layer into an arc.",
   [N("amount", "Amount", -100, 100, 40, "%"), N("angle", "Direction", -180, 180, 0, "°")],
   """
    let a = params.angle * DEG;
    let q = vx_rot(uv - vec2<f32>(0.5), -a);
    let b = vec2<f32>(q.x, q.y + q.x * q.x * params.amount / 50.0);
    return vx_straight(vx_in(vx_rot(b, a) + vec2<f32>(0.5)));""", pre=LIB)

am("pinch-bulge", "Pinch/Bulge", DI, "Pushes a round patch of the picture in or out.",
   [N("amount", "Pinch  to  Bulge", -100, 100, 60, "%"), N("size", "Size", 5, 100, 45, "%")] + PC,
   D + """
    let rad = params.size / 100.0;
    if (r >= rad || r < 0.00001) { return pic(uv); }
    let k = pow(r / rad, exp(-params.amount / 100.0 * 1.1));
    return pic(c + normalize(p) * rad * k """ + BACK + ");", pre=LIB)

am("inner-pinch-bulge", "Inner Pinch/Bulge", DI, "A pinch or bulge that fades out smoothly toward its edge.",
   [N("amount", "Pinch  to  Bulge", -100, 100, 70, "%"), N("size", "Size", 5, 100, 45, "%")] + PC,
   D + """
    let rad = params.size / 100.0;
    let t = clamp(r / rad, 0.0, 1.0);
    let fall = 1.0 - smoothstep(0.0, 1.0, t);
    let s = 1.0 - params.amount / 100.0 * 0.6 * fall;
    return pic(c + p * s """ + BACK + ");", pre=LIB)

am("spherize", "Spherize", DI, "Wraps a round patch of the picture over a ball.",
   [N("amount", "Amount", -100, 100, 80, "%"), N("size", "Size", 5, 100, 48, "%")] + PC,
   D + """
    let rad = params.size / 100.0;
    if (r >= rad || r < 0.00001) { return pic(uv); }
    let t = r / rad;
    let ball = asin(clamp(t, 0.0, 1.0)) / 1.5707963;
    let k = mix(t, ball, params.amount / 100.0);
    return pic(c + normalize(p) * rad * k """ + BACK + ");", pre=LIB)

am("squeeze", "Squeeze", DI, "Pinches the picture in at the sides, like an hourglass.",
   [N("amount", "Amount", -100, 100, 50, "%"), E("axis", "Axis", ["Horizontal", "Vertical"])],
   """
    var q = uv - vec2<f32>(0.5);
    if (params.axis < 0.5) {
        q.x = q.x / max(1.0 + params.amount / 100.0 * (1.0 - 2.0 * abs(q.y)), 0.1);
    } else {
        q.y = q.y / max(1.0 + params.amount / 100.0 * (1.0 - 2.0 * abs(q.x)), 0.1);
    }
    return vx_straight(vx_in(q + vec2<f32>(0.5)));""", pre=LIB)

am("swirl", "Swirl", DI, "Twists the picture into a whirlpool.",
   [N("angle", "Twist", -720, 720, 200, "°"), N("size", "Size", 5, 100, 45, "%")] + PC,
   D + """
    let fall = clamp(1.0 - r / (params.size / 100.0), 0.0, 1.0);
    let q = vx_rot(p, params.angle * DEG * fall * fall);
    return pic(c + q """ + BACK + ");", pre=LIB)

am("wave-warp", "Wave Warp", DI, "Sends waves rippling across the picture.",
   [N("amount", "Height", 0, 15, 3, "%"), N("length", "Wavelength", 1, 60, 14, step=0.5), N("speed", "Speed", 0, 5, 1),
    E("dir", "Waves run", ["Across", "Down"])],
   """
    let t = frame.clip_time * params.speed * 3.0;
    var o = vec2<f32>(0.0);
    if (params.dir < 0.5) { o.y = sin(uv.x * params.length + t) * params.amount / 100.0; }
    else { o.x = sin(uv.y * params.length + t) * params.amount / 100.0; }
    return pic(uv + o);""", pre=LIB, moment=0.5, card={"amount": 5})

am("circular-ripple", "Circular Ripple", DI, "Rings spread out from a point like a drop on water.",
   [N("amount", "Height", 0, 10, 2, "%"), N("length", "Rings", 2, 60, 26, step=1), N("speed", "Speed", 0, 5, 1)] + PC,
   D + """
    let w = sin(r * params.length - frame.clip_time * params.speed * 6.0);
    let d = select(vec2<f32>(0.0), normalize(p), r > 0.00001);
    return pic(uv + d * w * params.amount / 100.0 * exp(-r * 1.2) """ + BACK + ");", pre=LIB, moment=0.6, card={"amount": 4})

am("turbulent-displace", "Turbulent Displace", DI, "Wobbles the picture like heat over a road.",
   [N("amount", "Amount", 0, 20, 4, "%"), N("size", "Size", 0.5, 20, 4), N("speed", "Evolution", 0, 4, 0.6)],
   """
    let t = frame.clip_time * params.speed;
    let n = vec2<f32>(fbm(uv * params.size + vec2<f32>(t, 0.0)), fbm(uv * params.size + vec2<f32>(5.2, t))) - vec2<f32>(0.5);
    return pic(uv + n * params.amount / 50.0);""", pre=LIB, moment=0.5, card={"amount": 8})

am("random-displacement", "Random Displacement", DI, "Blocks of the picture jump to random places.",
   [N("amount", "Amount", 0, 30, 6, "%"), N("size", "Block size", 2, 60, 16, "%"), N("speed", "Speed", 0, 20, 6)],
   """
    let cell = floor(uv * 100.0 / max(params.size, 1.0));
    let t = floor(frame.clip_time * params.speed);
    let o = (hash2(cell + vec2<f32>(t, t * 0.7)) - vec2<f32>(0.5)) * 2.0 * params.amount / 100.0;
    return pic(uv + o);""", pre=LIB, moment=0.4, card={"amount": 10})

am("displacement-map", "Displacement Map", DI, "The picture's own light and dark push it around.",
   [N("amount", "Amount", -30, 30, 6, "%"), N("detail", "Detail", 0.1, 3, 1)],
   """
    let px = vec2<f32>(0.004 * params.detail / vx_aspect(), 0.004 * params.detail);
    let gx = vx_luma(pic(uv + vec2<f32>(px.x, 0.0)).rgb) - vx_luma(pic(uv - vec2<f32>(px.x, 0.0)).rgb);
    let gy = vx_luma(pic(uv + vec2<f32>(0.0, px.y)).rgb) - vx_luma(pic(uv - vec2<f32>(0.0, px.y)).rgb);
    return pic(uv + vec2<f32>(gx, gy) * params.amount / 20.0);""", pre=LIB, card={"amount": 4})

am("polar-coordinates", "Polar Coordinates", DI, "Bends the picture round a point, or unrolls a circle flat.",
   [E("mode", "Mode", ["Rectangle to polar", "Polar to rectangle"]), N("amount", "Amount", 0, 100, 100, "%")] + PC,
   D + """
    var src = uv;
    if (params.mode < 0.5) {
        let a = atan2(p.y, p.x) / 6.2831853 + 0.5;
        src = vec2<f32>(a, clamp(r * 1.6, 0.0, 1.0));
    } else {
        let a = (uv.x - 0.5) * 6.2831853;
        src = c + vec2<f32>(cos(a), sin(a)) * uv.y * 0.6 """ + BACK + """;
    }
    return pic(mix(uv, src, params.amount / 100.0));""", pre=LIB)

am("fractal-warp", "Fractal Warp", DI, "Folds the picture over and over into a fractal pattern.",
   [N("depth", "Folds", 1, 6, 3, step=1), N("scale", "Scale", 0.5, 3, 1.4), N("rot", "Twist", -90, 90, 25, "°")],
   """
    var p = (uv - vec2<f32>(0.5)) * 2.0;
    for (var i = 0; i < 6; i++) {
        if (f32(i) < params.depth) {
            p = abs(p) * params.scale - vec2<f32>(0.35, 0.25);
            p = vx_rot(p, params.rot * DEG);
        }
    }
    return pic(fract(p * 0.5 + vec2<f32>(0.5)));""", pre=LIB)

am("tunnel", "Tunnel", DI, "The picture repeats down an endless tunnel.",
   [N("depth", "Depth", 0.2, 4, 1), N("speed", "Speed", -3, 3, 0.5), N("twist", "Twist", -2, 2, 0.3)] + PC,
   D + """
    let a = atan2(p.y, p.x) / 6.2831853 + 0.5 + params.twist * 0.2;
    let z = log(max(r, 0.0001)) * params.depth - frame.clip_time * params.speed * 0.3;
    return pic(vec2<f32>(fract(a), fract(z)));""", pre=LIB, moment=0.5)

am("kaleidoscope", "Kaleidoscope", DI, "Folds the picture into mirrored wedges.",
   [N("segments", "Segments", 2, 16, 6, step=1), N("rotation", "Rotation", -180, 180, 0, "°"), N("spin", "Spin", 0, 4, 0.2),
    N("zoom", "Zoom", 50, 400, 170, "%")],
   """
    let asp = vx_aspect();
    let p = (uv - vec2<f32>(0.5)) * vec2<f32>(asp, 1.0);
    let seg = 6.2831853 / max(params.segments, 1.0);
    var a = atan2(p.y, p.x) + params.rotation * DEG + frame.clip_time * params.spin;
    a = abs(vx_mod(a, seg) - seg * 0.5);
    let q = vec2<f32>(cos(a), sin(a)) * length(p) * 100.0 / params.zoom;
    return pic(q / vec2<f32>(asp, 1.0) + vec2<f32>(0.5));""", pre=LIB)

am("mirror", "Mirror", DI, "Reflects one half of the picture onto the other.",
   [E("side", "Copy", ["Left to right", "Right to left", "Top to bottom", "Bottom to top", "Four ways"]), N("pos", "Position", 10, 90, 50, "%")],
   """
    let m = params.pos / 100.0;
    var q = uv;
    let s = params.side;
    if (s < 0.5) { q.x = select(uv.x, 2.0 * m - uv.x, uv.x > m); }
    else if (s < 1.5) { q.x = select(uv.x, 2.0 * m - uv.x, uv.x < m); }
    else if (s < 2.5) { q.y = select(uv.y, 2.0 * m - uv.y, uv.y > m); }
    else if (s < 3.5) { q.y = select(uv.y, 2.0 * m - uv.y, uv.y < m); }
    else { q = vec2<f32>(m - abs(uv.x - m), m - abs(uv.y - m)); }
    return pic(q);""", pre=LIB)

am("stretch-axis", "Stretch Axis", DI, "Stretches the picture along one direction.",
   [N("amount", "Stretch", 20, 400, 160, "%"), E("axis", "Axis", ["Horizontal", "Vertical"]), N("pos", "Pivot", 0, 100, 50, "%")],
   """
    var q = uv;
    let k = params.amount / 100.0;
    if (params.axis < 0.5) { q.x = params.pos / 100.0 + (uv.x - params.pos / 100.0) / k; }
    else { q.y = params.pos / 100.0 + (uv.y - params.pos / 100.0) / k; }
    return vx_straight(vx_in(q));""", pre=LIB)

am("stretch-segment", "Stretch Segment", DI, "Stretches a band of the picture and leaves the rest.",
   [N("band_start", "Band start", 0, 100, 35, "%"), N("band_end", "Band end", 0, 100, 55, "%"), N("amount", "Stretch", 100, 600, 300, "%"),
    E("axis", "Axis", ["Horizontal", "Vertical"])],
   """
    let a = min(params.band_start, params.band_end) / 100.0;
    let b = max(params.band_start, params.band_end) / 100.0 + 0.001;
    let k = params.amount / 100.0;
    var v = select(uv.x, uv.y, params.axis > 0.5);
    let grown = (b - a) * k;
    let total = 1.0 + (grown - (b - a));
    let w = v * total;
    var s = w;
    if (w > a + grown) { s = w - (grown - (b - a)); }
    else if (w > a) { s = a + (w - a) / k; }
    var q = uv;
    if (params.axis < 0.5) { q.x = s; } else { q.y = s; }
    return pic(q);""", pre=LIB, card={"amount": 400})

am("cylinder", "Cylinder", DI, "Wraps the picture around an upright cylinder, which can turn.",
   [N("width", "Width", 20, 100, 70, "%"), N("turn", "Turn", -360, 360, 0, "°"), N("speed", "Spin", -2, 2, 0.2)],
   """
    let w = params.width / 100.0;
    let x = (uv.x - 0.5) / (w * 0.5);
    if (abs(x) >= 1.0) { return vec4<f32>(0.0); }
    let u = fract(0.5 + asin(x) / 3.14159265 * 2.0 * 0.5 + params.turn / 360.0 + frame.clip_time * params.speed * 0.1);
    let shade = 0.45 + 0.55 * sqrt(1.0 - x * x);
    let s = pic(vec2<f32>(u, uv.y));
    return vec4<f32>(s.rgb * shade, s.a);""", pre=LIB, moment=0.4)

am("ellipsoid", "Ellipsoid", DI, "Wraps the picture around a ball, which can turn.",
   [N("size", "Size", 10, 100, 45, "%"), N("turn", "Turn", -360, 360, 0, "°"), N("speed", "Spin", -2, 2, 0.2)] + PC,
   D + """
    let q = p / (params.size / 100.0);
    let d2 = dot(q, q);
    if (d2 >= 1.0) { return vec4<f32>(0.0); }
    let z = sqrt(1.0 - d2);
    let lon = atan2(q.x, z) / 3.14159265 + 0.5 + params.turn / 360.0 + frame.clip_time * params.speed * 0.1;
    let lat = asin(clamp(q.y, -1.0, 1.0)) / 3.14159265 + 0.5;
    let s = pic(vec2<f32>(fract(lon), lat));
    let lit = 0.35 + 0.65 * z;
    return vec4<f32>(s.rgb * lit, s.a);""", pre=LIB, moment=0.4)

am("magnify-background", "Magnify Background", DI, "A round magnifying lens over the picture.",
   [N("zoom", "Magnify", 100, 500, 200, "%"), N("size", "Size", 5, 60, 22, "%"), N("px", "Position X", 0, 100, 50, "%"), N("py", "Position Y", 0, 100, 40, "%")],
   """
    let asp = vx_aspect();
    let c = vec2<f32>(params.px, params.py) / 100.0;
    let p = (uv - c) * vec2<f32>(asp, 1.0);
    let r = length(p);
    let rad = params.size / 100.0;
    if (r >= rad) { return pic(uv); }
    let s = pic(c + (uv - c) * 100.0 / params.zoom);
    let rim = smoothstep(rad - 0.01, rad, r);
    return vec4<f32>(mix(s.rgb, vec3<f32>(1.0), rim * 0.8), s.a);""", pre=LIB)

am("roughen-edges", "Roughen Edges", DI, "Makes the layer's edge ragged and torn.",
   [N("amount", "Amount", 0, 100, 50, "%"), N("scale", "Scale", 1, 60, 14), N("radius", "Edge width", 0, 15, 4, "%")],
   """
    let c = vx_straight(vx_in(uv));
    let b = blur_at(uv, rad2(params.radius), true).a;
    let n = fbm(uv * params.scale) - 0.5;
    return vec4<f32>(c.rgb, smoothstep(0.35, 0.65, b + n * params.amount / 60.0));""", pre=LIB, card={"amount": 100, "radius": 8})

am("fractal-ridges", "Fractal Ridges", DI, "Rippled ridges of light run over the picture.",
   [N("amount", "Amount", 0, 100, 50, "%"), N("scale", "Scale", 0.5, 12, 3), N("speed", "Evolution", 0, 3, 0.3), N("hue", "Colour", 0, 360, 200, "°")],
   """
    let c = pic(uv);
    let n = fbm(uv * params.scale + vec2<f32>(frame.clip_time * params.speed, 0.0));
    let ridge = pow(1.0 - abs(2.0 * n - 1.0), 6.0);
    return vec4<f32>(c.rgb + tint(params.hue, 60.0, 100.0) * ridge * params.amount / 100.0, c.a);""", pre=LIB, moment=0.5)

am("smooth-bevel", "Smooth Bevel", DI, "A rounded, lit edge, as if the layer were a pillow.",
   [N("size", "Size", 0, 20, 5, "%"), N("strength", "Strength", 0, 200, 100, "%"), N("angle", "Light angle", -180, 180, -45, "°")],
   """
    let c = vx_straight(vx_in(uv));
    let px = rad2(params.size * 0.3);
    let hx = blur_at(uv + vec2<f32>(px.x, 0.0), rad2(params.size), true).a - blur_at(uv - vec2<f32>(px.x, 0.0), rad2(params.size), true).a;
    let hy = blur_at(uv + vec2<f32>(0.0, px.y), rad2(params.size), true).a - blur_at(uv - vec2<f32>(0.0, px.y), rad2(params.size), true).a;
    let a = params.angle * DEG;
    let l = dot(vec2<f32>(hx, hy), vec2<f32>(cos(a), sin(a))) * params.strength / 20.0;
    return vec4<f32>(max(c.rgb * (1.0 + clamp(l, -0.35, 0.6)), vec3<f32>(0.0)) + vec3<f32>(max(l, 0.0) * 0.3), c.a);""", pre=LIB, card={"size": 8, "strength": 70})

am("bump-map", "Bump Map", DI, "Lights the picture as if its brightness were a relief.",
   [N("strength", "Strength", 0, 300, 120, "%"), N("angle", "Light angle", -180, 180, -45, "°"), N("detail", "Detail", 0.2, 4, 1)],
   """
    let c = pic(uv);
    let px = vec2<f32>(0.003 * params.detail / vx_aspect(), 0.003 * params.detail);
    let gx = vx_luma(pic(uv + vec2<f32>(px.x, 0.0)).rgb) - vx_luma(pic(uv - vec2<f32>(px.x, 0.0)).rgb);
    let gy = vx_luma(pic(uv + vec2<f32>(0.0, px.y)).rgb) - vx_luma(pic(uv - vec2<f32>(0.0, px.y)).rgb);
    let a = params.angle * DEG;
    let l = dot(vec2<f32>(gx, gy), vec2<f32>(cos(a), sin(a))) * params.strength / 4.0;
    return vec4<f32>(max(c.rgb * (1.0 + l), vec3<f32>(0.0)), c.a);""", pre=LIB, card={"strength": 90})

am("glass", "Glass", DI, "The picture seen through rippled, rough glass.",
   [N("amount", "Refraction", 0, 20, 2, "%"), N("scale", "Ripple size", 0.5, 20, 5), N("shine", "Shine", 0, 100, 40, "%")],
   """
    let e = 0.01;
    let h = fbm(uv * params.scale);
    let hx = fbm((uv + vec2<f32>(e, 0.0)) * params.scale) - h;
    let hy = fbm((uv + vec2<f32>(0.0, e)) * params.scale) - h;
    let n = vec2<f32>(hx, hy) / e;
    let s = pic(uv + n * params.amount / 4000.0);
    let spec = pow(clamp(dot(normalize(vec3<f32>(-n * 0.2, 1.0)), normalize(vec3<f32>(0.4, -0.5, 0.75))), 0.0, 1.0), 24.0);
    return vec4<f32>(s.rgb + vec3<f32>(spec * params.shine / 100.0), s.a);""", pre=LIB, card={"amount": 3, "shine": 60})

am("360-reorient-sphere", "360º Reorient Sphere", DI, "Turns a 360-degree picture to face a different way.",
   [N("yaw", "Turn", -180, 180, 60, "°"), N("pitch", "Tilt", -90, 90, 0, "°"), N("roll", "Roll", -180, 180, 0, "°")],
   """
    let lon = (uv.x - 0.5) * 6.2831853;
    let lat = (0.5 - uv.y) * 3.14159265;
    var d = vec3<f32>(cos(lat) * sin(lon), sin(lat), cos(lat) * cos(lon));
    let ry = params.yaw * DEG;
    let rp = params.pitch * DEG;
    let rr = params.roll * DEG;
    d = vec3<f32>(d.x * cos(rr) - d.y * sin(rr), d.x * sin(rr) + d.y * cos(rr), d.z);
    d = vec3<f32>(d.x, d.y * cos(rp) - d.z * sin(rp), d.y * sin(rp) + d.z * cos(rp));
    d = vec3<f32>(d.x * cos(ry) + d.z * sin(ry), d.y, -d.x * sin(ry) + d.z * cos(ry));
    let lo = atan2(d.x, d.z);
    let la = asin(clamp(d.y, -1.0, 1.0));
    return pic(vec2<f32>(fract(lo / 6.2831853 + 0.5), 0.5 - la / 3.14159265));""", pre=LIB)

am("360-viewer", "360º Viewer", DI, "Looks into a 360-degree picture like a window.",
   [N("yaw", "Look left/right", -180, 180, 30, "°"), N("pitch", "Look up/down", -85, 85, 0, "°"), N("fov", "Field of view", 20, 150, 90, "°")],
   """
    let asp = vx_aspect();
    let t = tan(params.fov * DEG * 0.5);
    var d = normalize(vec3<f32>((uv.x - 0.5) * 2.0 * t * asp * 0.5, (0.5 - uv.y) * 2.0 * t * 0.5, 1.0));
    let rp = params.pitch * DEG;
    let ry = params.yaw * DEG;
    d = vec3<f32>(d.x, d.y * cos(rp) - d.z * sin(rp), d.y * sin(rp) + d.z * cos(rp));
    d = vec3<f32>(d.x * cos(ry) + d.z * sin(ry), d.y, -d.x * sin(ry) + d.z * cos(ry));
    return pic(vec2<f32>(fract(atan2(d.x, d.z) / 6.2831853 + 0.5), 0.5 - asin(clamp(d.y, -1.0, 1.0)) / 3.14159265));""", pre=LIB)

# ---------------------------------------------------------------- Transform
am("offset", "Offset", TR, "Slides the picture sideways or up and down, wrapping or not.",
   [N("x", "Across", -100, 100, 25, "%"), N("y", "Down", -100, 100, 0, "%"), E("edge", "Beyond the edge", ["Transparent", "Wrap around"])],
   """
    let q = uv - vec2<f32>(params.x, params.y) / 100.0;
    if (params.edge > 0.5) { return pic(fract(q)); }
    return vx_straight(vx_in(q));""", pre=LIB)

am("flip-layer", "Flip Layer", TR, "Flips the layer over.",
   [E("axis", "Flip", ["Left to right", "Top to bottom", "Both"])],
   """
    var q = uv;
    if (params.axis < 0.5 || params.axis > 1.5) { q.x = 1.0 - uv.x; }
    if (params.axis > 0.5) { q.y = 1.0 - uv.y; }
    return pic(q);""", pre=LIB)

am("spin", "Spin", TR, "The layer turns round, steadily.",
   [N("angle", "Angle", -360, 360, 0, "°"), N("speed", "Turns per sec", -2, 2, 0.5), N("zoom", "Zoom to fit", 50, 200, 100, "%", animate=False)] + PC,
   D + """
    let q = vx_rot(p, -(params.angle * DEG + frame.clip_time * params.speed * 6.2831853)) * 100.0 / params.zoom;
    return vx_straight(vx_in(c + q """ + BACK + "));", pre=LIB, moment=0.3)

am("swing", "Swing", TR, "The layer swings back and forth from a pivot.",
   [N("angle", "Swing", 0, 90, 20, "°"), N("rate", "Swings per sec", 0.1, 5, 0.8), N("px", "Pivot X", 0, 100, 50, "%", animate=False), N("py", "Pivot Y", -50, 100, 0, "%", animate=False)],
   """
    let asp = vx_aspect();
    let c = vec2<f32>(params.px, params.py) / 100.0;
    let q = vx_rot((uv - c) * vec2<f32>(asp, 1.0), -sin(6.2831853 * frame.clip_time * params.rate) * params.angle * DEG);
    return vx_straight(vx_in(c + q / vec2<f32>(asp, 1.0)));""", pre=LIB, moment=0.3)

am("oscillate", "Oscillate", TR, "The layer slides back and forth.",
   [N("x", "Across", 0, 50, 8, "%"), N("y", "Down", 0, 50, 0, "%"), N("rate", "Cycles per sec", 0.1, 8, 1)],
   """
    let s = sin(6.2831853 * frame.clip_time * params.rate);
    return vx_straight(vx_in(uv - vec2<f32>(params.x, params.y) / 100.0 * s));""", pre=LIB, moment=0.2)

am("random-jitter", "Random Jitter", TR, "The layer jumps about in tiny random steps.",
   [N("amount", "Amount", 0, 15, 2, "%"), N("rate", "Steps per sec", 1, 60, 14), N("roll", "Roll", 0, 15, 1.5, "°")],
   """
    let t = floor(frame.clip_time * params.rate);
    let o = (hash2(vec2<f32>(t, 1.0)) - vec2<f32>(0.5)) * 2.0 * params.amount / 100.0;
    let a = (vx_hash(vec2<f32>(t, 5.0)) - 0.5) * 2.0 * params.roll * DEG;
    let asp = vx_aspect();
    let q = vx_rot((uv - vec2<f32>(0.5) - o) * vec2<f32>(asp, 1.0), -a) / vec2<f32>(asp, 1.0) + vec2<f32>(0.5);
    return vx_straight(vx_in(q));""", pre=LIB, moment=0.5, card={"amount": 5})

am("auto-shake", "Auto-Shake", TR, "A smooth, handheld-style shake with no keyframes.",
   [N("amount", "Amount", 0, 15, 3, "%"), N("speed", "Speed", 0.1, 12, 3), N("roll", "Roll", 0, 15, 1.5, "°"), N("zoom", "Zoom to fit", 100, 130, 106, "%", animate=False)],
   """
    let t = frame.clip_time * params.speed;
    let o = vec2<f32>(vx_noise(vec2<f32>(t, 1.0)), vx_noise(vec2<f32>(t, 9.0))) - vec2<f32>(0.5);
    let a = (vx_noise(vec2<f32>(t, 17.0)) - 0.5) * 2.0 * params.roll * DEG;
    let asp = vx_aspect();
    let q = vx_rot((uv - vec2<f32>(0.5) - o * params.amount / 25.0) * vec2<f32>(asp, 1.0), -a) * 100.0 / params.zoom;
    return vx_straight(vx_in(q / vec2<f32>(asp, 1.0) + vec2<f32>(0.5)));""", pre=LIB, moment=0.6, card={"amount": 8})

am("rgb-split", "RGB Split", TR, "The red, green and blue copies drift apart.",
   [N("amount", "Distance", 0, 15, 2.5, "%"), N("angle", "Angle", -180, 180, 0, "°")],
   """
    let a = params.angle * DEG;
    let d = vec2<f32>(cos(a) / vx_aspect(), sin(a)) * params.amount / 100.0;
    let r = pic(uv + d);
    let g = pic(uv);
    let b = pic(uv - d);
    return vec4<f32>(r.r, g.g, b.b, max(g.a, max(r.a, b.a)));""", pre=LIB, card={"amount": 4})

am("wipe", "Wipe", TR, "Reveals the layer with a moving edge.",
   [N("progress", "Progress", 0, 100, 50, "%"), N("angle", "Angle", -180, 180, 0, "°"), N("soft", "Softness", 0, 50, 5, "%")],
   """
    let c = vx_straight(vx_in(uv));
    let a = params.angle * DEG;
    let p = dot(uv - vec2<f32>(0.5), vec2<f32>(cos(a), sin(a))) + 0.5;
    let k = params.soft / 100.0 + 0.001;
    let edge = params.progress / 100.0 * (1.0 + 2.0 * k) - k;
    return vec4<f32>(c.rgb, c.a * (1.0 - smoothstep(edge - k, edge + k, p)));""", pre=LIB)

am("radial-wipe", "Radial Wipe", TR, "Reveals the layer with a sweeping hand, like a clock.",
   [N("progress", "Progress", 0, 100, 60, "%"), N("start", "Start angle", -180, 180, 0, "°"), N("soft", "Softness", 0, 30, 3, "%")] + PC,
   D + """
    let c0 = vx_straight(vx_in(uv));
    let a = vx_mod(atan2(p.x, -p.y) - params.start * DEG, 6.2831853) / 6.2831853;
    let k = params.soft / 100.0 * 0.3 + 0.001;
    let edge = params.progress / 100.0 * (1.0 + 2.0 * k) - k;
    return vec4<f32>(c0.rgb, c0.a * (1.0 - smoothstep(edge - k, edge + k, a)));""", pre=LIB)
