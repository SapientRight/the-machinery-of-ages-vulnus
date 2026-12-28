package dev.tmoa.health.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * No red cross in the mod: it is a protected emblem, and a white cross on red looks too much like it. Crosses are green.
 * Looks for the shape in every texture, and for two crossing boxes in every item model. Usage: CrossCheck &lt;assets folder&gt;
 */
public final class CrossCheck {
    private enum Tone { RED, LIGHT, OTHER }

    private CrossCheck() {
    }

    public static void main(String[] args) throws IOException {
        proveItself();
        Path assets = Path.of(args[0]);
        List<String> found = new ArrayList<>();
        int textures = 0, models = 0;
        try (Stream<Path> files = Files.walk(assets)) {
            for (Path file : files.sorted().toList()) {
                if (file.toString().endsWith(".png")) {
                    textures++;
                    BufferedImage image = ImageIO.read(file.toFile());
                    if (drawn(image)) {
                        found.add(assets.relativize(file).toString());
                    }
                } else if (file.toString().endsWith(".json") && file.toString().contains("models")) {
                    JsonObject model = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                    if (model.has("elements")) {
                        models++;
                        BufferedImage image = ImageIO.read(assets.resolve("textures/item/"
                                + file.getFileName().toString().replace(".json", ".png")).toFile());
                        if (built(model.getAsJsonArray("elements"), image)) {
                            found.add(assets.relativize(file).toString());
                        }
                    }
                }
            }
        }
        if (!found.isEmpty() || textures == 0 || models == 0) {
            throw new AssertionError("a red cross, or a white one on red: " + found + " in " + textures + " textures and " + models
                    + " models");
        }
        System.out.println("no red cross in " + textures + " textures and " + models + " models");
    }

    private static Tone tone(int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        if ((rgb >>> 24) < 128) {
            return Tone.OTHER;
        }
        return r > 85 && r > 1.6 * g && r > 1.6 * b ? Tone.RED
                : Math.min(r, Math.min(g, b)) > 140 && Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < 60 ? Tone.LIGHT
                : Tone.OTHER;
    }

