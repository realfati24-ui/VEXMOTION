from lib import P, E

PACKS = []

PACKS.append(dict(
    id='concat.vx-radial-blur', name='Radial Blur', kind='effect', category='Blur', order=220, card=0.5,
    description='The picture is smeared round a point, as if it were spinning under a long exposure.',
    params=[P('amount', 'Amount', 0, 40, 10, 0.5, '°', True), P('cx', 'Centre across', 0, 100, 50, 1, '%', True),
            P('cy', 'Centre down', 0, 100, 50, 1, '%', True)],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let a = vx_aspect();
        let c = vec2<f32>(params.cx, params.cy) / 100.0;
        let p = (uv - c) * vec2<f32>(a, 1.0);
        var acc = vec4<f32>(0.0);
        for (var i = 0; i < 16; i++) {
            let f = f32(i) / 15.0 - 0.5;
            let th = f * params.amount * VX_DEG;
            let cs = cos(th);
            let sn = sin(th);
            let q = vec2<f32>(cs * p.x - sn * p.y, sn * p.x + cs * p.y);
            acc += vx_held(vec2<f32>(q.x / a, q.y) + c);
        }
        return vx_straight(acc / 16.0);
    }
    '''))

PACKS.append(dict(
    id='concat.vx-directional-blur', name='Directional Blur', kind='effect', category='Blur', order=221, card=0.5,
    description='The picture is smeared in one direction, the streak of a fast pan.',
    params=[P('length', 'Length', 0, 20, 4, 0.1, '%', True), P('angle', 'Angle', 0, 180, 0, 1, '°', True)],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let a = vx_aspect();
        let ang = params.angle * VX_DEG;
        let d = vec2<f32>(cos(ang) / a, sin(ang)) * params.length / 100.0;
        var acc = vec4<f32>(0.0);
        for (var i = 0; i < 16; i++) {
            let f = f32(i) / 15.0 - 0.5;
            acc += vx_held(uv + d * f);
        }
        return vx_straight(acc / 16.0);
    }
    '''))

PACKS.append(dict(
    id='concat.vx-shine-sweep', name='Shine Sweep', kind='effect', category='Light', order=222, card=0.5,
    description='A band of light glides across the picture again and again, like a glint on polished metal.',
    params=[P('speed', 'Sweeps a second', 0.1, 2, 0.5, 0.05, animate=True), P('width', 'Width', 5, 60, 18, 1, '%', True),
            P('strength', 'Strength', 0, 200, 80, 1, '%', True), P('angle', 'Angle', 0, 90, 25, 1, '°')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let a = vx_aspect();
        let ang = params.angle * VX_DEG;
        let dir = vec2<f32>(cos(ang), sin(ang));
        let p = (uv - vec2<f32>(0.5)) * vec2<f32>(a, 1.0);
        let span = abs(dir.x) * a + abs(dir.y);
        let u = dot(p, dir) / span + 0.5;
        let pos = mix(-0.3, 1.3, fract(frame.clip_time * params.speed));
        let w = max(params.width / 100.0 * 0.5, 0.001);
        let d = (u - pos) / w;
        let glow = exp(-d * d) * params.strength / 100.0;
        let c = sample(uv);
        return vec4<f32>(c.rgb + vec3<f32>(1.0, 0.96, 0.88) * glow * c.a, c.a);
    }
    '''))

PACKS.append(dict(
    id='concat.vx-bokeh-lights', name='Bokeh Lights', kind='effect', category='Light', order=223, card=0.5,
    description='Soft discs of warm and cool light drift up through the picture in three layers.',
    params=[P('density', 'Density', 3, 14, 4, 1), P('size', 'Size', 2, 30, 28, 1, animate=True),
            P('speed', 'Drift', 0, 2, 0.3, 0.05, 'x', True), P('brightness', 'Brightness', 0, 200, 80, 1, '%', True)],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let c = sample(uv);
        let a = vx_aspect();
        var glow = vec3<f32>(0.0);
        for (var l = 0; l < 3; l++) {
            let fl = f32(l);
            let cells = params.density * (1.0 + fl * 0.7);
            var q = vec2<f32>(uv.x * a, uv.y) * cells;
            q.y = q.y + frame.clip_time * params.speed * (1.0 + fl * 0.6) * 0.6;
            let id = floor(q);
            let f = fract(q);
            let h1 = hash(id, fl + 1.0);
            let h2 = hash(id, fl + 11.0);
            let h3 = hash(id, fl + 21.0);
            let on = step(0.45, hash(id, fl + 31.0));
            let ctr = vec2<f32>(0.25 + 0.5 * h1, 0.25 + 0.5 * h2);
            let rad = 0.25 * (0.45 + 0.55 * h3) * (params.size / 30.0);
            let d = length(f - ctr);
            let disc = smoothstep(rad, rad * 0.8, d);
            let ring = smoothstep(rad * 0.12, 0.0, abs(d - rad * 0.88));
            let twinkle = 0.65 + 0.35 * sin(frame.clip_time * 1.7 + h1 * VX_TAU);
            let tint = mix(vec3<f32>(1.0, 0.82, 0.55), vec3<f32>(0.6, 0.78, 1.0), h2);
            glow += tint * (disc * 0.5 + ring) * twinkle * (0.5 + 0.5 * h3) * on;
        }
        return vec4<f32>(c.rgb + glow * params.brightness / 100.0 * 0.6 * c.a, c.a);
    }
    '''))

