from lib import P, E

PACKS = []

def T(id, name, category, order, description, params, wgsl, xfade=None, card=0.5):
    PACKS.append(dict(id='concat.vx-' + id, name=name, kind='transition', category=category, order=order,
                      description=description, params=params, wgsl=wgsl, xfade=xfade, card=card))

T('flip-card', 'Flip Card', 'Spin', 300,
  'The shot turns over like a card on a table, and the next one is on its back.',
  [E('axis', 'Turns about', ['Vertical axis', 'Horizontal axis']), P('shade', 'Shading', 0, 100, 60, 1, '%')],
  '''
  fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
      let p = clamp(progress, 0.0, 1.0);
      let s = cos(p * VX_PI);
      let k = max(abs(s), 0.0001);
      var q = uv - vec2<f32>(0.5);
      if (params.axis < 0.5) {
          q.x = q.x / k;
      } else {
          q.y = q.y / k;
      }
      q = q + vec2<f32>(0.5);
      let inside = q.x >= 0.0 && q.x <= 1.0 && q.y >= 0.0 && q.y <= 1.0;
      var c = vec4<f32>(0.0, 0.0, 0.0, 1.0);
      if (inside) {
          if (s > 0.0) {
              c = from_at(q);
          } else {
              c = to_at(q);
          }
          let lit = mix(1.0, k, params.shade / 100.0);
          c = vec4<f32>(c.rgb * lit, c.a);
      }
      return c;
  }
  ''', xfade='squeezeh')

T('pixel-dissolve', 'Pixel Dissolve', 'Dissolve', 301,
  'The next shot appears square by square in a random order.',
  [P('cells', 'Squares', 8, 80, 32, 1), P('softness', 'Softness', 0, 50, 10, 1, '%')],
  '''
  fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
      let p = clamp(progress, 0.0, 1.0);
      let a = vx_aspect();
      let id = floor(vec2<f32>(uv.x * a, uv.y) * params.cells);
      let h = hash(id, 4.0);
      let s = max(params.softness / 100.0, 0.001);
      let m = clamp((p * (1.0 + s) - h) / s, 0.0, 1.0);
      return vx_mix(from_at(uv), to_at(uv), m);
  }
  ''', xfade='pixelize')

T('burn-dissolve', 'Burn Dissolve', 'Dissolve', 302,
  'The shot burns away through a ragged glowing edge and the next one lies underneath.',
  [P('grain', 'Grain', 2, 20, 6, 1), P('edge', 'Edge width', 2, 30, 12, 1, '%'), P('heat', 'Glow', 0, 100, 70, 1, '%')],
  '''
  fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
      let p = clamp(progress, 0.0, 1.0);
      let a = vx_aspect();
      let g = vec2<f32>(uv.x * a, uv.y) * params.grain;
      let n = 0.55 * vx_noise(g, 5.0) + 0.3 * vx_noise(g * 2.1, 6.0) + 0.15 * vx_noise(g * 4.3, 7.0);
      let w = max(params.edge / 100.0, 0.01);
      let reach = p * (1.0 + w) - n;
      let f = from_at(uv);
      let t = to_at(uv);
      var c = vx_mix(f, t, smoothstep(w * 0.6, w, reach));
      if (reach > 0.0 && reach < w) {
          let band = sin(VX_PI * reach / w);
          let fire = mix(vec3<f32>(1.0, 0.25, 0.03), vec3<f32>(1.0, 0.85, 0.35), band);
          let charred = 1.0 - smoothstep(0.0, w * 0.5, reach) * 0.7;
          c = vec4<f32>(c.rgb * charred + fire * band * params.heat / 100.0 * 1.2, c.a);
      }
      return c;
  }
  ''', xfade='dissolve')

T('heart-wipe', 'Heart Wipe', 'Wipe', 303,
  'A heart opens from the middle of the frame and grows until the next shot fills it.',
  [P('softness', 'Softness', 0, 50, 8, 1, '%')],
  '''
  fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
      let p = clamp(progress, 0.0, 1.0);
      let a = vx_aspect();
      let hyp = sqrt(a * a + 1.0);
      let s = max(vx_ease(p) * 1.35 * hyp, 0.0001);
      let q = (uv - vec2<f32>(0.5)) * vec2<f32>(a, 1.0) * 2.0 / s;
      let x = q.x;
      let y = -q.y + 0.1;
      let t = x * x + y * y - 1.0;
      let f = t * t * t - x * x * y * y * y;
      let m = 1.0 - smoothstep(-0.02, 0.02 + params.softness / 100.0 * 0.5, f);
      var k = m;
      if (p >= 0.999) {
          k = 1.0;
      }
      return vx_mix(from_at(uv), to_at(uv), k);
  }
  ''', xfade='circleopen')

