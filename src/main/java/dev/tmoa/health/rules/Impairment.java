package dev.tmoa.health.rules;

/** What a hurt or ill body can no longer do: pain, weak limbs, short breath. */
final class Impairment {
    /** No sum of wounds takes more than this, so that a player can always limp away and strike back. */
    private static final double MOST_SLOW = 0.6, MOST_WEAK = 0.6, MOST_MINING = 0.7;

    private Impairment() {
    }

    /** 0 to 1, with painkillers already counted. */
    static double pain(Body body, Tuning t) {
        double sum = body.ache;
        for (Wound wound : body.wounds) {
            double pain = wound.type.pain * (1 - 0.8 * wound.heal);
            if (wound.splinted || wound.cooled || wound.type == WoundType.SPRAIN && wound.dressed()) {
                pain *= 0.55;
            }
            sum += pain + 0.25 * Math.max(0, wound.infection - 0.2);
        }
        for (double seconds : body.tourniquet) {
            if (seconds >= 0) {
                sum += seconds > t.tourniquetSeconds ? 0.35 : 0.08;
            }
        }
        return Math.min(1, sum) * (body.painkillerSeconds > 0 ? t.painkillerLeft : 1);
    }

    /** How much of its use a part has lost, 0 to 1. The worst wound counts fully, the others only by a third. */
    static double of(Body body, Part part, Tuning t) {
        double most = 0, sum = 0;
        for (Wound wound : body.wounds) {
            if (wound.part == part) {
                double loss = wound.type.impair * (1 - wound.heal);
                if (wound.splinted || wound.type == WoundType.SPRAIN && wound.dressed()) {
                    loss *= 0.45;
                }
                most = Math.max(most, loss);
                sum += loss;
            }
        }
        if (body.hasTourniquet(part)) {
            sum += body.tiedTooLong(part, t) ? 0.6 : 0.2;
            most = Math.max(most, 0.2);
        }
        return Math.min(1, most + 0.3 * (sum - most));
    }

    static Body.Effects effects(Body body, Tuning t) {
        if (body.wounds.isEmpty() && !body.anyTourniquet() && body.ache <= 0 && body.breath >= 0.05 && body.ill.none()) {
            return Body.Effects.NONE;
        }
        double legs = legs(body, t), arms = arms(body, t);
        double pain = pain(body, t) * t.painLoss, infection = body.worstInfection();
        double fever = infection >= 0.75 ? 0.08 : 0;
        double worn = infection >= 0.9 ? t.longFeverLoss : 0;
        double breathless = body.breath < 0.05 ? t.breathlessSlow : 0;
        Illnesses ill = body.ill;
        return new Body.Effects(
                Math.min(MOST_SLOW, legs * t.legSlow + pain + breathless + worn + IllnessEffects.slow(ill)),
                Math.min(MOST_WEAK, arms * t.armWeak + pain + fever + worn + IllnessEffects.weak(ill)),
                Math.min(MOST_MINING, arms * t.armMining + pain + fever + worn + IllnessEffects.mining(ill)),
                Math.min(1, of(body, Part.HEAD, t) + (fever > 0 ? 0.3 : 0) + IllnessEffects.haze(ill)));
    }

    /** One bad leg is enough to limp. A second one adds less. */
    private static double legs(Body body, Tuning t) {
        double left = Math.max(of(body, Part.LEFT_LEG, t), 0.7 * of(body, Part.LEFT_FOOT, t));
        double right = Math.max(of(body, Part.RIGHT_LEG, t), 0.7 * of(body, Part.RIGHT_FOOT, t));
        return Math.min(1, Math.max(left, right) + 0.4 * Math.min(left, right));
    }

    /** The right hand holds the tool, so the left arm counts for less. */
    private static double arms(Body body, Tuning t) {
        double right = Math.max(of(body, Part.RIGHT_ARM, t), of(body, Part.RIGHT_HAND, t));
        double left = Math.max(of(body, Part.LEFT_ARM, t), of(body, Part.LEFT_HAND, t));
        return Math.min(1, Math.max(right, 0.6 * left) + 0.3 * Math.min(right, left));
    }

    /** Seconds of sprinting a rested player has, or 0 when nothing limits it. The tighter of chest and illness counts. */
    static double sprintSeconds(Body body, Tuning t) {
        double chest = of(body, Part.CHEST, t), sick = IllnessEffects.sprintSeconds(body.ill);
        double hurt = chest < 0.1 ? 0 : t.chestSprintLightSeconds + (t.chestSprintSeconds - t.chestSprintLightSeconds) * chest;
        return hurt <= 0 ? sick : sick <= 0 ? hurt : Math.min(hurt, sick);
    }
}
