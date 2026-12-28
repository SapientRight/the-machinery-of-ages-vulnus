package dev.tmoa.health.rules;

import java.util.function.DoubleSupplier;

/** Turns a hit into a wound, or into none. All rules of fairness live here. */
public final class Wounding {
    private Wounding() {
    }

    /**
     * @param amount    health lost to the hit, for a player with 20 health
     * @param condition share of health left after the hit
     * @param armour    points of the armour piece over the part, already reduced by {@link Part#cover}
     * @return the new or renewed wound, or null
     */
    public static Wound hit(Body body, Profile profile, Part part, double amount, double condition, double armour, Tuning t,
            DoubleSupplier random) {
        body.armourStopped = false;
        if (profile.ignore() || amount <= 0) {
            return null;
        }
        if (profile.dose() != null) {
            return dose(body, profile.dose(), part, amount, armour, t, random);
        }
        body.recentHits++;
        body.sinceHit = 0;
        if (random.getAsDouble() >= (t.woundChance + t.woundChancePerDamage * amount) * profile.chance()) {
            return null;
        }
        if (random.getAsDouble() < Math.min(t.armourBlockMax, armour * t.armourBlockPerPoint)) {
            body.armourStopped = true;
            return null;
        }
        WoundType type = profile.roll(random);
        boolean mayBeHeavy = amount >= t.smallHit && condition <= t.heavyCondition && body.heavyCooldown <= 0
                && (body.recentHits > t.hitsBeforeHeavy || amount >= t.bigHit);
        if (type.gated && !mayBeHeavy) {
            type = type.sharp ? WoundType.LACERATION : part.limb() >= 0 ? WoundType.SPRAIN : WoundType.BRUISE;
        }
        if (type == WoundType.FRACTURE && !canBreak(part) || type == WoundType.SPRAIN && part.limb() < 0) {
            type = WoundType.BRUISE;
        }
        if (amount < t.smallHit && type != WoundType.SCRATCH && type != WoundType.BRUISE) {
            type = type.sharp ? WoundType.SCRATCH : WoundType.BRUISE;
        }
        Wound wound = put(body, part, type, t);
        if (wound != null && type.gated) {
            body.heavyCooldown = t.heavyCooldownSeconds;
            if (type == WoundType.GUNSHOT) {
                wound.lodged = random.getAsDouble() < profile.lodged();
            }
        }
        return wound;
    }

    /** Fire and frost come in many small ticks. They add up, and a short touch leaves nothing. */
    private static Wound dose(Body body, WoundType type, Part part, double amount, double armour, Tuning t, DoubleSupplier random) {
        boolean burn = type == WoundType.BURN;
        double dose = (burn ? body.burnDose : body.frostDose) + amount;
        boolean full = dose >= t.burnDose;
        if (burn) {
            body.burnDose = full ? 0 : dose;
        } else {
            body.frostDose = full ? 0 : dose;
        }
        // Cloth and steel help less against heat than against teeth.
        return full && random.getAsDouble() >= Math.min(t.armourBlockMax, armour * t.armourBlockPerPoint) / 2
                ? put(body, part, type, t) : null;
    }

    private static boolean canBreak(Part part) {
        return part.limb() >= 0 || part == Part.CHEST;
    }

    /** A second small wound in the same place renews the first one instead of filling the list. */
    public static Wound put(Body body, Part part, WoundType type, Tuning t) {
        int count = 0;
        Wound same = null;
        for (Wound wound : body.wounds) {
            if (wound.part == part) {
                count++;
                if (wound.type == type) {
                    same = wound;
                }
                if (wound.dressed()) {
                    wound.dressingDirt = Math.min(1, wound.dressingDirt + 0.15);
                }
            }
        }
        if (same != null && (!type.gated || type == WoundType.FRACTURE)) {
            boolean closed = type.bleeding != WoundType.Bleeding.NONE && same.heal >= 0.4;
            same.heal = 0;
            same.dirt = Math.max(same.dirt, type.dirt);
            if (closed) {
                same.dressing = Dressing.NONE;
                same.dressingDirt = 0;
            }
            return same;
        }
        if (count >= t.woundsPerPart) {
            return null;
        }
        return body.add(new Wound(part, type));
    }
}
