# The Machinery of Ages: Vulnus

![The health screen](release/gallery/01_health_screen.png)

**Know where it hurts.**

Vulnus replaces the row of hearts with a body. A hit lands on one of thirteen body parts and leaves a wound that bleeds, gets dirty, becomes infected or heals. You treat it with the right item and a moment of peace. There are no minigames.

It is inspired by **Project Zomboid** and was made for the modpack The Machinery of Ages. It needs no other mods.

> Version 0.4.1, beta. Tested in single player, not on a dedicated server.

![The items](release/gallery/03_items.png)

## Your body

- **Press H** to see your body, your condition and what to do next. You can choose another key in the controls.
- **A clean screen.** No hearts and no figure in a corner. Small icons appear only while something is wrong, and colours fade when you are close to death.
- **Wounds** range from scratches, bruises and cuts to burns, frostbite, bites, deep wounds, gunshots, fractures and objects stuck in the skin.
- **Fair hits.** One or two small hits never leave a heavy wound. Armor protects the part it covers.
- **Blood loss kills.** How fast depends on the wound. The neck is the worst place.
- **Wounds matter.** A hurt leg slows you, a hurt arm weakens your blows.

## Treatment

- Pick a treatment, hold still, done. A hit or a step interrupts it.
- A deep wound needs the full order: remove the object, clean, stitch, dress.
- A dressing stays on until you take it off. Dirty ones can be washed in water or boiled.
- Dirty wounds become infected. Antiseptic prevents it, antibiotics cure it.
- Sterile bandages and alcohol wipes are made with medical alcohol.
- Use an item on another player to treat them.

## Cold, heat and illness

Staying cold, hot or wet for long makes you ill: hypothermia, heat stroke, a cold that can become pneumonia. Spoiled food and hard blows to the head have their own price. Illness comes from what you did, never from chance.

Winter clothing keeps you warm as long as it is dry. Heat clothing makes a desert comfortable and wins you time in the Nether.

## Requirements

Minecraft 1.21.1 with NeoForge 21.1.268 or newer, on the client and on the server. Nothing else is required.

## Works well with

- **The Machinery of Ages: Outbreak:** bites and cuts from the infected can carry its virus, and both mods share one body temperature.
- Do not install another mod that replaces the health system next to it.

## Settings

Everything can be changed in the game: open the list of mods, choose Vulnus and press Config. A change works at once.

- `difficulty` (easy, normal, hard) changes the whole mod with one switch. Every number can also be changed on its own.
- Each illness can be switched off.
- The hearts can come back. Trembling, tint, haze, sounds and icons can be turned down or off, and the icons can be moved.

English, Turkish and Russian are included.

## For modpack makers

- Item tags `tmoa_health:warm_clothing`, `heat_clothing`, `warm_food`, `cool_food` and `spoiled_food`.
- Files in `data/<namespace>/tmoa_health/profile` decide which damage leaves which wounds.
- To give medical alcohol a recipe of your own, remove `tmoa_health:fermented_mash`, `medical_alcohol`, `medical_alcohol_smoking` and `medical_alcohol_campfire`.

## Commands (operators only)

| Command | What it does |
|---|---|
| `/tmoa_health heal <player>` | Heals everything |
| `/tmoa_health wound <player> <part> <wound>` | Adds a wound |
| `/tmoa_health ill <player> <illness> <stage>` | Sets an illness |

## Good to know

This is a beta. It was tested in single player. It has not been tested on a dedicated server or with several players yet.

## AI assistance

This mod was made with the help of AI. The code, models and texts were created with AI assistants (mainly Claude by Anthropic), directed and reviewed by the author.

## Install

1. Install NeoForge for Minecraft 1.21.1.
2. Put the jar into the folder `mods`.
3. On a server, install the mod on both sides.

The changes of every version are in [release/CHANGELOG.md](release/CHANGELOG.md).

## For developers

