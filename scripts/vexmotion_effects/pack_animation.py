from lib import P, E

D = lambda default=0.6, hi=3: P('duration', 'Duration', 0.1, hi, default, 0.1, 's')

PACKS = []

# ---------------------------------------------------------------- entrances

PACKS.append(dict(
    id='concat.vx-pop-in', name='Pop In', kind='effect', category='Animation', order=200, card=0.25,
    description='The picture pops up from nothing, overshoots its size a little and settles.',
    params=[D(0.5), P('overshoot', 'Overshoot', 0, 4, 1.4, 0.1, animate=True)],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let t = frame.clip_time / max(params.duration, 0.01);
        let s = vx_back(t, params.overshoot);
        let src = vx_place(uv, vec2<f32>(s), 0.0, vec2<f32>(0.0), vec2<f32>(0.5));
        return vx_straight(vx_tap(src));
    }
    '''))

PACKS.append(dict(
    id='concat.vx-slide-in', name='Slide In', kind='effect', category='Animation', order=201, card=0.25,
    description='The picture slides in from one side and eases to rest, fading up as it comes.',
    params=[D(0.6), P('distance', 'Distance', 10, 200, 100, 1, '%'),
            E('direction', 'From', ['Left', 'Right', 'Top', 'Bottom']),
            P('fade', 'Fade', 0, 100, 60, 1, '%')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let t = frame.clip_time / max(params.duration, 0.01);
        let e = vx_out_cubic(t);
        var d = vec2<f32>(-1.0, 0.0);
        let k = round(params.direction);
        if (k > 2.5) {
            d = vec2<f32>(0.0, 1.0);
        } else if (k > 1.5) {
            d = vec2<f32>(0.0, -1.0);
        } else if (k > 0.5) {
            d = vec2<f32>(1.0, 0.0);
        }
        let off = d * (params.distance / 100.0) * (1.0 - e);
        let c = vx_tap(uv - off);
        return vx_straight(c * mix(1.0, e, params.fade / 100.0));
    }
    '''))

PACKS.append(dict(
    id='concat.vx-bounce-in', name='Bounce In', kind='effect', category='Animation', order=202, card=0.4,
    description='The picture drops from above and bounces to a stop, like a ball on a floor.',
    params=[D(1.0, 4), P('height', 'Drop height', 10, 200, 100, 1, '%')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let t = frame.clip_time / max(params.duration, 0.01);
        let drop = (1.0 - vx_bounce(t)) * params.height / 100.0;
        return vx_straight(vx_tap(uv + vec2<f32>(0.0, drop)));
    }
    '''))

PACKS.append(dict(
    id='concat.vx-spin-in', name='Spin In', kind='effect', category='Animation', order=203, card=0.3,
    description='The picture spins in from a small size, turning as it grows, and slows to rest.',
    params=[D(0.8), P('turns', 'Turns', -3, 3, 1, 0.25, animate=True),
            P('start', 'Start size', 0, 100, 0, 1, '%')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let t = frame.clip_time / max(params.duration, 0.01);
        let e = vx_out_cubic(t);
        let rot = params.turns * VX_TAU * (1.0 - e);
        let s = mix(params.start / 100.0, 1.0, e);
        let src = vx_place(uv, vec2<f32>(s), rot, vec2<f32>(0.0), vec2<f32>(0.5));
        return vx_straight(vx_tap(src));
    }
    '''))

