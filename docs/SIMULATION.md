# Simulator results

Made by `python build.py`. These are the rules of the mod in plain Java, not measurements in the game.

## Difficulty easy

Time from full health to death by one untreated wound, minutes:seconds

| wound | arm, leg, trunk | groin | neck | under a rag | under a bandage | with a tourniquet |
|---|---|---|---|---|---|---|
| scratch | does not kill | does not kill | does not kill | does not kill | does not kill | does not kill |
| laceration | 16:00 | 11:19 | 8:00 | does not kill | does not kill | 200:00 |
| bite | 11:12 | 7:56 | 5:36 | does not kill | does not kill | 80:24 |
| embedded_object | 12:48 | 9:04 | 6:24 | 32:00 | 42:40 | 85:09 |
| deep_wound | 6:24 | 3:12 | 1:36 | 17:27 | 24:17 | 62:24 |
| gunshot | 6:24 | 3:12 | 1:36 | 17:10 | 23:41 | 62:24 |

Three lacerations: 5:20. Four heavy wounds and one in the neck (cap): 1:36.

Zombie hits of 3 damage (vanilla normal), 50000 rounds each. A round ends when the player dies.

| armour | hits | any wound | laceration | bite | deep wound | any heavy wound | bleeding neck | wounds per player | alive |
|---|---|---|---|---|---|---|---|---|---|
| none | 1 | 59.9% | 15.2% | 0.0% | 0.0% | 0.0% | 0.25% | 0.60 | 100% |
| none | 2 | 84.1% | 28.8% | 0.0% | 0.0% | 0.0% | 0.42% | 1.18 | 100% |
| none | 5 | 99.0% | 53.2% | 4.6% | 2.3% | 7.0% | 1.16% | 2.84 | 100% |
| none | 10 | 99.6% | 59.2% | 6.7% | 3.4% | 10.1% | 1.29% | 3.34 | 0% |
| iron | 1 | 25.5% | 1.8% | 0.0% | 0.0% | 0.0% | 0.21% | 0.26 | 100% |
| iron | 2 | 44.4% | 3.6% | 0.0% | 0.0% | 0.0% | 0.39% | 0.50 | 100% |
| iron | 5 | 77.1% | 8.7% | 0.0% | 0.0% | 0.0% | 0.95% | 1.23 | 100% |
| iron | 10 | 94.8% | 14.9% | 1.1% | 0.6% | 1.7% | 1.81% | 2.37 | 100% |

Infection when a dressing is put on once and never changed: minutes until red, swollen, fever, blood poisoning, and death. Without a fourth number the fever stays.

| wound | version | rag, not cleaned | bandage, not cleaned | bandage, cleaned | rag, not cleaned, starving |
|---|---|---|---|---|---|
| laceration | 0.1.0 | no infection | no infection | no infection | 31, 51, 71, 91, **death 155** |
| laceration | now | no infection | no infection | no infection | 38, 65, 91, 118, **death 214** |
| bite | 0.1.0 | 22, 42, 62, 82, **death 146** | no infection | no infection | 22, 42, 62, 82, **death 146** |
| bite | now | 28, 55, 82, 108, **death 204** | no infection | no infection | 28, 55, 82, 108, **death 204** |
| deep_wound (stitched) | 0.1.0 | 31, 62, 92, 123, **death 187** | 40, 80, 120, 160, **death 224** | no infection | 31, 62, 92, 123, **death 187** |
| deep_wound (stitched) | now | 41, 82, 123, 164, **death 260** | no infection | no infection | 41, 82, 123, 164, **death 260** |
| gunshot (stitched) | 0.1.0 | 31, 62, 92, 123, **death 187** | 40, 80, 120, 160, **death 224** | no infection | 31, 62, 92, 123, **death 187** |
| gunshot (stitched) | now | 41, 82, 123, 164, **death 260** | 53, 107, 160, 213, **death 309** | no infection | 41, 82, 123, 164, **death 260** |
| burn | 0.1.0 | 35, 55, 75, 95, **death 159** | 52, 73, 93, 113, **death 177** | 72, 93, 113, 133, **death 197** | 35, 55, 75, 95, **death 159** |
| burn | now | 42, 69, 95 | 59, 86, 113 | 79, 106, 133 | 42, 69, 95, 122, **death 218** |

From a comfortable body on, minutes:seconds. The icon, the line in the health screen and the first light shivering or yellow light begin together.

