"""Offline checks of the finished jar. Usage: python tools/check.py <jar>. Started by build.py.

Languages, models, textures, recipes, damage profiles and the side of every class. Nothing here starts the game.
Other mods are only read, and only when a mods folder is there: for recipes that would clash and for damage type names.
"""
import io
import json
import re
import struct
import sys
import zipfile
from concurrent.futures import ThreadPoolExecutor
from itertools import permutations
from pathlib import Path

HERE = Path(__file__).resolve().parents[1]
PACK = HERE.parents[1]
VANILLA = Path.home() / 'curseforge/minecraft/Install/versions/1.21.1/1.21.1.jar'
UNIVERSAL = Path.home() / 'curseforge/minecraft/Install/libraries/net/neoforged/neoforge/21.1.268/neoforge-21.1.268-universal.jar'
MOD = 'tmoa_health'
WARM = ['winter_hat', 'winter_coat', 'winter_trousers', 'winter_boots']
HEAT = ['heat_hood', 'heat_jacket', 'heat_trousers', 'heat_boots']
errors, notes = [], []


def need(good, text):
    if not good:
        errors.append(text)


def png_size(data):
    return struct.unpack('>II', data[16:24]) if data[:8] == b'\x89PNG\r\n\x1a\n' else None


def class_names(data):
    """Names of all classes in the constant pool, with those inside of descriptors."""
    count, at, texts, names = struct.unpack('>H', data[8:10])[0], 10, {}, set()
    classes, i = [], 1
    while i < count:
        tag = data[at]
        if tag == 1:
            size = struct.unpack('>H', data[at + 1:at + 3])[0]
            texts[i] = data[at + 3:at + 3 + size].decode('utf-8', 'replace')
            at += 3 + size
        else:
            if tag == 7:
                classes.append(struct.unpack('>H', data[at + 1:at + 3])[0])
            at += {3: 5, 4: 5, 5: 9, 6: 9, 7: 3, 8: 3, 9: 5, 10: 5, 11: 5, 12: 5, 15: 4, 16: 3, 17: 5, 18: 5, 19: 3, 20: 3}[tag]
            if tag in (5, 6):
                i += 1
        i += 1
    names.update(texts[c] for c in classes)
    for text in texts.values():
        names.update(re.findall(r'L([\w/$]+);', text))
    return names


def source(name):
    return (HERE / 'src/main/java/dev/tmoa/health' / name).read_text(encoding='utf-8')


def joined(literals):
    """The text of one or more string literals of Java, with one space between them."""
    return re.sub(r'\s+', ' ', ' '.join(re.findall(r'"((?:[^"\\]|\\.)*)"', literals)))


def settings(english):
    """Every entry of the config needs a name on the settings screen. The English tooltip is the comment in the file."""
    comments = {}
    for text, key in re.findall(r'@Num\((.*?)\)\n    public double (\w+)', source('rules/Tuning.java'), re.S):
        comments[key] = joined(text)
    for text, key in re.findall(r'\w\.comment\(((?:\s*"(?:[^"\\]|\\.)*",?)+)\)\s*\.define\w*\("(\w+)"', source('HealthConfig.java')):
        comments[key] = joined(text)
    groups = re.findall(r'^        [A-Z]+\("(\w+)", ("[^)]*)\)', source('rules/Tuning.java'), re.M)
    comments.update({key: joined(text) for key, text in groups})
    need(len(groups) == 8 and len(comments) == 126, f'read {len(comments)} settings in {len(groups)} groups')
    prefix = f'{MOD}.configuration.'
    for key, comment in comments.items():
        need(english.get(f'{prefix}{key}.tooltip') == comment, f'setting {key}: the tooltip is not the comment: {comment}')
    spare = {k.removeprefix(prefix).removesuffix('.tooltip') for k in english if k.startswith(prefix)} - set(comments)
    spare = {k for k in spare if not k.startswith(('title', 'section.', 'difficulty.', 'figureCorner.'))}
    need(not spare, f'texts of settings that do not exist: {sorted(spare)}')
    notes.append(f'{len(comments)} settings and groups with a name and a tooltip')
    return [prefix + key for key in comments]


