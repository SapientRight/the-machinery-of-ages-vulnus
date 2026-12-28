package dev.tmoa.health.ui;

import java.util.ArrayList;
import java.util.List;

/**
 * The shape of the winter clothing and the clothing against heat, as boxes on a body. The game builds its models from here,
 * the build paints the textures and the item models from here, and the preview draws it. So all of them fit together.
 * Coordinates are those of a player model: x to the left hand, y down, the face towards -z, measured from the joint of each limb.
 */
public enum Outfit {
    WINTER_HAT("winter_hat", 0), WINTER_COAT("winter_coat", 1), WINTER_TROUSERS("winter_trousers", 2), WINTER_BOOTS("winter_boots", 3),
    HEAT_HOOD("heat_hood", 0), HEAT_JACKET("heat_jacket", 1), HEAT_TROUSERS("heat_trousers", 2), HEAT_BOOTS("heat_boots", 3);

    public static final Outfit[] ALL = values();
    /** Side of the square texture. One for the hat, coat and boots of a set, one for the trousers. */
    public static final int SHEET = 128;

    /** @param x place of the joint in the whole model */
    public enum Limb {
        HEAD("head", 0, 0, 0), BODY("body", 0, 0, 0), RIGHT_ARM("right_arm", -5, 2, 0), LEFT_ARM("left_arm", 5, 2, 0),
        RIGHT_LEG("right_leg", -1.9F, 12, 0), LEFT_LEG("left_leg", 1.9F, 12, 0);

        public static final Limb[] ALL = values();
        /** Name in the player model. */
        public final String id;
        public final float x, y, z;

        Limb(String id, float x, float y, float z) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    public enum Stuff { COAT, QUILT, FUR, LEATHER, DARK, HORN, RUBBER, CANVAS, FOIL, STRAP, GLASS }

    /**
     * A box with whole numbers for its texture, blown up by grow on every side.
     *
     * @param u corner of its picture on the sheet, laid out like every box of the game
     */
    public record Box(Limb limb, Stuff stuff, float x, float y, float z, int w, int h, int d, float grow, int u, int v) {
        public int wide() {
            return 2 * (w + d);
        }

        public int high() {
            return h + d;
        }
    }

    /** Name of the item. */
    public final String id;
    /** 0 head, 1 chest, 2 legs, 3 feet. */
    public final int place;
    public final List<Box> boxes = new ArrayList<>();

    Outfit(String id, int place) {
        this.id = id;
        this.place = place;
    }

    public boolean warm() {
        return ordinal() < 4;
    }

    /** Name of the texture: the game asks for layer 2 for trousers. */
    public String sheet() {
        return (warm() ? "winter" : "heat") + "_layer_" + (place == 2 ? 2 : 1);
    }

    private Outfit box(Limb limb, Stuff stuff, double x, double y, double z, int w, int h, int d, double grow) {
        boxes.add(new Box(limb, stuff, (float) x, (float) y, (float) z, w, h, d, (float) grow, 0, 0));
        return this;
    }

    /**
     * The same on both sides. Given for the right one. The legs overlap a little, so the left one is a hair larger, or the
     * two would flicker.
     */
    private Outfit pair(Limb right, Stuff stuff, double x, double y, double z, int w, int h, int d, double grow) {
        box(right, stuff, x, y, z, w, h, d, grow);
        Limb left = right == Limb.HEAD || right == Limb.BODY ? right : Limb.ALL[right.ordinal() + 1];
        return box(left, stuff, -x - w, y, z, w, h, d, right == Limb.RIGHT_LEG ? grow + 0.02 : grow);
    }

