package dev.tmoa.health.rules;

/** How the illnesses come and go with time. A switch in the config that is off ends its illness at once. */
final class IllnessCourse {
    /** Body heat below which being wet gives a cold, and a cold lasts longer. */
    private static final double CHILLY = -0.4;

    private IllnessCourse() {
    }

    /** Returns the share of full health lost in this second. */
    static double second(Illnesses ill, Body body, Surroundings now, Tuning t) {
        double coldSeconds = t.hypothermiaSeconds / (1 + 0.5 * body.wet);
        ill.chill = t.hypothermia ? drift(ill.chill, -body.heat, t.coldFrom, coldSeconds, t) : 0;
        ill.overheat = t.heatIllness ? drift(ill.overheat, body.heat, t.heatFrom, t.heatSeconds, t) : 0;
        ill.feel(body, t);

        double lost = ill.loss(body, t) + cold(ill, body, now.food(), t);
        if (t.foodPoisoning) {
            ill.toxin = Math.max(0, ill.toxin - 1 / t.foodMemorySeconds);
            ill.stomach = Math.max(0, ill.stomach - (now.resting() || now.food() >= 14 ? 1.5 : 1));
        } else {
            ill.toxin = ill.stomach = 0;
        }
        ill.concussion = t.concussion ? Math.max(0, ill.concussion - 1) : 0;
        return lost;
    }

    /** From wet and cold to a cold, and from a neglected cold to the lungs. Returns the health that this costs. */
    private static double cold(Illnesses ill, Body body, int food, Tuning t) {
        boolean chilly = body.heat <= CHILLY, hungry = food < Healing.HUNGRY;
        if (!t.commonCold) {
            ill.soaking = ill.cold = ill.neglect = ill.lungs = 0;
        } else if (ill.lungs > 0) {
            // One dose of antibiotics is enough. Without any it takes days, warm and fed.
            double better = body.antibioticSeconds > 0 ? 1.1 / t.antibioticSeconds : chilly || hungry ? 0 : 0.5 / t.coldSeconds;
            ill.lungs = Math.max(0, ill.lungs - better);
            return hungry ? 1 / t.pneumoniaDeathSeconds : 0;
        } else if (ill.cold > 0) {
            double speed = chilly || hungry ? 0.5 : food >= 14 && body.heat > -0.25 ? 1.5 : 1;
            ill.cold = Math.max(0, ill.cold - speed / t.coldSeconds);
            ill.neglect = ill.cold <= 0 ? 0 : Math.max(0, ill.neglect + (chilly && hungry ? 1 : -1) / t.pneumoniaSeconds);
            if (ill.neglect >= 1) {
                ill.cold = ill.neglect = 0;
                ill.lungs = 1;
            }
        } else {
            ill.soaking = Math.max(0, ill.soaking + (chilly && body.wet >= 0.3 ? 1 : -0.5) / t.catchColdSeconds);
            if (ill.soaking >= 1) {
                ill.soaking = 0;
                ill.cold = 1;
            }
        }
        return 0;
    }

    /**
     * How deep the cold or the heat is after one more second. Beyond from it grows with the strength, below it goes back.
     *
     * @param seconds time for the whole way at the greatest strength
     */
    private static double drift(double depth, double strength, double from, double seconds, Tuning t) {
        if (strength >= from) {
            double share = Math.max(0.1, (strength - from) / Math.max(0.01, 1 - from));
            return Math.min(1, depth + share / seconds);
        }
        if (depth <= 0) {
            return 0;
        }
        double share = Math.max(0.1, Math.min(1, (from - strength) / Math.max(0.01, from - 0.2)));
        return Math.max(0, depth - share / t.recoverySeconds);
    }

    /** A night in bed. A pneumonia gets better, but no night ends it. */
    static void night(Illnesses ill, Body body, Tuning t) {
        ill.warm(-body.heat < t.coldFrom ? 0.5 : 0);
        ill.cool(body.heat < t.heatFrom ? 0.5 : 0);
        ill.cold = Math.max(0, ill.cold - t.sleepSeconds / t.coldSeconds);
        ill.lungs = ill.lungs > 0 ? Math.max(0.05, ill.lungs - 0.1) : 0;
        ill.stomach = Math.max(0, ill.stomach - t.sleepSeconds);
        ill.toxin = ill.concussion = 0;
    }
}
