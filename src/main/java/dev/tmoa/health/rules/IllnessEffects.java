package dev.tmoa.health.rules;

/**
 * What the illnesses take from a player. The numbers of all illnesses add up; {@link Impairment} adds the wounds and sets
 * the limit. The first sign of cold or heat costs nothing, see {@link Illnesses#early}.
 */
final class IllnessEffects {
    private IllnessEffects() {
    }

    /** The stage of the cold or the heat that already costs something. */
    private static int felt(Illnesses ill, Illnesses.Kind kind) {
        return ill.early(kind) ? 0 : ill.stage(kind);
    }

    private static double cold(Illnesses ill, double first, double second, double third) {
        return switch (felt(ill, Illnesses.Kind.HYPOTHERMIA)) {
            case 1 -> first;
            case 2 -> second;
            case 3 -> third;
            default -> 0;
        };
    }

    private static double heat(Illnesses ill, double first, double second) {
        int stage = felt(ill, Illnesses.Kind.HEAT);
        return stage == 2 ? second : stage == 1 ? first : 0;
    }

    /** Movement speed lost. */
    static double slow(Illnesses ill) {
        return cold(ill, 0.04, 0.1, 0.25) + heat(ill, 0, 0.15) + (ill.lungs > 0 ? 0.08 : 0) + (ill.stomach > 0 ? 0.05 : 0);
    }

    /** Melee damage lost. */
    static double weak(Illnesses ill) {
        return cold(ill, 0.06, 0.1, 0.25) + heat(ill, 0.15, 0.25) + (ill.lungs > 0 ? 0.15 : 0) + (ill.stomach > 0 ? 0.15 : 0);
    }

    /** Mining speed lost. */
    static double mining(Illnesses ill) {
        return cold(ill, 0, 0.2, 0.35) + heat(ill, 0, 0.2) + (ill.lungs > 0 ? 0.1 : 0) + (ill.stomach > 0 ? 0.1 : 0);
    }

    static double haze(Illnesses ill) {
        return (ill.concussion > 0 ? 0.3 : 0) + (ill.lungs > 0 ? 0.15 : 0);
    }

    /** Healing speed of wounds that is left. */
    static double healing(Illnesses ill) {
        return ill.stomach > 0 ? 0.5 : 1;
    }

    /** Seconds of sprinting that are left, or 0 without a limit. The worst illness decides, they do not add up. */
    static double sprintSeconds(Illnesses ill) {
        double least = Double.POSITIVE_INFINITY;
        least = ill.chillStage == 3 ? 8 : ill.chillStage == 2 ? 25 : least;
        least = Math.min(least, heat(ill, 30, 10) > 0 ? heat(ill, 30, 10) : least);
        least = Math.min(least, ill.lungs > 0 ? 12 : ill.cold > 0 ? 45 : least);
        least = Math.min(least, ill.stomach > 0 ? 35 : least);
        return Double.isInfinite(least) ? 0 : least;
    }
}
