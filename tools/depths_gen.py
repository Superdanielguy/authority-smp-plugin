"""
Generates the Depths datapack (src/main/resources/depths/): a dark dimension under the overworld (y -512 to -64)
with its own terrain, ten biomes and three ores. The plugin copies it into the world's datapacks folder.

Run: python3 tools/depths_gen.py
"""
import json, os, shutil

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'depths')
NS = 'authority'
MIN_Y, HEIGHT = -512, 448          # the dimension spans -512 .. -65
TOP = MIN_Y + HEIGHT               # -64: just under the overworld's bedrock

files = {}


def put(path, obj):
    files[path] = obj


def block(name, **props):
    d = {'Name': name if ':' in name else 'minecraft:' + name}
    if props:
        d['Properties'] = {k: str(v).lower() for k, v in props.items()}
    return d


# ------------------------------------------------------------------ ores: mushroom stem states the game never makes
# on its own (both ends capped, some sides open); the mod draws them as ores, the plugin mines and drops them

def stem(n, e, s, w):
    return block('mushroom_stem', up=True, down=True, north=n, east=e, south=s, west=w)


ORES = {
    'palladium': stem(False, True, True, True),
    'mythril': stem(False, False, True, True),
    'adamantine': stem(False, False, False, True),
}

# ------------------------------------------------------------------ noises

put('worldgen/noise/height.json', {'firstOctave': -9, 'amplitudes': [1.0, 1.0, 0.8, 0.4, 0.2]})
put('worldgen/noise/temperature.json', {'firstOctave': -9, 'amplitudes': [1.5, 0.0, 1.0, 0.0, 0.0, 0.0]})
put('worldgen/noise/humidity.json', {'firstOctave': -8, 'amplitudes': [1.0, 1.0, 0.0, 0.0, 0.0, 0.0]})
put('worldgen/noise/erosion.json', {'firstOctave': -8, 'amplitudes': [1.0, 1.0, 0.0, 1.0, 1.0]})
put('worldgen/noise/weirdness.json', {'firstOctave': -7, 'amplitudes': [1.0, 2.0, 1.0, 0.0, 0.0, 0.0]})
put('worldgen/noise/spires.json', {'firstOctave': -5, 'amplitudes': [1.0, 0.6]})
put('worldgen/noise/rough.json', {'firstOctave': -6, 'amplitudes': [1.0, 0.7, 0.4, 0.2]})
put('worldgen/noise/hills.json', {'firstOctave': -6, 'amplitudes': [1.0, 0.5, 0.25]})
put('worldgen/noise/wild.json', {'firstOctave': -9, 'amplitudes': [1.0, 1.0, 0.5]})
put('worldgen/noise/caverns.json', {'firstOctave': -7, 'amplitudes': [1.0, 0.6, 0.4, 0.2]})
put('worldgen/noise/tunnel_a.json', {'firstOctave': -7, 'amplitudes': [1.0, 0.5]})
put('worldgen/noise/tunnel_b.json', {'firstOctave': -7, 'amplitudes': [1.0, 0.5]})
put('worldgen/noise/tunnel_c.json', {'firstOctave': -6, 'amplitudes': [1.0, 0.5]})
put('worldgen/noise/tunnel_d.json', {'firstOctave': -6, 'amplitudes': [1.0, 0.5]})
put('worldgen/noise/ridge.json', {'firstOctave': -7, 'amplitudes': [1.0, 0.5, 0.25]})


def noise(name, xz=1.0, y=0.0):
    return {'type': 'minecraft:noise', 'noise': f'{NS}:{name}', 'xz_scale': xz, 'y_scale': y}


def add(a, b): return {'type': 'minecraft:add', 'argument1': a, 'argument2': b}
def mul(a, b): return {'type': 'minecraft:mul', 'argument1': a, 'argument2': b}
def mn(a, b): return {'type': 'minecraft:min', 'argument1': a, 'argument2': b}
def mx(a, b): return {'type': 'minecraft:max', 'argument1': a, 'argument2': b}
def ab(a): return {'type': 'minecraft:abs', 'argument': a}
def clamp(a, lo, hi): return {'type': 'minecraft:clamp', 'input': a, 'min': lo, 'max': hi}
def ygrad(y0, y1, v0, v1): return {'type': 'minecraft:y_clamped_gradient', 'from_y': y0, 'to_y': y1, 'from_value': v0, 'to_value': v1}
def ref(n): return f'{NS}:depths/{n}'


# the land, like an overworld under the overworld: plains where erosion is high, rolling hills and forests in
# between, real mountain ranges with ridged peaks where erosion is low, the odd wild (amplified) patch, the Abyss's
# pits where the land is lowest and obsidian spires where it's highest
put('worldgen/density_function/depths/height.json', noise('height', 1.0, 0.0))
put('worldgen/density_function/depths/erosion.json', noise('erosion', 1.0, 0.0))
put('worldgen/density_function/depths/wild.json', clamp(mul(3.0, add(noise('wild', 1.0, 0.0), -0.3)), 0.0, 1.0))
put('worldgen/density_function/depths/mountain.json', clamp(mul(-2.5, add(ref('erosion'), 0.2)), 0.0, 1.0))
put('worldgen/density_function/depths/flat.json', clamp(mul(2.5, add(ref('erosion'), -0.3)), 0.0, 1.0))
put('worldgen/density_function/depths/ridgeline.json', clamp(add(1.0, mul(-2.2, ab(noise('ridge', 1.0, 0.0)))), 0.0, 1.0))
put('worldgen/density_function/depths/peaks.json', mul(ref('mountain'), add(0.25,
    add(mul(1.25, {'type': 'minecraft:square', 'argument': ref('ridgeline')}), mul(0.18, noise('hills', 2.0, 0.0))))))
