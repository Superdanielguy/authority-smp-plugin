"""
Top-down render of a generated world's surface from its region files (CI preview of the Re:Zero world):
the highest block of every column, coloured by block, shaded by height. Usage: top_render.py <region dir> <out.png>
"""
import os, sys, struct, zlib, glob, collections
import numpy as np
from PIL import Image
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
 'grass_block': (110, 160, 70), 'dirt': (120, 85, 60), 'coarse_dirt': (110, 80, 55), 'podzol': (90, 65, 35), 'rooted_dirt': (130, 95, 70),
 'sand': (225, 210, 160), 'red_sand': (190, 100, 50), 'sandstone': (215, 200, 150), 'gravel': (130, 125, 120), 'clay': (160, 165, 180),
 'stone': (120, 120, 120), 'andesite': (135, 135, 135), 'tuff': (105, 108, 98), 'calcite': (225, 225, 220), 'deepslate': (70, 70, 75),
 'snow_block': (245, 248, 252), 'snow': (245, 248, 252), 'powder_snow': (250, 250, 255), 'packed_ice': (150, 185, 235), 'ice': (160, 190, 240), 'blue_ice': (120, 160, 240),
 'water': (50, 90, 200), 'lava': (240, 110, 20), 'mud': (60, 55, 60), 'moss_block': (90, 130, 50), 'pale_moss_block': (150, 155, 145),
 'basalt': (75, 75, 80), 'smooth_basalt': (65, 65, 70), 'blackstone': (40, 35, 40), 'magma_block': (150, 60, 20), 'mycelium': (120, 100, 110),
 'terracotta': (150, 90, 65), 'orange_terracotta': (160, 85, 40), 'yellow_terracotta': (185, 135, 50), 'red_terracotta': (145, 60, 45),
 'brown_terracotta': (80, 55, 40), 'white_terracotta': (210, 180, 160), 'light_gray_terracotta': (135, 105, 95), 'bedrock': (20, 20, 20),
}
LEAF = (50, 115, 40)
def colour(name):
    n = name.replace('minecraft:', '')
    if n in COL: return COL[n]
    if 'leaves' in n: return (220, 150, 190) if 'cherry' in n else (150, 160, 150) if 'pale' in n else (60, 110, 60) if 'spruce' in n else LEAF
    if 'log' in n or 'wood' in n: return (100, 75, 45)
    if n.endswith('grass') or 'fern' in n or 'bush' in n: return (100, 150, 60)
    if 'flower' in n or n in ('poppy', 'dandelion', 'cornflower', 'allium', 'azure_bluet', 'oxeye_daisy', 'lily_of_the_valley') or 'tulip' in n: return (210, 190, 80)
    if 'bamboo' in n: return (110, 170, 50)
    if 'cactus' in n: return (60, 130, 40)
    if 'kelp' in n or 'seagrass' in n: return (50, 90, 200)
    return (200, 0, 200)

SKIP = {'air', 'cave_air', 'void_air', 'short_grass', 'tall_grass', 'fern', 'large_fern', 'dead_bush', 'short_dry_grass', 'tall_dry_grass'}