| place | body heat from | icon | costs speed or strength | stage 2 | stage 3 | death, nothing done |
|---|---|---|---|---|---|---|
| snowy night, no clothes | own rule | 0:50 | 8:57 | 15:10 | 21:12 | 37:11 |
| snowy night, full leather | own rule | 3:25 | never | never | never | never |
| snowy night, full winter clothing | own rule | never | never | never | never | never |
| swimming in snow by night, full winter clothing | own rule | 0:20 | 3:49 | 7:01 | 10:13 | 26:12 |
| swimming in snow by night, no clothes | own rule | 0:15 | 3:33 | 6:45 | 9:57 | 25:56 |
| nether, no clothes | own rule | 1:50 | never | never |  | never |
| nether, full heat clothing | own rule | 6:40 | never | never |  | never |
| snowy night in the wind, feels like -12 degrees | Outbreak | 1:06 | 8:12 | 13:00 | 17:48 | 33:48 |
| snowy day, feels like -2 degrees | Outbreak | 2:32 | 33:33 | 62:24 | 91:12 | never |
| nether, no armour, feels like 38 degrees | Outbreak | 2:52 | 72:22 | never |  | never |
| nether, more heat, feels like 46 degrees | Outbreak | 1:13 | 11:35 | 18:47 |  | 34:47 |

Outside in a snowy plain from dusk on, with the own rule for body heat: minutes:seconds until each stage. The night has 10 minutes, then comes a day of 10 in the same place.

| clothes | body heat after the night | shivering | hypothermia | severe | condition after the night | death |
|---|---|---|---|---|---|---|
| none | -0.89 | 0:50 | never | never | 100% | never |
| none, wet from a fall into water | -0.89 | 0:40 | never | never | 100% | never |
| full leather | -0.34 | 3:25 | never | never | 100% | never |
| full leather by a fire | 0.00 | never | never | never | 100% | never |
| full winter clothing | -0.16 | never | never | never | 100% | never |
| full winter clothing, wet from a fall into water | -0.16 | 0:50 | never | never | 100% | never |

The same with a fixed body heat, for example from Outbreak:

| illness | body heat | stage 1 | stage 2 | stage 3 | death, nothing done | gone after the cause ends |
|---|---|---|---|---|---|---|
| hypothermia | -0.70 | 0:00 | 24:00 | 38:23 | 54:23 | 5:05 |
| hypothermia | -0.85 | 0:00 | 12:00 | 19:12 | 35:12 | 5:05 |
| hypothermia | -1.00 | 0:00 | 8:00 | 12:47 | 28:47 | 5:05 |
| heat | 0.70 | 0:00 | 38:23 |  | 54:23 | 4:05 |
| heat | 0.85 | 0:00 | 19:12 |  | 35:12 | 4:05 |
| heat | 1.00 | 0:00 | 12:47 |  | 28:47 | 4:05 |

## Difficulty normal

Time from full health to death by one untreated wound, minutes:seconds

| wound | arm, leg, trunk | groin | neck | under a rag | under a bandage | with a tourniquet |
|---|---|---|---|---|---|---|
| scratch | does not kill | does not kill | does not kill | does not kill | does not kill | does not kill |
| laceration | 10:00 | 7:05 | 5:00 | does not kill | does not kill | 125:00 |
| bite | 7:00 | 4:57 | 3:30 | 128:27 | 133:51 | 51:08 |
| embedded_object | 8:00 | 5:40 | 4:00 | 20:00 | 26:40 | 54:19 |
| deep_wound | 4:00 | 2:00 | 1:00 | 10:24 | 14:04 | 39:58 |
| gunshot | 4:00 | 2:00 | 1:00 | 10:20 | 13:56 | 39:58 |

Three lacerations: 3:20. Four heavy wounds and one in the neck (cap): 1:00.

Zombie hits of 3 damage (vanilla normal), 50000 rounds each. A round ends when the player dies.

| armour | hits | any wound | laceration | bite | deep wound | any heavy wound | bleeding neck | wounds per player | alive |
|---|---|---|---|---|---|---|---|---|---|
| none | 1 | 69.0% | 17.8% | 0.0% | 0.0% | 0.0% | 0.31% | 0.69 | 100% |
| none | 2 | 90.4% | 32.6% | 0.0% | 0.0% | 0.0% | 0.53% | 1.35 | 100% |
| none | 5 | 99.7% | 56.8% | 8.0% | 4.1% | 12.1% | 1.39% | 3.24 | 100% |
| none | 10 | 99.9% | 63.3% | 10.5% | 5.3% | 15.8% | 1.63% | 3.82 | 0% |
| iron | 1 | 31.0% | 2.1% | 0.0% | 0.0% | 0.0% | 0.23% | 0.31 | 100% |
| iron | 2 | 52.4% | 4.2% | 0.0% | 0.0% | 0.0% | 0.43% | 0.61 | 100% |
| iron | 5 | 84.6% | 9.6% | 0.5% | 0.2% | 0.7% | 1.10% | 1.50 | 100% |
| iron | 10 | 97.4% | 16.7% | 2.0% | 1.1% | 3.1% | 2.23% | 2.84 | 100% |

