package dev.tmoa.health.tools;

import com.google.gson.JsonParser;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Dressing;
import dev.tmoa.health.rules.Illnesses;
import dev.tmoa.health.rules.OwnHeat;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Profile;
import dev.tmoa.health.rules.Surroundings;
import dev.tmoa.health.rules.Treatment;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;
import dev.tmoa.health.rules.WoundType;
import dev.tmoa.health.rules.Wounding;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Prints the numbers that decide whether the mod is fair, with the rules and the zombie profile of the game. */
public final class Simulator {
    static final int ROUNDS = 50_000;
    static final double[] BARE = {0, 0, 0, 0}, IRON = {2, 6, 5, 2};
    private static final StringBuilder OUT = new StringBuilder();

    public static void main(String[] args) throws Exception {
        Profile zombie = read(Path.of(args[0]), "zombie");
        for (Tuning.Difficulty difficulty : Tuning.Difficulty.values()) {
            Tuning t = new Tuning().with(difficulty);
            line("## Difficulty " + difficulty.name().toLowerCase(Locale.ROOT));
            line("");
            deaths(t);
            hits(zombie, t);
            if (difficulty == Tuning.Difficulty.NORMAL) {
                healing(t);
            }
            neglect(t, difficulty);
            cold(t);
        }
        Files.writeString(Path.of(args[1]),
                "# Simulator results\n\nMade by `python build.py`. These are the rules of the mod in plain Java, not measurements "
                + "in the game.\n\n" + OUT);
        System.out.print(OUT);
    }

    static Profile read(Path folder, String name) throws Exception {
        return Profile.read(name, JsonParser.parseString(Files.readString(folder.resolve(name + ".json"))).getAsJsonObject());
    }

    /** Seconds from full health to death, or -1 when the wounds do not kill within ten days. */
    static double death(Tuning t, Treatment treatment, boolean tourniquet, Object... wounds) {
        Body body = new Body();
        for (int i = 0; i < wounds.length; i += 2) {
            Wound wound = body.add(new Wound((Part) wounds[i], (WoundType) wounds[i + 1]));
            if (treatment != null) {
                treatment.apply(body, wound.part, wound, t);
            }
            if (tourniquet && wound.part.limb() >= 0) {
                body.tourniquet[wound.part.limb()] = 0;
            }
        }
        double health = 1;
        for (int second = 1; second <= 12_000; second++) {
            health -= body.tick(Surroundings.CALM, t);
            if (health <= 1e-9) {
                return second;
            }
        }
        return -1;
    }

    private static void deaths(Tuning t) {
        line("Time from full health to death by one untreated wound, minutes:seconds");
        line("");
        line("| wound | arm, leg, trunk | groin | neck | under a rag | under a bandage | with a tourniquet |");
        line("|---|---|---|---|---|---|---|");
        for (WoundType type : new WoundType[]{WoundType.SCRATCH, WoundType.LACERATION, WoundType.BITE, WoundType.EMBEDDED,
                WoundType.DEEP, WoundType.GUNSHOT}) {
            line("| " + type.id + " | " + time(death(t, null, false, Part.LEFT_ARM, type)) + " | "
                    + time(death(t, null, false, Part.GROIN, type)) + " | "
                    + time(death(t, null, false, Part.NECK, type)) + " | " + time(death(t, Treatment.RAG, false, Part.LEFT_ARM, type))
                    + " | "
                    + time(death(t, Treatment.BANDAGE, false, Part.LEFT_ARM, type)) + " | "
                    + time(death(t, null, true, Part.LEFT_ARM, type)) + " |");
        }
        line("");
        line("Three lacerations: " + time(death(t, null, false, Part.CHEST, WoundType.LACERATION, Part.LEFT_ARM, WoundType.LACERATION,
                Part.LEFT_LEG, WoundType.LACERATION))
                + ". Four heavy wounds and one in the neck (cap): "
                        + time(death(t, null, false, Part.CHEST, WoundType.DEEP, Part.LEFT_ARM, WoundType.DEEP,
                Part.LEFT_LEG, WoundType.GUNSHOT, Part.ABDOMEN, WoundType.GUNSHOT, Part.NECK, WoundType.DEEP)) + ".");
        line("");
    }

    record Result(double any, double laceration, double bite, double deep, double heavy, double neck, double alive, double wounds) {
    }