PACKS.append(dict(
    id='concat.vx-snowfall', name='Snowfall', kind='effect', category='Scenery', order=224, card=0.8,
    description='Snow drifts down over the picture in three layers, near flakes large and far ones small.',
    params=[P('amount', 'Amount', 4, 20, 8, 1), P('size', 'Flake size', 2, 10, 5, 0.5, animate=True),
            P('speed', 'Fall speed', 0, 3, 1, 0.1, 'x', True), P('wind', 'Wind', -2, 2, 0.3, 0.1, animate=True),
            P('opacity', 'Opacity', 0, 100, 90, 1, '%', True)],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let c = sample(uv);
        let a = vx_aspect();
        var snow = 0.0;
        for (var l = 0; l < 3; l++) {
            let fl = f32(l);
            let cells = params.amount * (1.0 + fl * 0.8);
            var q = vec2<f32>(uv.x * a, uv.y) * cells;
            q.y = q.y - frame.clip_time * params.speed * (0.7 + fl * 0.4) * 1.2;
            q.x = q.x + frame.clip_time * params.wind * (0.5 + fl * 0.3);
            let id = floor(q);
            let f = fract(q);
            let h1 = hash(id, fl + 1.0);
            let h2 = hash(id, fl + 11.0);
            let h3 = hash(id, fl + 21.0);
            let on = step(0.3, hash(id, fl + 31.0));
            let sway = sin(frame.clip_time * 1.3 + h1 * VX_TAU) * 0.12;
            let ctr = vec2<f32>(0.5 + (h1 - 0.5) * 0.5 + sway, 0.25 + 0.5 * h2);
            let rad = (params.size / 10.0) * 0.12 * (0.5 + 0.5 * h3) * (1.0 - fl * 0.2);
            let d = length(f - ctr);
            snow += smoothstep(rad, rad * 0.4, d) * on * (0.6 + 0.4 * h3);
        }
        let s = clamp(snow, 0.0, 1.0) * params.opacity / 100.0;
        return vec4<f32>(mix(c.rgb, vec3<f32>(1.0), s), c.a);
    }
    '''))

PACKS.append(dict(
    id='concat.vx-rain', name='Rain', kind='effect', category='Scenery', order=225, card=0.8,
    description='Streaks of rain fall at a slant over a picture dimmed and cooled to match.',
    params=[P('density', 'Density', 10, 120, 60, 1), P('speed', 'Speed', 1, 10, 4, 0.5, 'x', True),
            P('slant', 'Slant', -1, 1, 0.2, 0.05, animate=True), P('power', 'Rain', 0, 100, 55, 1, '%', True),
            P('darken', 'Dim the scene', 0, 50, 15, 1, '%', True)],
    wgsl='''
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
    '''))

PACKS.append(dict(
    id='concat.vx-sparkle', name='Sparkle', kind='effect', category='Light', order=226, card=0.5,
    description='Small stars blink on across the picture, each with a bright core and a cross of light.',
    params=[P('amount', 'Amount', 4, 24, 10, 1), P('size', 'Size', 10, 100, 55, 1, '%', True),
            P('speed', 'Twinkle speed', 0.2, 4, 1.2, 0.1, 'x', True), P('glow', 'Glow', 0, 200, 100, 1, '%', True)],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let c = sample(uv);
        let a = vx_aspect();
        let q = vec2<f32>(uv.x * a, uv.y) * params.amount;
        let id = floor(q);
        let f = fract(q);
        let h1 = hash(id, 41.0);
        let h2 = hash(id, 42.0);
        let h3 = hash(id, 43.0);
        let ctr = vec2<f32>(0.2 + 0.6 * h1, 0.2 + 0.6 * h2);
        let ph = frame.clip_time * params.speed * 0.5 + h3 * 10.0;
        let blink = pow(max(sin(ph * VX_TAU), 0.0), 6.0) * step(0.4, hash(id, 44.0));
        let d = f - ctr;
        let size = max(params.size / 100.0 * 0.45, 0.02);
        let core = smoothstep(size * 0.3, 0.0, length(d));
        let cross_h = exp(-abs(d.y) * 90.0) * exp(-abs(d.x) / size);
        let cross_v = exp(-abs(d.x) * 90.0) * exp(-abs(d.y) / size);
        let spark = (core * 1.2 + max(cross_h, cross_v) * 0.8) * blink;
        return vec4<f32>(c.rgb + vec3<f32>(1.0, 0.95, 0.85) * spark * params.glow / 100.0 * c.a, c.a);
    }
    '''))

