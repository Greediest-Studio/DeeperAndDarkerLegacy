"""Convert own upstream models/states; reference vanilla and FFD templates without copying them.

Run after import_upstream.py. Also safe to rerun: always reads original upstream files.
"""
import argparse
import json
from pathlib import Path
import zipfile

ROOT = Path(__file__).resolve().parents[1]
UPSTREAM = ROOT.parent / 'DeeperAndDarker'
OUT = ROOT / 'src/main/resources/assets/deeperdarker'

ALIASES = {
    'slab': 'half_slab', 'slab_top': 'upper_slab',
    'template_wall_post': 'wall_post', 'template_wall_side': 'wall_side', 'template_wall_side_tall': 'wall_side',
    'template_torch': 'torch', 'template_torch_wall': 'torch_wall',
    'template_fence_gate': 'fence_gate_closed', 'template_fence_gate_open': 'fence_gate_open',
    'template_fence_gate_wall': 'wall_gate_closed', 'template_fence_gate_wall_open': 'wall_gate_open',
    'template_spawn_egg': 'spawn_egg', 'template_skull': 'skull',
}
for family in ['fire_floor', 'fire_side', 'fire_side_alt', 'glass_pane_noside', 'glass_pane_noside_alt',
               'glass_pane_post', 'glass_pane_side', 'glass_pane_side_alt']:
    ALIASES['template_' + family] = family
for half in ['bottom', 'top']:
    for hinge in ['left', 'right']:
        for opened in [False, True]:
            ALIASES[f'door_{half}_{hinge}' + ('_open' if opened else '')] = f'door_{half}' + ('_rh' if (hinge == 'right') != opened else '')

FFD = {'honey_block', 'pointed_dripstone', 'sculk', 'template_lantern', 'template_hanging_lantern',
       'template_orientable_trapdoor_bottom', 'template_orientable_trapdoor_open', 'template_orientable_trapdoor_top'}

def save(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')

def original_files(folder):
    found = {}
    for tree in ['generated', 'resources']:
        base = UPSTREAM / 'src/main' / tree / 'assets/deeperdarker' / folder
        for file in base.rglob('*.json'):
            found[file.relative_to(base)] = file
    return found

def map_model(parent):
    ns, path = parent.split(':', 1) if ':' in parent else ('minecraft', parent)
    if ns != 'minecraft': return parent
    folder, _, basename = path.rpartition('/')
    if basename == 'template_campfire': return 'farmers_future_delight:block/campfire_template'
    if basename in FFD: return f'farmers_future_delight:{path}'
    return 'minecraft:' + (folder + '/' if folder else '') + ALIASES.get(basename, basename)

def textures(tex):
    if tex == 'minecraft:block/polished_deepslate': return 'farmers_future_delight:block/polished_deepslate'
    if tex == 'block/flower_pot': return 'minecraft:blocks/flower_pot'
    return tex

def legacy_refs(value):
    if isinstance(value, list): return [legacy_refs(v) for v in value]
    if not isinstance(value, dict): return value
    result = {}
    for key, child in value.items():
        if key == 'model' and isinstance(child, str):
            child = child.replace(':block/', ':')
            if child in ('minecraft:sculk', 'minecraft:campfire_off'): child=child.replace('minecraft:', 'farmers_future_delight:')
            result[key] = child
        else: result[key] = legacy_refs(child)
    return result

def processor_states(value):
    if isinstance(value, list): return [processor_states(v) for v in value]
    if not isinstance(value, dict): return value
    if 'Name' in value:
        props = dict(value.get('Properties', {}))
        name = value['Name']
        if name == 'minecraft:sculk_vein':
            high = int(props.pop('west', 'false') == 'true') + 2 * int(props.pop('east', 'false') == 'true')
            name = 'farmers_future_delight:sculk_vein' + (f'_{high}' if high else '')
        return name + ('[' + ','.join(f'{k}={v}' for k,v in props.items()) + ']' if props else '')
    return {k: processor_states(v) for k,v in value.items()}

def main():
    for path, file in original_files('models').items():
        data = json.loads(file.read_text(encoding='utf-8'))
        if 'parent' in data: data['parent'] = map_model(data['parent'])
        # FFD owns the dynamic trim selector and tinted overlays for registered ItemArmor.
        # These modern generated palettes are unreachable in 1.12 and must not be stitched.
        if any('minecraft:trims/items/' in str(v) for v in data.get('textures', {}).values()):
            data['textures'] = {k: textures(v) for k, v in data['textures'].items() if not v.startswith('minecraft:trims/items/')}
        elif 'textures' in data: data['textures'] = {k: textures(v) for k,v in data['textures'].items()}
        # Old templates do not always supply the modern particle aliases.
        tex = data.get('textures', {})
        if path.stem == 'echo_farmland' and 'dirt' in tex: tex['particle'] = tex['dirt']
        elif path.stem == 'ice_lily_flowerless': tex['particle'] = 'deeperdarker:block/ice_lily'
        elif '_fire_' in path.stem and 'fire' in tex: tex['particle'] = tex['fire']
        if 'overrides' in data:
            data['overrides'] = [v for v in data['overrides'] if 'trim_type' not in v.get('predicate', {})]
            if not data['overrides']: del data['overrides']
        save(OUT / 'models' / path, data)
    for path, file in original_files('blockstates').items():
        data = json.loads(file.read_text(encoding='utf-8'))
        if 'variants' in data and '' in data['variants']:
            data['variants']['normal'] = data['variants'].pop('')
        if 'variants' in data and any('face=' in k for k in data['variants']):
            variants = {}
            for key, model in data['variants'].items():
                props = dict(p.split('=') for p in key.split(','))
                face = props.pop('face')
                if face != 'wall':
                    if props['facing'] != 'north': continue
                    props['facing'] = 'up' if face == 'floor' else 'down'
                variants[','.join(f'{k}={v}' for k,v in sorted(props.items()))] = model
            data['variants'] = variants
        if path.stem.endswith('_wall') and 'multipart' in data:
            converted = []
            for part in data['multipart']:
                when = part.get('when', {})
                if 'tall' in when.values(): continue
                part['when'] = {k: ('true' if v == 'low' else 'false' if v == 'none' else v) for k,v in when.items()}
                converted.append(part)
            data['multipart'] = converted
        save(OUT / 'blockstates' / path, legacy_refs(data))
    print('Converted own blockstates/model parents; armor trim rendering delegated to FFD.')
    save(OUT / 'blockstates/acid.json', {'forge_marker': 1, 'variants': {'fluid': {'model': 'forge:fluid', 'custom': {'fluid': 'deeperdarker_acid'}}}})
    # Runtime evaluator resolves optional FFD content after module handoffs are known.
    data = json.loads((OUT / 'legacy/data.json').read_text(encoding='utf-8'))
    save(OUT / 'legacy/structures.json', sorted(p.relative_to(OUT / 'structures').with_suffix('').as_posix() for p in (OUT / 'structures').rglob('*.nbt')))
    for path in data:
        if path.startswith('deeperdarker/loot_tables/'):
            save(OUT / path[len('deeperdarker/'):], {'pools': []})
        for modern, legacy in [('template_pool', 'template_pools'), ('processor_list', 'processor_lists')]:
            prefix = f'deeperdarker/worldgen/{modern}/'
            if path.startswith(prefix): save(OUT / legacy / path[len(prefix):], processor_states(data[path]))

if __name__ == '__main__': main()
