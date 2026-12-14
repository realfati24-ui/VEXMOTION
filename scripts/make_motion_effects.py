#!/usr/bin/env python3
# SPDX-License-Identifier: AGPL-3.0-or-later
# SPDX-FileCopyrightText: 2026 Jareer Abdullah
"""Writes the "Motion" batch of effect packages (vexmotion.vx-*, category Motion):
ready-made movements in the way of Alight Motion's presets (bounce, elastic
pop, swing, whip pan, ...). Each package is one `pose(t)` function, the
picture's offset, scale and turn at clip time `t`, and the shared loop draws
the picture at twelve instants across the shutter and averages them: real
motion blur, from the movement itself, not a blur laid on after.

    python3 scripts/make_motion_effects.py
"""
import make_aurora_effects as base
from make_aurora_effects import P, PACKAGES, write_toml, write_wgsl

LOOP = """
    let asp = vx_aspect();
    let shutter = params.blur / 100.0 * 0.09;
    var acc = vec4<f32>(0.0);
    for (var i = 0; i < 12; i++) {
        let k = f32(i) / 11.0;
        let p = pose(frame.clip_time - shutter * k);
        let sc = vec2<f32>(
            select(p.sc.x, 0.02, abs(p.sc.x) < 0.02),
            select(p.sc.y, 0.02, abs(p.sc.y) < 0.02),
        );
        var q = (uv - PIVOT - p.off) * vec2<f32>(asp, 1.0);
        q = vx_rot(q, -p.rot) / sc;
        let src = q / vec2<f32>(asp, 1.0) + PIVOT;
        let inside = step(0.0, src.x) * step(src.x, 1.0) * step(0.0, src.y) * step(src.y, 1.0);
        acc += sample_premultiplied(clamp(src, vec2<f32>(0.0), vec2<f32>(1.0))) * inside;
    }
    return vx_straight(acc / 12.0);
"""


def pre(pose_body, pivot="vec2<f32>(0.5, 0.5)"):
    return (
        f"\nconst PIVOT: vec2<f32> = {pivot};\n"
        "\nstruct Pose { off: vec2<f32>, sc: vec2<f32>, rot: f32 }\n"
        "\nfn pose(t: f32) -> Pose {\n" + pose_body.strip("\n") + "\n}\n"
    )


BLUR = P("blur", "Motion blur", 0, 100, 1, 40, "%", False)
SPEED = lambda d=1: P("speed", "Speed", 0.1, 4, 0.1, d)

MOTION = []
CARD = {}


def mo(slug, name, description, params, pose_body, moment, card=None, pivot="vec2<f32>(0.5, 0.5)"):
    MOTION.append(dict(slug=slug, name=name, category="Motion", description=description,
                       params=params + [BLUR], body=LOOP, pre=pre(pose_body, pivot), moment=moment))
    CARD[slug] = (moment, {"blur": 55, **(card or {})})


mo("bounce", "Bounce", "The picture hops up and down and squashes on every landing.",
   [P("amount", "Height", 0, 40, 0.5, 12, "%"), SPEED(), P("squash", "Squash", 0, 100, 1, 45, "%")],
   """
    let ph = fract(t * params.speed);
    let h = abs(sin(3.14159265 * ph));
    let sq = params.squash / 100.0 * 0.25 * (1.0 - h);
    return Pose(vec2<f32>(0.0, -h * params.amount / 100.0), vec2<f32>(1.0 + sq, 1.0 - sq), 0.0);
""", 0.3)

mo("drop-bounce", "Drop Bounce", "The picture falls in from above and bounces to a stop, again and again.",
   [P("amount", "Drop height", 5, 100, 1, 60, "%"), P("speed", "Speed", 0.1, 3, 0.1, 0.5), P("bounces", "Bounces", 1, 6, 0.5, 3)],
   """
    let ph = fract(t * params.speed);
    let y = exp(-3.5 * ph) * abs(cos(3.14159265 * params.bounces * ph * 1.0 + 0.0));
    return Pose(vec2<f32>(0.0, -y * params.amount / 100.0), vec2<f32>(1.0), 0.0);
""", 0.35, dict(speed=1.0))

