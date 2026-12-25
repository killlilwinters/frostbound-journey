"""Renders castles written by Preview.java, so an outline can be judged in seconds instead of a game launch.

Usage: render.py out.jpg view[,view...] castle.bin [castle.bin ...]
Views: far (from a distance, off to one side), front, road (from the bridge), high (from the air), side, back.
"""
import io
import math
import os
import re
import struct
import sys
import zipfile
from concurrent.futures import ProcessPoolExecutor
from functools import cache

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
JAR = os.path.join(ROOT, 'build/moddev/artifacts/minecraft-patched-26.4.1.0-beta-merged.jar')
SKY, W, H = np.array([88, 100, 134.0]), 800, 500
# yaw from the gate, distance, eye height, field of view, height looked at
VIEWS = {'far': (32, 165, 16, 44, 25), 'front': (5, 150, 8, 44, 25), 'high': (-38, 140, 95, 46, 10), 'back': (205, 165, 16, 44, 25),
         'side': (-62, 165, 16, 44, 25), 'road': (-20, 78, 1, 70, 20), 'gate': (-16, 100, 8, 40, 14), 'yard': (150, 60, 40, 60, 3),
         'isle': (26, 250, 34, 50, 32), 'isle_back': (205, 250, 50, 50, 32), 'isle_side': (-70, 250, 40, 50, 32), 'isle_road': (4, 120, 5, 80, 36),
         'isle_high': (-35, 190, 150, 50, 18), 'isle_yard': (22, 62, 34, 80, 26), 'cloud': (155, 62, 26, 58, 3), 'cloud_low': (-40, 70, 0, 54, 0), 'cloud_top': (200, 40, 60, 60, 0), 'near': (150, 34, 15, 62, 8), 'near_back': (330, 34, 15, 62, 8), 'near_side': (60, 34, 15, 62, 8), 'near_other': (240, 34, 15, 62, 8),
         'works': (24, 125, 14, 62, 16), 'works_front': (0, 120, 10, 62, 16), 'works_right': (-38, 125, 20, 62, 14), 'works_side': (-90, 135, 26, 60, 14), 'works_back': (190, 135, 34, 60, 12), 'works_high': (-30, 120, 95, 58, 6), 'works_left': (75, 130, 26, 60, 14),
         'w_hall': ((0, 3, -32), (-3, 5, 0), 85), 'w_hall2': ((14.5, 9.6, -24), (-11, 3, 2), 85), 'w_boil': ((20, 9.6, 11), (36, 1, -14), 88), 'w_boil2': ((31, 2, -17), (31, 4, 12), 88), 'w_belt': ((12.5, 4.5, 18.5), (32, 2, 34), 85), 'w_belt2': ((40.5, 5, 34), (18, 3, 20), 85),
         'w_oven': ((5.5, 4, 25), (-8, 3, 17), 88), 'w_oven2': ((-8, 3, 23), (4, 3, 14), 90), 'w_cold': ((-26, 4, 25), (-33, 5, -7), 88), 'w_cold2': ((-19, 9.6, 14), (-40, 5, 9), 88), 'w_gold': ((-31, 3, -11), (-31, 3.4, -28), 85), 'w_gold2': ((-24, 5, -26), (-38, 1, -12), 85),
         'w_deck': ((-23, 24, -12), (-50, 21, -17), 85), 'w_deck2': ((-58, 26, -19), (-30, 21, -13), 80), 'w_post': ((41, 3, -39), (31, 1.4, -27), 90), 'w_lodge': ((16.5, 3, -36), (8, 1.4, -39), 90), 'w_engine': ((-21, 16, -12), (-38, 13, -36), 85),
         'rail_start': ((104, 14, -13), (50, 2, -24), 75), 'rail_far': ((30, 24, 62), (-14, -8, -8), 75), 'rail_half': ((-26, 3, 24), (-41, 0, 5), 85), 'rail_half2': ((-58, 0, -4), (-36, -1, 10), 80),
         'rail_halt': ((-121, -6, 36), (-104, -12, 28), 88), 'rail_halt2': ((-97, -7, 37), (-113, -12, 26), 88), 'rail_ride': ((60, 11, -19), (20, 0, -19), 85), 'rail_box': ((74, 4, -22), (60, 3, -33), 80),
         'hall_gate': (180, 32, 7, 78, 17),
         'little': (205, 16, 8, 50, 2.4), 'little_back': (35, 16, 9, 50, 2.4), 'little_top': (170, 9, 15, 62, 0), 'gift': (205, 24, 9, 50, 4.5), 'gift_back': (30, 24, 12, 50, 4.5), 'gift_top': (150, 13, 24, 60, 3),
         'light': ((-20, 8, -84), (-6, 27, 0), 78), 'light_left': ((62, 14, -66), (0, 24, 0), 74), 'light_right': ((-88, 22, -30), (0, 24, 0), 74), 'light_back': ((-40, 30, 88), (4, 22, 4), 74),
         'light_high': ((-46, 78, -74), (-6, 8, -4), 70), 'light_sea': ((-6, 5, -56), (3, 16, -8), 80), 'light_ship': ((-56, 14, -48), (-30, 13, -16), 80), 'light_ship2': ((-2, 20, -34), (-34, 12, -16), 80),
         'light_top': ((16, 70, -10), (0, 60, 6), 75), 'light_terrace': ((36, 28, -18), (14, 18, 2), 85), 'light_deck': ((-52, 17, -19), (-20, 9, -17), 85),
         'l_room0': ((3.6, 24.6, 9.6), (-3, 22.8, 3), 95), 'l_room1': ((-3.6, 30.6, 9.6), (3, 28.8, 3), 95), 'l_room2': ((3.6, 36.6, 2.6), (-3, 34.8, 9), 95), 'l_room3': ((-3.6, 42.6, 2.6), (3, 40.8, 9), 95), 'l_room4': ((3.6, 48.6, 9.6), (-3, 46.8, 3), 95), 'l_room5': ((-3.6, 54.6, 9.6), (3, 52.8, 3), 95), 'l_cave': ((2, 4, 17), (-9, 2, 20), 90), 'l_smoke': ((-7, 25, -3), (-13, 23, 2), 80), 'l_cellar': ((3.6, 18.6, 9), (-3, 16, 3), 95), 'l_lamp': ((5, 60, 1), (0, 60, 6), 95), 'l_cabin': ((-46, 9.5, -16), (-57, 8, -18), 90), 'l_hold': ((-28, 0.2, -17), (-44, -3, -17), 90), 'l_lower': ((-24, 4.4, -17), (-44, 2, -17), 90),
         # Inside the hall: from where, to where, field of view.
         'hall': ((0, 4, -4), (0, 9, 40), 82), 'hall_west': ((8, 4, 16), (-22, 4, 14), 95), 'hall_east': ((-8, 4, 18), (22, 4, 17), 95),
         'hall_loft': ((-19, 9.6, 34), (6, 7, 2), 85), 'hall_top': ((0, 16, 38), (0, 3, 6), 85)}


