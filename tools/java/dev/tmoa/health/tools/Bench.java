package dev.tmoa.health.tools;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.BodyWire;
import dev.tmoa.health.rules.Dressing;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Profile;
import dev.tmoa.health.rules.ProfileTable;
import dev.tmoa.health.rules.Surroundings;
import dev.tmoa.health.rules.Treatment;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;
import dev.tmoa.health.rules.WoundType;
import dev.tmoa.health.rules.Wounding;
import dev.tmoa.health.ui.HealthView;
import dev.tmoa.health.ui.HudView;
import dev.tmoa.health.ui.Sketch;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * What the rules, the network format and the drawing cost, without the game. Arguments: folder of the damage profiles,
 * folder of the assets, output file. The median of many rounds is shown, after the code has been warmed up.
 */
public final class Bench {
    private static double sink;

    /** A name stands for a damage type, a mob or an item of the game. */
    private static final class Names {
        final Map<String, String> known = new HashMap<>();

        Collection<String> of(String name) {
            return List.of(known.computeIfAbsent(name, key -> key));
        }
    }

    private static final class Counter extends Sketch {
        final JsonObject lang;
        int texts, items;

        Counter(JsonObject lang) {
            this.lang = lang;
        }

        @Override
        public void clear() {
            super.clear();
            texts = items = 0;
        }

        @Override
        public void text(String text, int x, int y, int colour) {
            texts++;
        }

        @Override
        public int width(String text) {
            return text.length() * 6;
        }

        @Override
        public void item(String id, int x, int y) {
            items++;
        }

        @Override
        public String tr(String key, Object... values) {
            return String.format(lang.get(key).getAsString(), values);
        }
    }

    /** Nanoseconds of one call, as the median of 41 rounds. */
    private static double time(int calls, Runnable work) {
        for (int i = 0; i < 12 * calls; i++) {
            work.run();
        }
        double[] rounds = new double[41];
        for (int round = 0; round < rounds.length; round++) {
            long start = System.nanoTime();
            for (int i = 0; i < calls; i++) {
                work.run();
            }
            rounds[round] = (System.nanoTime() - start) / (double) calls;
        }
        Arrays.sort(rounds);
        return rounds[rounds.length / 2];
    }

    /** Four wounds in different states, which is a bad day. */
    private static Body hurt() {
        Body body = new Body();
        body.bloodLoss = 0.3;
        body.add(new Wound(Part.CHEST, WoundType.LACERATION)).dressing = Dressing.BANDAGE;
        body.add(new Wound(Part.LEFT_ARM, WoundType.BITE)).infection = 0.3;
        body.add(new Wound(Part.RIGHT_LEG, WoundType.FRACTURE)).splinted = true;
        body.add(new Wound(Part.HEAD, WoundType.BRUISE));
        return body;
    }

    /** What the server computes for one hurt player per second. */
    private static void pass(Body body, int[] sent, Tuning t) {
        body.refill(0.6);
        body.breathe(true, t);
        sink += body.tick(new Surroundings(false, 14, false), t);
        sink += body.effects(t).slow();
        sink += BodyWire.same(BodyWire.encode(body, t), sent) ? 1 : 0;
        if (body.wounds.size() < 4 || body.bloodLoss > 0.9) {
            Body again = hurt();
            body.wounds.clear();
            body.bloodLoss = 0.3;
            again.wounds.forEach(body::add);
        }
    }

    private static int bytes(int[] body) {
        // Entity id, length, numbers, condition.
        int size = 2 + varInt(body.length) + 4;
        for (int number : body) {
            size += varInt(number);
        }
        return size;
    }

    private static int varInt(int value) {
        int size = 1;
        while ((value & -128) != 0) {
            value >>>= 7;
            size++;
        }
        return size;
    }

    private static int packets(Body body, int seconds, Tuning t) {
        int sent = 0;
        int[] last = null;
        for (int i = 0; i < seconds; i++) {
            body.tick(new Surroundings(false, 14, false), t);
            int[] now = BodyWire.encode(body, t);
            if (last == null || !BodyWire.same(last, now)) {
                sent++;
                last = now;
            }
        }
        return sent;
    }

    private static String line(String what, String value) {
        return "| " + what + " | " + value + " |\n";
    }

    private static String micro(double nanos) {
        return String.format(Locale.ROOT, nanos < 1000 ? "%.2f µs" : "%.1f µs", nanos / 1000);
    }

