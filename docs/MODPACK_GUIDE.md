# Guide for modpack makers

How to fit Vulnus into a pack: settings, tags, damage profiles, recipes and the API. Nothing here needs a change to the mod.

## Settings

| File | Holds |
|---|---|
| `config/tmoa_health-client.toml` | What one player sees and hears |
| `config/tmoa_health-server.toml` | The rules, for everyone. A copy in `saves/<world>/serverconfig` counts for that world only |

Both open in the game: **Mods**, **Vulnus**, **Config**. The rules can only be opened inside a world, and on a server only the
file can be edited. A change works at once, also in an open world. Each entry has a comment with its unit and range.

The most useful rules:

| Entry | Default | Does |
|---|---|---|
| `difficulty` | `NORMAL` | `EASY`, `NORMAL` or `HARD` for the whole mod, on top of all numbers |
| `armourByPart` | on | Off: vanilla armour |
| `ownTemperature` | on | Off: only another mod sets the body heat |
| `hypothermia`, `heatIllness`, `commonCold`, `foodPoisoning`, `concussion` | on | Each illness on its own |
| `hits.woundChance` | 0.3 | How often a hit leaves a wound |
| `bleeding.*Seconds` | | How long an untreated wound takes to kill |
| `healing.*Heal` | | How long a treated wound takes to heal. A day has 1200 seconds |
| `illness.coughRange` | 12 | Blocks from which monsters hear a cough. 0: never |
| `treatment.treatmentTime` | 1 | Multiplies the time of every treatment |

To ship client settings with a pack, put the file into `config`. [SIMULATION.md](SIMULATION.md) shows what the default numbers
lead to.

## Item tags

All in `data/tmoa_health/tags/item`. Items of other mods can be added by a data pack or KubeJS.

| Tag | Meaning |
|---|---|
| `warm_clothing` | Armour that keeps warm while it is dry. Each piece counts for its share of the body |
| `heat_clothing` | Armour that helps against heat |
| `warm_food` | Warms a little and calms a cough for a minute |
| `cool_food` | Cools a little |
| `spoiled_food` | Three meals close together make ill |

## Damage profiles

A profile decides which wounds a kind of damage leaves. The files are in `data/<namespace>/tmoa_health/profile/<name>.json`. A
file with the same path replaces the one of the mod. `/reload` reads them again.

```json
{
  "priority": 20,
  "damage_types": ["examplemod:saw", "#examplemod:blades"],
  "attackers": ["examplemod:robot"],
  "aim": "hands",
  "chance": 1.5,
  "wounds": { "laceration": 70, "deep_wound": 30 }
}
```

| Key | Meaning |
|---|---|
| `priority` | The highest profile that fits is used. Default 0 |
| `damage_types`, `attackers`, `weapons` | Names or `#tags` of damage types, entities and items. Left out: fits all |
| `wounds` | How often each wound comes, as weights |
| `aim` | Where it lands: `attack` (default), `projectile` (the height of the hit), `fall`, `feet`, `hands`, `body` or `above` |
| `chance` | Multiplies the chance of a wound. Default 1 |
| `lodged` | Chance that a gunshot leaves the bullet inside. Default 0 |
| `dose` | `burn` or `frostbite`: small damage adds up before it leaves this wound |
| `ignore` | `true`: this damage never makes a wound |
| `interrupts` | Whether this damage stops a treatment. Default: only damage that can wound |

**Wounds:** scratch, bruise, laceration, bite, deep_wound, gunshot, burn, sprain, fracture, embedded_object, frostbite.
Heavy ones still follow the rules of fairness: a first small hit never leaves a deep wound.

Things that are not installed never match, so one file can name items of several mods. Damage without a profile uses
`tmoa_health:fallback`, which goes by the amount. A file with a mistake is skipped and named in the log.

## Recipes and loot

- `blood_bag`, `dirty_rag` and `dirty_bandage` have no recipe on purpose. Blood comes from a donor or from loot.
- For medical alcohol of your own, remove `tmoa_health:fermented_mash`, `medical_alcohol`, `medical_alcohol_smoking` and
  `medical_alcohol_campfire`.
- The mod adds nothing to loot tables. Item ids are the names of the items, for example `tmoa_health:sterile_bandage`.

## Commands

For operators, and useful for tests:

| Command | Does |
|---|---|
| `/tmoa_health heal <player>` | Heals everything |
| `/tmoa_health wound <player> <part> <wound>` | Adds a wound |
| `/tmoa_health ill <player> <illness> <stage>` | Sets an illness. Stage 0 ends it |

**Parts:** head, neck, chest, abdomen, groin, and left_ or right_ with arm, hand, leg, foot.
**Illnesses and worst stage:** hypothermia 3, heat 2, cold 2, food_poisoning 2, concussion 1.

## API

For other mods. Only the package `dev.tmoa.health.api` stays the same in later versions. Ask
`ModList.get().isLoaded("tmoa_health")` first, and call it on the server thread.

| Name | Does |
|---|---|
| `TraumaApi.wounds`, `lastHit`, `bloodLoss`, `pain`, `illnesses`, `illnessStage` | Read a body |
| `TraumaApi.addWound`, `healAll` | Change it |
| `TraumaApi.setBodyHeat`, `setWetness` | For a mod with its own temperature. Call at least every ten seconds |
| `TraumaApi.handlesCold`, `handlesHeat` | While true, leave the harm of cold or heat to this mod |
| `TraumaApi.coughed` | Your mod just let the player cough, so a cold waits |
| `TraumaApi.onWoundStopped` | Tells when armour stopped a wound |
| `WoundMadeEvent` | On the game bus, after every new wound: player, part, wound, source |
| `BodyHeatTreatedEvent` | On the game bus, when a heat pack or cooling cloth changed the heat |
| `StatusIcons` | On the client: adds an icon to the row of the illnesses |

`TraumaApi.VERSION` is 4. The comments in the sources name the version in which each part came.
