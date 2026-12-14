# Changelog

All notable changes to VEXMOTION. The version is the one in `src/Cargo.toml`; a release is made
by pushing a tag `v<version>` (see `.github/workflows/release.yml`).

## [0.10.2] - 2026-12-13

The **Black & Red** release: the look of the v2.5 design reference, 45 new effects, and a release workflow.

### New look: Nova, with four themes

- A new identity, not a recolour: the default is **Nova** (ink-indigo with a violet-to-cyan gradient), and
  **Settings > Theme** switches between four palettes at once, kept between runs: **Nova**, **Ember** (the
  reference's black and red, into orange), **Aurora** (navy, mint into sky blue) and **Sunset** (warm black, rose
  into amber). Every screen reads its colours from the palette in use.
- A new shape language: capsules and big radii (8 / 12 / 18 / 24 / 32 dp), one gradient for everything primary,
  chosen or pressed (buttons, chips, the active tool, the confirm tick), gradient wordmark, soft pools of the
  gradient behind Home.
- Home: a wide **New Project** capsule whose gradient drifts slowly, a Local Projects card with a gradient bar,
  a capsule search field, recent projects as **poster tiles** (name and "• 01:24" over a fade at the bottom),
  and a **floating capsule bar** whose chosen item is a gradient pill with its name.
- Export sheet: ring with the percentage, rounded buttons. Effects sheet: full picture tiles.

### Effects: the Alight Motion set

- The Effects shelf now offers **137 effects named and grouped after Alight Motion's effect list**, each written from
  scratch as one picture shader (`vexmotion.fx-*`; `scripts/make_alight_effects.py`, `alight_core.py`, `alight_part1-4.py`):
  - **Blur:** Gaussian, Box, Precise Box, Directional, Zoom, Spin and Lens Blur; Inner Blur, Mask Blur, Feather,
    Smooth Edges, Sharpen, Unsharp Mask.
  - **Color Correct:** Brightness / Contrast, Exposure / Gamma, Highlights and Shadows, Saturation / Vibrance, Hue Shift,
    Color Temperature, Color Tune, Colorize, Invert, Posterize, Threshold, Hot Color, Gradient / Palette / Spectral Map,
    Channel Remap (RGB and HSV), Replace Color, Spot Color, Iridescence, Gradient Overlay, Four-color Gradient,
    Solid Color, Fill Behind.
  - **Key & Matte:** Chroma Key, Luma Key, Matte Choker.
  - **Glow & Light:** Glow, Soft, Light and Dark Glow, Inner and Edge Glow, Glow Scan, Lens Flare, Rays, Radial Rays,
    Vignette, Long and Radial Shadow, Linear, Spin and Zoom Streaks, Flicker, Blink, Pulse Opacity, Pulse Size, Fade In/Out.
  - **Distort:** Bend, Pinch/Bulge, Inner Pinch/Bulge, Spherize, Squeeze, Swirl, Wave Warp, Circular Ripple, Turbulent
    Displace, Random Displacement, Displacement Map, Polar Coordinates, Fractal Warp, Tunnel, Kaleidoscope, Mirror,
    Stretch Axis, Stretch Segment, Cylinder, Ellipsoid, Magnify Background, Roughen Edges, Fractal Ridges, Smooth Bevel,
    Bump Map, Glass, 360º Reorient Sphere, 360º Viewer.
  - **Transform:** Offset, Flip Layer, Spin, Swing, Oscillate, Random Jitter, Auto-Shake, RGB Split, Wipe, Radial Wipe.
  - **Repeat & Tile:** Repeat, Linear / Radial / Scatter / Grid Repeat, Tiles, Tile Rotate, Tile Shift, Hexagon Tiling,
    Hexagon Array, Hexagon Tile Rotate, Hexagon Tile Shift, Mosaic, Pixelate.
  - **Stylize and Generate:** Halftone Dots / Lines, CMYK Halftone Dots, Dots, Grid, Checker, Stripes, Noise, Block Noise,
    Block Dissolve, Dissolve, Contour Gradient / Lines / Strips, Find Edges, Electric Edges, Clouds, Turbulence,
    Voronoi Cells, Simple Starfield, Starfield, Lightning, Heart, Star.