put('worldgen/density_function/depths/base.json', add(
    add(ygrad(MIN_Y, TOP, 3.8, -2.2),
        add(add(mul(0.9, ref('height')), ref('peaks')),
            mul(add(add(0.35, mul(-0.3, ref('flat'))), mul(0.4, ref('wild'))), noise('hills', 1.0, 0.0)))),
    # the Abyss: where the land is lowest it falls away into deep pits
    mul(-1.0, clamp(mul(-8.0, add(ref('height'), 0.72)), 0.0, 3.4))))
put('worldgen/density_function/depths/spires.json', mul(
    clamp(add(mul(7.0, noise('spires', 1.0, 0.0)), -3.9), 0.0, 3.0),
    clamp(mul(4.0, add(ref('height'), -0.22)), 0.0, 1.0)))
put('worldgen/density_function/depths/terrain.json', add(
    add(ref('base'), ref('spires')),
    mul(add(0.08, mul(0.7, ref('wild'))), noise('rough', 2.0, 1.6))))
# caves: mostly slim winding tunnels that go on and on (two networks, one finer); big caverns are rarer and stay
# well under the surface
put('worldgen/density_function/depths/caverns.json', add(
    add(mul(3.2, noise('caverns', 1.6, 1.8)),
        clamp(mul(3.0, add(0.55, mul(-1.0, ref('base')))), 0.0, 2.0)),
    add(1.2, ygrad(MIN_Y, TOP, -0.45, 0.5))))
put('worldgen/density_function/depths/tunnels.json', add(
    mul(14.0, mx(ab(noise('tunnel_a', 1.0, 1.0)), ab(noise('tunnel_b', 1.0, 1.0)))), -1.15))
put('worldgen/density_function/depths/burrows.json', add(
    mul(16.0, mx(ab(noise('tunnel_c', 1.3, 1.5)), ab(noise('tunnel_d', 1.3, 1.5)))), -1.0))
put('worldgen/density_function/depths/final.json', {
    'type': 'minecraft:squeeze',
    'argument': mul(0.64, {'type': 'minecraft:interpolated', 'argument':
                           mn(mn(ref('terrain'), ref('caverns')), mn(ref('tunnels'), ref('burrows')))})})

ROUTER = {
    'barrier': 0.0, 'fluid_level_floodedness': 0.0, 'fluid_level_spread': 0.0, 'lava': 0.0,
    'temperature': noise('temperature', 1.0, 0.0),
    'vegetation': noise('humidity', 1.0, 0.0),
    'continents': ref('height'),
    'erosion': ref('erosion'),
    'ridges': noise('weirdness', 1.0, 0.0),
    # how far under the land (0 at the surface, growing downwards): picks the cave biomes
    'depth': ref('base'),
    'preliminary_surface_level': 0.0,
    'final_density': ref('final'),
    'vein_toggle': 0.0, 'vein_ridged': 0.0, 'vein_gap': 0.0,
}

# ------------------------------------------------------------------ biomes

# every feature any biome uses, in one fixed order per step (biomes take a subset, so the order never conflicts)
ORDER = {
    2: [f'{NS}:ice_spike', 'minecraft:forest_rock'],
    3: [f'{NS}:monster_room', f'{NS}:fossil', f'{NS}:bone_spire', f'{NS}:geode'],
    4: ['minecraft:delta', 'minecraft:small_basalt_columns', 'minecraft:large_basalt_columns'],
    6: [f'{NS}:ore_palladium', f'{NS}:ore_mythril', f'{NS}:ore_adamantine', f'{NS}:crying_obsidian'],
    7: ['minecraft:sculk_vein', 'minecraft:sculk_patch_deep_dark', 'minecraft:dripstone_cluster',
        'minecraft:large_dripstone', 'minecraft:pointed_dripstone', 'minecraft:patch_soul_fire', 'minecraft:glow_lichen'],
    9: ['minecraft:pale_garden_vegetation', 'minecraft:pale_moss_patch', 'minecraft:pale_garden_flowers',
        'minecraft:trees_old_growth_spruce_taiga', 'minecraft:birch_tall', 'minecraft:trees_jungle', 'minecraft:trees_savanna', 'minecraft:trees_mangrove',
        'minecraft:trees_grove', 'minecraft:dark_forest_vegetation', f'{NS}:dead_trunk', f'{NS}:lone_trunk', 'minecraft:fallen_spruce_tree', 'minecraft:fallen_birch_tree', 'minecraft:fallen_oak_tree',
        'minecraft:patch_large_fern', 'minecraft:patch_tall_grass', 'minecraft:patch_grass_jungle', 'minecraft:vines', 'minecraft:brown_mushroom_normal',
        'minecraft:mushroom_island_vegetation', 'minecraft:crimson_forest_vegetation', 'minecraft:weeping_vines',
        'minecraft:spore_blossom', 'minecraft:cave_vines'],
    10: ['minecraft:freeze_top_layer'],
}
COMMON = [f'{NS}:monster_room', f'{NS}:ore_palladium', f'{NS}:ore_mythril', f'{NS}:ore_adamantine']


def steps(extra):
    want = set(COMMON) | set(extra)
    out = [[] for _ in range(11)]
    for s, lst in ORDER.items():
        out[s] = [f for f in lst if f in want]
    return out


def mob(t, w, lo, hi): return {'type': 'minecraft:' + t, 'weight': w, 'minCount': lo, 'maxCount': hi}


BASE_MONSTERS = [mob('zombie', 100, 2, 4), mob('skeleton', 80, 2, 4), mob('spider', 80, 1, 3),
                 mob('creeper', 60, 1, 2), mob('enderman', 25, 1, 2)]


