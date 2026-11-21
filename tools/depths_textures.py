"""
Draws the Depths ores and their items (16x16 pixel art) and writes the mod's models/blockstates for them.
Run: python3 tools/depths_textures.py
"""
import json, os, random
from PIL import Image

MOD = os.path.join(os.path.dirname(__file__), '..', 'mod', 'src', 'main', 'resources', 'assets')
A = os.path.join(MOD, 'authoritysmp')


def save(img, rel):
    p = os.path.join(A, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


def wjson(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=1)


def clamp(v): return max(0, min(255, int(v)))
def mix(a, b, t): return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3))


def stone(seed):
    """dark deepslate-like stone with horizontal grain"""
    r = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        band = r.uniform(-6, 6)
        for x in range(16):
            v = 58 + band + r.uniform(-9, 9)
            if r.random() < 0.08: v -= 14
            if r.random() < 0.05: v += 12
            img.putpixel((x, y), (clamp(v), clamp(v), clamp(v + 6), 255))
    return img


# Terraria-style ores: the block is packed with chunky faceted clumps of the metal, lit from the top left,
# with dark cracks between them. Palladium burns orange-red, mythril is pale sea green, adamantine is hot pink-red.
PAL = {
    # dark crack, body, light, highlight
    'palladium': ((88, 22, 12), (214, 78, 38), (246, 132, 82), (255, 206, 168)),
    'mythril': ((22, 64, 54), (66, 150, 122), (128, 206, 162), (214, 246, 196)),
    'adamantine': ((58, 10, 28), (178, 30, 78), (230, 78, 128), (255, 168, 204)),
}
# how much of the block the clumps cover, and the stone between them
CLUMPS = {'palladium': (8, 3.6, (46, 30, 30)), 'mythril': (8, 3.4, (24, 34, 38)), 'adamantine': (7, 3.2, (30, 22, 30))}


def clump_centres(name):
    r = random.Random('clumps-' + name)
    n, rad, _ = CLUMPS[name]
    out = []
    while len(out) < n:
        c = (r.uniform(0, 16), r.uniform(0, 16), rad * r.uniform(0.8, 1.25))
        if all(min(abs(c[0] - o[0]), 16 - abs(c[0] - o[0])) ** 2 + min(abs(c[1] - o[1]), 16 - abs(c[1] - o[1])) ** 2 > (rad * 1.05) ** 2 for o in out):
            out.append(c)
    return out


def ore_texture(name):
    dark, body, light, hi = PAL[name]
    r = random.Random('ore-' + name)
    stone_c = CLUMPS[name][2]
    img = Image.new('RGBA', (16, 16))
    cs = clump_centres(name)
    for y in range(16):
        for x in range(16):
            best, bc, c_r = 1e9, None, 1.0
            for c in cs:
                dx = min(abs(x + 0.5 - c[0]), 16 - abs(x + 0.5 - c[0])) * (1 if ((x + 0.5 - c[0]) % 16) < 8 else -1)
                dy = min(abs(y + 0.5 - c[1]), 16 - abs(y + 0.5 - c[1])) * (1 if ((y + 0.5 - c[1]) % 16) < 8 else -1)
                # faceted: a mix of diamond and square distance
                d = (0.55 * (abs(dx) + abs(dy)) + 0.45 * max(abs(dx), abs(dy))) / c[2]
                if d < best: best, bc, c_r = d, (dx, dy), c[2]
            if best < 1.0:
                dx, dy = bc
                facet = (dx + dy) / c_r            # negative = top-left = lit
                if best > 0.86: col = dark
                elif facet < -0.75 and best > 0.35: col = hi
                elif facet < -0.15: col = light
                elif facet < 0.45: col = body
                else: col = mix(body, dark, 0.5)
                if r.random() < 0.07 and col not in (dark, hi): col = mix(col, light, 0.5)
            else:
                v = r.uniform(-7, 7)
                col = tuple(clamp(stone_c[i] + v) for i in range(3))
                if r.random() < 0.12: col = mix(col, dark, 0.5)
            img.putpixel((x, y), col + (255,))
    return img


