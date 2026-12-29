package dev.tmoa.health.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Dressing;
import dev.tmoa.health.rules.Illnesses;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Treatment;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;
import dev.tmoa.health.rules.WoundType;
import dev.tmoa.health.ui.Canvas;
import dev.tmoa.health.ui.EffectRow;
import dev.tmoa.health.ui.HealthView;
import dev.tmoa.health.ui.Sight;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * Pictures of the health screen, the items and the view of a player without the game. The layout code is the one the game
 * runs; only the drawing below it differs. The letters come from the installed game and are not part of the mod.
 * Arguments: assets/tmoa_health, vanilla client jar, output folder.
 */
public final class Preview {
    private static final int ZOOM = 3;

    private record Glyph(BufferedImage image, int x, int y, int width, int height, int ascent, int advance) {
    }

    private static final Map<Integer, Glyph> GLYPHS = new HashMap<>();
    private static Path assets;
    private static ItemPreview items;

    /** Draws like GuiGraphics, at ZOOM real pixels per screen unit. */
    static final class Picture implements Canvas {
        final BufferedImage image;
        final Graphics2D graphics;
        final JsonObject lang;

        Picture(int width, int height, JsonObject lang) {
            image = new BufferedImage(width * ZOOM, height * ZOOM, BufferedImage.TYPE_INT_ARGB);
            graphics = image.createGraphics();
            this.lang = lang;
        }

        @Override
        public void fill(int x0, int y0, int x1, int y1, int colour) {
            graphics.setColor(new Color(colour, true));
            graphics.fillRect(x0 * ZOOM, y0 * ZOOM, (x1 - x0) * ZOOM, (y1 - y0) * ZOOM);
        }

        @Override
        public void text(String text, int x, int y, int colour) {
            write(text, x, y, colour);
        }

        private void write(String text, int x, int y, int colour) {
            Rectangle clip = graphics.getClipBounds();
            for (int code : text.codePoints().toArray()) {
                Glyph g = GLYPHS.get(code);
                if (g == null) {
                    if (code != ' ') {
                        throw new IllegalStateException("No letter for " + Character.toString(code));
                    }
                    x += 4;
                    continue;
                }
                for (int gy = 0; gy < g.height; gy++) {
                    for (int gx = 0; gx < g.width; gx++) {
                        int px = (x + gx) * ZOOM, py = (y + 7 - g.ascent + gy) * ZOOM;
                        if (g.image.getRGB(g.x + gx, g.y + gy) >>> 24 > 128 && (clip == null || clip.contains(px, py))) {
                            graphics.setColor(new Color(colour, true));
                            graphics.fillRect(px, py, ZOOM, ZOOM);
                        }
                    }
                }
                x += g.advance;
            }
        }

        @Override
        public int width(String text) {
            return text.codePoints().map(code -> GLYPHS.containsKey(code) ? GLYPHS.get(code).advance : 4).sum();
        }

        @Override
        public void item(String id, int x, int y) {
            graphics.drawImage(items.slot(id, 16 * ZOOM), x * ZOOM, y * ZOOM, null);
        }

        @Override
        public String tr(String key, Object... values) {
            if (!lang.has(key)) {
                throw new IllegalStateException("No text for " + key);
            }
            return String.format(lang.get(key).getAsString(), values);
        }
    }

