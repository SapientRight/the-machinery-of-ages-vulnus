package dev.tmoa.health.tools;

import com.google.gson.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * Measures the names of the settings with the font of the game. The settings screen gives a name 150 pixels and cuts the rest,
 * which no other check can see. Arguments: a jar with the pictures of the game, then the language files.
 */
public final class NameWidth {
    private static final int ROOM = 150;
    private static final Map<Integer, Integer> WIDTHS = new HashMap<>(Map.of((int) ' ', 4));

    public static void main(String[] args) throws IOException {
        try (ZipFile game = new ZipFile(args[0])) {
            readFont(game);
        }
        int measured = 0, cut = 0;
        for (String file : List.of(args).subList(1, args.length)) {
            for (var entry : JsonParser.parseString(Files.readString(Path.of(file))).getAsJsonObject().entrySet()) {
                String key = entry.getKey(), name = entry.getValue().getAsString();
                // The names of the two files stand on wide buttons.
                if (!key.contains(".configuration.") || key.endsWith(".tooltip") || key.contains(".section.") || key.endsWith(".title")) {
                    continue;
                }
                measured++;
                int width = name.codePoints().map(NameWidth::width).sum();
                if (width > ROOM) {
                    cut++;
                    System.out.println("too wide: " + Path.of(file).getFileName() + " " + key.replaceAll(".*configuration\\.", "")
                            + " " + width + " " + name);
                }
            }
        }
        System.out.println(measured + " names of settings measured, " + cut + " cut off");
        System.exit(cut == 0 ? 0 : 1);
    }

    private static int width(int letter) {
        Integer width = WIDTHS.get(letter);
        if (width == null) {
            throw new IllegalStateException("no picture of the letter " + Character.toString(letter));
        }
        return width;
    }

    /** The first picture that has a letter wins, as in the game. */
    private static void readFont(ZipFile game) throws IOException {
        var font = "assets/minecraft/font/include/default.json";
        var reader = new InputStreamReader(game.getInputStream(game.getEntry(font)), "UTF-8");
        JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
        for (JsonElement element : json.getAsJsonArray("providers")) {
            JsonObject provider = element.getAsJsonObject();
            if (!provider.get("type").getAsString().equals("bitmap")) {
                continue;
            }
            String picture = "assets/minecraft/textures/" + provider.get("file").getAsString().replace("minecraft:", "");
            BufferedImage image = ImageIO.read(game.getInputStream(game.getEntry(picture)));
            JsonArray rows = provider.getAsJsonArray("chars");
            int high = image.getHeight() / rows.size();
            int wide = image.getWidth() / rows.get(0).getAsString().codePointCount(0, rows.get(0).getAsString().length());
            float scale = (provider.has("height") ? provider.get("height").getAsInt() : 8) / (float) high;
            for (int row = 0; row < rows.size(); row++) {
                int[] letters = rows.get(row).getAsString().codePoints().toArray();
                for (int column = 0; column < letters.length; column++) {
                    int drawn = drawnWidth(image, column * wide, row * high, wide, high);
                    WIDTHS.putIfAbsent(letters[column], (int) (0.5 + drawn * scale) + 1);
                }
            }
        }
    }

    private static int drawnWidth(BufferedImage image, int left, int top, int wide, int high) {
        for (int x = wide - 1; x >= 0; x--) {
            for (int y = 0; y < high; y++) {
                if (image.getRGB(left + x, top + y) >>> 24 != 0) {
                    return x + 1;
                }
            }
        }
        return 0;
    }
}
