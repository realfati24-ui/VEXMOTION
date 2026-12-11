Generator and checker for the phase 3i packages (see VEXMOTION.md).
`pack_*.py` hold the packages; `build.py` writes them, validates each stitched shader with naga 30.0.1
(`stitch.py` rebuilds the host's wrapper from `shader.rs`) and pins probes by drawing on a software Vulkan device
(`render.py`: Mesa lavapipe + the `wgpu` Python package). Paths inside are absolute to the author's sandbox; edit them.