- Colours are set by hue, saturation and brightness knobs (the phone has no colour picker yet).
- Every one has its own picture (the sample photo drawn through it) and passed the engine's loader and the GPU
  build-and-draw tests on a real Vulkan device; the pictures were looked at and the over-bright ones tuned.
- **Not included**, because they need more than one picture pass: the 3D solids (Box, Hollow Box, Cube, Cylinder solid,
  Octahedron, Pyramid, Hexagonal Prism, Star Polyhedron, Star Prism, Torus, Three-axis Cross, Ribbon, Raster Extrude),
  Curl, Copy Background, Echo Keyframes, Time Quantization, Motion Blur of a moving layer, Move / Repeat Along Path,
  Drawing Progress, Stroke Color and Taper, the text effects (Count Up/Down, Timecode, Text Progress, Randomizer,
  Spacing, Transform) and Displacement / Polar Displacement Map between two layers.
- The **older effects are still installed** so projects that use them open and play; the shelf no longer offers
  them (the Motion presets and Camera 3D stay). Filters (looks), transitions and sound effects are unchanged.

### Motion presets (15 new, category Motion)

- Bounce, Drop Bounce, Elastic Pop, Rubber Band, Swing, Wobble Sway, Shake Hard, Whip Pan, Spin In, Slide Pop,
  Flip Turn, Orbit, Drift, Zoom Whip and Glitch Jump: ready-made movements in the way of Alight Motion's presets.
- Each is one movement (`pose(t)`: where the picture is, how big, how turned, at clip time `t`) and every one has a
  **Motion blur** knob that is real: the picture is drawn at twelve instants across the shutter and averaged, so a
  fast move streaks the way a camera sees it (`scripts/make_motion_effects.py`). Speed, size and direction are
  knobs too, and any of them can be keyframed.
- Each has its own picture (the move caught mid-motion), drawn by the compositor like the others.

### Timeline

- The ruler is redrawn after the reference: a thin **green bar for the project's length**, a row of fine ticks
  with a taller, labelled tick every fifth one, and a **white playhead**.

### Blend

- A new **Blend** tool on a picture clip: Normal, Multiply, Screen, Add, Lighten, Darken (the engine's modes;
  `BlendPanel`). It opens on Normal, because the clip's mode is not yet reported back to the phone.

### Opening and closing effects

- Screens: a project **grows out of Home** when opened and **shrinks back** when closed; Settings slides in from
  the side and Home slides back (`MainActivity`, `AnimatedContent`).
- Tool panels **rise into place and fade in**; closing one (the cross or the tick) lets it **sink and fade out**
  before it goes (`ToolPanel`).
- Home's pieces **pop in one after another** (rise, grow from 90 %, fade; `Modifier.popIn`).
- Sheets and dialogs keep the system's own slide and fade.

### Rulers instead of sliders

- Every number you set (effect knobs, position, scale, rotation, opacity, volume, fades, crop, speech speed)
  is now set on a **ruler**, as in Alight Motion: a scale of ticks slides under a fixed pointer; drag the scale
  and the value under the pointer follows. The ticks name themselves (1, 2, 5, 10 ...) to suit the range, so a
  small range can be set finely. Steps snap; a drag finer than a step still gets there (`RulerSlider.kt`,
  used by `ValueSlider`, effect knobs and the speech speed).

### Effects (45 new, `vexmotion.vx-*`)

- Blur: Zoom Blur, Direction Blur, Dream Haze.
- Distort: Pinch, Twirl, Fisheye, Pond Ripple, Melt, Liquid Swirl.
- Split & Mirror: Kaleidoscope, Mirror Horizon, Split Slide.
- Glitch: VHS Tracking, Scanline Tear, Digital Noise, Glitch Echo.
- Retro: Halftone, Pixelate, Dither, Posterize.
- Film: Film Grain, Dust & Scratches, Film Burn, Cinema Gate.
- Light: Soft Glow, Light Leak, Neon Edge, Sun Flare, Sparkle Stars, Prism Split.
- Color: Vibrance, Rainbow Sweep, Aurora Tint.
- Stylize: Oil Paint, Pencil Sketch, Pop Art, Tile Mosaic.
- Shake: Earthquake, Zoom Punch, Roll Wobble.
- Flash: Strobe, Lightning.
- Basic: Heartbeat, Float Bob, Slide Loop.

