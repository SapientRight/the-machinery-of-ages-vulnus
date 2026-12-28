"""Builds the Vulnus mod without Gradle or downloads.

Usage, from the project folder: python tmoa-mods/health/build.py [--quick]
Writes tmoa-mods/health/build/tmoa_health-<version>.jar and installs nothing. The rules and the screen layout are first
compiled without Minecraft on the class path, which proves that the simulator and the preview run the code of the game.
Then come the checks of tools/check.py, the simulator (docs/SIMULATION.md), the pictures (preview) and the
measurements (docs/MEASUREMENTS.md). --quick stops after the jar.
"""
import json
import re
import shutil
import subprocess
import sys
import zipfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

HERE = Path(__file__).resolve().parent
INSTALL = Path.home() / 'curseforge/minecraft/Install'
LOADER = 'neoforge-21.1.268'
JAVA = Path('C:/Program Files/Java/jdk-21.0.12.1/bin')
SOURCE, BUILD = HERE / 'src/main', HERE / 'build'
GSON = INSTALL / 'libraries/com/google/code/gson/gson/2.10.1/gson-2.10.1.jar'
VANILLA = INSTALL / 'versions/1.21.1/1.21.1.jar'
PROFILES = SOURCE / 'resources/data/tmoa_health/tmoa_health/profile'


def classpath():
    libraries = INSTALL / 'libraries'
    base = libraries / f'net/neoforged/neoforge/21.1.268/{LOADER}'
    universal = Path(f'{base}-universal.jar')
    # The mixin helper ships inside NeoForge.
    with zipfile.ZipFile(universal) as z:
        name = next(n for n in z.namelist() if n.startswith('META-INF/jarjar/mixinextras'))
        extras = BUILD / 'mixinextras.jar'
        extras.write_bytes(z.read(name))
    jars = [Path(f'{base}-client.jar'), universal,
            libraries / 'net/minecraft/client/1.21.1-20240808.144430/client-1.21.1-20240808.144430-srg.jar', extras]
    for name in (LOADER, '1.21.1'):
        data = json.loads((INSTALL / f'versions/{name}/{name}.json').read_text(encoding='utf-8'))
        jars += [libraries / row['downloads']['artifact']['path'] for row in data['libraries']]
    return [j for j in dict.fromkeys(jars) if j.exists()]


def javac(target, jars, sources):
    target.mkdir(parents=True)
    quote = lambda p: '"' + Path(p).as_posix() + '"'
    lines = ['-proc:none', '-XDignore.symbol.file', '--release 21', '-encoding UTF-8', '-Xlint:deprecation', '-d ' + quote(target),
             '-cp "' + ';'.join(j.as_posix() for j in jars) + '"', *(quote(p) for p in sorted(sources))]
    arguments = BUILD / (target.name + '.args')
    arguments.write_text('\n'.join(lines), encoding='utf-8')
    subprocess.run([str(JAVA / 'javac.exe'), f'@{arguments}'], check=True)


def tool(name, *arguments):
    done = subprocess.run([str(JAVA / 'java.exe'), '-Djava.awt.headless=true', '-Dfile.encoding=UTF-8', '-Dstdout.encoding=UTF-8',
            '-Dstderr.encoding=UTF-8', '-cp', f'{BUILD / "plain"};{GSON}',
                           'dev.tmoa.health.tools.' + name, *map(str, arguments)], capture_output=True, text=True, encoding='utf-8')
    if done.returncode:
        raise SystemExit(name + ' failed\n' + done.stdout + done.stderr)
    return done.stdout


def client_tests(classes):
    """Runs the real client classes without a window. See tools/client."""
    jars = [classes, *classpath()]
    javac(BUILD / 'client', jars, (HERE / 'tools/client').rglob('*.java'))
    arguments = BUILD / 'client_run.args'
    path = ';'.join(p.as_posix() for p in [BUILD / 'client', *jars, SOURCE / 'resources', VANILLA])
    arguments.write_text('-Djava.awt.headless=true -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 '
                         f'-cp "{path}" dev.tmoa.health.client.ClientTests', encoding='utf-8')
    done = subprocess.run([str(JAVA / 'java.exe'), f'@{arguments}'], capture_output=True, text=True, encoding='utf-8', cwd=BUILD)
    if done.returncode:
        raise SystemExit('ClientTests failed\n' + done.stdout[-3000:] + done.stderr[-5000:])
    return '\n'.join(done.stdout.strip().splitlines()[-2:])


def main():
    if BUILD.exists():
        shutil.rmtree(BUILD)
    BUILD.mkdir()
    code, classes = SOURCE / 'java', BUILD / 'classes'
    plain = [p for d in (code / 'dev/tmoa/health/rules', code / 'dev/tmoa/health/ui', HERE / 'tools/java') for p in d.rglob('*.java')]
    with ThreadPoolExecutor() as pool:
        jobs = [pool.submit(javac, BUILD / 'plain', [GSON], plain), pool.submit(javac, classes, classpath(), code.rglob('*.java'))]
        [job.result() for job in jobs]
    resources = SOURCE / 'resources'
    tool('ItemArt', resources / 'assets/tmoa_health')
    tool('SoundArt', resources / 'assets/tmoa_health')
    version = re.search(r'^version="(.+)"', (resources / 'META-INF/neoforge.mods.toml').read_text(encoding='utf-8'), re.M)[1]
    jar = BUILD / f'tmoa_health-{version}.jar'
    with zipfile.ZipFile(jar, 'w', zipfile.ZIP_DEFLATED) as z:
        z.writestr('META-INF/MANIFEST.MF', 'Manifest-Version: 1.0\r\n\r\n')
        for root in (classes, resources):
            for p in sorted(root.rglob('*')):
                if p.is_file():
                    z.write(p, p.relative_to(root).as_posix())
    print(jar, jar.stat().st_size, 'bytes')
    if '--quick' in sys.argv:
        return
    with ThreadPoolExecutor() as pool:
        jobs = [pool.submit(subprocess.run, [sys.executable, '-B', str(HERE / 'tools/check.py'), str(jar)]),
                pool.submit(tool, 'RuleTests', PROFILES),
                pool.submit(client_tests, classes),
                pool.submit(tool, 'Simulator', PROFILES, HERE / 'docs/SIMULATION.md'),
                pool.submit(tool, 'Preview', resources / 'assets/tmoa_health', VANILLA, HERE / 'preview'),
                pool.submit(tool, 'CrossCheck', resources / 'assets/tmoa_health'),
                pool.submit(tool, 'NameWidth', VANILLA, *sorted((resources / 'assets/tmoa_health/lang').glob('*.json')))]
        checks, tests, client, _, pictures, crosses, names = [job.result() for job in jobs]
    # Alone, so that nothing else takes the processor.
    tool('Bench', PROFILES, resources / 'assets/tmoa_health', HERE / 'docs/MEASUREMENTS.md')
    print(tests.strip())
    print(client.strip())
    print(crosses.strip())
    print(names.strip())
    print(pictures.strip())
    if checks.returncode:
        raise SystemExit('The checks failed.')


if __name__ == '__main__':
    main()