def sounds(loop=None, mood='minecraft:ambient.cave', additions=None, add_chance=0.004):
    a = {'mood': {'block_search_extent': 8, 'offset': 2.0, 'sound': mood, 'tick_delay': 3000}}
    if loop: a['loop'] = loop
    if additions: a['additions'] = {'sound': additions, 'tick_chance': add_chance}
    return a


def biome(name, *, temp, fog, fog_end, sky='#000000', particles=None, ambient=None, music='minecraft:music.overworld.deep_dark',
          features=(), monsters=None, creature=None, precipitation=False, extra_attr=None, effects=None, fog_start=0.0):
    attrs = {
        'minecraft:visual/fog_color': fog,
        'minecraft:visual/sky_color': sky,
        'minecraft:visual/fog_start_distance': fog_start,
        'minecraft:visual/fog_end_distance': float(fog_end),
        'minecraft:visual/sky_fog_end_distance': float(fog_end),
        'minecraft:visual/water_fog_color': '#05080c',
        'minecraft:audio/ambient_sounds': ambient or sounds(additions='minecraft:ambient.cave'),
        'minecraft:audio/background_music': {'default': {'sound': music, 'min_delay': 6000, 'max_delay': 18000}} if music else {},
    }
    if particles:
        attrs['minecraft:visual/ambient_particles'] = [{'particle': {'type': p}, 'probability': pr} for p, pr in particles]
    if extra_attr: attrs.update(extra_attr)
    eff = {'water_color': '#1a2a3a'}
    if effects: eff.update(effects)
    put(f'worldgen/biome/{name}.json', {
        'attributes': attrs,
        'carvers': [],
        'downfall': 0.4 if precipitation else 0.0,
        'effects': eff,
        'features': steps(features),
        'has_precipitation': precipitation,
        'spawn_costs': {},
        'spawners': {'ambient': [mob('bat', 10, 2, 4)], 'axolotls': [], 'creature': creature or [], 'misc': [],
                     'monster': monsters or BASE_MONSTERS, 'underground_water_creature': [], 'water_ambient': [],
                     'water_creature': []},
        'temperature': temp,
    })


biome('ashen_wastes', temp=1.2, fog='#24211f', fog_end=44,
      particles=[('minecraft:white_ash', 0.06), ('minecraft:ash', 0.01)],
      ambient=sounds('minecraft:ambient.basalt_deltas.loop', 'minecraft:ambient.basalt_deltas.mood', 'minecraft:ambient.basalt_deltas.additions', 0.006),
      features=['minecraft:delta'])
biome('blackwood_forest', temp=0.6, fog='#0a0e09', fog_end=22,
      particles=[('minecraft:spore_blossom_air', 0.004), ('minecraft:white_ash', 0.004)],
      ambient=sounds(None, 'minecraft:ambient.cave', 'minecraft:ambient.cave', 0.008),
      features=['minecraft:dark_forest_vegetation', 'minecraft:fallen_oak_tree', 'minecraft:glow_lichen'],
      effects={'grass_color': '#1e2a1a', 'foliage_color': '#16200f', 'dry_foliage_color': '#2a2a1e'},
      monsters=BASE_MONSTERS + [mob('witch', 8, 1, 1), mob('cave_spider', 20, 1, 2)])
biome('deadwood_thicket', temp=0.5, fog='#161613', fog_end=30,
      particles=[('minecraft:white_ash', 0.02)],
      ambient=sounds('minecraft:ambient.soul_sand_valley.loop', 'minecraft:ambient.cave', 'minecraft:ambient.cave', 0.008),
      features=['minecraft:forest_rock', f'{NS}:dead_trunk', 'minecraft:fallen_spruce_tree', 'minecraft:brown_mushroom_normal'],
      effects={'grass_color': '#3a382c', 'foliage_color': '#33301f', 'dry_foliage_color': '#3a3424'},
      monsters=BASE_MONSTERS + [mob('witch', 5, 1, 1)])
biome('hollow_plains', temp=0.5, fog='#1c1d1b', fog_end=44,
      particles=[('minecraft:white_ash', 0.01)],
      ambient=sounds('minecraft:ambient.soul_sand_valley.loop', 'minecraft:ambient.cave', 'minecraft:ambient.cave', 0.006),
      features=[f'{NS}:lone_trunk', 'minecraft:forest_rock', 'minecraft:fallen_oak_tree', 'minecraft:patch_tall_grass', 'minecraft:brown_mushroom_normal'],
      effects={'grass_color': '#4b5146', 'foliage_color': '#434a3d', 'dry_foliage_color': '#55584b'},
      monsters=BASE_MONSTERS + [mob('husk', 20, 1, 3)])
biome('grim_peaks', temp=-0.2, fog='#20232a', fog_end=48,
      particles=[('minecraft:white_ash', 0.03), ('minecraft:snowflake', 0.01)],
      ambient=sounds('minecraft:ambient.soul_sand_valley.loop', 'minecraft:ambient.soul_sand_valley.mood', 'minecraft:ambient.cave', 0.004),
      features=['minecraft:freeze_top_layer'],
      monsters=[mob('skeleton', 100, 1, 3), mob('stray', 60, 1, 3), mob('creeper', 50, 1, 2), mob('enderman', 30, 1, 2)])
biome('elder_pines', temp=0.3, fog='#0f1411', fog_end=28,
      particles=[('minecraft:white_ash', 0.006)],
      ambient=sounds(None, 'minecraft:ambient.cave', 'minecraft:ambient.cave', 0.008),
      features=['minecraft:forest_rock', 'minecraft:trees_old_growth_spruce_taiga', 'minecraft:fallen_spruce_tree', 'minecraft:patch_large_fern', 'minecraft:brown_mushroom_normal'],
      effects={'grass_color': '#2b3527', 'foliage_color': '#23301f', 'dry_foliage_color': '#33352a'},
      monsters=BASE_MONSTERS + [mob('witch', 6, 1, 1)])
