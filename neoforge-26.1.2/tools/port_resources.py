"""Rebuild this 26.1.2 build's resources from the 1.21.1 ones, converting what changed format.

Run from anywhere: <python with numpy+pillow> tools/port_resources.py
- copies ../src/main/resources (minus the 1.21.1-only shaders and Veil files), keeping this build's post_effect + shaders
- dimension_type and biomes: the 26.1 environment-attribute format
- items/*.json item model definitions for every item (26.1 needs one per item)
- spawn eggs: 26.1 eggs are textured, not tinted, so each gets its own two-colour egg texture
"""
import json
import os
import re
import shutil

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OLD = os.path.join(HERE, '..', 'src', 'main', 'resources')
NEW = os.path.join(HERE, 'src', 'main', 'resources')
NS = 'voidclip'
KEEP = [os.path.join('assets', NS, 'post_effect'), os.path.join('assets', NS, 'shaders'),
        os.path.join('META-INF', 'accesstransformer.cfg')]


def write(obj, *p):
    path = os.path.join(NEW, *p)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2)


# 1. copy, keeping our own 26.1 files
saved = {}
for k in KEEP:
    src = os.path.join(NEW, k)
    if os.path.exists(src):
        tmp = os.path.join(HERE, 'build', 'keep', k.replace(os.sep, '_'))
        os.makedirs(os.path.dirname(tmp), exist_ok=True)
        if os.path.exists(tmp):
            shutil.rmtree(tmp) if os.path.isdir(tmp) else os.remove(tmp)
        shutil.move(src, tmp)
        saved[k] = tmp
shutil.rmtree(os.path.join(NEW, 'assets'), ignore_errors=True)
shutil.rmtree(os.path.join(NEW, 'data'), ignore_errors=True)
shutil.copytree(OLD, NEW, dirs_exist_ok=True,
                ignore=shutil.ignore_patterns('pinwheel', '.DS_Store'))
shutil.rmtree(os.path.join(NEW, 'assets', NS, 'shaders'), ignore_errors=True)
for k, tmp in saved.items():
    dst = os.path.join(NEW, k)
    if os.path.isdir(dst):
        shutil.rmtree(dst)
    elif os.path.exists(dst):
        os.remove(dst)
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    shutil.move(tmp, dst)
at = os.path.join(NEW, 'META-INF', 'accesstransformer.cfg')
with open(at) as f:
    if 'moveVector' not in f.read():
        with open(at, 'a') as g:
            g.write('# 26.1: the movement vector, zeroed while noclipping or held.\n'
                    'public net.minecraft.client.player.ClientInput moveVector\n')

# 2. dimension type: no sky, no clouds, fixed time, nothing to sleep in
write({
    "ambient_light": 0.0,
    "attributes": {
        "minecraft:gameplay/bed_rule": {"can_set_spawn": "never", "can_sleep": "never", "explodes": False},
        "minecraft:gameplay/can_start_raid": False,
        "minecraft:gameplay/respawn_anchor_works": False,
        "minecraft:gameplay/sky_light_level": 0.0,
        "minecraft:visual/sky_light_factor": 0.0,
        # 26.1 defaults unlit places to pure black; 1.21.1's lightmap always left a little. Keep that little.
        "minecraft:visual/ambient_light_color": "#3a3833",
    },
    "cardinal_light": "default",
    "coordinate_scale": 1.0,
    "has_ceiling": True,
    "has_ender_dragon_fight": False,
    "has_fixed_time": True,
    "has_skylight": False,
    "height": 256,
    "infiniburn": "#minecraft:infiniburn_overworld",
    "logical_height": 256,
    "min_y": 0,
    "monster_spawn_block_light_limit": 0,
    "monster_spawn_light_level": 0,
    "skybox": "none",
}, 'data', NS, 'dimension_type', 'the_backrooms.json')

# 3. biomes: fog colour and fog distance are attributes now, per level
with open(os.path.join(HERE, '..', 'src', 'main', 'java', 'com', 'voidclip', 'level', 'BackroomsLevel.java')) as f:
    enum_src = f.read()
