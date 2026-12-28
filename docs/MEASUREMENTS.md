# Measurements

Made by `python build.py` on the build computer, in plain Java and without the game. The cost of the game around it (events,
sounds, sending) is not in here.

| what | cost |
|---|---|
| server pass of one second, 1 hurt player with 4 wounds | 0.27 µs (0.0005 % of the 50 ms of one tick) |
| server pass of one second, 20 hurt players with 4 wounds | 5.3 µs (0.0107 % of the 50 ms of one tick) |
| server pass of one second, 100 hurt players with 4 wounds | 26.8 µs (0.0536 % of the 50 ms of one tick) |
| finding the profile of a zombie hit | 0.02 µs |
| whole wound decision of one zombie hit | 0.15 µs |
| the same for 60 zombies that all hit in one tick | 9.3 µs |
| packet, healthy / 1 wound / 4 wounds / 13 wounds | 20 / 29 / 56 / 138 bytes |
| packets to a player with 4 wounds in 5 minutes | 34 |
| packets to a healthy player | 1 at login, then only when the body heat changes by a tenth |
| main screen by default, healthy or hurt | nothing is drawn, apart from the fading |
| corner figure, when a player switches it on | 15 rectangles in 1 draw call; layout 0.22 µs, only when something changed |
| health screen, hurt | 149 rectangles in 1 draw call, 4 items, 23 texts; layout 6.6 µs, only when something changed |

Boxes per item model (a flat vanilla item has up to a few dozen thin ones):

| model | boxes |
|---|---|
| alcohol_wipe | 11 |
| antibiotics | 15 |
| antiseptic | 17 |
| bandage | 13 |
| blood_bag | 19 |
| burn_salve | 10 |
| cooling_cloth | 12 |
| dirty_bandage | 12 |
| dirty_rag | 10 |
| empty_blood_bag | 19 |
| fermented_mash | 16 |
| first_aid_kit | 16 |
| heat_boots | 10 |
| heat_hood | 9 |
| heat_jacket | 16 |
| heat_pack | 14 |
| heat_trousers | 8 |
| medical_alcohol | 18 |
| painkillers | 18 |
| rag | 14 |
| saline | 14 |
| splint | 12 |
| sterile_bandage | 10 |
| suture_kit | 15 |
| tourniquet | 16 |
| tweezers | 15 |
| winter_boots | 10 |
| winter_coat | 17 |
| winter_hat | 11 |
| winter_trousers | 8 |
