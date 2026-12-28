package dev.tmoa.health.tools;

import dev.tmoa.health.ui.Outfit;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.TreeMap;
import java.util.Map;
import javax.imageio.ImageIO;

/** Paints the clothes as they are worn. The colours are also those of the item models in {@link ItemArt}. */
final class OutfitArt {
    private OutfitArt() {
    }

    static int colour(Outfit.Stuff stuff) {
        return switch (stuff) {
            case COAT -> 0x59604A;
            case QUILT -> 0x4B4A46;
            case FUR -> 0xC9BCA0;
            case LEATHER -> 0x6B4A2F;
            case DARK -> 0x3A3830;
            case HORN -> 0xB99F6C;
            case RUBBER -> 0x2E2C29;
            case CANVAS -> 0xB5A27C;
            case FOIL -> 0xB4B8B7;
            case STRAP -> 0x7A4F2C;
            case GLASS -> 0x5A3A1C;
        };
    }

    /** One side of a box, w by h pixels. */
    private static void side(BufferedImage image, Outfit.Stuff stuff, int x0, int y0, int w, int h, double light, Random random) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double by = light + (random.nextDouble() - 0.5) * 0.08;
                switch (stuff) {
                    // Soft folds in heavy cloth.
                    case COAT, CANVAS -> by += ((x + y) % 2 == 0 ? 0.025 : -0.025) + 0.05 * Math.sin(x * 1.3 + y * 0.5)
                            + (h > 6 && y % 5 == 4 ? -0.05 : 0);
                    // Seams across, puffed between.
                    case QUILT -> by += y % 3 == 2 ? -0.16 : y % 3 == 0 ? 0.08 : 0;
                    case FUR -> by += (random.nextDouble() - 0.5) * 0.24 + (y == h - 1 && h > 1 ? -0.14 : 0);
                    case LEATHER, STRAP -> by += random.nextInt(9) == 0 ? 0.12 : 0;
                    // Creased metal cloth.
                    case FOIL -> by += (x * 3 + y * 2) % 5 == 0 ? 0.14 : (x + 2 * y) % 7 == 0 ? -0.14 : 0;
                    case GLASS -> by += x + y == 2 || x + y == 3 ? 0.35 : 0;
                    default -> {
                    }
                }
                if (w > 2 && h > 2) {
                    by += (y == 0 ? 0.07 : y == h - 1 ? -0.1 : 0) + (x == 0 || x == w - 1 ? -0.06 : 0);
                }
                image.setRGB(x0 + x, y0 + y, 0xFF000000 | ItemArt.shade(colour(stuff), by));
            }
        }
    }

    static void write(Path assets) throws Exception {
        Path folder = assets.resolve("textures/models/armor");
        Files.createDirectories(folder);
        Map<String, BufferedImage> sheets = new TreeMap<>();
        for (Outfit outfit : Outfit.ALL) {
            BufferedImage image = sheets.computeIfAbsent(outfit.sheet(),
                    name -> new BufferedImage(Outfit.SHEET, Outfit.SHEET, BufferedImage.TYPE_INT_ARGB));
            List<Outfit.Box> boxes = outfit.boxes;
            for (int i = 0; i < boxes.size(); i++) {
                Outfit.Box b = boxes.get(i);
                Random random = new Random((outfit.id + i).hashCode());
                // Above, below, then right, front, left and back in one row.
                side(image, b.stuff(), b.u() + b.d(), b.v(), b.w(), b.d(), 1.06, random);
                side(image, b.stuff(), b.u() + b.d() + b.w(), b.v(), b.w(), b.d(), 0.82, random);
                side(image, b.stuff(), b.u(), b.v() + b.d(), b.d(), b.h(), 0.96, random);
                side(image, b.stuff(), b.u() + b.d(), b.v() + b.d(), b.w(), b.h(), 1, random);
                side(image, b.stuff(), b.u() + b.d() + b.w(), b.v() + b.d(), b.d(), b.h(), 0.96, random);
                side(image, b.stuff(), b.u() + 2 * b.d() + b.w(), b.v() + b.d(), b.w(), b.h(), 0.98, random);
            }
        }
        for (var sheet : sheets.entrySet()) {
            ImageIO.write(sheet.getValue(), "png", folder.resolve(sheet.getKey() + ".png").toFile());
        }
    }
}
