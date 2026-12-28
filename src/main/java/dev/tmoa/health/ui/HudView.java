package dev.tmoa.health.ui;

import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Tuning;

/** The small figure in a corner. It is off unless a player asks for it in the client options. */
public final class HudView {
    public static final int WIDTH = BodyFigure.SMALL.width + 5, HEIGHT = BodyFigure.SMALL.height;

    private HudView() {
    }

    /** The figure with a bar beside it for the condition. */
    public static void draw(Canvas c, Body body, double condition, Tuning t, int x, int y) {
        for (Part part : Part.ALL) {
            BodyFigure.SMALL.draw(c, part, x, y, Mark.of(body, part, t).colour, 0);
        }
        int full = (int) Math.round(HEIGHT * Math.max(0, Math.min(1, condition)));
        c.fill(x + WIDTH - 2, y, x + WIDTH, y + HEIGHT, Theme.LINE);
        c.fill(x + WIDTH - 2, y + HEIGHT - full, x + WIDTH, y + HEIGHT, Theme.TEXT);
    }
}
