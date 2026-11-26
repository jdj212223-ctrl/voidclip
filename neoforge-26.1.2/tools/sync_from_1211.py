"""Copy chosen files from the 1.21.1 sources into this 26.1.2 build and apply the mechanical renames.

Usage: python3 tools/sync_from_1211.py com/voidclip/world/LevelGenerators.java [more paths relative to src/main/java]
Hand-ported files (renderers, tests, registries...) must be merged by hand instead.
"""
import os
import re
import sys

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(HERE, '..', 'src', 'main', 'java')
DST = os.path.join(HERE, 'src', 'main', 'java')


def port(s):
    s = s.replace('ResourceLocation', 'Identifier')
    s = re.sub(r'\bisClientSide\b(?!\()', 'isClientSide()', s)
    s = re.sub(r'(?<!getNavigation\(\))(?<!nav)\.moveTo\(', '.snapTo(', s)
    s = s.replace('.serverLevel()', '.level()')
    s = s.replace('registryOrThrow(', 'lookupOrThrow(')
    s = s.replace('noCollission()', 'noCollision()')
    s = s.replace('MobSpawnType', 'EntitySpawnReason')
    s = s.replace('getGameProfile().getName()', 'getGameProfile().name()')
    s = s.replace('MobEffects.MOVEMENT_SLOWDOWN', 'MobEffects.SLOWNESS').replace('MobEffects.CONFUSION', 'MobEffects.NAUSEA')
    s = s.replace('chunk.setBlockState(m, s, false);', 'chunk.setBlockState(m, s, 0);')
    return s


for rel in sys.argv[1:]:
    with open(os.path.join(SRC, rel)) as f:
        s = port(f.read())
    with open(os.path.join(DST, rel), 'w') as f:
        f.write(s)
    print('synced', rel)