    public static void main(String[] args) throws Exception {
        assets = Path.of(args[0]);
        Path jar = Path.of(args[1]), out = Path.of(args[2]);
        Files.createDirectories(out);
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            fonts(zip, "assets/minecraft/font/include/default.json");
        }
        items = new ItemPreview(assets, jar);
        JsonObject en = lang("en_us"), tr = lang("tr_tr"), ru = lang("ru_ru");
        // A window of 1280 by 720 has 427 by 240 units.
        save(out, "screen_wounded_tr.png", screen(tr, wounded(), 0.46, null, null, null, 427, 240, 0, 0));
        save(out, "screen_leg_tr.png", screen(tr, wounded(), 0.46, null, Part.RIGHT_LEG, null, 427, 240, 250, 190));
        Body cut = new Body();
        cut.add(new Wound(Part.LEFT_ARM, WoundType.LACERATION));
        save(out, "screen_alcohol_wipe_tr.png", screen(tr, cut, 0.8, null, null, null, 427, 240, 250, 133));
        save(out, "play_with_alcohol_wipe.png", items.hand("alcohol_wipe"));
        Body after = new Body();
        Wound over = after.add(new Wound(Part.LEFT_ARM, WoundType.LACERATION));
        over.dressing = Dressing.BANDAGE;
        after.wounds.clear();
        after.leave(over);
        save(out, "screen_dressing_left_tr.png", screen(tr, after, 1, null, null, null, 427, 240, 250, 97));
        save(out, "screen_healthy_tr.png", screen(tr, new Body(), 1, null, null, null, 427, 240, 0, 0));
        save(out, "screen_patient_en.png", screen(en, wounded(), 0.46, "Alex", Part.LEFT_ARM, Treatment.SUTURE_KIT, 427, 240, 0, 0));
        save(out, "screen_small_ru.png", screen(ru, wounded(), 0.46, null, Part.RIGHT_LEG, null, 320, 240, 0, 0));
        for (int stage = 1; stage <= 3; stage++) {
            save(out, "screen_hypothermia_" + stage + "_tr.png",
                    screen(tr, ill(Illnesses.Kind.HYPOTHERMIA, stage, -0.8), stage == 3 ? 0.72 : 0.95, null, null, null, 427, 240, 0, 0));
        }
        // The first signs, before anything is lost.
        Body chilly = new Body(), warm = new Body();
        chilly.heat = -0.3;
        warm.heat = 0.3;
        chilly.ill.feel(chilly, new Tuning());
        warm.ill.feel(warm, new Tuning());
        save(out, "screen_first_cold_tr.png", screen(tr, chilly, 1, null, null, null, 427, 240, 0, 0));
        save(out, "screen_first_heat_tr.png", screen(tr, warm, 1, null, null, null, 427, 240, 0, 0));
        save(out, "screen_cold_tr.png", screen(tr, ill(Illnesses.Kind.COLD, 1, 0), 1, null, null, null, 427, 240, 250, 62));
        save(out, "screen_ill_small_ru.png", screen(ru, sick(), 0.6, null, null, null, 320, 240, 0, 0));
        save(out, "screen_ill_en.png", screen(en, sick(), 0.6, null, null, null, 427, 240, 0, 0));
        for (JsonObject lang : List.of(en, tr, ru)) {
            lengths(lang);
        }
        save(out, "play_with_bandage.png", items.hand("bandage"));
        save(out, "play_bleeding_120s_left.png", bleeding(tr, 120));
        save(out, "play_bleeding_60s_left.png", bleeding(tr, 60));
        save(out, "play_bleeding_23s_left.png", bleeding(tr, 23));
        save(out, "play_bleeding_8s_left.png", bleeding(tr, 8));
        for (int stage = 1; stage <= 2; stage++) {
            save(out, "play_icon_" + (stage == 1 ? "cold" : "pneumonia") + ".png", icons(tr, jar, stage));
        }
        items.write(out);
    }

    /** The icon of an illness beside a good and a bad effect of the game. */
    private static BufferedImage icons(JsonObject lang, Path jar, int stage) throws Exception {
        Picture picture = new Picture(427, 240, lang);
        world(picture, 427, 240);
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            BufferedImage frame = texture(zip, "gui/sprites/hud/effect_background");
            BufferedImage[] inside = {texture(zip, "mob_effect/regeneration"), texture(zip, "mob_effect/weakness"),
                    ImageIO.read(assets.resolve("textures/gui/sprites/" + EffectRow.Sign.COLD.picture(stage) + ".png").toFile())};
            int[][] places = {{427 - 25, 1}, {427 - 25, 27}, {EffectRow.x(427, 1, 0), EffectRow.y(false)}};
            for (int i = 0; i < 3; i++) {
                picture.graphics.drawImage(frame, places[i][0] * ZOOM, places[i][1] * ZOOM, 24 * ZOOM, 24 * ZOOM, null);
                picture.graphics.drawImage(inside[i], (places[i][0] + 3) * ZOOM, (places[i][1] + 3) * ZOOM, 18 * ZOOM, 18 * ZOOM, null);
            }
        }
        return picture.image;
    }

    private static BufferedImage texture(ZipFile game, String name) throws Exception {
        return ImageIO.read(game.getInputStream(game.getEntry("assets/minecraft/textures/" + name + ".png")));
    }

    /** What a player sees with this time left until death. The gradients are those of SightLayer. */
    private static BufferedImage bleeding(JsonObject lang, double seconds) {
        Picture picture = new Picture(427, 240, lang);
        picture.graphics.drawImage(items.hand("bandage"), 0, 0, null);
        double condition = 0.4, rate = condition / seconds, fade = Sight.fade(0.3, condition, rate);
        picture.fill(0, 0, 427, 240, (int) (255 * Sight.DARK * Sight.dark(condition, rate)) << 24 | 0x0A0303);
        picture.fill(0, 0, 427, 240, (int) (255 * Sight.GREY * fade) << 24 | 0x6A6A6A);
        for (int y = 0; y < 80; y++) {
            int edge = (int) (255 * Sight.EDGE * fade * (1 - y / 80.0)) << 24 | 0x140404;
            picture.fill(0, y, 427, y + 1, edge);
            picture.fill(0, 239 - y, 427, 240 - y, edge);
        }
        if (Sight.danger(0.3, condition, rate) > 0) {
            String text = lang.get("tmoa_health.message.blood_critical").getAsString();
            int x = (427 - picture.width(text)) / 2;
            picture.write(text, x + 1, 240 - 81, 0xFF382220);
            picture.write(text, x, 240 - 82, 0xFFE08A7C);
        }
        return picture.image;
    }

    private static JsonObject lang(String name) throws Exception {
        return JsonParser.parseString(Files.readString(assets.resolve("lang/" + name + ".json"))).getAsJsonObject();
    }

    private static void save(Path out, String name, BufferedImage image) throws Exception {
        // 427 units are one pixel more than the window has.
        ImageIO.write(image.getSubimage(0, 0, Math.min(image.getWidth(), ItemPreview.WIDTH), image.getHeight()), "png",
                out.resolve(name).toFile());
    }

    private static Body ill(Illnesses.Kind kind, int stage, double heat) {
        Body body = new Body();
        body.heat = heat;
        body.ill.set(kind, stage, new Tuning());
        return body;
    }

    private static Body sick() {
        Body body = ill(Illnesses.Kind.HEAT, 2, 0.9);
        body.ill.set(Illnesses.Kind.FOOD, 2, new Tuning());
        body.add(new Wound(Part.LEFT_ARM, WoundType.BITE)).infection = 0.3;
        return body;
    }

    /** Every line of an illness must fit on the smallest screen without being cut. */
    private static void lengths(JsonObject lang) {
        Picture picture = new Picture(1, 1, lang);
        for (String key : lang.keySet()) {
            int room = 312 - 130, width = picture.width(lang.get(key).getAsString());
            boolean line = key.startsWith("tmoa_health.illness.") && !key.endsWith(".about") && !key.endsWith(".virus");
            if (line && width > room - 7 || key.startsWith("tmoa_health.main.") && width > room) {
                System.out.println("too long by " + (width - room + 7) + ": " + key + " " + lang.get(key).getAsString());
            }
        }
    }

    static Body wounded() {
        Body body = new Body();
        body.bloodLoss = 0.35;
        body.heat = -0.35;
        body.ill.feel(body, new Tuning());
        Wound deep = body.add(new Wound(Part.LEFT_ARM, WoundType.DEEP));
        deep.dressing = Dressing.RAG;
        deep.dressingDirt = 0.6;
        Wound scratch = body.add(new Wound(Part.LEFT_ARM, WoundType.SCRATCH));
        scratch.heal = 0.55;
        Wound fracture = body.add(new Wound(Part.RIGHT_LEG, WoundType.FRACTURE));
        fracture.splinted = true;
        fracture.heal = 0.3;
        Wound bite = body.add(new Wound(Part.RIGHT_LEG, WoundType.BITE));
        bite.dressing = Dressing.BANDAGE;
        bite.heal = 0.4;
        bite.infection = 0.55;
        Wound laceration = body.add(new Wound(Part.CHEST, WoundType.LACERATION));
        laceration.dressing = Dressing.STERILE;
        laceration.cleanSeconds = 600;
        laceration.dirt = 0;
        body.add(new Wound(Part.ABDOMEN, WoundType.BRUISE));
        body.add(new Wound(Part.RIGHT_HAND, WoundType.SCRATCH));
        body.add(new Wound(Part.HEAD, WoundType.BRUISE));
        return body;
    }

    private static BufferedImage screen(JsonObject lang, Body body, double condition, String patient, Part part, Treatment running,
            int width, int height, int mouseX, int mouseY) {
        Picture picture = new Picture(width, height, lang);
        world(picture, width, height);
        picture.fill(0, 0, width, height, 0xA0101010);
        HealthView view = new HealthView();
        view.body = body;
        view.condition = condition;
        view.patient = patient;
        view.virus = true;
        if (part != null) {
            view.select(part);
        }
        int count = 1;
        view.threadCount = 5;
        for (Treatment treatment : List.of(Treatment.SUTURE_KIT, Treatment.ANTISEPTIC, Treatment.TOURNIQUET, Treatment.BANDAGE,
                Treatment.RAG, Treatment.PAINKILLERS, Treatment.SALINE,
                Treatment.ANTIBIOTICS, Treatment.HEAT_PACK, Treatment.COOLING_CLOTH, Treatment.ALCOHOL_WIPE)) {
            view.stock.put(treatment, count++);
        }
        view.running = running;
        view.progress = 0.62;
        String hint = view.draw(picture, width, height, mouseX, mouseY);
        if (hint != null) {
            // Like the tooltip of the game, in lines of 200 units.
            List<String> lines = new java.util.ArrayList<>(List.of(""));
            for (String word : hint.split(" ")) {
                String last = lines.get(lines.size() - 1), longer = last.isEmpty() ? word : last + " " + word;
                if (picture.width(longer) > 200) {
                    lines.add(word);
                } else {
                    lines.set(lines.size() - 1, longer);
                }
            }
            int w = lines.stream().mapToInt(picture::width).max().orElse(0), h = 10 * lines.size(),
                    x = Math.min(mouseX + 8, width - w - 6), y = mouseY + 14;
            picture.fill(x - 3, y - 3, x + w + 3, y + h + 1, 0xF0100010);
            picture.frame(x - 3, y - 3, x + w + 3, y + h + 1, 0xFF3A1A6A);
            for (String text : lines) {
                picture.text(text, x, y, 0xFFFFFFFF);
                y += 10;
            }
        }
        return picture.image;
    }

    /** A plain dusk so that the see-through parts can be judged. */
    private static void world(Picture picture, int width, int height) {
        for (int y = 0; y < height; y++) {
            double t = y / (double) height;
            picture.fill(0, y, width, y + 1, t < 0.55 ? new Color((int) (90 + 70 * t), (int) (110 + 30 * t), 140).getRGB()
                    : new Color(70, 92, 52).getRGB());
        }
    }

    private static void fonts(ZipFile jar, String file) throws Exception {
        JsonObject json = JsonParser.parseReader(new InputStreamReader(jar.getInputStream(jar.getEntry(file)), StandardCharsets.UTF_8))
                .getAsJsonObject();
        for (var element : json.getAsJsonArray("providers")) {
            JsonObject provider = element.getAsJsonObject();
            if (!provider.get("type").getAsString().equals("bitmap")) {
                continue;
            }
            BufferedImage image = ImageIO.read(jar.getInputStream(jar.getEntry("assets/minecraft/textures/"
                    + provider.get("file").getAsString().replace("minecraft:", ""))));
            JsonArray rows = provider.getAsJsonArray("chars");
            int[] first = rows.get(0).getAsString().codePoints().toArray();
            int w = image.getWidth() / first.length, h = image.getHeight() / rows.size();
            BufferedImage rgba = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
            rgba.createGraphics().drawImage(image, 0, 0, null);
            for (int row = 0; row < rows.size(); row++) {
                int[] codes = rows.get(row).getAsString().codePoints().toArray();
                for (int column = 0; column < codes.length; column++) {
                    int right = 0;
                    for (int x = 0; x < w; x++) {
                        for (int y = 0; y < h; y++) {
                            if (rgba.getRGB(column * w + x, row * h + y) >>> 24 > 128) {
                                right = x + 1;
                            }
                        }
                    }
                    if (codes[column] != 0 && codes[column] != ' ') {
                        GLYPHS.putIfAbsent(codes[column], new Glyph(rgba, column * w, row * h, w, h, provider.get("ascent").getAsInt(),
                                right + 1));
                    }
                }
            }
        }
    }
}
