# Design of Vulnus

See [Sutures](SUTURES.md) for the revised 0.6.1 treatment rules.

Why every rule is as it is. How to build is in the [README](../README.md), how to use it in a pack in the [guide for modpack
makers](MODPACK_GUIDE.md).

## Idea

The main screen is clean: no hearts, no figure, only icons while something is wrong. The body has 13 parts, and each can
carry wounds that bleed, get dirty, become infected and heal. H opens the health screen, a plain person made of rectangles.
Vanilla health stays underneath as the overall condition, and max health is never touched.

## Rules

- **Damage to wounds.** Profiles in `data/tmoa_health/tmoa_health/profile` match damage types, attackers and weapons to
  parts and wounds. Damage without a profile uses `fallback`, which goes by amount. All damage of one tick is one hit.
- **Fairness.** Below 2 damage a hit gives a scratch or bruise at most. Heavy wounds (bite, deep wound, gunshot, fracture,
  embedded object) need a third hit and a condition that is not high, and one blocks the next for a while. One very strong
  hit skips the count of hits, not the condition. Neck hits are rare.
- **Armour.** Each piece protects only what it covers. A full suit is as strong as in vanilla.
- **Bleeding.** It takes health and counts as blood loss. Natural regeneration stops while bleeding and never rises above
  what the blood allows. Several wounds add up to a cap. Times to death are in `docs/SIMULATION.md`.
- **Treatment.** Choose, hold still, done. A hit or a step interrupts. Damage that makes no wound (cold, hunger, poison,
  bleeding) does not. A profile can say otherwise with `"interrupts"`. Order for a deep wound: remove the object, clean,
  stitch, dress. The screen names the next step.
- **Cleaning a wound.** Antiseptic (4 uses) takes all dirt, some infection, and keeps the wound clean for 20 minutes. An
  alcohol wipe is used up, quicker, takes 0.35 of the dirt and protects for 5 minutes, and only a wound that is clean then.
  One is enough for a scratch, cut, burn or frostbite, a bite or deep wound needs two. It does nothing against an infection.
  Six wipes come from a bottle of medical alcohol and three paper or rags. Antiseptic is only for wounds.
- **Medical alcohol.** The only way to something sterile. One bottle and three clean bandages give three sterile ones. The
  glass bottle comes back. Made in two steps: a bottle of water and three sugar, wheat or potatoes give a fermented mash,
  and heat distils it (furnace 20 seconds, smoker 10, campfire 60). A pack with its own way to alcohol removes the recipes
  `fermented_mash`, `medical_alcohol`, `medical_alcohol_smoking` and `medical_alcohol_campfire`.
- **Dirty dressings.** Whatever is taken off or replaced comes back dirty, and falls to the ground when the inventory is
  full. The whole stack is washed by use on water (free) or on a cauldron (one level), or each piece is boiled in a furnace,
  smoker or campfire. The tooltip says so. Neither makes a bandage sterile. There is no recipe with alcohol or antiseptic
  for dirty cloth: it would cost medicine for what water does for nothing.
- **Healed under a dressing.** The wound is gone, the dressing stays on the skin until someone takes it off in the screen,
  and comes back dirty. It is kept in `Body.healed`, apart from the wounds, so no rule sees it: no bleeding, pain,
  infection, icon or line, and the body counts as healthy and rests. A new hit there is a new wound. A part keeps four old
  dressings, then the oldest falls off. Stitches, salve and a splint are used up with the wound and do not come back.
- **Closed skin.** A wound at 100 % takes no more dirt, whatever its dressing looks like. If it is not infected then (below
  "red") it is over and can never become infected. If it is, it stays in the list until the infection is gone: a light one
  goes by itself when the wound is clean, else antiseptic, and from swollen on antibiotics.
- **Infection.** Dirt becomes infection: red, swollen, fever, blood poisoning. Antiseptic prevents it, antibiotics cure it.
  It is not the zombie virus. On easy and normal a laceration, burn or frostbite stops at a lasting fever that weakens
  badly, and poisons the blood only of a starving player. Bites, deep and gunshot wounds can still kill. Hard has no such
  mercy.
