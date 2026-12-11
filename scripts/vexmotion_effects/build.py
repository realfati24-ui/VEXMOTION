import sys, subprocess, pathlib, importlib, math, tomllib
sys.path.insert(0, '/home/claude/work/gen')
sys.path.insert(0, '/tmp')
import lib
import stitch as S
import render as R

INPUT = (0.8, 0.5, 0.3, 1.0)
TO = (0.05, 0.15, 0.4, 1.0)
PROGRESS = 0.37

NOTE = ("# Pinned by drawing the shader once on a software Vulkan device (Mesa lavapipe) with the\n"
        "# picture of one colour below, at the start of a clip. Colours are in the working space:\n"
        "# linear light, 1.0 the white of an SDR picture. Re-pin on a real GPU if a value drifts.\n\n")


def fmt(v):
    out = []
    for x in v:
        x = float(x)
        out.append('0' if abs(x) < 1e-7 else ('%.6g' % x))
    return '[' + ', '.join(out) + ']'


def check_shader(pkg_id):
    s, why = S.stitch(pkg_id)
    if s is None:
        return None
    f = pathlib.Path('/tmp/stitched') / f'{pkg_id}.wgsl'
    f.parent.mkdir(exist_ok=True)
    f.write_text(s)
    r = subprocess.run(['/tmp/nagacheck/target/release/nagacheck', str(f)], capture_output=True, text=True)
    return r.stderr if r.returncode else ''


def probes_for(pkg_id, kind, has_params):
    out = [NOTE]
    cases = [('default', 'default')]
    if has_params:
        cases += [('minimum', 'min'), ('maximum', 'max')]
    for name, at in cases:
        if kind == 'transition':
            img = R.render(pkg_id, at=at, input=INPUT, to=TO, progress=PROGRESS)
        else:
            img = R.render(pkg_id, at=at, input=INPUT)
        px = img[4, 4]
        if not all(math.isfinite(float(x)) for x in px):
            raise RuntimeError(f'{pkg_id} {name}: not finite {px}')
        out.append('[[probe]]\n')
        out.append(f'name = "{name}"\n')
        if at != 'default':
            out.append(f'at = "{at}"\n')
        out.append(f'input = {fmt(INPUT)}\n')
        if kind == 'transition':
            out.append(f'to = {fmt(TO)}\nprogress = {PROGRESS}\n')
        out.append(f'expect = {fmt(px)}\n\n')
    return ''.join(out).rstrip('\n') + '\n'


def build(mods):
    bad = 0
    pkgs = []
    for m in mods:
        pkgs += importlib.import_module(m).PACKS
    ids = [p['id'] for p in pkgs]
    assert len(ids) == len(set(ids)), 'duplicate ids'
    for p in pkgs:
        d = lib.emit(p)
        err = check_shader(p['id'])
        if err:
            bad += 1
            print('SHADER FAIL', p['id'])
            print(err[:1800])
            continue
        try:
            man = tomllib.loads((d / 'effect.toml').read_text())
            fx = probes_for(p['id'], p['kind'], bool(p.get('params')))
            (d / 'fixtures.toml').write_text(fx)
            print('ok  ', p['id'])
        except Exception as e:
            bad += 1
            print('RENDER FAIL', p['id'], repr(e)[:600])
    print('failures:', bad, 'of', len(pkgs))
    return bad


if __name__ == '__main__':
    sys.exit(1 if build(sys.argv[1:]) else 0)
