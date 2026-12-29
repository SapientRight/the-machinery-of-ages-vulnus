package dev.tmoa.health.tools;

import dev.tmoa.health.ui.Outfit;

import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import javax.imageio.ImageIO;

/**
 * Builds all item models and their textures. Everything is described here as boxes and materials, and nothing comes from a
 * picture of someone else. x goes right, y up, and the front of an item looks to +z. Argument: assets/tmoa_health.
 */
public final class ItemArt {
    private static final int SIZE = 32;

    private enum Look { PLAIN, CLOTH, GAUZE, PLAID, WOOD, METAL, TIN, GLOSS, FLUID, STRIPES, SILK, FUR }

    /** @param stain strength of dirt, 0 to 1  @param second colour of the pattern or of the dirt */
    private record Material(String name, int base, Look look, double stain, int second) {
        Material(String name, int base, Look look) {
            this(name, base, look, 0.12, 0x5A4A34);
        }
    }

    private static final Material GAUZE = new Material("gauze", 0xDDD5BF, Look.GAUZE),
            GAUZE_DARK = new Material("gauze_dark", 0x8F8570, Look.PLAIN),
            USED = new Material("used", 0xB9A684, Look.GAUZE, 0.8, 0x6E2F22), USED_DARK = new Material("used_dark", 0x5E4C38, Look.PLAIN),
            PAPER = new Material("paper", 0xD9D4C4, Look.PLAIN), PAPER_EDGE = new Material("paper_edge", 0xB9B5A6, Look.PLAIN),
            SEAM = new Material("seam", 0x3B434C, Look.PLAIN), CARD = new Material("card", 0xB09468, Look.PLAIN),
            PLAID = new Material("plaid", 0x8B939A, Look.PLAID, 0.15, 0x4F5F70),
            PLAID_DIRTY = new Material("plaid_dirty", 0x7B776B, Look.PLAID, 0.9, 0x4A3423),
            GREEN_TIN = new Material("green_tin", 0x3F7350, Look.TIN), WHITE = new Material("white", 0xE2DED0, Look.PLAIN),
            STEEL = new Material("steel", 0xA9ADAC, Look.METAL),
            STEEL_DARK = new Material("steel_dark", 0x6D7172, Look.METAL), BLACK = new Material("black", 0x34342F, Look.PLAIN),
            AMBER = new Material("amber", 0xB4631E, Look.GLOSS), CAP = new Material("cap", 0xDEDACD, Look.GLOSS),
            CAPSULE = new Material("capsule", 0xA83F33, Look.GLOSS),
            FOIL = new Material("foil", 0x9FA4A5, Look.METAL), PILL = new Material("pill", 0xE4E0D4, Look.GLOSS),
            HOLE = new Material("hole", 0x3C3E3E, Look.PLAIN),
            BROWN = new Material("brown", 0x643A1C, Look.GLOSS), TUBE = new Material("tube", 0xCFCBBD, Look.GLOSS),
            ORANGE = new Material("orange", 0xC2672A, Look.PLAIN),
            TOWEL = new Material("towel", 0x7FA6B8, Look.STRIPES, 0.08, 0xDCE4E2), ICE = new Material("ice", 0xC4DEE6, Look.GLOSS),
            WATER = new Material("water", 0x5E9CBC, Look.GLOSS),
            RUBBER = new Material("rubber", 0xA4502E, Look.PLAIN), RUBBER_DARK = new Material("rubber_dark", 0x7A3820, Look.PLAIN),
            WIPE = new Material("wipe", 0xD6E0E0, Look.GAUZE, 0.03, 0xB4C4C8),
            GREEN = new Material("green", 0x5C7A56, Look.PLAIN), THREAD = new Material("thread", 0x2E3B52, Look.PLAIN),
            STRAP = new Material("strap", 0x5D6040, Look.CLOTH), STRAP_END = new Material("strap_end", 0xB5642C, Look.CLOTH),
            WOOD = new Material("wood", 0x9A7348, Look.WOOD),
            STICK = new Material("stick", 0x7A5633, Look.WOOD), CLOTH = new Material("cloth", 0xCFC6AE, Look.CLOTH),
            SALINE = new Material("saline", 0xA9CAD3, Look.FLUID, 0, 0xDDE6E4), BLUE = new Material("blue", 0x44708C, Look.PLAIN),
            CLEAR = new Material("clear", 0xCBD6D3, Look.GLOSS),
            BLOOD = new Material("blood", 0x7E1C1A, Look.GLOSS), BLOOD_FULL = new Material("blood_full", 0x7E1C1A, Look.FLUID, 0, 0xB98A80),
            SPIRIT = new Material("spirit", 0xC3DAE0, Look.GLOSS), GLASS = new Material("glass", 0xDCE8E6, Look.GLOSS),
            MASH = new Material("mash", 0xB08F52, Look.GLOSS), FOAM = new Material("foam", 0xDCCFA8, Look.GAUZE, 0, 0),
            CORK = new Material("cork", 0xA67C4E, Look.WOOD), BAG = new Material("bag", 0xC3CBC4, Look.GLOSS),
            BAG_EDGE = new Material("bag_edge", 0xDADDD4, Look.PLAIN);

    // Small drawings on labels. A dot leaves the material as it is.
    private static final Map<Character, Integer> INK = Map.ofEntries(Map.entry('r', 0xA3342B), Map.entry('g', 0x4F7A52),
            Map.entry('b', 0x3F6C8C), Map.entry('k', 0x55524A),
            Map.entry('w', 0xE6E2D6), Map.entry('o', 0xC2672A), Map.entry('y', 0xE0A83C), Map.entry('d', 0x8F8570),
            Map.entry('D', 0x6E6654), Map.entry('s', 0x7E8486));
    private static final String[] SPIRAL = {"ddddddd", "d.....d", "d.ddd.d", "d.d.d.d", "d.ddd.d", "d.....d", "ddddd.d"},
            SPIRAL_USED = {"DDDDD", "D...D", "D.D.D", "D...D", "DDDrD"},
            STERILE = {"gggggggg", "gggwwggg", "ggwwwwgg", "gggwwggg", "gggggggg", "........", ".kkkkkk.", "........"},
            PILLS = {"gggg", "....", "dddd", "....", "ddd."}, DISINFECT = {"bbbb", "bbbb", "....", "dddd", "....", "dddd"},
            FLAME = {"...y....", "...yy.y.", "..yyyyy.", "..ywwyy.", "...yyy.."}, HEADER = {"wwwww.www."},
            WIPE_LABEL = {"bbbbbbbbb", "bbbbbbbbb", "bbbbbbbbb", ".........", ".ddddddd.", ".........", ".ddddd...", "........."},
            ALCOHOL = {"bbbbb", "bwwwb", "bbbbb", ".....", "dddd.", ".....", "ddddd"}, MASH_LABEL = {".ooo.", "ooooo", ".....", "dddd."},
            SALT = {"bbbbbb", "bbbbbb", "......", "dddddd", "......", "dddd.."},
            FOIL_PRINT = {".ssssss.", "........", ".ssss...", "........", ".ssssss."};

    /** One box. Faces that nobody can see are left out. */
    private static final class Box {
        final Material material;
        final double[] from, to;
        String faces = "north south east west up down";
        final Map<String, String[]> drawings = new TreeMap<>();
        String axis;
        double angle;
        double[] origin;

        Box(Material material, double... c) {
            this.material = material;
            from = new double[]{c[0], c[1], c[2]};
            to = new double[]{c[3], c[4], c[5]};
        }

