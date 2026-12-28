package dev.tmoa.health.ui;

/** Where the mouse is in this frame. */
record Mouse(int x, int y) {
    boolean in(int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }
}