biome('whisper_birches', temp=0.5, fog='#2a2c2a', fog_end=30,
      particles=[('minecraft:white_ash', 0.012)],
      ambient=sounds(None, 'minecraft:ambient.cave', 'minecraft:ambient.cave', 0.008),
      features=['minecraft:forest_rock', 'minecraft:birch_tall', 'minecraft:fallen_birch_tree', 'minecraft:patch_tall_grass'],
      effects={'grass_color': '#7d8378', 'foliage_color': '#6f7669', 'dry_foliage_color': '#7f8174'},
      monsters=BASE_MONSTERS)
biome('strangled_jungle', temp=0.95, fog='#0b120a', fog_end=22,
      particles=[('minecraft:spore_blossom_air', 0.008)],
      ambient=sounds('minecraft:ambient.warped_forest.loop', 'minecraft:ambient.cave', 'minecraft:ambient.cave', 0.008),
      features=['minecraft:trees_jungle', 'minecraft:patch_grass_jungle', 'minecraft:vines'],
      effects={'grass_color': '#1f3319', 'foliage_color': '#142b10', 'dry_foliage_color': '#2a3320'},
      monsters=BASE_MONSTERS + [mob('cave_spider', 30, 1, 3)])
biome('withered_savanna', temp=1.3, fog='#2a2519', fog_end=46,
      particles=[('minecraft:white_ash', 0.02)],
      ambient=sounds('minecraft:ambient.basalt_deltas.loop', 'minecraft:ambient.cave', 'minecraft:ambient.cave', 0.006),
      features=['minecraft:trees_savanna', f'{NS}:lone_trunk', 'minecraft:patch_tall_grass'],
      effects={'grass_color': '#6b6448', 'foliage_color': '#57513a', 'dry_foliage_color': '#6e6446'},
      monsters=BASE_MONSTERS + [mob('husk', 60, 1, 3)])
biome('rotting_mire', temp=0.8, fog='#121510', fog_end=24, precipitation=True,
      particles=[('minecraft:spore_blossom_air', 0.006), ('minecraft:white_ash', 0.004)],
      ambient=sounds('minecraft:ambient.warped_forest.loop', 'minecraft:ambient.cave', 'minecraft:ambient.cave', 0.008),
      features=['minecraft:trees_mangrove', 'minecraft:patch_tall_grass', 'minecraft:brown_mushroom_normal', 'minecraft:vines'],
      effects={'grass_color': '#2c3324', 'foliage_color': '#232b1c', 'dry_foliage_color': '#33382a', 'water_color': '#2a2f1f'},
      monsters=BASE_MONSTERS + [mob('bogged', 60, 1, 3), mob('witch', 10, 1, 1), mob('slime', 30, 1, 2)])
biome('crystal_hollows', temp=0.8, fog='#0c0814', fog_end=30,
      particles=[('minecraft:end_rod', 0.0006), ('minecraft:ash', 0.003)],
      ambient=sounds(None, 'minecraft:ambient.cave', 'minecraft:block.amethyst_block.chime', 0.006),
      features=[f'{NS}:geode', 'minecraft:glow_lichen', 'minecraft:cave_vines'],
      monsters=BASE_MONSTERS)
biome('pale_hollow', temp=0.7, fog='#2c2c2b', fog_end=30,
      particles=[('minecraft:white_ash', 0.008)],
      ambient=sounds(None, 'minecraft:ambient.cave', 'minecraft:ambient.cave', 0.006),
      features=['minecraft:pale_garden_vegetation', 'minecraft:pale_moss_patch', 'minecraft:pale_garden_flowers'],
      extra_attr={'minecraft:gameplay/creaking_active': True, 'minecraft:gameplay/eyeblossom_open': 'true'},
      effects={'grass_color': '#4d524b', 'foliage_color': '#5c625a', 'dry_foliage_color': '#6b6f68'},
      monsters=BASE_MONSTERS + [mob('witch', 5, 1, 1)])
biome('frostbite_hollow', temp=-0.8, fog='#344654', fog_end=38, precipitation=True,
      particles=[('minecraft:snowflake', 0.05), ('minecraft:white_ash', 0.02)],
      ambient=sounds('minecraft:ambient.soul_sand_valley.loop', 'minecraft:ambient.soul_sand_valley.mood', 'minecraft:ambient.cave', 0.004),
      features=[f'{NS}:ice_spike', 'minecraft:trees_grove', 'minecraft:freeze_top_layer'],
      monsters=[mob('stray', 120, 2, 4), mob('zombie', 60, 2, 3), mob('spider', 50, 1, 2), mob('enderman', 20, 1, 2)],
      creature=[mob('polar_bear', 2, 1, 1)])
biome('bone_fields', temp=1.0, fog='#18262a', fog_end=36,
      particles=[('minecraft:ash', 0.02), ('minecraft:soul', 0.0008)],
      ambient=sounds('minecraft:ambient.soul_sand_valley.loop', 'minecraft:ambient.soul_sand_valley.mood', 'minecraft:ambient.soul_sand_valley.additions', 0.0111),
      features=[f'{NS}:fossil', f'{NS}:bone_spire', 'minecraft:patch_soul_fire'],
      monsters=[mob('skeleton', 120, 2, 4), mob('wither_skeleton', 8, 1, 2), mob('zombie', 40, 1, 3), mob('enderman', 20, 1, 2)])
biome('bleeding_grounds', temp=1.6, fog='#2b0405', fog_end=32,
      particles=[('minecraft:crimson_spore', 0.03), ('minecraft:dripping_lava', 0.001)],
      ambient=sounds('minecraft:ambient.crimson_forest.loop', 'minecraft:ambient.crimson_forest.mood', 'minecraft:ambient.crimson_forest.additions', 0.0111),
      features=['minecraft:crimson_forest_vegetation', 'minecraft:weeping_vines'],
      monsters=[mob('zombie', 80, 2, 4), mob('spider', 80, 1, 3), mob('cave_spider', 40, 1, 3), mob('skeleton', 50, 1, 3), mob('enderman', 20, 1, 2)])
