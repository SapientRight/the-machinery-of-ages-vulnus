package dev.tmoa.health.ui;

import dev.tmoa.health.rules.Advice;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;

/** How a part or a wound looks: one colour and one small sign, so that nothing depends on colour alone. */
public enum Mark {
    UNTOUCHED(0xFF4A4E45),
    /** Cared for, or it heals without help. */
    TREATED(0xFF5F7F58, "....x", "...x.", "x.x..", ".x..."),
    UNTREATED(0xFFB98534, "xxx", "xxx", "xxx"),
    BLEEDING(0xFFA83A32, "..x..", "..x..", ".xxx.", ".xxx.", "xxxxx", "xxxxx", ".xxx.");

    public final int colour;
    private final String[] rows;

    Mark(int colour, String... rows) {
        this.colour = colour;
        this.rows = rows;
    }

    public static Mark of(Body body, Wound w, Tuning t) {
        return w.over ? TREATED : body.bleeding(w, t) > 0 ? BLEEDING :
                w.infection >= 0.75 || Advice.next(body, w, t) != null ? UNTREATED : TREATED;
    }

    public static Mark of(Body body, Part part, Tuning t) {
        Mark worst = part.limb() >= 0 && body.tourniquet[part.limb()] > t.tourniquetSeconds ? UNTREATED : UNTOUCHED;
        for (Wound w : body.wounds) {
            if (w.part == part) {
                Mark mark = of(body, w, t);
                worst = mark.ordinal() > worst.ordinal() ? mark : worst;
            }
        }
        return worst;
    }

    /** The sign with its middle at this place. */
    void draw(Canvas c, int x, int y, int colour) {
        for (int row = 0; row < rows.length; row++) {
            int left = x - rows[row].length() / 2, top = y - rows.length / 2 + row, from = rows[row].indexOf('x');
            while (from >= 0) {
                int to = from;
                while (to < rows[row].length() && rows[row].charAt(to) == 'x') {
                    to++;
                }
                c.fill(left + from, top, left + to, top + 1, colour);
                from = rows[row].indexOf('x', to);
            }
        }
    }
}
