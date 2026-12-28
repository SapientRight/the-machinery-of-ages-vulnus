package dev.tmoa.health.rules;

/** The 13 parts of the body. Left and right are those of the wounded person. */
public enum Part {
    HEAD("head", Slot.HEAD, 1, 8),
    NECK("neck", Slot.HEAD, 0.5, 1.5),
    CHEST("chest", Slot.CHEST, 1, 17),
    ABDOMEN("abdomen", Slot.CHEST, 1, 13),
    GROIN("groin", Slot.LEGS, 1, 2.5),
    LEFT_ARM("left_arm", Slot.CHEST, 1, 14),
    RIGHT_ARM("right_arm", Slot.CHEST, 1, 14),
    LEFT_HAND("left_hand", Slot.CHEST, 0.5, 8),
    RIGHT_HAND("right_hand", Slot.CHEST, 0.5, 8),
    LEFT_LEG("left_leg", Slot.LEGS, 1, 5),
    RIGHT_LEG("right_leg", Slot.LEGS, 1, 5),
    LEFT_FOOT("left_foot", Slot.FEET, 1, 2),
    RIGHT_FOOT("right_foot", Slot.FEET, 1, 2);

    /** Armour pieces in the order of vanilla: what share of a full suit each one gives. */
    public enum Slot {
        HEAD(0.15), CHEST(0.4), LEGS(0.3), FEET(0.15);

        public final double share;

        Slot(double share) {
            this.share = share;
        }
    }

    public static final Part[] ALL = values();
    /** Limbs that take a tourniquet: left arm, right arm, left leg, right leg. */
    public static final int LIMBS = 4;

    public final String id;
    public final Slot slot;
    /** How much of the armour piece reaches this part. */
    public final double cover;
    /** How often a normal attack lands here. */
    public final double attackWeight;

    Part(String id, Slot slot, double cover, double attackWeight) {
        this.id = id;
        this.slot = slot;
        this.cover = cover;
        this.attackWeight = attackWeight;
    }

    /** 0 to 3, or -1 for the head and trunk. A hand belongs to its arm and a foot to its leg. */
    public int limb() {
        return switch (this) {
            case LEFT_ARM, LEFT_HAND -> 0;
            case RIGHT_ARM, RIGHT_HAND -> 1;
            case LEFT_LEG, LEFT_FOOT -> 2;
            case RIGHT_LEG, RIGHT_FOOT -> 3;
            default -> -1;
        };
    }

    public boolean isArm() {
        return limb() == 0 || limb() == 1;
    }

    public boolean isLeg() {
        return limb() >= 2;
    }

    public static Part byId(String id) {
        for (Part part : ALL) {
            if (part.id.equals(id)) {
                return part;
            }
        }
        return null;
    }
}
