import sys, pathlib
sys.path.insert(0,'/home/claude/work/gen'); sys.path.insert(0,'/tmp')
import build, tomllib
root = build.S.ROOT/'packages'
n=0
for d in sorted(root.iterdir()):
    if not (d.name.startswith('concat.camera-') or d.name.startswith('concat.vx-')): continue
    if (d/'fixtures.toml').exists(): continue
    man = tomllib.loads((d/'effect.toml').read_text())
    fx = build.probes_for(d.name, man['effect']['kind'], bool(man.get('param')))
    (d/'fixtures.toml').write_text(fx); n+=1; print('pinned', d.name)
print(n)