        Box turn(String axis, double angle, double... origin) {
            this.axis = axis;
            this.angle = angle;
            this.origin = origin;
            return this;
        }

        Box only(String faces) {
            this.faces = faces;
            return this;
        }

        Box draw(String face, String... rows) {
            drawings.put(face, rows);
            return this;
        }
    }

    private record Patch(Material material, String[] drawing, int width, int height) {
    }

    private record Spot(Patch patch, int x, int y) {
    }

    private static final class Model {
        final String name;
        final List<Box> boxes = new ArrayList<>();
        double[] gui = {25, -35, 0}, guiMove = {0, 0, 0}, hand = {0, -30, 0};
        double guiScale = 0.95, handScale = 0.4, handUp = 4;

        Model(String name) {
            this.name = name;
        }

        Box box(Material material, double x0, double y0, double z0, double x1, double y1, double z1) {
            Box box = new Box(material, x0, y0, z0, x1, y1, z1);
            boxes.add(box);
            return box;
        }

        /** An eight sided bar along an axis: four crossing boxes. drawing goes on the front side, ends tells whether they are seen. */
        void round(String axis, Material material, double a, double b, double r, double from, double to, boolean ends, String... drawing) {
            double t = r * 0.41421;
            for (int i = 0; i < 4; i++) {
                // A hair shorter each time, so that the ends do not lie in one plane.
                double lo = from + i * 0.012, hi = to - i * 0.012;
                double u = i == 1 ? r : t, v = i == 1 ? t : r;
                Box box;
                if (axis.equals("y")) {
                    box = box(material, a - u, lo, b - v, a + u, hi, b + v)
                            .only((i == 1 ? "east west" : "north south") + (ends ? " up down" : ""));
                } else if (axis.equals("x")) {
                    box = box(material, lo, a - u, b - v, hi, a + u, b + v)
                            .only((i == 1 ? "up down" : "north south") + (ends ? " east west" : ""));
                } else {
                    throw new IllegalArgumentException(axis);
                }
                if (i >= 2) {
                    box.turn(axis, i == 2 ? 45 : -45, axis.equals("y") ? new double[]{a, 8, b} : new double[]{8, a, b});
                }
                if (drawing.length > 0) {
                    box.draw(i == 1 ? "east" : "south", drawing);
                }
            }
        }

        Model gui(double x, double y, double z, double scale, double moveX, double moveY) {
            gui = new double[]{x, y, z};
            guiScale = scale;
            guiMove = new double[]{moveX, moveY, 0};
            return this;
        }

        Model hand(double x, double y, double z, double scale) {
            hand = new double[]{x, y, z};
            handScale = scale;
            return this;
        }

        Model hand(double x, double y, double z, double scale, double up) {
            handUp = up;
            return hand(x, y, z, scale);
        }
    }

    // The items

