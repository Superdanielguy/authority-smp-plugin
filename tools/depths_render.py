"""
Renders maps of a generated Depths world from its region files (used by CI to preview the terrain):
top-down surface, biomes, a vertical slice and horizontal slices, plus ore/biome stats.
Usage: python3 depths_render.py <region dir> <out dir>
"""
import os, sys, struct, zlib, math, glob, collections, hashlib
import numpy as np
from PIL import Image

import sys as _s
MIN_Y, TOP = (int(_s.argv[3]), int(_s.argv[4])) if len(_s.argv) > 4 else (-512, -64)
SLICE_TOP = int(_s.argv[5]) if len(_s.argv) > 5 else TOP
BIOME_Y = int(_s.argv[6]) if len(_s.argv) > 6 else None


# ---------------------------------------------------------------- NBT
def nbt(buf):
    pos = [0]

    def rd(n):
        b = buf[pos[0]:pos[0] + n]; pos[0] += n; return b

    def payload(t):
        if t == 1: return struct.unpack('>b', rd(1))[0]
        if t == 2: return struct.unpack('>h', rd(2))[0]
        if t == 3: return struct.unpack('>i', rd(4))[0]
        if t == 4: return struct.unpack('>q', rd(8))[0]
        if t == 5: return struct.unpack('>f', rd(4))[0]
        if t == 6: return struct.unpack('>d', rd(8))[0]
        if t == 7: n = struct.unpack('>i', rd(4))[0]; return rd(n)
        if t == 8: n = struct.unpack('>H', rd(2))[0]; return rd(n).decode('utf-8', 'replace')
        if t == 9:
            et = rd(1)[0]; n = struct.unpack('>i', rd(4))[0]
            return [payload(et) for _ in range(n)]
        if t == 10:
            d = {}
            while True:
                tt = rd(1)[0]
                if tt == 0: return d
                nl = struct.unpack('>H', rd(2))[0]; name = rd(nl).decode('utf-8', 'replace')
                d[name] = payload(tt)
        if t == 11: n = struct.unpack('>i', rd(4))[0]; return list(struct.unpack('>%di' % n, rd(4 * n)))
        if t == 12: n = struct.unpack('>i', rd(4))[0]; return list(struct.unpack('>%dq' % n, rd(8 * n)))
        raise ValueError(t)

    t = rd(1)[0]; nl = struct.unpack('>H', rd(2))[0]; rd(nl)
    return payload(t)