def load(path):
    data = open(path, 'rb').read()
    r, down, up, facing, n = struct.unpack_from('>5i', data)
    at, palette = 20, []
    for _ in range(n):
        size = struct.unpack_from('>H', data, at)[0]
        palette.append(data[at + 2:at + 2 + size].decode())
        at += 2 + size
    s, layers = 2 * r + 1, down + up + 1
    raw = np.frombuffer(data, '>i2', offset=at).astype(np.int32)
    cells = raw[:s * s * layers].reshape(s, s, layers).transpose(0, 2, 1)      # x, y, z
    low, high, leg = raw[s * s * layers:].reshape(3, s, s)
    return palette, cells, low, high, leg, r, down, facing


@cache
def jar():
    return zipfile.ZipFile(JAR)


SPECIAL = {'sea': (38, 58, 82), 'water': (38, 58, 82), 'frostbound:spectral_planks': (150, 196, 196), 'frostbound:spectral_log': (176, 212, 210), 'frostbound:spectral_stairs': (150, 196, 196), 'frostbound:spectral_slab': (150, 196, 196),
           'frostbound:spectral_fence': (182, 216, 214), 'frostbound:spectral_sail': (70, 190, 190), 'frostbound:spectral_lantern': (200, 250, 246), 'frostbound:spectral_window': (214, 255, 246), 'frostbound:aurora_lamp_cradle': (180, 140, 70),
           'cartography_table': (110, 84, 60), 'cauldron': (70, 70, 72), 'composter': (110, 76, 44), 'white_bed': (210, 210, 210), 'frostbound:cozy_quilted_bed': (160, 80, 80), 'frostbound:gold_bar_stack': (246, 208, 61), 'frostbound:golden_truffle_crate': (190, 150, 74), 'frostbound:cocoa_crate': (124, 88, 58), 'frostbound:marshmallow_crate': (200, 180, 160), 'frostbound:liquid_chocolate': (92, 54, 34), 'frostbound:liquid_caramel': (226, 150, 52), 'frostbound:pressure_valve': (190, 120, 60), 'frostbound:steam_shutter': (150, 120, 70), 'frostbound:vault_plate': (98, 100, 106), 'frostbound:vault_rib': (186, 146, 72), 'frostbound:vault_lock': (220, 180, 90), 'frostbound:sweet_conveyor': (52, 50, 54), 'frostbound:tempered_chocolate_bricks': (78, 48, 36), 'frostbound:confectioner_treasury_chest': (222, 176, 76), 'frostbound:dispatch_lever': (190, 60, 50),
           'frostbound:solstice_chandelier': (214, 168, 84), 'frostbound:garland_railing': (74, 96, 60), 'light_weighted_pressure_plate': (246, 208, 61), 'polished_blackstone_pressure_plate': (53, 48, 56), 'spruce_wall_sign': (150, 112, 66), 'spruce_sign': (150, 112, 66), 'green_bed': (84, 110, 40), 'brown_bed': (114, 72, 41), 'redstone_wire': (170, 20, 10), 'frostbound:frost_tuft': (170, 210, 220), 'frostbound:cocoa_mugs': (178, 60, 52), 'frostbound:chocolate_cauldron': (62, 50, 46), 'frostbound:copper_pipe_valve': (190, 112, 80), 'stone_button': (120, 120, 120), 'frostbound:striped_rail_signal': (190, 60, 56), 'untouched': (0, 0, 0), 'air': (0, 0, 0), 'ice': (145, 183, 253), 'snow': (244, 250, 252),
           'spruce_leaves': (52, 78, 52), 'red_bed': (160, 40, 36), 'frostbound:candlelit_glass': (226, 168, 84), 'frostbound:festive_snowman': (232, 238, 244),
           'frostbound:snowman_plushie': (232, 238, 244), 'frostbound:reindeer_plushie': (140, 100, 70), 'frostbound:hot_cocoa': (120, 70, 50), 'grass_block': (236, 240, 244)}