    private static List<Model> models() {
        List<Model> all = new ArrayList<>();
        Model m = add(all, "bandage");
        m.round("x", GAUZE, 6.3, 6.5, 5.3, 2.6, 12.4, true);
        m.box(GAUZE, 2.5, 2.8, 3, 12.5, 9.8, 10).only("east west").draw("east", SPIRAL).draw("west", SPIRAL);
        m.box(GAUZE_DARK, 2.4, 5.5, 5.7, 12.6, 7.1, 7.3).only("east west");
        m.box(GAUZE, 2.8, 1, 6.5, 12.2, 1.6, 12.4);
        m.box(GAUZE, 2.8, 1, 12.4, 12.2, 1.6, 15).turn("x", -22.5, 8, 1.3, 12.4);
        m.box(GAUZE, 3.4, 1.1, 15, 4, 1.5, 16).turn("x", -22.5, 8, 1.3, 12.4);
        m.box(GAUZE, 6.8, 1.1, 15, 7.4, 1.5, 16.4).turn("x", -22.5, 8, 1.3, 12.4);
        m.box(GAUZE, 10.6, 1.1, 15, 11.2, 1.5, 15.7).turn("x", -22.5, 8, 1.3, 12.4);
        m.box(STEEL, 6.4, 11.4, 5.4, 8.8, 11.9, 7.6);
        m.box(STEEL_DARK, 6, 11.4, 5.9, 9.2, 11.7, 7.1);
        m.gui(24, -40, 0, 0.98, 0, 0.6).hand(10, 40, 0, 0.3);

        m = add(all, "sterile_bandage");
        m.box(PAPER, 2, 2.4, 7, 13, 13, 9);
        m.box(PAPER, 3, 3.4, 9, 12, 12, 9.8).draw("south", STERILE);
        m.box(PAPER, 3, 3.4, 6.2, 12, 12, 7);
        m.box(PAPER_EDGE, 1.8, 13, 7.7, 13.2, 14.8, 8.3);
        m.box(PAPER_EDGE, 1.8, 0.8, 7.7, 13.2, 2.4, 8.3);
        m.box(PAPER_EDGE, 1.1, 2.4, 7.7, 2, 13, 8.3);
        m.box(PAPER_EDGE, 13, 2.4, 7.7, 13.9, 13, 8.3);
        m.box(PAPER, 4, 1.6, 3.6, 14.4, 12, 5.4);
        m.box(PAPER_EDGE, 3.8, 12, 4.2, 14.6, 13.6, 4.8);
        m.box(PAPER_EDGE, 14.4, 1.6, 4.2, 15.2, 12, 4.8);
        m.gui(18, -28, 0, 0.98, 0, 0).hand(0, -20, 0, 0.34);

        m = add(all, "dirty_bandage");
        m.round("x", USED, 4.9, 5, 3.9, 1.6, 9.4, true);
        m.box(USED, 1.5, 2.4, 2.5, 9.5, 7.4, 7.5).only("east west").draw("east", SPIRAL_USED).draw("west", SPIRAL_USED);
        m.box(USED_DARK, 1.4, 4.4, 4.5, 9.6, 5.4, 5.5).only("east west");
        m.box(USED, 1.9, 1, 5, 9, 1.6, 11);
        m.box(USED, 2.4, 1, 10, 9.4, 1.6, 14.6).turn("y", 22.5, 5.6, 1.3, 11);
        m.box(USED, 7.6, 1.5, 9.4, 14.2, 2.1, 14).turn("y", -22.5, 10, 1.8, 12);
        m.box(USED, 9.8, 2, 5.6, 14.4, 2.6, 11.4).turn("x", 22.5, 12, 2, 8);
        m.box(USED, 9.9, 3.2, 4.4, 14.2, 3.8, 9).turn("z", 22.5, 10, 3.5, 7);
        m.box(USED, 5.4, 1, 14.6, 6, 1.5, 16).turn("y", 22.5, 5.6, 1.3, 11);
        m.gui(32, -38, 0, 1, 0, 1.8).hand(22, -40, 0, 0.36, 4.6);

        m = add(all, "rag");
        // Folded twice, and never quite straight.
        m.box(PLAID, 1.6, 1, 3.4, 13.4, 1.9, 13.2);
        m.box(SEAM, 2.6, 1.9, 4.2, 12.4, 2.3, 12.2).only("north south east west");
        m.box(PLAID, 2.6, 2.3, 2.8, 13.8, 3.2, 12.4);
        m.box(SEAM, 3.2, 3.2, 4, 12.6, 3.6, 11.8).only("north south east west");
        m.box(PLAID, 1.8, 3.6, 3.2, 12.6, 4.5, 12.9);
        m.box(PLAID, 1, 1.4, 3.3, 1.9, 4.1, 12.8);
        m.box(PLAID, 5.6, 4.5, 6.6, 13, 5.2, 12.8).turn("z", 22.5, 5.6, 4.6, 10);
        m.box(PLAID, 6.4, 4.4, 2.6, 12.4, 5.1, 7).turn("x", -22.5, 9, 4.6, 7);
        m.box(PLAID, 13.4, 1, 3.8, 14.7, 1.7, 5.2);
        m.box(PLAID, 13.4, 1.1, 8.2, 15.4, 1.8, 9.8);
        m.box(PLAID, 13.4, 1, 11.4, 14.4, 1.7, 13);
        m.box(PLAID, 13.8, 2.4, 6, 14.8, 3, 7.4);
        m.box(PLAID, 4, 1, 13.2, 4.5, 1.4, 14.8);
        m.box(PLAID, 8.6, 1, 13.2, 9.1, 1.4, 14.2);
        m.gui(34, -38, 0, 1.02, 0, 3).hand(24, -40, 0, 0.36, 4.6);

        m = add(all, "dirty_rag");
        m.box(PLAID_DIRTY, 2, 1, 3, 13.4, 2.4, 13);
        m.box(PLAID_DIRTY, 3.4, 2.2, 4, 12, 4.6, 11.8).turn("y", 22.5, 8, 3, 8);
        m.box(PLAID_DIRTY, 4.6, 4, 5, 10.6, 6.8, 10.6).turn("z", 22.5, 8, 5, 8);
        m.box(PLAID_DIRTY, 6, 6, 5.6, 9.4, 8.4, 9).turn("x", 22.5, 8, 7, 8);
        m.box(PLAID_DIRTY, 2.4, 2, 9.6, 6.4, 4, 13.4).turn("x", 22.5, 4, 3, 11);
        m.box(PLAID_DIRTY, 9.6, 2, 3.2, 13.6, 4.4, 7).turn("z", -22.5, 11, 3, 5);
        m.box(PLAID_DIRTY, 10, 1.8, 9, 14, 2.8, 13.4).turn("y", -22.5, 12, 2, 11);
        m.box(PLAID_DIRTY, 1, 1, 5, 2, 1.7, 7.6);
        m.box(PLAID_DIRTY, 5, 1, 13, 7, 1.6, 14.6);
        m.box(PLAID_DIRTY, 13.4, 1, 5, 14.9, 1.6, 6.6);
        m.gui(32, -38, 0, 1.04, 0, 1.6).hand(22, -40, 0, 0.36, 4.6);

        m = add(all, "first_aid_kit");
        m.box(GREEN_TIN, 1.4, 1, 4, 14.6, 8.4, 12);
        m.box(GREEN_TIN, 1.1, 8.7, 3.7, 14.9, 11.6, 12.3);
        m.box(BLACK, 1.6, 8.3, 4.2, 14.4, 8.8, 11.8).only("north south east west");
        m.box(WHITE, 6.8, 1.7, 12, 9.2, 7.9, 12.5);
        m.box(WHITE, 4.9, 3.6, 12, 11.1, 6, 12.48);
        m.box(STEEL, 2.4, 7.2, 12, 4, 10, 12.8);
        m.box(STEEL, 12, 7.2, 12, 13.6, 10, 12.8);
        m.box(STEEL_DARK, 4.6, 11.6, 7.4, 5.6, 13.4, 8.6);
        m.box(STEEL_DARK, 10.4, 11.6, 7.4, 11.4, 13.4, 8.6);
        m.box(BLACK, 4.6, 13.4, 7.2, 11.4, 14.6, 8.8);
        m.box(STEEL_DARK, 3, 7.6, 3.4, 5, 9.6, 4);
        m.box(STEEL_DARK, 11, 7.6, 3.4, 13, 9.6, 4);
        m.box(STEEL_DARK, 1.1, 0.7, 10.9, 2.6, 2.3, 12.3);
        m.box(STEEL_DARK, 13.4, 0.7, 10.9, 14.9, 2.3, 12.3);
        m.box(STEEL_DARK, 13.4, 0.7, 3.7, 14.9, 2.3, 5.1);
        m.box(STEEL_DARK, 1.1, 0.7, 3.7, 2.6, 2.3, 5.1);
        m.gui(24, -32, 0, 0.9, 0, 0.4).hand(0, -20, 0, 0.37);

        m = add(all, "antibiotics");
        m.round("y", AMBER, 8, 8, 4.4, 0.8, 10.6, true);
        m.round("y", PAPER, 8, 8, 4.6, 2.4, 8.6, false, PILLS);
        m.round("y", CAP, 8, 8, 4.9, 10.4, 14, true);
        m.box(PAPER_EDGE, 5.6, 14, 5.6, 10.4, 14.3, 10.4).only("up north south east west");
        m.box(CAPSULE, 12.4, 0.8, 11.4, 14, 2.2, 12.8);
        m.box(PILL, 14, 0.8, 11.4, 15.6, 2.2, 12.8);
        m.gui(22, -30, 0, 1, -0.4, 0.2).hand(4, -25, 0, 0.32);

        m = add(all, "painkillers");
        m.box(FOIL, 2, 0.8, 7.4, 14, 15.2, 8).draw("north", FOIL_PRINT);
        for (int row = 0; row < 4; row++) {
            for (int column = 0; column < 2; column++) {
                double x = 5.1 + 5.8 * column, y = 2.9 + 3.4 * row;
                if (row == 3 && column == 1) {
                    m.box(HOLE, x - 1.6, y - 1.1, 8, x + 1.6, y + 1.1, 8.15);
                    m.box(FOIL, x - 1.4, y + 0.9, 8, x + 1.8, y + 1.3, 9.8).turn("x", 22.5, x, y + 1.1, 8);
                } else {
                    // Two crossing boxes make a round tablet.
                    m.box(PILL, x - 2, y - 0.8, 8, x + 2, y + 0.8, 9.3);
                    m.box(PILL, x - 1.3, y - 1.3, 8, x + 1.3, y + 1.3, 9.5);
                }
            }
        }
        m.box(FOIL, 3.4, 0.4, 5, 15.2, 13.6, 5.6);
        m.gui(16, -26, 0, 0.98, 0, 0.1).hand(0, -20, 0, 0.32);

        m = add(all, "antiseptic");
        m.round("y", BROWN, 8, 8, 4.7, 0.8, 9.6, true);
        m.round("y", PAPER, 8, 8, 4.9, 2, 8.2, false, DISINFECT);
        m.round("y", BROWN, 8, 8, 3.5, 9.5, 10.9, true);
        m.box(BROWN, 6.5, 10.9, 6.5, 9.5, 11.7, 9.5).only("north south east west");
        m.round("y", BLACK, 8, 8, 2.4, 11.6, 14.9, true);
        m.gui(22, -30, 0, 1, 0, 0.1).hand(4, -25, 0, 0.32);

        m = add(all, "alcohol_wipe");
        // A torn paper sachet, the folded wipe half out of it.
        m.box(PAPER, 2.4, 1.4, 7, 13.6, 10, 9);
        m.box(PAPER, 3.4, 2.2, 9, 12.6, 10, 10).draw("south", WIPE_LABEL);
        m.box(PAPER, 3.4, 2.2, 6.2, 12.6, 9.4, 7);
        m.box(PAPER_EDGE, 1.8, 0.4, 7.6, 14.2, 1.4, 8.4);
        m.box(PAPER_EDGE, 1.6, 1.4, 7.6, 2.4, 10.4, 8.4);
        m.box(PAPER_EDGE, 13.6, 1.4, 7.6, 14.4, 9.6, 8.4);
        m.box(PAPER_EDGE, 11.8, 9.6, 8.6, 14.2, 12.8, 9.2).turn("z", -45, 13.4, 9.8, 9);
        m.box(WIPE, 4, 9.4, 7.3, 11.6, 13.4, 8.1);
        m.box(WIPE, 4.8, 9.4, 8.1, 12, 12.4, 8.9);
        m.box(WIPE, 4.6, 12.4, 7, 10.8, 15.6, 7.8).turn("z", 22.5, 8, 13, 8);
        m.box(WIPE, 5, 11.6, 8.6, 10.6, 15, 9.3).turn("x", 45, 8, 12, 9);
        m.gui(18, -28, 0, 0.98, 0, 0).hand(0, -20, 0, 0.32);

        m = add(all, "medical_alcohol");
        // A clear square-shouldered bottle, higher than the brown one.
        m.round("y", SPIRIT, 8, 8, 4.1, 0.6, 9.2, true);
        m.round("y", PAPER, 8, 8, 4.3, 1.6, 8.6, false, ALCOHOL);
        m.round("y", GLASS, 8, 8, 4.1, 9.2, 10.4, true);
        m.box(GLASS, 5.6, 10.4, 5.6, 10.4, 11.4, 10.4);
        m.box(GLASS, 6.6, 11.4, 6.6, 9.4, 12.6, 9.4).only("north south east west");
        m.round("y", STEEL, 8, 8, 1.9, 12.4, 15.2, true);
        m.gui(22, -30, 0, 1, 0, 0.1).hand(4, -25, 0, 0.32);

        m = add(all, "fermented_mash");
        // A wide bottle with a cloudy brew, foam on it and a loose cork.
        m.round("y", MASH, 8, 8, 5.2, 0.6, 7.2, true);
        m.round("y", FOAM, 8, 8, 5.1, 7.2, 8.4, true);
        m.round("y", GLASS, 8, 8, 5.2, 8.4, 9.4, true);
        m.box(PAPER, 5.6, 2, 13.1, 10.4, 6, 13.35).draw("south", MASH_LABEL);
        m.box(GLASS, 5.4, 9.4, 5.4, 10.6, 10.6, 10.6);
        m.box(GLASS, 6.5, 10.6, 6.5, 9.5, 13, 9.5);
        m.box(CORK, 6.8, 13, 6.8, 9.2, 15.2, 9.2).turn("z", -22.5, 8, 13, 8);
        m.gui(22, -30, 0, 1, 0, 0.1).hand(4, -25, 0, 0.32);

        m = add(all, "burn_salve");
        m.box(TUBE, 2.8, 0.4, 7.2, 13.2, 2.2, 8.8);
        m.box(TUBE, 3, 2.2, 7.4, 13, 4, 8.6);
        m.box(TUBE, 3.4, 4, 6.9, 12.6, 6.4, 9.1);
        m.box(TUBE, 3.8, 6.4, 6.4, 12.2, 9, 9.6);
        m.box(TUBE, 4.2, 9, 5.9, 11.8, 12, 10.1);
        m.box(TUBE, 5.6, 12, 6.6, 10.4, 12.7, 9.4);
        m.box(ORANGE, 3.3, 5, 6.2, 12.7, 10.6, 9.9).draw("south", FLAME);
        m.box(ORANGE, 2.9, 3, 7.2, 13.1, 3.6, 8.8);
        m.box(STEEL_DARK, 7, 12.7, 7, 9, 13.3, 9);
        m.box(BLACK, 6.2, 13.3, 6.2, 9.8, 15.7, 9.8);
        m.gui(20, -28, -28, 0.98, 0, 0).hand(0, -20, -10, 0.36);

        m = add(all, "cooling_cloth");
        // Ice cubes on a folded wet towel, one corner pulled over them.
        m.box(TOWEL, 1.4, 1, 2.8, 13.4, 1.9, 13.4);
        m.box(SEAM, 2.4, 1.9, 3.8, 12.4, 2.2, 12.4).only("north south east west");
        m.box(TOWEL, 2.2, 2.2, 2.4, 14, 3.1, 12.6);
        m.box(TOWEL, 0.9, 1.3, 2.9, 1.8, 2.8, 12.8);
        m.box(TOWEL, 9.4, 3, 2.6, 15.4, 3.9, 8).turn("z", 45, 11.6, 3.4, 5);
        m.box(ICE, 3.2, 3.1, 4.6, 7.2, 7, 8.6).turn("y", 22.5, 5.2, 5, 6.6);
        m.box(ICE, 7.4, 3.1, 7.6, 11, 6.6, 11.2).turn("y", -22.5, 9.2, 5, 9.4);
        m.box(ICE, 3.4, 3.1, 9, 6.4, 6, 12).turn("y", 45, 5, 4.6, 10.5);
        m.box(ICE, 5.4, 6.6, 5.6, 8.8, 10, 9).turn("z", 22.5, 7, 8, 7.4);
        m.box(WATER, 6.6, 3.1, 10.8, 8, 3.3, 12.6);
        m.box(WATER, 4, 0.6, 13.4, 4.7, 1.8, 13.9);
        m.box(WATER, 10.6, 0.2, 13.4, 11.3, 1.4, 13.9);
        m.gui(28, -36, 0, 1.02, 0, 1.6).hand(20, -40, 0, 0.36, 4.2);

        m = add(all, "heat_pack");
        m.box(RUBBER, 3, 1, 6.3, 13, 10.8, 9.7);
        m.box(RUBBER, 2.2, 2, 6.9, 13.8, 9.8, 9.1);
        m.box(RUBBER, 3.8, 1.8, 5.5, 12.2, 10, 10.5);
        m.box(RUBBER, 4.6, 10.8, 6.8, 11.4, 12, 9.2);
        m.box(RUBBER, 6.3, 12, 7, 9.7, 13.6, 9);
        m.box(RUBBER_DARK, 5.6, 13.6, 6.4, 10.4, 14.3, 9.6);
        m.box(BLACK, 6.8, 14.3, 7.1, 9.2, 15.3, 8.9);
        m.box(STEEL_DARK, 7.4, 15.3, 7.7, 8.6, 15.9, 8.3);
        m.box(RUBBER_DARK, 6.4, 0.2, 7.5, 9.6, 1, 8.5);
        for (int i = 0; i < 5; i++) {
            m.box(RUBBER_DARK, 4.5 + 1.6 * i, 2.8, 10.5, 5.1 + 1.6 * i, 9, 10.9);
        }
        m.gui(20, -30, 0, 0.98, 0, 0).hand(0, -20, 0, 0.36);

        m = add(all, "tweezers");
        m.box(STEEL, 6.9, 13.6, 7, 9.1, 15.8, 9);
        for (int side = -1; side <= 1; side += 2) {
            // Out from the joint, straight down past the fingers, and in to the tip.
            double top = 8 + side * 0.7, bend = top + side * 1.95, low = bend - side * 1.55;
            m.box(STEEL, top - 0.55, 8.9, 7, top + 0.55, 14.2, 9).turn("z", side * 22.5, top, 13.8, 8);
            m.box(STEEL, bend - 0.55, 4.6, 7, bend + 0.55, 9.3, 9);
            m.box(STEEL, bend - 0.5, 0.9, 7.3, bend + 0.5, 4.9, 8.7).turn("z", -side * 22.5, bend, 4.8, 8);
            m.box(STEEL_DARK, low - 0.35, 0.2, 7.5, low + 0.35, 1.6, 8.5);
            for (int i = 0; i < 3; i++) {
                m.box(STEEL_DARK, bend + (side < 0 ? -0.95 : 0.45), 5.6 + 1.1 * i, 7.2, bend + (side < 0 ? -0.45 : 0.95),
                        6.2 + 1.1 * i, 8.8);
            }
        }
        m.gui(12, -24, -40, 1.14, 0, 0).hand(0, -20, -12, 0.36);

        // Keep the original registry name so worn kits retain their remaining uses.
        m = add(all, "suture_kit");
        m.box(CLEAR, 2.365, 10.543, 7.915, 2.535, 11.217, 8.085);
        m.box(CLEAR, 2.28, 9.846, 7.83, 2.62, 10.594, 8.17);
        m.box(CLEAR, 2.18, 8.766, 7.73, 2.72, 9.934, 8.27);
        m.box(STEEL, 2.482, 6.776, 7.64, 3.202, 8.97, 8.36).turn("z", 22.5, 2.842, 7.873, 8);
        m.box(SPIRIT, 2.98, 6.936, 8.342, 3.13, 8.986, 8.377).turn("z", 22.5, 3.055, 7.961, 8);
        m.box(STEEL, 2.843, 5.772, 7.595, 5.125, 6.582, 8.405).turn("z", -45, 3.984, 6.177, 8);
        m.box(SPIRIT, 3.087, 6.264, 8.387, 5.207, 6.414, 8.422).turn("z", -45, 4.147, 6.339, 8);
        m.box(STEEL, 4.564, 4.576, 7.56, 6.89, 5.456, 8.44).turn("z", -22.5, 5.727, 5.016, 8);
        m.box(SPIRIT, 4.74, 5.153, 8.422, 6.89, 5.303, 8.457).turn("z", -22.5, 5.815, 5.228, 8);
        m.box(STEEL, 6.631, 4.159, 7.555, 8.929, 5.049, 8.445);
        m.box(SPIRIT, 6.72, 4.759, 8.428, 8.84, 4.909, 8.463);
        m.box(STEEL, 8.667, 4.561, 7.545, 10.999, 5.471, 8.455).turn("z", 22.5, 9.833, 5.016, 8);
        m.box(SPIRIT, 8.67, 5.153, 8.438, 10.82, 5.303, 8.473).turn("z", 22.5, 9.745, 5.228, 8);
        m.box(STEEL, 10.424, 5.717, 7.54, 12.728, 6.637, 8.46).turn("z", 45, 11.576, 6.177, 8);
        m.box(SPIRIT, 10.353, 6.264, 8.443, 12.473, 6.414, 8.478).turn("z", 45, 11.413, 6.339, 8);
        m.box(STEEL, 12.248, 6.754, 7.53, 13.188, 8.992, 8.47).turn("z", -22.5, 12.718, 7.873, 8);
        m.box(SPIRIT, 12.43, 6.936, 8.453, 12.58, 8.986, 8.488).turn("z", -22.5, 12.505, 7.961, 8);
        m.box(STEEL, 12.455, 8.705, 7, 13.765, 9.375, 9);
        m.box(STEEL, 12.43, 9.26, 7, 12.77, 11.28, 9);
        m.box(STEEL, 13.45, 9.26, 7, 13.79, 11.28, 9);
        m.box(FOIL, 12.45, 11.205, 7, 13.77, 11.595, 9);
        m.box(STEEL, 12.64, 11.565, 7, 13.58, 11.775, 9);
        m.gui(16, 20, -22.5, 1.13, 0, 0).hand(0, -20, -22.5, 0.39);

        m = add(all, "suture_thread");
        Material silk = new Material("silk", 0x426580, Look.SILK, 0, 0);
        Material rim = new Material("rim", 0xC79158, Look.WOOD, 0, 0);
        m.round("y", silk, 7.35, 8, 3.65, 4.1, 11.9, false);
        m.round("y", rim, 7.35, 8, 4.45, 3.2, 4.2, true);
        m.round("y", rim, 7.35, 8, 4.45, 11.8, 12.8, true);
        m.round("y", GREEN, 7.35, 8, 2.95, 12.78, 13.01, true);
        m.box(CARD, 5.95, 12.98, 6.6, 8.75, 13.27, 9.4);
        m.box(HOLE, 6.54, 13.26, 7.19, 8.16, 13.3, 8.81);
        m.box(THREAD, 5.7, 6.85, 11.62, 9, 7.15, 11.82).turn("z", 22.5, 7.35, 7, 11.7);
        m.box(BLUE, 5.7, 8.52, 11.62, 9, 8.85, 11.82).turn("z", -22.5, 7.35, 8.68, 11.7);
        m.box(BLUE, 8.65, 7.36, 11.67, 10.15, 7.71, 11.99).turn("z", -45, 9.4, 7.53, 11.8);
        m.box(BLUE, 10.04, 5.28, 11.67, 10.4, 7.19, 11.99).turn("z", 22.5, 10.22, 6.23, 11.8);
        m.box(BLUE, 10.18, 4.54, 11.68, 12.39, 4.9, 12).turn("z", -45, 11.28, 4.72, 11.8);
        m.box(BLUE, 11.91, 3.83, 11.67, 13.55, 4.19, 11.99);
        m.box(BLUE, 13.38, 4.05, 11.68, 14.66, 4.41, 12).turn("z", 22.5, 14, 4.23, 11.8);
        m.gui(23, -22, 0, 1.14, 0, 0).hand(4, -25, 0, 0.38);

        m = add(all, "surgical_thread");
        Material pouch = new Material("pouch", 0xE5E8DF, Look.PLAIN);
        Material teal = new Material("teal", 0x2F8275, Look.PLAIN);
        Material window = new Material("window", 0x99BABB, Look.GLOSS);
        m.box(PAPER_EDGE, 3, 2, 7.667, 13, 14, 8.334);
        m.box(pouch, 2.8, 1.75, 7.572, 13.2, 2.75, 8.428);
        m.box(window, 2.8, 2.155, 8.392, 13.2, 2.325, 8.508);
        m.box(pouch, 2.8, 13.25, 7.572, 13.2, 14.25, 8.428);
        m.box(window, 2.8, 13.675, 8.392, 13.2, 13.845, 8.508);
        m.box(pouch, 3.475, 2.725, 8.094, 12.525, 13.275, 8.747);
        m.box(teal, 3.475, 10.955, 8.66, 12.525, 13.205, 8.935);
        m.box(pouch, 4.35, 11.88, 8.921, 5.75, 12.28, 9.051);
        m.box(pouch, 4.84, 11.395, 8.928, 5.26, 12.765, 9.073);
        m.box(pouch, 6.705, 12.215, 8.892, 10.635, 12.505, 9.051);
        m.box(window, 4.025, 4.625, 8.652, 11.975, 10.675, 9.058);
        m.box(CLEAR, 4.375, 4.955, 8.914, 11.625, 10.345, 9.261);
        m.box(THREAD, 10.36, 6.84, 9.16, 10.72, 8.5, 9.682);
        m.box(THREAD, 8.821, 8.904, 9.16, 10.771, 9.264, 9.682).turn("z", -45, 9.796, 9.084, 9.421);
        m.box(THREAD, 6.71, 9.49, 9.16, 9.29, 9.85, 9.682);
        m.box(THREAD, 5.229, 8.904, 9.16, 7.179, 9.264, 9.682).turn("z", 45, 6.204, 9.084, 9.421);
        m.box(THREAD, 5.28, 6.84, 9.16, 5.64, 8.5, 9.682);
        m.box(THREAD, 5.229, 6.076, 9.16, 7.179, 6.436, 9.682).turn("z", -45, 6.204, 6.256, 9.421);
        m.box(THREAD, 6.71, 5.49, 9.16, 9.29, 5.85, 9.682);
        m.box(THREAD, 8.821, 6.076, 9.16, 10.771, 6.436, 9.682).turn("z", 45, 9.796, 6.256, 9.421);
        m.box(silk, 9.76, 7.02, 9.204, 10.08, 8.32, 9.725);
        m.box(silk, 8.658, 8.5, 9.204, 10.058, 8.82, 9.725).turn("z", -45, 9.358, 8.66, 9.464);
        m.box(silk, 6.86, 8.91, 9.204, 9.14, 9.23, 9.725);
        m.box(silk, 5.942, 8.5, 9.204, 7.342, 8.82, 9.725).turn("z", 45, 6.642, 8.66, 9.464);
        m.box(silk, 5.92, 7.02, 9.204, 6.24, 8.32, 9.725);
        m.box(silk, 5.942, 6.52, 9.204, 7.342, 6.84, 9.725).turn("z", -45, 6.642, 6.68, 9.464);
        m.box(silk, 6.86, 6.11, 9.204, 9.14, 6.43, 9.725);
        m.box(silk, 8.658, 6.52, 9.204, 10.058, 6.84, 9.725).turn("z", 45, 9.358, 6.68, 9.464);
        m.box(THREAD, 7.495, 5.265, 9.602, 11.045, 5.575, 9.965).turn("z", -22.5, 9.27, 5.42, 9.784);
        m.box(silk, 4.25, 3.6, 8.703, 8.09, 3.88, 8.95);
        m.gui(14, -22, 0, 1.08, 0, 0).hand(0, -20, 0, 0.34);

        m = add(all, "tourniquet");
        double t = 5.8 * 0.41421;
        for (int i = 0; i < 3; i++) {
            double angle = i * 45 - 45, widen = i == 1 ? 0 : 0.01;
            Box top = m.box(STRAP, 8 - t, 11.6, 5.2 + widen, 8 + t, 12.6, 10.8 - widen),
                    bottom = m.box(STRAP, 8 - t, 1, 5.2 + widen, 8 + t, 2, 10.8 - widen);
            if (angle != 0) {
                top.turn("z", angle, 8, 6.8, 8);
                bottom.turn("z", angle, 8, 6.8, 8);
            }
        }
        m.box(STRAP, 2.2, 6.8 - t, 5.2, 3.2, 6.8 + t, 10.8);
        m.box(STRAP, 12.8, 6.8 - t, 5.2, 13.8, 6.8 + t, 10.8);
        m.box(BLACK, 4.8, 12.6, 5, 11.2, 13.2, 11);
        m.box(STICK, 0.6, 13.6, 7.2, 15.4, 15.2, 8.8).turn("y", 22.5, 8, 14, 8);
        m.box(STRAP, 6.9, 13.2, 6.6, 9.1, 15.6, 9.4);
        m.box(STEEL, 13.4, 5, 4.6, 14.4, 8.8, 5.6);
        m.box(STEEL, 13.4, 5, 10.4, 14.4, 8.8, 11.4);
        m.box(STEEL, 13.8, 6.4, 5.6, 14.6, 7.2, 10.4);
        m.box(STRAP, 14, 1.8, 5.6, 14.7, 6.6, 10.4);
        m.box(STRAP_END, 14, 0.4, 5.6, 14.7, 1.8, 10.4);
        m.gui(20, -34, 0, 0.86, 0, 0).hand(0, -30, 0, 0.36);

        m = add(all, "splint");
        m.box(WOOD, 4, 0.3, 6.9, 7.4, 15.7, 8.3);
        m.box(WOOD, 8.4, 1.1, 7.2, 11.8, 14.9, 8.6);
        for (int i = 0; i < 2; i++) {
            double y = 2.4 + 7.4 * i;
            m.box(CLOTH, 3.3, y, 6.1, 12.5, y + 1.6, 9.3);
            m.box(CLOTH, 3.5, y + 1.3, 6.3, 12.3, y + 2.9, 9.1);
            m.box(CLOTH, 6.6, y + 0.4, 9.2, 8.8, y + 2.5, 10.4);
            m.box(CLOTH, 5.4, y - 2, 9.2, 6.8, y + 1.2, 9.8).turn("z", -22.5, 6.8, y + 1, 9.5);
            m.box(CLOTH, 8.6, y - 1.4, 9.2, 10, y + 1.2, 9.8).turn("z", 22.5, 8.6, y + 1, 9.5);
        }
        m.gui(16, -28, -24, 1, 0, 0).hand(0, -20, -8, 0.4);

        m = add(all, "saline");
        // A soft clear bag, half full, with a drip chamber below.
        m.box(BAG_EDGE, 4.2, 13.4, 7.6, 6.8, 14.6, 8.4);
        m.box(BAG_EDGE, 9.2, 13.4, 7.6, 11.8, 14.6, 8.4);
        m.box(BAG_EDGE, 4.2, 14.6, 7.6, 11.8, 15.7, 8.4);
        m.box(CLEAR, 4.2, 10.6, 7, 11.8, 13.4, 9);
        m.box(SALINE, 3.8, 5.6, 6.7, 12.2, 10.6, 9.3);
        m.box(SALINE, 4.5, 5, 6.2, 11.5, 10, 9.8);
        m.box(PAPER, 5, 6.6, 9.8, 11, 12, 10.1).draw("south", SALT);
        m.box(SALINE, 5.4, 4.2, 7.2, 10.6, 5, 8.8);
        m.box(BLUE, 7.2, 3.3, 7.2, 8.8, 4.2, 8.8);
        m.box(CLEAR, 7, 1, 7, 9, 3.3, 9);
        m.box(CLEAR, 7.6, 0.2, 7.6, 8.4, 1, 8.4);
        m.box(CLEAR, 8.4, 0.2, 7.6, 14, 1, 8.4);
        m.box(CLEAR, 13.2, 1, 7.6, 14, 7.4, 8.4);
        m.box(BLUE, 12.8, 4, 7.2, 14.4, 5.4, 8.8);
        m.gui(18, -28, 0, 0.98, -0.6, 0).hand(0, -20, 0, 0.36);

        bag(add(all, "blood_bag"), BLOOD_FULL, BLOOD, BLOOD, 1);
        bag(add(all, "empty_blood_bag"), BAG, BAG, CLEAR, 0.45);
        for (Outfit outfit : Outfit.ALL) {
            clothing(add(all, outfit.id), outfit);
        }
        return all;
    }

