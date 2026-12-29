package dev.tmoa.health.ui;

import dev.tmoa.health.rules.Advice;
import dev.tmoa.health.rules.Treatment;
import dev.tmoa.health.rules.Wound;

import java.util.ArrayList;
import java.util.List;

/** The bottom of the health screen: what the viewer can do now with the things in the bag, or the treatment under way. */
final class TreatmentPane {
    private static final int ROW = 18;
    /** Order in which the treatments are listed, which is also the order of a full treatment. */
    private static final Treatment[] ORDER = {
            Treatment.TOURNIQUET, Treatment.TWEEZERS, Treatment.ANTISEPTIC, Treatment.ALCOHOL_WIPE, Treatment.SUTURE_KIT,
            Treatment.SURGICAL_STITCH, Treatment.REMOVE_STITCHES,
            Treatment.COOLING_CLOTH, Treatment.BURN_SALVE, Treatment.SPLINT, Treatment.HEAT_PACK,
            Treatment.FIRST_AID_KIT, Treatment.STERILE_BANDAGE, Treatment.BANDAGE, Treatment.RAG,
            Treatment.BLOOD_BAG, Treatment.SALINE, Treatment.ANTIBIOTICS, Treatment.PAINKILLERS,
            Treatment.REMOVE_TOURNIQUET, Treatment.REMOVE_DRESSING};

    private final HealthView view;
    private final Scroll scroll = new Scroll();
    private int top;

    TreatmentPane(HealthView view) {
        this.view = view;
    }

    void reset() {
        scroll.reset();
    }

    boolean below(double my) {
        return my >= top;
    }

    void scroll(int step) {
        scroll.move(step);
    }

    /**
     * @param chosen the wound that the treatments are for, or null
     * @return what the treatment under the mouse does, or null
     */
    String draw(Canvas c, int x, int y, int room, int bottom, Wound chosen, Mouse mouse) {
        top = y;
        if (view.running != null) {
            running(c, x, y, room);
            return null;
        }
        List<Treatment> offers = offers(chosen);
        if (offers.isEmpty() && chosen != null && Advice.next(view.body, chosen, view.tuning) != null) {
            c.text(c.fit(c.tr("tmoa_health.screen.nothing_fits"), room), x, y + 2, Theme.QUIET);
        }
        int shown = Math.max(1, (bottom - y + 1) / ROW), first = scroll.first(offers.size(), shown);
        int wide = offers.size() > shown ? room - 4 : room;
        String hint = null;
        for (int i = first; i < Math.min(offers.size(), first + shown); i++) {
            Treatment treatment = offers.get(i);
            int rowY = y + (i - first) * ROW;
            boolean over = mouse.in(x, rowY, wide, ROW - 1);
            if (treatment == Treatment.SUTURE_KIT && view.threadCount == 0) {
                String missing = c.tr("tmoa_health.message.need_thread");
                c.item("suture_thread", x + 2, rowY + 1);
                c.text(c.fit(missing, wide - 24), x + 22, rowY + 5, Theme.QUIET);
                if (over) {
                    hint = missing;
                }
                continue;
            }
            row(c, treatment, x, rowY, wide, over);
            if (over) {
                hint = hint(c, treatment, chosen);
            }
            int wound = treatment.onWound && chosen != null ? chosen.id : 0;
            view.zones.add(new HealthView.Zone(x, rowY, wide, ROW - 1, 0, new HealthView.Request(treatment, view.selected(), wound)));
        }
        scroll.draw(c, x + room - 2, y, shown * ROW - 1, shown, offers.size());
        return hint;
    }

    /** Everything that helps and that the viewer has. What would do nothing is not shown at all. */
    private List<Treatment> offers(Wound chosen) {
        List<Treatment> offers = new ArrayList<>();
        for (Treatment treatment : ORDER) {
            if (treatment == Treatment.SURGICAL_STITCH && view.surgicalCount == 0
                    || treatment == Treatment.SUTURE_KIT && view.threadCount == 0 && view.surgicalCount > 0) {
                continue;
            }
            boolean there = !treatment.needsItem() || view.stock.getOrDefault(treatment.tool(), 0) > 0;
            if (there && treatment.fit(view.body, view.selected(), chosen, view.tuning) > 0) {
                offers.add(treatment);
            }
        }
        return offers;
    }

    private void row(Canvas c, Treatment treatment, int x, int y, int wide, boolean over) {
        c.fill(x, y, x + wide, y + ROW - 1, Theme.BUTTON);
        c.frame(x, y, x + wide, y + ROW - 1, over ? Theme.CHOSEN : Theme.EDGE);
        String count = "";
        if (treatment.needsItem()) {
            c.item(treatment.id, x + 2, y + 1);
            count = String.valueOf(view.stock.getOrDefault(treatment.tool(), 0));
        }
        if (treatment.tool() == Treatment.SUTURE_KIT) {
            int units = treatment == Treatment.SUTURE_KIT ? view.threadCount : view.surgicalCount;
            count = String.valueOf(Math.min(units, view.stock.get(treatment.tool())));
        }
        int right = x + wide - 6 - c.width(count);
        c.text(count, right, y + 5, Theme.QUIET);
        c.text(c.fit(c.tr("tmoa_health.treat." + treatment.id), right - x - 26), x + 22, y + 5, Theme.TEXT);
    }

    /** What it does, and how long to hold still. */
    private String hint(Canvas c, Treatment treatment, Wound chosen) {
        boolean healed = treatment == Treatment.REMOVE_DRESSING && chosen != null && chosen.over;
        String effect = c.tr(healed ? "tmoa_health.effect.remove_dressing.healed" : "tmoa_health.effect." + treatment.id);
        if (treatment == Treatment.REMOVE_STITCHES && chosen != null && !chosen.over) {
            effect = c.tr("tmoa_health.effect.remove_stitches.early");
        }
        long seconds = Math.round(treatment.seconds * view.tuning.treatmentTime * view.slowness);
        return effect + " (" + c.tr("tmoa_health.screen.seconds", seconds) + ")";
    }

    private void running(Canvas c, int x, int y, int room) {
        c.fill(x, y, x + room, y + 36, Theme.BUTTON);
        c.frame(x, y, x + room, y + 36, Theme.EDGE);
        if (view.running.needsItem()) {
            c.item(view.running.id, x + 4, y + 5);
        }
        c.text(c.fit(c.tr("tmoa_health.treat." + view.running.id), room - 30), x + 25, y + 5, Theme.TEXT);
        c.text(c.fit(c.tr("tmoa_health.screen.hold_still"), room - 30), x + 25, y + 15, Theme.QUIET);
        int bar = (int) ((room - 10) * Math.max(0, Math.min(1, view.progress)));
        c.fill(x + 5, y + 27, x + room - 5, y + 31, Theme.LINE);
        c.fill(x + 5, y + 27, x + 5 + bar, y + 31, Theme.CHOSEN);
    }
}