PACKS.append(dict(
    id='concat.vx-anaglyph-3d', name='Anaglyph 3D', kind='effect', category='Glitch', order=227, card=0.5,
    description='Red and cyan images pulled apart for red-cyan 3D glasses, or just for the look of it.',
    params=[P('depth', 'Depth', 0, 6, 1.5, 0.1, '%', True), P('colour', 'Keep colour', 0, 100, 100, 1, '%')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let o = vec2<f32>(params.depth / 100.0, 0.0);
        let l = sample(uv + o);
        let r = sample(uv - o);
        let k = params.colour / 100.0;
        let lc = mix(vec3<f32>(luma(l.rgb)), l.rgb, k);
        let rc = mix(vec3<f32>(luma(r.rgb)), r.rgb, k);
        return vec4<f32>(lc.r, rc.g, rc.b, (l.a + r.a) * 0.5);
    }
    '''))

PACKS.append(dict(
    id='concat.vx-comic-toon', name='Comic Toon', kind='effect', category='Stylize', order=228, card=0.5,
    description='Flat bands of colour with a black ink line along every edge, like a page from a comic.',
    params=[P('levels', 'Colour bands', 2, 8, 4, 1), P('edge', 'Ink', 0, 100, 65, 1, '%', True),
            P('width', 'Line width', 0.5, 4, 1.2, 0.1, animate=True), P('punch', 'Colour punch', 0, 100, 30, 1, '%')],
    wgsl='''
    fn vx_l(uv: vec2<f32>) -> f32 {
        return sqrt(max(luma(sample(uv).rgb), 0.0));
    }

    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let c = sample(uv);
        let d = to_display(max(c.rgb, vec3<f32>(0.0)));
        let n = max(params.levels, 2.0);
        var col = from_display(floor(d * n + vec3<f32>(0.5)) / n);
        col = mix(vec3<f32>(luma(col)), col, 1.0 + params.punch / 100.0);
        let t = texel() * params.width;
        let tl = vx_l(uv + vec2<f32>(-t.x, -t.y));
        let tc = vx_l(uv + vec2<f32>(0.0, -t.y));
        let tr = vx_l(uv + vec2<f32>(t.x, -t.y));
        let ml = vx_l(uv + vec2<f32>(-t.x, 0.0));
        let mr = vx_l(uv + vec2<f32>(t.x, 0.0));
        let bl = vx_l(uv + vec2<f32>(-t.x, t.y));
        let bc = vx_l(uv + vec2<f32>(0.0, t.y));
        let br = vx_l(uv + vec2<f32>(t.x, t.y));
        let gx = (tr + 2.0 * mr + br) - (tl + 2.0 * ml + bl);
        let gy = (bl + 2.0 * bc + br) - (tl + 2.0 * tc + tr);
        let thr = 0.08 + (1.0 - params.edge / 100.0) * 0.9;
        let ink = smoothstep(thr, thr * 1.6 + 0.001, length(vec2<f32>(gx, gy))) * min(params.edge / 10.0, 1.0);
        return vec4<f32>(mix(col, vec3<f32>(0.0), ink), c.a);
    }
    '''))

PACKS.append(dict(
    id='concat.vx-oil-paint', name='Oil Paint', kind='effect', category='Stylize', order=229, card=0.5,
    description='Detail is pooled into broad strokes of colour, as if the picture had been painted in oils.',
    params=[P('radius', 'Brush size', 1, 3, 2, 1)],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let t = texel();
        let r = i32(round(params.radius));
        let alpha = sample(uv).a;
        var best = 1.0e9;
        var col = vec3<f32>(0.0);
        for (var qi = 0; qi < 4; qi++) {
            let sx = select(-1.0, 1.0, (qi & 1) == 1);
            let sy = select(-1.0, 1.0, (qi & 2) == 2);
            var sum = vec3<f32>(0.0);
            var l1 = 0.0;
            var l2 = 0.0;
            var n = 0.0;
            for (var j = 0; j <= 3; j++) {
                if (j > r) {
                    break;
                }
                for (var i = 0; i <= 3; i++) {
                    if (i > r) {
                        break;
                    }
                    let s = sample(uv + vec2<f32>(f32(i) * sx, f32(j) * sy) * t).rgb;
                    let l = luma(s);
                    sum += s;
                    l1 += l;
                    l2 += l * l;
                    n += 1.0;
                }
            }
            let mean = l1 / n;
            let variance = l2 / n - mean * mean;
            if (variance < best) {
                best = variance;
                col = sum / n;
            }
        }
        return vec4<f32>(col, alpha);
    }
    '''))

