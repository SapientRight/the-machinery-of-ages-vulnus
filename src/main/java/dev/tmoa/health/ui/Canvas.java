package dev.tmoa.health.ui;

/** The few things the views draw with. The game and the preview tool each have their own. Colours are ARGB. */
public interface Canvas {
    void fill(int x0, int y0, int x1, int y1, int colour);

    void text(String text, int x, int y, int colour);

    int width(String text);

    /** The item of this treatment, 16 by 16. */
    void item(String id, int x, int y);

    String tr(String key, Object... values);

    /** The text, shortened with dots when it is wider than the room for it. */
    default String fit(String text, int room) {
        if (width(text) <= room) {
            return text;
        }
        int end = text.length();
        while (end > 0 && width(text.substring(0, end) + "...") > room) {
            end--;
        }
        return text.substring(0, end).stripTrailing() + "...";
    }

    default void frame(int x0, int y0, int x1, int y1, int colour) {
        fill(x0, y0, x1, y0 + 1, colour);
        fill(x0, y1 - 1, x1, y1, colour);
        fill(x0, y0 + 1, x0 + 1, y1 - 1, colour);
        fill(x1 - 1, y0 + 1, x1, y1 - 1, colour);
    }
}