def style():
    """Rules for the sources that a compiler does not know."""
    paths = [p for d in ('src/main/java', 'tools') for p in (HERE / d).rglob('*') if p.suffix in ('.java', '.py', '.ps1')]
    for path in paths + [HERE / 'build.py']:
        text = path.read_text(encoding='utf-8')
        long = [i for i, line in enumerate(text.split('\n'), 1) if len(line) > 140]
        need(not long, f'{path.name}: lines longer than 140: {long[:5]}')
        if path.suffix == '.java':
            comment = r'\*/\n(?:@[^\n]+\n)*(?:public |abstract |final |sealed )*(?:class|enum|record|interface) '
            need(re.search(comment, text), f'{path.name}: the class has no comment')


def languages(files):
    langs = {n.rsplit('/', 1)[1][:-5]: json.loads(files[n]) for n in files if f'assets/{MOD}/lang/' in n}
    need(set(langs) == {'en_us', 'tr_tr', 'ru_ru'}, f'languages: {sorted(langs)}')
    english = langs['en_us']
    holes = lambda text: sorted(re.findall(r'%(?:\d\$)?s', text))
    for name, lang in langs.items():
        need(set(lang) == set(english), f'{name}: keys differ: {sorted(set(lang) ^ set(english))[:5]}')
        for key, text in lang.items():
            need(text.strip(), f'{name}: {key} is empty')
            need(holes(text) == holes(english.get(key, '')), f'{name}: {key} has other placeholders')
    part, wound, treat = (re.findall(r'^\s+\w+\("([a-z_]+)"', source(f'rules/{n}.java'), re.M)
                          for n in ('Part', 'WoundType', 'Treatment'))
    need(len(part) == 13 and len(wound) == 11 and len(treat) == 22, f'read {len(part)} parts, {len(wound)} wounds, {len(treat)} treatments')
    keys = [f'{MOD}.part.{n}' for n in part] + [f'{MOD}.wound.{n}' for n in wound] + [f'{MOD}.{k}.{n}' for n in treat
            for k in ('treat', 'effect')]
    code = '\n'.join(p.read_text(encoding='utf-8') for p in (HERE / 'src/main/java').rglob('*.java'))
    ills, icons = ({i: int(w) for i, w in re.findall(r'^\s+[A-Z]+\("([a-z_]+)", (\d)\)', source(n), re.M)}
                   for n in ('rules/Illnesses.java', 'ui/EffectRow.java'))
    for kind, worst in ills.items():
        keys.append(f'{MOD}.illness.{kind}.about')
        keys += [f'{MOD}.{k}' for s in range(1, worst + 1)
                for k in (f'illness.{kind}.{s}', f'illness.{kind}.{s}.help', f'message.illness.{kind}.{s}')]
    keys += [f'death.attack.{MOD}.{n.rsplit("/", 1)[1][:-5]}' for n in files if n.startswith(f'data/{MOD}/damage_type/')]
    sounds = json.loads(files[f'assets/{MOD}/sounds.json'])
    for name, sound in sounds.items():
        keys.append(sound['subtitle'])
        for one in sound['sounds']:
            need(one.get('type') == 'event' or f"assets/{MOD}/sounds/{one['name'].split(':')[1]}.ogg" in files,
                    f'sound {name}: no file for {one["name"]}')
    need(ills and ills.items() <= icons.items() and icons.keys() - ills.keys() == {'bleeding', 'infection'},
            'the icons and the illnesses differ')
    for kind, worst in icons.items():
        for stage in range(1, worst + 1):
            name = f'assets/{MOD}/textures/gui/sprites/illness/{kind}_{stage}.png'
            need(name in files and png_size(files[name]) == (18, 18), f'icon {name}')
    for layer in ('winter_layer_1', 'winter_layer_2', 'heat_layer_1', 'heat_layer_2'):
        need(png_size(files.get(f'assets/{MOD}/textures/models/armor/{layer}.png', b'')) == (128, 128), f'no texture {layer}')
    need(sum('.illness.' in k for k in keys) > 30, 'the illnesses were not read')
    for text in set(re.findall(r'"((?:tmoa_health|itemGroup|key)\.[\w.]+)"', code)):
        if text.endswith('.'):
            need(any(k.startswith(text) for k in english), f'no text starts with {text}')
        elif not text.endswith(('.toml', '.json')):
            keys.append(text)
    main_lines = re.findall(r'"(\w+)"', ' '.join(re.findall(r'^\s+return .*', source('ui/MainLine.java'), re.M)))
    need(len(main_lines) == 19, f'read {len(main_lines)} main lines')
    keys += [f'{MOD}.main.{k}{o}' for k in main_lines for o in ('', '.other')]
    keys += settings(english)
    for key in keys:
        need(key in english, f'no text for {key}')
    return treat, english