# the glowing bits in the model sit on each clump's bright corner
def spots(name):
    out = []
    for (cx, cy, rad) in clump_centres(name):
        x, y = int(cx - rad * 0.45) % 16, int(cy - rad * 0.45) % 16
        out.append((min(x, 14), min(y, 14), 2, 2))
    return out


SPOTS = {n: spots(n) for n in PAL}


def glow_texture(name):
    dark, body, light, hi = PAL[name]
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) + abs(y - 7.5)
            img.putpixel((x, y), mix(hi, light, min(1, d / 10)) + (255,))
    return img


def item_shape(kind):
    """mask of a raw ore chunk or an ingot"""
    if kind == 'ingot':
        rows = ['................', '................', '................', '................',
                '.......####.....', '.....########...', '...############.', '..##############',
                '.##############.', '..############..', '....########....', '......####......',
                '................', '................', '................', '................']
    else:
        rows = ['................', '................', '.....####.......', '...########.....', '..###########...',
                '..############..', '.#############..', '.##############.', '.##############.', '..#############.',
                '..############..', '...##########...', '.....######.....', '................', '................', '................']
    return [[c == '#' for c in r] for r in rows]


INGOT = [
    '................',
    '................',
    '................',
    '....oooooooooo..',
    '...oTTTTTTTTTso.',
    '..oTttttttttsso.',
    '.oTtttttttttsso.',
    '.oHHHHHHHHHHsso.',
    '.offffffffffsso.',
    '.offffffffffso..',
    '.oFFFFFFFFFFso..',
    '.oFFFFFFFFFFo...',
    '..oooooooooo....',
    '................',
    '................',
    '................',
]