PACKS.append(dict(
    id='concat.vx-polaroid', name='Polaroid', kind='effect', category='Film', order=230, card=0.5,
    description='The picture is set in a white instant-photo card, tilted a little, with a faded warm print inside.',
    params=[P('border', 'Border', 2, 15, 6, 0.5, '%'), P('bottom', 'Chin', 0, 25, 12, 0.5, '%'),
            P('tilt', 'Tilt', -8, 8, -2, 0.5, '°', True), P('size', 'Card size', 70, 100, 92, 1, '%', True),
            P('fade', 'Fade', 0, 100, 30, 1, '%')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let a = vx_aspect();
        let q = vx_place(uv, vec2<f32>(params.size / 100.0), params.tilt * VX_DEG, vec2<f32>(0.0), vec2<f32>(0.5));
        let cov = vx_cover(q);
        if (cov <= 0.0) {
            return vec4<f32>(0.0);
        }
        let by = params.border / 100.0;
        let bx = by / a;
        let lo = vec2<f32>(bx, by);
        let hi = vec2<f32>(1.0 - bx, 1.0 - by - params.bottom / 100.0);
        let p = (q - lo) / max(hi - lo, vec2<f32>(0.001));
        var paper = vec3<f32>(0.80, 0.78, 0.73);
        let ph = sample(clamp(p, vec2<f32>(0.0), vec2<f32>(1.0)));
        let lift = params.fade / 100.0 * 0.06;
        let warm = mix(vec3<f32>(1.0), vec3<f32>(1.06, 1.0, 0.88), params.fade / 100.0);
        let photo = (ph.rgb * (1.0 - params.fade / 100.0 * 0.25) + vec3<f32>(lift)) * warm;
        paper = mix(paper, photo, vx_cover(p) * ph.a);
        return vec4<f32>(paper, cov);
    }
    '''))

PACKS.append(dict(
    id='concat.vx-magnifier', name='Magnifier', kind='effect', category='Distort', order=231, card=0.5,
    description='A round glass lens wanders over the picture, enlarging whatever lies under it.',
    params=[P('size', 'Lens size', 10, 60, 36, 1, '%', True), P('zoom', 'Magnify', 1, 4, 2, 0.1, 'x', True),
            P('speed', 'Wander speed', 0, 3, 0.5, 0.05, 'x', True), P('rim', 'Rim', 0, 100, 70, 1, '%')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let a = vx_aspect();
        let t = frame.clip_time * params.speed;
        let ctr = vec2<f32>(0.5 + 0.28 * sin(t * 1.3), 0.5 + 0.22 * sin(t * 1.9 + 1.0));
        let r = max(params.size / 100.0 * 0.5, 0.01);
        let d = length((uv - ctr) * vec2<f32>(a, 1.0));
        var src = uv;
        if (d < r) {
            let k = d / r;
            let z = max(params.zoom, 1.0);
            src = ctr + (uv - ctr) * (1.0 / z + (1.0 - 1.0 / z) * k * k);
        }
        var c = sample(src);
        let rim = smoothstep(0.012, 0.0, abs(d - r)) * params.rim / 100.0;
        let shine = smoothstep(r * 0.5, 0.0, length((uv - ctr + vec2<f32>(0.3 * r / a, 0.3 * r)) * vec2<f32>(a, 1.0))) * step(d, r) * 0.12;
        c = vec4<f32>(mix(c.rgb, vec3<f32>(0.9, 0.92, 0.95), rim) + vec3<f32>(shine), c.a);
        return c;
    }
    '''))