ALIAS = {'soul_campfire': 'soul_campfire_fire', 'cyan_bed': 'cyan_wool', 'skeleton_skull': 'bone_block_side', 'iron_trapdoor': 'iron_trapdoor',
         'icicle': 'icicle_side', 'pointed_dripstone': 'pointed_dripstone_up_tip', 'chiseled_deepslate': 'chiseled_deepslate',
         'snow_block': 'snow', 'smooth_quartz': 'quartz_block_bottom'}


@cache
def colour(spec):
    name = spec.split()[0]
    if name in SPECIAL:
        return SPECIAL[name]
    space, _, short = name.rpartition(':')
    short = re.sub(r'_(stairs|slab|fence|wall)$', '', short).removeprefix('waxed_').replace('_wood', '_log').replace('_carpet', '_wool')
    short = ALIAS.get(short, short)
    for end in ('', '_side', '_top', 's', '_planks', '_front', '_tip', '_block', '_log'):
        try:
            if space == 'frostbound':
                image = Image.open(os.path.join(ROOT, 'src/main/resources/assets/frostbound/textures/block', short + end + '.png'))
            else:
                image = Image.open(io.BytesIO(jar().read(f'assets/minecraft/textures/block/{short}{end}.png')))
        except (KeyError, FileNotFoundError):
            continue
        a = np.asarray(image.convert('RGBA')).reshape(-1, 4).astype(float)
        a = a[a[:, 3] > 60]
        return tuple(a[:, :3].mean(0))
    print('no texture for', spec)
    return (255, 0, 255)


SIDE = {'north': (0, 0, 1, .19), 'south': (0, .81, 1, 1), 'west': (0, 0, .19, 1), 'east': (.81, 0, 1, 1)}
ACROSS = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}