Healing in minutes of play (a full day has 20)

| wound | treated | treated, well fed, every night slept | treated, hungry | treated, freezing | not treated |
|---|---|---|---|---|---|
| scratch | 5 | 4 | 10 | 10 | 5 |
| bruise | 8 | 6 | 16 | 15 | 8 |
| laceration | 20 | 10 | 40 | 38 | bleeds to death |
| bite | 30 | 14 | 60 | 58 | bleeds to death |
| deep_wound | 50 | 20 | 100 | 96 | bleeds to death |
| gunshot | 60 | 28 | 120 | 115 | bleeds to death |
| burn | 40 | 20 | 80 | 77 | never |
| sprain | 20 | 10 | 40 | 38 | 40 |
| fracture | 100 | 40 | 200 | 192 | 400 |
| frostbite | 30 | 14 | 60 | never | never |

Infection when a dressing is put on once and never changed: minutes until red, swollen, fever, blood poisoning, and death. Without a fourth number the fever stays.

| wound | version | rag, not cleaned | bandage, not cleaned | bandage, cleaned | rag, not cleaned, starving |
|---|---|---|---|---|---|
| laceration | 0.1.0 | 22, 37, 51, 66, **death 106** | no infection | no infection | 22, 36, 49, 61, **death 101** |
| laceration | now | 27, 47, 67 | no infection | no infection | 27, 45, 61, 78, **death 138** |
| bite | 0.1.0 | 14, 27, 39, 52, **death 92** | 18, 32, 45, 57, **death 97** | no infection | 14, 27, 39, 52, **death 92** |
| bite | now | 18, 35, 52, 68, **death 128** | 23, 41, 57, 74, **death 134** | no infection | 18, 35, 52, 68, **death 128** |
| deep_wound (stitched) | 0.1.0 | 19, 38, 58, 77, **death 117** | 25, 50, 75, 100, **death 140** | no infection | 19, 38, 58, 77, **death 117** |
| deep_wound (stitched) | now | 26, 51, 77, 103, **death 163** | 33, 67, 100, 133, **death 193** | no infection | 26, 51, 77, 103, **death 163** |
| gunshot (stitched) | 0.1.0 | 19, 38, 58, 77, **death 117** | 25, 50, 75, 100, **death 140** | no infection | 19, 38, 58, 77, **death 117** |
| gunshot (stitched) | now | 26, 51, 77, 103, **death 163** | 33, 67, 100, 133, **death 193** | no infection | 26, 51, 77, 103, **death 163** |
| burn | 0.1.0 | 25, 40, 53, 65, **death 105** | 43, 58, 70, 83, **death 123** | 63, 78, 90, 103, **death 143** | 25, 40, 53, 65, **death 105** |
| burn | now | 31, 49, 65 | 48, 66, 83 | 68, 86, 103 | 31, 49, 65, 82, **death 142** |

From a comfortable body on, minutes:seconds. The icon, the line in the health screen and the first light shivering or yellow light begin together.

| place | body heat from | icon | costs speed or strength | stage 2 | stage 3 | death, nothing done |
|---|---|---|---|---|---|---|
| snowy night, no clothes | own rule | 0:50 | 7:13 | 11:21 | 15:10 | 25:09 |
| snowy night, full leather | own rule | 3:25 | never | never | never | never |
| snowy night, full winter clothing | own rule | never | never | never | never | never |
| swimming in snow by night, full winter clothing | own rule | 0:20 | 3:01 | 5:01 | 7:01 | 17:00 |
| swimming in snow by night, no clothes | own rule | 0:15 | 2:45 | 4:45 | 6:45 | 16:44 |
| nether, no clothes | own rule | 1:50 | never | never |  | never |
| nether, full heat clothing | own rule | 6:40 | never | never |  | never |
| snowy night in the wind, feels like -12 degrees | Outbreak | 1:06 | 6:56 | 10:00 | 13:00 | 23:00 |
| snowy day, feels like -2 degrees | Outbreak | 2:32 | 26:11 | 44:24 | 62:24 | 72:24 |
| nether, no armour, feels like 38 degrees | Outbreak | 2:52 | 51:23 | 96:23 |  | never |
| nether, more heat, feels like 46 degrees | Outbreak | 1:13 | 9:27 | 13:59 |  | 23:59 |