    /** Zombies hit once per second. Bleeding runs, nothing is treated and no health comes back. */
    static Result fight(Profile zombie, Tuning t, int hits, double damage, double[] armour, long seed) {
        Random random = new Random(seed);
        double any = 0, laceration = 0, bite = 0, deep = 0, heavy = 0, neck = 0, alive = 0, wounds = 0;
        for (int round = 0; round < ROUNDS; round++) {
            Body body = new Body();
            double health = 20;
            for (int hit = 0; hit < hits && health > 0; hit++) {
                Part part = zombie.part(random::nextDouble, -1);
                double points = armour[part.slot.ordinal()];
                double lost = damage * (1 - reduction(points / part.slot.share * part.cover, damage));
                health -= lost;
                if (health > 0) {
                    Wounding.hit(body, zombie, part, lost, health / 20, points * part.cover, t, random::nextDouble);
                    health -= 20 * body.tick(Surroundings.CALM, t);
                }
            }
            alive += health > 0 ? 1 : 0;
            any += body.wounds.isEmpty() ? 0 : 1;
            wounds += body.wounds.size();
            laceration += has(body, WoundType.LACERATION) ? 1 : 0;
            bite += has(body, WoundType.BITE) ? 1 : 0;
            deep += has(body, WoundType.DEEP) ? 1 : 0;
            heavy += body.wounds.stream().anyMatch(w -> w.type.gated) ? 1 : 0;
            neck += body.wounds.stream().anyMatch(w -> w.part == Part.NECK && w.type.bleeding != WoundType.Bleeding.NONE) ? 1 : 0;
        }
        double n = ROUNDS;
        return new Result(any / n, laceration / n, bite / n, deep / n, heavy / n, neck / n, alive / n, wounds / n);
    }

    private static boolean has(Body body, WoundType type) {
        return body.wounds.stream().anyMatch(w -> w.type == type);
    }

    /** The vanilla armour formula without toughness. */
    private static double reduction(double armour, double damage) {
        double points = Math.min(20, armour);
        return Math.max(points / 5, Math.min(20, points - damage / 2)) / 25;
    }

    private static void hits(Profile zombie, Tuning t) {
        line("Zombie hits of 3 damage (vanilla normal), " + ROUNDS + " rounds each. A round ends when the player dies.");
        line("");
        line("| armour | hits | any wound | laceration | bite | deep wound | any heavy wound | bleeding neck | wounds per player | "
                + "alive |");
        line("|---|---|---|---|---|---|---|---|---|---|");
        for (double[] armour : new double[][]{BARE, IRON}) {
            for (int hits : new int[]{1, 2, 5, 10}) {
                Result r = fight(zombie, t, hits, 3, armour, 42 + hits);
                line(String.format(Locale.ROOT, "| %s | %d | %.1f%% | %.1f%% | %.1f%% | %.1f%% | %.1f%% | %.2f%% | %.2f | %.0f%% |",
                        armour == BARE ? "none" : "iron", hits,
                        100 * r.any, 100 * r.laceration, 100 * r.bite, 100 * r.deep, 100 * r.heavy, 100 * r.neck, r.wounds, 100 * r.alive));
            }
        }
        line("");
    }

    /** Seconds until the wound is gone. Dressings are changed when they are due. */
    static double heal(Tuning t, Wound wound, int food, boolean night, double heat) {
        Body body = new Body();
        body.add(wound);
        body.heat = heat;
        for (int second = 1; second <= 120_000; second++) {
            if (wound.needsNewDressing()) {
                wound.dressingDirt = 0;
            }
            body.tick(new Surroundings(false, food, false), t);
            // Half a day of play, then the night is slept through.
            if (night && second % 600 == 0) {
                body.sleep(food, t);
            }
            if (body.wounds.isEmpty()) {
                return second;
            }
        }
        return -1;
    }

    static Wound treated(WoundType type) {
        Wound wound = new Wound(Part.LEFT_LEG, type);
        wound.lodged = false;
        wound.dirt = 0;
        wound.cleanSeconds = 1200;
        wound.stitched = type.bleeding == WoundType.Bleeding.HEAVY;
        wound.splinted = type == WoundType.FRACTURE;
        wound.cooled = wound.salved = type == WoundType.BURN;
        wound.dressing = type == WoundType.BRUISE || type == WoundType.FRACTURE || type == WoundType.SCRATCH ? Dressing.NONE
                : Dressing.BANDAGE;
        return wound;
    }