def items(files, treat, english):
    names = [n for n in treat if n != 'surgical_stitch' and not n.startswith('remove_')] + ['dirty_rag', 'dirty_bandage', 'fermented_mash',
            'medical_alcohol', 'suture_thread', 'surgical_thread'] + WARM + HEAT
    models = {n.rsplit('/', 1)[1][:-5] for n in files if n.startswith(f'assets/{MOD}/models/item/')}
    need(models == set(names), f'models and items differ: {models ^ set(names)}')
    for name in names:
        need(f'item.{MOD}.{name}' in english, f'{name} has no name')
        model = json.loads(files.get(f'assets/{MOD}/models/item/{name}.json', '{}'))
        for texture in model.get('textures', {}).values():
            space, path = texture.split(':')
            data = files.get(f'assets/{space}/textures/{path}.png')
            need(space == MOD and data and png_size(data), f'{name}: texture {texture} is missing')
        need(len(model.get('elements', [])) > 1, f'{name} is not a 3D model')
        for box in model.get('elements', []):
            need(all(-16 <= v <= 32 for v in box['from'] + box['to']), f'{name}: box outside of the allowed space')
            need(abs(box.get('rotation', {}).get('angle', 0)) in (0, 22.5, 45), f'{name}: angle not allowed')
            for face in box['faces'].values():
                need(all(0 <= v <= 16 for v in face['uv']) and face['texture'].strip('#') in model['textures'], f'{name}: bad face')
        need(8 <= len(model['elements']) <= 30, f'{name} has {len(model["elements"])} boxes')
        need(model.get('gui_light') == 'side', f'{name}: the light of a flat item')
        need(max(png_size(files[f'assets/{MOD}/textures/item/{name}.png'])) <= 32, f'{name}: texture too large')
        deep = [max(b['to'][i] for b in model['elements']) - min(b['from'][i] for b in model['elements']) for i in range(3)]
        need(min(deep) >= 2, f'{name} is flat')
        views = model.get('display', {})
        need({'gui', 'firstperson_righthand', 'thirdperson_righthand', 'ground', 'fixed'} <= set(views), f'{name}: views missing')
        need(views['firstperson_righthand']['scale'][0] <= 0.45 and views['ground']['scale'][0] <= 0.5,
                f'{name} is too large in the hand or on the ground')
    need(not [n for n in files if '/textures/gui/' in n and '/sprites/illness/' not in n],
            'the screen is made of plain rectangles and needs no texture')
    return names


def ids(ingredient):
    """One ingredient as a list of item ids and #tags."""
    if isinstance(ingredient, str):
        return [ingredient]
    if isinstance(ingredient, list):
        return [i for one in ingredient for i in ids(one)]
    if ingredient.get('type') == 'neoforge:components':
        return [ingredient['items']]
    if 'item' in ingredient:
        return [ingredient['item']]
    return ['#' + ingredient['tag']] if 'tag' in ingredient else ['?']


def grid(recipe):
    """Shape and ingredients of a crafting recipe, or None."""
    kind = recipe.get('type', '').removeprefix('minecraft:')
    if kind == 'crafting_shapeless' and 'ingredients' in recipe:
        return None, [ids(i) for i in recipe['ingredients']]
    if kind == 'crafting_shaped' and 'pattern' in recipe:
        rows = [r for r in recipe['pattern']]
        cells = [c for r in rows for c in r if c != ' ']
        return tuple(re.sub(r'[^ ]', 'x', r) for r in rows), [ids(recipe['key'][c]) if c in recipe['key'] else ['?'] for c in cells]
    return None


