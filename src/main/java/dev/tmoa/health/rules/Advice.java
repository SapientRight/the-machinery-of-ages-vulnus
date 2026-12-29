package dev.tmoa.health.rules;

/** What a wound needs next, and how bad a part looks. Used by the health screen. */
public final class Advice {
    public enum State { FINE, HEALING, LIGHT, SERIOUS, CRITICAL }

    private Advice() {
    }

    /** The next step of the treatment, or null when only time is needed. */
    public static Treatment next(Body body, Wound w, Tuning t) {
        if (w.over) {
            return w.manualStitches ? Treatment.REMOVE_STITCHES : null;
        }
        boolean heavy = w.type.bleeding == WoundType.Bleeding.HEAVY;
        if (w.lodged) {
            return Treatment.TWEEZERS;
        }
        if (w.exposed()) {
            return Treatment.BANDAGE;
        }
        if (w.type.open() && w.type != WoundType.SCRATCH && w.cleanSeconds <= 0 && w.dirt > (heavy && !w.stitched ? 0.1 : t.harmlessDirt)) {
            return Treatment.ANTISEPTIC;
        }
        if (heavy && !w.stitched && w.heal < 0.4) {
            return Treatment.SUTURE_KIT;
        }
        if (w.type == WoundType.BURN && !w.cooled) {
            return Treatment.COOLING_CLOTH;
        }
        if (w.type == WoundType.BURN && !w.salved) {
            return Treatment.BURN_SALVE;
        }
        if (w.type == WoundType.FRACTURE && !w.splinted && w.part.limb() >= 0) {
            return Treatment.SPLINT;
        }
        if (w.type == WoundType.FROSTBITE && !w.cooled) {
            return Treatment.HEAT_PACK;
        }
        if (w.needsNewDressing() || w.type != WoundType.SCRATCH && w.type != WoundType.BRUISE && w.type != WoundType.FRACTURE
                && !w.dressed()) {
            return Treatment.BANDAGE;
        }
        return w.infection >= 0.5 && body.antibioticSeconds <= 0 ? Treatment.ANTIBIOTICS : null;
    }

    public static State state(Body body, Wound w, Tuning t) {
        double bleeding = body.bleeding(w, t);
        if (bleeding > 1.0 / 400 || w.infection >= 0.75) {
            return State.CRITICAL;
        }
        if (bleeding > 0 || w.infection >= 0.5 || w.lodged || w.type == WoundType.FRACTURE && !w.splinted && w.heal < 0.5) {
            return State.SERIOUS;
        }
        return next(body, w, t) == null && w.type != WoundType.SCRATCH && w.type != WoundType.BRUISE ? State.HEALING : State.LIGHT;
    }

    public static State state(Body body, Part part, Tuning t) {
        State worst = State.FINE;
        for (Wound wound : body.wounds) {
            if (wound.part == part) {
                State state = state(body, wound, t);
                worst = state.ordinal() > worst.ordinal() ? state : worst;
            }
        }
        if (body.hasTourniquet(part) && body.tourniquet[part.limb()] > t.tourniquetSeconds) {
            return State.CRITICAL;
        }
        return worst;
    }
}