- **Effects.** Legs slow, arms weaken, the head hazes, the chest shortens sprinting, pain does a little of each. All capped.
  Melee damage lost, added up to 60 % at most: arm and hand wounds up to 40, pain up to 12, fever 8, a long fever 15 more.
  Chilled 6, hypothermia 10, severe 25, heat exhaustion 15, stroke 25, pneumonia 15, food poisoning 15. In the game each sum
  is rounded to steps of 2. The game narrows the picture of slow players; our share of that is taken back.
- **Heat.** From the API, or a light own rule (`OwnHeat`) from biome, night, wetness, clothes and fire. Cold slows healing
  and gives frostbite. Heat raises blood loss. While Outbreak is installed the own rule rests, even if Outbreak gives no
  heat, so that nobody is punished twice.
- **Clothing.** Winter clothing (protection like chainmail) and clothing against heat (like iron), four pieces each, worn as
  armour. Each piece counts for its share of the body: head 20 %, chest 35, legs 30, feet 15 (`OwnHeat.COVER`), so sets can
  be mixed. The rule asks the tags `warm_clothing` and `heat_clothing`, not the items. A dry winter set keeps warm through a
  night in the snow. Soaked it keeps a fifth of its warmth and dries more slowly, best by a fire. The heat set makes a
  desert comfortable, and in the Nether the first sign comes 3.6 times later, but it comes. No fire immunity. Outbreak reads
  the same tags and has its own numbers. The shape is one list of boxes (`ui/Outfit`) for the game, the textures, the item
  models and the preview. The pieces can be enchanted, but take no armour trims. The winter set also keeps powder snow from
  freezing.
- **Illnesses.** See below.
- **Other healing.** Potions, golden apples and food effects of other mods bring back condition and blood, but close no
  wound.
- **Peaceful.** Wounds stay and heal, but blood loss and infection take no health. Creative and spectator: the body rests.
- **A new life** starts unhurt, with or without `keepInventory`.

## Illnesses

**What the health screen names, the screen shows in the same second.** Cold and heat begin at a body heat of 0.25 (`FELT`)
with the icon, the line and a light shivering or yellow light, and end below 0.2 (`GONE`), so nothing flickers. They grow
with the heat, without a jump. This early part costs nothing: slowness, weakness, hunger and shorter sprints begin when the
cold or heat has lasted (`Illnesses.early`), and the later stages come at the same times as before 0.4.0.
`RuleTests.firstSigns` lets cold and heat come by themselves from a comfortable body, with the own rule and with the curve
of Outbreak, and compares line, icon and shivering in every second. Testing with the `ill` command alone hides such gaps.
Pain, blood loss and a tourniquet have a line but no icon on purpose: they are no illness, and the sight or the wound
already shows them.

Each comes from an extreme condition that lasted, never from chance, and goes by itself when the cause ends. Normal numbers;
easy takes 1.6 times as long to come, hard 0.7 times. The tables for a night in the snow are in `docs/SIMULATION.md`.

| illness | cause | stages | ends by |
|---|---|---|---|
| hypothermia | signs from -0.25, gets worse below -0.55 | cold: light shivering, no cost. Chilled: 4 % slower, 6 % weaker blows. Hypothermia: 10 % both, slower hands. Severe: shivering stops, 25 % both, condition falls | fire, shelter, dry clothes, warm food, heat pack. The stages go back in order |
| heat | signs from 0.25, gets worse above 0.55 | hot: light sweat and yellow light, no cost. Exhaustion: weaker blows, hunger, short sprints. Stroke: condition falls | shade, water, drinks, cooling cloth, saline |
| cold | 8 minutes wet and cold | a cold: shorter sprints, coughs, an odd sneeze. Pneumonia only after 20 minutes freezing **and** starving with it | 1.7 days warm and fed, 2.5 else. Pneumonia: one dose of antibiotics, or days of warmth and food |
| food poisoning | three spoiled meals close together, tag `spoiled_food` | upset stomach: a warning only. Poisoning: weak, hungry, wounds heal at half speed, 8 minutes | rest or good food, saline halves it |
| concussion | head hit from 5, explosion from 7, fall from 8 damage | haze and quieter sound for one or two minutes | time. A helmet takes 60 % of the blow |