biome('gloomcap_grove', temp=0.6, fog='#1d1826', fog_end=32,
      particles=[('minecraft:spore_blossom_air', 0.012), ('minecraft:mycelium', 0.01)],
      ambient=sounds('minecraft:ambient.warped_forest.loop', 'minecraft:ambient.warped_forest.mood', 'minecraft:ambient.warped_forest.additions', 0.0111),
      features=['minecraft:mushroom_island_vegetation', 'minecraft:spore_blossom', 'minecraft:glow_lichen'],
      monsters=BASE_MONSTERS + [mob('slime', 20, 1, 2)])
biome('obsidian_spires', temp=1.4, fog='#130d17', fog_end=46,
      particles=[('minecraft:ash', 0.03), ('minecraft:reverse_portal', 0.002)],
      ambient=sounds('minecraft:ambient.basalt_deltas.loop', 'minecraft:ambient.basalt_deltas.mood', 'minecraft:ambient.cave', 0.005),
      features=['minecraft:small_basalt_columns', 'minecraft:large_basalt_columns', f'{NS}:crying_obsidian'],
      monsters=[mob('enderman', 80, 1, 3), mob('skeleton', 60, 1, 3), mob('zombie', 60, 1, 3), mob('creeper', 40, 1, 2)])
biome('the_abyss', temp=0.2, fog='#000000', fog_end=20,
      particles=[('minecraft:ash', 0.004)],
      ambient=sounds('minecraft:ambient.soul_sand_valley.loop', 'minecraft:ambient.soul_sand_valley.mood', 'minecraft:ambient.cave', 0.008),
      music=None, features=[],
      monsters=[mob('enderman', 60, 1, 2), mob('zombie', 60, 1, 3), mob('spider', 40, 1, 2)])
biome('sculk_depths', temp=0.8, fog='#03090b', fog_end=24,
      particles=[('minecraft:sculk_soul', 0.0006), ('minecraft:ash', 0.004)],
      ambient=sounds(None, 'minecraft:ambient.cave', 'minecraft:ambient.cave', 0.006),
      features=['minecraft:sculk_vein', 'minecraft:sculk_patch_deep_dark'],
      monsters=[mob('zombie', 60, 1, 2), mob('skeleton', 60, 1, 2)])
biome('dripstone_maw', temp=0.8, fog='#100c09', fog_end=30,
      particles=[('minecraft:ash', 0.006)],
      ambient=sounds(None, 'minecraft:ambient.cave', 'minecraft:ambient.cave', 0.006),
      features=['minecraft:dripstone_cluster', 'minecraft:large_dripstone', 'minecraft:pointed_dripstone', 'minecraft:glow_lichen'],
      monsters=BASE_MONSTERS + [mob('cave_spider', 30, 1, 3)])


def rng(a, b): return [a, b]


ANY = rng(-1.0, 1.0)
MID = rng(-0.72, 0.36)
LAND = rng(-0.3, 1.2)       # erosion for everything but the mountains
SURFACE = [
    # name, temperature, humidity, continentalness (= land height), erosion (low = mountains, high = flat)
    ('the_abyss', ANY, ANY, rng(-1.2, -0.72), ANY),
    ('obsidian_spires', ANY, ANY, rng(0.36, 1.2), ANY),
    ('grim_peaks', rng(-0.35, 1.2), ANY, MID, rng(-1.2, -0.3)),
    ('frostbite_hollow', rng(-1.2, -0.35), ANY, MID, ANY),
    # cool
    ('elder_pines', rng(-0.35, 0.0), rng(0.35, 1.2), MID, LAND),
    ('whisper_birches', rng(-0.35, 0.0), rng(0.0, 0.35), MID, LAND),
    ('deadwood_thicket', rng(-0.35, 0.0), rng(-0.35, 0.0), MID, LAND),
    ('hollow_plains', rng(-0.35, 0.35), rng(-1.2, -0.35), MID, LAND),
    # mild
    ('pale_hollow', rng(0.0, 0.35), rng(0.35, 1.2), MID, rng(-0.3, 0.55)),
    ('rotting_mire', rng(0.0, 0.35), rng(0.35, 1.2), MID, rng(0.55, 1.2)),
    ('blackwood_forest', rng(0.0, 0.35), rng(0.0, 0.35), MID, LAND),
    ('gloomcap_grove', rng(0.0, 0.35), rng(-0.35, 0.0), MID, LAND),
    # hot
    ('strangled_jungle', rng(0.35, 1.2), rng(0.35, 1.2), MID, LAND),
    ('bleeding_grounds', rng(0.35, 1.2), rng(0.1, 0.35), MID, LAND),
    ('withered_savanna', rng(0.35, 1.2), rng(-0.15, 0.1), MID, LAND),
    ('bone_fields', rng(0.35, 1.2), rng(-0.45, -0.15), MID, LAND),
    ('ashen_wastes', rng(0.35, 1.2), rng(-1.2, -0.45), MID, LAND),
    # flat ground anywhere mild becomes open plains
    ('hollow_plains', rng(-0.35, 0.35), rng(-1.2, 0.35), MID, rng(0.55, 1.2)),
]
BIOMES = []
for n, t, h, c, e in SURFACE:
    BIOMES.append({'biome': f'{NS}:{n}', 'parameters': {
        'temperature': t, 'humidity': h, 'continentalness': c, 'erosion': e, 'weirdness': ANY, 'depth': 0.0, 'offset': 0.0}})
