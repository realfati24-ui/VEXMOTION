#!/usr/bin/env python3
# SPDX-License-Identifier: AGPL-3.0-or-later
# SPDX-FileCopyrightText: 2026 Jareer Abdullah
"""Writes the effect set modelled on Alight Motion's effects, `vexmotion.fx-*`,
into src/crates/vexmotion-effects/packages/. Each effect is written from
scratch as one picture shader; see alight_core.py and alight_part*.py.

    python3 scripts/make_alight_effects.py
"""
import make_aurora_effects as base
import alight_core
import alight_part1, alight_part2, alight_part3, alight_part4  # noqa: F401  (they register their effects)
from alight_core import EFFECTS, CARDS, PACKAGES, write_toml, write_wgsl


def main():
    assert len({e["slug"] for e in EFFECTS}) == len(EFFECTS), "duplicate slug"
    base.CARDS.update(CARDS)
    for index, e in enumerate(EFFECTS):
        folder = PACKAGES / f"vexmotion.fx-{e['slug']}"
        folder.mkdir(parents=True, exist_ok=True)
        (folder / "effect.toml").write_text(write_toml(300 + index, e))
        (folder / "effect.wgsl").write_text(write_wgsl(e))
    print(f"wrote {len(EFFECTS)} effects")


if __name__ == "__main__":
    main()
