# Vulnus 0.6.1 — Stitches and recovery

Minecraft 1.21.1 · NeoForge · Changes since 0.4.1

**Wait for the wound to close before removing stitches.** Pulling either type of thread early resets that wound to 0% healing, restarts bleeding and leaves you needing a new stitch. Even a wound at 99% can reopen this way.

## Treating deep wounds

Use a Surgical Needle and one thread to close a deep wound or gunshot wound. Remove any lodged object first. A bandage alone slows bleeding. Stitching causes temporary pain. Cover the stitches to protect them from impacts.

## Choose your thread

- **Standard Thread** is the familiar blue spool. Once the wound closes, use Tweezers to remove the stitches safely. Two pieces of string with a stick between them still make five units.
- **Surgical Thread** comes in a vacuum-sealed pouch and dissolves on its own when the wound closes. Combine two Standard Threads, two sheets of paper, one honeycomb and one Medical Alcohol in any order to make two pouches. You get the glass bottle back.

Both types stack to 16. Each successful stitch costs one thread and one use of the Surgical Needle. Choose the thread on the health screen. Quick use prefers Standard Thread unless you hold Surgical Thread in your offhand or have no Standard Thread left.

## Removing stitches

Select the wound on the health screen and use Tweezers. Removal takes six seconds by default and costs one use. Any dressing comes off with the stitches and returns dirty. If you only want to change a bandage, select **Take dressing off** instead.

Quick use with Tweezers skips stitches on healing wounds. Hover over the removal action to see the warning. Removing stitches does not clear an infection.

## What can tear stitches?

Stitches no longer open on a timer. Running and jumping are safe. Only impacts that deal damage can tear fresh stitches.

| Impact | Area at risk | Bandaged | Exposed |
| --- | --- | ---: | ---: |
| Fall of at least 6 blocks | Legs and feet | 20% | 30% |
| Explosion | Hit body part | 40% | 60% |
| Physical hit dealing at least 8 damage after protection | Hit body part | 50% | 75% |

These chances apply to fresh stitches. They halve at 20% healing and reach zero at 40%. A bandage, sterile bandage or first aid kit protects stitches. A rag leaves them exposed. A tear resets healing and brings back bleeding and pain.

**Existing saves** keep the original spool. Stitches placed before 0.6.0 still disappear automatically when the wound closes.

# 0.4.1

- A settings screen in the list of mods, in English, Turkish and Russian, with a name and an explanation for every entry
- New settings: size and place of the icons, volume of the illness sounds, and how far monsters hear a cough
- The rules are the same as in 0.4.0, and worlds and settings of 0.4.0 keep working

# 0.4.0

First public version, for Minecraft 1.21.1 and NeoForge.

- Thirteen body parts with wounds that bleed, get dirty, become infected and heal
- A health screen on H, and a clean main screen without hearts
- Treatment without minigames, for yourself and for others
- Hypothermia, heat stroke, colds, pneumonia, food poisoning and concussion
- 30 items with 3D models, among them winter and heat clothing
- Medical alcohol for sterile bandages and wipes
- English, Turkish and Russian
- Not yet tested on a dedicated server