    private static void healing(Tuning t) {
        line("Healing in minutes of play (a full day has 20)");
        line("");
        line("| wound | treated | treated, well fed, every night slept | treated, hungry | treated, freezing | not treated |");
        line("|---|---|---|---|---|---|");
        for (WoundType type : WoundType.ALL) {
            if (type != WoundType.EMBEDDED) {
                line("| " + type.id + " | " + minutes(heal(t, treated(type), 14, false, 0)) + " | "
                        + minutes(heal(t, treated(type), 20, true, 0))
                        + " | " + minutes(heal(t, treated(type), 3, false, 0)) + " | "
                                + minutes(heal(t, treated(type), 14, false, -0.8)) + " | "
                        + (type.bleeding != WoundType.Bleeding.NONE ? "bleeds to death"
                        : minutes(heal(t, new Wound(Part.LEFT_LEG, type), 14, false, 0))) + " |");
            }
        }
        line("");
    }

    /** Minutes until redness, swelling, fever, poisoning and death. The dressing is never changed. */
    static List<Double> infection(Tuning t, WoundType type, Treatment dressing, boolean stitched, boolean clean) {
        return infection(t, type, dressing, stitched, clean, 14);
    }

    static List<Double> infection(Tuning t, WoundType type, Treatment dressing, boolean stitched, boolean clean, int food) {
        Body body = new Body();
        Wound wound = body.add(new Wound(Part.LEFT_LEG, type));
        wound.lodged = false;
        if (clean) {
            Treatment.ANTISEPTIC.apply(body, wound.part, wound, t);
        }
        wound.stitched = stitched;
        dressing.apply(body, wound.part, wound, t);
        List<Double> times = new ArrayList<>();
        double health = 1;
        int stage = 0, second = 1;
        for (; second <= 48_000 && health > 0 && !body.wounds.isEmpty(); second++) {
            health -= body.tick(new Surroundings(false, food, false), t);
            while (stage < wound.infectionStage()) {
                stage++;
                times.add(second / 60.0);
            }
        }
        if (health <= 0) {
            times.add(-second / 60.0);
        }
        return times;
    }

    /** The numbers of version 0.1.0. */
    static Tuning old(Tuning.Difficulty difficulty) {
        double time = difficulty == Tuning.Difficulty.EASY ? 1.6 : difficulty == Tuning.Difficulty.HARD ? 0.7 : 1;
        Tuning t = new Tuning().with(difficulty);
        t.infectionSeconds = 3000 * time;
        t.poisoningSeconds = 2400 * time;
        t.lightInfectionMax = 1;
        t.longFeverLoss = 0;
        return t;
    }

    private static void neglect(Tuning t, Tuning.Difficulty difficulty) {
        line("Infection when a dressing is put on once and never changed: minutes until red, swollen, fever, blood poisoning, and "
                + "death. Without a fourth number the fever stays.");
        line("");
        line("| wound | version | rag, not cleaned | bandage, not cleaned | bandage, cleaned | rag, not cleaned, starving |");
        line("|---|---|---|---|---|---|");
        for (WoundType type : new WoundType[]{WoundType.LACERATION, WoundType.BITE, WoundType.DEEP, WoundType.GUNSHOT, WoundType.BURN}) {
            boolean stitched = type.bleeding == WoundType.Bleeding.HEAVY;
            for (Tuning version : new Tuning[]{old(difficulty), t}) {
                line("| " + type.id + (stitched ? " (stitched)" : "") + " | " + (version == t ? "now" : "0.1.0") + " | "
                        + list(infection(version, type, Treatment.RAG, stitched, false)) + " | "
                        + list(infection(version, type, Treatment.BANDAGE, stitched, false)) + " | "
                        + list(infection(version, type, Treatment.BANDAGE, stitched, true)) + " | "
                        + list(infection(version, type, Treatment.RAG, stitched, false, 3)) + " |");
            }
        }
        line("");
    }

    /** One person in one place. The own rule for body heat, as used without Outbreak. */
    static final class Stay {
        final Body body = new Body();
        final Tuning t;
        double condition = 1;
        int food = 14, second;
        /** Seconds at which each stage of each illness began first, or -1. */
        final int[][] began = new int[Illnesses.Kind.ALL.length][4];
        int died = -1;
        /** Second in which cold or heat cost something first, or -1. The signs before it are only a warning. */
        int cost = -1;

        Stay(Tuning t) {
            this.t = t;
            for (int[] stages : began) {
                java.util.Arrays.fill(stages, -1);
            }
        }

