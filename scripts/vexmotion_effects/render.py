import re, struct, sys, pathlib, tomllib
import numpy as np, wgpu
sys.path.insert(0, '/tmp')
import stitch as S

_adapter = wgpu.gpu.request_adapter_sync(power_preference="low-power")
_device = _adapter.request_device_sync()

def manifest(pkg):
    return tomllib.loads((S.ROOT/'packages'/pkg/'effect.toml').read_text())

def param_values(man, at='default', overrides=None):
    vals = {}
    for p in man.get('param', []):
        if p.get('type') in (None, 'number', 'enum', 'toggle', 'bool') or True:
            k = p['key']
            if 'default' not in p: continue
            v = p['default']
            if at == 'min': v = p['min']
            if at == 'max': v = p['max']
            vals[k] = float(v)
    vals.update(overrides or {})
    return vals

def f16(arr): return np.asarray(arr, dtype=np.float16)

def tex2d(w, h, rgba):
    d = _device
    t = d.create_texture(size=(w, h, 1), format="rgba16float",
        usage=wgpu.TextureUsage.TEXTURE_BINDING | wgpu.TextureUsage.COPY_DST | wgpu.TextureUsage.RENDER_ATTACHMENT)
    data = np.tile(f16(rgba), (h, w, 1)) if np.ndim(rgba) == 1 else f16(rgba)
    d.queue.write_texture({"texture": t}, data.tobytes(), {"bytes_per_row": w*8, "rows_per_image": h}, (w, h, 1))
    return t

