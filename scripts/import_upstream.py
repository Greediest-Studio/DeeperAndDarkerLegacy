"""Reproducible source/resource import. No downloaded or generated vanilla assets.

Usage: py scripts/import_upstream.py [../DeeperAndDarker]
Keep executable converters in scripts; tools/build contain only disposable diagnostics.
"""
from pathlib import Path
import collections
import hashlib
import json
import re
import shutil
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
UPSTREAM = Path(sys.argv[1] if len(sys.argv) > 1 else ROOT.parent / 'DeeperAndDarker').resolve()
RES = ROOT / 'src/main/resources'
OUT = RES / 'assets/deeperdarker/legacy'
JAVA = UPSTREAM / 'src/main/java/com/kyanite/deeperdarker'


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')


def declaration(text, start):
    depth = 0
    quoted = False
    escape = False
    for i in range(start, len(text)):
        c = text[i]
        if quoted:
            if escape: escape = False
            elif c == '\\': escape = True
            elif c == '"': quoted = False
        elif c == '"': quoted = True
        elif c in '({[': depth += 1
        elif c in ')}]': depth -= 1
        elif c == ';' and depth == 0: return text[start:i]
    raise ValueError('Unterminated declaration')


def definitions(file, kind):
    text = (JAVA / file).read_text(encoding='utf-8')
    result = []
    for match in re.finditer(r'public static final ' + kind + r'(?:<[^;=]+>)?\s+(\w+)\s*=\s*', text):
        expression = declaration(text, match.end())
        identity = re.match(r'register(WithoutItem)?\("([^"]+)"', expression)
        if not identity: continue
        base = re.search(r'new (\w+)\(', expression)
        copy = re.search(r'Properties\.copy\((?:Blocks\.)?(\w+)\)', expression)
        d = {'id': identity[2], 'constant': match[1], 'base': base[1] if base else 'FlowerPotBlock',
             'item': identity[1] is None, 'source': expression}
        if copy: d['copy'] = copy[1].lower()
        for field, pattern in [('hardness', r'\.strength\((-?[\d.]+)[fF]?'),
                               ('resistance', r'\.strength\(-?[\d.]+[fF]?,\s*([\d.]+)'),
                               ('durability', r'\.durability\((\d+)\)'),
                               ('stack', r'\.stacksTo\((\d+)\)'),
                               ('nutrition', r'\.nutrition\((\d+)\)'),
                               ('saturation', r'\.saturationMod\(([\d.]+)')]:
            value = re.search(pattern, expression)
            if value: d[field] = float(value[1])
        light = re.search(r'\.lightLevel\([^)]*?->\s*(\d+)\)', expression)
        if light: d['light'] = int(light[1])
        sound = re.search(r'\.sound\(SoundType\.(\w+)\)', expression)
        if sound: d['sound'] = sound[1]
        rarity = re.search(r'\.rarity\(Rarity\.(\w+)\)', expression)
        if rarity: d['rarity'] = rarity[1]
        d['no_collision'] = '.noCollission()' in expression
        d['transparent'] = '.noOcclusion()' in expression or d['no_collision']
        d['fire_resistant'] = '.fireResistant()' in expression
        result.append(d)
    return result


def main():
    blocks = definitions('content/DDBlocks.java', 'Block')
    items = definitions('content/DDItems.java', 'Item')
    entities = definitions('content/DDEntities.java', 'EntityType')
    assets = {}
    data = {}
    for source in ['generated', 'resources']:
        base = UPSTREAM / 'src/main' / source
        for p in (base / 'assets/deeperdarker').rglob('*'):
            if p.is_file(): assets[p.relative_to(base / 'assets/deeperdarker').as_posix()] = p
        for p in (base / 'data').rglob('*.json'):
            data[p.relative_to(base / 'data').as_posix()] = json.loads(p.read_text(encoding='utf-8'))
        for p in (base / 'data/deeperdarker/structures').rglob('*.nbt'):
            target = RES / 'assets/deeperdarker/structures' / p.relative_to(base / 'data/deeperdarker/structures')
            target.parent.mkdir(parents=True, exist_ok=True); shutil.copy2(p, target)
    for name, path in assets.items():
        if name.startswith('lang/') and name.endswith('.json'):
            lang = json.loads(path.read_text(encoding='utf-8'))
            lines = []
            for key, value in lang.items():
                if key.startswith('block.deeperdarker.'): key = 'tile.deeperdarker.' + key[len('block.deeperdarker.'):] + '.name'
                elif key.startswith('item.deeperdarker.'): key += '.name'
                elif key.startswith('entity.deeperdarker.'): key += '.name'
                lines.append(key + '=' + str(value).replace('\n', '\\n'))
            target = RES / 'assets/deeperdarker' / name.replace('.json', '.lang')
            target.parent.mkdir(parents=True, exist_ok=True); target.write_text('\n'.join(lines)+'\n', encoding='utf-8')
        else:
            target = RES / 'assets/deeperdarker' / name
            target.parent.mkdir(parents=True, exist_ok=True); shutil.copy2(path, target)
    for block in blocks:
        name = block['id']; state_file = assets.get('blockstates/'+name+'.json')
        props = collections.defaultdict(set)
        if state_file:
            states = json.loads(state_file.read_text())
            for key in states.get('variants', {}):
                for pair in key.split(','):
                    if '=' in pair:
                        k,v = pair.split('='); props[k].add(v)
            block['properties'] = {k:sorted(v) for k,v in props.items()}
        else: block['properties'] = {}
    manifest = {'upstream': subprocess.check_output(['git', '-C', str(UPSTREAM), 'rev-parse', 'HEAD'], text=True).strip(),
                'blocks': blocks, 'items': items, 'entities': entities}
    write(OUT / 'content.json', manifest)
    write(OUT / 'data.json', data)
    audit = {'upstream_commit':manifest['upstream'], 'blocks':len(blocks), 'standalone_items':len(items),
             'entity_types':len(entities), 'assets':len(assets), 'data_files':len(data),
             'biomes':[k for k in data if k.startswith('deeperdarker/worldgen/biome/')],
             'recipe_types':dict(collections.Counter(v.get('type') for k,v in data.items() if k.startswith('deeperdarker/recipes/')))}
    write(ROOT / 'porting/source-inventory.json', audit)
    print(json.dumps(audit, ensure_ascii=False, indent=2))


if __name__ == '__main__': main()
