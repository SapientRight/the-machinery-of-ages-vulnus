package dev.tmoa.health.rules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

/**
 * The wounds of one player and what one second does to them. No Minecraft class is used here, so that the simulator runs
 * the same rules as the game. {@link #tick} is called once per second.
 * <p>
 * This class holds the state. The questions about it are answered elsewhere: {@link Bleeding} for the blood,
 * {@link Impairment} for pain and lost strength, {@link Healing} for the way back, and {@link Illnesses} for the rest of
 * the body. Their answers are also offered here, so that callers need to know only the body.
 */
public final class Body {
    /** Old dressings one part can have. The oldest falls off then. */
    public static final int OLD_DRESSINGS = 4;

    public final List<Wound> wounds = new ArrayList<>();
    /**
     * Dressings and standard stitches on healed skin. They have no effect on health and
     * a body with nothing else is healthy.
     */
    public final List<Wound> healed = new ArrayList<>();
    public final Illnesses ill = new Illnesses();

    /** Share of the blood that is missing. Health cannot come back above what the blood allows. */
    public double bloodLoss;
    public double painkillerSeconds, antibioticSeconds;
    /** Short pain of a treatment, fading within a minute. */
    public double ache;
    /** -1 freezing, 0 comfortable, 1 dying of heat. */
    public double heat;
    /** Wet clothes, 0 to 1. Never saved. */
    public double wet;
    /** Seconds each limb has carried a tourniquet, or -1 without one. */
    public final double[] tourniquet = {-1, -1, -1, -1};
    /** 1 rested, 0 out of breath. Only chest wounds and some illnesses use it up. */
    public double breath = 1;

    // What Wounding remembers, so that a fight stays fair.
    public int recentHits;
    public double sinceHit, heavyCooldown, burnDose, frostDose;
    /** Whether the last hit would have left a wound without the armour. Only of use right after the hit. */
    public boolean armourStopped;

    private int nextId = 1;

    /** Nothing here needs another second, so the game can leave this body alone. */
    public boolean healthy() {
        return wounds.isEmpty() && bloodLoss <= 0 && painkillerSeconds <= 0 && antibioticSeconds <= 0 && ache <= 0
                && recentHits == 0 && heavyCooldown <= 0 && burnDose <= 0 && frostDose <= 0
                && breath >= 1 && !anyTourniquet() && ill.none();
    }

    public void clear() {
        wounds.clear();
        healed.clear();
        bloodLoss = painkillerSeconds = antibioticSeconds = ache = heat = wet = 0;
        ill.clear();
        recentHits = 0;
        sinceHit = heavyCooldown = burnDose = frostDose = 0;
        breath = 1;
        Arrays.fill(tourniquet, -1);
    }

    // The list of wounds

    public Wound add(Wound wound) {
        wound.id = nextId++;
        wounds.add(wound);
        return wound;
    }

    /** For loading: keeps the id. */
    public void restore(Wound wound) {
        wounds.add(wound);
        nextId = Math.max(nextId, wound.id + 1);
    }

    /** The dressing of a healed wound stays where it is. Standard stitches stay until removed. */
    public void leave(Wound wound) {
        if (!wound.dressed() && !wound.manualStitches) {
            return;
        }
        List<Wound> old = healed(wound.part).stream().filter(w -> !w.manualStitches).toList();
        if (!wound.manualStitches && old.size() >= OLD_DRESSINGS) {
            healed.remove(old.get(0));
        }
        wound.finish();
        healed.add(wound);
        nextId = Math.max(nextId, wound.id + 1);
    }

    /** The old dressings of one part, oldest first. */
    public List<Wound> healed(Part part) {
        return at(healed, part);
    }

    /** The wounds of one part, oldest first. The list belongs to the caller. */
    public List<Wound> on(Part part) {
        return at(wounds, part);
    }

    private static List<Wound> at(List<Wound> all, Part part) {
        List<Wound> found = new ArrayList<>();
        for (Wound wound : all) {
            if (wound.part == part) {
                found.add(wound);
            }
        }
        return found;
    }

    /** A wound, or a healed one that still has its dressing. */
    public Wound byId(int id) {
        for (Wound wound : wounds) {
            if (wound.id == id) {
                return wound;
            }
        }
        for (Wound wound : healed) {
            if (wound.id == id) {
                return wound;
            }
        }
        return null;
    }

    public double worstInfection() {
        double worst = 0;
        for (Wound wound : wounds) {
            worst = Math.max(worst, wound.infection);
        }
        return worst;
    }

    // Tourniquets

    public boolean anyTourniquet() {
        for (double seconds : tourniquet) {
            if (seconds >= 0) {
                return true;
            }
        }
        return false;
    }

    public boolean hasTourniquet(Part part) {
        return part.limb() >= 0 && tourniquet[part.limb()] >= 0;
    }

    /** The limb of this part has been without blood for longer than it can bear. */
    boolean tiedTooLong(Part part, Tuning t) {
        return hasTourniquet(part) && tourniquet[part.limb()] > t.tourniquetSeconds;
    }

    // Answers of the other classes

    /** Share of all blood this wound loses per second. */
    public double bleeding(Wound wound, Tuning t) {
        return Bleeding.of(this, wound, t);
    }

