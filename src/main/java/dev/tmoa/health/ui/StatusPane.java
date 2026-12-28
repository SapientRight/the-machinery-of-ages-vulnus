package dev.tmoa.health.ui;

import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Illnesses;

import java.util.ArrayList;
import java.util.List;

/** The top of the health screen: condition, the one main line, illnesses, and what else matters now. */
final class StatusPane {
    /** Two illnesses at once are rare, and a third line would push the treatments off the screen. */
    private static final int MOST_ILLNESSES = 2;
    private static final int LINE = 10;

    private final HealthView view;
    private String hint;

    StatusPane(HealthView view) {
        this.view = view;
    }

    /** The cause of the illness under the mouse, or null. */
    String hint() {
        return hint;
    }

    /** Returns where the next part of the screen begins. */
    int draw(Canvas c, int x, int y, int room, Mouse mouse) {
        condition(c, x, y, room);
        String main = "tmoa_health.main." + MainLine.of(view.body, view.condition, view.tuning);
        c.text(c.fit(c.tr(view.patient == null ? main : main + ".other"), room), x, y + 21, Theme.TEXT);

        int line = y + 32;
        hint = null;
        int shown = 0;
        // The worst stage first.
        for (int stage = 3; stage > 0; stage--) {
            for (Illnesses.Kind kind : Illnesses.Kind.ALL) {
                if (view.body.ill.stage(kind) == stage && shown++ < MOST_ILLNESSES) {
                    line = illness(c, kind, stage, x, line, room, mouse);
                }
            }
        }
        List<String> notes = notes(c);
        int at = x;
        for (String text : notes) {
            if (at > x && at + c.width(text) > x + room) {
                at = x;
                line += LINE;
            }
            c.text(c.fit(text, room), at, line, Theme.QUIET);
            at += c.width(text) + 10;
        }
        int end = notes.isEmpty() ? line + 1 : line + 12;
        c.fill(x, end, x + room, end + 1, Theme.LINE);
        return end + 6;
    }

    private void condition(Canvas c, int x, int y, int room) {
        double share = Math.max(0, Math.min(1, view.condition));
        // Nobody alive reads 0 percent.
        String percent = c.tr("tmoa_health.screen.percent", view.condition > 0 ? Math.max(1, Math.round(share * 100)) : 0);
        c.text(c.tr("tmoa_health.status.condition"), x, y, Theme.TEXT);
        c.text(percent, x + room - c.width(percent), y, Theme.TEXT);
        Mark mark = share > 0.6 ? Mark.TREATED : share > 0.3 ? Mark.UNTREATED : Mark.BLEEDING;
        c.fill(x, y + 11, x + room, y + 16, Theme.LINE);
        c.fill(x, y + 11, x + (int) Math.round(room * share), y + 16, mark.colour);
    }

    /** Only what matters now. */
    private List<String> notes(Canvas c) {
        Body body = view.body;
        List<String> notes = new ArrayList<>();
        double pain = body.pain(view.tuning), infection = body.worstInfection(), heat = body.heat;
        if (pain >= 0.25) {
            notes.add(note(c, "pain", pain < 0.55 ? 2 : 3));
        }
        // With the illnesses switched on their line says it, and the icon beside it.
        if (Math.abs(heat) >= Illnesses.FELT && body.ill.chillStage == 0 && body.ill.heatStage == 0) {
            notes.add(note(c, "heat", heat <= -0.65 ? 0 : heat < 0 ? 1 : heat < 0.65 ? 3 : 4));
        }
        if (infection >= 0.25) {
            notes.add(note(c, "infection", infection >= 1 ? 4 : infection >= 0.75 ? 3 : infection >= 0.5 ? 2 : 1));
        }
        return notes;
    }

    private static String note(Canvas c, String what, int level) {
        return c.tr("tmoa_health.status." + what) + ": " + c.tr("tmoa_health.status." + what + "." + level);
    }

    /** Name with its stage, and what helps. The cause is told at the mouse. Returns where the next line begins. */
    private int illness(Canvas c, Illnesses.Kind kind, int stage, int x, int y, int room, Mouse mouse) {
        boolean better = better(kind);
        boolean grave = stage == kind.worst && kind != Illnesses.Kind.CONCUSSION && kind != Illnesses.Kind.FOOD;
        String base = "tmoa_health.illness." + kind.id, name = c.tr(name(kind, stage));
        String help = c.tr(better ? base + ".better" : base + "." + stage + ".help");
        c.fill(x, y, x + 3, y + 7, (better ? Mark.TREATED : grave ? Mark.BLEEDING : Mark.UNTREATED).colour);
        c.text(c.fit(name, room - 7), x + 7, y, Theme.TEXT);
        int after = x + 7 + c.width(name) + 5, end = y + LINE;
        if (after + c.width(help) <= x + room) {
            c.text(help, after, y, Theme.QUIET);
        } else {
            c.text(c.fit(help, room - 7), x + 7, y + LINE, Theme.QUIET);
            end += LINE;
        }
        if (mouse.in(x, y - 1, room, end - y)) {
            hint = c.tr(base + ".about") + (virusLike(kind) ? " " + c.tr("tmoa_health.illness.cold.virus") : "");
        }
        return end;
    }

    private String name(Illnesses.Kind kind, int stage) {
        if (kind == Illnesses.Kind.HEAT && view.body.ill.early(kind)) {
            return "tmoa_health.illness.heat.early";
        }
        return "tmoa_health.illness." + kind.id + "." + stage + (virusLike(kind) ? ".not_virus" : "");
    }

    /** A cough makes players of a zombie game think of the virus, so the cold says that it is none. */
    private boolean virusLike(Illnesses.Kind kind) {
        return view.virus && kind == Illnesses.Kind.COLD;
    }

    /** The cold or the heat is going out of the body again, so nothing more has to be done. */
    private boolean better(Illnesses.Kind kind) {
        Body body = view.body;
        return kind == Illnesses.Kind.HYPOTHERMIA && body.ill.chill > 0 && -body.heat < view.tuning.coldFrom - 0.06
                || kind == Illnesses.Kind.HEAT && body.ill.overheat > 0 && body.heat < view.tuning.heatFrom - 0.06;
    }
}