def render(pkg, at='default', overrides=None, input=(0.18,0.18,0.18,1), to=None, progress=None,
           intensity=1.0, time=0.0, clip_time=0.0, size=8, picture=None, w=None, h=None):
    W = w or size
    H = h or size
    man = manifest(pkg); kind = man['effect']['kind']
    src, why = S.stitch(pkg)
    if src is None: raise RuntimeError(why)
    vals = param_values(man, at, overrides)
    # Params layout: every field f32, in declaration order
    m = re.search(r'struct\s+Params\s*\{(.*?)\}', src, re.S)
    fields = [f.strip() for f in m.group(1).replace('@align(16)','').split(',') if f.strip()]
    names = []
    for f in fields:
        n, t = [x.strip() for x in f.split(':')]
        assert t == 'f32', f'{pkg}: Params.{n} is {t}'
        names.append(n)
    buf = [vals.get(n, 0.0) for n in names]
    pad = (-len(buf)) % 4
    pbytes = struct.pack('<%df' % (len(buf)+pad), *(buf+[0.0]*pad))
    d = _device
    module = d.create_shader_module(code=src)
    sampler = d.create_sampler(mag_filter="linear", min_filter="linear", address_mode_u="clamp-to-edge", address_mode_v="clamp-to-edge")
    lut = d.create_texture(size=(2,2,2), dimension="3d", format="rgba16float",
        usage=wgpu.TextureUsage.TEXTURE_BINDING | wgpu.TextureUsage.COPY_DST)
    cells = np.zeros((2,2,2,4), np.float16)
    for z in range(2):
        for y in range(2):
            for x in range(2): cells[z,y,x] = [x,y,z,1]
    d.queue.write_texture({"texture": lut}, cells.tobytes(), {"bytes_per_row": 16, "rows_per_image": 2}, (2,2,2))
    if kind == 'transition':
        fb = struct.pack('<2f f f', W, H, time, progress or 0.0)
    else:
                fb = struct.pack('<2f f f f 3f', W, H, time, intensity, clip_time, 0,0,0)
    fbuf = d.create_buffer_with_data(data=fb, usage=wgpu.BufferUsage.UNIFORM)
    pbuf = d.create_buffer_with_data(data=pbytes, usage=wgpu.BufferUsage.UNIFORM)
    if picture is not None:
        t0 = tex2d(W, H, picture)
    else:
        t0 = tex2d(W, H, list(input))
    entries0 = []
    if kind == 'transition':
        t1 = tex2d(W, H, list(to)) if np.ndim(to) == 1 else tex2d(W, H, to)
        g0 = [(0, t0.create_view()), (1, sampler), (2, t1.create_view()), (3, sampler)]
    else:
        g0 = [(0, t0.create_view()), (1, sampler)]
    g1 = [(0, {"buffer": fbuf, "offset": 0, "size": fbuf.size}), (1, {"buffer": pbuf, "offset": 0, "size": pbuf.size})]
    g2 = [(0, lut.create_view(dimension="3d")), (1, sampler)]
    reveal = tex2d(1, 1, [0,0,0,0])
    g3 = [(0, reveal.create_view()), (1, sampler)]
    V = wgpu.ShaderStage.FRAGMENT
    def tex_e(b, dim="2d"):
        return {"binding": b, "visibility": V, "texture": {"sample_type": "float", "view_dimension": dim}}
    def smp_e(b):
        return {"binding": b, "visibility": V, "sampler": {"type": "filtering"}}
    def uni_e(b):
        return {"binding": b, "visibility": V, "buffer": {"type": "uniform"}}
    if kind == 'transition':
        l0 = [tex_e(0), smp_e(1), tex_e(2), smp_e(3)]
    else:
        l0 = [tex_e(0), smp_e(1)]
    layouts = [d.create_bind_group_layout(entries=l0),
               d.create_bind_group_layout(entries=[uni_e(0), uni_e(1)]),
               d.create_bind_group_layout(entries=[tex_e(0, "3d"), smp_e(1)])]
    if kind != 'transition':
        layouts.append(d.create_bind_group_layout(entries=[tex_e(0), smp_e(1)]))
    pl = d.create_pipeline_layout(bind_group_layouts=layouts)
    pipe = d.create_render_pipeline(layout=pl,
        vertex={"module": module, "entry_point": "vs_main"},
        fragment={"module": module, "entry_point": "fs_main", "targets": [{"format": "rgba16float"}]},
        primitive={"topology": "triangle-list"})
    used = [g0, g1, g2] + ([g3] if kind != 'transition' else [])
    out = d.create_texture(size=(W,H,1), format="rgba16float", usage=wgpu.TextureUsage.RENDER_ATTACHMENT | wgpu.TextureUsage.COPY_SRC)
    enc = d.create_command_encoder()
    rp = enc.begin_render_pass(color_attachments=[{"view": out.create_view(), "load_op": "clear", "store_op": "store", "clear_value": (0,0,0,0)}])
    rp.set_pipeline(pipe)
    for gi, ents in enumerate(used):
        bg = d.create_bind_group(layout=layouts[gi], entries=[{"binding": b, "resource": r} for b, r in ents])
        rp.set_bind_group(gi, bg)
    rp.draw(3, 1, 0, 0)
    rp.end()
    bpr = ((W*8 + 255)//256)*256
    rb = d.create_buffer(size=bpr*H, usage=wgpu.BufferUsage.COPY_DST | wgpu.BufferUsage.MAP_READ)
    enc.copy_texture_to_buffer({"texture": out}, {"buffer": rb, "bytes_per_row": bpr, "rows_per_image": H}, (W,H,1))
    d.queue.submit([enc.finish()])
    rb.map_sync(wgpu.MapMode.READ)
    raw = np.frombuffer(rb.read_mapped(), dtype=np.uint8).copy(); rb.unmap()
    img = np.zeros((H,W,4), np.float32)
    for y in range(H):
        row = raw[y*bpr:y*bpr+W*8].view(np.float16).reshape(W,4)
        img[y] = row.astype(np.float32)
    return img

if __name__ == '__main__':
    img = render('concat.film-grain', input=(0.18,0.18,0.18,1))
    print('film-grain default grey (4,4):', img[4,4], ' pinned 0.166379')
    img = render('concat.film-grain', at='max', input=(4,1,0.05,1))
    print('film-grain max highlight (4,4):', img[4,4], ' pinned 3.07411 0.768527 0.038417')
    img = render('concat.zoom-blur-transition', input=(0.8,0.5,0.3,1), to=(0.05,0.15,0.4,1), progress=0.37)
    print('zoom-blur transition:', img[4,4], ' pinned 0.7998 0.5 0.30005')
