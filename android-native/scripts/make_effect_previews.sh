#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
# SPDX-FileCopyrightText: 2026 Jareer Abdullah
#
# Draws the picture of every effect, look and transition - the sample photo
# through the package's own shader, at its [card] settings - and writes them
# as the pkg_<id>.webp pictures the phone app's effect shelves show.
#
# It runs the engine's own compositor (the `draw_effect_previews` test in
# vexmotion-render), so what a tile shows is what the effect does. It needs a
# Vulkan driver: a GPU, or the software one (Ubuntu: mesa-vulkan-drivers).
#
#   android-native/scripts/make_effect_previews.sh
#
# Sounds and text effects keep the glyph icons of make_package_icons.py;
# run that first, so this overwrites only what has a picture.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
WORK="$(mktemp -d)"
OUT="$ROOT/android-native/app/src/main/res/drawable-nodpi"

python3 - "$ROOT" "$WORK" <<'PY'
import sys
from PIL import Image
root, work = sys.argv[1:3]
im = Image.open(f"{root}/src/crates/vexmotion-host/assets/card-still.jpg").convert("RGBA").resize((360, 360), Image.LANCZOS)
open(f"{work}/still.rgba", "wb").write(im.tobytes())
PY

export VEXMOTION_REQUIRE_GPU=1
export VEXMOTION_PREVIEW_STILL="$WORK/still.rgba"
export VEXMOTION_PREVIEW_OUT="$WORK/previews"
( cd "$ROOT/src" && cargo test -p vexmotion-render --lib draw_effect_previews -- --ignored --nocapture )

python3 - "$WORK/previews" "$OUT" <<'PY'
import glob, os, re, sys
from PIL import Image
src, out = sys.argv[1:3]
count = 0
for f in sorted(glob.glob(f"{src}/*.rgba")):
    pid = os.path.basename(f)[:-5]
    slug = "pkg_" + re.sub(r"[^a-z0-9]+", "_", pid.lower()).strip("_")
    im = Image.frombytes("RGBA", (360, 360), open(f, "rb").read()).convert("RGB").resize((240, 240), Image.LANCZOS)
    im.save(f"{out}/{slug}.webp", quality=80, method=6)
    count += 1
print(count, "previews written to", out)
PY
rm -rf "$WORK"
