package dev.tmoa.health.ui;

import dev.tmoa.health.rules.Advice;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Treatment;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Layout and behaviour of the health screen: the figure on the left, and on the right {@link StatusPane},
 * {@link WoundPane} and {@link TreatmentPane} one below the other. It knows no Minecraft class, so the preview tool shows
 * the real thing.
 * <p>
 * The owner sets the public fields before each frame, calls {@link #draw} and passes on clicks and the mouse wheel.
 */
public final class HealthView {
    /** What the player asked for with a click. wound is 0 for treatments that need no certain wound. */
    public record Request(Treatment treatment, Part part, int wound) {
    }

    /** Something that can be clicked: a treatment, a wound, or else the figure. */
    record Zone(int x, int y, int width, int height, int wound, Request request) {
        boolean has(double mx, double my) {
            return mx >= x && my >= y && mx < x + width && my < y + height;
        }
    }

    private static final int WIDTH = 340, HEIGHT = 228, LEFT_WIDTH = 114, PADDING = 8;

    public Body body = new Body();
    public Tuning tuning = new Tuning();
    /** Share of full health. */
    public double condition = 1;
    /** How many of each treatment the viewer carries. */
    public final Map<Treatment, Integer> stock = new EnumMap<>(Treatment.class);
    /** Name of another player, or null for the own body. */
    public int threadCount, surgicalCount;
    public String patient;
    /** Whether a zombie virus exists in this game, so that a cold must not be taken for it. */
    public boolean virus;
    /** How much longer the viewer needs for a treatment. */
    public double slowness = 1;
    /** The treatment under way, or null. */
    public Treatment running;
    public double progress;

    private Part selected;
    /** False until there was a wound to start with. After that only the player changes the part. */
    private boolean settled;
    /** Built anew with every frame, so a click always meets what was seen. */
    final List<Zone> zones = new ArrayList<>();
    private final StatusPane status = new StatusPane(this);
    private final WoundPane wounds = new WoundPane(this);
    private final TreatmentPane treatments = new TreatmentPane(this);

    public Part selected() {
        return selected;
    }

    public void select(Part part) {
        selected = part;
        settled = true;
        wounds.reset();
        treatments.reset();
    }

    /** Starts at the part that needs help most. */
    private void choose() {
        if (settled) {
            return;
        }
        Part worst = Part.CHEST;
        double most = 0;
        for (Wound w : body.wounds) {
            double need = 1000 * body.bleeding(w, tuning) + Advice.state(body, w, tuning).ordinal() * 0.1 + w.infection;
            if (need > most) {
                most = need;
                worst = w.part;
            }
        }
        if (body.wounds.isEmpty() && !body.healed.isEmpty()) {
            worst = body.healed.get(0).part;
        }
        select(worst);
        settled = !body.wounds.isEmpty() || !body.healed.isEmpty();
    }

    /** Returns a line to show at the mouse, or null. */
    public String draw(Canvas c, int screenWidth, int screenHeight, int mouseX, int mouseY) {
        Mouse mouse = new Mouse(mouseX, mouseY);
        choose();
        zones.clear();
        int w = Math.min(WIDTH, screenWidth - 8), h = Math.min(HEIGHT, screenHeight - 8);
        int x = (screenWidth - w) / 2, y = (screenHeight - h) / 2;
        c.fill(x, y, x + w, y + h, Theme.PANEL);
        c.frame(x, y, x + w, y + h, Theme.LINE);
        String title = patient == null ? c.tr("tmoa_health.screen.title") : c.tr("tmoa_health.screen.patient", patient);
        c.text(c.fit(title, LEFT_WIDTH - 10), x + PADDING, y + 7, Theme.TEXT);
        c.fill(x + LEFT_WIDTH, y + 1, x + LEFT_WIDTH + 1, y + h - 1, Theme.LINE);
        String partHint = figure(c, x + 9, y + 18 + (h - 24 - BodyFigure.LARGE.height) / 2, mouse);

        int left = x + LEFT_WIDTH + PADDING, room = w - LEFT_WIDTH - 2 * PADDING, bottom = y + h - 6;
        int top = status.draw(c, left, y + PADDING, room, mouse);
        top = wounds.draw(c, left, top, room, mouse);
        String treatmentHint = treatments.draw(c, left, top, room, bottom, wounds.chosen(), mouse);
        // The mouse is only ever over one of them.
        return treatmentHint != null ? treatmentHint : status.hint() != null ? status.hint() : partHint;
    }

    /** Returns what to say about the part under the mouse, or null. */
    private String figure(Canvas c, int x, int y, Mouse mouse) {
        BodyFigure person = BodyFigure.LARGE;
        Part under = person.at(mouse.x() - x + 0.5, mouse.y() - y + 0.5);
        for (Part part : Part.ALL) {
            Mark mark = Mark.of(body, part, tuning);
            if (mark == Mark.UNTOUCHED && !body.healed(part).isEmpty()) {
                mark = Mark.TREATED;
            }
            person.draw(c, part, x, y, mark.colour, part == selected ? Theme.CHOSEN : part == under ? Theme.NEAR : Theme.DARK);
            int[] b = person.box(part);
            mark.draw(c, x + b[0] + b[2] / 2, y + b[1] + b[3] / 2, Theme.TEXT);
        }
        // The figure faces the viewer, so its right is on the left.
        c.text(c.tr("tmoa_health.screen.right"), x, y + 4, Theme.QUIET);
        String l = c.tr("tmoa_health.screen.left");
        c.text(l, x + person.width - c.width(l), y + 4, Theme.QUIET);
        zones.add(new Zone(x, y, person.width, person.height, 0, null));
        if (under == null) {
            return null;
        }
        boolean onlyDressing = !body.healed(under).isEmpty() && body.on(under).isEmpty();
        String state = onlyDressing ? "tmoa_health.fact.dressing_left"
                : "tmoa_health.state." + Advice.state(body, under, tuning).name().toLowerCase(Locale.ROOT);
        if (onlyDressing && body.healed(under).stream().anyMatch(w -> w.manualStitches)) {
            state = "tmoa_health.fact.stitches_left";
        }
        return c.tr("tmoa_health.part." + under.id) + ": " + c.tr(state);
    }

    /** Returns the treatment to start, or null when the click only changed the view or hit nothing. */
    public Request click(double mx, double my) {
        for (Zone zone : zones) {
            if (!zone.has(mx, my)) {
                continue;
            }
            if (zone.request != null) {
                return zone.request;
            }
            if (zone.wound != 0) {
                wounds.choose(zone.wound);
                treatments.reset();
            } else {
                Part part = BodyFigure.LARGE.at(mx - zone.x + 0.5, my - zone.y + 0.5);
                if (part != null) {
                    select(part);
                }
            }
            return null;
        }
        return null;
    }

    /** Moves the list under the mouse by one row. */
    public void scroll(double my, double amount) {
        int step = amount > 0 ? -1 : 1;
        if (treatments.below(my)) {
            treatments.scroll(step);
        } else if (wounds.below(my)) {
            wounds.scroll(step);
        }
    }
}