    /** The boxes that are worn, seen from the front, with the arms a little away from the body and the legs apart. */
    private static void clothing(Model m, Outfit outfit) {
        double size = new double[]{1.2, 0.8, 0.98, 1.2}[outfit.place];
        double low = 1e9, high = -1e9, back = 1e9, front = -1e9;
        for (Outfit.Box b : outfit.boxes) {
            high = Math.max(high, -(b.limb().y + b.y() - b.grow()));
            low = Math.min(low, -(b.limb().y + b.y() + b.h() + b.grow()));
            front = Math.max(front, -(b.z() - b.grow()));
            back = Math.min(back, -(b.z() + b.d() + b.grow()));
        }
        double up = 8 - (low + high) / 2 * size, deep = 8 - (back + front) / 2 * size;
        for (Outfit.Box b : outfit.boxes) {
            double apart = b.limb().ordinal() < 4 ? 0 : (outfit.place == 3 ? 1.8 : 0.9) * Math.signum(b.limb().x);
            double x = b.limb().x + apart + b.x() - b.grow(), y = -(b.limb().y + b.y() + b.h() + b.grow()),
                    z = -(b.z() + b.d() + b.grow()), more = 2 * b.grow();
            Box box = m.box(material(b.stuff()), 8 + x * size, up + y * size, deep + z * size, 8 + (x + b.w() + more) * size,
                    up + (y + b.h() + more) * size, deep + (z + b.d() + more) * size);
            if (b.limb() == Outfit.Limb.RIGHT_ARM || b.limb() == Outfit.Limb.LEFT_ARM) {
                box.turn("z", b.limb().x < 0 ? -22.5 : 22.5, 8 + b.limb().x * size, up - b.limb().y * size, 8);
            }
        }
        switch (outfit.place) {
            case 0 -> m.gui(22, -34, 0, 0.98, 0, 0).hand(10, -30, 0, 0.32);
            case 1 -> m.gui(14, -24, 0, 0.86, 0, 0).hand(0, -20, 0, 0.36);
            case 2 -> m.gui(16, -28, 0, 1.02, 0, 0).hand(0, -20, 0, 0.36);
            default -> m.gui(24, -38, 0, 1, 0, 0).hand(10, -30, 0, 0.32);
        }
    }