def boxes(spec):
    """The boxes a thin block is made of, or None for a full cube."""
    name, *props = spec.split()
    p = dict(q.split('=') for q in props)
    if name in ('untouched', 'air', 'light', 'ladder', 'lever', 'stone_button', 'redstone_wire'):
        return []
    if name.endswith(('_fence', '_wall', '_bars', '_pane')):
        w = .25 if name.endswith('_wall') else .375 if name.endswith('_fence') else .45
        out = [(w, 0, w, 1 - w, 1, 1 - w)] if p.get('up') != 'false' else []
        arms = {'north': (.42, .2, 0, .58, .95, .5), 'south': (.42, .2, .5, .58, .95, 1), 'west': (0, .2, .42, .5, .95, .58), 'east': (.5, .2, .42, 1, .95, .58)}
        return out + [arms[d] for d in p if d in arms]
    if name.endswith('_chain'):
        return [{'x': (0, .4, .4, 1, .6, .6), 'y': (.4, 0, .4, .6, 1, .6), 'z': (.4, .4, 0, .6, .6, 1)}[p['axis']]]
    if name in ('icicle', 'pointed_dripstone'):
        w = {'tip': .36, 'frustum': .28, 'middle': .2, 'base': .14}.get(p.get('thickness'), .3)
        h = .72 if p.get('thickness') == 'tip' else 1
        return [(w, 0, w, 1 - w, h, 1 - w) if p['vertical_direction'] == 'up' else (w, 1 - h, w, 1 - w, 1, 1 - w)]
    if name.endswith('string_lights'):
        edge = {'north': (0, .55, 0, 1, .85, .06), 'south': (0, .55, .94, 1, .85, 1), 'west': (0, .55, 0, .06, .85, 1), 'east': (.94, .55, 0, 1, .85, 1)}
        return [edge[d] for d in p]
    if name.endswith('sweet_conveyor'):
        return [(0, 0, 0, 1, .44, 1)]
    if name.endswith('_trapdoor'):
        if p.get('open') == 'true':
            x0, z0, x1, z1 = SIDE[ACROSS[p['facing']]]
            return [(x0, 0, z0, x1, 1, z1)]
        return [(0, .8, 0, 1, 1, 1)]
    if name == 'snow':
        return [(0, 0, 0, 1, int(p.get('layers', 1)) / 8, 1)]
    if name.endswith('_carpet'):
        return [(0, 0, 0, 1, .06, 1)]
    if name.endswith(('_fern', '_tuft', '_bush', 'poinsettia')):
        return [(.2, 0, .2, .8, .7, .8)]
    if name.endswith(':frost_lance'):
        w = {'base': .06, 'middle': .19, 'tip': .33}[p['part']]
        return [{'n': (w, w, 0, 1 - w, 1 - w, 1), 's': (w, w, 0, 1 - w, 1 - w, 1), 'e': (0, w, w, 1, 1 - w, 1 - w), 'w': (0, w, w, 1, 1 - w, 1 - w)}.get(p['facing'][0], (w, 0, w, 1 - w, 1, 1 - w))]
    if name.endswith('_crate') and 'elf' not in name and 'wax' not in name:
        return [(0, 0, 0, 1, .75, 1), (.15, .75, .15, .85, .95, .85)]
    if name.endswith('gold_bar_stack'):
        return [(.15, 0, .15, .85, int(p['layers']) * .19, .85)]
    if name == 'dirt_path':
        return [(0, 0, 0, 1, .94, 1)]
    if name.endswith('_shelf'):
        x0, z0, x1, z1 = SIDE[ACROSS[p['facing']]]
        return [(x0, 0, z0, x1, 1, z1)]
    if name.endswith('garland'):
        x0, z0, x1, z1 = SIDE[ACROSS[p['facing']]]
        return [(x0, .3, z0, x1, 1, z1)]
    if 'candle' in name:
        return [(.35, 0, .35, .65, .5, .65)]
    if name.endswith('_slab'):
        return [(0, .5, 0, 1, 1, 1) if p.get('type') == 'top' else (0, 0, 0, 1, .5, 1)]
    if name.endswith('_stairs'):
        top = p.get('half') == 'top'
        x0, z0, x1, z1 = {'north': (0, 0, 1, .5), 'south': (0, .5, 1, 1), 'west': (0, 0, .5, 1), 'east': (.5, 0, 1, 1)}[p['facing']]
        return [(0, .5 if top else 0, 0, 1, 1 if top else .5, 1), (x0, 0 if top else .5, z0, x1, .5 if top else 1, z1)]
    if 'lantern' in name and 'sea' not in name:
        return [(.25, 0, .25, .75, .65, .75)]
    if 'campfire' in name:
        return [(0, 0, 0, 1, .4, 1), (.3, .4, .3, .7, 1, .7)]
    if '_skull' in name:
        return [(.25, 0, .25, .75, .5, .75)]
    if name.endswith('_bed'):
        return [(0, 0, 0, 1, .55, 1)]
    if name.endswith('_carpet') or name.endswith('rail'):
        return [(0, 0, 0, 1, .07, 1)]
    if name == 'snow':
        return [(0, 0, 0, 1, int(p.get('layers', 1)) / 8, 1)]
    if name.endswith(('_mugs', '_plushie', 'candle', '_lollipop', 'potted_fern', 'flower_pot', 'cake', '_lantern', 'lantern')):
        return [(.25, 0, .25, .75, .6, .75)]
    return None


