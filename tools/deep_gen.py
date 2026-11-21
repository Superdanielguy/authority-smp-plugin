"""
Generates the deep caves datapack (src/main/resources/depths/): the overworld goes down to bedrock at y -256.
Everything vanilla above -64 is left as it is (same noise, same biomes); under it is a new deep layer with its own
cave systems (slim winding tunnels, chasms, now and then a huge cathedral cavern, a lava sea at the very bottom),
thirteen new cave biomes and the three ores (palladium, mythril, adamantine).

Run: python3 tools/deep_gen.py   (vanilla 26.2 data it builds on is in tools/vanilla/)
"""
import json, os, shutil, copy

HERE = os.path.dirname(__file__)
ROOT = os.path.join(HERE, '..', 'src', 'main', 'resources', 'depths')
NS = 'authority'
MIN_Y, TOP = -256, 320          # the overworld's new bottom (bedrock) and its usual top
HEIGHT = TOP - MIN_Y            # 576
DEEP_TOP = -64                  # vanilla's old bottom: the deep layer is under it

files = {}


def put(path, obj): files[path] = obj


def vanilla(name): return json.load(open(os.path.join(HERE, 'vanilla', name)))


def block(name, **props):
    d = {'Name': name if ':' in name else 'minecraft:' + name}
    if props: d['Properties'] = {k: str(v).lower() for k, v in props.items()}
    return d


def stem(n, e, s, w): return block('mushroom_stem', up=True, down=True, north=n, east=e, south=s, west=w)


ORES = {'palladium': stem(False, True, True, True), 'mythril': stem(False, False, True, True), 'adamantine': stem(False, False, False, True)}

# ------------------------------------------------------------------ density helpers


def noise(name, xz=1.0, y=0.0, ns=NS): return {'type': 'minecraft:noise', 'noise': f'{ns}:{name}', 'xz_scale': xz, 'y_scale': y}
def add(a, b): return {'type': 'minecraft:add', 'argument1': a, 'argument2': b}
def mul(a, b): return {'type': 'minecraft:mul', 'argument1': a, 'argument2': b}
def mn(a, b): return {'type': 'minecraft:min', 'argument1': a, 'argument2': b}
def mx(a, b): return {'type': 'minecraft:max', 'argument1': a, 'argument2': b}
def ab(a): return {'type': 'minecraft:abs', 'argument': a}
def clamp(a, lo, hi): return {'type': 'minecraft:clamp', 'input': a, 'min': lo, 'max': hi}
def ygrad(y0, y1, v0, v1): return {'type': 'minecraft:y_clamped_gradient', 'from_y': y0, 'to_y': y1, 'from_value': v0, 'to_value': v1}
def ref(n): return f'{NS}:deep/{n}'


for n, octave, amps in (('caverns', -7, [1.0, 0.6, 0.4, 0.2]), ('tunnel_a', -7, [1.0, 0.5]), ('tunnel_b', -7, [1.0, 0.5]),
                        ('tunnel_c', -6, [1.0, 0.5]), ('tunnel_d', -6, [1.0, 0.5]), ('chasm', -8, [1.0, 0.5, 0.25]),
                        ('chasm_break', -6, [1.0, 0.5]), ('cathedral', -9, [1.0, 0.8, 0.4]), ('pillars', -4, [1.0, 0.5]),
                        ('roughness', -5, [1.0, 0.5, 0.25]), ('tunnel_e', -6, [1.0, 0.5]), ('tunnel_f', -6, [1.0, 0.5]), ('shaft', -6, [1.0, 0.5]), ('biome_t', -7, [1.0, 1.0, 0.5]), ('biome_h', -7, [1.0, 1.0, 0.5])):
    put(f'worldgen/noise/{n}.json', {'firstOctave': octave, 'amplitudes': amps})

# the deep layer's caves (negative = air). Sealed off above -46 (vanilla takes over) and near the bedrock floor.
# big caves: flatter and rarer than the tunnels
put('worldgen/density_function/deep/caverns.json', add(mul(3.0, noise('caverns', 1.3, 2.6)), 1.3))
put('worldgen/density_function/deep/tunnels.json', add(mul(14.0, mx(ab(noise('tunnel_a', 1.0, 1.3)), ab(noise('tunnel_b', 1.0, 1.3)))), -1.3))
put('worldgen/density_function/deep/burrows.json', add(mul(16.0, mx(ab(noise('tunnel_c', 1.3, 1.6)), ab(noise('tunnel_d', 1.3, 1.6)))), -1.15))
put('worldgen/density_function/deep/crawlways.json', add(mul(18.0, mx(ab(noise('tunnel_e', 1.7, 1.1)), ab(noise('tunnel_f', 1.7, 1.1)))), -1.1))
# chasms: tall narrow cracks where a flat noise crosses zero, broken up so they don't run forever
put('worldgen/density_function/deep/chasms.json', add(add(mul(30.0, ab(noise('chasm', 1.0, 0.0))), -0.4),
                                                      mul(2.0, clamp(noise('chasm_break', 1.0, 0.6), 0.0, 1.0))))