    private static Material material(Outfit.Stuff stuff) {
        return STUFFS.computeIfAbsent(stuff, s -> new Material(s.name().toLowerCase(Locale.ROOT) + "_cloth", OutfitArt.colour(s),
                switch (s) {
            case COAT, CANVAS -> Look.CLOTH;
            case QUILT -> Look.GAUZE;
            case FUR -> Look.FUR;
            case FOIL -> Look.METAL;
            case GLASS, HORN -> Look.GLOSS;
            default -> Look.PLAIN;
        }, 0.08, 0x3A3226));
    }

    private static final Map<Outfit.Stuff, Material> STUFFS = new TreeMap<>();

    private static void bag(Model m, Material body, Material side, Material tube, double full) {
        double b = 1.5 * full, back = 7.2 - b, front = 8.8 + b;
        m.box(side, 2.4, 4.8, 7.2 - b / 2, 13.6, 12, 8.8 + b / 2);
        m.box(body, 3, 4, 7.2 - b * 0.7, 13, 12.8, 8.8 + b * 0.7);
        m.box(body, 3.8, 4.8, back, 12.2, 11.8, front);
        m.box(side, 4.6, 3, 7.3, 11.4, 4, 8.7);
        m.box(BAG_EDGE, 3, 12.8, 7.6, 6.8, 14.2, 8.4);
        m.box(BAG_EDGE, 9.2, 12.8, 7.6, 13, 14.2, 8.4);
        m.box(BAG_EDGE, 3, 14.2, 7.6, 13, 15.4, 8.4);
        m.box(PAPER, 4.5, 4.9, front, 11.5, 11.7, front + 0.3);
        // A drop of blood: an eight-sided round and a corner that points up. Drawn pixels would look like a red cross.
        double x = 8, y = 7.4, r = 1.8, w = r * 0.414, z = front + 0.3;
        m.box(CAPSULE, x, y, z, x + r, y + r, z + 0.2).only("south").turn("z", 45, x, y, z);
        m.box(CAPSULE, x - r, y - w, z, x + r, y + w, z + 0.21).only("south");
        m.box(CAPSULE, x - w, y - r, z, x + w, y + r, z + 0.22).only("south");
        m.box(CAPSULE, x - r, y - w, z, x + r, y + w, z + 0.23).only("south").turn("z", 45, x, y, z);
        m.box(CAPSULE, x - w, y - r, z, x + w, y + r, z + 0.24).only("south").turn("z", 45, x, y, z);
        m.box(BAG_EDGE, 5.4, 1.8, 7.5, 6.6, 3, 8.5);
        m.box(BLUE, 5.3, 1.2, 7.4, 6.7, 1.9, 8.6);
        m.box(tube, 9.2, 0.8, 7.6, 10, 3, 8.4);
        m.box(tube, 10, 0.8, 7.6, 15, 1.6, 8.4);
        m.box(tube, 14.2, 1.6, 7.6, 15, 7.6, 8.4);
        m.box(BLUE, 13.8, 7.6, 7.2, 15.4, 9.4, 8.8);
        m.gui(18, -28, 0, 0.98, -0.3, 0).hand(0, -20, 0, 0.36);
    }