- **Comfort.** No change of the field of view, and no movement of the picture above about one degree. Arms, body and held
  item tremble by at most three degrees, in bouts with pauses (`Tremble`). While shivering the own view trembles too, from
  0.25 degrees at the first sign to 0.46 when chilled and 0.7 in hypothermia, never in the severe stage, much weaker while
  aiming, not in menus. Only the drawn camera angle moves, never the player, so shots and the target of the crosshair stay
  true. Option `viewShiver`, 0 to 200 percent. It is also off while the distortion effects or the damage tilt of the game
  are at 0.
- **Cough.** Every 25 to 60 seconds, with pneumonia 20 to 45. Half as often while crouching, and warm food gives a minute of
  rest. Hostile mobs without a target within 12 blocks (6 behind a wall) walk to the place of the sound, at most 24. They do
  not learn who it was. The sound is made by `SoundArt` out of noise, no recording.
- **Heat in the head.** Exhaustion and stroke lay a slight yellow light over the picture, strongest at the top (`heatTint`),
  and the own view sways slowly by at most about one degree (`Swoon`, option `viewShiver`). Like the shivering it never
  moves the aim.
- **Dizziness.** During a concussion the game draws its nausea picture at about half strength (`dizziness`). It is no
  effect: no second icon, and milk does not end it. The game keeps one strength for nausea and for the purple portal, and no
  event lies at that place, so `GameRendererMixin` changes the two answers the drawing asks for and leaves the player alone.
- **Icon.** Bleeding (3 stages), an infected wound (4, also a scratch, because the health screen names it) and every illness
  show an icon at the top right for as long as they last, one picture per stage, and no line. With the icons an illness
  never writes a line, not even shortly before death. Bleeding from the neck and bleeding to death still do. It looks like a
  status effect and stands behind the last bad one, but it is only a picture (`IllnessIcons`, places in `EffectRow`):
  nothing can remove it. It hides like the real ones when the inventory shows them. Option `illnessIcons`; when off, the
  line is back. Another mod adds its icon to the same row with `StatusIcons`, as Outbreak does for its virus. A new sign
  needs a line in `EffectRow.Sign` and one picture of 18 by 18 pixels per stage in `textures/gui/sprites/illness`. The
  pictures are not made by the build: `tools/icon_art.ps1` drew them, and the look is approved: blocky head and shoulders
  for an illness, only a patch of skin with the wound for bleeding and infection.
- **The virus.** Both a cold and the virus of Outbreak cough. With Outbreak the line says "not the virus", and its tooltip
  tells the difference: a cold comes from wet and cold and passes, the virus comes from infected zombies and gets worse.
  When both are there, `TraumaApi.coughed` keeps the cold quiet after a cough of the virus.
- **Never doubled.** The game's own hunger from rotten flesh stops ours. Only stage changes are told, at most two lines per
  illness, none at login.
- **Only the last stages kill**, and the harm stops at once when the cause ends. Pneumonia kills only the starving.

## What a hurt player notices

Without hearts the sight has to tell. The colours fade with the time left until death by bleeding, from four minutes on, and
with lost blood and a low condition. `RuleTests` proves for every bleeding wound that the fading is clear at least 100
seconds before death and the warning comes at least 55 seconds before, or at once when less time is left. Only two short
lines appear by default: a bleeding neck, and death by bleeding near. The heartbeat starts with the second one. In the last
stretch, 35 seconds before death by bleeding, cold or heat, the picture gets clearly darker, and about 25 seconds before it
the warning is said once more, whatever was said before. The darkness comes and goes softly (`Sight.ease`).

## Touches that were not in the brief

Pressing on a wound (crouch still with an empty hand) halves the bleeding. Water cools burns. Used dressings and the
tourniquet come back. Glass can cut a bare hand. Blood can be donated. Crouch and use an empty hand on a player to see their
wounds. A totem closes all wounds. Stitching causes temporary pain that painkillers reduce. The first aid kit does two steps at once.

## Emblem

No red cross and no white cross on red anywhere, it is a protected emblem. Crosses are green, blood bags carry a drop.
`CrossCheck` searches every texture and item model and stops the build.

## Code

The packages are listed in the README. The rules behind them:

- `rules` and `ui` are plain Java without a Minecraft class. The game, the simulator, the tests and the preview all run
  them.
