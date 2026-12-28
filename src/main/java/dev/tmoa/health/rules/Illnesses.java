package dev.tmoa.health.rules;

/**
 * The five illnesses of one body. Each comes from a condition that lasted, never from chance, and goes when its cause is
 * gone.
 * <p>
 * This class holds the state, the stages and the signs. {@link IllnessCourse} lets the time pass, and
 * {@link IllnessEffects} says what each stage costs.
 */
public final class Illnesses {
    /** Every illness with its name in data, texts and pictures. Another one needs its line here and in the texts. */
    public enum Kind {
        /** Chilled, hypothermia, severe hypothermia. */
        HYPOTHERMIA("hypothermia", 3),
        /** Heat exhaustion, heat stroke. */
        HEAT("heat", 2),
        /** A cold, pneumonia. */
        COLD("cold", 2),
        /** An upset stomach, food poisoning. */
        FOOD("food_poisoning", 2),
        CONCUSSION("concussion", 1);

        public static final Kind[] ALL = values();
        public final String id;
        /** The worst stage. */
        public final int worst;

        Kind(String id, int worst) {
            this.id = id;
            this.worst = worst;
        }

        /** Null for an unknown name. */
        public static Kind byId(String id) {
            for (Kind kind : ALL) {
                if (kind.id.equals(id)) {
                    return kind;
                }
            }
            return null;
        }
    }

    /** Depth of the cold and of the heat at which each stage begins. */
    private static final double[] CHILL = {0.2, 0.5, 0.8}, OVERHEAT = {0.35, 0.8};
    /** A stage ends a little below the point where it began, so that it does not flicker. */
    private static final double HOLD = 0.06;
    /** Body heat at which the first signs of cold or heat begin, and where they end. The health screen names it from here on. */
    public static final double FELT = 0.25, GONE = 0.2;
    /** Where the first signs are as strong as body heat alone can make them. */
    private static final double KEEN = 0.55;

    /** How deep the cold and the heat have gone in, 0 to 1. */
    public double chill, overheat;
    public int chillStage, heatStage;
    /** How close a cold is, what is left of it, and how close it is to the lungs. All 0 to 1. */
    public double soaking, cold, neglect;
    /** What is left of a pneumonia, 0 to 1. */
    public double lungs;
    /** Spoiled food eaten lately, 1 makes ill. */
    public double toxin;
    /** Seconds left of a food poisoning and of a concussion. */
    public double stomach, concussion;

    /** Nothing here needs another second. */
    public boolean none() {
        return chillStage == 0 && heatStage == 0 && chill <= 0 && overheat <= 0 && soaking <= 0 && cold <= 0
                && lungs <= 0 && toxin <= 0 && stomach <= 0 && concussion <= 0;
    }

    public void clear() {
        chill = overheat = soaking = cold = neglect = lungs = toxin = stomach = concussion = 0;
        chillStage = heatStage = 0;
    }

    // Stages

    /** 0 when there is no such illness. */
    public int stage(Kind kind) {
        return switch (kind) {
            case HYPOTHERMIA -> chillStage;
            case HEAT -> heatStage;
            case COLD -> lungs > 0 ? 2 : cold > 0 ? 1 : 0;
            case FOOD -> stomach > 0 ? 2 : toxin >= 0.6 ? 1 : 0;
            case CONCUSSION -> concussion > 0 ? 1 : 0;
        };
    }

    /** For the network, the operator command and tests. */
    public void set(Kind kind, int stage, Tuning t) {
        switch (kind) {
            case HYPOTHERMIA -> {
                chillStage = Math.max(0, Math.min(3, stage));
                chill = chillStage == 0 ? 0 : CHILL[chillStage - 1] + 0.1;
            }
            case HEAT -> {
                heatStage = Math.max(0, Math.min(2, stage));
                overheat = heatStage == 0 ? 0 : OVERHEAT[heatStage - 1] + 0.1;
            }
            case COLD -> {
                cold = stage == 1 ? 1 : 0;
                lungs = stage >= 2 ? 1 : 0;
                neglect = 0;
            }
            case FOOD -> {
                toxin = stage == 1 ? 0.8 : 0;
                stomach = stage >= 2 ? t.foodPoisoningSeconds : 0;
            }
            case CONCUSSION -> concussion = stage > 0 ? t.concussionSeconds : 0;
        }
    }

    /**
     * The first stage shows as soon as the body feels cold or hot, but it costs nothing until the cold or the heat has gone
     * in. True in between.
     */
    public boolean early(Kind kind) {
        return switch (kind) {
            case HYPOTHERMIA -> chillStage == 1 && chill < CHILL[0];
            case HEAT -> heatStage == 1 && overheat < OVERHEAT[0];
            default -> false;
        };
    }

    /** Fits the stages to the body heat of this moment, without letting time pass. */
    public void feel(Body body, Tuning t) {
        chillStage = t.hypothermia ? feel(stage(chill, chillStage, CHILL), chillStage, -body.heat) : 0;
        heatStage = t.heatIllness ? feel(stage(overheat, heatStage, OVERHEAT), heatStage, body.heat) : 0;
    }