FACES = [((0, 1, 0), 1.0, [(0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)]), ((0, -1, 0), .5, [(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)]),
         ((0, 0, -1), .8, [(0, 0, 0), (1, 0, 0), (1, 1, 0), (0, 1, 0)]), ((0, 0, 1), .8, [(0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)]),
         ((-1, 0, 0), .62, [(0, 0, 0), (0, 0, 1), (0, 1, 1), (0, 1, 0)]), ((1, 0, 0), .62, [(1, 0, 0), (1, 0, 1), (1, 1, 1), (1, 1, 0)])]
GLOWING = ('lantern', 'glowstone', 'campfire', 'sea_', 'shroomlight', 'froglight', 'yellow_stained', 'candlelit', 'fairy_light', 'garland', 'string_lights')


def scene(path):
    """Every visible face of the castle and of a rolling snowfield around it, with flat Minecraft-like shading."""
    palette, cells, low, high, leg, r, down, facing = load(path)
    gx, gz = np.meshgrid(np.arange(-r, r + 1), np.arange(-r, r + 1), indexing='ij')
    terrain = np.round(-5 + 3.0 * np.sin(gx / 17 + 1) * np.cos(gz / 23) + 1.6 * np.sin(gz / 9 + gx / 31)).astype(int)
    g = np.clip(terrain, low, high)[:, None, :]
    names = palette + ['snow', 'dirt', 'stone']
    snow, dirt, stone = range(len(palette), len(palette) + 3)
    ys = np.arange(cells.shape[1])[None, :, None] - down
    earth = np.where(ys > g, 0, np.where(ys == g, snow, np.where(ys >= g - 2, dirt, stone)))
    if facing == 200:       # an island in the sea
        names.append('sea')
        earth, facing = np.where(np.broadcast_to(ys <= 0, (cells.shape[0], cells.shape[1], cells.shape[2])), len(names) - 1, 0), 0
    small = facing == 300
    if small:               # something little on flat snow
        earth, facing = np.where(np.broadcast_to(ys < 0, cells.shape), snow, 0), 0
    if facing == 100:       # a cloud island; the map of low ground carries its outline
        rim, facing = low[:, None, :] / 1000, 0
        earth = np.where((ys <= 0) & (rim < 1) & (1 - rim ** 2 > (ys / (13.0 if 'ANNEX' in path else 34.0)) ** 2), snow, 0)
    cells = np.where(cells > 0, cells, earth)
    for x, z in np.argwhere(leg > 0):
        column = cells[x, :, z]
        k = int(np.argmax(column == leg[x, z])) - 1
        while k >= 0 and column[k] == 0:
            column[k] = leg[x, z]
            k -= 1
    shapes = [boxes(n) for n in names]
    solid = np.array([b is None for b in shapes])[cells]
    rgb = np.array([colour(n) for n in names])
    glow = np.array([any(k in n for k in GLOWING) for n in names])
    padded = np.pad(solid, 1)
    covered = np.flip(np.maximum.accumulate(np.flip(cells > 1, 1), 1), 1)
    night = small or low.max() > 1000 and low.min() >= 0
    sky = ~np.concatenate([covered[:, 1:], np.zeros_like(covered[:, :1])], 1) & ~np.array(['ice' in n.split(':')[-1].split('_') or n in ('sea', 'water') or 'spectral' in n for n in names])[cells]
    quads, colours = [], []
    rng = np.random.default_rng(1)
    for (dx, dy, dz), light, corners in FACES:
        hidden = padded[1 + dx:padded.shape[0] - 1 + dx, 1 + dy:padded.shape[1] - 1 + dy, 1 + dz:padded.shape[2] - 1 + dz]
        at = np.argwhere(solid & ~hidden)
        ids = cells[at[:, 0], at[:, 1], at[:, 2]]
        c = np.where(glow[ids][:, None], rgb[ids] * 1.15, rgb[ids] * light * rng.uniform(.9, 1.06, (len(ids), 1)))
        if dy == 1 and not night:
            c = np.where(sky[at[:, 0], at[:, 1], at[:, 2]][:, None], np.array([232, 240, 248.0]) * rng.uniform(.95, 1, (len(ids), 1)), c)
        quads.append(at[:, None, :] + np.array(corners)[None])
        colours.append(c)
    for i, parts in enumerate(shapes):
        at = np.argwhere(cells == i) if parts else ()
        if not len(at):
            continue
        for x0, y0, z0, x1, y1, z1 in parts:
            for _, light, corners in FACES:
                q = np.array([(x1 if a else x0, y1 if b else y0, z1 if c else z0) for a, b, c in corners])
                quads.append(at[:, None, :] + q[None])
                colours.append(np.tile(rgb[i] * (1.15 if glow[i] else light), (len(at), 1)))
    return np.concatenate(quads) + np.array([-r, -down, -r]), np.concatenate(colours), facing