T('star-wipe', 'Star Wipe', 'Wipe', 304,
  'A five-pointed star opens from the centre, turning as it grows, and reveals the next shot.',
  [P('turns', 'Turns', -2, 2, 0.5, 0.25), P('points', 'Sharpness', 20, 60, 40, 1, '%')],
  '''
  fn vx_star(p: vec2<f32>, r: f32, rf: f32) -> f32 {
      let k1 = vec2<f32>(0.809016994375, -0.587785252292);
      let k2 = vec2<f32>(-k1.x, k1.y);
      var q = vec2<f32>(abs(p.x), p.y);
      q = q - 2.0 * max(dot(k1, q), 0.0) * k1;
      q = q - 2.0 * max(dot(k2, q), 0.0) * k2;
      q.x = abs(q.x);
      q.y = q.y - r;
      let ba = rf * vec2<f32>(-k1.y, k1.x) - vec2<f32>(0.0, 1.0);
      let h = clamp(dot(q, ba) / dot(ba, ba), 0.0, r);
      return length(q - ba * h) * sign(q.y * ba.x - q.x * ba.y);
  }

  fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
      let p = clamp(progress, 0.0, 1.0);
      let a = vx_aspect();
      let hyp = sqrt(a * a + 1.0);
      let rf = params.points / 100.0 + 0.2;
      let r = vx_ease(p) * 3.4 * hyp;
      let ang = params.turns * VX_TAU * p;
      var q = (uv - vec2<f32>(0.5)) * vec2<f32>(a, 1.0) * 2.0;
      q.y = -q.y;
      let c = cos(ang);
      let s = sin(ang);
      q = vec2<f32>(c * q.x - s * q.y, s * q.x + c * q.y);
      let d = vx_star(q, max(r, 0.0001), rf);
      var m = 1.0 - smoothstep(-0.01, 0.01, d);
      if (p >= 0.999) {
          m = 1.0;
      }
      return vx_mix(from_at(uv), to_at(uv), m);
  }
  ''', xfade='circleopen')

T('diamond-wipe', 'Diamond Wipe', 'Wipe', 305,
  'A diamond opens from the centre and grows past the corners of the frame.',
  [P('softness', 'Softness', 0, 50, 5, 1, '%')],
  '''
  fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
      let p = clamp(progress, 0.0, 1.0);
      let a = vx_aspect();
      let q = abs(uv - vec2<f32>(0.5)) * vec2<f32>(a, 1.0) * 2.0;
      let reach = vx_ease(p) * (a + 1.0) * 1.05;
      let s = max(params.softness / 100.0, 0.001);
      let m = 1.0 - smoothstep(reach - s, reach + 0.001, q.x + q.y);
      var k = m;
      if (p >= 0.999) {
          k = 1.0;
      }
      return vx_mix(from_at(uv), to_at(uv), k);
  }
  ''', xfade='circleopen')

T('checker-wipe', 'Checker Grow', 'Wipe', 306,
  'Squares of the next shot grow from the middle of each cell, one corner of the frame first.',
  [P('cells', 'Squares across', 4, 24, 10, 1), P('spread', 'Stagger', 0, 100, 60, 1, '%')],
  '''
  fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
      let p = clamp(progress, 0.0, 1.0);
      let a = vx_aspect();
      let grid = vec2<f32>(params.cells * a, params.cells);
      let g = uv * grid;
      let id = floor(g);
      let f = fract(g);
      let order = (id.x / max(grid.x, 1.0) + id.y / max(grid.y, 1.0)) * 0.5;
      let sp = params.spread / 100.0;
      let lp = clamp(p * (1.0 + sp) - order * sp, 0.0, 1.0);
      let reach = vx_ease(lp) * 0.5 + 0.0001;
      let d = max(abs(f.x - 0.5), abs(f.y - 0.5));
      var m = 1.0 - smoothstep(reach - 0.02, reach, d);
      if (lp >= 0.999) {
          m = 1.0;
      }
      return vx_mix(from_at(uv), to_at(uv), m);
  }
  ''', xfade='rectcrop')