def read_jar(path):
    """Recipes, item tags and damage types of a jar, with the jars inside of it."""
    recipes, tags, damage = {}, {}, set()

    def scan(z, depth):
        for n in z.namelist():
            if m := re.match(r'data/([^/]+)/recipes?/(.+)\.json$', n):
                try:
                    recipes[f'{m[1]}:{m[2]}'] = json.loads(z.read(n))
                except ValueError:
                    pass
            elif m := re.match(r'data/([^/]+)/tags/items?/(.+)\.json$', n):
                try:
                    values = json.loads(z.read(n)).get('values', [])
                    tags.setdefault(f'#{m[1]}:{m[2]}', set()).update(v if isinstance(v, str) else v['id'] for v in values)
                except ValueError:
                    pass
            elif m := re.match(r'data/([^/]+)/damage_type/(.+)\.json$', n):
                damage.add(f'{m[1]}:{m[2]}')
            elif depth < 2 and n.startswith('META-INF/jar') and n.endswith('.jar'):
                scan(zipfile.ZipFile(io.BytesIO(z.read(n))), depth + 1)
    with zipfile.ZipFile(path) as z:
        scan(z, 0)
    return recipes, tags, damage


def recipes(files, names):
    others = [VANILLA, UNIVERSAL] + sorted((Path.home() / 'curseforge/minecraft/Instances/The Machinery of Ages/mods').glob('*.jar'))
    with ThreadPoolExecutor() as pool:
        found = list(pool.map(read_jar, others))
    tags, damage, theirs = {}, set(), {}
    for other_recipes, other_tags, other_damage in found:
        theirs.update(other_recipes)
        damage |= other_damage
        for tag, values in other_tags.items():
            tags.setdefault(tag, set()).update(values)

    def expand(name, seen=()):
        if not name.startswith('#'):
            return {name}
        return set().union(*(expand(v, (*seen, name)) for v in tags.get(name, ()) if v not in seen)) if name not in seen else set()

    with zipfile.ZipFile(VANILLA) as z:
        vanilla = {'minecraft:' + n.rsplit('/', 1)[1][:-5] for n in z.namelist() if n.startswith('assets/minecraft/models/item/')}
    ours = {n: json.loads(d) for n, d in files.items() if n.startswith(f'data/{MOD}/recipe/')}
    made = set()
    for name, recipe in ours.items():
        result = recipe['result']['id']
        made.add(result)
        need(result.removeprefix(MOD + ':') in names, f'{name}: unknown result {result}')
        parts = grid(recipe)[1] if grid(recipe) else [ids(recipe['ingredient'])]
        for ingredient in [i for p in parts for i in p]:
            tagged = ingredient.startswith('#')
            known = bool(expand(ingredient)) if tagged else ingredient in vanilla or ingredient.removeprefix(MOD + ':') in names
            need(known, f'{name}: unknown ingredient {ingredient}')
    makers = {k: sorted(n for n, r in ours.items() if r['result']['id'] == f'{MOD}:{k}') for k in ('sterile_bandage', 'alcohol_wipe')}
    for kind, found in makers.items():
        need(found == [f'data/{MOD}/recipe/{kind}.json'], f'{kind} has other recipes: {found}')
        need({'item': f'{MOD}:medical_alcohol'} in ours[f'data/{MOD}/recipe/{kind}.json'].get('ingredients', []),
                f'{kind} is made with alcohol and nothing else')
    need(not [n for n, r in ours.items() if grid(r) and any(f'{MOD}:antiseptic' in i for i in grid(r)[1])
            and 'first_aid_kit' not in n], 'antiseptic is for wounds')
    tag = lambda n: json.loads(files[n])['values']
    need(tag(f'data/{MOD}/tags/item/warm_clothing.json') == [f'{MOD}:{n}' for n in WARM]
            and tag(f'data/{MOD}/tags/item/heat_clothing.json') == [f'{MOD}:{n}' for n in HEAT], 'the tags of the clothes')
    for place, name in enumerate(('head', 'chest', 'leg', 'foot')):
        need(tag(f'data/minecraft/tags/item/enchantable/{name}_armor.json') == [f'{MOD}:{WARM[place]}', f'{MOD}:{HEAT[place]}'],
                f'enchanting on the {name}')
    loot_only = {f'{MOD}:{n}' for n in names} - made - {f'{MOD}:{n}' for n in ('dirty_rag', 'dirty_bandage', 'blood_bag')}
    need(not loot_only, f'no recipe for {sorted(loot_only)}')

    def same(a, b):
        """Whether one filled grid could match both recipes."""
        (shape_a, in_a), (shape_b, in_b) = a, b
        if len(in_a) != len(in_b) or shape_a and shape_b and shape_a not in (shape_b, tuple(r[::-1] for r in shape_b)):
            return False
        sets_a, sets_b = [set().union(*map(expand, i)) for i in in_a], [set().union(*map(expand, i)) for i in in_b]
        if shape_a and shape_b:
            return all(x & y for x, y in zip(sets_a, sets_b))
        used = set()

        def match(i):
            if i == len(sets_a):
                return True
            for j, other in enumerate(sets_b):
                if j not in used and sets_a[i] & other:
                    used.add(j)
                    if match(i + 1):
                        return True
                    used.discard(j)
            return False
        return match(0)

    crafting = {n: grid(r) for n, r in ours.items() if grid(r)}
    for (a, x), (b, y) in ((p, q) for i, p in enumerate(crafting.items()) for q in list(crafting.items())[i + 1:]):
        need(not same(x, y), f'{a} and {b} can be the same grid')
    for other, recipe in theirs.items():
        if recipe.get('type', '').startswith(('minecraft:crafting', 'crafting')) and not other.startswith(MOD) and grid(recipe):
            for name, own in crafting.items():
                need(not same(own, grid(recipe)), f'{name} clashes with {other}')
    cooking = [(r['type'], i) for r in ours.values() if 'ingredient' in r for i in ids(r['ingredient'])]
    need(len(cooking) == len(set(cooking)), 'two cooking recipes for one item')
    notes.append(f'{len(ours)} recipes compared with {len(theirs)} others from {len(others)} jars')
    return damage


