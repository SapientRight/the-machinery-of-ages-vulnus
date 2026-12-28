package dev.tmoa.health.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.tmoa.health.ui.Outfit;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Draws item models with the numbers of the game: its display settings, its lights, and for the hand its field of view and
 * the place it holds items at. It is our own small painter, so the game may differ in details.
 */
final class ModelPicture {
    /** Corners in the order top left, bottom left, bottom right, top right, seen from outside. */
    private record Face(double[][] corners, double[] uv, BufferedImage texture) {
    }

    record Model(List<Face> faces, JsonObject display, int boxes) {
    }

    /** A picture that knows how far away each pixel is. */
    static final class Target {
        final BufferedImage image;
        final double[] depth;

        Target(int width, int height) {
            image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            depth = new double[width * height];
            Arrays.fill(depth, -1e9);
        }
    }

    private ModelPicture() {
    }

    // Matrices of 4 by 4, row by row

    static double[] move(double x, double y, double z) {
        return new double[]{1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z, 0, 0, 0, 1};
    }

    static double[] scale(double x, double y, double z) {
        return new double[]{x, 0, 0, 0, 0, y, 0, 0, 0, 0, z, 0, 0, 0, 0, 1};
    }

    static double[] turn(char axis, double degrees) {
        double c = Math.cos(Math.toRadians(degrees)), s = Math.sin(Math.toRadians(degrees));
        return switch (axis) {
            case 'x' -> new double[]{1, 0, 0, 0, 0, c, -s, 0, 0, s, c, 0, 0, 0, 0, 1};
            case 'y' -> new double[]{c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0, 0, 0, 0, 1};
            default -> new double[]{c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1};
        };
    }

    static double[] times(double[]... all) {
        double[] out = all[0];
        for (int n = 1; n < all.length; n++) {
            double[] a = out, b = all[n];
            out = new double[16];
            for (int i = 0; i < 16; i++) {
                for (int k = 0; k < 4; k++) {
                    out[i] += a[i / 4 * 4 + k] * b[k * 4 + i % 4];
                }
            }
        }
        return out;
    }

    private static double[] apply(double[] m, double[] p, double w) {
        double[] out = new double[3];
        for (int i = 0; i < 3; i++) {
            out[i] = m[i * 4] * p[0] + m[i * 4 + 1] * p[1] + m[i * 4 + 2] * p[2] + m[i * 4 + 3] * w;
        }
        return out;
    }

    // Reading

    static Model load(Path assets, String name) throws Exception {
        JsonObject json = JsonParser.parseString(Files.readString(assets.resolve("models/item/" + name + ".json"))).getAsJsonObject();
        BufferedImage texture = ImageIO.read(assets.resolve("textures/item/" + name + ".png").toFile());
        List<Face> faces = new ArrayList<>();
        for (JsonElement element : json.getAsJsonArray("elements")) {
            JsonObject box = element.getAsJsonObject();
            double[] a = numbers(box, "from"), b = numbers(box, "to"), turn = null;
            if (box.has("rotation")) {
                JsonObject r = box.getAsJsonObject("rotation");
                double[] o = numbers(r, "origin");
                turn = times(move(o[0], o[1], o[2]), turn(r.get("axis").getAsString().charAt(0), r.get("angle").getAsDouble()),
                        move(-o[0], -o[1], -o[2]));
            }
            for (Map.Entry<String, JsonElement> face : box.getAsJsonObject("faces").entrySet()) {
                faces.add(new Face(corners(face.getKey(), a, b, turn), numbers(face.getValue().getAsJsonObject(), "uv"), texture));
            }
        }
        return new Model(faces, json.getAsJsonObject("display"), json.getAsJsonArray("elements").size());
    }

    private static double[][] corners(String face, double[] a, double[] b, double[] turn) {
        double[][] c = switch (face) {
            case "south" -> new double[][]{{a[0], b[1], b[2]}, {a[0], a[1], b[2]}, {b[0], a[1], b[2]}, {b[0], b[1], b[2]}};
            case "north" -> new double[][]{{b[0], b[1], a[2]}, {b[0], a[1], a[2]}, {a[0], a[1], a[2]}, {a[0], b[1], a[2]}};
            case "west" -> new double[][]{{a[0], b[1], a[2]}, {a[0], a[1], a[2]}, {a[0], a[1], b[2]}, {a[0], b[1], b[2]}};
            case "east" -> new double[][]{{b[0], b[1], b[2]}, {b[0], a[1], b[2]}, {b[0], a[1], a[2]}, {b[0], b[1], a[2]}};
            case "up" -> new double[][]{{a[0], b[1], a[2]}, {a[0], b[1], b[2]}, {b[0], b[1], b[2]}, {b[0], b[1], a[2]}};
            default -> new double[][]{{a[0], a[1], b[2]}, {a[0], a[1], a[2]}, {b[0], a[1], a[2]}, {b[0], a[1], b[2]}};
        };
        if (turn != null) {
            for (int i = 0; i < 4; i++) {
                c[i] = apply(turn, c[i], 1);
            }
        }
        return c;
    }