FAR = {}
for lid, far in re.findall(r'^    \w+\("([^"]+)", \d+, 0x[0-9A-Fa-f]+, ([\d.]+)f', enum_src, re.M):
    biome = 'level_end' if lid == '!' else 'hub' if lid == 'hub' else 'level_' + lid.replace('.', '_')
    FAR[biome] = float(far)
bdir = os.path.join(NEW, 'data', NS, 'worldgen', 'biome')
for name in os.listdir(bdir):
    p = os.path.join(bdir, name)
    with open(p) as f:
        old = json.load(f)
    e = old.get('effects', {})
    hexc = lambda v: '#%06x' % v
    write({
        "attributes": {
            "minecraft:visual/fog_color": hexc(e.get('fog_color', 0)),
            "minecraft:visual/sky_color": hexc(e.get('sky_color', 0)),
            "minecraft:visual/water_fog_color": hexc(e.get('water_fog_color', 0x2A4A58)),
            "minecraft:visual/fog_start_distance": round(FAR.get(name[:-5], 40.0) * 0.05, 2),
            "minecraft:visual/fog_end_distance": FAR.get(name[:-5], 40.0),
        },
        "carvers": [],
        "downfall": old.get('downfall', 0.0),
        "effects": {"water_color": hexc(e.get('water_color', 0x6FB4C8))},
        "features": [],
        "has_precipitation": False,
        "spawn_costs": {},
        "spawners": {},
        "temperature": old.get('temperature', 0.7),
    }, 'data', NS, 'worldgen', 'biome', name)

# 4. spawn eggs, from the colours in the 1.21.1 ModItems
with open(os.path.join(HERE, '..', 'src', 'main', 'java', 'com', 'voidclip', 'registry', 'ModItems.java')) as f:
    eggs = re.findall(r'egg\("(\w+)", [^,]+, 0x([0-9A-Fa-f]{6}), 0x([0-9A-Fa-f]{6})\)', f.read())
yy, xx = np.mgrid[0:16, 0:16]
shape = ((xx - 7.5) / 5.2) ** 2 + ((yy - 8.6) / (6.6 if True else 1)) ** 2 * np.where(yy < 8.6, 0.78, 1.0) < 1
rs = np.random.RandomState(7)
spots = [(5, 6), (10, 5), (8, 10), (5, 12), (11, 11), (7, 3)]
for name, bg, fg in eggs:
    b = np.array([int(bg[i:i + 2], 16) for i in (0, 2, 4)], float)
    c = np.array([int(fg[i:i + 2], 16) for i in (0, 2, 4)], float)
    img = np.zeros((16, 16, 4), np.uint8)
    col = np.zeros((16, 16, 3))
    col[:] = b
    for sx, sy in spots:
        col[((xx - sx) ** 2 + (yy - sy) ** 2) < 2.3] = c
    shade = 1.15 - 0.35 * ((xx - 5) ** 2 + (yy - 5) ** 2) ** 0.5 / 11
    col = np.clip(col * shade[..., None] + 18, 0, 255)
    img[..., :3] = col.astype(np.uint8)
    img[..., 3] = np.where(shape, 255, 0)
    edge = shape & ~(np.roll(shape, 1, 0) & np.roll(shape, -1, 0) & np.roll(shape, 1, 1) & np.roll(shape, -1, 1))
    img[edge, :3] = (img[edge, :3] * 0.45).astype(np.uint8)
    os.makedirs(os.path.join(NEW, 'assets', NS, 'textures', 'item'), exist_ok=True)
    Image.fromarray(img, 'RGBA').save(os.path.join(NEW, 'assets', NS, 'textures', 'item', name + '_spawn_egg.png'))
    write({"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{name}_spawn_egg"}},
          'assets', NS, 'models', 'item', name + '_spawn_egg.json')

# 5. one item definition per item model
idir = os.path.join(NEW, 'assets', NS, 'models', 'item')
n = 0
for f in sorted(os.listdir(idir)):
    if f.endswith('.json'):
        write({"model": {"type": "minecraft:model", "model": f"{NS}:item/{f[:-5]}"}}, 'assets', NS, 'items', f)
        n += 1
print('resources ported:', n, 'items,', len(eggs), 'eggs')