# cathedrals: in some regions the rock opens into enormous halls, with stone pillars left standing
put('worldgen/density_function/deep/cathedral.json', add(
    mul(-1.0, clamp(mul(5.0, add(noise('cathedral', 1.0, 0.0), -0.62)), 0.0, 2.4)),
    add(clamp(mul(9.0, add(noise('pillars', 1.0, 0.0), -0.45)), 0.0, 3.0), add(0.4, mul(0.6, noise('roughness', 1.5, 1.5))))))
put('worldgen/density_function/deep/caves.json',
    mn(mn(mn(ref('caverns'), ref('tunnels')), ref('crawlways')), mn(mn(ref('burrows'), ref('chasms')), ref('cathedral'))))
put('worldgen/density_function/deep/final.json', {'type': 'minecraft:interpolated', 'argument': add(
    ref('caves'),
    add(add(mul(ygrad(-62, -46, 0.0, 8.0),       # solid above: vanilla's caves are up there...
                clamp(add(1.0, mul(-5.0, add(noise('shaft', 1.0, 0.0), -0.5))), 0.0, 1.0)),   # ...except where a shaft breaks through to them
            ygrad(-24, -10, 0.0, 10.0)),
        ygrad(MIN_Y, MIN_Y + 18, 6.0, 0.0)))})      # solid down at the bedrock

# ------------------------------------------------------------------ biomes

ORDER = {
    2: [f'{NS}:deep_ice_spike', f'{NS}:deep_cobwebs', f'{NS}:deep_jungle_leaves'],
    3: [f'{NS}:deep_geode', f'{NS}:deep_fossil', f'{NS}:deep_fossil_diamonds', f'{NS}:deep_bone_spire', f'{NS}:deep_marble_pillar', f'{NS}:deep_monster_room'],
    4: [f'{NS}:deep_delta', f'{NS}:deep_small_basalt_columns', f'{NS}:deep_large_basalt_columns', f'{NS}:deep_sulfur_pool', f'{NS}:deep_sulfur_spikes'],
    6: [f'{NS}:deep_ore_coal', f'{NS}:deep_ore_iron', f'{NS}:deep_ore_copper', f'{NS}:deep_ore_gold', f'{NS}:deep_ore_redstone', f'{NS}:deep_ore_lapis',
        f'{NS}:deep_ore_diamond', f'{NS}:deep_ore_emerald', f'{NS}:ore_palladium', f'{NS}:ore_mythril', f'{NS}:ore_adamantine', f'{NS}:deep_crying_obsidian', f'{NS}:deep_magma', f'{NS}:deep_blue_ice'],
    7: [f'{NS}:deep_sculk_vein', f'{NS}:deep_sculk_patch', f'{NS}:deep_dripstone_cluster', f'{NS}:deep_large_dripstone',
        f'{NS}:deep_pointed_dripstone', f'{NS}:deep_soul_fire', f'{NS}:deep_glow_lichen', f'{NS}:deep_lavafall', f'{NS}:deep_sulfur_spring'],
    9: [f'{NS}:deep_glowshroom', f'{NS}:deep_huge_brown_mushroom', f'{NS}:deep_huge_red_mushroom', f'{NS}:deep_small_mushrooms', f'{NS}:deep_glow_plants',
        f'{NS}:deep_skulls', f'{NS}:deep_dead_bushes', f'{NS}:deep_azaleas', f'{NS}:deep_crimson_vegetation', f'{NS}:deep_weeping_vines',
        f'{NS}:deep_moss', f'{NS}:deep_moss_ceiling', f'{NS}:deep_clay_pool', f'{NS}:deep_azalea_roots', f'{NS}:deep_pale_moss', f'{NS}:deep_eyeblossoms',
        f'{NS}:deep_spore_blossom', f'{NS}:deep_cave_vines'],
}
COMMON = [f'{NS}:deep_monster_room', f'{NS}:ore_palladium', f'{NS}:ore_mythril', f'{NS}:ore_adamantine'] + \
    [f'{NS}:deep_ore_{o}' for o in ('coal', 'iron', 'copper', 'gold', 'redstone', 'lapis', 'diamond', 'emerald')]


def steps(extra):
    want = set(COMMON) | set(f'{NS}:deep_{e}' if ':' not in e else e for e in extra)
    out = [[] for _ in range(11)]
    for s, lst in ORDER.items(): out[s] = [f for f in lst if f in want]
    return out


def mob(t, w, lo, hi): return {'type': 'minecraft:' + t, 'weight': w, 'minCount': lo, 'maxCount': hi}


MONSTERS = [mob('zombie', 100, 2, 4), mob('skeleton', 80, 2, 4), mob('spider', 60, 1, 3), mob('creeper', 60, 1, 2), mob('enderman', 25, 1, 2)]


def sounds(loop=None, mood='minecraft:ambient.cave', additions='minecraft:ambient.cave', chance=0.006):
    a = {'mood': {'block_search_extent': 8, 'offset': 2.0, 'sound': mood, 'tick_delay': 3000}}
    if loop: a['loop'] = loop
    if additions: a['additions'] = {'sound': additions, 'tick_chance': chance}
    return a


DEEP = []


