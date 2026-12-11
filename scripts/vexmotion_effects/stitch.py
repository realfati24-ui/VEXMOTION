import re, sys, subprocess, pathlib, tomllib
ROOT = pathlib.Path('/home/claude/work/Concat-main/src/crates/concat-effects')
src = (ROOT/'src/shader.rs').read_text()
def const(name):
    m = re.search(r'const %s: &str = r#"(.*?)"#;' % name, src, re.S)
    assert m, name
    return m.group(1)
C = {n: const(n) for n in """EFFECT_HEAD EFFECT_SAMPLE_LINEAR EFFECT_SAMPLE_DISPLAY EFFECT_SAMPLE_LOG EFFECT_SAMPLE_PREMULTIPLIED
TRANSITION_HEAD TRANSITION_SAMPLE_LINEAR BASICS DISPLAY_LIBRARY FORMAT2_BASICS LINEAR_LIBRARY VERTEX
EFFECT_FRAGMENT_LINEAR EFFECT_FRAGMENT_DISPLAY EFFECT_FRAGMENT_LOG TRANSITION_FRAGMENT_LINEAR""".split()}
def host(kind, space):
    if kind == 'transition':
        head, samp, frag = C['TRANSITION_HEAD'], C['TRANSITION_SAMPLE_LINEAR'], C['TRANSITION_FRAGMENT_LINEAR']; lib=[C['FORMAT2_BASICS'],C['LINEAR_LIBRARY']]; reading=''
    else:
        head = C['EFFECT_HEAD']
        samp = {'linear':C['EFFECT_SAMPLE_LINEAR'],'display':C['EFFECT_SAMPLE_DISPLAY'],'log':C['EFFECT_SAMPLE_LOG']}[space]
        frag = {'linear':C['EFFECT_FRAGMENT_LINEAR'],'display':C['EFFECT_FRAGMENT_DISPLAY'],'log':C['EFFECT_FRAGMENT_LOG']}[space]
        lib = [C['FORMAT2_BASICS'], C['DISPLAY_LIBRARY'] if space=='display' else C['LINEAR_LIBRARY']]
        reading = C['EFFECT_SAMPLE_PREMULTIPLIED']
    return head+samp+reading+C['BASICS']+''.join(lib)+C['VERTEX']+frag
def stitch(pkg):
    d = ROOT/'packages'/pkg
    man = tomllib.loads((d/'effect.toml').read_text())
    kind = man['effect']['kind']
    body = (d/('effect.wgsl')).read_text() if (d/'effect.wgsl').exists() else None
    if body is None: return None, 'noshader'
    space = (man.get('wgsl') or {}).get('space','linear')
    passes = (man.get('wgsl') or {}).get('pass', [])
    h = host('transition' if kind=='transition' else 'effect', space)
    extra=''
    for p in passes:
        t=p['target']
        extra += f"\n// pass {t}\n"  # pass hosts not replicated; multi-pass packages are skipped
    if passes: return None, 'multipass'
    out = ''
    if not re.search(r'struct\s+Params', body): out += 'struct Params { _unused: f32 }\n'
    out += body + '\n' + h
    # align_params
    m = re.search(r'^[ \t]*struct\s+Params\s*\{', out, re.M)
    if m:
        i = m.end()
        first = out[i:out.find(':', i)]
        if '@align' not in first: out = out[:i] + ' @align(16)' + out[i:]
    return out, None
if __name__ == '__main__':
    pk = sys.argv[1:] or sorted(p.name for p in (ROOT/'packages').iterdir())
    bad = 0
    for p in pk:
        s, why = stitch(p)
        if s is None: 
            print('SKIP', p, why); continue
        f = pathlib.Path('/tmp/stitched')/f'{p}.wgsl'; f.parent.mkdir(exist_ok=True); f.write_text(s)
        r = subprocess.run(['/tmp/nagacheck/target/release/nagacheck', str(f)], capture_output=True, text=True)
        if r.returncode: bad += 1; print('FAIL', p); print(r.stderr[:1500])
        else: print('ok  ', p)
    print('failures:', bad)