    static {
        // A fur hat with the flaps down.
        WINTER_HAT.box(Limb.HEAD, Stuff.LEATHER, -4, -8, -4, 8, 3, 8, 0.75)
                .box(Limb.HEAD, Stuff.FUR, -4, -8, -5.5, 8, 3, 1, 0.35)
                .pair(Limb.HEAD, Stuff.LEATHER, -5.3, -5, -2.5, 1, 6, 5, 0.15)
                .pair(Limb.HEAD, Stuff.FUR, -5.6, -7.6, -3.6, 1, 3, 8, 0.25)
                .pair(Limb.HEAD, Stuff.FUR, -5.1, 0.4, -1.5, 1, 1, 3, 0.3)
                .box(Limb.HEAD, Stuff.LEATHER, -4, -5, 4.3, 8, 5, 1, 0.3)
                .box(Limb.HEAD, Stuff.FUR, -4, -7.6, 4.7, 8, 3, 1, 0.35)
                .box(Limb.HEAD, Stuff.DARK, -1, -9.6, -1, 2, 1, 2, 0);
        // A thick coat with a fur collar, cuffs and mittens.
        WINTER_COAT.box(Limb.BODY, Stuff.COAT, -4, 0, -2, 8, 11, 4, 0.95)
                .box(Limb.BODY, Stuff.COAT, -4, 10.8, -2, 8, 1, 4, 1.2)
                .box(Limb.BODY, Stuff.FUR, -4, -0.9, -2, 8, 1, 4, 1.35)
                .box(Limb.BODY, Stuff.FUR, -4, 12.3, -2, 8, 1, 4, 1.35)
                .box(Limb.BODY, Stuff.DARK, -1, 0.9, -3.35, 2, 10, 1, 0)
                .box(Limb.BODY, Stuff.HORN, -1, 2.4, -3.8, 2, 1, 1, -0.15)
                .box(Limb.BODY, Stuff.HORN, -1, 5.4, -3.8, 2, 1, 1, -0.15)
                .box(Limb.BODY, Stuff.HORN, -1, 8.4, -3.8, 2, 1, 1, -0.15)
                .pair(Limb.BODY, Stuff.COAT, -4.4, 8, -3.6, 3, 3, 1, 0.05)
                .box(Limb.BODY, Stuff.COAT, -3, 0.2, 2.7, 6, 4, 1, 0.35)
                .pair(Limb.RIGHT_ARM, Stuff.COAT, -3, -2, -2, 4, 9, 4, 0.85)
                .pair(Limb.RIGHT_ARM, Stuff.FUR, -3, 6.9, -2, 4, 1, 4, 1.15)
                .pair(Limb.RIGHT_ARM, Stuff.LEATHER, -3, 8.4, -2, 4, 2, 4, 0.6);
        WINTER_TROUSERS.box(Limb.BODY, Stuff.QUILT, -4, 8, -2, 8, 4, 4, 0.55)
                .box(Limb.BODY, Stuff.LEATHER, -4, 7.8, -2, 8, 1, 4, 0.7)
                .pair(Limb.RIGHT_LEG, Stuff.QUILT, -2, 0, -2, 4, 10, 4, 0.5)
                .pair(Limb.RIGHT_LEG, Stuff.DARK, -1.5, 3.2, -3, 3, 3, 1, 0.1)
                .pair(Limb.RIGHT_LEG, Stuff.QUILT, -2.9, 1, -1.5, 1, 3, 3, 0.1);
        WINTER_BOOTS.pair(Limb.RIGHT_LEG, Stuff.LEATHER, -2, 8, -2, 4, 4, 4, 0.9)
                .pair(Limb.RIGHT_LEG, Stuff.FUR, -2, 7.6, -2, 4, 1, 4, 1.15)
                .pair(Limb.RIGHT_LEG, Stuff.LEATHER, -2, 9.8, -4, 4, 2, 2, 0.7)
                .pair(Limb.RIGHT_LEG, Stuff.RUBBER, -2, 11.5, -4, 4, 1, 6, 0.8)
                .pair(Limb.RIGHT_LEG, Stuff.DARK, -1.5, 9.1, -3.2, 3, 1, 1, -0.1);

        // A hood of thick canvas with a dark glass before the eyes and a cloth over the neck.
        HEAT_HOOD.box(Limb.HEAD, Stuff.CANVAS, -4, -8, -4, 8, 3, 8, 0.75)
                .pair(Limb.HEAD, Stuff.CANVAS, -5.2, -5, -3.4, 1, 6, 8, 0.1)
                .box(Limb.HEAD, Stuff.CANVAS, -4, -5, 4.2, 8, 8, 1, 0.3)
                .box(Limb.HEAD, Stuff.STRAP, -4, -6.2, -4, 8, 1, 8, 0.95)
                .box(Limb.HEAD, Stuff.FOIL, -4, -5.4, -5.1, 8, 3, 1, 0.1)
                .box(Limb.HEAD, Stuff.GLASS, -3, -4.9, -5.5, 6, 2, 1, 0)
                .box(Limb.HEAD, Stuff.CANVAS, -4, -2.3, -5, 8, 3, 1, 0.1)
                .box(Limb.HEAD, Stuff.FOIL, -2, -9.3, -4, 4, 1, 8, 0.05);
        // Bright metal cloth over the chest and the forearms.
        HEAT_JACKET.box(Limb.BODY, Stuff.CANVAS, -4, 0, -2, 8, 12, 4, 0.9)
                .box(Limb.BODY, Stuff.CANVAS, -4, -0.6, -2, 8, 1, 4, 1.15)
                .box(Limb.BODY, Stuff.FOIL, -3, 1.8, -3.3, 6, 7, 1, 0.1)
                .pair(Limb.BODY, Stuff.STRAP, -3.4, 0, -3.4, 1, 10, 1, 0.1)
                .box(Limb.BODY, Stuff.STRAP, -4, 9.8, -2, 8, 1, 4, 1.1)
                .box(Limb.BODY, Stuff.HORN, -1, 9.8, -3.6, 2, 1, 1, 0.15)
                .box(Limb.BODY, Stuff.FOIL, -3, 1.4, 2.8, 6, 8, 1, 0.25)
                .pair(Limb.BODY, Stuff.STRAP, -2.6, 0.8, 3.6, 1, 9, 1, -0.05)
                .pair(Limb.RIGHT_ARM, Stuff.CANVAS, -3, -2, -2, 4, 9, 4, 0.8)
                .pair(Limb.RIGHT_ARM, Stuff.FOIL, -3, 3, -2, 4, 4, 4, 1)
                .pair(Limb.RIGHT_ARM, Stuff.STRAP, -3, 7.4, -2, 4, 3, 4, 0.75);
        HEAT_TROUSERS.box(Limb.BODY, Stuff.CANVAS, -4, 8, -2, 8, 4, 4, 0.55)
                .box(Limb.BODY, Stuff.STRAP, -4, 7.8, -2, 8, 1, 4, 0.7)
                .pair(Limb.RIGHT_LEG, Stuff.CANVAS, -2, 0, -2, 4, 10, 4, 0.5)
                .pair(Limb.RIGHT_LEG, Stuff.FOIL, -2, 1.2, -3, 4, 7, 1, 0.05)
                .pair(Limb.RIGHT_LEG, Stuff.STRAP, -2, 4.4, -2, 4, 1, 4, 0.7);
        HEAT_BOOTS.pair(Limb.RIGHT_LEG, Stuff.STRAP, -2, 8, -2, 4, 4, 4, 0.9)
                .pair(Limb.RIGHT_LEG, Stuff.FOIL, -2, 7.5, -2, 4, 1, 4, 1.1)
                .pair(Limb.RIGHT_LEG, Stuff.FOIL, -2, 9.8, -4, 4, 2, 2, 0.7)
                .pair(Limb.RIGHT_LEG, Stuff.RUBBER, -2, 11.5, -4, 4, 1, 6, 0.8)
                .pair(Limb.RIGHT_LEG, Stuff.HORN, -3.2, 9.3, -0.5, 1, 1, 1, 0.1);
        for (int set = 0; set < 8; set += 4) {
            place(ALL[set], ALL[set + 1], ALL[set + 3]);
            place(ALL[set + 2]);
        }
    }

    /** Gives every box its own room on the sheet, tall ones first, in rows. */
    private static void place(Outfit... parts) {
        List<int[]> order = new ArrayList<>();
        for (int part = 0; part < parts.length; part++) {
            for (int i = 0; i < parts[part].boxes.size(); i++) {
                order.add(new int[]{part, i});
            }
        }
        order.sort((a, b) -> parts[b[0]].boxes.get(b[1]).high() - parts[a[0]].boxes.get(a[1]).high());
        int u = 0, v = 0, row = 0;
        for (int[] at : order) {
            Box b = parts[at[0]].boxes.get(at[1]);
            if (u + b.wide() > SHEET) {
                u = 0;
                v += row;
                row = 0;
            }
            row = Math.max(row, b.high());
            if (v + row > SHEET) {
                throw new IllegalStateException("The clothes need a larger texture");
            }
            parts[at[0]].boxes.set(at[1], new Box(b.limb, b.stuff, b.x, b.y, b.z, b.w, b.h, b.d, b.grow, u, v));
            u += b.wide();
        }
    }
}