Outside in a snowy plain from dusk on, with the own rule for body heat: minutes:seconds until each stage. The night has 10 minutes, then comes a day of 10 in the same place.

| clothes | body heat after the night | shivering | hypothermia | severe | condition after the night | death |
|---|---|---|---|---|---|---|
| none | -0.89 | 0:50 | never | never | 100% | never |
| none, wet from a fall into water | -0.89 | 0:40 | 12:50 | never | 100% | never |
| full leather | -0.34 | 3:25 | never | never | 100% | never |
| full leather by a fire | 0.00 | never | never | never | 100% | never |
| full winter clothing | -0.16 | never | never | never | 100% | never |
| full winter clothing, wet from a fall into water | -0.16 | 0:50 | never | never | 100% | never |

The same with a fixed body heat, for example from Outbreak:

| illness | body heat | stage 1 | stage 2 | stage 3 | death, nothing done | gone after the cause ends |
|---|---|---|---|---|---|---|
| hypothermia | -0.70 | 0:00 | 15:00 | 24:00 | 34:00 | 5:05 |
| hypothermia | -0.85 | 0:00 | 7:29 | 12:00 | 22:00 | 5:05 |
| hypothermia | -1.00 | 0:00 | 5:00 | 7:59 | 17:59 | 5:05 |
| heat | 0.70 | 0:00 | 24:00 |  | 34:00 | 4:05 |
| heat | 0.85 | 0:00 | 12:00 |  | 22:00 | 4:05 |
| heat | 1.00 | 0:00 | 7:59 |  | 17:59 | 4:05 |

## Difficulty hard

Time from full health to death by one untreated wound, minutes:seconds

| wound | arm, leg, trunk | groin | neck | under a rag | under a bandage | with a tourniquet |
|---|---|---|---|---|---|---|
| scratch | does not kill | does not kill | does not kill | does not kill | does not kill | does not kill |
| laceration | 7:00 | 4:57 | 3:30 | 74:14 | 89:23 | 35:57 |
| bite | 4:54 | 3:28 | 2:27 | 64:47 | 70:11 | 29:57 |
| embedded_object | 5:36 | 3:58 | 2:48 | 14:00 | 18:40 | 31:41 |
| deep_wound | 2:48 | 1:24 | 0:42 | 7:09 | 9:35 | 25:12 |
| gunshot | 2:48 | 1:24 | 0:42 | 7:07 | 9:33 | 25:12 |

Three lacerations: 2:20. Four heavy wounds and one in the neck (cap): 0:42.

Zombie hits of 3 damage (vanilla normal), 50000 rounds each. A round ends when the player dies.

| armour | hits | any wound | laceration | bite | deep wound | any heavy wound | bleeding neck | wounds per player | alive |
|---|---|---|---|---|---|---|---|---|---|
| none | 1 | 76.5% | 19.8% | 0.0% | 0.0% | 0.0% | 0.34% | 0.77 | 100% |
| none | 2 | 94.4% | 35.7% | 0.0% | 0.0% | 0.0% | 0.62% | 1.50 | 100% |
| none | 5 | 99.9% | 61.3% | 8.7% | 4.4% | 13.1% | 1.49% | 3.56 | 100% |
| none | 10 | 100.0% | 67.7% | 11.1% | 5.7% | 16.9% | 1.85% | 4.19 | 0% |
| iron | 1 | 35.7% | 2.4% | 0.0% | 0.0% | 0.0% | 0.29% | 0.36 | 100% |
| iron | 2 | 58.6% | 4.7% | 0.0% | 0.0% | 0.0% | 0.49% | 0.70 | 100% |
| iron | 5 | 89.0% | 9.9% | 0.9% | 0.5% | 1.4% | 1.22% | 1.70 | 100% |
| iron | 10 | 98.8% | 18.1% | 2.7% | 1.3% | 4.0% | 2.51% | 3.22 | 100% |

Infection when a dressing is put on once and never changed: minutes until red, swollen, fever, blood poisoning, and death. Without a fourth number the fever stays.