    /** A flat item of the game, one box per pixel, with its own display settings. Only for comparing sizes. */
    static Model sprite(BufferedImage... layers) {
        List<Face> faces = new ArrayList<>();
        BufferedImage picture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (BufferedImage layer : layers) {
            picture.createGraphics().drawImage(layer, 0, 0, null);
        }
        for (int i = 0; i < 256; i++) {
            int x = i % 16, y = i / 16;
            if (picture.getRGB(x, y) >>> 24 > 25) {
                for (String face : new String[]{"south", "north", "west", "east", "up", "down"}) {
                    faces.add(new Face(corners(face, new double[]{x, 15 - y, 7.5}, new double[]{x + 1, 16 - y, 8.5}, null),
                            new double[]{x + 0.1, y + 0.1, x + 0.9, y + 0.9}, picture));
                }
            }
        }
        JsonObject display = JsonParser.parseString("""
                {"gui": {"rotation": [0,0,0], "translation": [0,0,0], "scale": [1,1,1]},
                "ground": {"rotation": [0,0,0], "translation": [0,2,0], "scale": [0.5,0.5,0.5]},
                "thirdperson_righthand": {"rotation": [0,0,0], "translation": [0,3,1], "scale": [0.55,0.55,0.55]},
                "firstperson_righthand": {"rotation": [0,-90,25], "translation": [1.13,3.2,1.13], "scale": [0.68,0.68,0.68]},
                "fixed": {"rotation": [0,180,0], "translation": [0,0,0], "scale": [1,1,1]}}""").getAsJsonObject();
        return new Model(faces, display, 0);
    }

    /** A piece of clothing as it is worn: y up, the front towards +z, the soles at -24. The sheet is read like the game does. */
    static Model worn(Outfit outfit, BufferedImage sheet) {
        List<Face> faces = new ArrayList<>();
        double k = 16.0 / Outfit.SHEET;
        for (Outfit.Box b : outfit.boxes) {
            double g = b.grow(), x = b.limb().x + b.x(), y = b.limb().y + b.y(), z = b.z();
            double[] from = {x - g, -(y + b.h() + g), -(z + b.d() + g)}, to = {x + b.w() + g, -(y - g), -(z - g)};
            int u = b.u(), v = b.v(), w = b.w(), h = b.h(), d = b.d();
            int[][] spots = {{u + d, v + d, w, h}, {u + 2 * d + w, v + d, w, h}, {u, v + d, d, h}, {u + d + w, v + d, d, h},
                    {u + d, v, w, d}, {u + d + w, v, w, d}};
            String[] names = {"south", "north", "west", "east", "up", "down"};
            for (int i = 0; i < 6; i++) {
                int[] s = spots[i];
                faces.add(new Face(corners(names[i], from, to, null),
                        new double[]{s[0] * k, s[1] * k, (s[0] + s[2]) * k, (s[1] + s[3]) * k}, sheet));
            }
        }
        return new Model(faces, new JsonObject(), outfit.boxes.size());
    }

    /** A plain box in one colour, for the arm of a player. */
    static Model block(int colour, double x0, double y0, double z0, double x1, double y1, double z1) {
        BufferedImage picture = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        picture.setRGB(0, 0, colour);
        List<Face> faces = new ArrayList<>();
        for (String face : new String[]{"south", "north", "west", "east", "up", "down"}) {
            faces.add(new Face(corners(face, new double[]{x0, y0, z0}, new double[]{x1, y1, z1}, null), new double[]{0, 0, 16, 16},
                    picture));
        }
        return new Model(faces, new JsonObject(), 1);
    }

    /** What the game does with a model for this view: from model pixels to blocks around the middle. */
    static double[] display(Model model, String view) {
        JsonObject json = model.display.getAsJsonObject(view);
        double[] turn = numbers(json, "rotation"), move = numbers(json, "translation"), size = numbers(json, "scale");
        return times(move(move[0] / 16, move[1] / 16, move[2] / 16), turn('x', turn[0]), turn('y', turn[1]), turn('z', turn[2]),
                scale(size[0], size[1], size[2]), move(-0.5, -0.5, -0.5),
                scale(1 / 16.0, 1 / 16.0, 1 / 16.0));
    }

    // Drawing

    private static final double[][] LEVEL = {unit(0.2, 1, -0.7), unit(-0.2, 1, 0.7)}, SLOT = new double[2][];

    static {
        double[] m = times(scale(1, -1, 1), turn('y', Math.toDegrees(1.0821041)), turn('x', Math.toDegrees(3.2375858)),
                turn('y', -22.5), turn('x', 135));
        for (int i = 0; i < 2; i++) {
            SLOT[i] = apply(m, LEVEL[i], 0);
        }
    }

    private static double[] unit(double x, double y, double z) {
        double length = Math.sqrt(x * x + y * y + z * z);
        return new double[]{x / length, y / length, z / length};
    }

