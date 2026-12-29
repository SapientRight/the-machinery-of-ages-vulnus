package dev.tmoa.health.rules;

/** How wounds get better or worse with time: care, food, dirt and infection. */
final class Healing {
    /** Below this food level a player starves, which slows healing and lets infections kill. Three full drumsticks. */
    static final int HUNGRY = 6;
    private static final int WELL_FED = 16;

    private Healing() {
    }

    /** Healing speed that the food gives. */
    static double food(int food, Tuning t) {
        return food >= WELL_FED ? t.fedHealing : food < HUNGRY ? t.hungryHealing : 1;
    }

    /** How well the wound is treated: 1 is all that can be done, 0 does not heal. */
    static double care(Body body, Wound wound) {
        return switch (wound.type) {
            case SCRATCH, BRUISE -> 1;
            case LACERATION, BITE -> wound.dressed() ? 1 : wound.heal >= 0.4 ? 0.5 : 0;
            case DEEP, GUNSHOT -> heavy(wound);
            case EMBEDDED -> 0;
            case BURN -> (wound.dressed() ? wound.salved ? 1 : 0.5 : wound.salved ? 0.6 : 0.25) * (wound.cooled ? 1 : 0.8);
            case SPRAIN -> wound.dressed() ? 1 : 0.5;
            case FRACTURE -> wound.splinted ? 1 : 0.25;
            case FROSTBITE -> body.heat < -0.4 ? 0 : wound.dressed() ? 1 : 0.5;
        };
    }

    /** Stitches hold without a bandage but heal more slowly. */
    private static double heavy(Wound wound) {
        if (wound.lodged) {
            return 0;
        }
        if (wound.heal < 0.4 && !wound.stitched) {
            return 0;
        }
        return wound.dressed() && !wound.exposed() ? 1 : 0.6;
    }

    /** Healing of one second, as a share of the whole wound. */
    static double of(Body body, Wound wound, int food, Tuning t) {
        double speed = care(body, wound) * food(food, t) * (1 - 0.7 * wound.infection) * IllnessEffects.healing(body.ill);
        if (body.heat < -0.25) {
            speed *= 1 - t.coldHealing * -body.heat;
        }
        if (wound.needsNewDressing()) {
            speed *= 0.7;
        }
        if (body.tiedTooLong(wound.part, t)) {
            speed = 0;
        }
        return speed / t.healSeconds(wound.type);
    }

    /** One second in which dirt gets into the dressing and the wound. */
    static void dirt(Wound wound, Surroundings now, Tuning t) {
        double water = now.inWater() ? t.waterFactor : 1;
        if (wound.dressed()) {
            wound.dressingDirt = Math.min(1, wound.dressingDirt + water / t.dressingSeconds(wound.dressing));
        }
        if (wound.cleanSeconds > 0) {
            wound.cleanSeconds -= water;
        } else if (wound.type.open() && !wound.stitched && wound.heal < 1) {
            // Closed skin lets nothing in. An infection that is still there has only the dirt it had.
            if (!wound.dressed()) {
                // A wound that has started to close lets in less.
                wound.dirt += water * (1 - wound.heal) * (wound.type.sharp ? 1 : 0.4) / t.openDirtSeconds;
            } else if (wound.needsNewDressing()) {
                wound.dirt += 0.5 / t.openDirtSeconds;
            }
            wound.dirt = Math.min(1, wound.dirt);
        }
    }

    /** One second in which the infection of a wound grows or goes back. */
    static void infection(Body body, Wound wound, int food, Tuning t) {
        if (!wound.type.open()) {
            return;
        }
        double tired = body.tiedTooLong(wound.part, t) ? 3 : 1;
        if (body.antibioticSeconds > 0) {
            wound.infection -= t.antibioticPower / t.antibioticSeconds;
        } else if (wound.dirt > t.harmlessDirt || wound.infection >= 0.5) {
            // From swelling on it feeds itself, and cleaning alone no longer helps.
            double dirt = wound.infection >= 0.5 ? Math.max(0.5, wound.dirt) : wound.dirt;
            wound.infection += dirt * tired / t.infectionSeconds;
        } else {
            wound.infection -= 0.5 / t.infectionSeconds;
        }
        // A scratch turns red at worst. Other light wounds give a fever that stays, and poison the blood only of the starving.
        double most = switch (wound.type) {
            case SCRATCH -> 0.4;
            case LACERATION, BURN, FROSTBITE -> food < HUNGRY ? 1 : t.lightInfectionMax;
            default -> 1;
        };
        wound.infection = Math.max(0, Math.min(most, wound.infection));
    }
}