| wound | version | rag, not cleaned | bandage, not cleaned | bandage, cleaned | rag, not cleaned, starving |
|---|---|---|---|---|---|
| laceration | 0.1.0 | 16, 28, 38, 46, **death 74** | 23, 38, 50, 61, **death 89** | no infection | 16, 28, 38, 46, **death 74** |
| laceration | now | 16, 28, 38, 46, **death 74** | 23, 38, 50, 61, **death 89** | no infection | 16, 28, 38, 46, **death 74** |
| bite | 0.1.0 | 10, 19, 28, 37, **death 65** | 13, 24, 33, 42, **death 70** | no infection | 10, 19, 28, 37, **death 65** |
| bite | now | 10, 19, 28, 37, **death 65** | 13, 24, 33, 42, **death 70** | no infection | 10, 19, 28, 37, **death 65** |
| deep_wound (stitched) | 0.1.0 | 13, 27, 40, 54, **death 82** | 18, 35, 53, 70, **death 98** | no infection | 13, 27, 40, 54, **death 82** |
| deep_wound (stitched) | now | 13, 27, 40, 54, **death 82** | 18, 35, 53, 70, **death 98** | no infection | 13, 27, 40, 54, **death 82** |
| gunshot (stitched) | 0.1.0 | 13, 27, 40, 54, **death 82** | 18, 35, 53, 70, **death 98** | no infection | 13, 27, 40, 54, **death 82** |
| gunshot (stitched) | now | 13, 27, 40, 54, **death 82** | 18, 35, 53, 70, **death 98** | no infection | 13, 27, 40, 54, **death 82** |
| burn | 0.1.0 | 19, 32, 42, 50, **death 78** | 37, 49, 59, 68, **death 96** | 57, 69, 79, 88, **death 116** | 19, 32, 42, 50, **death 78** |
| burn | now | 19, 32, 42, 50, **death 78** | 37, 49, 59, 68, **death 96** | 57, 69, 79, 88, **death 116** | 19, 32, 42, 50, **death 78** |

From a comfortable body on, minutes:seconds. The icon, the line in the health screen and the first light shivering or yellow light begin together.

| place | body heat from | icon | costs speed or strength | stage 2 | stage 3 | death, nothing done |
|---|---|---|---|---|---|---|
| snowy night, no clothes | own rule | 0:50 | 6:16 | 9:21 | 12:07 | 19:06 |
| snowy night, full leather | own rule | 3:25 | never | never | never | never |
| snowy night, full winter clothing | own rule | never | never | never | never | never |
| swimming in snow by night, full winter clothing | own rule | 0:20 | 2:35 | 4:01 | 5:25 | 12:24 |
| swimming in snow by night, no clothes | own rule | 0:15 | 2:21 | 3:45 | 5:09 | 12:08 |
| nether, no clothes | own rule | 1:50 | never | never |  | never |
| nether, full heat clothing | own rule | 6:40 | never | never |  | never |
| snowy night in the wind, feels like -12 degrees | Outbreak | 1:06 | 6:11 | 8:30 | 10:36 | 17:36 |
| snowy day, feels like -2 degrees | Outbreak | 2:32 | 22:19 | 35:22 | 48:00 | 55:00 |
| nether, no armour, feels like 38 degrees | Outbreak | 2:52 | 40:52 | 72:22 |  | 79:22 |
| nether, more heat, feels like 46 degrees | Outbreak | 1:13 | 8:16 | 11:35 |  | 18:35 |

Outside in a snowy plain from dusk on, with the own rule for body heat: minutes:seconds until each stage. The night has 10 minutes, then comes a day of 10 in the same place.

| clothes | body heat after the night | shivering | hypothermia | severe | condition after the night | death |
|---|---|---|---|---|---|---|
| none | -0.89 | 0:50 | 9:21 | never | 100% | never |
| none, wet from a fall into water | -0.89 | 0:40 | 9:00 | never | 100% | never |
| full leather | -0.34 | 3:25 | never | never | 100% | never |
| full leather by a fire | 0.00 | never | never | never | 100% | never |
| full winter clothing | -0.16 | never | never | never | 100% | never |
| full winter clothing, wet from a fall into water | -0.16 | 0:50 | never | never | 100% | never |

The same with a fixed body heat, for example from Outbreak:

| illness | body heat | stage 1 | stage 2 | stage 3 | death, nothing done | gone after the cause ends |
|---|---|---|---|---|---|---|
| hypothermia | -0.70 | 0:00 | 10:30 | 16:48 | 23:48 | 5:05 |
| hypothermia | -0.85 | 0:00 | 5:15 | 8:24 | 15:24 | 5:05 |
| hypothermia | -1.00 | 0:00 | 3:30 | 5:36 | 12:36 | 5:05 |
| heat | 0.70 | 0:00 | 16:48 |  | 23:48 | 4:05 |
| heat | 0.85 | 0:00 | 8:24 |  | 15:24 | 4:05 |
| heat | 1.00 | 0:00 | 5:36 |  | 12:36 | 4:05 |

