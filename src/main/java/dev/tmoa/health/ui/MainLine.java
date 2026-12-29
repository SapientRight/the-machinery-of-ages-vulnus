package dev.tmoa.health.ui;

import dev.tmoa.health.rules.Advice;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Illnesses;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;

/**
 * The one thing a player should know first. Only one line is said, so the order decides: what kills soonest stands above
 * what kills later, then what can be treated, then what only needs time.
 */
public final class MainLine {
    private MainLine() {
    }

    /** The last part of the text keys tmoa_health.main. check.py reads the names from here and looks for their texts. */
    public static String of(Body body, double condition, Tuning t) {
        int bleeding = body.bleedingLevel(t);
        double infection = body.worstInfection();
        if (neckBleeds(body, t)) {
            return "neck";
        }
        if (bleeding >= 3) {
            return "bleeding_heavily";
        }
        if (body.ill.chillStage >= 3) {
            return "freezing";
        }
        if (body.ill.heatStage >= 2) {
            return "heat_stroke";
        }
        if (infection >= 1) {
            return "poisoned";
        }
        if (bleeding > 0) {
            return "bleeding";
        }
        if (tiedTooLong(body, t)) {
            return "tourniquet";
        }
        if (infection >= 0.75) {
            return "fever";
        }
        if (infection >= 0.5) {
            return "infected";
        }
        if (needsTreatment(body, t)) {
            return "untreated";
        }
        if (body.ill.chillStage > 0) {
            return "chilled";
        }
        if (body.ill.heatStage > 0) {
            return "hot";
        }
        if (anyIllness(body)) {
            return "ill";
        }
        if (body.bloodLoss >= 0.3) {
            return "blood";
        }
        if (!body.wounds.isEmpty()) {
            return "healing";
        }
        if (condition < 0.85) {
            return "weak";
        }
        if (body.healed.stream().anyMatch(w -> w.manualStitches)) {
            return "stitches_left";
        }
        return body.healed.isEmpty() ? "fine" : "dressing_left";
    }

    private static boolean neckBleeds(Body body, Tuning t) {
        for (Wound w : body.wounds) {
            if (w.part == Part.NECK && body.bleeding(w, t) > 0) {
                return true;
            }
        }
        return false;
    }

    private static boolean tiedTooLong(Body body, Tuning t) {
        for (double seconds : body.tourniquet) {
            if (seconds > t.tourniquetSeconds) {
                return true;
            }
        }
        return false;
    }

    private static boolean needsTreatment(Body body, Tuning t) {
        for (Wound w : body.wounds) {
            if (Advice.next(body, w, t) != null) {
                return true;
            }
        }
        return false;
    }

    private static boolean anyIllness(Body body) {
        for (Illnesses.Kind kind : Illnesses.Kind.ALL) {
            if (body.ill.stage(kind) > 0) {
                return true;
            }
        }
        return false;
    }
}