def biome(name, *, fog, fog_end, features=(), particles=(), ambient=None, music='minecraft:music.overworld.deep_dark',
          monsters=None, temp=0.8, extra=None):
    DEEP.append(name)
    attrs = {
        'minecraft:visual/fog_color': fog,
        'minecraft:visual/fog_start_distance': 0.0,
        'minecraft:visual/fog_end_distance': float(fog_end),
        'minecraft:visual/water_fog_color': '#05080c',
        'minecraft:audio/ambient_sounds': ambient or sounds(),
        'minecraft:audio/background_music': {'default': {'sound': music, 'min_delay': 6000, 'max_delay': 18000}} if music else {},
    }
    if particles: attrs['minecraft:visual/ambient_particles'] = [{'particle': {'type': p}, 'probability': pr} for p, pr in particles]
    if extra: attrs.update(extra)
    put(f'worldgen/biome/{name}.json', {
        'attributes': attrs, 'carvers': [], 'downfall': 0.0, 'effects': {'water_color': '#1a2a3a', 'grass_color': '#3d4438', 'foliage_color': '#2f3a2a'},
        'features': steps(features), 'has_precipitation': False, 'spawn_costs': {},
        'spawners': {'ambient': [mob('bat', 10, 2, 4)], 'axolotls': [], 'creature': [], 'misc': [], 'monster': monsters or MONSTERS,
                     'underground_water_creature': [], 'water_ambient': [], 'water_creature': []},
        'temperature': temp})


biome('sculk_hive', fog='#03090b', fog_end=22, features=['sculk_vein', 'sculk_patch'],
      particles=[('minecraft:sculk_soul', 0.0008), ('minecraft:ash', 0.004)],
      monsters=[mob('zombie', 60, 1, 2), mob('skeleton', 60, 1, 2)])
biome('crystal_hollows', fog='#0c0814', fog_end=34, features=['geode', 'glow_lichen', 'cave_vines'],
      particles=[('minecraft:end_rod', 0.0008), ('minecraft:ash', 0.003)],
      ambient=sounds(None, 'minecraft:ambient.cave', 'minecraft:block.amethyst_block.chime', 0.008))
biome('frozen_abyss', fog='#2a3a46', fog_end=30, temp=-0.7, features=['ice_spike', 'blue_ice'],
      particles=[('minecraft:snowflake', 0.03), ('minecraft:white_ash', 0.01)],
      ambient=sounds('minecraft:ambient.soul_sand_valley.loop', 'minecraft:ambient.soul_sand_valley.mood', 'minecraft:ambient.cave'),
      monsters=[mob('stray', 120, 2, 4), mob('zombie', 50, 1, 3), mob('spider', 40, 1, 2)])
biome('bone_ossuary', fog='#16242a', fog_end=26, features=['fossil', 'fossil_diamonds', 'bone_spire', 'soul_fire', 'skulls', 'cobwebs'],
      particles=[('minecraft:ash', 0.02), ('minecraft:soul', 0.001)],
      ambient=sounds('minecraft:ambient.soul_sand_valley.loop', 'minecraft:ambient.soul_sand_valley.mood', 'minecraft:ambient.soul_sand_valley.additions', 0.0111),
      monsters=[mob('skeleton', 120, 2, 4), mob('wither_skeleton', 10, 1, 2), mob('zombie', 40, 1, 3)])
biome('magma_rift', fog='#2a0d04', fog_end=32, temp=2.0, features=['delta', 'small_basalt_columns', 'large_basalt_columns', 'magma', 'lavafall'],
      particles=[('minecraft:ash', 0.03), ('minecraft:lava', 0.0008)],
      ambient=sounds('minecraft:ambient.basalt_deltas.loop', 'minecraft:ambient.basalt_deltas.mood', 'minecraft:ambient.basalt_deltas.additions', 0.0111),
      monsters=[mob('magma_cube', 80, 1, 3), mob('blaze', 10, 1, 1), mob('skeleton', 50, 1, 3), mob('zombie', 50, 1, 3)])
biome('weeping_grotto', fog='#2b0405', fog_end=26, temp=1.5, features=['crimson_vegetation', 'weeping_vines'],
      particles=[('minecraft:crimson_spore', 0.03)],
      ambient=sounds('minecraft:ambient.crimson_forest.loop', 'minecraft:ambient.crimson_forest.mood', 'minecraft:ambient.crimson_forest.additions', 0.0111))
biome('fungal_hollows', fog='#1d1826', fog_end=30, features=['huge_brown_mushroom', 'huge_red_mushroom', 'small_mushrooms', 'spore_blossom', 'glow_lichen'],
      particles=[('minecraft:spore_blossom_air', 0.012), ('minecraft:mycelium', 0.01)],
      ambient=sounds('minecraft:ambient.warped_forest.loop', 'minecraft:ambient.warped_forest.mood', 'minecraft:ambient.warped_forest.additions', 0.0111),
      monsters=MONSTERS + [mob('slime', 30, 1, 2)])
biome('dripstone_maw', fog='#100c09', fog_end=30, features=['dripstone_cluster', 'large_dripstone', 'pointed_dripstone', 'glow_lichen'],
      particles=[('minecraft:ash', 0.006)], monsters=MONSTERS + [mob('cave_spider', 30, 1, 3)])
biome('pale_burrows', fog='#2c2c2b', fog_end=24, features=['pale_moss', 'eyeblossoms', 'moss_ceiling', 'cobwebs'],
      particles=[('minecraft:white_ash', 0.012)],
      extra={'minecraft:gameplay/eyeblossom_open': 'true'})
