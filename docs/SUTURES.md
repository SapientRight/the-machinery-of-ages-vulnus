# Vulnus 0.6.1

Minecraft 1.21.1 / NeoForge 21.1.268 / Java 21

The Surgical Needle keeps the suture_kit registry ID and five uses. Craft one with an iron nugget above and to the right of leather. Two strings flanking a stick in a row make five units of Standard Thread. Both threads stack to 16.

## Thread choice

Craft two vacuum-sealed Surgical Threads from two Standard Threads, two paper, one honeycomb and one Medical Alcohol in any order. The bottle is returned. Choose a thread on the health screen. Quick use prefers Standard Thread unless the offhand holds Surgical Thread or there is no Standard Thread.

At full closure, Surgical Thread dissolves automatically. Older saves keep automatic removal. Standard stitches stay until removed with Tweezers (six seconds, one durability). A remaining dressing comes back dirty. Removing only the dressing leaves the stitches. A wound with active infection must first close. Retained stitches do not cause bleeding or pain. A player can carry up to 40 simultaneous standard sutures to keep the health packet within its size limit.

Both supplies must be in the caregiver's inventory when the action starts and finishes. Each completed survival treatment consumes one thread and one use. Interrupted attempts cost nothing. The base duration is eight seconds.

Deep and gunshot wounds need stitches. Remove any lodged projectile first. An ordinary bandage alone reduces the default bleed rate by 17.5 percent. Stitches stop bleeding and add temporary pain. Painkillers reduce the effect.

## Early removal

Select a healing wound on the health screen and use Tweezers to remove either type of stitch early. This takes six seconds by default. It consumes one tool use, returns any dressing dirty, resets healing to zero and restarts bleeding. Infection is preserved. The wound needs stitching again. Quick use never selects this action. Once the wound closes, removing standard stitches is safe.

## Reopening

There is no timer. Running, jumping, mining and ordinary attacks do not trigger a roll. An exposed stitched wound heals at 60% of its usual rate. A regular bandage, sterile bandage or first aid kit protects stitches. Rags do not. Cleaning and sterile supplies are optional infection precautions.

A hit must cause actual health damage. Vulnus settles one impact per tick using the strongest component. Each eligible wound gets one roll.

| Event | Eligible wounds | Protected | Exposed |
| --- | --- | --- | --- |
| Fall from 6 or more blocks | Legs and feet | 20% | 30% |
| Explosion | Struck part only | 40% | 60% |
| Other physical hit of at least 8 damage after mitigation | Struck part only | 50% | 75% |

These are the chances for fresh stitches. Multiply by max(0, 1 - healed / 0.4). At 20% healing the chance halves. At 40% the wound is secure. A tear resets healing progress, restores bleeding and causes acute pain. Any existing dressing stays in place until removed or replaced by stitching.
