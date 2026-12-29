package dev.tmoa.health.rules;

/** How fast a body loses blood. All rates are shares of all blood per second, so 1 / rate is the time until death. */
public final class Bleeding {
    /** A light wound stops bleeding by itself once it has healed this far. */
    private static final double CLOSED = 0.4;

    private Bleeding() {
    }

    static double of(Body body, Wound wound, Tuning t) {
        if (wound.type.bleeding == WoundType.Bleeding.NONE || wound.stitched) {
            return 0;
        }
        boolean heavy = wound.type.bleeding == WoundType.Bleeding.HEAVY;
        double rate = 1 / t.bleedSeconds(wound.type);
        double place = wound.part == Part.NECK ? t.neckFactor : wound.part == Part.GROIN ? t.groinFactor : 1;
        // A scratch of the neck must not be as urgent as a cut throat, hence the root.
        rate *= heavy ? place : Math.sqrt(place);
        rate *= Math.max(0, 1 - wound.heal / CLOSED);
        if (wound.dressed()) {
            // Light bleeding stops under any dressing, unless something still sits in the wound.
            // A dressing alone can slow a deep bleed by at most a quarter.
            rate *= heavy ? 0.75 + 0.25 * t.leak(wound.dressing) : wound.lodged ? t.leak(wound.dressing) : 0;
        }
        if (body.hasTourniquet(wound.part)) {
            rate *= t.tourniquetLeak;
        }
        return rate * (1 + t.heatBleeding * Math.max(0, body.heat));
    }

    /** @param pressing the player presses on the worst wound */
    static double all(Body body, Tuning t, boolean pressing) {
        double sum = 0, worst = 0;
        for (Wound wound : body.wounds) {
            double rate = of(body, wound, t);
            sum += rate;
            worst = Math.max(worst, rate);
        }
        if (pressing) {
            sum -= worst * (1 - t.pressureLeak);
        }
        return Math.min(sum, 1 / t.fastestSeconds);
    }

    /** 0 none, 1 slow, 2 steady, 3 heavy, 4 deadly. The steps are fifteen, five and about two minutes until death. */
    public static int level(double rate) {
        return rate <= 0 ? 0 : rate < 1.0 / 900 ? 1 : rate < 1.0 / 300 ? 2 : rate < 1.0 / 130 ? 3 : 4;
    }
}
