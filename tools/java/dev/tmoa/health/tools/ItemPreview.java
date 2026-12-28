package dev.tmoa.health.tools;

import dev.tmoa.health.ui.Outfit;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/** Pictures of the items: large, in a slot, in the hand and in the world, beside a potion and a bread of the game. */
final class ItemPreview {
    /** A window of 1280 by 720 has three real pixels per screen unit. */
    static final int WIDTH = 1280, HEIGHT = 720, SLOT = 48;

    private final Map<String, ModelPicture.Model> models = new LinkedHashMap<>();
    private final ModelPicture.Model potion, bread;
    private final Map<String, BufferedImage> sheets = new LinkedHashMap<>();

    ItemPreview(Path assets, Path jar) throws Exception {
        try (var found = Files.list(assets.resolve("models/item"))) {
            for (Path file : found.sorted().toList()) {
                String name = file.getFileName().toString().replace(".json", "");
                models.put(name, ModelPicture.load(assets, name));
            }
        }
        for (Outfit outfit : Outfit.ALL) {
            sheets.put(outfit.sheet(), ImageIO.read(assets.resolve("textures/models/armor/" + outfit.sheet() + ".png").toFile()));
        }
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            BufferedImage drink = vanilla(zip, "potion_overlay");
            for (int i = 0; i < 256; i++) {
                int c = drink.getRGB(i % 16, i / 16);
                drink.setRGB(i % 16, i / 16, c & 0xFF000000 | (c >> 16 & 255) * 0x38 / 255 << 16 | (c >> 8 & 255)
                        * 0x5D / 255 << 8 | (c & 255) * 0xC6 / 255);
            }
            potion = ModelPicture.sprite(drink, vanilla(zip, "potion"));
            bread = ModelPicture.sprite(vanilla(zip, "bread"));
        }
    }

    private static BufferedImage vanilla(ZipFile zip, String name) throws Exception {
        BufferedImage image = ImageIO.read(zip.getInputStream(zip.getEntry("assets/minecraft/textures/item/" + name + ".png"))),
                copy = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        copy.createGraphics().drawImage(image, 0, 0, null);
        return copy;
    }

    BufferedImage slot(String name, int size) {
        return ModelPicture.slot(models.get(name), size);
    }

    private Map<String, ModelPicture.Model> withVanilla() {
        Map<String, ModelPicture.Model> all = new LinkedHashMap<>();
        all.put("(potion)", potion);
        all.put("(bread)", bread);
        all.putAll(models);
        return all;
    }

    /** Every item from the front, from behind, and in slots of 48 and 32 real pixels. */
    BufferedImage sheet() {
        int columns = 5, high = 190, rows = (models.size() + columns - 1) / columns;
        BufferedImage out = new BufferedImage(columns * 330, rows * (high + 74), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(0x74777A));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        int i = 0;
        for (var entry : models.entrySet()) {
            int x = i % columns * 330, y = i / columns * (high + 74);
            for (int side = 0; side < 2; side++) {
                int size = side == 0 ? 190 : 136;
                ModelPicture.Target target = new ModelPicture.Target(size, size);
                double[] pose = ModelPicture.times(ModelPicture.turn('x', 25), ModelPicture.turn('y', side == 0 ? 35 : 215),
                        ModelPicture.scale(0.92, 0.92, 0.92), ModelPicture.move(-0.5, -0.5, -0.5),
                        ModelPicture.scale(1 / 16.0, 1 / 16.0, 1 / 16.0));
                ModelPicture.flat(target, entry.getValue(), pose, size, size / 2.0, size / 2.0);
                g.drawImage(target.image, x + (side == 0 ? 0 : 192), y + (side == 0 ? 0 : 27), null);
            }
            slotAt(g, entry.getValue(), x + 14, y + high + 2, 48);
            slotAt(g, entry.getValue(), x + 76, y + high + 18, 32);
            g.setColor(Color.WHITE);
            g.drawString(entry.getKey(), x + 124, y + high + 30);
            g.setColor(new Color(0x5C5F62));
            g.drawRect(x, y, 329, high + 73);
            i++;
        }
        return out;
    }

    private static void slotAt(Graphics2D g, ModelPicture.Model model, int x, int y, int size) {
        g.setColor(new Color(0x373737));
        g.fillRect(x - 3, y - 3, size + 6, size + 6);
        g.setColor(new Color(0x8B8B8B));
        g.fillRect(x, y, size + 3, size + 3);
        g.drawImage(ModelPicture.slot(model, size), x, y, null);
    }

    static void world(Graphics2D g, int width, int height) {
        for (int y = 0; y < height; y++) {
            double t = y / (double) height;
            g.setColor(t < 0.52 ? new Color((int) (112 + 70 * t), (int) (140 + 40 * t), 178) : new Color(92, 118, 66));
            g.fillRect(0, y, width, 1);
        }
    }

    /** One view through the eyes of a player with this item. */
    BufferedImage hand(String name) {
        return hand(withVanilla().get(name));
    }

    private static BufferedImage hand(ModelPicture.Model model) {
        ModelPicture.Target target = new ModelPicture.Target(WIDTH, HEIGHT);
        ModelPicture.hand(target, model);
        BufferedImage out = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        world(g, WIDTH, HEIGHT);
        g.drawImage(target.image, 0, 0, null);
        return out;
    }

    BufferedImage hands() {
        Map<String, ModelPicture.Model> all = withVanilla();
        int columns = 5, w = 384, h = 216;
        BufferedImage out = new BufferedImage(columns * w, (all.size() + columns - 1) / columns * h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int i = 0;
        for (var entry : all.entrySet()) {
            int x = i % columns * w, y = i / columns * h;
            g.drawImage(hand(entry.getValue()), x, y, w - 2, h - 2, null);
            g.setColor(Color.BLACK);
            g.drawString(entry.getKey(), x + 8, y + 16);
            i++;
        }
        return out;
    }

    /** On the ground, in an item frame and in the hand of another player. All in one scale. */
    BufferedImage places() {
        Map<String, ModelPicture.Model> all = withVanilla();
        int w = 150, h = 330, columns = 11, zoom = 110;
        BufferedImage out = new BufferedImage(columns * w, (all.size() + columns - 1) / columns * h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(0x9AA3A0));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        int i = 0;
        for (var entry : all.entrySet()) {
            int x = i % columns * w, y = i / columns * h;
            ModelPicture.Model model = entry.getValue();
            ModelPicture.Target ground = new ModelPicture.Target(w, 90), frame = new ModelPicture.Target(w, 100),
                    third = new ModelPicture.Target(w, 130);
            ModelPicture.flat(ground, model, ModelPicture.times(ModelPicture.turn('x', 20), ModelPicture.turn('y', 30),
                    ModelPicture.display(model, "ground")), zoom, w / 2.0, 60);
            // The frame looks at the item from behind and halves it.
            ModelPicture.flat(frame, model, ModelPicture.times(ModelPicture.turn('y', 180), ModelPicture.scale(0.5, 0.5, 0.5),
                    ModelPicture.display(model, "fixed")), zoom, w / 2.0, 50);
            // The right arm of a player seen from the front right, held a little forward as with every item.
            double[] arm = ModelPicture.times(ModelPicture.turn('x', 12), ModelPicture.turn('y', 145),
                    ModelPicture.scale(-0.9375, -0.9375, 0.9375), ModelPicture.turn('x', -18));
            ModelPicture.flat(third, ModelPicture.block(0xFFB88A6A, -3, -2, -2, 1, 10, 2),
                    ModelPicture.times(arm, ModelPicture.scale(1 / 16.0, 1 / 16.0, 1 / 16.0)), zoom, w / 2.0, 30);
            ModelPicture.flat(third, model, ModelPicture.times(arm, ModelPicture.turn('x', -90), ModelPicture.turn('y', 180),
                    ModelPicture.move(1 / 16.0, 0.125, -0.625),
                    ModelPicture.display(model, "thirdperson_righthand")), zoom, w / 2.0, 30);
            g.setColor(new Color(0x7C6A48));
            g.fillRect(x + w / 2 - 41, y + 99, 82, 82);
            g.setColor(new Color(0xB59B6C));
            g.fillRect(x + w / 2 - 34, y + 106, 68, 68);
            g.drawImage(ground.image, x, y, null);
            g.drawImage(frame.image, x, y + 90, null);
            g.drawImage(third.image, x, y + 195, null);
            g.setColor(Color.BLACK);
            g.drawString(entry.getKey(), x + 6, y + 12);
            i++;
        }
        return out;
    }

    /** Both sets on a player, from the front and from behind, and a mixture. */
    private BufferedImage worn() {
        int w = 300, h = 560;
        Outfit[][] sets = {{}, {Outfit.WINTER_HAT, Outfit.WINTER_COAT, Outfit.WINTER_TROUSERS, Outfit.WINTER_BOOTS}, null,
                {Outfit.HEAT_HOOD, Outfit.HEAT_JACKET, Outfit.HEAT_TROUSERS, Outfit.HEAT_BOOTS}, null,
                {Outfit.WINTER_HAT, Outfit.HEAT_JACKET, Outfit.WINTER_TROUSERS, Outfit.HEAT_BOOTS}};
        String[] names = {"without", "winter clothing", "from behind", "clothing against heat", "from behind", "mixed"};
        BufferedImage out = new BufferedImage(sets.length * w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(0x8E9794));
        g.fillRect(0, 0, out.getWidth(), h);
        for (int i = 0; i < sets.length; i++) {
            boolean behind = sets[i] == null;
            Outfit[] set = behind ? sets[i - 1] : sets[i];
            double[] pose = ModelPicture.times(ModelPicture.turn('x', 10), ModelPicture.turn('y', behind ? 150 : -28),
                    ModelPicture.scale(1 / 16.0, 1 / 16.0, 1 / 16.0));
            ModelPicture.Target target = new ModelPicture.Target(w, h);
            List<ModelPicture.Model> models =
                    new ArrayList<>(List.of(ModelPicture.block(0xFFB88A6A, -4, 0, -4, 4, 8, 4),
                    ModelPicture.block(0xFF4A3524, -4.2, 5.5, -4.2, 4.2, 8.2, 4.05),
                    ModelPicture.block(0xFF2E3A48, -3, 3, 4, -1, 4, 4.05), ModelPicture.block(0xFF2E3A48, 1, 3, 4, 3, 4, 4.05),
                    ModelPicture.block(0xFF4E6E78, -4, -12, -2, 4, 0, 2),
                    ModelPicture.block(0xFFB88A6A, -8, -12, -2, -4, 0, 2), ModelPicture.block(0xFFB88A6A, 4, -12, -2, 8, 0, 2),
                    ModelPicture.block(0xFF3B4258, -3.9, -24, -2, 3.9, -12, 2)));
            for (Outfit outfit : set) {
                models.add(ModelPicture.worn(outfit, sheets.get(outfit.sheet())));
            }
            for (ModelPicture.Model model : models) {
                ModelPicture.flat(target, model, pose, 230, w / 2.0, 160);
            }
            g.drawImage(target.image, i * w, 0, null);
            g.setColor(Color.BLACK);
            g.drawString(names[i], i * w + 10, 18);
        }
        return out;
    }

    /** Share of a 1280 by 720 window that the item covers in the hand, and its width and height there in pixels. */
    static double[] covers(ModelPicture.Model model) {
        ModelPicture.Target target = new ModelPicture.Target(WIDTH, HEIGHT);
        ModelPicture.hand(target, model);
        int x0 = WIDTH, x1 = 0, y0 = HEIGHT, y1 = 0, count = 0;
        for (int i = 0; i < WIDTH * HEIGHT; i++) {
            if (target.depth[i] > -1e8) {
                count++;
                x0 = Math.min(x0, i % WIDTH);
                x1 = Math.max(x1, i % WIDTH);
                y0 = Math.min(y0, i / WIDTH);
                y1 = Math.max(y1, i / WIDTH);
            }
        }
        return new double[]{count * 100.0 / WIDTH / HEIGHT, x1 - x0 + 1, y1 - y0 + 1};
    }

    String sizes() {
        StringBuilder out = new StringBuilder("| item | boxes | share of the window in the hand | pixels there |\n|---|---|---|---|\n");
        withVanilla().forEach((name, model) -> {
            double[] c = covers(model);
            out.append(String.format(Locale.ROOT, "| %s | %s | %.1f %% | %.0f x %.0f |%n", name,
                    model.boxes() == 0 ? "flat" : model.boxes(), c[0], c[1], c[2]).replace("\r", ""));
        });
        return out.toString();
    }

    void write(Path out) throws Exception {
        record Job(String name, java.util.function.Supplier<BufferedImage> work) {
        }
        List<Job> jobs = new ArrayList<>(List.of(new Job("items.png", this::sheet), new Job("items_in_hand.png", this::hands),
                new Job("items_in_world.png", this::places), new Job("clothes_worn.png", this::worn)));
        IntStream.range(0, jobs.size()).parallel().forEach(i -> {
            try {
                ImageIO.write(jobs.get(i).work.get(), "png", out.resolve(jobs.get(i).name).toFile());
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** Only the items, for quick work on them. Arguments: assets/tmoa_health, vanilla client jar, output folder. */
    public static void main(String[] args) throws Exception {
        ItemPreview items = new ItemPreview(Path.of(args[0]), Path.of(args[1]));
        Files.createDirectories(Path.of(args[2]));
        items.write(Path.of(args[2]));
        System.out.print(items.sizes());
    }
}
