package dev.tmoa.health.ui;

import dev.tmoa.health.rules.Advice;
import dev.tmoa.health.rules.Bleeding;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Treatment;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;

import java.util.Comparator;
import java.util.List;

/** The middle of the health screen: the wounds of the chosen part, the most urgent first, and what each one needs. */
final class WoundPane {
    private static final int ROW = 23, ROWS = 2;

    private final HealthView view;
    private final Scroll scroll = new Scroll();
    /** Number of the chosen wound, or 0. */
    private int wound;
    private int top;

    WoundPane(HealthView view) {
        this.view = view;
    }

    void reset() {
        wound = 0;
        scroll.reset();
    }

    void choose(int id) {
        wound = id;
    }

    /** The wound that the treatments below are for, or null. */
    Wound chosen() {
        return view.body.byId(wound);
    }

    boolean below(double my) {
        return my >= top;
    }

    void scroll(int step) {
        scroll.move(step);
    }

    /** Returns where the treatments begin. */
    int draw(Canvas c, int x, int y, int room, Mouse mouse) {
        List<Wound> wounds = view.body.on(view.selected());
        wounds.addAll(view.body.healed(view.selected()));
        wounds.sort(Comparator.comparingDouble(w -> -urgency(w)));
        if (wounds.stream().noneMatch(w -> w.id == wound)) {
            wound = wounds.isEmpty() ? 0 : wounds.get(0).id;
        }
        c.text(c.tr("tmoa_health.part." + view.selected().id), x, y, Theme.TEXT);
        top = y + 12;
        if (wounds.isEmpty()) {
            c.text(c.fit(c.tr("tmoa_health.screen.no_wounds"), room), x, top, Theme.QUIET);
            return top + 14;
        }
        int first = scroll.first(wounds.size(), ROWS);
        for (int i = first; i < Math.min(wounds.size(), first + ROWS); i++) {
            Wound w = wounds.get(i);
            int rowY = top + (i - first) * ROW;
            if (wounds.size() > 1) {
                // A single wound is always the chosen one and needs no frame.
                boolean over = mouse.in(x, rowY, room - 4, ROW - 1);
                c.frame(x, rowY, x + room - 4, rowY + ROW - 1, w.id == wound ? Theme.CHOSEN : over ? Theme.NEAR : Theme.LINE);
            }
            row(c, w, x, rowY, room - 24);
            view.zones.add(new HealthView.Zone(x, rowY, room - 4, ROW - 1, w.id, null));
        }
        scroll.draw(c, x + room - 2, top, ROWS * ROW - 1, ROWS, wounds.size());
        return top + Math.min(ROWS, wounds.size()) * ROW + 4;
    }

    private void row(Canvas c, Wound w, int x, int y, int room) {
        Mark mark = Mark.of(view.body, w, view.tuning);
        c.fill(x + 3, y + 3, x + 12, y + ROW - 4, mark.colour);
        mark.draw(c, x + 7, y + 10, Theme.TEXT);
        c.text(c.fit(c.tr("tmoa_health.wound." + w.type.id), room), x + 16, y + 2, Theme.TEXT);
        c.text(c.fit(describe(c, w, room), room), x + 16, y + 12, Theme.QUIET);
    }

    /** Bleeding goes before everything, then the state, then the pain. An old dressing comes last. */
    private double urgency(Wound w) {
        Body body = view.body;
        Tuning t = view.tuning;
        return w.over ? -1 : 1000 * body.bleeding(w, t) + Advice.state(body, w, t).ordinal() + w.type.pain;
    }

    /** What is wrong with a wound, and what it needs. When there is no room for both, what it needs. */
    private String describe(Canvas c, Wound w, int room) {
        if (w.over) {
            return c.tr(w.manualStitches ? "tmoa_health.fact.stitches_left" : "tmoa_health.fact.dressing_left");
        }
        if (w.exposed()) {
            return c.tr("tmoa_health.fact.exposed");
        }
        String fact = fact(w);
        String now = fact == null ? c.tr("tmoa_health.fact.healed", Math.round(w.heal * 20) * 5) : c.tr("tmoa_health.fact." + fact);
        Treatment next = Advice.next(view.body, w, view.tuning);
        if (next == null) {
            return now;
        }
        String step = c.tr("tmoa_health.next." + next.id), both = now + " " + step;
        return fact == null || c.width(both) > room ? step : both;
    }

    /** The worst thing about this wound, or null when it only needs time. */
    private String fact(Wound w) {
        double bleeding = view.body.bleeding(w, view.tuning);
        if (bleeding > 0) {
            return "bleeding." + Bleeding.level(bleeding);
        }
        if (w.infectionStage() > 0) {
            return "infection." + w.infectionStage();
        }
        return w.lodged ? "lodged" : w.needsNewDressing() ? "dirty_dressing" : null;
    }
}
