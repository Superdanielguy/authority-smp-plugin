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


# crystal spots per ore: (x, y, w, h) of each speck; the same spots get glowing bits in the model
SPOTS = {
    'palladium': [(2, 2, 3, 2), (9, 1, 2, 2), (11, 6, 3, 3), (4, 8, 3, 2), (1, 12, 2, 2), (8, 11, 3, 3), (13, 13, 2, 2)],
    'mythril': [(3, 2, 2, 3), (10, 3, 3, 2), (6, 7, 3, 3), (12, 9, 2, 3), (2, 11, 3, 2), (8, 13, 2, 2)],
    'adamantine': [(4, 3, 3, 4), (10, 2, 2, 3), (9, 9, 4, 3), (2, 10, 2, 3), (6, 13, 3, 2)],
}
PAL = {
    # dark edge, body, light, highlight
    'palladium': ((92, 74, 40), (196, 172, 112), (232, 214, 160), (255, 248, 220)),
    'mythril': ((18, 70, 98), (60, 180, 220), (130, 230, 255), (230, 255, 255)),
    'adamantine': ((40, 2, 8), (150, 12, 30), (225, 40, 60), (255, 170, 170)),
}


def ore_texture(name):
    img = stone(name)
    dark, body, light, hi = PAL[name]
    for (x, y, w, h) in SPOTS[name]:
        for yy in range(y - 1, y + h + 1):
            for xx in range(x - 1, x + w + 1):
                if 0 <= xx < 16 and 0 <= yy < 16 and not (x <= xx < x + w and y <= yy < y + h):
                    if (xx in (x - 1, x + w)) and (yy in (y - 1, y + h)): continue
                    img.putpixel((xx, yy), dark + (255,))
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                t = ((xx - x) + (yy - y)) / max(1, w + h - 2)
                img.putpixel((xx, yy), mix(light, body, t) + (255,))
        img.putpixel((x, y), hi + (255,))
    return img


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


def item_texture(name, kind):
    dark, body, light, hi = PAL[name]
    if kind == 'ingot':
        from PIL import ImageDraw
        img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        top = [(1, 8), (9, 4), (14, 7), (6, 11)]
        front = [(1, 9), (6, 11), (6, 14), (1, 12)]
        side = [(6, 11), (14, 7), (14, 10), (6, 14)]
        d.polygon(front, fill=mix(body, dark, 0.25) + (255,))
        d.polygon(side, fill=mix(body, dark, 0.45) + (255,))
        d.polygon(top, fill=light + (255,))
        # outline
        px = img.load()
        solid = [[px[x, y][3] > 0 for x in range(16)] for y in range(16)]
        for y in range(16):
            for x in range(16):
                if solid[y][x] and any(not (0 <= x + dx < 16 and 0 <= y + dy < 16 and solid[y + dy][x + dx]) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    px[x, y] = dark + (255,)
        for (x, y) in ((4, 8), (5, 8), (6, 7), (9, 6), (10, 6)):
            if solid[y][x] and px[x, y][:3] != dark: px[x, y] = hi + (255,)
        return img
    m = item_shape(kind)
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    r = random.Random(name + kind)
    for y in range(16):
        for x in range(16):
            if not m[y][x]: continue
            edge = any(not (0 <= x + dx < 16 and 0 <= y + dy < 16 and m[y + dy][x + dx]) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if edge:
                c = dark
            else:
                t = (x + y) / 30.0
                c = mix(light, body, t * 1.4)
                if r.random() < 0.18: c = mix(c, dark, 0.45)
                if r.random() < 0.06: c = mix(c, hi, 0.6)
            img.putpixel((x, y), c + (255,))
    if m[5][5]: img.putpixel((5, 5), hi + (255,))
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