PACKS.append(dict(
    id='concat.vx-infrared', name='Infrared', kind='effect', category='Color', order=232, card=0.5,
    description='False colour in the manner of infrared film: foliage glows pale pink and the sky goes dark.',
    params=[P('strength', 'Strength', 0, 100, 100, 1, '%', True), P('foliage', 'Foliage glow', 0, 100, 70, 1, '%', True)],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let c = sample(uv);
        var ir = vec3<f32>(c.g * 0.9 + c.b * 0.1, c.r * 0.55 + c.g * 0.25, c.b * 0.4 + c.r * 0.2 + c.g * 0.05);
        let w = clamp(c.g - max(c.r, c.b), 0.0, 1.0) * params.foliage / 100.0 * 3.0;
        ir = ir + vec3<f32>(1.0, 0.85, 0.95) * clamp(w, 0.0, 1.0) * 0.6;
        return vec4<f32>(mix(c.rgb, ir, params.strength / 100.0), c.a);
    }
    '''))

PACKS.append(dict(
    id='concat.vx-lightning', name='Lightning', kind='effect', category='Light', order=233, card=0.5,
    description='Now and then the whole scene is lit by a flicker of lightning, then falls back into the dark.',
    params=[P('rate', 'Chances a second', 0.2, 4, 0.8, 0.1, animate=True), P('power', 'Intensity', 0, 300, 150, 1, '%', True),
            P('tint', 'Blue tint', 0, 100, 40, 1, '%')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let c = sample(uv);
        let slot = floor(frame.clip_time * params.rate);
        let ph = fract(frame.clip_time * params.rate);
        let on = step(0.3, hash(vec2<f32>(slot, 5.0), 21.0));
        let start = hash(vec2<f32>(slot, 6.0), 22.0) * 0.5;
        let p = max(ph - start, 0.0) * step(start, ph);
        let flash = exp(-p * 18.0) * (0.55 + 0.45 * sin(p * 90.0)) * on * step(start, ph) * params.power / 100.0;
        let tint = mix(vec3<f32>(1.0), vec3<f32>(0.72, 0.84, 1.0), params.tint / 100.0);
        return vec4<f32>(c.rgb * (1.0 + flash * 1.5) + tint * flash * 0.6 * c.a, c.a);
    }
    '''))
