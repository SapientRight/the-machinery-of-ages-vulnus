package dev.tmoa.health.ui;

import dev.tmoa.health.rules.Part;

/**
 * The person of the health screen: thirteen plain rectangles, like a player of the game. It faces the viewer, so the left
 * arm is on the right side of the picture.
 */
public enum BodyFigure {
    /** On the health screen. */
    LARGE(96, 198, new int[][]{{34, 0, 28, 28}, {41, 30, 14, 6}, {24, 38, 48, 38}, {24, 78, 48, 28}, {24, 108, 48, 10},
            {74, 38, 16, 57}, {6, 38, 16, 57},
            {74, 97, 16, 15}, {6, 97, 16, 15}, {49, 120, 23, 62}, {24, 120, 23, 62}, {49, 184, 23, 14}, {24, 184, 23, 14}}),
    /** In the corner while playing. */
    SMALL(23, 54, new int[][]{{8, 0, 7, 7}, {10, 8, 3, 2}, {5, 11, 13, 10}, {5, 22, 13, 7}, {5, 30, 13, 3},
            {19, 11, 4, 15}, {0, 11, 4, 15}, {19, 27, 4, 4}, {0, 27, 4, 4},
            {12, 34, 6, 15}, {5, 34, 6, 15}, {12, 50, 6, 4}, {5, 50, 6, 4}});

    public final int width, height;
    /** x, y, width and height in the order of {@link Part}. */
    private final int[][] boxes;

    BodyFigure(int width, int height, int[][] boxes) {
        this.width = width;
        this.height = height;
        this.boxes = boxes;
    }

    public int[] box(Part part) {
        return boxes[part.ordinal()];
    }

    /** The part at this place, or null. The gaps between the parts belong to one of their neighbours. */
    public Part at(double x, double y) {
        for (int reach = 0; reach < 2; reach++) {
            for (Part part : Part.ALL) {
                int[] b = box(part);
                if (x >= b[0] - reach && y >= b[1] - reach && x < b[0] + b[2] + reach && y < b[1] + b[3] + reach) {
                    return part;
                }
            }
        }
        return null;
    }

    /** One part, flat, with a line around it. */
    public void draw(Canvas c, Part part, int x, int y, int colour, int line) {
        int[] b = box(part);
        c.fill(x + b[0], y + b[1], x + b[0] + b[2], y + b[1] + b[3], colour);
        if (this == LARGE) {
            c.frame(x + b[0], y + b[1], x + b[0] + b[2], y + b[1] + b[3], line);
        }
    }
}