biome('rotting_gardens', fog='#0f140c', fog_end=26, features=['moss', 'moss_ceiling', 'clay_pool', 'azalea_roots', 'azaleas', 'cave_vines', 'small_mushrooms'],
      particles=[('minecraft:spore_blossom_air', 0.008)],
      monsters=MONSTERS + [mob('bogged', 40, 1, 3), mob('cave_spider', 30, 1, 2)])
biome('sulfur_pits', fog='#3a3410', fog_end=24, temp=1.6, features=['sulfur_pool', 'sulfur_spikes', 'sulfur_spring'],
      particles=[('minecraft:white_ash', 0.03), ('minecraft:ash', 0.01)],
      ambient=sounds('minecraft:ambient.basalt_deltas.loop', 'minecraft:ambient.cave', 'minecraft:ambient.basalt_deltas.additions', 0.008))
biome('obsidian_maw', fog='#130d17', fog_end=30, features=['crying_obsidian'],
      particles=[('minecraft:reverse_portal', 0.003), ('minecraft:ash', 0.02)],
      monsters=[mob('enderman', 100, 1, 3), mob('skeleton', 50, 1, 3), mob('zombie', 50, 1, 3)])
biome('glowshroom_grotto', fog='#0b2a4a', fog_end=42, features=['glowshroom', 'glow_plants', 'glow_lichen', 'cave_vines'],
      particles=[('minecraft:glow', 0.012), ('minecraft:warped_spore', 0.03)],
      ambient=sounds('minecraft:ambient.warped_forest.loop', 'minecraft:ambient.warped_forest.mood', 'minecraft:block.amethyst_block.chime', 0.006),
      monsters=MONSTERS + [mob('slime', 40, 1, 3)])
biome('spider_nest', fog='#151515', fog_end=20, features=['cobwebs', 'skulls'],
      particles=[('minecraft:white_ash', 0.01)],
      monsters=[mob('cave_spider', 120, 2, 4), mob('spider', 100, 1, 3), mob('skeleton', 30, 1, 2)])
biome('granite_halls', fog='#2a1612', fog_end=34, features=['glow_lichen'],
      particles=[('minecraft:ash', 0.01)])
biome('marble_halls', fog='#2b2a28', fog_end=40, features=['marble_pillar', 'glow_lichen'],
      particles=[('minecraft:white_ash', 0.01)],
      monsters=MONSTERS + [mob('husk', 30, 1, 2)])
biome('jungle_depths', fog='#0d1f0b', fog_end=26, features=['jungle_leaves', 'moss', 'moss_ceiling', 'azaleas', 'cave_vines', 'clay_pool'],
      particles=[('minecraft:spore_blossom_air', 0.012)],
      ambient=sounds('minecraft:ambient.warped_forest.loop', 'minecraft:ambient.cave', 'minecraft:ambient.cave'),
      monsters=MONSTERS + [mob('cave_spider', 40, 1, 3), mob('bogged', 30, 1, 2)])
biome('sandstone_crypts', fog='#3a2f1c', fog_end=30, temp=1.8, features=['dead_bushes', 'cobwebs', 'fossil'],
      particles=[('minecraft:white_ash', 0.02)],
      ambient=sounds('minecraft:ambient.soul_sand_valley.loop', 'minecraft:ambient.cave', 'minecraft:ambient.cave'),
      monsters=[mob('husk', 120, 2, 4), mob('skeleton', 60, 1, 3), mob('cave_spider', 30, 1, 2)])
biome('the_hollow', fog='#000000', fog_end=18, music=None, features=[],
      particles=[('minecraft:ash', 0.004)],
      ambient=sounds('minecraft:ambient.soul_sand_valley.loop', 'minecraft:ambient.soul_sand_valley.mood', 'minecraft:ambient.cave', 0.01),
      monsters=[mob('enderman', 60, 1, 2), mob('zombie', 60, 1, 3), mob('spider', 40, 1, 2)])


def rng(a, b): return [a, b]


ANY = rng(-1.0, 1.0)
DEPTH = rng(1.95, 2.0)          # vanilla's depth plus the extra below -64: only reached down in the deep layer
# the deep layer picks its biomes from its own two noises (see the router below), which change every hundred blocks
# or so sideways and also going down, so all of them turn up close together
TB = [rng(-2.0, -0.3), rng(-0.3, -0.1), rng(-0.1, 0.1), rng(0.1, 0.3), rng(0.3, 2.0)]
HB = [rng(-2.0, -0.2), rng(-0.2, 0.0), rng(0.0, 0.2), rng(0.2, 2.0)]
GRID = [['frozen_abyss', 'crystal_hollows', 'sculk_hive', 'glowshroom_grotto'],
        ['dripstone_maw', 'spider_nest', 'pale_burrows', 'jungle_depths'],
        ['the_hollow', 'bone_ossuary', 'fungal_hollows', 'rotting_gardens'],
        ['granite_halls', 'obsidian_maw', 'marble_halls', 'sandstone_crypts'],
        ['magma_rift', 'sulfur_pits', 'weeping_grotto', 'crystal_hollows']]
