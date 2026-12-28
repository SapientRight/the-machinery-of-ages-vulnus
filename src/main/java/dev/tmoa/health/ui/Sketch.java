package dev.tmoa.health.ui;

import java.util.Arrays;

/**
 * Remembers what a view draws. The view runs again only when something changed; in all other frames the finished list of
 * rectangles goes to the graphics card in one piece. Texts and items are kept by the subclass and lie above them.
 */
public abstract class Sketch implements Canvas {
    /** x0, y0, x1, y1, colour. */
    public static final int STRIDE = 5;
    public int[] quads = new int[STRIDE * 128];
    /** Used numbers in the list. */
    public int used;

    public void clear() {
        used = 0;
    }

    @Override
    public void fill(int x0, int y0, int x1, int y1, int colour) {
        if (x1 <= x0 || y1 <= y0) {
            return;
        }
        if (used == quads.length) {
            quads = Arrays.copyOf(quads, used * 2);
        }
        int[] q = quads;
        int at = used;
        q[at] = x0;
        q[at + 1] = y0;
        q[at + 2] = x1;
        q[at + 3] = y1;
        q[at + 4] = colour;
        used = at + STRIDE;
    }
}