T('slice-slide', 'Slice Slide', 'Slide', 307,
  'The shot breaks into strips that slide away, each in the opposite way to its neighbour.',
  [P('strips', 'Strips', 3, 24, 8, 1), P('stagger', 'Stagger', 0, 100, 50, 1, '%')],
  '''
  fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
      let p = clamp(progress, 0.0, 1.0);
      let id = floor(uv.y * params.strips);
      let sp = params.stagger / 100.0;
      let order = id / max(params.strips - 1.0, 1.0);
      let lp = clamp(p * (1.0 + sp) - order * sp, 0.0, 1.0);
      let dir = select(-1.0, 1.0, (i32(id) & 1) == 1);
      let o = dir * vx_ease(lp);
      let x = uv.x - o;
      if (x >= 0.0 && x <= 1.0) {
          return from_at(vec2<f32>(x, uv.y));
      }
      return to_at(uv);
  }
  ''', xfade='hlslice')

T('film-roll', 'Film Roll', 'Slide', 308,
  'The shot rolls up out of the frame like film through a projector, a dark gap between it and the next.',
  [P('gap', 'Frame gap', 2, 20, 8, 1, '%'), E('direction', 'Rolls', ['Up', 'Down'])],
  '''
  fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
      let p = clamp(progress, 0.0, 1.0);
      let gap = params.gap / 100.0;
      var y = uv.y;
      if (params.direction > 0.5) {
          y = 1.0 - y;
      }
      let yf = y + vx_ease(p) * (1.0 + gap);
      var uvf = vec2<f32>(uv.x, yf);
      var uvt = vec2<f32>(uv.x, yf - 1.0 - gap);
      if (params.direction > 0.5) {
          uvf.y = 1.0 - uvf.y;
          uvt.y = 1.0 - uvt.y;
      }
      if (yf < 1.0) {
          return from_at(uvf);
      }
      if (yf < 1.0 + gap) {
          let a = vx_aspect();
          let hx = fract(uv.x * a * 9.0);
          let hole = step(0.3, hx) * step(hx, 0.7);
          let band = (yf - 1.0) / max(gap, 0.001);
          let punch = hole * step(0.35, band) * step(band, 0.65);
          return vec4<f32>(vec3<f32>(0.02) + vec3<f32>(0.5) * punch, 1.0);
      }
      return to_at(uvt);
  }
  ''', xfade='slideup')

T('kaleido-transition', 'Kaleidoscope', 'Spin', 309,
  'The shot folds into a turning kaleidoscope, changes behind it, and unfolds as the next.',
  [P('segments', 'Segments', 3, 12, 6, 1), P('turn', 'Turn', 0, 180, 60, 1, '°')],
  '''
  fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
      let p = clamp(progress, 0.0, 1.0);
      let k = sin(VX_PI * p);
      let a = vx_aspect();
      let d = (uv - vec2<f32>(0.5)) * vec2<f32>(a, 1.0);
      let r = length(d);
      var ang = atan2(d.y, d.x) + params.turn * VX_DEG * k;
      let seg = VX_TAU / max(round(params.segments), 1.0);
      ang = ang - seg * floor(ang / seg);
      ang = abs(ang - seg * 0.5);
      let folded = vec2<f32>(cos(ang), sin(ang)) * r;
      let q = vx_fold(mix(uv, vec2<f32>(folded.x / a, folded.y) + vec2<f32>(0.5), k));
      return vx_mix(from_at(q), to_at(q), smoothstep(0.42, 0.58, p));
  }
  ''', xfade='radial')

T('wind-wipe', 'Wind Wipe', 'Wipe', 310,
  'The next shot is blown in on streaks, each row racing at its own pace.',
  [P('rows', 'Streaks', 8, 120, 60, 1), P('length', 'Streak length', 10, 100, 40, 1, '%'),
   E('direction', 'Blows', ['Left to right', 'Right to left'])],
  '''
  fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
      let p = clamp(progress, 0.0, 1.0);
      var x = uv.x;
      if (params.direction > 0.5) {
          x = 1.0 - x;
      }
      let row = hash(vec2<f32>(floor(uv.y * params.rows), 2.0), 1.0);
      let len = params.length / 100.0;
      let front = p * (1.0 + len) - row * len;
      let m = clamp((front - x) / (len * 0.5 + 0.001), 0.0, 1.0);
      var f = vec4<f32>(0.0);
      for (var i = 0; i < 6; i++) {
          let o = (f32(i) / 5.0) * 0.08 * m;
          var sx = uv.x - o;
          if (params.direction > 0.5) {
              sx = uv.x + o;
          }
          f += from_at(vec2<f32>(clamp(sx, 0.0, 1.0), uv.y));
      }
      return vx_mix(f / 6.0, to_at(uv), m);
  }
  ''', xfade='hlwind')