PACKS.append(dict(
    id='concat.vx-flip-in', name='Flip In', kind='effect', category='Animation', order=204, card=0.3,
    description='The picture flips up like a card turning to face you, darker while it is edge-on.',
    params=[D(0.7), P('angle', 'Start angle', 30, 90, 90, 1, '°'),
            E('axis', 'Turns about', ['Vertical axis', 'Horizontal axis']),
            P('shade', 'Shading', 0, 100, 50, 1, '%')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let t = frame.clip_time / max(params.duration, 0.01);
        let e = vx_out_cubic(t);
        let k = max(cos((1.0 - e) * params.angle * VX_DEG), 0.0001);
        var s = vec2<f32>(1.0);
        if (params.axis < 0.5) {
            s.x = k;
        } else {
            s.y = k;
        }
        let src = vx_place(uv, s, 0.0, vec2<f32>(0.0), vec2<f32>(0.5));
        var c = vx_straight(vx_tap(src));
        let lit = mix(1.0, k, params.shade / 100.0);
        return vec4<f32>(c.rgb * lit, c.a);
    }
    '''))

PACKS.append(dict(
    id='concat.vx-blur-in', name='Blur In', kind='effect', category='Animation', order=205, card=0.25,
    description='The picture starts out of focus and pulls sharp as it fades up.',
    params=[D(0.7), P('amount', 'Blur', 0, 20, 6, 0.5, '%', animate=True),
            P('fade', 'Fade', 0, 100, 60, 1, '%')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let t = clamp(frame.clip_time / max(params.duration, 0.01), 0.0, 1.0);
        let e = vx_out_cubic(t);
        let r = params.amount / 100.0 * (1.0 - e);
        let a = vx_aspect();
        var acc = vec4<f32>(0.0);
        for (var i = 0; i < 16; i++) {
            let fi = f32(i);
            let ang = fi * 2.3999632;
            let rad = sqrt((fi + 0.5) / 16.0) * r;
            acc += vx_held(uv + vec2<f32>(cos(ang) / a, sin(ang)) * rad);
        }
        acc = acc / 16.0;
        acc = acc * mix(1.0, clamp(t * 3.0, 0.0, 1.0), params.fade / 100.0);
        return vx_straight(acc);
    }
    '''))

PACKS.append(dict(
    id='concat.vx-swing-in', name='Swing In', kind='effect', category='Animation', order=206, card=0.3,
    description='The picture hangs from its top edge and swings in, each swing smaller than the last.',
    params=[P('angle', 'Swing', 0, 90, 35, 1, '°', True), P('speed', 'Speed', 0.2, 3, 0.9, 0.1, 'x'),
            P('damping', 'Damping', 0.5, 10, 2.5, 0.1)],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let t = frame.clip_time;
        let rot = params.angle * VX_DEG * exp(-params.damping * t) * cos(VX_TAU * params.speed * t);
        let src = vx_place(uv, vec2<f32>(1.0), rot, vec2<f32>(0.0), vec2<f32>(0.5, 0.0));
        return vx_straight(vx_tap(src));
    }
    '''))

PACKS.append(dict(
    id='concat.vx-glitch-in', name='Glitch In', kind='effect', category='Animation', order=207, card=0.2,
    description='The picture tears in: bands jump sideways and the colours split, then lock into place.',
    params=[D(0.6), P('strength', 'Strength', 0, 100, 70, 1, '%', True)],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let t = clamp(frame.clip_time / max(params.duration, 0.01), 0.0, 1.0);
        let g = (1.0 - t) * (1.0 - t) * params.strength / 100.0;
        let slot = floor(frame.clip_time * 24.0);
        let band = floor(uv.y * 28.0);
        let h = hash(vec2<f32>(band, slot), 3.0);
        let h2 = hash(vec2<f32>(band, slot), 9.0);
        let jump = (h - 0.5) * 0.5 * g * step(0.55, h2);
        let split = g * 0.04;
        let cr = vx_straight(vx_tap(vec2<f32>(uv.x + jump + split, uv.y)));
        let cg = vx_straight(vx_tap(vec2<f32>(uv.x + jump, uv.y)));
        let cb = vx_straight(vx_tap(vec2<f32>(uv.x + jump - split, uv.y)));
        let fade = clamp(t * 3.0, 0.0, 1.0);
        return vec4<f32>(cr.r, cg.g, cb.b, cg.a * fade);
    }
    '''))