The project has no Gradle files. The build scripts use Python 3, JDK 21 and a NeoForge installed by the CurseForge app, and download nothing. They expect this repository in a folder `tmoa-mods/health`, and the commands below are run from the folder above `tmoa-mods`. The paths to Java and to the game are at the top of the scripts. Tests that start the game need further folders of my own workspace.

### Documents

| File | For |
|---|---|
| [docs/MODPACK_GUIDE.md](docs/MODPACK_GUIDE.md) | Modpack makers and authors of other mods: settings, tags, damage profiles, recipes, API |
| [docs/DESIGN.md](docs/DESIGN.md) | Why every rule is as it is. Read it before you change one |
| [docs/SIMULATION.md](docs/SIMULATION.md) | How long wounds and illnesses take. Written by the build |
| [docs/MEASUREMENTS.md](docs/MEASUREMENTS.md) | What it costs. Written by the build |

### Build

From the project folder, the one that holds `tmoa-mods`:

    python tmoa-mods/health/build.py
    python tmoa-mods/health/build.py --quick

It writes `build/tmoa_health-<version>.jar` and installs nothing. There is no Gradle and nothing is downloaded: it needs
Python 3, a JDK 21 and an installed NeoForge 21.1.268 of the CurseForge app. The paths are at the top of `build.py`.

The full build takes about half a minute and also runs every check. `--quick` stops after the jar. The version is in
`src/main/resources/META-INF/neoforge.mods.toml`.

### Folders

| Path | Content |
|---|---|
| `src/main/java/dev/tmoa/health` | The code, see below |
| `src/main/resources` | Texts, models, textures, sounds, recipes, tags and damage profiles |
| `tools` | Checks, tests, simulator, preview, and the programs that draw the item models and make the sounds |
| `preview` | Pictures of the screen and the items, drawn by the build |
| `docs` | The documents above |
| `release` | Texts and pictures for the project page |
| `build` | Everything the build makes. It can be deleted |

### Code

| Package | Content |
|---|---|
| `health` | Start of the mod, settings, network messages |
| `api` | What other mods may use. The only package that must never break |
| `rules` | Every rule in plain Java, without a Minecraft class. `Tuning` holds all numbers |
| `ui` | Layout of the health screen, places of the icons, strength of the sight effects. Also without Minecraft |
| `body` | The body of a player: data, saving, one step per second, effects on the player, body heat |
| `damage` | Turns damage into wounds, with the damage profiles |
| `illness` | What brings illnesses in the world, and the signs that others see |
| `treatment` | Starts, times and ends a treatment |
| `item`, `command` | Items with the creative tab, and `/tmoa_health` |
| `client` | Key, screens, icons, messages, sight, sounds and trembling. Loaded only by a client |
| `mixin` | Three small changes to the game that no event allows |

`rules` and `ui` know no Minecraft class, so the simulator, the tests and the preview run exactly the code of the game. The
build proves this by compiling them alone.

### Checks

| Program in `tools` | Proves |
|---|---|
| `RuleTests` | The promises of the design, with millions of random hits |
| `ClientTests`, `SaveTests` | The real client and save classes, without a window |
| `CrossCheck` | No red cross in any texture or model. It is a protected emblem |
| `NameWidth` | No name of a setting is cut off on the screen, measured with the font of the game |
| `check.py` | Texts in three languages, settings, models, recipes against the installed mods, the side of every class, the API, line length and class comments |
| `Bench` | Time and memory, written to `docs/MEASUREMENTS.md` |

None of them starts the game. OpenGL, input and the look inside the game must be tried by hand.

## More

Part of the modpack The Machinery of Ages. The other two mods: [Cities](https://github.com/SapientRight/the-machinery-of-ages-cities), [Outbreak](https://github.com/SapientRight/the-machinery-of-ages-outbreak).

## License

All rights reserved, see [LICENSE](LICENSE). Found a bug? Open an issue with your version, the other mods and the log.