    private static Model add(List<Model> all, String name) {
        Model model = new Model(name);
        all.add(model);
        return model;
    }

    // Textures

    private static double[] size(Box box, String face) {
        double x = box.to[0] - box.from[0], y = box.to[1] - box.from[1], z = box.to[2] - box.from[2];
        return switch (face) {
            case "north", "south" -> new double[]{x, y};
            case "east", "west" -> new double[]{z, y};
            default -> new double[]{x, z};
        };
    }

    private static Patch patch(Box box, String face) {
        double[] size = size(box, face);
        return new Patch(box.material, box.drawings.get(face), (int) Math.ceil(size[0] - 1e-6), (int) Math.ceil(size[1] - 1e-6));
    }

    /** Places all patches on the sheet. Plain faces may use a corner of a larger patch of the same material. */
    private static List<Spot> pack(Model model) {
        List<Patch> wanted = new ArrayList<>();
        for (Box box : model.boxes) {
            for (String face : box.faces.split(" ")) {
                Patch patch = patch(box, face);
                if (wanted.stream().noneMatch(p -> same(p, patch))) {
                    wanted.add(patch);
                }
            }
        }
        wanted.sort(Comparator.comparingInt((Patch p) -> p.drawing == null ? 1 : 0).thenComparingInt(p -> -p.height * 100 - p.width));
        // Every face with an own patch looks best. Small ones share first when there is no room.
        for (int smallest = 0; smallest < 400; smallest += 4) {
            List<Spot> placed = new ArrayList<>();
            boolean[][] taken = new boolean[SIZE][SIZE];
            boolean good = true;
            for (Patch patch : wanted) {
                if (patch.drawing == null && patch.width * patch.height < smallest && find(placed, patch) != null) {
                    continue;
                }
                good &= place(placed, taken, patch) || patch.drawing == null && find(placed, patch) != null;
            }
            if (good) {
                return placed;
            }
        }
        throw new IllegalStateException(model.name + " needs a larger texture");
    }