def profiles(files, damage):
    damage |= {f'{MOD}:{n.rsplit("/", 1)[1][:-5]}' for n in files if n.startswith(f'data/{MOD}/damage_type/')}
    named = set()
    for n, data in files.items():
        if n.startswith(f'data/{MOD}/{MOD}/profile/'):
            named |= {d for d in json.loads(data).get('damage_types', []) if not d.startswith('#')}
    need('neoforge:poison' in named, 'poison must not make wounds')
    unknown = sorted(d for d in named - damage)
    need(not [d for d in unknown if d.startswith(('minecraft:', MOD))], f'unknown damage types: {unknown}')
    if unknown:
        notes.append('damage types not found in this pack: ' + ', '.join(unknown))
    notes.append('damage types that use the fallback: ' + ', '.join(sorted(d for d in damage - named if not d.startswith('minecraft:'))))


def sides(files):
    client = ('net/minecraft/client/', 'com/mojang/blaze3d/', 'net/neoforged/neoforge/client/', 'org/lwjgl/',
            f'dev/tmoa/health/client/', 'java/awt/')
    count = 0
    for n, data in files.items():
        if n.endswith('.class'):
            count += 1
            names = class_names(data)
            if '/health/client/' not in n and not n.endswith(('/PlayerModelMixin.class', '/GameRendererMixin.class')):
                bad = sorted(c for c in names if c.startswith(client))
                need(not bad, f'{n} uses client classes: {bad[:3]}')
            if '/health/client/' in n:
                need(not any(word in data for word in (b'setYRot', b'setXRot', b'setYHeadRot', b'turn\x01', b'lookAt')),
                     f'{n}: the shivering must never turn the player')
            if '/health/rules/' in n or '/health/ui/' in n:
                bad = sorted(c for c in names if c.startswith(('net/', 'com/mojang')))
                need(not bad, f'{n} is not free of Minecraft: {bad[:3]}')
            if '/api/' not in n and '/health/client/' not in n and '/mixin/' not in n:
                need(not any(c.startswith('dev/tmoa/') and not c.startswith('dev/tmoa/health/') for c in names), f'{n} uses another mod')
    notes.append(f'{count} classes on the right side')
    with zipfile.ZipFile(UNIVERSAL.parents[3] / 'minecraft/client/1.21.1-20240808.144430/client-1.21.1-20240808.144430-srg.jar'
                         if (UNIVERSAL.parents[3] / 'minecraft').exists() else
                         UNIVERSAL.parents[4] / 'minecraft/client/1.21.1-20240808.144430/client-1.21.1-20240808.144430-srg.jar') as z:
        player = z.read('net/minecraft/server/level/ServerPlayer.class')
        need(b'doCheckFallDamage' in player and b'(DDDZ)V' in player, 'the landing hook target is missing')
        food = z.read('net/minecraft/world/food/FoodData.class')
        model = z.read('net/minecraft/client/model/PlayerModel.class')
        renderer = z.read('net/minecraft/client/renderer/GameRenderer.class')
        need(b'spinningEffectIntensity' in renderer and b'renderLevel' in renderer, 'the target of the dizziness mixin is gone')
        need(b'setupAnim' in model and b'(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V' in model,
                'the target of the model mixin is gone')
        need(b'isHurt' in food and b'(Lnet/minecraft/world/entity/player/Player;)V' in food, 'the target of the food mixin is gone')