PACKS.append(dict(
    id='concat.vx-elastic-in', name='Elastic In', kind='effect', category='Animation', order=208, card=0.35,
    description='The picture stretches in like rubber, wider first and taller a beat later, and wobbles to rest.',
    params=[D(1.0, 4), P('delay', 'Height lag', 0, 50, 12, 1, '%')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let t = frame.clip_time / max(params.duration, 0.01);
        let d = params.delay / 100.0;
        let sx = max(vx_elastic(t), 0.0001);
        let sy = max(vx_elastic((t - d) / max(1.0 - d, 0.01)), 0.0001);
        let src = vx_place(uv, vec2<f32>(sx, sy), 0.0, vec2<f32>(0.0), vec2<f32>(0.5));
        return vx_straight(vx_tap(src));
    }
    '''))

PACKS.append(dict(
    id='concat.vx-unveil', name='Unveil', kind='effect', category='Animation', order=209, card=0.4,
    description='The picture is uncovered by a soft edge that sweeps across it from one side.',
    params=[D(0.8), E('direction', 'Direction', ['Left to right', 'Right to left', 'Top to bottom', 'Bottom to top']),
            P('softness', 'Softness', 0, 50, 15, 1, '%')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let t = frame.clip_time / max(params.duration, 0.01);
        let e = vx_ease(t);
        let k = round(params.direction);
        var q = uv.x;
        if (k > 2.5) {
            q = 1.0 - uv.y;
        } else if (k > 1.5) {
            q = uv.y;
        } else if (k > 0.5) {
            q = 1.0 - uv.x;
        }
        let s = max(params.softness / 100.0, 0.001);
        let m = clamp((e * (1.0 + s) - q) / s, 0.0, 1.0);
        let c = sample(uv);
        return vec4<f32>(c.rgb, c.a * m);
    }
    '''))

# -------------------------------------------------------------------- loops

PACKS.append(dict(
    id='concat.vx-heartbeat', name='Heartbeat', kind='effect', category='Animation', order=210, card=0.1,
    description='The picture beats like a heart: a strong thump, a lighter one, then a rest.',
    params=[P('bpm', 'Beats a minute', 30, 180, 72, 1, animate=True), P('strength', 'Strength', 0, 30, 8, 0.5, '%', True)],
    wgsl='''
    fn vx_bump(x: f32, c: f32, w: f32) -> f32 {
        let d = (x - c) / w;
        return exp(-d * d);
    }

    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let ph = fract(frame.clip_time * params.bpm / 60.0);
        let pulse = vx_bump(ph, 0.06, 0.05) + 0.65 * vx_bump(ph, 0.30, 0.06);
        let s = 1.0 + params.strength / 100.0 * pulse;
        let src = vx_place(uv, vec2<f32>(s), 0.0, vec2<f32>(0.0), vec2<f32>(0.5));
        return vx_straight(vx_tap(src));
    }
    '''))

PACKS.append(dict(
    id='concat.vx-float', name='Float', kind='effect', category='Animation', order=211, card=0.4,
    description='The picture drifts up and down and leans a little, as if floating on water.',
    params=[P('height', 'Drift', 0, 10, 3, 0.1, '%', True), P('tilt', 'Lean', 0, 10, 2, 0.1, '°', True),
            P('speed', 'Speed', 0.2, 4, 0.8, 0.1, 'x', True), P('zoom', 'Zoom', 100, 150, 106, 1, '%')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let t = frame.clip_time * params.speed;
        let dy = sin(t * VX_TAU) * params.height / 100.0;
        let dx = sin(t * VX_TAU * 0.5 + 1.3) * params.height / 200.0;
        let rot = sin(t * VX_TAU * 0.5 + 0.6) * params.tilt * VX_DEG;
        let src = vx_place(uv, vec2<f32>(params.zoom / 100.0), rot, vec2<f32>(dx, dy), vec2<f32>(0.5));
        return vx_straight(vx_tap(src));
    }
    '''))

PACKS.append(dict(
    id='concat.vx-wobble', name='Wobble', kind='effect', category='Animation', order=212, card=0.3,
    description='The picture wobbles like jelly, wider as it is shorter and the other way round.',
    params=[P('strength', 'Strength', 0, 20, 6, 0.5, '%', True), P('speed', 'Speed', 0.2, 5, 1.5, 0.1, 'x', True),
            P('zoom', 'Zoom', 100, 130, 106, 1, '%')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let w = frame.clip_time * params.speed * VX_TAU;
        let k = params.strength / 100.0;
        let z = params.zoom / 100.0;
        let s = vec2<f32>(1.0 + k * sin(w), 1.0 - k * sin(w + 0.7)) * z;
        let src = vx_place(uv, s, 0.0, vec2<f32>(0.0), vec2<f32>(0.5));
        return vx_straight(vx_tap(src));
    }
    '''))