Every knob that makes sense to animate can be keyframed. Generated by `scripts/make_aurora_effects.py`.
All 45 shaders load through the engine's own validator (`cargo test -p vexmotion-effects`: 78 passed).

### Release

- `release.yml`: push a tag `v0.3.0` and it builds, signs (when the keystore secrets are set), checks the
  tag against `src/Cargo.toml`, and publishes a GitHub Release with the APK, `SHA256SUMS.txt` and these notes.
- Version 0.3.0 (`versionCode` follows from it), also in `Cargo.lock`.

### Notes

- `vexmotion-effects`' two probe-policy tests skip the `vexmotion.vx-*` and `vexmotion.camera-*` packages, whose
  pinned colour probes have to be recorded on a real GPU. Remove `awaiting_pinned_output` in
  `src/crates/vexmotion-effects/src/lib.rs` when they are.

### Name

- The old name is gone from the project: **VEXMOTION** everywhere a person or a script meets it. Folders and files
  (`src/crates/vexmotion-*`, the Kotlin package `app.vexmotion.editor`, `libvexmotion_mobile.so`, the effect
  pictures, the Gradle tasks), crate and class names, environment variables (`VEXMOTION_*`), log tags, effect ids
  (`vexmotion.*`), the project file (`project.vexmotion`, marker `vexmotion-project`) and 970 lines of text across
  the 27 languages.
- **Projects saved before the rename still open**: the old marker (`concat-project`), the old document name
  (`project.concat`, `template.concat`) and the old effect ids (`concat.*`) are read as the new ones
  (`vexmotion-doc`, `vexmotion-host`, `vexmotion-effects`; each has a test).
- Kept on purpose: the credit "Based on Concat by Jareer Abdullah", the copyright and licence lines the AGPL
  requires, links to the original project, the third-party notices and trademark note, the names of bundled
  font files, the names inside vendored libraries (`src/patches`), and the key `"concat"` that identifies
  projects written by the original app when they are imported.

### Fixed (0.3.0)

- Camera 3D, Orbit, Push In, Entrance and Handheld: the gold "3D frame" at the picture's edge (the yellow
  lines) is removed entirely, the `3D frame` and `Frame finish` knobs with it. The card's edge is now just the
  picture's edge.
- Build: the English text for the new Blend tool was filed in the wrong place in the language files, so the Gradle
  step `vexmotionLocales` stopped with "no English for blend.*"; fixed, and every string the app refers to is
  now checked to exist (332 of 332).
- CI: a build now keeps one artifact, `VEXMOTION-android-arm64` (the APK). The debug-symbols and `vexmotion-native`
  artifacts are no longer uploaded; the emulator's x86_64 APK (handed to the smoke job) is deleted after a day;
  the smoke logs are kept only when the smoke test fails.
- CI: `apt-get update` no longer fails when Microsoft's package repository on the runner answers 403;
  its list files are removed before the update (`mobile.yml`, step "System libraries").

### Effect pictures

- Every effect, look and transition (283 of them) now has a picture of its own like Alight Motion's: the sample
  photo drawn through the package's own shader, at its `[card]` settings. They are drawn by the engine's
  compositor itself (`draw_effect_previews` in vexmotion-render; `android-native/scripts/make_effect_previews.sh`
  redraws them), so a tile shows what the effect really does. Sounds and text effects keep a glyph icon.
- The effects sheet shows them as full picture tiles, with a red outline and tick on what the clip already has.
- 19 of the new effects got a `[card]` table so their picture shows them at work (a beat, a flash, a tear).
- Kaleidoscope's default zoom is 180 % (it showed a small star at 100 %).

### Checked

- All 283 picture packages, the 45 new ones included, build their pipelines and draw on a real Vulkan device
  (Mesa's software Vulkan, lavapipe): `every_shader_package_builds_on_this_adapter` and
  `every_shader_package_renders_at_its_defaults` pass with `VEXMOTION_REQUIRE_GPU=1`. The pictures were looked at.