    private static int feel(int deep, int before, double strength) {
        return deep > 0 ? deep : strength >= (before > 0 ? GONE : FELT) ? 1 : 0;
    }

    private static int stage(double depth, int before, double[] steps) {
        int stage = 0;
        while (stage < steps.length && depth >= steps[stage] - (before > stage ? HOLD : 0) && depth > 0) {
            stage++;
        }
        return stage;
    }

    // Signs that others see

    /** Strength of the shivering, 0 to 1. Begins lightly with the first sign and grows with the cold. Stops in the worst stage. */
    public double shiver(double heat) {
        if (chillStage < 1 || chillStage > 2) {
            return 0;
        }
        return Math.max(0.35 + 0.3 * keen(-heat), Math.min(1, chill / CHILL[1]));
    }

    /**
     * The shivering in whole steps from 0 to most, as others are told of it.
     *
     * @param before the step until now: a strength that hardly changed is not sent again
     */
    public int shiver(double heat, int before, int most) {
        double wanted = most * shiver(heat);
        return wanted > 0 && before > 0 && Math.abs(wanted - before) < 0.8 ? before : (int) Math.round(wanted);
    }

    /** How far the heat has gone to the head, 0 to 1: for the warm light and the sway. */
    public double swelter(double heat) {
        if (heatStage < 1) {
            return 0;
        }
        double deep = overheat < OVERHEAT[0] ? 0.6 * overheat / OVERHEAT[0]
                : 0.6 + 0.4 * Math.min(1, (overheat - OVERHEAT[0]) / (OVERHEAT[1] - OVERHEAT[0]));
        return Math.max(0.25 + 0.35 * keen(heat), deep);
    }

    private static double keen(double strength) {
        return Math.max(0, Math.min(1, (strength - FELT) / (KEEN - FELT)));
    }

    // What it does

    /** Share of full health lost per second to the cold or the heat. */
    public double loss(Body body, Tuning t) {
        double loss = 0;
        // The danger is over as soon as the body warms up or cools down again.
        if (chillStage >= 3 && -body.heat >= t.coldFrom) {
            loss += 1 / t.hypothermiaDeathSeconds;
        }
        if (heatStage >= 2 && body.heat >= t.heatFrom) {
            loss += 1 / t.heatDeathSeconds;
        }
        return loss;
    }

    /** The illness that takes health now, or null. Pneumonia only does so while the player starves. */
    public Kind deadly(Body body, int food, Tuning t) {
        if (loss(body, t) > 0) {
            return body.heat < 0 ? Kind.HYPOTHERMIA : Kind.HEAT;
        }
        return lungs > 0 && food < Healing.HUNGRY ? Kind.COLD : null;
    }

    boolean mayRegenerate() {
        return chillStage < 3 && heatStage < 2;
    }

    /** Cold hands need longer for treatments and for drawing a bow. */
    public boolean clumsy() {
        return chillStage >= 2;
    }

    /** Food used up faster, as exhaustion per second. */
    public double hunger() {
        return (early(Kind.HEAT) ? 0 : 0.02 * heatStage) + (stomach > 0 ? 0.025 : 0);
    }

    // What brings it, and what helps

    /** One meal of spoiled food. Three within a few minutes make ill. */
    public void eat(Tuning t) {
        if (!t.foodPoisoning) {
            return;
        }
        toxin += 0.4;
        if (toxin >= 1) {
            toxin = 0;
            stomach = Math.max(stomach, t.foodPoisoningSeconds);
        }
    }

    /**
     * How far a blow goes beyond what a head can take, or below 0.
     *
     * @param damage in half hearts, after armour
     */
    public static double blow(boolean fall, boolean explosion, boolean head, double damage, boolean helmet) {
        double limit = fall ? 8 : explosion ? 7 : head ? 5 : Double.POSITIVE_INFINITY;
        return damage * (helmet ? 0.4 : 1) - limit;
    }

    /** @param blow the answer of {@link #blow} */
    public void knock(double blow, Tuning t) {
        if (t.concussion && blow >= 0) {
            concussion = Math.max(concussion, t.concussionSeconds * Math.min(1.6, 0.8 + 0.1 * blow));
        }
    }

    /** Something warm: a pack, a soup. */
    public void warm(double amount) {
        chill = Math.max(0, chill - amount);
        // The first sign stays until the next look at the body heat, or it would blink.
        chillStage = Math.max(Math.min(1, chillStage), stage(chill, chillStage, CHILL));
    }

    /** Something cool: a wet cloth, a drip, a melon. */
    public void cool(double amount) {
        overheat = Math.max(0, overheat - amount);
        heatStage = Math.max(Math.min(1, heatStage), stage(overheat, heatStage, OVERHEAT));
    }

    // Time

    /** Returns the share of full health lost in this second. */
    double tick(Body body, Surroundings now, Tuning t) {
        return IllnessCourse.second(this, body, now, t);
    }

    /** A night in bed. */
    void sleep(Body body, Tuning t) {
        IllnessCourse.night(this, body, t);
    }
}
