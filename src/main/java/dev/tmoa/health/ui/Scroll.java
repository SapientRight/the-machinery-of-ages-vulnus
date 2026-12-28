package dev.tmoa.health.ui;

/** Which rows of a list are in view, and the thin bar beside them. */
final class Scroll {
    private int first;

    void reset() {
        first = 0;
    }

    void move(int step) {
        first = Math.max(0, first + step);
    }

    /** The first row in view. The list may have become shorter since the last frame. */
    int first(int all, int shown) {
        first = Math.max(0, Math.min(first, all - shown));
        return first;
    }

    /** Nothing when all rows are in view. */
    void draw(Canvas c, int x, int y, int height, int shown, int all) {
        if (all > shown) {
            c.fill(x, y, x + 2, y + height, Theme.LINE);
            int size = Math.max(6, height * shown / all);
            int at = (height - size) * first / (all - shown);
            c.fill(x, y + at, x + 2, y + at + size, Theme.NEAR);
        }
    }
}