def item_texture(name, kind):
    dark, body, light, hi = PAL[name]
    r = random.Random(name + kind)
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    if kind == 'ingot':
        cols = {'o': mix(dark, (0, 0, 0), 0.25), 'T': hi, 't': light, 'H': mix(light, hi, 0.5), 'f': body,
                'F': mix(body, dark, 0.35), 's': mix(body, dark, 0.55)}
        for y, row in enumerate(INGOT):
            for x, ch in enumerate(row):
                if ch == '.': continue
                c = cols[ch]
                # brushed metal: a few lighter and darker pixels
                if ch in 'tfF' and r.random() < 0.16: c = mix(c, hi if r.random() < 0.5 else dark, 0.35)
                img.putpixel((x, y), c + (255,))
        for (x, y) in ((3, 5), (4, 5), (5, 4)):
            img.putpixel((x, y), hi + (255,))
        return img
    # raw: a lump of three or four faceted nuggets stuck together, lit from the top left
    blobs = [(6.6, 7.4, 4.5), (10.4, 9.2, 4.0), (6.2, 11.0, 3.5), (9.6, 5.4, 3.1)]
    mask = [[None] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            best = None
            for (cx, cy, rad) in blobs:
                dx, dy = x + 0.5 - cx, y + 0.5 - cy
                d = (0.6 * (abs(dx) + abs(dy)) + 0.4 * max(abs(dx), abs(dy))) / rad
                if d < 1 and (best is None or d < best[0]): best = (d, dx, dy, rad)
            mask[y][x] = best
    for y in range(16):
        for x in range(16):
            m = mask[y][x]
            if not m: continue
            edge = any(not (0 <= x + dx < 16 and 0 <= y + dy < 16 and mask[y + dy][x + dx]) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            d, dx, dy, rad = m
            facet = (dx + dy) / rad
            if edge: c = mix(dark, (0, 0, 0), 0.25)
            elif d > 0.8: c = mix(body, dark, 0.55)
            elif facet < -0.7: c = hi
            elif facet < -0.1: c = light
            elif facet < 0.5: c = body
            else: c = mix(body, dark, 0.4)
            if not edge and r.random() < 0.12: c = mix(c, dark, 0.35)
            img.putpixel((x, y), c + (255,))
    return img


def main():
    for name in SPOTS:
        save(ore_texture(name), f'textures/block/{name}_ore.png')
        save(glow_texture(name), f'textures/block/{name}_glow.png')
        save(item_texture(name, 'raw'), f'textures/item/raw_{name}.png')
        save(item_texture(name, 'ingot'), f'textures/item/{name}_ingot.png')
        # the block: a cube a hair bigger than the stem it covers, plus glowing crystal bits standing just off each face
        e = 0.02
        cube = {'from': [-e, -e, -e], 'to': [16 + e, 16 + e, 16 + e],
                'faces': {f: {'texture': '#ore', 'cullface': f, 'uv': [0, 0, 16, 16]} for f in ('north', 'east', 'south', 'west', 'up', 'down')}}
        elements = [cube]
        glow = 15 if name != 'palladium' else 0
        if glow:
            o = 0.06
            for (x, y, w, h) in SPOTS[name]:
                u = [x, y, x + w, y + h]
                # each face: the texture's (x, y) mapped onto that face
                X0, X1, Y0, Y1 = x, x + w, 16 - (y + h), 16 - y
                for face, frm, to in (
                        ('north', [16 - X1, Y0, -o], [16 - X0, Y1, -o + 0.01]),
                        ('south', [X0, Y0, 16 + o - 0.01], [X1, Y1, 16 + o]),
                        ('west', [-o, Y0, X0], [-o + 0.01, Y1, X1]),
                        ('east', [16 + o - 0.01, Y0, 16 - X1], [16 + o, Y1, 16 - X0]),
                        ('up', [X0, 16 + o - 0.01, y], [X1, 16 + o, y + h]),
                        ('down', [X0, -o, 16 - (y + h)], [X1, -o + 0.01, 16 - y])):
                    elements.append({'from': frm, 'to': to, 'light_emission': glow, 'shade': False,
                                     'faces': {face: {'texture': '#glow', 'cullface': face, 'uv': [0, 0, 16, 16]}}})
        wjson(os.path.join(A, 'models', 'block', f'{name}_ore.json'), {
            'parent': 'minecraft:block/block',
            'textures': {'particle': f'authoritysmp:block/{name}_ore', 'ore': f'authoritysmp:block/{name}_ore', 'glow': f'authoritysmp:block/{name}_glow'},
            'elements': elements})
        for it in (f'raw_{name}', f'{name}_ingot'):
            wjson(os.path.join(A, 'models', 'item', f'{it}.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'authoritysmp:item/{it}'}})
            wjson(os.path.join(A, 'items', f'{it}.json'), {'model': {'type': 'minecraft:model', 'model': f'authoritysmp:item/{it}'}})

    # the stem's blockstate: vanilla's faces, plus the three ore states drawn as ores over them
    parts = []
    for face, rot in (('north', {}), ('east', {'y': 90, 'uvlock': True}), ('south', {'y': 180, 'uvlock': True}),
                      ('west', {'y': 270, 'uvlock': True}), ('up', {'x': 270, 'uvlock': True}), ('down', {'x': 90, 'uvlock': True})):
        parts.append({'when': {face: 'true'}, 'apply': dict({'model': 'minecraft:block/mushroom_stem'}, **rot)})
        parts.append({'when': {face: 'false'}, 'apply': dict({'model': 'minecraft:block/mushroom_block_inside'}, **{k: v for k, v in rot.items() if k != 'uvlock'})})
    for name, closed in (('palladium', 1), ('mythril', 2), ('adamantine', 3)):
        sides = ['north', 'east', 'south']
        when = {'up': 'true', 'down': 'true', 'west': 'true'}
        for i, s in enumerate(sides): when[s] = 'false' if i < closed else 'true'
        parts.append({'when': when, 'apply': {'model': f'authoritysmp:block/{name}_ore'}})
    wjson(os.path.join(MOD, 'minecraft', 'blockstates', 'mushroom_stem.json'), {'multipart': parts})
    print('ok')


main()