- `Tuning` is the only source of numbers. The server config is built from its fields, so a new number needs one line there
  and its name and tooltip in the three language files. The name of a field is its key in every existing config: never
  rename it.
- `Body` is the state and the order of one second. What bleeds is in `Bleeding`, what heals in `Healing`, what it costs in
  `Impairment`, and the same for illnesses in `IllnessCourse` and `IllnessEffects`.
- Only `api` stays stable. Its inside is `body.ApiAccess`.
- The server decides everything and sends a body only when it looks different.
- Common code never names a client class. `HealthNetwork.receiver` is set by the client, and `client.HealthClientMod` is the
  second entry of the mod, which only a client loads.

## Performance

Numbers are in `docs/MEASUREMENTS.md`.

- A healthy player costs one flag per tick, and every five seconds one look at the biome for the body heat. The latter rests
  while another mod sets the heat. A hurt player costs one pass per second. No world scans, nothing per mob.
- Damage profiles become a table when data is loaded. A hit is one look into a map.
- Shivering and sweat are one small packet to the players in sight, sent when the strength changes by a step of 15. The
  movement itself is worked out on each client. Without a sign in sight the client asks one empty map per frame.
- The screen and the figure are laid out only when something changed. They are plain rectangles without a texture and go out
  in one draw call, then items, then one batch of text. No shader. Fading is a plain see-through layer.

## Compatibility

- Events, attachments and GUI layers. Damage of other mods is never cancelled. For armour by body part only the difference
  to the usual reduction is added. Wounds follow the final damage, after absorption.
- `FoodDataMixin`, on `FoodData.tick`: natural regeneration has no event of its own, and `LivingHealEvent` does not name the
  source, so it would also stop potions. It changes one answer, stacks with other mods, and switches itself off if the place
  is gone.
- `PlayerModelMixin`, only on the client, on the end of `PlayerModel.setupAnim`: the arms are posed and drawn in one go, and
  no event lies between. It adds a small angle and nothing else, returns at once while nobody in sight shivers, and is
  optional (`require = 0`). When another mod replaces the player model, the arms keep still. Body and held item use events.
- The muffled sound lowers the volume of the listener and never the option of the player. Sounds of the game are reused.
- Fake players (Deployer) have no body and cannot treat. Things of other mods are named in data files only, and names that
  are not installed match nothing.
- The hearts and the layers `appleskin:health_restored` and `farmersdelight:comfort` on them are hidden together. The own
  heartbeat is silent next to Enhanced Visuals, which has one.
- Client and server need the same version, compared at login. Old worlds need nothing. Without the mod a world loads:
  NeoForge skips the unknown body with one log line, the items vanish, the slowing effects are never saved.

## Settings

The two files and the most useful entries are in the [guide](MODPACK_GUIDE.md#settings). NeoForge draws the screen. It lists
the entries in the order of `HealthConfig`: the switches a player looks for first, the numbers in eight groups below them.
`check.py` compares every English tooltip with the comment in the file.

- The server file is read into a new `Tuning` when it is loaded or saved, also in an open world. The client asks its options
  in every frame, so they need no such step.
- `Tuning` is built from the numbers first and changed by the difficulty after that. So the screen shows the numbers of
  NORMAL, whatever the difficulty is.
- `iconSize`, `iconsLeft` and `iconsDown` move the whole row of icons, with those of other mods. The row never leaves the
  screen, however large the numbers are.
- `coughRange` counts for a cough. A sneeze is heard two thirds as far.
- Options of 0.1 with the names `showFigure` and `messages` are no longer read.

## Known limits

- Fading and haze are coloured layers over the picture, not true desaturation or blur.
- `ClientTests` runs the real client classes without a window. OpenGL and input are only tested by playing.
- The preview is drawn by our own code with the same layout, not by the game.
- Never tried on a dedicated server or with several players.
- `blood_bag`, `dirty_rag` and `dirty_bandage` have no crafting recipe on purpose. Hospital loot belongs to another job.

## Landing distance

LandingMixin reads the last vertical step during ServerPlayer.doCheckFallDamage. Vanilla excludes that step from fallDistance. The hook clears the value on return and leaves damage unchanged.