def main(rdir, outp, box=None):
    tops = {}
    unknown = collections.Counter()
    for ch in chunks(rdir):
        cx, cz = ch.get('xPos'), ch.get('zPos')
        if cx is None: continue
        if box and not (box[0] <= cx * 16 < box[2] and box[1] <= cz * 16 < box[3]): continue
        if ch.get('Status', '') not in ('minecraft:full', 'full'): continue
        secs = sorted(ch.get('sections', []), key=lambda s: -s['Y'])
        top = np.full((16, 16), -999, int); col = np.zeros((16, 16, 3), int); water = np.zeros((16, 16), int)
        for s in secs:
            bs = s.get('block_states')
            if not bs: continue
            pal = [p['Name'] for p in bs['palette']]
            if len(pal) == 1: idx = np.zeros(4096, int)
            else:
                bits = max(4, (len(pal) - 1).bit_length()); idx = unpack(bs['data'], bits, 4096)
            idx = idx.reshape(16, 16, 16)  # y, z, x
            for y in range(15, -1, -1):
                for z in range(16):
                    for x in range(16):
                        if top[z, x] != -999: continue
                        n = pal[idx[y, z, x]].replace('minecraft:', '')
                        if n in SKIP: continue
                        if n == 'water' and water[z, x] == 0: water[z, x] = s['Y'] * 16 + y
                        if n in ('water', 'seagrass', 'tall_seagrass', 'kelp', 'kelp_plant'): continue
                        top[z, x] = s['Y'] * 16 + y; c = colour(n); col[z, x] = c
                        if c == (200, 0, 200): unknown[n] += 1
            if (top != -999).all(): break
        tops[(cx, cz)] = (top, col, water)
    if not tops: print('no chunks'); return
    xs = [k[0] for k in tops]; zs = [k[1] for k in tops]
    x0, z0 = min(xs), min(zs); W = (max(xs) - x0 + 1) * 16; H = (max(zs) - z0 + 1) * 16
    hm = np.full((H, W), np.nan); img = np.zeros((H, W, 3))
    for (cx, cz), (top, col, water) in tops.items():
        oy, ox = (cz - z0) * 16, (cx - x0) * 16
        t = top.astype(float); t[top == -999] = np.nan
        hm[oy:oy + 16, ox:ox + 16] = t
        c = col.astype(float)
        w = water > 0
        depth = np.where(w, water - np.where(top == -999, water - 20, top), 0)
        c[w] = c[w] * 0.25 + np.array([50, 90, 200]) * 0.75 * (1 - np.clip(depth[w] / 30, 0, 0.6))[:, None]
        img[oy:oy + 16, ox:ox + 16] = c
    dz = np.zeros_like(hm); dz[1:, 1:] = hm[1:, 1:] - hm[:-1, :-1]
    shade = 1 + np.clip(np.nan_to_num(dz) * 0.06, -0.4, 0.4)
    img = np.clip(img * shade[..., None], 0, 255)
    img[np.isnan(hm)] = [5, 5, 10]
    Image.fromarray(img.astype(np.uint8)).save(outp)
    print(outp, W, H, 'chunks', len(tops), 'height', np.nanmin(hm), np.nanmax(hm), 'unknown', unknown.most_common(15))




def slice_main(rdir, outp, zc, x0, x1, y0, y1):
    """a vertical cut along x at z = zc (side view)"""
    W = x1 - x0; H = y1 - y0
    img = np.zeros((H, W, 3), np.uint8) + np.array([150, 190, 240], np.uint8)
    for ch in chunks(rdir):
        cx, cz = ch.get('xPos'), ch.get('zPos')
        if cx is None or not (cz * 16 <= zc < cz * 16 + 16) or not (x0 <= cx * 16 + 15 and cx * 16 < x1): continue
        lz = zc - cz * 16
        for s in ch.get('sections', []):
            bs = s.get('block_states')
            if not bs: continue
            pal = [p['Name'] for p in bs['palette']]
            idx = np.zeros(4096, int) if len(pal) == 1 else unpack(bs['data'], max(4, (len(pal) - 1).bit_length()), 4096)
            idx = idx.reshape(16, 16, 16)
            for y in range(16):
                wy = s['Y'] * 16 + y
                if not (y0 <= wy < y1): continue
                for x in range(16):
                    wx = cx * 16 + x
                    if not (x0 <= wx < x1): continue
                    n = pal[idx[y, lz, x]].replace('minecraft:', '')
                    if n in ('air', 'cave_air', 'void_air'): continue
                    img[y1 - 1 - wy, wx - x0] = colour(n) if n != 'water' else (50, 90, 200)
    Image.fromarray(img).resize((W * 3, H * 3), Image.NEAREST).save(outp)
    print(outp, 'slice done')


if __name__ == '__main__':
    if len(sys.argv) > 3 and sys.argv[3] == 'slice':
        slice_main(sys.argv[1], sys.argv[2], *[int(v) for v in sys.argv[4:9]])
    else:
        box = [int(v) for v in sys.argv[3:7]] if len(sys.argv) >= 7 else None
        main(sys.argv[1], sys.argv[2], box)
