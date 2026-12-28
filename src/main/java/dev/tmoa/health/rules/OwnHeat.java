package dev.tmoa.health.rules;

/** The light rule for body heat, used only while no other mod gives one. Plain Java, so that a night can be simulated. */
public final class OwnHeat {
    /** Seconds between two looks. */
    public static final int PERIOD = 5;
    /** Share of the way to the new heat in one look. It takes about eight minutes to feel a new place fully, half on the way back. */
    private static final double STEP = 0.03;

    /**
     * @param air     base temperature of the biome: 0 is snow, 0.8 plains and 2 a desert
     * @param light   block light, 0 to 15. Only fire is brighter than 14
     * @param leather pieces of leather clothing worn
     * @param armour  pieces of armour worn, leather included, clothing against heat not
     * @param warm    share of the body under winter clothing, 0 to 1
     * @param cool    the same for clothing against heat
     */
    public record Place(double air, boolean open, boolean night, boolean inWater, boolean powderSnow, boolean nether,
            int light, int leather, int armour, boolean fireproof, double warm, double cool) {
        /** Without special clothing. */
        public Place(double air, boolean open, boolean night, boolean inWater, boolean powderSnow, boolean nether, int light,
                int leather, int armour, boolean fireproof) {
            this(air, open, night, inWater, powderSnow, nether, light, leather, armour, fireproof, 0, 0);
        }
    }

    /** Share of the body under a hat, a coat, trousers and boots. */
    public static final double[] COVER = {0.2, 0.35, 0.3, 0.15};

    private OwnHeat() {
    }

    public static double target(Place p, double wet) {
        if (p.powderSnow) {
            return -1.2;
        }
        if (p.nether) {
            return p.fireproof ? 0 : 0.5;
        }
        double heat = p.air < 0.3 ? (p.air - 0.3) * 1.7 : p.air > 1.5 ? (p.air - 1.5) * 1.2 : 0;
        if (!p.open) {
            heat *= 0.5;
        } else if (p.night) {
            // Snow loses far more at night. A desert is only pleasant.
            heat = heat > 0 ? 0 : heat - 0.15 - 0.25 * Math.max(0, Math.min(1, (0.3 - p.air) / 0.3));
        } else if (heat > 0.3) {
            heat += 0.06 * p.armour;
        }
        if (heat > 0) {
            heat *= 1 - 0.75 * p.cool;
        }
        heat -= (p.inWater ? 0.1 : 0) + 0.25 * wet;
        if (heat < 0) {
            heat = Math.min(0, heat + 0.14 * p.leather * (1 - 0.5 * wet) + 0.75 * p.warm * (1 - 0.8 * wet)
                    + Math.max(0, p.light - 9) * 0.12);
        } else if (p.fireproof) {
            heat = 0;
        }
        return Math.max(-1.2, Math.min(1.2, heat));
    }

    /** The heat of the body after one more look. In the Nether clothing against heat only makes it slower, up to three and a half times. */
    public static double drift(double heat, double target, Place p) {
        double way = target - heat;
        double next = heat + way * STEP * (heat * way < 0 || p.inWater ? 2 : p.nether ? 1 / (1 + 2.5 * p.cool) : 1);
        return target == 0 && Math.abs(next) < 0.02 ? 0 : Math.max(-1, Math.min(1, next));
    }

    /** Wet clothes after some seconds. They dry in two minutes, near a fire in half a minute. Thick winter clothing takes twice as long. */
    public static double wet(double wet, boolean inWater, boolean rain, boolean fire, double seconds, double warm) {
        return inWater ? 1 : rain ? Math.max(wet, Math.min(0.6, wet + 0.01 * seconds))
                : Math.max(0, wet - (fire ? 4 : 1) * seconds / 120 / (1 + warm));
    }
}