mo("elastic-pop", "Elastic Pop", "The picture pops up from nothing, overshoots and wobbles into place.",
   [P("bounce", "Springiness", 0, 100, 1, 65, "%"), P("speed", "Speed", 0.1, 3, 0.1, 0.5)],
   """
    let ph = fract(t * params.speed);
    let d = mix(10.0, 3.0, params.bounce / 100.0);
    let s = 1.0 - exp(-d * ph) * cos(6.2831853 * 2.2 * ph);
    return Pose(vec2<f32>(0.0), vec2<f32>(s), 0.0);
""", 0.18, dict(speed=1.0, blur=22))

mo("rubber-band", "Rubber Band", "The picture stretches wide and tall in turn, like a rubber band.",
   [P("amount", "Stretch", 0, 60, 1, 18, "%"), SPEED()],
   """
    let w = sin(6.2831853 * t * params.speed) * params.amount / 100.0;
    return Pose(vec2<f32>(0.0), vec2<f32>(1.0 + w, 1.0 - w * 0.8), 0.0);
""", 0.25)

mo("swing", "Swing", "The picture swings from its top edge like a sign in the wind.",
   [P("amount", "Angle", 0, 45, 0.5, 12, "°"), SPEED(0.8)],
   """
    let r = sin(6.2831853 * t * params.speed) * params.amount * DEG;
    return Pose(vec2<f32>(0.0), vec2<f32>(1.0), r);
""", 0.3, dict(amount=18), pivot="vec2<f32>(0.5, -0.02)")

mo("wobble-sway", "Wobble Sway", "A loose, wobbling sway: a little turn, a little slide, a little breathing.",
   [P("amount", "Amount", 0, 100, 1, 50, "%"), SPEED()],
   """
    let ph = 6.2831853 * t * params.speed;
    let a = params.amount / 100.0;
    return Pose(
        vec2<f32>(sin(ph + 1.0) * 0.02 * a, cos(ph * 0.7) * 0.012 * a),
        vec2<f32>(1.0 + 0.03 * a * sin(ph * 1.3)),
        sin(ph) * 5.0 * DEG * a,
    );
""", 0.2, dict(amount=100))

mo("shake-hard", "Shake Hard", "Hard random jolts across the frame, blurred along the way they jump.",
   [P("amount", "Force", 0, 15, 0.1, 4, "%"), P("speed", "Speed", 0.2, 4, 0.1, 1), P("roll", "Roll", 0, 12, 0.1, 2, "°")],
   """
    let s = floor(t * params.speed * 24.0);
    let o = (vec2<f32>(vx_hash(vec2<f32>(s, 1.0)), vx_hash(vec2<f32>(s, 2.0))) - vec2<f32>(0.5)) * 2.0 * params.amount / 100.0;
    let r = (vx_hash(vec2<f32>(s, 3.0)) - 0.5) * 2.0 * params.roll * DEG;
    return Pose(o, vec2<f32>(1.0 + params.amount / 100.0 * 1.2), r);
""", 0.5)

mo("whip-pan", "Whip Pan", "The picture whips in from the side and snaps into place.",
   [P("amount", "Distance", 20, 150, 1, 90, "%"), P("speed", "Speed", 0.1, 3, 0.1, 0.5), P("angle", "Direction", -180, 180, 1, 0, "°")],
   """
    let ph = fract(t * params.speed);
    let u = clamp(ph / 0.3, 0.0, 1.0);
    let e = u * u * (3.0 - 2.0 * u);
    let a = params.angle * DEG;
    return Pose(vec2<f32>(cos(a), sin(a)) * (1.0 - e) * params.amount / 100.0, vec2<f32>(1.0), 0.0);
""", 0.17, dict(blur=70, speed=1.0))

mo("spin-in", "Spin In", "The picture spins up from nothing and lands upright.",
   [P("turns", "Turns", 0, 3, 0.25, 1), P("speed", "Speed", 0.1, 3, 0.1, 0.5)],
   """
    let u = clamp(fract(t * params.speed) / 0.5, 0.0, 1.0);
    let e = 1.0 - (1.0 - u) * (1.0 - u) * (1.0 - u);
    return Pose(vec2<f32>(0.0), vec2<f32>(e), (1.0 - e) * params.turns * 6.2831853);
""", 0.3, dict(speed=1.0))