    /** The item in a slot of this many real pixels. */
    static BufferedImage slot(Model model, int size) {
        Target target = new Target(size, size);
        draw(target, model, display(model, "gui"), size, size / 2.0, size / 2.0, 0, true);
        return target.image;
    }

    /** Straight on, without perspective. */
    static void flat(Target target, Model model, double[] pose, double pixelsPerBlock, double middleX, double middleY) {
        draw(target, model, pose, pixelsPerBlock, middleX, middleY, 0, false);
    }

    /** In the right hand of the player, as large as in the game at rest. */
    static void hand(Target target, Model model) {
        int width = target.image.getWidth(), height = target.image.getHeight();
        draw(target, model, times(move(0.56, -0.52, -0.72), display(model, "firstperson_righthand")),
                height / 2.0 / Math.tan(Math.toRadians(35)), width / 2.0, height / 2.0, 1, false);
    }

    private static void draw(Target target, Model model, double[] pose, double zoom, double middleX, double middleY,
            double perspective, boolean slot) {
        for (Face face : model.faces) {
            double[][] seen = new double[4][];
            for (int i = 0; i < 4; i++) {
                seen[i] = apply(pose, face.corners[i], 1);
            }
            double[] a = sub(seen[1], seen[0]), b = sub(seen[2], seen[0]);
            double[] n = unit(a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]);
            double[][] lights = slot ? SLOT : LEVEL;
            double[] lit = slot ? new double[]{n[0], -n[1], n[2]} : n;
            double light = Math.min(1, 0.4 + 0.6 * (Math.max(0, dot(lit, lights[0])) + Math.max(0, dot(lit, lights[1]))));
            double[][] p = new double[4][];
            for (int i = 0; i < 4; i++) {
                double w = perspective > 0 ? 1 / Math.max(0.05, -seen[i][2]) : 1;
                p[i] = new double[]{middleX + seen[i][0] * zoom * w, middleY - seen[i][1] * zoom * w, w, seen[i][2]};
            }
            double[] u = {face.uv[0], face.uv[0], face.uv[2], face.uv[2]}, v = {face.uv[1], face.uv[3], face.uv[3], face.uv[1]};
            triangle(target, face.texture, p, u, v, 0, 1, 2, light);
            triangle(target, face.texture, p, u, v, 0, 2, 3, light);
        }
    }

    private static void triangle(Target target, BufferedImage texture, double[][] p, double[] u, double[] v, int a, int b, int c,
            double light) {
        double area = (p[b][0] - p[a][0]) * (p[c][1] - p[a][1]) - (p[b][1] - p[a][1]) * (p[c][0] - p[a][0]);
        if (area >= -1e-9) {
            // Seen from behind.
            return;
        }
        int width = target.image.getWidth(), height = target.image.getHeight();
        int x0 = (int) Math.max(0, Math.floor(Math.min(p[a][0], Math.min(p[b][0], p[c][0])))),
                x1 = (int) Math.min(width - 1, Math.max(p[a][0], Math.max(p[b][0], p[c][0])));
        int y0 = (int) Math.max(0, Math.floor(Math.min(p[a][1], Math.min(p[b][1], p[c][1])))),
                y1 = (int) Math.min(height - 1, Math.max(p[a][1], Math.max(p[b][1], p[c][1])));
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                double px = x + 0.5, py = y + 0.5;
                double kb = ((px - p[a][0]) * (p[c][1] - p[a][1]) - (py - p[a][1]) * (p[c][0] - p[a][0])) / area;
                double kc = ((p[b][0] - p[a][0]) * (py - p[a][1]) - (p[b][1] - p[a][1]) * (px - p[a][0])) / area, ka = 1 - kb - kc;
                if (ka < -1e-9 || kb < -1e-9 || kc < -1e-9) {
                    continue;
                }
                double wa = ka * p[a][2], wb = kb * p[b][2], wc = kc * p[c][2], w = wa + wb + wc;
                double z = (wa * p[a][3] + wb * p[b][3] + wc * p[c][3]) / w;
                int at = y * width + x;
                if (z <= target.depth[at]) {
                    continue;
                }
                int tx = clamp((wa * u[a] + wb * u[b] + wc * u[c]) / w / 16 * texture.getWidth(), texture.getWidth());
                int ty = clamp((wa * v[a] + wb * v[b] + wc * v[c]) / w / 16 * texture.getHeight(), texture.getHeight());
                int colour = texture.getRGB(tx, ty);
                if (colour >>> 24 > 25) {
                    target.depth[at] = z;
                    target.image.setRGB(x, y, 0xFF000000 | (int) ((colour >> 16 & 255) * light) << 16 | (int) ((colour >> 8 & 255)
                            * light) << 8 | (int) ((colour & 255) * light));
                }
            }
        }
    }

    private static int clamp(double value, int size) {
        return (int) Math.max(0, Math.min(size - 1, value));
    }

    private static double[] sub(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] numbers(JsonObject json, String key) {
        JsonArray array = json.getAsJsonArray(key);
        double[] out = new double[array.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = array.get(i).getAsDouble();
        }
        return out;
    }
}