def draw(quads, colours, facing, view):
    if len(VIEWS[view]) == 3:
        eye, to, fov = VIEWS[view]
        eye = np.array(eye, dtype=float) + 0.5
        f = np.array(to) - eye
    else:
        yaw, distance, up, fov, aim = VIEWS[view]
        a = math.radians(yaw + 90 * facing)
        eye = np.array([math.sin(a) * distance, up, -math.cos(a) * distance])
        f = np.array([0, aim, 0.0]) - eye
    f /= np.linalg.norm(f)
    right = np.cross(f, [0, 1, 0])
    right /= np.linalg.norm(right)
    top = np.cross(right, f)
    rel = quads - eye
    depth = rel @ f
    keep = depth.min(1) > 1
    rel, depth, colours = rel[keep], depth[keep], colours[keep]
    k = W / 2 / math.tan(math.radians(fov / 2))
    sx, sy = W / 2 + rel @ right / depth * k, H / 2 - rel @ top / depth * k
    area = np.abs((sx[:, 0] - sx[:, 2]) * (sy[:, 1] - sy[:, 3]) - (sx[:, 1] - sx[:, 3]) * (sy[:, 0] - sy[:, 2])) / 2
    on = (sx.max(1) > 0) & (sx.min(1) < W) & (sy.max(1) > 0) & (sy.min(1) < H) & (area > .15)
    sx, sy, depth, colours = sx[on], sy[on], depth[on].mean(1), colours[on]
    fog = np.clip((depth - 90) / 620, 0, .4)[:, None]
    paint = np.clip(colours * np.array([.72, .78, .95]) * (1 - fog) + SKY * fog, 0, 255).astype(int)
    image = Image.new('RGB', (W, H), tuple(int(v) for v in SKY))
    pen = ImageDraw.Draw(image)
    xy = np.stack([sx, sy], -1).reshape(len(sx), 8)
    for i in np.argsort(-depth):
        pen.polygon(xy[i].tolist(), fill=tuple(int(v) for v in paint[i]))
    return image


def job(args):
    path, views = args
    quads, colours, facing = scene(path)
    annex = path.replace('CITADEL', 'ANNEX')
    if annex != path and os.path.exists(annex):
        more, paint, _ = scene(annex)
        quads, colours = np.concatenate([quads, more + np.array([102, 4, 8])]), np.concatenate([colours, paint])
    row = [draw(quads, colours, facing, v) for v in views]
    for image in row:
        ImageDraw.Draw(image).text((8, 6), os.path.basename(path)[:-4], fill=(255, 255, 255))
    return row


if __name__ == '__main__':
    out, views, paths = sys.argv[1], sys.argv[2].split(','), sys.argv[3:]
    with ProcessPoolExecutor(3) as pool:
        rows = list(pool.map(job, [(p, views) for p in paths if 'ANNEX' not in p]))
    if len(rows) == 1 and len(views) > 2:
        rows = [rows[0][i:i + 2] for i in range(0, len(views), 2)]
    sheet = Image.new('RGB', (W * len(rows[0]), H * len(rows)))
    for j, row in enumerate(rows):
        for i, image in enumerate(row):
            sheet.paste(image, (i * W, j * H))
    sheet.save(out, quality=88)
    print(out, sheet.size)
