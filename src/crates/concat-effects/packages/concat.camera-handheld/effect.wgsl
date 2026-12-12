// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

// Handheld Camera: see effect.toml.

struct Params { amount: f32, speed: f32, persp: f32 }

const TAU: f32 = 6.28318531;
const DEG: f32 = 0.017453293;

// A vector turned the way the picture is turned: rolled about the view
// axis, then pitched about the horizontal one, then yawed about the
// vertical one. Positive yaw takes the right edge away from the camera,
// positive pitch the top edge.
fn orient(v: vec3<f32>, yaw: f32, pitch: f32, roll: f32) -> vec3<f32> {
    let cr = cos(roll);
    let sr = sin(roll);
    let a = vec3<f32>(v.x * cr - v.y * sr, v.x * sr + v.y * cr, v.z);
    let cp = cos(pitch);
    let sp = sin(pitch);
    let b = vec3<f32>(a.x, a.y * cp + a.z * sp, -a.y * sp + a.z * cp);
    let cy = cos(yaw);
    let sy = sin(yaw);
    return vec3<f32>(b.x * cy - b.z * sy, b.y, b.x * sy + b.z * cy);
}

// The picture as a flat card hanging in space and seen by a camera: each
// output pixel's ray is carried back to where it meets the card, and the
// picture is read there. Nothing turned, `persp` aside, is the picture as
// it was. `persp` is 0..100 (flat to steep), `zoom` a factor, `pan` the card's
// shift as a share of the frame's height (both axes). Beyond the card the
// layer is clear, so what lies under it shows; its edge is softened by a
// pixel so a turned card does not shimmer.
fn camera_view(uv: vec2<f32>, yaw: f32, pitch: f32, roll: f32, persp: f32, zoom: f32, pan: vec2<f32>) -> vec4<f32> {
    let aspect = frame.size.x / max(frame.size.y, 1.0);
    let dist = 10.0 * pow(0.1, clamp(persp, 0.0, 100.0) / 100.0);
    let ray = vec3<f32>((uv.x - 0.5) * aspect, uv.y - 0.5, dist);
    let ex = orient(vec3<f32>(1.0, 0.0, 0.0), yaw, pitch, roll);
    let ey = orient(vec3<f32>(0.0, 1.0, 0.0), yaw, pitch, roll);
    let n = cross(ex, ey);
    let centre = vec3<f32>(pan.x * aspect, pan.y, dist);
    let facing = dot(n, ray);
    if (abs(facing) < 0.00001) {
        return vec4<f32>(0.0);
    }
    let t = dot(n, centre) / facing;
    if (t <= 0.0) {
        return vec4<f32>(0.0);
    }
    let hit = ray * t - centre;
    let z = max(zoom, 0.05);
    let at = vec2<f32>(dot(hit, ex) / aspect, dot(hit, ey)) / z + vec2<f32>(0.5);
    let pixel = t / (max(frame.size.y, 1.0) * z);
    let edge = min(min(at.x, 1.0 - at.x) * aspect, min(at.y, 1.0 - at.y));
    let cover = clamp(edge / pixel + 0.5, 0.0, 1.0);
    if (cover <= 0.0) {
        return vec4<f32>(0.0);
    }
    let c = sample_premultiplied(clamp(at, vec2<f32>(0.0), vec2<f32>(1.0)));
    var rgb = c.rgb / max(c.a, 0.000001);
    var alpha = c.a;
    return vec4<f32>(rgb, alpha * cover);
}

fn effect(uv: vec2<f32>) -> vec4<f32> {
    let t = max(frame.clip_time, 0.0) * params.speed;
    let a = params.amount * DEG;
    let yaw = a * (0.6 * sin(t * 1.7) + 0.4 * sin(t * 2.9 + 1.3));
    let pitch = a * (0.6 * sin(t * 1.3 + 0.7) + 0.4 * sin(t * 3.3));
    let roll = a * 0.5 * sin(t * 1.1 + 2.0);
    return camera_view(uv, yaw, pitch, roll, params.persp, 1.0 + params.amount * 0.025, vec2<f32>(0.0));
}
