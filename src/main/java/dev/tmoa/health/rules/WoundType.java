package dev.tmoa.health.rules;

/** Kinds of wounds. How fast they heal and bleed is a matter of {@link Tuning}. */
public enum WoundType {
    //         id            gated  bleeds         pain  impair dirt  sharp
    SCRATCH("scratch", false, Bleeding.NONE, 0.03, 0, 0.15, true),
    BRUISE("bruise", false, Bleeding.NONE, 0.05, 0.05, 0, false),
    LACERATION("laceration", false, Bleeding.LIGHT, 0.12, 0.15, 0.35, true),
    BITE("bite", true, Bleeding.LIGHT, 0.2, 0.2, 0.7, true),
    DEEP("deep_wound", true, Bleeding.HEAVY, 0.35, 0.45, 0.5, true),
    GUNSHOT("gunshot", true, Bleeding.HEAVY, 0.4, 0.5, 0.5, true),
    BURN("burn", false, Bleeding.NONE, 0.3, 0.25, 0.25, false),
    SPRAIN("sprain", false, Bleeding.NONE, 0.18, 0.35, 0, false),
    FRACTURE("fracture", true, Bleeding.NONE, 0.4, 0.8, 0, false),
    EMBEDDED("embedded_object", true, Bleeding.LIGHT, 0.3, 0.4, 0.6, true),
    FROSTBITE("frostbite", false, Bleeding.NONE, 0.2, 0.25, 0.2, false);

    public enum Bleeding { NONE, LIGHT, HEAVY }

    public static final WoundType[] ALL = values();

    public final String id;
    /** Gated wounds never come from the first hits or while the condition is high. */
    public final boolean gated;
    public final Bleeding bleeding;
    public final double pain;
    /** How much the part loses of its use, 0 to 1. */
    public final double impair;
    /** Dirt in the fresh wound, 0 to 1. */
    public final double dirt;
    public final boolean sharp;

    WoundType(String id, boolean gated, Bleeding bleeding, double pain, double impair, double dirt, boolean sharp) {
        this.id = id;
        this.gated = gated;
        this.bleeding = bleeding;
        this.pain = pain;
        this.impair = impair;
        this.dirt = dirt;
        this.sharp = sharp;
    }

    /** Broken skin can be infected. */
    public boolean open() {
        return dirt > 0;
    }

    public static WoundType byId(String id) {
        for (WoundType type : ALL) {
            if (type.id.equals(id)) {
                return type;
            }
        }
        return null;
    }
}
