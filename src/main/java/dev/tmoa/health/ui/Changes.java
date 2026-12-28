package dev.tmoa.health.ui;

import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Illnesses;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;
import dev.tmoa.health.rules.WoundType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Compares each news of the own body with the one before and tells what got worse. */
public final class Changes {
    public enum Kind { NECK, WOUND, INFECTION, TOURNIQUET, BLOOD, DIRTY, ILLNESS }

    /** @param wound only for NECK and WOUND  @param level stage of the infection, tourniquet or illness
     *  @param illness only for ILLNESS */
    public record Change(Kind kind, Wound wound, int level, Illnesses.Kind illness) {
        Change(Kind kind, Wound wound, int level) {
            this(kind, wound, level, null);
        }
    }

    /** Healing of the known wounds by id, or null before the first news of this life. */
    private Map<Integer, Double> known;
    private int infection, tourniquet;
    private boolean weak, dirty;
    private final int[] ill = new int[Illnesses.Kind.ALL.length];

    public void forget() {
        known = null;
        infection = tourniquet = 0;
        weak = dirty = false;
        java.util.Arrays.fill(ill, 0);
    }

    /** The first news of a life only fills the memory. */
    public List<Change> read(Body body, Tuning t) {
        List<Change> changes = new ArrayList<>();
        Map<Integer, Double> now = new HashMap<>();
        int infected = 0, tied = 0;
        boolean anyDirty = false;
        for (Wound w : body.wounds) {
            now.put(w.id, w.heal);
            infected = Math.max(infected, w.infectionStage());
            anyDirty |= w.needsNewDressing();
            // null for a new wound. Never in a conditional expression with a double, which would unbox it.
            Double before = known == null ? Double.valueOf(w.heal) : known.get(w.id);
            if (before == null || w.heal < before - 0.1) {
                changes.add(new Change(w.part == Part.NECK && w.type.bleeding != WoundType.Bleeding.NONE ? Kind.NECK : Kind.WOUND, w, 0));
            }
        }
        for (double seconds : body.tourniquet) {
            tied = Math.max(tied, seconds > t.tourniquetSeconds ? 2 : seconds > t.tourniquetSeconds * 0.7 ? 1 : 0);
        }
        boolean low = body.bloodLoss >= 0.3 && body.bleeding(t) > 0;
        if (known != null) {
            if (infected > infection) {
                changes.add(new Change(Kind.INFECTION, null, infected));
            }
            if (tied > tourniquet) {
                changes.add(new Change(Kind.TOURNIQUET, null, tied));
            }
            if (low && !weak) {
                changes.add(new Change(Kind.BLOOD, null, 0));
            }
            if (anyDirty && !dirty) {
                changes.add(new Change(Kind.DIRTY, null, 0));
            }
        }
        for (Illnesses.Kind kind : Illnesses.Kind.ALL) {
            int stage = body.ill.stage(kind);
            // Clumsy hands need no line of their own: the shivering was told, and the next line is the serious one.
            if (known != null && stage > ill[kind.ordinal()]
                    && !(kind == Illnesses.Kind.HYPOTHERMIA && stage == 2 && ill[kind.ordinal()] == 1)) {
                changes.add(new Change(Kind.ILLNESS, null, stage, kind));
            }
            ill[kind.ordinal()] = stage;
        }
        known = now;
        infection = infected;
        tourniquet = tied;
        weak = low;
        dirty = anyDirty;
        return changes;
    }
}