mo("slide-pop", "Slide Pop", "The picture slides in from the side, overshoots and settles.",
   [P("amount", "Distance", 20, 150, 1, 80, "%"), P("speed", "Speed", 0.1, 3, 0.1, 0.5), P("overshoot", "Overshoot", 0, 100, 1, 60, "%")],
   """
    let u = clamp(fract(t * params.speed) / 0.45, 0.0, 1.0);
    let c1 = 0.2 + 2.2 * params.overshoot / 100.0;
    let c3 = c1 + 1.0;
    let v = u - 1.0;
    let e = 1.0 + c3 * v * v * v + c1 * v * v;
    return Pose(vec2<f32>(1.0 - e, 0.0) * params.amount / 100.0, vec2<f32>(1.0), 0.0);
""", 0.12, dict(speed=1.0, blur=35))

mo("flip-turn", "Flip Turn", "The picture turns over like a card, front to back and round again.",
   [P("speed", "Speed", 0.1, 3, 0.1, 0.5), P("hold", "Hold", 0, 80, 1, 30, "%", False)],
   """
    let ph = fract(t * params.speed);
    let hold = params.hold / 200.0;
    let u = clamp((ph - hold) / max(1.0 - 2.0 * hold, 0.05), 0.0, 1.0);
    let f = u * u * (3.0 - 2.0 * u);
    return Pose(vec2<f32>(0.0), vec2<f32>(cos(6.2831853 * f), 1.0), 0.0);
""", 0.3, dict(speed=1.0, blur=25))

mo("orbit-spin", "Orbit", "The picture travels in a circle without turning.",
   [P("amount", "Radius", 0, 30, 0.5, 6, "%"), SPEED()],
   """
    let a = 6.2831853 * t * params.speed;
    return Pose(vec2<f32>(cos(a), sin(a)) * params.amount / 100.0, vec2<f32>(1.0), 0.0);
""", 0.125)

mo("drift", "Drift", "A slow, wandering camera move: a pan, a rise and a breath of zoom.",
   [P("amount", "Distance", 0, 20, 0.5, 5, "%"), P("speed", "Speed", 0.05, 2, 0.05, 0.3), P("zoom", "Zoom", 100, 140, 1, 114, "%")],
   """
    let a = 6.2831853 * t * params.speed;
    return Pose(
        vec2<f32>(sin(a), cos(a * 0.7 + 1.0) * 0.6) * params.amount / 100.0,
        vec2<f32>(params.zoom / 100.0 + 0.03 * sin(a * 0.5)),
        sin(a * 0.6) * 1.2 * DEG,
    );
""", 0.9, dict(amount=10, blur=40, speed=0.4))

mo("zoom-whip", "Zoom Whip", "A burst of zoom on every beat that falls back to rest, streaked by motion blur.",
   [P("amount", "Burst", 0, 80, 1, 30, "%"), P("bpm", "Beats per min", 30, 240, 1, 100, None, False), P("decay", "Settle", 1, 12, 0.5, 5)],
   """
    let beat = 60.0 / max(params.bpm, 1.0);
    let ph = vx_mod(t, beat) / beat;
    return Pose(vec2<f32>(0.0), vec2<f32>(1.0 + params.amount / 100.0 * exp(-params.decay * ph)), 0.0);
""", 0.04, dict(blur=90))

mo("glitch-jump", "Glitch Jump", "The picture jumps out of place for a beat, then snaps back.",
   [P("amount", "Jump", 0, 25, 0.5, 8, "%"), P("speed", "Speed", 0.2, 4, 0.1, 1), P("chance", "Often", 5, 100, 1, 45, "%", False)],
   """
    let s = floor(t * params.speed * 8.0);
    let on = step(1.0 - params.chance / 100.0, vx_hash(vec2<f32>(s, 0.0)));
    let o = (vec2<f32>(vx_hash(vec2<f32>(s, 1.0)), vx_hash(vec2<f32>(s, 2.0))) - vec2<f32>(0.5)) * 2.0 * params.amount / 100.0;
    return Pose(o * on, vec2<f32>(1.0 + 0.1 * on * (vx_hash(vec2<f32>(s, 4.0)) - 0.5)), (vx_hash(vec2<f32>(s, 3.0)) - 0.5) * 6.0 * DEG * on);
""", 0.28, dict(chance=100))


def main():
    base.CARDS.update(CARD)
    for index, e in enumerate(MOTION):
        folder = PACKAGES / f"vexmotion.vx-{e['slug']}"
        folder.mkdir(parents=True, exist_ok=True)
        (folder / "effect.toml").write_text(write_toml(100 + index, e))
        (folder / "effect.wgsl").write_text(write_wgsl(e))
    print(f"wrote {len(MOTION)} motion packages")


if __name__ == "__main__":
    main()