    /** Share of all blood lost per second by the whole body. */
    public double bleeding(Tuning t) {
        return Bleeding.all(this, t, false);
    }

    /** 0 none, 1 slow, 2 steady, 3 heavy, 4 deadly. */
    public int bleedingLevel(Tuning t) {
        return Bleeding.level(bleeding(t));
    }

    /** 0 to 1, with painkillers already counted. */
    public double pain(Tuning t) {
        return Impairment.pain(this, t);
    }

    /** How much of its use a part has lost, 0 to 1. */
    public double impair(Part part, Tuning t) {
        return Impairment.of(this, part, t);
    }

    public Effects effects(Tuning t) {
        return Impairment.effects(this, t);
    }

    /** Seconds of sprinting a rested player has, or 0 when nothing limits it. */
    public double sprintSeconds(Tuning t) {
        return Impairment.sprintSeconds(this, t);
    }

    /** How well the wound is treated: 1 is all that can be done, 0 does not heal. */
    public double care(Wound wound) {
        return Healing.care(this, wound);
    }

    /** Healing of one second. */
    public double healing(Wound wound, int food, Tuning t) {
        return Healing.of(this, wound, food, t);
    }

    /**
     * What wounds and illnesses take from a player.
     *
     * @param slow   movement speed lost, 0 to 1
     * @param weak   melee damage lost
     * @param mining mining speed lost
     * @param haze   strength of the haze before the eyes
     */
    public record Effects(double slow, double weak, double mining, double haze) {
        public static final Effects NONE = new Effects(0, 0, 0, 0);
    }

    // Health and time

    /** Natural healing of health waits until the bleeding is stopped, and never goes above what the blood allows. */
    public boolean mayRegenerate(double condition, Tuning t) {
        return condition < 1 - bloodLoss && worstInfection() < 1 && bleeding(t) <= 0 && ill.mayRegenerate();
    }

    /** Potions, golden apples and the like bring condition back, and the blood with it. The wounds stay. */
    public void refill(double condition) {
        bloodLoss = Math.min(bloodLoss, Math.max(0, 1 - condition));
    }

    /** One second of the world. Returns the share of full health lost in it. */
    public double tick(Surroundings now, Tuning t) {
        double bleeding = Bleeding.all(this, t, now.pressing());
        double lost = bleeding;
        if (bleeding > 0) {
            bloodLoss = Math.min(1, bloodLoss + bleeding);
        } else {
            bloodLoss = Math.max(0, bloodLoss - Healing.food(now.food(), t) / t.bloodSeconds);
        }
        if (tickWounds(now, t)) {
            lost += 1 / t.poisoningSeconds;
        }
        for (int limb = 0; limb < tourniquet.length; limb++) {
            if (tourniquet[limb] >= 0) {
                tourniquet[limb]++;
            }
        }
        lost += ill.tick(this, now, t);
        painkillerSeconds = Math.max(0, painkillerSeconds - 1);
        antibioticSeconds = Math.max(0, antibioticSeconds - 1);
        ache = Math.max(0, ache - 1.0 / 90);
        heavyCooldown = Math.max(0, heavyCooldown - 1);
        burnDose = Math.max(0, burnDose - 0.2);
        frostDose = Math.max(0, frostDose - 0.1);
        if (recentHits > 0 && ++sinceHit >= t.hitMemorySeconds) {
            recentHits = 0;
        }
        return lost;
    }

    /** Returns whether a wound poisons the blood. */
    private boolean tickWounds(Surroundings now, Tuning t) {
        boolean poisoned = false;
        for (Iterator<Wound> all = wounds.iterator(); all.hasNext(); ) {
            Wound wound = all.next();
            Healing.dirt(wound, now, t);
            Healing.infection(this, wound, now.food(), t);
            poisoned |= wound.infection >= 1;
            if (now.inWater() && wound.type == WoundType.BURN) {
                wound.cooled = true;
            }
            wound.heal += healing(wound, now.food(), t);
            if (!closed(all, wound)) {
                wound.heal = Math.min(1, wound.heal);
            }
        }
        return poisoned;
    }

    /** A night in bed: healing without bleeding, dirt or infection. */
    public void sleep(int food, Tuning t) {
        ill.sleep(this, t);
        for (Iterator<Wound> all = wounds.iterator(); all.hasNext(); ) {
            Wound wound = all.next();
            wound.heal = Math.min(1, wound.heal + healing(wound, food, t) * t.sleepSeconds);
            closed(all, wound);
        }
        if (bleeding(t) <= 0) {
            bloodLoss = Math.max(0, bloodLoss - Healing.food(food, t) * t.sleepSeconds / t.bloodSeconds);
        }
    }

    /** Takes a healed wound off the list and keeps its dressing and standard stitches. A wound that is still infected does not close. */
    private boolean closed(Iterator<Wound> all, Wound wound) {
        if (wound.heal < 1 || wound.infection >= 0.25) {
            return false;
        }
        all.remove();
        wound.stitched = wound.manualStitches;
        leave(wound);
        return true;
    }

    /** One second of sprinting or rest. */
    public void breathe(boolean sprinting, Tuning t) {
        double limit = sprintSeconds(t);
        if (limit <= 0) {
            breath = 1;
        } else {
            breath = Math.max(0, Math.min(1, breath + (sprinting ? -1 / limit : 1.0 / 20)));
        }
    }
}