# deep underground: the cave biomes
for n, w in (('sculk_depths', rng(-1.2, -0.35)), ('dripstone_maw', rng(-0.35, 0.35)), ('crystal_hollows', rng(0.35, 1.2))):
    BIOMES.append({'biome': f'{NS}:{n}', 'parameters': {
        'temperature': ANY, 'humidity': ANY, 'continentalness': rng(-0.72, 1.2), 'erosion': ANY, 'weirdness': w,
        'depth': rng(1.1, 2.0), 'offset': 0.0}})

# ------------------------------------------------------------------ features

put('tags/block/depths_ore_replaceable.json', {'values': [
    'minecraft:deepslate', 'minecraft:blackstone', 'minecraft:tuff', 'minecraft:netherrack', 'minecraft:basalt',
    'minecraft:smooth_basalt', 'minecraft:calcite', 'minecraft:packed_ice', 'minecraft:dripstone_block',
    'minecraft:soul_soil', 'minecraft:stone', 'minecraft:dirt', 'minecraft:andesite']})


def ore(name, size, air_discard, kind='ore'):
    put(f'worldgen/configured_feature/ore_{name}.json', {'type': 'minecraft:' + kind, 'config': {
        'size': size, 'discard_chance_on_air_exposure': air_discard,
        'targets': [{'target': {'predicate_type': 'minecraft:tag_match', 'tag': f'{NS}:depths_ore_replaceable'}, 'state': ORES[name]}]}})