    private static boolean same(Patch a, Patch b) {
        return a.material == b.material && Arrays.equals(a.drawing, b.drawing) && a.width == b.width && a.height == b.height;
    }

    private static Spot find(List<Spot> placed, Patch patch) {
        Spot best = null;
        for (Spot spot : placed) {
            Patch p = spot.patch;
            if (same(p, patch)) {
                return spot;
            }
            if (patch.drawing == null && p.drawing == null && p.material == patch.material && p.width >= patch.width
                    && p.height >= patch.height
                    && (best == null || p.width * p.height < best.patch.width * best.patch.height)) {
                best = spot;
            }
        }
        return best;
    }

    private static boolean place(List<Spot> placed, boolean[][] taken, Patch patch) {
        for (int y = 0; y + patch.height <= SIZE; y++) {
            next:
            for (int x = 0; x + patch.width <= SIZE; x++) {
                for (int i = 0; i < patch.width * patch.height; i++) {
                    if (taken[y + i / patch.width][x + i % patch.width]) {
                        continue next;
                    }
                }
                for (int i = 0; i < patch.width * patch.height; i++) {
                    taken[y + i / patch.width][x + i % patch.width] = true;
                }
                placed.add(new Spot(patch, x, y));
                return true;
            }
        }
        return false;
    }

