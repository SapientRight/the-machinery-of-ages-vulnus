package dev.tmoa.health.rules;

/**
 * What the one big switch does to the numbers of {@link Tuning}. It works on top of them, so a pack that changed single
 * numbers keeps them in proportion.
 */
final class DifficultyRules {
    private DifficultyRules() {
    }

    static void apply(Tuning t, Tuning.Difficulty difficulty) {
        switch (difficulty) {
            case EASY -> easy(t);
            case NORMAL -> {
                // The numbers of the config are the normal game.
            }
            case HARD -> hard(t);
        }
    }

    private static void easy(Tuning t) {
        times(t, 1.6);
        t.infectionSeconds *= 1.6;
        t.poisoningSeconds *= 1.6;
        wounds(t, 0.7, 2, 0.75);
        healing(t, 0.7);
    }

    private static void hard(Tuning t) {
        times(t, 0.7);
        // Hard has kept the times of version 0.1.0, 2100 and 1680 seconds, when easy and normal became milder.
        t.infectionSeconds *= 2100.0 / 4000;
        t.poisoningSeconds *= 1680.0 / 3600;
        t.lightInfectionMax = 1;
        t.longFeverLoss = 0;
        wounds(t, 1.25, 0.6, 1.15);
        healing(t, 1.35);
    }

    /** Time until blood loss, cold, heat and lungs kill. */
    private static void times(Tuning t, double factor) {
        t.lacerationSeconds *= factor;
        t.biteSeconds *= factor;
        t.embeddedSeconds *= factor;
        t.heavySeconds *= factor;
        t.fastestSeconds *= factor;
        t.hypothermiaSeconds *= factor;
        t.hypothermiaDeathSeconds *= factor;
        t.heatSeconds *= factor;
        t.heatDeathSeconds *= factor;
        t.catchColdSeconds *= factor;
        t.pneumoniaSeconds *= factor;
        t.pneumoniaDeathSeconds *= factor;
    }

    /** How often a hit leaves a wound, how long a heavy one keeps others away, and below which health it can come. */
    private static void wounds(Tuning t, double chance, double cooldown, double condition) {
        t.woundChance = Math.min(1, t.woundChance * chance);
        t.heavyCooldownSeconds *= cooldown;
        t.heavyCondition = Math.min(1, t.heavyCondition * condition);
    }

    private static void healing(Tuning t, double factor) {
        t.scratchHeal *= factor;
        t.bruiseHeal *= factor;
        t.lacerationHeal *= factor;
        t.biteHeal *= factor;
        t.deepHeal *= factor;
        t.gunshotHeal *= factor;
        t.burnHeal *= factor;
        t.sprainHeal *= factor;
        t.fractureHeal *= factor;
        t.frostbiteHeal *= factor;
    }
}