def unpack(longs, bits, count):
    per = 64 // bits; mask = np.uint64((1 << bits) - 1)
    arr = np.array(longs, dtype=np.int64).view(np.uint64)
    i = np.arange(count)
    v = arr[i // per]
    return ((v >> ((i % per) * bits).astype(np.uint64)) & mask).astype(np.int32)


def chunks(region_dir):
    for f in glob.glob(os.path.join(region_dir, '*.mca')):
        data = open(f, 'rb').read()
        if len(data) < 8192: continue
        for i in range(1024):
            off = int.from_bytes(data[i * 4:i * 4 + 3], 'big'); sc = data[i * 4 + 3]
            if off == 0: continue
            p = off * 4096
            ln = struct.unpack('>i', data[p:p + 4])[0]; comp = data[p + 4]
            raw = data[p + 5:p + 4 + ln]
            if comp == 2: raw = zlib.decompress(raw)
            elif comp == 1:
                import gzip; raw = gzip.decompress(raw)
            else: continue
            yield nbt(raw)


# ---------------------------------------------------------------- colours
COL = {
    'air': None, 'cave_air': None, 'void_air': None,
    'deepslate': (62, 62, 68), 'blackstone': (38, 32, 40), 'bedrock': (20, 20, 20), 'lava': (230, 100, 20),
    'tuff': (100, 102, 92), 'gravel': (120, 114, 110), 'pale_moss_block': (150, 155, 145), 'grass_block': (80, 90, 78),
    'dirt': (100, 72, 50), 'snow_block': (235, 240, 245), 'powder_snow': (250, 250, 255), 'packed_ice': (140, 175, 230),
    'ice': (160, 200, 250), 'blue_ice': (110, 160, 240), 'snow': (245, 245, 250), 'soul_soil': (75, 57, 46), 'soul_sand': (85, 65, 52),
    'bone_block': (225, 220, 200), 'crimson_nylium': (140, 25, 30), 'netherrack': (110, 45, 45), 'mycelium': (110, 95, 110),
    'basalt': (75, 75, 80), 'smooth_basalt': (55, 55, 60), 'sculk': (10, 40, 50), 'dripstone_block': (130, 105, 85),
    'pointed_dripstone': (150, 120, 100), 'crying_obsidian': (90, 30, 160), 'pale_oak_log': (170, 160, 150),
    'pale_oak_leaves': (120, 125, 118), 'brown_mushroom_block': (150, 110, 80), 'red_mushroom_block': (190, 40, 40),
    'mushroom_stem': (210, 200, 180), 'weeping_vines': (150, 20, 20), 'crimson_stem': (120, 40, 60), 'nether_wart_block': (130, 10, 10),
    'shroomlight': (250, 170, 80), 'glow_lichen': (110, 160, 130), 'soul_fire': (60, 220, 230), 'fire': (250, 150, 40),
    'magma_block': (160, 60, 20), 'water': (40, 60, 160), 'obsidian': (20, 15, 30), 'calcite': (220, 220, 215),
}


def colour(name):
    n = name.split(':')[-1]
    if n in COL: return COL[n]
    h = hashlib.md5(n.encode()).digest()
    return (60 + h[0] % 120, 60 + h[1] % 120, 60 + h[2] % 120)


ORE_STATES = {  # mushroom stem faces (north, east, south) that mark the ores
    ('false', 'true', 'true', 'true'): 'palladium', ('false', 'false', 'true', 'true'): 'mythril', ('false', 'false', 'false', 'true'): 'adamantine'}
ORE_COL = {'palladium': (240, 200, 120), 'mythril': (80, 220, 255), 'adamantine': (255, 30, 60)}


def state_name(entry):
    n = entry.get('Name', 'minecraft:air')
    if n.endswith('mushroom_stem'):
        p = entry.get('Properties', {})
        if p.get('up') == 'true' and p.get('down') == 'true':
            k = (p.get('north'), p.get('east'), p.get('south'), p.get('west'))
            if k in ORE_STATES: return 'ore:' + ORE_STATES[k]
    return n


def main(region_dir, out):
    os.makedirs(out, exist_ok=True)
    cols = {}
    biomes_at = {}
    ores = collections.Counter(); ore_y = collections.defaultdict(list)
    for c in chunks(region_dir):
        st = c.get('Status', '')
        if 'full' not in st: continue
        cx, cz = c['xPos'], c['zPos']
        col = np.full((16, 16, SLICE_TOP - MIN_Y), '', dtype=object)
        bio = {}
        for s in c.get('sections', []):
            sy = s['Y']
            if sy * 16 < MIN_Y or sy * 16 >= SLICE_TOP: continue
            bs = s.get('block_states')
            if bs:
                pal = [state_name(e) for e in bs['palette']]
                if 'data' in bs:
                    bits = max(4, math.ceil(math.log2(len(pal))))
                    idx = unpack(bs['data'], bits, 4096)
                else:
                    idx = np.zeros(4096, dtype=np.int32)
                arr = np.array(pal, dtype=object)[idx].reshape(16, 16, 16)  # y z x
                col[:, :, sy * 16 - MIN_Y:sy * 16 - MIN_Y + 16] = np.transpose(arr, (2, 1, 0))  # x z y
            b = s.get('biomes')
            if b:
                bp = b['palette']
                if 'data' in b:
                    bits = max(1, math.ceil(math.log2(len(bp))))
                    bi = unpack(b['data'], bits, 64)
                else:
                    bi = np.zeros(64, dtype=np.int32)
                bio[sy] = (bp, bi)
        cols[(cx, cz)] = col
        biomes_at[(cx, cz)] = bio
        for name, n in collections.Counter(col.flatten()).items():
            if name.startswith('ore:'):
                ores[name] += n
        for o in ('ore:palladium', 'ore:mythril', 'ore:adamantine'):
            ys = np.argwhere(col == o)
            for v in ys: ore_y[o].append(int(v[2]) + MIN_Y)
    if not cols:
        print('no chunks'); return
    xs = [k[0] for k in cols]; zs = [k[1] for k in cols]
    x0, x1, z0, z1 = min(xs), max(xs), min(zs), max(zs)
    W, H = (x1 - x0 + 1) * 16, (z1 - z0 + 1) * 16
    top = np.zeros((H, W, 3), np.uint8); bmap = np.zeros((H, W, 3), np.uint8)
    heights = np.full((H, W), MIN_Y)
    surf_biomes = collections.Counter()
    bcol = {}
    for (cx, cz), col in cols.items():
        for x in range(16):
            for z in range(16):
                colm = col[x, z]
                y = len(colm) - 1
                while y >= 0 and (colm[y] in ('', 'minecraft:air', 'minecraft:cave_air', 'minecraft:void_air')): y -= 1
                X, Z = (cx - x0) * 16 + x, (cz - z0) * 16 + z
                if y < 0: continue
                n = colm[y]
                c = ORE_COL[n[4:]] if n.startswith('ore:') else colour(n)
                heights[Z, X] = y + MIN_Y
                top[Z, X] = c
                bio = biomes_at[(cx, cz)]
                if BIOME_Y is not None: y = BIOME_Y - MIN_Y
                sy = (y + MIN_Y) // 16
                if sy in bio:
                    bp, bi = bio[sy]
                    ly = ((y + MIN_Y) - sy * 16) // 4
                    b = bp[bi[ly * 16 + (z // 4) * 4 + x // 4]]
                    surf_biomes[b] += 1
                    if b not in bcol:
                        h = hashlib.md5(b.encode()).digest(); bcol[b] = (h[0], h[1], h[2])
                    bmap[Z, X] = bcol[b]
    # hill shading
    gy, gx = np.gradient(heights.astype(float))
    shade = np.clip(1.0 + (-gx - gy) * 0.08, 0.45, 1.5)[..., None]
    hn = ((heights - MIN_Y) / (TOP - MIN_Y))[..., None]
    img = np.clip(top * shade * (0.45 + 0.75 * hn), 0, 255).astype(np.uint8)
    Image.fromarray(img).resize((W * 2, H * 2), Image.NEAREST).save(os.path.join(out, 'top.png'))
    hm = ((heights - MIN_Y) / (TOP - MIN_Y) * 255).clip(0, 255).astype(np.uint8)
    Image.fromarray(hm).resize((W * 2, H * 2), Image.NEAREST).save(os.path.join(out, 'height.png'))
    # biome map with a legend
    leg = Image.new('RGB', (W * 2 + 260, H * 2), (0, 0, 0))
    leg.paste(Image.fromarray(bmap).resize((W * 2, H * 2), Image.NEAREST), (0, 0))
    from PIL import ImageDraw
    d = ImageDraw.Draw(leg)
    for i, (b, n) in enumerate(surf_biomes.most_common()):
        d.rectangle([W * 2 + 10, 10 + i * 22, W * 2 + 28, 28 + i * 22], fill=bcol[b])
        d.text((W * 2 + 34, 12 + i * 22), '%s %.0f%%' % (b.split(':')[-1], 100 * n / sum(surf_biomes.values())), fill=(255, 255, 255))
    leg.save(os.path.join(out, 'biomes.png'))

    # vertical slices through the middle (x along, y up) at z = middle row, and at x = middle column
    def vslice(fixed_z):
        img = np.zeros((SLICE_TOP - MIN_Y, W, 3), np.uint8)
        cz = z0 + (fixed_z // 16); lz = fixed_z % 16
        for cx in range(x0, x1 + 1):
            col = cols.get((cx, cz))
            if col is None: continue
            for x in range(16):
                for y in range(SLICE_TOP - MIN_Y):
                    n = col[x, lz, y]
                    if n in ('', 'minecraft:air', 'minecraft:cave_air', 'minecraft:void_air'): continue
                    img[SLICE_TOP - MIN_Y - 1 - y, (cx - x0) * 16 + x] = ORE_COL[n[4:]] if n.startswith('ore:') else colour(n)
        return img
    for i, zz in enumerate((H // 4, H // 2, 3 * H // 4)):
        Image.fromarray(vslice(zz)).resize((W * 2, (SLICE_TOP - MIN_Y) * 2), Image.NEAREST).save(os.path.join(out, f'slice_{i}.png'))
    for yy in ((-80, -120, -160, -200, -240) if MIN_Y > -300 else (-150, -250, -350, -450)):
        img = np.zeros((H, W, 3), np.uint8)
        for (cx, cz), col in cols.items():
            for x in range(16):
                for z in range(16):
                    n = col[x, z, yy - MIN_Y]
                    if n in ('', 'minecraft:air', 'minecraft:cave_air', 'minecraft:void_air'): continue
                    img[(cz - z0) * 16 + z, (cx - x0) * 16 + x] = ORE_COL[n[4:]] if n.startswith('ore:') else colour(n)
        Image.fromarray(img).resize((W * 2, H * 2), Image.NEAREST).save(os.path.join(out, f'layer_{-yy}.png'))
    with open(os.path.join(out, 'stats.txt'), 'w') as f:
        f.write('chunks %d area %dx%d\n' % (len(cols), W, H))
        f.write('surface height min %d max %d mean %.1f\n' % (heights.min(), heights.max(), heights.mean()))
        for b, n in surf_biomes.most_common(): f.write('biome %s %.1f%%\n' % (b, 100 * n / sum(surf_biomes.values())))
        for o, n in ores.items():
            ys = ore_y[o]
            f.write('%s %d per chunk %.2f y %d..%d\n' % (o, n, n / len(cols), min(ys), max(ys)))
        tot = collections.Counter()
        for col in cols.values():
            tot.update(col.flatten())
        for n, c in tot.most_common(45): f.write('block %s %d\n' % (n, c))
    print(open(os.path.join(out, 'stats.txt')).read())


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