PLACE = [(GRID[i][j], TB[i], HB[j]) for i in range(5) for j in range(4)]
DEEP_PARAMS = [{'biome': f'{NS}:{n}', 'parameters': {'temperature': t, 'humidity': h, 'continentalness': ANY, 'erosion': ANY,
                                                     'weirdness': ANY, 'depth': DEPTH, 'offset': 0.0}} for n, t, h in PLACE]

# ------------------------------------------------------------------ features

put('tags/block/deep_ore_replaceable.json', {'values': [
    'minecraft:deepslate', 'minecraft:blackstone', 'minecraft:tuff', 'minecraft:netherrack', 'minecraft:basalt', 'minecraft:smooth_basalt',
    'minecraft:calcite', 'minecraft:packed_ice', 'minecraft:dripstone_block', 'minecraft:soul_soil', 'minecraft:stone', 'minecraft:mud',
    'minecraft:granite', 'minecraft:diorite', 'minecraft:sandstone', 'minecraft:quartz_block']})
DEEP_RANGE = (MIN_Y + 6, DEEP_TOP - 4)


def hr(lo, hi, kind='uniform'):
    return {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:' + kind, 'min_inclusive': {'absolute': lo}, 'max_inclusive': {'absolute': hi}}}


def placed(name, feature, placement): put(f'worldgen/placed_feature/{name}.json', {'feature': feature, 'placement': placement})


def scan(direction, target=None):
    return {'type': 'minecraft:environment_scan', 'direction_of_search': direction, 'max_steps': 16,
            'allowed_search_condition': {'type': 'minecraft:matching_block_tag', 'tag': 'minecraft:air'},
            'target_condition': target or {'type': 'minecraft:solid'}}


def on_floor(name, feature, count, lo=DEEP_RANGE[0], hi=DEEP_RANGE[1]):
    placed(f'deep_{name}', feature, [{'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'}, hr(lo, hi), scan('down'),
                                    {'type': 'minecraft:random_offset', 'xz_spread': 0, 'y_spread': 1}, {'type': 'minecraft:biome'}])


def on_ceiling(name, feature, count, target=None):
    placed(f'deep_{name}', feature, [{'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'}, hr(*DEEP_RANGE), scan('up', target),
                                    {'type': 'minecraft:random_offset', 'xz_spread': 0, 'y_spread': -1}, {'type': 'minecraft:biome'}])


def anywhere(name, feature, count, lo=DEEP_RANGE[0], hi=DEEP_RANGE[1], rarity=None):
    p = [{'type': 'minecraft:rarity_filter', 'chance': rarity}] if rarity else [{'type': 'minecraft:count', 'count': count}]
    placed(f'deep_{name}', feature, p + [{'type': 'minecraft:in_square'}, hr(lo, hi), {'type': 'minecraft:biome'}])


def every_layer(name, feature, count):
    placed(f'deep_{name}', feature, [{'type': 'minecraft:count_on_every_layer', 'count': count}, {'type': 'minecraft:biome'}])


def ore(name, state, size, discard, kind='ore'):
    put(f'worldgen/configured_feature/{name}.json', {'type': 'minecraft:' + kind, 'config': {
        'size': size, 'discard_chance_on_air_exposure': discard,
        'targets': [{'target': {'predicate_type': 'minecraft:tag_match', 'tag': f'{NS}:deep_ore_replaceable'}, 'state': state}]}})


# the ores: palladium in the upper deep layer, mythril in the middle, adamantine down by the bedrock
ore('ore_palladium', ORES['palladium'], 8, 0.0)
ore('ore_mythril', ORES['mythril'], 4, 0.25)
ore('ore_adamantine', ORES['adamantine'], 3, 0.6, 'scattered_ore')
placed('ore_palladium', f'{NS}:ore_palladium', [{'type': 'minecraft:count', 'count': 16}, {'type': 'minecraft:in_square'}, hr(-170, -66, 'trapezoid'), {'type': 'minecraft:biome'}])
placed('ore_mythril', f'{NS}:ore_mythril', [{'type': 'minecraft:count', 'count': 10}, {'type': 'minecraft:in_square'}, hr(-215, -120), {'type': 'minecraft:biome'}])
placed('ore_adamantine', f'{NS}:ore_adamantine', [{'type': 'minecraft:count', 'count': 4}, {'type': 'minecraft:in_square'}, hr(MIN_Y + 6, -200), {'type': 'minecraft:biome'}])
# the vanilla ores, more of them than at vanilla's deepslate level
for name, size, count, kind in (('coal', 14, 6, 'ore'), ('iron', 9, 24, 'ore'), ('copper', 10, 10, 'ore'), ('gold', 9, 7, 'ore'),
                                ('redstone', 8, 14, 'ore'), ('lapis', 7, 8, 'ore'), ('diamond', 6, 7, 'ore'), ('emerald', 3, 5, 'scattered_ore')):
    ore(f'deep_ore_{name}', block(f'deepslate_{name}_ore'), size, 0.3 if name == 'diamond' else 0.0, kind)
    anywhere(f'ore_{name}', f'{NS}:deep_ore_{name}', count)
ore('crying_obsidian', block('crying_obsidian'), 6, 0.0)
anywhere('crying_obsidian', f'{NS}:crying_obsidian', 8)
ore('magma_blob', block('magma_block'), 24, 0.0)
anywhere('magma', f'{NS}:magma_blob', 6)
ore('blue_ice_blob', block('blue_ice'), 20, 0.0)
anywhere('blue_ice', f'{NS}:blue_ice_blob', 5)

anywhere('monster_room', 'minecraft:monster_room', 2)
anywhere('geode', 'minecraft:amethyst_geode', 0, rarity=2)
on_floor('fossil', 'minecraft:fossil_coal', 2)
anywhere('fossil_diamonds', 'minecraft:fossil_diamonds', 0, rarity=6)
put('worldgen/configured_feature/bone_spire.json', {'type': 'minecraft:block_column', 'config': {
    'direction': 'up', 'allowed_placement': {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'}, 'prioritize_tip': True,
    'layers': [{'height': {'type': 'minecraft:uniform', 'min_inclusive': 3, 'max_inclusive': 10},
                'provider': {'type': 'minecraft:simple_state_provider', 'state': block('bone_block', axis='y')}}]}})
on_floor('bone_spire', f'{NS}:bone_spire', 10)
on_floor('soul_fire', 'minecraft:patch_soul_fire', 12)
# small things standing on the floors
def single(name, state): put(f'worldgen/configured_feature/{name}.json', {'type': 'minecraft:simple_block', 'config': {'to_place': state}})
def pick(*weighted): return {'type': 'minecraft:weighted_state_provider', 'entries': [{'weight': w, 'data': b} for b, w in weighted]}
single('skull', pick((block('skeleton_skull', rotation=3), 3), (block('skeleton_skull', rotation=11), 3), (block('wither_skeleton_skull', rotation=7), 1)))
on_floor('skulls', f'{NS}:skull', 6)
single('small_mushroom', pick((block('brown_mushroom'), 2), (block('red_mushroom'), 1)))
on_floor('small_mushrooms', f'{NS}:small_mushroom', 40)
single('glow_plant', pick((block('warped_roots'), 3), (block('nether_sprouts'), 3), (block('warped_fungus'), 1)))
on_floor('glow_plants', f'{NS}:glow_plant', 90)
single('dead_bush', {'type': 'minecraft:simple_state_provider', 'state': block('dead_bush')})
on_floor('dead_bushes', f'{NS}:dead_bush', 20)
single('azalea', pick((block('azalea'), 2), (block('flowering_azalea'), 1), (block('moss_carpet'), 3)))
on_floor('azaleas', f'{NS}:azalea', 50)
# cobwebs strung through the air, leaves hanging off the ceilings (ores that "replace" air)
def air_blob(name, state, size):
    put(f'worldgen/configured_feature/{name}.json', {'type': 'minecraft:ore', 'config': {'size': size, 'discard_chance_on_air_exposure': 0.0, 'targets': [
        {'target': {'predicate_type': 'minecraft:block_match', 'block': 'minecraft:cave_air'}, 'state': state},
        {'target': {'predicate_type': 'minecraft:block_match', 'block': 'minecraft:air'}, 'state': state}]}})
air_blob('cobweb_blob', block('cobweb'), 10)
on_ceiling('cobwebs', f'{NS}:cobweb_blob', 30)
air_blob('jungle_leaf_blob', block('jungle_leaves', persistent=True, distance=7, waterlogged=False), 22)
on_ceiling('jungle_leaves', f'{NS}:jungle_leaf_blob', 18)
# marble pillars (Terraria's marble caves)
put('worldgen/configured_feature/marble_pillar.json', {'type': 'minecraft:block_column', 'config': {
    'direction': 'up', 'allowed_placement': {'type': 'minecraft:matching_blocks', 'blocks': ['minecraft:air', 'minecraft:cave_air']}, 'prioritize_tip': False,
    'layers': [{'height': {'type': 'minecraft:uniform', 'min_inclusive': 3, 'max_inclusive': 16},
                'provider': {'type': 'minecraft:simple_state_provider', 'state': block('quartz_pillar', axis='y')}}]}})
on_floor('marble_pillar', f'{NS}:marble_pillar', 10)
# glowshrooms: giant teal mushrooms with glowing caps (Terraria's glowing mushroom biome)
put('tags/block/glowshroom_soil.json', {'values': ['minecraft:warped_nylium', 'minecraft:mud', 'minecraft:mycelium', 'minecraft:moss_block']})
put('worldgen/configured_feature/glowshroom.json', {'type': 'minecraft:huge_red_mushroom', 'config': {
    'can_place_on': {'type': 'minecraft:matching_block_tag', 'tag': f'{NS}:glowshroom_soil'},
    'cap_provider': pick((block('warped_wart_block'), 5), (block('shroomlight'), 2)),
    'stem_provider': {'type': 'minecraft:simple_state_provider', 'state': block('stripped_warped_stem', axis='y')}}})
on_floor('glowshroom', f'{NS}:glowshroom', 10)
on_floor('ice_spike', 'minecraft:ice_spike', 6)
every_layer('delta', 'minecraft:delta', 20)
every_layer('small_basalt_columns', 'minecraft:small_basalt_columns', 4)
every_layer('large_basalt_columns', 'minecraft:large_basalt_columns', 2)
# lava pouring out of the walls
placed('deep_lavafall', 'minecraft:spring_lava_overworld', [{'type': 'minecraft:count', 'count': 25}, {'type': 'minecraft:in_square'}, hr(*DEEP_RANGE), {'type': 'minecraft:biome'}])
anywhere('sculk_vein', 'minecraft:sculk_vein', 120)
anywhere('sculk_patch', 'minecraft:sculk_patch_deep_dark', 140)
anywhere('dripstone_cluster', 'minecraft:dripstone_cluster', 30)
anywhere('large_dripstone', 'minecraft:large_dripstone', 40)
anywhere('pointed_dripstone', 'minecraft:pointed_dripstone', 120)
anywhere('glow_lichen', 'minecraft:glow_lichen', 70)
on_floor('huge_brown_mushroom', 'minecraft:huge_brown_mushroom', 6)
on_floor('huge_red_mushroom', 'minecraft:huge_red_mushroom', 5)
every_layer('crimson_vegetation', 'minecraft:crimson_forest_vegetation', 6)
anywhere('weeping_vines', 'minecraft:weeping_vines', 60)
on_floor('moss', 'minecraft:moss_patch', 60)
on_ceiling('moss_ceiling', 'minecraft:moss_patch_ceiling', 60)
on_floor('clay_pool', 'minecraft:clay_pool_with_dripleaves', 30)
on_ceiling('azalea_roots', 'minecraft:rooted_azalea_tree', 3)
on_floor('pale_moss', 'minecraft:pale_moss_patch', 40)
on_floor('eyeblossoms', 'minecraft:pale_forest_flower', 30)
on_ceiling('spore_blossom', 'minecraft:spore_blossom', 25)
on_ceiling('cave_vines', 'minecraft:cave_vine', 120, {'type': 'minecraft:has_sturdy_face', 'direction': 'down'})
on_floor('sulfur_pool', 'minecraft:sulfur_pool', 8)
on_floor('sulfur_spikes', 'minecraft:sulfur_spike_cluster', 20)
anywhere('sulfur_spring', 'minecraft:sulfur_spring', 10)

# ------------------------------------------------------------------ surfaces of the deep biomes


def cond(c, then): return {'type': 'minecraft:condition', 'if_true': c, 'then_run': then}
def seq(*rules): return {'type': 'minecraft:sequence', 'sequence': list(rules)}
def put_block(name, **p): return {'type': 'minecraft:block', 'result_state': block(name, **p)}
def biome_is(*names): return {'type': 'minecraft:biome', 'biome_is': [f'{NS}:{n}' for n in names]}
def patch(n, lo, hi): return {'type': 'minecraft:noise_threshold', 'noise': f'minecraft:{n}', 'min_threshold': lo, 'max_threshold': hi}


FLOOR = {'type': 'minecraft:stone_depth', 'add_surface_depth': False, 'offset': 0, 'secondary_depth_range': 0, 'surface_type': 'floor'}
UNDER = {'type': 'minecraft:stone_depth', 'add_surface_depth': True, 'offset': 0, 'secondary_depth_range': 0, 'surface_type': 'floor'}
CEIL = {'type': 'minecraft:stone_depth', 'add_surface_depth': False, 'offset': 0, 'secondary_depth_range': 0, 'surface_type': 'ceiling'}
LOW = {'type': 'minecraft:not', 'invert': {'type': 'minecraft:y_above', 'anchor': {'absolute': -215}, 'surface_depth_multiplier': 0, 'add_stone_depth': False}}

DEEP_RULES = seq(
    cond(biome_is('sculk_hive'), seq(cond(FLOOR, put_block('sculk')), cond(CEIL, put_block('sculk')))),
    cond(biome_is('crystal_hollows'), seq(cond(FLOOR, seq(cond(patch('surface', 0.1, 1.0), put_block('calcite')), put_block('smooth_basalt'))),
                                          cond(CEIL, put_block('calcite')))),
    cond(biome_is('frozen_abyss'), seq(cond(FLOOR, seq(cond(patch('powder_snow', 0.45, 0.6), put_block('powder_snow')), put_block('snow_block'))),
                                       cond(UNDER, put_block('packed_ice')), cond(CEIL, put_block('packed_ice')))),
    cond(biome_is('bone_ossuary'), seq(cond(FLOOR, seq(cond(patch('soul_sand_layer', -0.1, 0.3), put_block('soul_sand')), put_block('soul_soil'))),
                                       cond(UNDER, put_block('soul_soil')), cond(CEIL, put_block('bone_block', axis='y')))),
    cond(biome_is('magma_rift'), seq(cond(FLOOR, seq(cond(patch('surface', 0.2, 1.0), put_block('magma_block')), put_block('basalt', axis='y'))),
                                     put_block('blackstone'))),
    cond(biome_is('weeping_grotto'), seq(cond(FLOOR, put_block('crimson_nylium')), cond(CEIL, put_block('nether_wart_block')), put_block('netherrack'))),
    cond(biome_is('fungal_hollows'), seq(cond(FLOOR, put_block('mycelium', snowy=False)), cond(UNDER, put_block('dirt')))),
    cond(biome_is('dripstone_maw'), seq(cond(FLOOR, put_block('dripstone_block')), cond(CEIL, put_block('dripstone_block')))),
    cond(biome_is('pale_burrows'), seq(cond(FLOOR, put_block('pale_moss_block')), cond(UNDER, put_block('dirt')), cond(CEIL, put_block('pale_moss_block')))),
    cond(biome_is('rotting_gardens'), seq(cond(FLOOR, seq(cond(patch('surface', -0.2, 0.2), put_block('mud')), put_block('moss_block'))),
                                          cond(UNDER, put_block('dirt')))),
    cond(biome_is('sulfur_pits'), seq(cond(FLOOR, seq(cond(patch('surface', -0.1, 0.4), put_block('sulfur')), put_block('tuff'))),
                                      cond(CEIL, put_block('tuff')))),
    cond(biome_is('obsidian_maw'), seq(cond(FLOOR, seq(cond(patch('surface', 0.4, 1.0), put_block('crying_obsidian')), put_block('blackstone'))),
                                       put_block('blackstone'))),
    cond(biome_is('glowshroom_grotto'), seq(cond(FLOOR, seq(cond(patch('surface', -0.15, 0.15), put_block('mud')), put_block('warped_nylium'))),
                                            cond(UNDER, put_block('mud')), cond(CEIL, put_block('mud')))),
    cond(biome_is('spider_nest'), seq(cond(FLOOR, seq(cond(patch('surface', 0.0, 0.4), put_block('coarse_dirt')), put_block('gravel'))))),
    cond(biome_is('granite_halls'), seq(cond(FLOOR, put_block('polished_granite')), cond(CEIL, put_block('polished_granite')), put_block('granite'))),
    cond(biome_is('marble_halls'), seq(cond(FLOOR, put_block('polished_diorite')), cond(CEIL, put_block('diorite')), put_block('calcite'))),
    cond(biome_is('jungle_depths'), seq(cond(FLOOR, seq(cond(patch('surface', -0.2, 0.15), put_block('mud')), put_block('moss_block'))),
                                        cond(UNDER, put_block('mud')), cond(CEIL, put_block('moss_block')))),
    cond(biome_is('sandstone_crypts'), seq(cond(FLOOR, put_block('sand')), cond(CEIL, put_block('smooth_sandstone')), put_block('sandstone'))),
    cond(biome_is('the_hollow'), cond(FLOOR, put_block('smooth_basalt'))),
    # the bottom of the world: blackstone
    cond(biome_is(*DEEP), cond(LOW, put_block('blackstone'))),
)

# ------------------------------------------------------------------ the overworld, extended

dt = vanilla('dimension_type_overworld.json')
dt['min_y'], dt['height'], dt['logical_height'] = MIN_Y, HEIGHT, HEIGHT
put('../minecraft/dimension_type/overworld.json', dt)

ns = vanilla('noise_settings_overworld.json')
ns['noise']['min_y'], ns['noise']['height'] = MIN_Y, HEIGHT
r = ns['noise_router']
r['final_density'] = mn(r['final_density'], ref('final'))
# below -64, temperature and humidity come from the deep layer's own small-scale noises (they're only used to pick
# biomes, so nothing else changes); above, they're vanilla's
DEEPMASK, KEEP = ygrad(-80, -64, 1.0, 0.0), ygrad(-80, -64, 0.0, 1.0)
r['temperature'] = add(mul(r['temperature'], KEEP), mul(noise('biome_t', 1.0, 0.7), DEEPMASK))
r['vegetation'] = add(mul(r['vegetation'], KEEP), mul(noise('biome_h', 1.0, 0.7), DEEPMASK))
# biomes: vanilla's depth, plus more and more below -64 so only the deep layer reaches the new cave biomes
r['depth'] = add(r['depth'], ygrad(MIN_Y, DEEP_TOP, 2.6, 0.0))
# no water or lava flooding the deep layer, except a sea of lava down at the bedrock
r['fluid_level_floodedness'] = add(r['fluid_level_floodedness'], add(ygrad(-74, -62, -3.0, 0.0), ygrad(MIN_Y + 4, MIN_Y + 20, 6.0, 0.0)))
rules = ns['surface_rule']['sequence']
ns['surface_rule']['sequence'] = rules[:1] + [DEEP_RULES] + rules[1:]
put('../minecraft/worldgen/noise_settings/overworld.json', ns)

params = vanilla('biome_parameters_overworld.json')['biomes'] + DEEP_PARAMS
put('../minecraft/dimension/overworld.json', {'type': 'minecraft:overworld', 'generator': {
    'type': 'minecraft:noise', 'settings': 'minecraft:overworld', 'biome_source': {'type': 'minecraft:multi_noise', 'biomes': params}}})

# ------------------------------------------------------------------ write

if os.path.exists(ROOT): shutil.rmtree(ROOT)
paths = []
for rel, obj in files.items():
    full = os.path.normpath(os.path.join('data', NS, rel))
    p = os.path.join(ROOT, full)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w') as f:
        json.dump(obj, f, separators=(',', ':'))
    paths.append(full.replace(os.sep, '/'))
with open(os.path.join(ROOT, 'pack.mcmeta'), 'w') as f:
    json.dump({'pack': {'description': 'Authority SMP: the deep caves', 'pack_format': 107, 'min_format': [107, 0], 'max_format': [107, 1]}}, f)
paths.append('pack.mcmeta')
with open(os.path.join(ROOT, 'files.txt'), 'w') as f:
    f.write('\n'.join(sorted(paths)) + '\n')
print(len(paths), 'files;', len(DEEP), 'deep biomes;', len(params), 'biome entries')
