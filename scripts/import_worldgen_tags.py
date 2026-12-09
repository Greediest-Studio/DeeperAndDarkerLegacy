"""Import vanilla 1.20.1 tag closures needed by the DAD feature algorithms.

Input: official Mojang server jar, verified by the reference download step.
The extracted data is separate from the DAD manifest and survives reimports.
"""
from pathlib import Path
import json, zipfile

root = Path(__file__).resolve().parents[1]
seeds = ['replaceable_by_trees', 'logs', 'dirt', 'features_cannot_replace',
         'lava_pool_stone_cannot_replace', 'snow_layer_cannot_survive_on',
         'snow_layer_can_survive_on']
result = {}
with zipfile.ZipFile(root / 'build/reference-1.20.1/server.jar') as jar:
    def load(name):
        namespace, path = name.split(':')
        key = f'{namespace}/tags/blocks/{path}.json'
        if key in result:
            return
        data = json.loads(jar.read('data/' + key))
        result[key] = data
        for entry in data['values']:
            value = entry if isinstance(entry, str) else entry['id']
            if value.startswith('#'):
                load(value[1:])
    for name in seeds:
        load('minecraft:' + name)
target = root / 'src/main/resources/assets/deeperdarker/legacy/vanilla-worldgen-tags.json'
target.write_text(json.dumps(result, indent=2) + '\n', encoding='utf-8')
print(f'Imported {len(result)} vanilla block tags')