    private static int mix(int a, int b, double share) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= (int) Math.round((a >> shift & 255) + ((b >> shift & 255) - (a >> shift & 255)) * share) << shift;
        }
        return out;
    }

    static int shade(int colour, double by) {
        return mix(colour, by > 1 ? 0xF4EEDC : 0x14110D, Math.min(1, Math.abs(by - 1)));
    }

    private static void paint(BufferedImage image, Spot spot, String model) {
        Patch p = spot.patch;
        Material m = p.material;
        int w = p.width, h = p.height;
        Random random = new Random((model + m.name + w + "x" + h).hashCode());
        // A few soft spots of dirt or blood.
        double[][] spots = new double[1 + w * h / 40][];
        for (int i = 0; i < spots.length; i++) {
            spots[i] = new double[]{random.nextDouble() * w, random.nextDouble() * h, 0.8 + random.nextDouble() * 1.8};
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int colour = m.base;
                double by = 1 + (random.nextDouble() - 0.5) * 0.09;
                switch (m.look) {
                    case CLOTH -> by += (x + y) % 2 == 0 ? 0.05 : -0.05;
                    case GAUZE -> by += (y % 3 == 2 ? -0.13 : 0) + (x % 2 == 0 ? 0.04 : -0.02);
                    case PLAID -> {
                        boolean across = y % 5 < 2, down = x % 5 < 2;
                        colour = mix(colour, m.name.equals("plaid") ? m.second : 0x4C5258, across && down ? 0.95 : across || down
                                ? 0.45 : 0);
                    }
                    case SILK -> by += y % 3 == 0 ? -0.24 : y % 3 == 1 ? 0.15 : 0;
                    case STRIPES -> colour = x % 6 == 4 || x % 6 == 5 ? m.second : colour;
                    case FUR -> by += (random.nextDouble() - 0.5) * 0.26;
                    case WOOD -> by += ((x * 7 + (y / 5) * 3) % 4 - 1.5) * 0.07;
                    case METAL -> by += w >= h ? (y == 0 ? 0.25 : 0) : x == 0 ? 0.25 : x == w - 1 ? -0.18 : 0;
                    case GLOSS -> by += x == Math.min(1, w - 1) && h > 2 && y > 0 && y < h - 1 ? 0.28 : 0;
                    case FLUID -> colour = y < Math.max(1, h / 5) ? m.second : y == h / 5 ? shade(m.base, 1.22) : colour;
                    default -> {
                    }
                }
                // Worn edges: the light comes from above, so the upper edge is bright and the lower one dark.
                if (w > 2 && h > 2) {
                    by += y == 0 ? 0.12 : y == h - 1 ? -0.14 : 0;
                    by += x == 0 ? 0.04 : x == w - 1 ? -0.05 : 0;
                }
                colour = shade(colour, by);
                if (m.look == Look.TIN && (x == 0 || y == 0 || x == w - 1 || y == h - 1) && random.nextInt(5) == 0) {
                    colour = 0x8D8A83;
                }
                for (double[] s : spots) {
                    double near = 1 - Math.hypot(x + 0.5 - s[0], y + 0.5 - s[1]) / s[2];
                    if (near > 0) {
                        colour = mix(colour, m.look == Look.STRIPES || m.look == Look.PLAID && m.name.equals("plaid") ? 0x4A4438
                                : m.second, Math.min(0.75, m.stain * (0.4 + near)));
                    }
                }
                if (p.drawing != null) {
                    int dx = x - (w - p.drawing[0].length()) / 2, dy = y - (h - p.drawing.length) / 2;
                    if (dy >= 0 && dy < p.drawing.length && dx >= 0 && dx < p.drawing[dy].length() && p.drawing[dy].charAt(dx) != '.') {
                        colour = shade(INK.get(p.drawing[dy].charAt(dx)), 1 + (random.nextDouble() - 0.5) * 0.12);
                    }
                }
                image.setRGB(spot.x + x, spot.y + y, 0xFF000000 | colour);
            }
        }
    }

    // Files

    private static String number(double value) {
        String text = String.format(Locale.ROOT, "%.3f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
        return text.equals("-0") ? "0" : text;
    }

    private static String numbers(double... values) {
        StringBuilder out = new StringBuilder("[");
        for (double value : values) {
            out.append(out.length() > 1 ? ", " : "").append(number(value));
        }
        return out.append("]").toString();
    }

    private static String view(String name, double[] turn, double[] move, double scale) {
        return "    \"" + name + "\": {\"rotation\": " + numbers(turn) + ", \"translation\": " + numbers(move) + ", \"scale\": "
                + numbers(scale, scale, scale) + "}";
    }

    private static String json(Model m, List<Spot> spots) {
        StringBuilder out = new StringBuilder("{\n  \"gui_light\": \"side\",\n  \"textures\": {\"0\": \"tmoa_health:item/" + m.name
                + "\", \"particle\": \"tmoa_health:item/" + m.name
                + "\"},\n  \"display\": {\n");
        double s = m.handScale;
        out.append(String.join(",\n", view("gui", m.gui, m.guiMove, m.guiScale),
                view("firstperson_righthand", m.hand, new double[]{0.4, m.handUp, 0.8}, s),
                view("thirdperson_righthand", new double[]{75, 180, 0}, new double[]{0, 2.6, 0.6}, s * 1.05),
                view("ground", new double[]{0, 0, 0}, new double[]{0, 2, 0}, s),
                view("fixed", new double[]{0, 180, 0}, new double[]{0, 0, 0}, 0.8),
                view("head", new double[]{0, 180, 0}, new double[]{0, 13, 7}, 0.8)));
        out.append("\n  },\n  \"elements\": [\n");
        for (int i = 0; i < m.boxes.size(); i++) {
            Box box = m.boxes.get(i);
            out.append("    {\"from\": ").append(numbers(box.from)).append(", \"to\": ").append(numbers(box.to));
            if (box.axis != null) {
                out.append(", \"rotation\": {\"angle\": ").append(number(box.angle)).append(", \"axis\": \"").append(box.axis)
                        .append("\", \"origin\": ").append(numbers(box.origin)).append("}");
            }
            out.append(", \"faces\": {");
            List<String> faces = new ArrayList<>();
            for (String face : box.faces.split(" ")) {
                Spot spot = find(spots, patch(box, face));
                double[] size = size(box, face);
                double k = 16.0 / SIZE;
                faces.add("\"" + face + "\": {\"uv\": " + numbers(spot.x * k, spot.y * k, (spot.x + size[0]) * k,
                        (spot.y + size[1]) * k) + ", \"texture\": \"#0\"}");
            }
            out.append(String.join(", ", faces)).append("}}").append(i < m.boxes.size() - 1 ? ",\n" : "\n");
        }
        return out.append("  ]\n}\n").toString();
    }

    public static void main(String[] args) throws Exception {
        Path assets = Path.of(args[0]);
        for (Model model : models()) {
            List<Spot> spots = pack(model);
            BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
            for (Spot spot : spots) {
                paint(image, spot, model.name);
            }
            ImageIO.write(image, "png", assets.resolve("textures/item/" + model.name + ".png").toFile());
            Files.write(assets.resolve("models/item/" + model.name + ".json"), json(model, spots).getBytes(StandardCharsets.UTF_8));
        }
        OutfitArt.write(assets);
    }
}
