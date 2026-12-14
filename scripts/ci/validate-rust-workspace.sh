#!/usr/bin/env bash
# Fail early when GitHub Actions checks out an older/different Rust workspace.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
MANIFEST="$ROOT/src/Cargo.toml"

if [[ ! -f "$MANIFEST" ]]; then
  echo "::error::VEXMOTION workspace manifest not found: $MANIFEST"
  exit 1
fi

cd "$ROOT/src"
# Workspace membership is explicit in src/Cargo.toml. Legacy Concat folders
# may remain in an incremental checkout, but are not Cargo workspace members.

cargo metadata --format-version 1 --no-deps > "$RUNNER_TEMP/vexmotion-cargo-metadata.json"
python3 - "$RUNNER_TEMP/vexmotion-cargo-metadata.json" <<'PYTHON'
import json, sys
with open(sys.argv[1], encoding="utf-8") as f:
    metadata = json.load(f)
names = {package["name"] for package in metadata["packages"]}
required = {"vexmotion-core", "vexmotion-api", "vexmotion-mobile"}
missing = sorted(required - names)
if missing:
    raise SystemExit("::error::Incomplete VEXMOTION workspace; missing crates: " + ", ".join(missing))
print("Validated VEXMOTION workspace crates:", ", ".join(sorted(required)))
PYTHON