PACKS.append(dict(
    id='concat.vx-pendulum', name='Pendulum', kind='effect', category='Animation', order=213, card=0.3,
    description='The picture swings side to side like a pendulum hung from a point above or below it.',
    params=[P('angle', 'Swing', 0, 45, 8, 1, '°', True), P('speed', 'Speed', 0.2, 3, 0.8, 0.1, 'x', True),
            P('pivot', 'Pivot height', -50, 100, 0, 1, '%'), P('zoom', 'Zoom', 100, 160, 125, 1, '%')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let rot = params.angle * VX_DEG * sin(VX_TAU * params.speed * frame.clip_time);
        let q = (uv - vec2<f32>(0.5)) / (params.zoom / 100.0) + vec2<f32>(0.5);
        let src = vx_place(q, vec2<f32>(1.0), rot, vec2<f32>(0.0), vec2<f32>(0.5, params.pivot / 100.0));
        return vx_straight(vx_tap(src));
    }
    '''))

PACKS.append(dict(
    id='concat.vx-spin-loop', name='Spin Loop', kind='effect', category='Animation', order=214, card=0.5,
    description='The picture turns round and round, enlarged to fill the frame or left to show its corners.',
    params=[P('speed', 'Turns a second', -2, 2, 0.25, 0.05, animate=True), E('fill', 'Corners', ['Show', 'Fill'], 1)],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let a = vx_aspect();
        var s = 1.0;
        if (params.fill > 0.5) {
            s = max(sqrt(a * a + 1.0), sqrt(1.0 / (a * a) + 1.0));
        }
        let rot = frame.clip_time * params.speed * VX_TAU;
        let src = vx_place(uv, vec2<f32>(s), rot, vec2<f32>(0.0), vec2<f32>(0.5));
        return vx_straight(vx_tap(src));
    }
    '''))

PACKS.append(dict(
    id='concat.vx-jitter', name='Jitter', kind='effect', category='Animation', order=215, card=0.3,
    description='The picture jumps a little every few frames, the hand-made feel of stop-motion.',
    params=[P('rate', 'Jumps a second', 2, 30, 12, 1), P('amount', 'Shift', 0, 5, 1, 0.1, '%', True),
            P('rotate', 'Turn', 0, 5, 1, 0.1, '°', True), P('zoom', 'Zoom', 100, 120, 104, 1, '%')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let fi = floor(frame.clip_time * params.rate);
        let h1 = hash(vec2<f32>(fi, 1.0), 11.0) - 0.5;
        let h2 = hash(vec2<f32>(fi, 2.0), 12.0) - 0.5;
        let h3 = hash(vec2<f32>(fi, 3.0), 13.0) - 0.5;
        let shift = vec2<f32>(h1, h2) * 2.0 * params.amount / 100.0;
        let rot = h3 * 2.0 * params.rotate * VX_DEG;
        let src = vx_place(uv, vec2<f32>(params.zoom / 100.0), rot, shift, vec2<f32>(0.5));
        return vx_straight(vx_tap(src));
    }
    '''))

PACKS.append(dict(
    id='concat.vx-rubber-band', name='Rubber Band', kind='effect', category='Animation', order=216, card=0.3,
    description='The picture is plucked like a rubber band: stretched wide, squashed tall, and settling, over and over.',
    params=[P('strength', 'Strength', 0, 40, 15, 1, '%', True), P('speed', 'Plucks a second', 0.3, 3, 1, 0.1, animate=True),
            P('zoom', 'Zoom', 100, 130, 108, 1, '%')],
    wgsl='''
    fn effect(uv: vec2<f32>) -> vec4<f32> {
        let ph = fract(frame.clip_time * params.speed);
        let env = exp(-ph * 5.0) * sin(ph * VX_TAU * 3.0);
        let k = params.strength / 100.0 * env;
        let z = params.zoom / 100.0;
        let src = vx_place(uv, vec2<f32>(1.0 + k, 1.0 - k) * z, 0.0, vec2<f32>(0.0), vec2<f32>(0.5));
        return vx_straight(vx_tap(src));
    }
    '''))