T('whirl-zoom', 'Whirl Zoom', 'Zoom', 311,
  'The camera spirals into the old shot, turning and streaking, and spirals out of the new one.',
  [P('turns', 'Turn', 0, 180, 45, 1, '°'), P('strength', 'Strength', 0, 100, 60, 1, '%')],
  '''
  fn ease_in_out(p: f32) -> f32 {
      return p * p * (3.0 - 2.0 * p);
  }

  fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
      let p = clamp(progress, 0.0, 1.0);
      let st = params.strength / 100.0;
      let peak = log(1.0 + 2.0 * st);
      var amt = ease_in_out(clamp(p * 2.0, 0.0, 1.0));
      var side = 0;
      var sign_ = 1.0;
      if (p >= 0.5) {
          side = 1;
          amt = 1.0 - ease_in_out(clamp(p * 2.0 - 1.0, 0.0, 1.0));
          sign_ = -1.0;
      }
      let a = vx_aspect();
      let bell = sin(VX_PI * p);
      var acc = vec4<f32>(0.0);
      for (var i = 0; i < 12; i++) {
          let s = f32(i) / 11.0;
          let zoom = peak * amt * (1.0 - 0.35 * bell * s);
          let th = sign_ * params.turns * VX_DEG * amt * (1.0 - 0.35 * bell * s);
          var d = (uv - vec2<f32>(0.5)) * vec2<f32>(a, 1.0) * exp(-zoom);
          let c = cos(th);
          let sn = sin(th);
          d = vec2<f32>(c * d.x - sn * d.y, sn * d.x + c * d.y);
          let q = vx_fold(vec2<f32>(d.x / a, d.y) + vec2<f32>(0.5));
          var col = from_at(q);
          if (side == 1) {
              col = to_at(q);
          }
          acc += vec4<f32>(col.rgb * col.a, col.a);
      }
      let m = acc / 12.0;
      return vec4<f32>(m.rgb / max(m.a, 0.000001), m.a);
  }
  ''', xfade='zoomin')

T('bounce-push', 'Bounce Push', 'Slide', 312,
  'The next shot shoves the old one out sideways, overshoots and rocks back into place.',
  [P('overshoot', 'Overshoot', 0, 3, 1.2, 0.1), E('direction', 'Pushes', ['Left', 'Right'])],
  '''
  fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
      let p = clamp(progress, 0.0, 1.0);
      let o = vx_back(p, params.overshoot);
      var x = uv.x;
      if (params.direction > 0.5) {
          x = 1.0 - x;
      }
      let xf = x + o;
      var uvx = xf;
      var useto = xf >= 1.0;
      if (useto) {
          uvx = xf - 1.0;
      }
      var q = vec2<f32>(uvx, uv.y);
      if (params.direction > 0.5) {
          q.x = 1.0 - q.x;
      }
      q = vec2<f32>(vx_fold(q).x, q.y);
      if (useto) {
          return to_at(q);
      }
      return from_at(q);
  }
  ''', xfade='slideleft')

T('dip-color', 'Dip to Colour', 'Basic', 313,
  'The shot fades into a colour of your choosing and the next one fades out of it.',
  [P('red', 'Red', 0, 100, 0, 1, '%'), P('green', 'Green', 0, 100, 0, 1, '%'), P('blue', 'Blue', 0, 100, 0, 1, '%'),
   P('hold', 'Hold', 0, 60, 20, 1, '%')],
  '''
  fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
      let p = clamp(progress, 0.0, 1.0);
      let w = params.hold / 100.0;
      let amt = smoothstep(0.0, 1.0, clamp((1.0 - abs(2.0 * p - 1.0)) / max(1.0 - w, 0.01), 0.0, 1.0));
      var base = from_at(uv);
      if (p >= 0.5) {
          base = to_at(uv);
      }
      let col = pow(vec3<f32>(params.red, params.green, params.blue) / 100.0, vec3<f32>(2.2));
      return vec4<f32>(mix(base.rgb, col, amt), base.a);
  }
  ''', xfade='fadeblack')