    public static void main(String[] args) throws Exception {
        Tuning t = new Tuning();
        Tuning.active = t;
        StringBuilder out = new StringBuilder("# Measurements\n\nMade by `python build.py` on the build computer, in plain Java and "
                + "without the game. The cost of the game around it (events,\n"
                + "sounds, sending) is not in here.\n\n| what | cost |\n|---|---|\n");
        for (int players : new int[]{1, 20, 100}) {
            List<Body> bodies = new ArrayList<>();
            for (int i = 0; i < players; i++) {
                bodies.add(hurt());
            }
            int[] sent = BodyWire.encode(hurt(), t);
            double nanos = time(200_000 / players, () -> {
                for (Body body : bodies) {
                    pass(body, sent, t);
                }
            });
            out.append(line("server pass of one second, " + players + " hurt player" + (players > 1 ? "s" : "") + " with 4 wounds",
                    micro(nanos)
                    + String.format(Locale.ROOT, " (%.4f %% of the 50 ms of one tick)", nanos / 50_000_000 * 100)));
        }

        List<Profile> profiles = new ArrayList<>();
        try (var files = Files.list(Path.of(args[0]))) {
            for (Path file : (Iterable<Path>) files::iterator) {
                profiles.add(Profile.read(file.getFileName().toString(), JsonParser.parseString(Files.readString(file)).getAsJsonObject()));
            }
        }
        profiles.sort(Comparator.comparingInt(Profile::priority).reversed().thenComparing(Profile::id));
        Names damage = new Names(), mobs = new Names(), items = new Names();
        profiles.forEach(p -> p.damageTypes().forEach(damage::of));
        ProfileTable<String, String, String> table = new ProfileTable<>(profiles, List.copyOf(damage.known.values()), damage::of,
                mobs::of, items::of);
        String attack = damage.of("minecraft:mob_attack").iterator().next(), zombie = mobs.of("#minecraft:zombies").iterator().next();
        if (!table.find(attack, zombie, null).id().equals("zombie.json")) {
            throw new AssertionError("the table finds the wrong profile");
        }
        Random random = new Random(1);
        out.append(line("finding the profile of a zombie hit",
                micro(time(200_000, () -> sink += table.find(attack, zombie, null).priority()))));
        Body target = new Body();
        double hit = time(100_000, () -> {
            Profile profile = table.find(attack, zombie, null);
            Wounding.hit(target, profile, profile.part(random::nextDouble, -1), 3, 0.5, 4, t, random::nextDouble);
            if (target.wounds.size() > 6) {
                target.clear();
            }
        });
        out.append(line("whole wound decision of one zombie hit", micro(hit)));
        out.append(line("the same for 60 zombies that all hit in one tick", micro(60 * hit)));

        Body healthy = new Body(), one = new Body(), full = new Body();
        one.add(new Wound(Part.LEFT_ARM, WoundType.SCRATCH));
        for (Part part : Part.ALL) {
            full.add(new Wound(part, WoundType.LACERATION));
        }
        out.append(line("packet, healthy / 1 wound / 4 wounds / 13 wounds",
                bytes(BodyWire.encode(healthy, t)) + " / " + bytes(BodyWire.encode(one, t)) + " / "
                + bytes(BodyWire.encode(hurt(), t)) + " / " + bytes(BodyWire.encode(full, t)) + " bytes"));
        out.append(line("packets to a player with 4 wounds in 5 minutes", String.valueOf(packets(hurt(), 300, t))));
        out.append(line("packets to a healthy player", "1 at login, then only when the body heat changes by a tenth"));

        JsonObject lang = JsonParser.parseString(Files.readString(Path.of(args[1], "lang/en_us.json"))).getAsJsonObject();
        Counter counter = new Counter(lang);
        Body body = Preview.wounded();
        double hud = time(20_000, () -> {
            counter.clear();
            HudView.draw(counter, body, 0.4, t, 4, 4);
        });
        out.append(line("main screen by default, healthy or hurt", "nothing is drawn, apart from the fading"));
        out.append(line("corner figure, when a player switches it on",
                counter.used / Sketch.STRIDE + " rectangles in 1 draw call; layout " + micro(hud) + ", only when something changed"));
        HealthView view = new HealthView();
        view.body = body;
        view.condition = 0.4;
        for (Treatment treatment : Treatment.ALL) {
            view.stock.put(treatment, 3);
        }
        double screen = time(2_000, () -> {
            counter.clear();
            view.draw(counter, 420, 252, 200, 150);
        });
        out.append(line("health screen, hurt", counter.used / Sketch.STRIDE + " rectangles in 1 draw call, " + counter.items
                + " items, " + counter.texts + " texts; layout " + micro(screen)
                + ", only when something changed"));

        out.append("\nBoxes per item model (a flat vanilla item has up to a few dozen thin ones):\n\n| model | boxes |\n|---|---|\n");
        try (var files = Files.list(Path.of(args[1], "models/item"))) {
            for (Path file : files.sorted().toList()) {
                int boxes = JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonArray("elements").size();
                out.append(line(file.getFileName().toString().replace(".json", ""), String.valueOf(boxes)));
            }
        }
        Files.writeString(Path.of(args[2]), out.toString());
        if (sink == 42) {
            System.out.println();
        }
    }
}
