"""Prepares the check of the settings screen in the real game. Starts nothing and never writes into the pack.

From the project folder: python -B tmoa-mods/health/tools/game/settings_run.py old|new|pack [outbreak.jar]
old   an empty game with Vulnus 0.4.0 from the backup, which writes a world and a config with changed values
new   the same game, world and config with the version in build
pack  a full copy of the pack in a folder of its own, with the version in build, and Outbreak from the given jar
Then: tmoa-tests/run_lab.ps1 -Lab solo-vulnus-settings, or -Lab vulnus-lab for the full copy.
"""
import json
import re
import shutil
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[3]
PACK = Path.home() / 'curseforge/minecraft/Instances/The Machinery of Ages'
SOLO = 'solo-vulnus-settings'
OLD = ROOT / 'tmoa-backups/health-before-0.4.1/tmoa_health-0.4.0.jar'


def run(*command):
    subprocess.run([sys.executable, '-B', *map(str, command)], check=True)


def whole_pack(lab, new, outbreak):
    """The mods, settings and scripts of the pack, and a new test world. Worlds of the player are not copied."""
    (lab / 'mods').mkdir(parents=True, exist_ok=True)
    skipped = ('CrashAssistant', 'tmoa_health-', *(['tmoa_outbreak-'] if outbreak else []))
    wanted = [p for p in (PACK / 'mods').glob('*.jar') if not p.name.startswith(skipped)] + [new, *outbreak]
    for old in (lab / 'mods').glob('*.jar'):
        if old.name not in {p.name for p in wanted}:
            old.unlink()
    for jar in wanted:
        to = lab / 'mods' / jar.name
        if not to.exists() or to.stat().st_size != jar.stat().st_size or jar.name.startswith('tmoa_'):
            shutil.copy2(jar, to)
    skip = shutil.ignore_patterns('engineering', 'audit', 'exported', 'CrashAssistant*')
    for name in ('kubejs', 'config', 'defaultconfigs', 'tacz', 'resourcepacks'):
        shutil.rmtree(lab / name, ignore_errors=True)
        if (PACK / name).exists():
            shutil.copytree(PACK / name, lab / name, ignore=skip)
    options = (PACK / 'options.txt').read_text(encoding='utf-8')
    for key, value in (('lang', 'en_us'), ('pauseOnLostFocus', 'false'), ('fullscreen', 'false'),
                       ('soundCategory_master', '0.0')):
        options = re.sub(rf'(?m)^{key}:.*$', f'{key}:{value}', options)
    (lab / 'options.txt').write_text(options, encoding='utf-8')
    # The helpers for test worlds belong to the Cities mod, wherever it keeps them.
    sys.path[:0] = {str(p.parent) for name in ('lab', 'labworld') for p in (ROOT / 'tmoa-mods/cities').rglob(f'{name}.py')}
    import lab as cities_lab
    import labworld
    save = lab / 'saves/VulnusTest'
    shutil.rmtree(save, ignore_errors=True)
    save.mkdir(parents=True)
    labworld.fresh(PACK / 'saves/Project Machinery/level.dat', save / 'level.dat', 4242)
    cities_lab.LAB = lab
    (lab / 'vulnus.args').write_text(cities_lab.arguments('VulnusTest'))


def main():
    part = sys.argv[1]
    lab = ROOT / 'tmoa-backups' / ('vulnus-lab' if part == 'pack' else SOLO)
    new = next((ROOT / 'tmoa-mods/health/build').glob('tmoa_health-*.jar'))
    if part == 'old':
        # The scripts need KubeJS. The mod itself stays alone.
        helpers = [p for p in (PACK / 'mods').glob('*.jar') if p.name.lower().startswith(('kubejs-neoforge', 'rhino-'))]
        run(ROOT / 'tmoa-tests/mod_solo.py', SOLO, OLD, *helpers)
        (lab / 'config').mkdir(exist_ok=True)
        (lab / 'config/tmoa_health-server.toml').write_text('commonCold = true\n[bleeding]\nlacerationSeconds = 500.0\n')
    elif part == 'new':
        for jar in (lab / 'mods').glob('tmoa_health-*.jar'):
            jar.unlink()
        shutil.copy2(new, lab / 'mods')
    else:
        whole_pack(lab, new, [Path(p) for p in sys.argv[2:]])
    scripts = lab / 'kubejs/client_scripts'
    scripts.mkdir(parents=True, exist_ok=True)
    shutil.copy2(HERE / 'settings_client.js', scripts)
    (lab / 'kubejs/config').mkdir(exist_ok=True)
    (lab / 'kubejs/config/settings_test.json').write_text(json.dumps({'part': part}))
    print(part, lab.name, sorted(p.name for p in (lab / 'mods').glob('tmoa_*.jar')))


if __name__ == '__main__':
    main()