        Stay stay(OwnHeat.Place place, boolean rain, int seconds) {
            for (int end = second + seconds; second < end && died < 0; second++) {
                if (second % OwnHeat.PERIOD == 0) {
                    body.wet = OwnHeat.wet(body.wet, place.inWater(), rain, place.light() >= 13, OwnHeat.PERIOD, place.warm());
                    body.heat = OwnHeat.drift(body.heat, OwnHeat.target(place, body.wet), place);
                }
                condition -= body.tick(new Surroundings(place.inWater(), food, false), t);
                for (Illnesses.Kind kind : Illnesses.Kind.ALL) {
                    int stage = body.ill.stage(kind);
                    if (stage > 0 && began[kind.ordinal()][stage] < 0) {
                        began[kind.ordinal()][stage] = second;
                    }
                }
                if (cost < 0 && body.effects(t) != Body.Effects.NONE && body.effects(t).slow() + body.effects(t).weak() > 0) {
                    cost = second;
                }
                if (condition <= 1e-9) {
                    died = second;
                }
            }
            return this;
        }

        int began(Illnesses.Kind kind, int stage) {
            return began[kind.ordinal()][stage];
        }
    }

    static OwnHeat.Place snow(boolean night, int leather, int light) {
        return new OwnHeat.Place(0, true, night, false, false, false, light, leather, leather, false);
    }

    /** The same with winter clothing on this share of the body. */
    static OwnHeat.Place dressed(boolean night, double warm, boolean water, int light) {
        return new OwnHeat.Place(0, true, night, water, false, false, light, 0, 4, false, warm, 0);
    }

    static OwnHeat.Place nether(double cool) {
        return new OwnHeat.Place(2, false, false, false, false, true, 10, 0, 0, false, 0, cool);
    }

    /** One second of the temperature of Outbreak 1.6.0 (Climate.drift and Climate.read), with the degrees that reach the skin. */
    static double outbreak(double heat, double felt, boolean fire) {
        double target = felt < 8 ? Math.max(-1.5, (felt - 8) / 16) : felt > 30 ? Math.min(1.5, (felt - 30) / 14) : 0;
        double next = heat + (target - heat) * (heat * (target - heat) < 0 ? fire ? 4 : 2.5 : 1) / 300;
        return target == 0 && Math.abs(next) < 0.005 ? 0 : Math.max(-1, Math.min(1, next));
    }

    /** From a comfortable body to the first icon, the first loss and the later stages, in the way it happens in the game. */
    private static void natural(Tuning t) {
        line("From a comfortable body on, minutes:seconds. The icon, the line in the health screen and the first light shivering or "
                + "yellow light begin together.");
        line("");
        line("| place | body heat from | icon | costs speed or strength | stage 2 | stage 3 | death, nothing done |");
        line("|---|---|---|---|---|---|---|");
        String[] names = {"snowy night, no clothes", "snowy night, full leather", "snowy night, full winter clothing",
                "swimming in snow by night, full winter clothing", "swimming in snow by night, no clothes", "nether, no clothes",
                "nether, full heat clothing"};
        OwnHeat.Place[] places = {snow(true, 0, 0), snow(true, 4, 0), dressed(true, 1, false, 0), dressed(true, 1, true, 0),
                dressed(true, 0, true, 0), nether(0), nether(1)};
        for (int i = 0; i < names.length; i++) {
            Stay stay = new Stay(t).stay(places[i], false, 6000);
            Illnesses.Kind kind = i < 5 ? Illnesses.Kind.HYPOTHERMIA : Illnesses.Kind.HEAT;
            line("| " + names[i] + " | own rule | " + when(stay.began(kind, 1)) + " | " + when(stay.cost) + " | "
                    + when(stay.began(kind, 2)) + " | " + (i < 5 ? when(stay.began(kind, 3)) : "") + " | " + when(stay.died) + " |");
        }
        for (double[] row : new double[][]{{-12, 0}, {-2, 1}, {38, 2}, {46, 3}}) {
            Body body = new Body();
            Illnesses.Kind kind = row[0] < 0 ? Illnesses.Kind.HYPOTHERMIA : Illnesses.Kind.HEAT;
            int[] times = {-1, -1, -1, -1};
            int cost = -1, second = 0;
            double condition = 1;
            for (; second < 6000 && condition > 1e-9; second++) {
                body.heat = outbreak(body.heat, row[0], false);
                condition -= body.tick(Surroundings.CALM, t);
                int stage = body.ill.stage(kind);
                times[stage] = times[stage] < 0 ? second : times[stage];
                cost = cost < 0 && body.effects(t).weak() > 0 ? second : cost;
            }
            line(String.format(Locale.ROOT, "| %s, feels like %.0f degrees | Outbreak | %s | %s | %s | %s | %s |",
                    new String[]{"snowy night in the wind", "snowy day", "nether, no armour", "nether, more heat"}[(int) row[1]], row[0],
                    when(times[1]), when(cost), when(times[2]), kind.worst < 3 ? "" : when(times[3]), condition > 1e-9 ? "never"
                    : when(second)));
        }
        line("");
    }