def height_range(lo, hi, kind='uniform'):
    if kind == 'trapezoid':
        return {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:trapezoid', 'min_inclusive': {'absolute': lo}, 'max_inclusive': {'absolute': hi}}}
    return {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': lo}, 'max_inclusive': {'absolute': hi}}}


def placed(name, feature, placement):
    put(f'worldgen/placed_feature/{name}.json', {'feature': feature, 'placement': placement})


# Palladium: upper rock, like iron. Mythril: the middle depths, like diamond. Adamantine: the bottom, single ores.
ore('palladium', 7, 0.0)
ore('mythril', 4, 0.25)
ore('adamantine', 3, 0.6, 'scattered_ore')
placed('ore_palladium', f'{NS}:ore_palladium', [{'type': 'minecraft:count', 'count': 11}, {'type': 'minecraft:in_square'}, height_range(-400, -150, 'trapezoid'), {'type': 'minecraft:biome'}])
placed('ore_mythril', f'{NS}:ore_mythril', [{'type': 'minecraft:count', 'count': 7}, {'type': 'minecraft:in_square'}, height_range(-430, -260), {'type': 'minecraft:biome'}])
placed('ore_adamantine', f'{NS}:ore_adamantine', [{'type': 'minecraft:count', 'count': 2}, {'type': 'minecraft:in_square'}, height_range(-505, -405), {'type': 'minecraft:biome'}])

put('worldgen/configured_feature/crying_obsidian.json', {'type': 'minecraft:ore', 'config': {
    'size': 6, 'discard_chance_on_air_exposure': 0.0,
    'targets': [{'target': {'predicate_type': 'minecraft:tag_match', 'tag': f'{NS}:depths_ore_replaceable'}, 'state': block('crying_obsidian')}]}})
placed('crying_obsidian', f'{NS}:crying_obsidian', [{'type': 'minecraft:count', 'count': 6}, {'type': 'minecraft:in_square'}, height_range(MIN_Y, TOP), {'type': 'minecraft:biome'}])

put('worldgen/configured_feature/dead_trunk.json', {'type': 'minecraft:block_column', 'config': {
    'direction': 'up', 'allowed_placement': {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'}, 'prioritize_tip': False,
    'layers': [{'height': {'type': 'minecraft:uniform', 'min_inclusive': 4, 'max_inclusive': 13},
                'provider': {'type': 'minecraft:weighted_state_provider', 'entries': [
                    {'weight': 3, 'data': block('stripped_spruce_log', axis='y')}, {'weight': 2, 'data': block('spruce_log', axis='y')},
                    {'weight': 1, 'data': block('stripped_dark_oak_log', axis='y')}]}}]}})
placed('dead_trunk', f'{NS}:dead_trunk', [{'type': 'minecraft:count', 'count': 5}, {'type': 'minecraft:in_square'},
                                          {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR_WG'}, {'type': 'minecraft:biome'}])
placed('lone_trunk', f'{NS}:dead_trunk', [{'type': 'minecraft:rarity_filter', 'chance': 3}, {'type': 'minecraft:in_square'},
                                          {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR_WG'}, {'type': 'minecraft:biome'}])
placed('geode', 'minecraft:amethyst_geode', [{'type': 'minecraft:rarity_filter', 'chance': 5}, {'type': 'minecraft:in_square'}, height_range(-480, -200), {'type': 'minecraft:biome'}])
placed('ice_spike', 'minecraft:ice_spike', [{'type': 'minecraft:rarity_filter', 'chance': 2}, {'type': 'minecraft:in_square'}, {'type': 'minecraft:heightmap', 'heightmap': 'MOTION_BLOCKING'}, {'type': 'minecraft:biome'}])
placed('monster_room', 'minecraft:monster_room', [{'type': 'minecraft:count', 'count': 3}, {'type': 'minecraft:in_square'}, height_range(MIN_Y + 8, -150), {'type': 'minecraft:biome'}])
placed('fossil', 'minecraft:fossil_coal', [{'type': 'minecraft:rarity_filter', 'chance': 3}, {'type': 'minecraft:in_square'},
                                         {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR_WG'},
                                         {'type': 'minecraft:random_offset', 'xz_spread': 0, 'y_spread': -4}, {'type': 'minecraft:biome'}])
# bone pillars rising out of the soul soil, like ribs of something huge
put('worldgen/configured_feature/bone_spire.json', {'type': 'minecraft:block_column', 'config': {
    'direction': 'up', 'allowed_placement': {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'}, 'prioritize_tip': True,
    'layers': [{'height': {'type': 'minecraft:uniform', 'min_inclusive': 3, 'max_inclusive': 9},
                'provider': {'type': 'minecraft:simple_state_provider', 'state': block('bone_block', axis='y')}}]}})
placed('bone_spire', f'{NS}:bone_spire', [{'type': 'minecraft:count', 'count': 2}, {'type': 'minecraft:in_square'},
                                          {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR_WG'}, {'type': 'minecraft:biome'}])

# ------------------------------------------------------------------ surface rules


def cond(c, then): return {'type': 'minecraft:condition', 'if_true': c, 'then_run': then}
def seq(*rules): return {'type': 'minecraft:sequence', 'sequence': list(rules)}
def put_block(name, **p): return {'type': 'minecraft:block', 'result_state': block(name, **p)}
def biome_is(*names): return {'type': 'minecraft:biome', 'biome_is': [f'{NS}:{n}' for n in names]}


FLOOR = {'type': 'minecraft:stone_depth', 'add_surface_depth': False, 'offset': 0, 'secondary_depth_range': 0, 'surface_type': 'floor'}
UNDER = {'type': 'minecraft:stone_depth', 'add_surface_depth': True, 'offset': 0, 'secondary_depth_range': 0, 'surface_type': 'floor'}
CEIL = {'type': 'minecraft:stone_depth', 'add_surface_depth': False, 'offset': 0, 'secondary_depth_range': 0, 'surface_type': 'ceiling'}


def patch(noise_name, lo, hi): return {'type': 'minecraft:noise_threshold', 'noise': f'minecraft:{noise_name}', 'min_threshold': lo, 'max_threshold': hi}


SURFACE_RULE = seq(
    cond({'type': 'minecraft:vertical_gradient', 'random_name': f'{NS}:bedrock_floor', 'true_at_and_below': {'above_bottom': 0},
          'false_at_and_above': {'above_bottom': 5}}, put_block('bedrock')),
    cond(biome_is('ashen_wastes'), seq(
        cond(FLOOR, seq(cond(patch('surface', -0.2, 0.25), put_block('tuff')), put_block('gravel'))),
        cond(UNDER, put_block('tuff')))),
    cond(biome_is('hollow_plains', 'elder_pines', 'whisper_birches', 'strangled_jungle', 'blackwood_forest', 'deadwood_thicket', 'pale_hollow', 'gloomcap_grove', 'withered_savanna', 'rotting_mire'), cond(UNDER, cond({'type': 'minecraft:steep'},
         seq(cond(patch('surface', 0.15, 1.0), put_block('andesite')), cond(patch('surface', -0.3, -0.05), put_block('tuff')), put_block('stone'))))),
    cond(biome_is('withered_savanna'), seq(
        cond(FLOOR, seq(cond(patch('surface', -0.1, 0.35), put_block('coarse_dirt')), put_block('grass_block', snowy=False))),
        cond(UNDER, put_block('dirt')))),
    cond(biome_is('rotting_mire'), seq(
        cond(FLOOR, seq(cond(patch('surface', 0.1, 0.4), put_block('moss_block')), put_block('mud'))),
        cond(UNDER, seq(cond(patch('surface', -0.2, 0.2), put_block('mud')), put_block('dirt'))))),
    cond(biome_is('crystal_hollows'), seq(
        cond(FLOOR, seq(cond(patch('surface', 0.2, 1.0), put_block('calcite')), put_block('smooth_basalt'))),
        cond(CEIL, put_block('calcite')))),
    cond(biome_is('hollow_plains'), seq(
        cond(FLOOR, seq(cond(patch('surface', 0.25, 0.45), put_block('coarse_dirt')), put_block('grass_block', snowy=False))),
        cond(UNDER, put_block('dirt')))),
    cond(biome_is('grim_peaks'), seq(
        cond({'type': 'minecraft:y_above', 'anchor': {'absolute': -135}, 'surface_depth_multiplier': 0, 'add_stone_depth': False},
             cond(FLOOR, seq(cond(patch('powder_snow', 0.45, 0.6), put_block('powder_snow')), put_block('snow_block')))),
        cond(FLOOR, seq(cond(patch('surface', -0.15, 0.15), put_block('gravel')), cond(patch('calcite', -0.1, 0.1), put_block('calcite')), put_block('stone'))),
        cond(UNDER, seq(cond(patch('surface', 0.2, 1.0), put_block('andesite')), put_block('stone'))))),
    cond(biome_is('elder_pines'), seq(
        cond(FLOOR, seq(cond(patch('surface', -0.1, 0.3), put_block('coarse_dirt')), put_block('podzol', snowy=False))),
        cond(UNDER, put_block('dirt')))),
    cond(biome_is('whisper_birches'), seq(
        cond(FLOOR, put_block('grass_block', snowy=False)),
        cond(UNDER, put_block('dirt')))),
    cond(biome_is('strangled_jungle'), seq(
        cond(FLOOR, seq(cond(patch('surface', 0.2, 0.45), put_block('moss_block')), cond(patch('surface', -0.35, -0.15), put_block('mud')), put_block('grass_block', snowy=False))),
        cond(UNDER, put_block('dirt')))),
    cond(biome_is('blackwood_forest'), seq(
        cond(FLOOR, seq(cond(patch('surface', 0.15, 0.5), put_block('podzol', snowy=False)), put_block('grass_block', snowy=False))),
        cond(UNDER, put_block('dirt')))),
    cond(biome_is('deadwood_thicket'), seq(
        cond(FLOOR, seq(cond(patch('surface', -0.1, 0.25), put_block('coarse_dirt')), cond(patch('patch', 0.3, 1.0), put_block('rooted_dirt')), put_block('podzol', snowy=False))),
        cond(UNDER, put_block('dirt')))),
    cond(biome_is('pale_hollow'), seq(
        cond(FLOOR, seq(cond(patch('patch', 0.2, 1.0), put_block('pale_moss_block')), put_block('grass_block', snowy=False))),
        cond(UNDER, put_block('dirt')))),
    cond(biome_is('frostbite_hollow'), seq(
        cond(FLOOR, seq(cond(patch('powder_snow', 0.45, 0.58), put_block('powder_snow')), put_block('snow_block'))),
        cond(UNDER, seq(cond(patch('packed_ice', -0.5, 0.2), put_block('packed_ice')), put_block('snow_block'))),
        cond(CEIL, put_block('packed_ice')))),
    cond(biome_is('bone_fields'), seq(
        cond(FLOOR, seq(cond(patch('soul_sand_layer', -0.1, 0.3), put_block('soul_sand')), put_block('soul_soil'))),
        cond(UNDER, put_block('soul_soil')))),
    cond(biome_is('bleeding_grounds'), seq(
        cond(FLOOR, put_block('crimson_nylium')),
        put_block('netherrack'))),
    cond(biome_is('gloomcap_grove'), seq(
        cond(FLOOR, put_block('mycelium', snowy=False)),
        cond(UNDER, put_block('dirt')))),
    cond(biome_is('obsidian_spires'), seq(
        cond(FLOOR, seq(cond(patch('surface', 0.3, 1.0), put_block('basalt', axis='y')), put_block('blackstone'))),
        put_block('blackstone'))),
    cond(biome_is('the_abyss'), seq(
        cond(FLOOR, put_block('smooth_basalt')))),
    cond(biome_is('sculk_depths'), seq(
        cond(FLOOR, put_block('sculk')),
        cond(CEIL, put_block('sculk')))),
    cond(biome_is('dripstone_maw'), seq(
        cond(FLOOR, put_block('dripstone_block')),
        cond(CEIL, put_block('dripstone_block')))),
    # the bottom of the world: blackstone
    cond({'type': 'minecraft:not', 'invert': {'type': 'minecraft:y_above', 'anchor': {'absolute': -440}, 'surface_depth_multiplier': 0, 'add_stone_depth': False}},
         put_block('blackstone')),
)

put('worldgen/noise_settings/depths.json', {
    'aquifers_enabled': False,
    'default_block': block('deepslate', axis='y'),
    # a sea of lava at the very bottom of the deepest pits and caves
    'default_fluid': block('lava', level=0),
    'disable_mob_generation': False,
    'legacy_random_source': False,
    'noise': {'min_y': MIN_Y, 'height': HEIGHT, 'size_horizontal': 1, 'size_vertical': 2},
    'noise_router': ROUTER,
    'ore_veins_enabled': False,
    'sea_level': -492,
    'spawn_target': [],
    'surface_rule': SURFACE_RULE,
})

# ------------------------------------------------------------------ the dimension

put('dimension_type/depths.json', {
    'ambient_light': 0.0,
    'attributes': {
        'minecraft:visual/fog_color': '#030304',
        'minecraft:visual/sky_color': '#000000',
        'minecraft:visual/fog_start_distance': 0.0,
        'minecraft:visual/fog_end_distance': 40.0,
        'minecraft:visual/sky_fog_end_distance': 40.0,
        'minecraft:visual/ambient_light_color': '#050505',
        'minecraft:visual/sky_light_color': '#000000',
        'minecraft:visual/sky_light_factor': 0.0,
        'minecraft:gameplay/sky_light_level': 0.0,
        'minecraft:gameplay/bed_rule': {'can_set_spawn': 'never', 'can_sleep': 'never', 'explodes': True},
        'minecraft:gameplay/respawn_anchor_works': False,
        'minecraft:gameplay/can_start_raid': False,
        'minecraft:gameplay/monsters_burn': False,
        'minecraft:audio/ambient_sounds': sounds(None, 'minecraft:ambient.cave', 'minecraft:ambient.cave', 0.004),
    },
    'coordinate_scale': 1.0,
    'has_ceiling': False,
    'has_ender_dragon_fight': False,
    'has_fixed_time': True,
    'has_skylight': False,
    'height': HEIGHT,
    'infiniburn': '#minecraft:infiniburn_overworld',
    'logical_height': HEIGHT,
    'min_y': MIN_Y,
    'monster_spawn_block_light_limit': 0,
    'monster_spawn_light_level': {'type': 'minecraft:uniform', 'min_inclusive': 0, 'max_inclusive': 7},
    'skybox': 'none',
    'timelines': '#minecraft:in_nether',
})
put('dimension/depths.json', {
    'type': f'{NS}:depths',
    'generator': {'type': 'minecraft:noise', 'settings': f'{NS}:depths',
                  'biome_source': {'type': 'minecraft:multi_noise', 'biomes': BIOMES}},
})

# ------------------------------------------------------------------ write

if os.path.exists(ROOT):
    shutil.rmtree(ROOT)
paths = []
for rel, obj in files.items():
    p = os.path.join(ROOT, 'data', NS, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w') as f:
        json.dump(obj, f, indent=1)
    paths.append('data/' + NS + '/' + rel)
with open(os.path.join(ROOT, 'pack.mcmeta'), 'w') as f:
    json.dump({'pack': {'description': 'Authority SMP: the Depths', 'pack_format': 107, 'min_format': [107, 0], 'max_format': [107, 1]}}, f, indent=1)
paths.append('pack.mcmeta')
with open(os.path.join(ROOT, 'files.txt'), 'w') as f:
    f.write('\n'.join(sorted(paths)) + '\n')
print(len(paths), 'files')
