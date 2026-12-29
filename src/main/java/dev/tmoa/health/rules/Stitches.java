package dev.tmoa.health.rules;

import java.util.function.DoubleSupplier;

/** Impact risk for a stitched wound. Only the server rolls, once per eligible wound on a settled hit. */
public final class Stitches {
    public enum Impact { NONE, FALL, BLAST, HEAVY }

    private Stitches() {
    }

    /** Fall distance is normally reset before the end of the tick. Include the landing step when measured. */
    public static double distance(double airborne, double lastStep) {
        return airborne > 0 ? airborne + Math.max(0, lastStep) : 0;
    }

    /** Use actual health damage after mitigation. Never promote a short fall to a heavy hit. */
    public static Impact classify(boolean fall, boolean blast, boolean physical, double blocks, double damage) {
        if (damage <= 0) {
            return Impact.NONE;
        }
        if (fall) {
            return blocks >= 6 - 0.00001 ? Impact.FALL : Impact.NONE;
        }
        if (blast) {
            return Impact.BLAST;
        }
        return physical && damage >= 8 ? Impact.HEAVY : Impact.NONE;
    }

    public static double risk(Wound w, Impact impact, Part struck) {
        if (!w.stitched || w.over || w.heal >= 0.4 || w.type.bleeding != WoundType.Bleeding.HEAVY) {
            return 0;
        }
        double base = switch (impact) {
            case FALL -> w.part.isLeg() ? 0.20 : 0;
            case BLAST -> w.part == struck ? 0.40 : 0;
            case HEAVY -> w.part == struck ? 0.50 : 0;
            case NONE -> 0;
        };
        return base * (w.exposed() ? 1.5 : 1) * (1 - w.heal / 0.4);
    }

    public static boolean apply(Body body, Impact impact, Part struck, DoubleSupplier random) {
        boolean opened = false;
        for (Wound w : body.wounds) {
            double chance = risk(w, impact, struck);
            if (chance > 0 && random.getAsDouble() < chance) {
                w.stitched = w.manualStitches = false;
                w.heal = 0;
                opened = true;
            }
        }
        if (opened) {
            body.ache = Math.min(0.5, body.ache + 0.4);
        }
        return opened;
    }
}