    private static void cold(Tuning t) {
        natural(t);
        line("Outside in a snowy plain from dusk on, with the own rule for body heat: minutes:seconds until each stage. The night "
                + "has 10 minutes, then comes a day of 10 in the same place.");
        line("");
        line("| clothes | body heat after the night | shivering | hypothermia | severe | condition after the night | death |");
        line("|---|---|---|---|---|---|---|");
        String[] names = {"none", "none, wet from a fall into water", "full leather", "full leather by a fire", "full winter clothing",
                "full winter clothing, wet from a fall into water"};
        for (int i = 0; i < names.length; i++) {
            Stay stay = new Stay(t);
            stay.body.wet = i == 1 || i == 5 ? 1 : 0;
            int leather = i < 2 ? 0 : 4, light = i == 3 ? 13 : 0;
            stay.stay(i > 3 ? dressed(true, 1, false, 0) : snow(true, leather, light), false, 600);
            double heat = stay.body.heat, condition = stay.condition;
            stay.stay(i > 3 ? dressed(false, 1, false, 0) : snow(false, leather, light), false, 600);
            line(String.format(Locale.ROOT, "| %s | %.2f | %s | %s | %s | %.0f%% | %s |", names[i], heat,
                    when(stay.began(Illnesses.Kind.HYPOTHERMIA, 1)), when(stay.began(Illnesses.Kind.HYPOTHERMIA, 2)),
                    when(stay.began(Illnesses.Kind.HYPOTHERMIA, 3)), 100 * condition, when(stay.died)));
        }
        line("");
        line("The same with a fixed body heat, for example from Outbreak:");
        line("");
        line("| illness | body heat | stage 1 | stage 2 | stage 3 | death, nothing done | gone after the cause ends |");
        line("|---|---|---|---|---|---|---|");
        for (double heat : new double[]{-0.7, -0.85, -1, 0.7, 0.85, 1}) {
            Illnesses.Kind kind = heat < 0 ? Illnesses.Kind.HYPOTHERMIA : Illnesses.Kind.HEAT;
            int[] times = {-1, -1, -1, -1};
            double condition = 1;
            Body body = new Body();
            body.heat = heat;
            int death = 0;
            for (; death < 12_000 && condition > 1e-9; death++) {
                condition -= body.tick(Surroundings.CALM, t);
                int stage = body.ill.stage(kind);
                times[stage] = times[stage] < 0 ? death : times[stage];
            }
            body = new Body();
            body.ill.set(kind, kind.worst, t);
            int gone = 0;
            for (; gone < 12_000 && body.ill.stage(kind) > 0; gone++) {
                body.tick(Surroundings.CALM, t);
            }
            line(String.format(Locale.ROOT, "| %s | %.2f | %s | %s | %s | %s | %s |", kind.id, heat, when(times[1]), when(times[2]),
                    kind.worst < 3 ? "" : when(times[3]), when(death), when(gone)));
        }
        line("");
    }

    private static String when(int second) {
        return second < 0 ? "never" : time(second);
    }

    private static String list(List<Double> times) {
        if (times.isEmpty()) {
            return "no infection";
        }
        StringBuilder text = new StringBuilder();
        for (double time : times) {
            text.append(text.isEmpty() ? "" : ", ").append(time < 0 ? "**death " + Math.round(-time) + "**"
                    : String.valueOf(Math.round(time)));
        }
        return text.toString();
    }

    private static String minutes(double seconds) {
        return seconds < 0 ? "never" : String.valueOf(Math.round(seconds / 60));
    }

    private static String time(double seconds) {
        return seconds < 0 ? "does not kill" : String.format(Locale.ROOT, "%d:%02d", (int) seconds / 60, (int) seconds % 60);
    }

    private static void line(String text) {
        OUT.append(text).append('\n');
    }
}