def api(files):
    """Other mods are built against these names. Nothing here may ever be renamed or taken away."""
    wanted = {
        'TraumaApi': 'VERSION lastHit wounds addWound setBodyHeat bloodLoss pain healAll getBodyHeat onWoundStopped setWetness '
                     'handlesCold handlesHeat illnesses illnessStage coughed',
        'TraumaApi$Hit': 'part wound gameTime', 'TraumaApi$WoundInfo': 'id part type healed infection dressed bleeding',
        'TraumaApi$ArmourListener': 'woundStopped', 'TraumaApi$IllnessInfo': 'id stage worst',
        'WoundMadeEvent': 'getServerPlayer getWoundId getPart getWound getSource getDirectAttacker',
        'BodyHeatTreatedEvent': 'getServerPlayer getGiver getTreatment getHeatBefore getHeatAfter getChange',
    }
    for name, members in wanted.items():
        data = files.get(f'dev/tmoa/health/api/{name}.class', b'')
        for member in members.split():
            need(len(member).to_bytes(2, 'big') + member.encode() in data, f'API: {name}.{member} is gone')


def main():
    with zipfile.ZipFile(sys.argv[1]) as z:
        need(len(z.namelist()) == len(set(z.namelist())), 'files twice in the jar')
        files = {n: z.read(n) for n in z.namelist()}
    for n, data in files.items():
        if n.endswith(('.json', '.mcmeta')):
            json.loads(data)
        need(b'\\Users\\' not in data and b'/Users/' not in data and b'@gmail' not in data, f'private data in {n}')
    mixins = json.loads(files[f'{MOD}.mixins.json'])
    need(mixins['mixins'] == ['FoodDataMixin', 'LandingMixin'] and mixins['client'] == ['GameRendererMixin', 'PlayerModelMixin'],
            'a new mixin: explain it in docs/DESIGN.md first')
    need(not [n for n in files if '/shaders/' in n], 'no shaders')
    shown = b''.join(d for n, d in files.items() if '/lang/' in n or n.endswith(('.toml', '.mcmeta')))
    need(b'Trauma' not in shown and shown.count(b'The Machinery of Ages: Vulnus') == 4, 'the name of the mod')
    need(not [n for n, d in files.items() if b'riage' in d or b'yungspider' in d], 'nothing of Triage is left, so nothing may name it')
    config = files['dev/tmoa/health/HealthConfig.class']
    for option in (b'cornerFigure', b'deathWarnings', b'allMessages', b'showHearts'):
        need(option in config, f'client option {option.decode()} is missing')
    style()
    treat, english = languages(files)
    names = items(files, treat, english)
    profiles(files, recipes(files, names))
    sides(files)
    api(files)
    for note in notes:
        print('note:', note)
    for error in errors:
        print('ERROR:', error)
    print('checks failed' if errors else f'all checks passed: {len(english)} texts in 3 languages, {len(names)} items')
    sys.exit(bool(errors))


if __name__ == '__main__':
    main()