    private static boolean all(BufferedImage image, int x, int y, int w, int h, Tone tone) {
        for (int i = x; i < x + w; i++) {
            for (int j = y; j < y + h; j++) {
                if (tone(image.getRGB(i, j)) != tone) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Bars up to four pixels thick with four equal arms, and the other colour in all four corners. */
    private static boolean drawn(BufferedImage image) {
        for (int thick = 1; thick <= 4; thick++) {
            for (int arm = 1; arm <= 5; arm++) {
                int size = thick + 2 * arm, far = arm + thick;
                for (int x = 0; x + size <= image.getWidth(); x++) {
                    for (int y = 0; y + size <= image.getHeight(); y++) {
                        Tone cross = tone(image.getRGB(x + arm, y + arm));
                        if (cross == Tone.OTHER) {
                            continue;
                        }
                        Tone field = cross == Tone.RED ? Tone.LIGHT : Tone.RED;
                        if (all(image, x + arm, y, thick, size, cross) && all(image, x, y + arm, size, thick, cross)
                                && all(image, x, y, arm, arm, field)
                                && all(image, x + far, y, arm, arm, field) && all(image, x, y + far, arm, arm, field)
                                        && all(image, x + far, y + far, arm, arm, field)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    /** One visible side of a box, seen straight on. */
    private record Plate(double left, double low, double right, double high, double depth, boolean turned, Tone tone) {
        double middleX() {
            return (left + right) / 2;
        }

        double middleY() {
            return (low + high) / 2;
        }

        boolean sameMiddle(Plate other) {
            return Math.abs(middleX() - other.middleX()) < 0.6 && Math.abs(middleY() - other.middleY()) < 0.6;
        }
    }

    private static boolean built(JsonArray elements, BufferedImage image) {
        // For each side: the axis across, the axis upward, the axis towards the viewer and its direction.
        Object[][] sides = {{"south", 0, 1, 2, 1}, {"north", 0, 1, 2, -1}, {"east", 2, 1, 0, 1}, {"west", 2, 1, 0, -1},
                {"up", 0, 2, 1, 1}, {"down", 0, 2, 1, -1}};
        for (Object[] side : sides) {
            int across = (int) side[1], up = (int) side[2], deep = (int) side[3], way = (int) side[4];
            List<Plate> plates = new ArrayList<>();
            for (JsonElement each : elements) {
                JsonObject box = each.getAsJsonObject(), faces = box.getAsJsonObject("faces");
                if (!faces.has((String) side[0])) {
                    continue;
                }
                JsonArray from = box.getAsJsonArray("from"), to = box.getAsJsonArray("to"),
                        uv = faces.getAsJsonObject((String) side[0]).getAsJsonArray("uv");
                int u = (int) ((uv.get(0).getAsDouble() + uv.get(2).getAsDouble()) / 32 * image.getWidth()),
                        v = (int) ((uv.get(1).getAsDouble() + uv.get(3).getAsDouble()) / 32 * image.getHeight());
                boolean turned = box.has("rotation") && box.getAsJsonObject("rotation").get("angle").getAsDouble() != 0;
                plates.add(new Plate(from.get(across).getAsDouble(), from.get(up).getAsDouble(), to.get(across).getAsDouble(),
                        to.get(up).getAsDouble(),
                        way * (way > 0 ? to : from).get(deep).getAsDouble(), turned,
                        tone(image.getRGB(Math.min(u, image.getWidth() - 1), Math.min(v, image.getHeight() - 1)))));
            }
            for (Plate tall : plates) {
                for (Plate wide : plates) {
                    double w = tall.right - tall.left, h = wide.high - wide.low;
                    if (tall.turned || wide.turned || tall.tone != wide.tone || tall.tone == Tone.OTHER || !tall.sameMiddle(wide)
                            || Math.abs(tall.depth - wide.depth) > 0.5
                            || tall.high - tall.low < 1.6 * h || wide.right - wide.left < 1.6 * w || tall.high - tall.low < 1.6 * w
                            || wide.right - wide.left < 1.6 * h) {
                        continue;
                    }
                    // The same bars again, turned, make a round thing.
                    boolean round = plates.stream().anyMatch(p -> p.turned && p.tone == tall.tone && p.sameMiddle(tall));
                    Plate behind = plates.stream().filter(p -> !p.turned && p.depth < Math.min(tall.depth, wide.depth)
                            && p.left <= wide.left && p.right >= wide.right && p.low <= tall.low && p.high >= tall.high)
                            .max(java.util.Comparator.comparingDouble(Plate::depth)).orElse(null);
                    if (!round && behind != null && behind.tone != tall.tone
                            && (tall.tone == Tone.RED ? behind.tone == Tone.LIGHT : behind.tone == Tone.RED)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** A check that finds nothing is worth nothing until it has found something. */
    private static void proveItself() {
        int red = 0xFF9C3A30, white = 0xFFE2DED0, green = 0xFF4F7A52;
        int[][] tries = {{red, white, 1}, {white, red, 1}, {green, white, 0}, {white, green, 0}};
        for (int[] colours : tries) {
            BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            for (int i = 0; i < 256; i++) {
                int x = i % 16, y = i / 16;
                boolean in = x >= 7 && x <= 8 && y >= 5 && y <= 10 || y >= 7 && y <= 8 && x >= 5 && x <= 10;
                image.setRGB(x, y, in ? colours[0] : colours[1]);
            }
            BufferedImage sheet = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            for (int i = 0; i < 256; i++) {
                sheet.setRGB(i % 16, i / 16, i % 16 < 8 ? colours[0] : colours[1]);
            }
            JsonArray boxes = JsonParser.parseString("[{'from':[0,0,0],'to':[16,16,8],'faces':{'south':{'uv':[8,0,16,16]}}},"
                    + "{'from':[7,4,8],'to':[9,12,9],'faces':{'south':{'uv':[0,0,8,16]}}},"
                    + "{'from':[4,7,8],'to':[12,9,9],'faces':{'south':{'uv':[0,0,8,16]}}}]").getAsJsonArray();
            if (drawn(image) != (colours[2] == 1) || built(boxes, sheet) != (colours[2] == 1)) {
                throw new AssertionError("the search for red crosses does not work");
            }
        }
    }
}
