package dev.tmoa.health.tools;

import com.google.gson.JsonParser;
import dev.tmoa.health.rules.Advice;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.BodyWire;
import dev.tmoa.health.rules.Cough;
import dev.tmoa.health.rules.Dressing;
import dev.tmoa.health.rules.Illnesses;
import dev.tmoa.health.rules.OwnHeat;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Profile;
import dev.tmoa.health.rules.Stitches;
import dev.tmoa.health.rules.Stitches.Impact;
import dev.tmoa.health.rules.Surroundings;
import dev.tmoa.health.rules.Treatment;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;
import dev.tmoa.health.rules.WoundType;
import dev.tmoa.health.rules.Wounding;
import dev.tmoa.health.ui.BodyFigure;
import dev.tmoa.health.ui.Changes;
import dev.tmoa.health.ui.HealthView;
import dev.tmoa.health.ui.MainLine;
import dev.tmoa.health.ui.Sight;
import dev.tmoa.health.ui.EffectRow;
import dev.tmoa.health.ui.Sketch;
import dev.tmoa.health.ui.Swoon;
import dev.tmoa.health.ui.Tremble;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/** The promises of the design, checked against the rules. Argument: the folder of the damage profiles. */
public final class RuleTests {
    private static int passed;

    public static void main(String[] args) throws Exception {
        Path folder = Path.of(args[0]);
        profiles(folder);
        table(folder);
        fairness(folder);
        deaths();
        treatment();
        wipes();
        dressingLeft();
        closed();
        weakness();
        interrupts(folder);
        heat();
        armour(folder);
        infection();
        effects();
        wire();
        figure();
        changes();
        sight();
        view();
        lastSeconds();
        hypothermia();
        firstSigns();
        clothes();
        heatIllness();
        colds();
        stomach();
        concussion();
        illnessNews();
        tremble();
        swoon();
        coughing();
        icons();
        System.out.println(passed + " rule tests passed");
    }

    private static void check(boolean good, String promise) {
        if (!good) {
            throw new AssertionError(promise);
        }
        passed++;
    }

    private static void near(double value, double wanted, double tolerance, String what) {
        check(Math.abs(value - wanted) <= wanted * tolerance, what + ": " + value + " instead of about " + wanted);
    }

    private static void profiles(Path folder) throws Exception {
        int count = 0;
        try (var files = Files.list(folder)) {
            for (Path file : (Iterable<Path>) files::iterator) {
                Profile.read(file.getFileName().toString(), JsonParser.parseString(Files.readString(file)).getAsJsonObject());
                count++;
            }
        }
        check(count >= 15, "all damage profiles can be read");
    }

    /** The table must find what a plain search through all profiles finds. */
    private static void table(Path folder) throws Exception {
        java.util.List<Profile> profiles = new java.util.ArrayList<>();
        try (var files = Files.list(folder)) {
            for (Path file : (Iterable<Path>) files::iterator) {
                profiles.add(Profile.read(file.getFileName().toString(), JsonParser.parseString(Files.readString(file)).getAsJsonObject()));
            }
        }
        profiles.sort(java.util.Comparator.comparingInt(Profile::priority).reversed().thenComparing(Profile::id));
        // Interned names stand for the things of the game. What starts with "missing" is not installed.
        java.util.function.Function<String, java.util.Collection<String>> all = name -> name.startsWith("ad_astra")
                ? java.util.List.of() : java.util.List.of(name.intern());
        java.util.Set<String> types = new java.util.TreeSet<>(), mobs = new java.util.TreeSet<>(), weapons = new java.util.TreeSet<>();
        profiles.forEach(p -> {
            types.addAll(p.damageTypes());
            mobs.addAll(p.attackers());
            weapons.addAll(p.weapons());
        });
        types.add("other:unknown");
        mobs.add("other:mob");
        weapons.add("other:stick");
        java.util.List<String> known = types.stream().map(String::intern).toList();
        var table = new dev.tmoa.health.rules.ProfileTable<String, String, String>(profiles, known, all, all, all);
        int compared = 0;
        for (String type : known) {
            for (String mob : mobs) {
                for (String weapon : weapons) {
                    Profile wanted = null;
                    for (Profile p : profiles) {
                        if (wanted == null && matches(p.damageTypes(), type) && matches(p.attackers(), mob)
                                && matches(p.weapons(), weapon)) {
                            wanted = p;
                        }
                    }
                    if (table.find(type.intern(), mob.intern(), weapon.intern()) != wanted) {
                        throw new AssertionError("the table is wrong for " + type + ", " + mob + ", " + weapon);
                    }
                    compared++;
                }
            }
        }
        check(compared > 5000, "the table finds the same as a plain search");
        check(table.find("not registered", null, null).id().equals("fallback.json"), "damage types nobody registered use the fallback");
        check(table.find("minecraft:mob_attack", null, null).id().equals("strike.json"), "a hit without attacker and weapon is no problem");
    }

    private static boolean matches(java.util.List<String> names, String name) {
        return names.isEmpty() || names.contains(name) && !name.startsWith("ad_astra");
    }

    private static void fairness(Path folder) throws Exception {
        Tuning t = new Tuning();
        Random random = new Random(7);
        for (String name : new String[]{"zombie", "animal_bite", "crushing_blow", "strike", "arrow", "blade", "fallback"}) {
            Profile profile = Simulator.read(folder, name);
            for (int round = 0; round < 40_000; round++) {
                Body body = new Body();
                double health = 20;
                for (int hit = 1; hit <= 2; hit++) {
                    health -= 3;
                    Wounding.hit(body, profile, profile.part(random::nextDouble, random.nextDouble()), 3, health / 20, 0, t,
                            random::nextDouble);
                }
                if (body.wounds.stream().anyMatch(w -> w.type.gated)) {
                    throw new AssertionError("two hits gave a heavy wound: " + name);
                }
            }
        }
        check(true, "one or two small hits never give a heavy wound");

        Profile zombie = Simulator.read(folder, "zombie"), bullet = Simulator.read(folder, "bullet");
        boolean onlySmall = true, noHeavyWhileWell = true, cooldown = true;
        for (int round = 0; round < 40_000; round++) {
            Body body = new Body();
            body.recentHits = 10;
            Wound small = Wounding.hit(body, bullet, Part.CHEST, 1.9, 0.2, 0, t, random::nextDouble);
            onlySmall &= small == null || small.type == WoundType.SCRATCH || small.type == WoundType.BRUISE;
            body.clear();
            body.recentHits = 10;
            Wound well = Wounding.hit(body, bullet, Part.CHEST, 6, 0.7, 0, t, random::nextDouble);
            noHeavyWhileWell &= well == null || !well.type.gated;
            body.clear();
            body.recentHits = 10;
            int heavy = 0;
            for (int hit = 0; hit < 10; hit++) {
                Wound wound = Wounding.hit(body, bullet, Part.ALL[hit], 5, 0.4, 0, t, random::nextDouble);
                heavy += wound != null && wound.type.gated ? 1 : 0;
            }
            cooldown &= heavy <= 1;
        }
        check(onlySmall, "small damage gives scratches and bruises at most");
        check(noHeavyWhileWell, "a laceration is the worst wound while the condition is high");
        check(cooldown, "a heavy wound blocks the next one for a while");

        int bare = 0, steel = 0, bites = 0, wounds = 0, neck = 0;
        for (int round = 0; round < 60_000; round++) {
            Body body = new Body();
            bare += Wounding.hit(body, zombie, Part.CHEST, 3, 0.9, 0, t, random::nextDouble) != null ? 1 : 0;
            body.clear();
            steel += Wounding.hit(body, zombie, Part.CHEST, 3, 0.9, 6, t, random::nextDouble) != null ? 1 : 0;
            body.clear();
            body.recentHits = 5;
            Wound wound = Wounding.hit(body, zombie, Part.CHEST, 3, 0.4, 0, t, random::nextDouble);
            wounds += wound != null ? 1 : 0;
            bites += wound != null && wound.type == WoundType.BITE ? 1 : 0;
            neck += zombie.part(random::nextDouble, -1) == Part.NECK ? 1 : 0;
        }
        check(steel < bare * 0.6, "a chestplate stops many wounds of the chest");
        check(bites < wounds * 0.06, "bites are rare");
        check(neck < 60_000 * 0.02, "the neck is rarely hit");

        Body burning = new Body();
        Profile fire = Simulator.read(folder, "fire");
        check(Wounding.hit(burning, fire, Part.CHEST, 1, 0.9, 0, t, random::nextDouble) == null, "a short touch of fire leaves no burn");
        Wounding.hit(burning, fire, Part.CHEST, 1, 0.85, 0, t, random::nextDouble);
        check(Wounding.hit(burning, fire, Part.CHEST, 1, 0.8, 0, t, random::nextDouble).type == WoundType.BURN,
                "three points of fire damage leave a burn");
        Body ignored = new Body();
        check(Wounding.hit(ignored, Simulator.read(folder, "ignore"), Part.CHEST, 10, 0.5, 0, t, random::nextDouble) == null,
                "hunger and poison make no wounds");
    }

    private static void deaths() {
        Tuning t = new Tuning();
        check(Simulator.death(t, null, false, Part.LEFT_ARM, WoundType.SCRATCH) < 0, "a scratch never kills");
        near(Simulator.death(t, null, false, Part.LEFT_ARM, WoundType.LACERATION), 600, 0.02, "laceration");
        near(Simulator.death(t, null, false, Part.CHEST, WoundType.BITE), 420, 0.02, "bite");
        near(Simulator.death(t, null, false, Part.CHEST, WoundType.DEEP), 240, 0.02, "deep wound");
        near(Simulator.death(t, null, false, Part.CHEST, WoundType.GUNSHOT), 240, 0.02, "gunshot");
        near(Simulator.death(t, null, false, Part.GROIN, WoundType.DEEP), 120, 0.02, "groin");
        near(Simulator.death(t, null, false, Part.NECK, WoundType.DEEP), 60, 0.02, "neck");
        for (Tuning.Difficulty difficulty : Tuning.Difficulty.values()) {
            Tuning d = new Tuning().with(difficulty);
            double fastest = Simulator.death(d, null, false, Part.NECK, WoundType.DEEP, Part.NECK, WoundType.GUNSHOT, Part.GROIN,
                    WoundType.DEEP, Part.CHEST, WoundType.DEEP);
            check(fastest >= d.fastestSeconds - 1, "many wounds never kill faster than the cap");
        }
    }

    private static void treatment() {
        Tuning t = new Tuning();
        Body body = new Body();
        Wound w = body.add(new Wound(Part.LEFT_ARM, WoundType.LACERATION));
        Wound small = body.add(new Wound(Part.RIGHT_ARM, WoundType.SCRATCH));
        check(Treatment.RAG.worst(body, t) == w, "quick use takes the worst wound");
        Treatment.RAG.apply(body, w.part, w, t);
        check(body.bleeding(t) == 0, "a rag stops light bleeding");
        check(Treatment.RAG.worst(body, t) == small, "a clean dressing is not replaced");
        check(Treatment.BANDAGE.apply(body, w.part, w, t) == Treatment.Leftover.DIRTY_RAG, "an old rag comes back dirty");

        body = new Body();
        w = body.add(new Wound(Part.LEFT_HAND, WoundType.GUNSHOT));
        w.lodged = true;
        double open = body.bleeding(t);
        check(Advice.next(body, w, t) == Treatment.TWEEZERS && Treatment.SUTURE_KIT.fit(body, w.part, w, t) == 0,
                "the bullet comes out before the stitches");
        Treatment.BANDAGE.apply(body, w.part, w, t);
        check(body.bleeding(t) > open * 0.8 && body.bleeding(t) < open * 0.85, "a bandage only slows a heavy wound");
        Treatment.TOURNIQUET.apply(body, Part.LEFT_ARM, null, t);
        check(body.bleeding(t) < open * 0.07, "a tourniquet on the arm works for the hand");
        check(Treatment.TOURNIQUET.fit(body, Part.NECK, null, t) == 0, "no tourniquet around the neck");
        Treatment.TWEEZERS.apply(body, w.part, w, t);
        check(Advice.next(body, w, t) == Treatment.ANTISEPTIC, "then it is cleaned");
        Treatment.ANTISEPTIC.apply(body, w.part, w, t);
        check(Advice.next(body, w, t) == Treatment.SUTURE_KIT, "then it is stitched");
        Treatment.SUTURE_KIT.apply(body, w.part, w, t);
        check(body.bleeding(t) == 0, "stitches close it");
        check(Advice.next(body, w, t) == Treatment.BANDAGE, "then it is dressed");
        Treatment.BANDAGE.apply(body, w.part, w, t);
        check(Advice.next(body, w, t) == null && body.care(w) == 1, "a full treatment is complete");
        check(Treatment.REMOVE_TOURNIQUET.apply(body, Part.LEFT_ARM, null, t) == Treatment.Leftover.TOURNIQUET,
                "the tourniquet is not lost");

        // Every advised step can be done.
        for (WoundType type : WoundType.ALL) {
            Body one = new Body();
            Wound wound = one.add(new Wound(Part.RIGHT_LEG, type));
            int steps = 0;
            for (Treatment next = Advice.next(one, wound, t); next != null; next = Advice.next(one, wound, t)) {
                check(next.fit(one, wound.part, wound, t) > 0 && ++steps < 8, "advice for " + type.id + " leads to an end: " + next.id);
                next.apply(one, wound.part, wound, t);
            }
        }

        body = new Body();
        body.add(new Wound(Part.CHEST, WoundType.DEEP));
        double lost = body.tick(Surroundings.CALM, t), pressed = body.tick(new Surroundings(false, 14, true), t);
        near(pressed / lost, 0.5, 0.02, "pressing on the wound halves the bleeding");
        check(!body.mayRegenerate(0.5, t), "no natural healing while bleeding");
        body.wounds.clear();
        body.bloodLoss = 0.4;
        check(body.mayRegenerate(0.5, t) && !body.mayRegenerate(0.65, t), "health does not rise above what the blood allows");
        near(Treatment.BLOOD_BAG.health(body, t), 0.4, 0.001, "a blood bag gives back condition");
        Body potion = new Body();
        potion.add(new Wound(Part.CHEST, WoundType.DEEP));
        potion.bloodLoss = 0.6;
        potion.refill(0.9);
        near(potion.bloodLoss, 0.1, 0.001, "a potion brings back the blood");
        check(potion.wounds.size() == 1 && potion.bleeding(t) > 0, "a potion does not close wounds");
        potion.refill(0.5);
        near(potion.bloodLoss, 0.1, 0.001, "low health alone is no blood loss");
        Treatment.SALINE.apply(body, Part.CHEST, null, t);
        near(body.bloodLoss, 0.15, 0.001, "saline makes up for lost blood");

        body = new Body();
        w = body.add(new Wound(Part.LEFT_LEG, WoundType.BURN));
        body.tick(new Surroundings(true, 14, false), t);
        check(w.cooled, "water cools a burn");
        body.clear();
        check(body.healthy(), "a cleared body is healthy");
    }

    /** A dressing stays on healed skin, and that is all it does. */
    private static void dressingLeft() {
        Tuning t = new Tuning();
        for (WoundType type : WoundType.ALL) {
            for (boolean asleep : new boolean[]{false, true}) {
                Body body = new Body();
                Wound w = body.add(new Wound(Part.LEFT_ARM, type));
                boolean wrapped = Treatment.BANDAGE.fit(body, w.part, w, t) > 0;
                if (wrapped) {
                    w.dressing = Dressing.BANDAGE;
                }
                w.lodged = false;
                w.splinted = type == WoundType.FRACTURE;
                w.stitched = type.bleeding == WoundType.Bleeding.HEAVY;
                w.heal = 0.99999;
                w.dirt = 0.2;
                w.dressingDirt = 1;
                w.infection = type.open() ? 0.2 : 0;
                for (int i = 0; i < 60 && !body.wounds.isEmpty(); i++) {
                    if (asleep) {
                        body.sleep(14, t);
                    } else {
                        body.tick(Surroundings.CALM, t);
                    }
                }
                if (type == WoundType.EMBEDDED) {
                    check(body.wounds.size() == 1, "an object must come out first");
                    continue;
                }
                check(body.wounds.isEmpty() && body.healed.size() == (wrapped ? 1 : 0),
                        "only a dressing stays, a splint does not: " + type.id);
                if (!wrapped) {
                    check(type == WoundType.BRUISE || type == WoundType.FRACTURE, "what takes no dressing");
                    continue;
                }
                quiet(body, t, type.id);
                double lost = 0;
                for (int i = 0; i < 20_000; i++) {
                    lost += body.tick(new Surroundings(i % 2 == 0, 2, false), t);
                }
                check(lost == 0, "nor does it cost health, even filthy, wet and hungry");
                quiet(body, t, type.id);

                Body got = BodyWire.decode(BodyWire.encode(body, t), t);
                check(got.healed.size() == 1 && got.wounds.isEmpty() && got.healed.get(0).over && got.healed.get(0).id == w.id
                        && got.healed.get(0).dressing == Dressing.BANDAGE
                        && BodyWire.same(BodyWire.encode(got, t), BodyWire.encode(body, t)), "the client knows it");
                quiet(got, t, type.id);

                // The same wound at the same place is a new one, and has nothing to do with the old dressing.
                Wound fresh = Wounding.put(body, Part.LEFT_ARM, type, t);
                check(fresh != null && fresh != w && fresh.id != w.id && fresh.heal == 0 && !fresh.dressed() && body.wounds.size() == 1
                        && body.healed.size() == 1, "a new hit is a new wound");
                body.wounds.clear();
                for (int i = 0; i < t.woundsPerPart; i++) {
                    check(Wounding.put(body, Part.LEFT_ARM, WoundType.ALL[i], t) != null, "an old dressing takes no place for wounds");
                }
                check(body.byId(w.id) == w && Treatment.REMOVE_DRESSING.fit(body, w.part, w, t) > 0
                        && Treatment.REMOVE_DRESSING.fit(body, Part.HEAD, w, t) == 0, "it can be taken off, and only there");
                for (Treatment treatment : Treatment.ALL) {
                    check(!treatment.onWound || treatment == Treatment.REMOVE_DRESSING
                            || treatment.fit(body, w.part, w, t) == treatment.fit(body, w.part, null, t),
                            "nothing else treats it: " + treatment.id);
                    check(treatment.worst(body, t) != w, "quick use does not find it");
                }
                check(Treatment.REMOVE_DRESSING.apply(body, w.part, w, t) == Treatment.Leftover.DIRTY_BANDAGE && body.healed.isEmpty()
                        && body.byId(w.id) == null, "it comes back dirty, once");
                check(body.wounds.size() == (int) t.woundsPerPart, "and leaves the wounds alone");
            }
        }
        Body body = new Body();
        for (int i = 0; i < 9; i++) {
            Wound w = body.add(new Wound(i < 7 ? Part.HEAD : Part.CHEST, WoundType.SCRATCH));
            w.dressing = Dressing.RAG;
            body.wounds.clear();
            body.leave(w);
        }
        check(body.healed(Part.HEAD).size() == Body.OLD_DRESSINGS && body.healed(Part.HEAD).get(0).id == 4
                && body.healed(Part.CHEST).size() == 2, "the oldest of many falls off");
        check(BodyWire.encode(new Body(), t).length + 9 * (13 * (10 + Body.OLD_DRESSINGS) + 40) <= 2048 ,
                "the largest body fits into one packet");
        body.clear();
        check(body.healed.isEmpty(), "a new life has no dressings");
    }

    /** Nothing in the body, the icons, the news and the figure knows of a wound. */
    private static void quiet(Body body, Tuning t, String what) {
        check(body.healthy() && body.effects(t) == Body.Effects.NONE && body.pain(t) == 0 && body.bleeding(t) == 0
                && body.worstInfection() == 0 && body.sprintSeconds(t) == 0
                && body.mayRegenerate(0.9, t), "a body with an old dressing is healthy: " + what);
        for (EffectRow.Sign sign : EffectRow.Sign.ALL) {
            check(sign.stage(body, t) == 0, "no icon");
        }
        Changes changes = new Changes();
        changes.read(new Body(), t);
        check(changes.read(body, t).isEmpty(), "no line");
        for (Part part : Part.ALL) {
            check(dev.tmoa.health.ui.Mark.of(body, part, t) == dev.tmoa.health.ui.Mark.UNTOUCHED
                    && Advice.state(body, part, t) == Advice.State.FINE, "no mark on the small figure");
        }
        check(Treatment.EMPTY_BLOOD_BAG.fit(body, Part.CHEST, null, t) > 0, "and may give blood");
        check(MainLine.of(body, 1, t).equals("dressing_left"), "only the screen tells of it");
    }

    /** A closed wound takes no dirt, so what is clean stays clean and what is infected gets no worse from an old dressing. */
    private static void closed() {
        for (Tuning.Difficulty difficulty : Tuning.Difficulty.values()) {
            Tuning t = new Tuning().with(difficulty);
            for (WoundType type : WoundType.ALL) {
                for (Dressing dressing : Dressing.ALL) {
                    for (int food : new int[]{2, 10, 20}) {
                        for (double infection : new double[]{0, 0.2, 0.24, 0.26, 0.35, 0.45, 0.6}) {
                            for (double dirt : new double[]{0, 0.2, 0.29, 0.6}) {
                                if (!type.open() || type == WoundType.EMBEDDED) {
                                    continue;
                                }
                                Body body = new Body();
                                Wound w = body.add(new Wound(Part.LEFT_ARM, type));
                                w.stitched = type.bleeding == WoundType.Bleeding.HEAVY;
                                w.heal = 1;
                                w.infection = infection;
                                w.dirt = dirt;
                                w.dressing = dressing;
                                w.dressingDirt = dressing == Dressing.NONE ? 0 : 1;
                                for (int i = 0; i < 9000 && !body.wounds.isEmpty(); i++) {
                                    body.tick(new Surroundings(i % 3 == 0, food, false), t);
                                    check(body.wounds.isEmpty() || w.dirt == dirt, "no dirt gets into closed skin");
                                }
                                if (infection < 0.25 || infection < 0.5 && dirt <= t.harmlessDirt) {
                                    check(body.wounds.isEmpty() && body.worstInfection() == 0,
                                            "a closed wound without dirt gets well by itself: " + type.id + " " + infection);
                                    continue;
                                }
                                // Infected when it closed: it stays, is seen, and can be cured.
                                check(type == WoundType.SCRATCH || body.wounds.size() == 1 && w.infection >= 0.25,
                                        "an infection does not vanish with the skin: " + type.id);
                                if (!body.wounds.isEmpty()) {
                                    check(Treatment.ANTIBIOTICS.fit(body, w.part, null, t) > 0
                                            && Treatment.ANTISEPTIC.fit(body, w.part, w, t) > 0, "and it can be treated");
                                    Treatment.ANTISEPTIC.apply(body, w.part, w, t);
                                    for (int dose = 0; dose < 3 && !body.wounds.isEmpty(); dose++) {
                                        Treatment.ANTIBIOTICS.apply(body, w.part, null, t);
                                        for (int i = 0; i < t.antibioticSeconds; i++) {
                                            body.tick(new Surroundings(false, food, false), t);
                                        }
                                    }
                                    check(body.wounds.isEmpty(), "then it is over");
                                }
                                check(body.healed.size() == (dressing == Dressing.NONE ? 0 : 1), "and the dressing stays");
                            }
                        }
                    }
                }
            }
        }
    }

    private static void wipes() {
        Tuning t = new Tuning();
        Treatment wipe = Treatment.ALCOHOL_WIPE;
        for (WoundType type : WoundType.ALL) {
            Body body = new Body();
            Wound w = body.add(new Wound(Part.LEFT_ARM, type));
            int used = 0;
            while (wipe.fit(body, w.part, w, t) > 0) {
                check(wipe.apply(body, w.part, w, t) == Treatment.Leftover.NONE && ++used < 5, "a wipe is used up");
            }
            int wanted = switch (type) {
                case BRUISE, SPRAIN, FRACTURE -> 0;
                case BITE, DEEP, GUNSHOT, EMBEDDED -> 2;
                default -> 1;
            };
            check(used == wanted, type.id + " takes " + used + " wipes");
            check(used == 0 || w.cleanSeconds > 0 && w.lodged == (type == WoundType.EMBEDDED), "and is clean then: " + type.id);
        }
        Body body = new Body();
        Wound bite = body.add(new Wound(Part.LEFT_ARM, WoundType.BITE));
        wipe.apply(body, bite.part, bite, t);
        check(Advice.next(body, bite, t) == Treatment.ANTISEPTIC, "after one wipe the screen still asks to clean a bite");
        bite.infection = 0.4;
        bite.dirt = 0;
        bite.cleanSeconds = 0;
        check(wipe.fit(body, bite.part, bite, t) == 0 && Treatment.ANTISEPTIC.fit(body, bite.part, bite, t) > 0,
                "only antiseptic works against an infection");
        bite.cleanSeconds = 50;
        bite.dirt = 0.03;
        wipe.apply(body, bite.part, bite, t);
        check(bite.cleanSeconds == t.wipeSeconds && t.wipeSeconds < t.antisepticSeconds && bite.infection == 0.4
                && wipe.seconds < Treatment.ANTISEPTIC.seconds, "quicker and weaker than antiseptic");

        // Wiped and dressed, then left alone.
        Body cut = new Body();
        Wound w = cut.add(new Wound(Part.LEFT_ARM, WoundType.LACERATION));
        check(Advice.next(cut, w, t) == Treatment.ANTISEPTIC, "a cut asks to be cleaned");
        wipe.apply(cut, w.part, w, t);
        check(Advice.next(cut, w, t) == Treatment.BANDAGE, "a wipe is enough for it");
        Treatment.RAG.apply(cut, w.part, w, t);
        check(w.dirt == 0, "a rag brings no dirt into a wiped wound");
        Treatment.BANDAGE.apply(cut, w.part, w, t);
        for (int i = 0; i < 3000 && !cut.wounds.isEmpty(); i++) {
            cut.tick(Surroundings.CALM, t);
            check(w.infection < 0.25, "a wiped and dressed cut stays clean");
        }
        check(cut.wounds.isEmpty(), "and heals");
    }

    /** Prints the table of DESIGN.md, and keeps every single trouble bearable. */
    private static void weakness() {
        Tuning t = new Tuning();
        StringBuilder out = new StringBuilder("weaker blows:");
        for (WoundType type : WoundType.ALL) {
            Body body = new Body();
            Wound w = body.add(new Wound(Part.RIGHT_ARM, type));
            double open = body.effects(t).weak();
            w.splinted = type == WoundType.FRACTURE;
            w.dressing = type == WoundType.SPRAIN ? Dressing.BANDAGE : Dressing.NONE;
            out.append(String.format(java.util.Locale.ROOT, " %s %.0f/%.0f,", type.id, 100 * open, 100 * body.effects(t).weak()));
            check(open < 0.4 && (type != WoundType.SCRATCH && type != WoundType.BRUISE || open < 0.03),
                    "one wound of the arm leaves most of the strength: " + type.id);
        }
        for (Illnesses.Kind kind : Illnesses.Kind.ALL) {
            double before = 0;
            for (int stage = 1; stage <= kind.worst; stage++) {
                Body body = new Body();
                body.ill.set(kind, stage, t);
                double weak = body.effects(t).weak();
                out.append(String.format(java.util.Locale.ROOT, " %s_%d %.0f,", kind.id, stage, 100 * weak));
                check(weak >= before && weak <= 0.25, "an illness grows and stays bearable: " + kind.id + " " + stage);
                before = weak;
            }
        }
        System.out.println(out);
    }

    private static void interrupts(Path folder) throws Exception {
        try (var files = Files.list(folder)) {
            for (Path file : (Iterable<Path>) files::iterator) {
                String name = file.getFileName().toString().replace(".json", "");
                check(Simulator.read(folder, name).interrupts() != (name.equals("ignore") || name.equals("frost")),
                        "only cold and what makes no wound let a treatment go on: " + name);
            }
        }
        java.util.List<String> quiet = Simulator.read(folder, "ignore").damageTypes();
        for (String type : new String[]{"tmoa_health:blood_loss", "tmoa_health:blood_poisoning", "minecraft:starve", "minecraft:magic",
                "minecraft:wither", "tmoa_outbreak:cold",
                "tmoa_outbreak:heat", "tmoa_outbreak:infection"}) {
            check(quiet.contains(type), type + " does not interrupt");
        }
        check(Simulator.read(folder, "frost").damageTypes().contains("#minecraft:is_freezing"), "powder snow does not interrupt");
        check(Simulator.read(folder, "shock").ignore(), "a shock interrupts but makes no wound");
    }

    private static void heat() {
        Tuning t = new Tuning();
        Body body = new Body();
        body.heat = -0.8;
        near(Treatment.HEAT_PACK.heat(body, t), 0.3, 0.001, "a heat pack warms");
        check(Treatment.COOLING_CLOTH.heat(body, t) == 0, "a cooling cloth does not cool the freezing");
        body.heat = -0.1;
        near(Treatment.HEAT_PACK.heat(body, t), 0.1, 0.001, "never past comfortable");
        body.heat = 0.8;
        near(-Treatment.COOLING_CLOTH.heat(body, t), 0.3, 0.001, "a cooling cloth cools");
        check(Treatment.HEAT_PACK.heat(body, t) == 0 && Treatment.BANDAGE.heat(body, t) == 0, "nothing else changes the heat");
        body.heat = 0;
        check(Treatment.HEAT_PACK.heat(body, t) == 0 && Treatment.COOLING_CLOTH.heat(body, t) == 0, "no change, no event");
    }

    private static void armour(Path folder) throws Exception {
        Tuning t = new Tuning();
        Profile zombie = Simulator.read(folder, "zombie");
        Random random = new Random(3);
        Body body = new Body();
        int stopped = 0, wounds = 0;
        for (int i = 0; i < 40_000; i++) {
            body.clear();
            Wound wound = Wounding.hit(body, zombie, Part.CHEST, 3, 0.9, 0, t, random::nextDouble);
            if (body.armourStopped) {
                throw new AssertionError("nothing is stopped without armour");
            }
            body.clear();
            wound = Wounding.hit(body, zombie, Part.CHEST, 3, 0.9, 6, t, random::nextDouble);
            if (wound != null && body.armourStopped) {
                throw new AssertionError("a wound and stopped at once");
            }
            stopped += body.armourStopped ? 1 : 0;
            wounds += wound != null ? 1 : 0;
        }
        near(stopped / (double) (stopped + wounds), 0.48, 0.03, "share of wounds an iron chestplate stops");
        body.armourStopped = true;
        Wounding.hit(body, Simulator.read(folder, "ignore"), Part.CHEST, 3, 0.9, 6, t, random::nextDouble);
        check(!body.armourStopped, "the flag belongs to the last hit only");
    }

    private static void infection() {
        Tuning t = new Tuning();
        for (WoundType type : new WoundType[]{WoundType.LACERATION, WoundType.BURN}) {
            for (Tuning.Difficulty difficulty : new Tuning.Difficulty[]{Tuning.Difficulty.EASY, Tuning.Difficulty.NORMAL}) {
                var fed = Simulator.infection(new Tuning().with(difficulty), type, Treatment.RAG, false, false);
                check(fed.size() <= 3, "a neglected " + type.id + " gives a fever at worst on " + difficulty);
                check(difficulty == Tuning.Difficulty.EASY || fed.size() == 3, "but neglect still matters: " + type.id);
                check(Simulator.infection(new Tuning().with(difficulty), type, Treatment.RAG, false, false, 3).size() == 5,
                        "it can still kill the starving: " + type.id + " on " + difficulty);
            }
        }
        Tuning hard = new Tuning().with(Tuning.Difficulty.HARD), before = Simulator.old(Tuning.Difficulty.HARD);
        for (WoundType type : WoundType.ALL) {
            check(Simulator.infection(hard, type, Treatment.RAG, false, false)
                    .equals(Simulator.infection(before, type, Treatment.RAG, false, false)), "hard is as it was: " + type.id);
        }
        Body ill = new Body();
        Wound fever = ill.add(new Wound(Part.CHEST, WoundType.LACERATION));
        fever.heal = 1;
        fever.infection = 0.8;
        double early = ill.effects(t).slow();
        fever.infection = 0.95;
        check(ill.effects(t).slow() > early + 0.14 && ill.effects(t).weak() > 0.22, "a long fever weakens badly");
        Body got = BodyWire.decode(BodyWire.encode(ill, t), t);
        near(got.effects(t).slow(), ill.effects(t).slow(), 0.05, "the client knows of the long fever");
        check(Simulator.infection(t, WoundType.LACERATION, Treatment.BANDAGE, false, true).isEmpty(),
                "a cleaned and dressed laceration heals");
        // A rag no longer secures stitches. Use a non-sterile bandage to isolate infection from rebleeding.
        var dirty = Simulator.infection(t, WoundType.DEEP, Treatment.BANDAGE, true, false);
        check(dirty.size() == 5 && dirty.get(0) > 10 && dirty.get(3) > 50, "a neglected deep wound becomes infected slowly");
        Body body = new Body();
        Wound w = body.add(new Wound(Part.CHEST, WoundType.BITE));
        w.infection = 0.9;
        w.dressing = Dressing.STERILE;
        w.dirt = 0;
        Treatment.ANTIBIOTICS.apply(body, Part.CHEST, null, t);
        for (int i = 0; i < t.antibioticSeconds; i++) {
            body.tick(Surroundings.CALM, t);
        }
        check(w.infection < 0.25, "one dose of antibiotics cures a fever");
        body = new Body();
        w = body.add(new Wound(Part.CHEST, WoundType.SCRATCH));
        w.infection = 0.4;
        w.dirt = 1;
        double health = 1;
        for (int i = 0; i < 12_000; i++) {
            health -= body.tick(new Surroundings(true, 2, false), t);
        }
        check(health == 1, "not even a dirty scratch kills");
    }

    private static void effects() {
        Tuning t = new Tuning();
        Body body = new Body();
        check(body.effects(t) == Body.Effects.NONE, "a healthy body has no effects");
        Wound w = body.add(new Wound(Part.LEFT_LEG, WoundType.FRACTURE));
        double broken = body.effects(t).slow();
        w.splinted = true;
        check(broken > 0.25 && body.effects(t).slow() < broken * 0.6 && body.effects(t).weak() < 0.1, "a broken leg slows, a splint helps");
        for (Part part : Part.ALL) {
            for (int i = 0; i < 4; i++) {
                body.add(new Wound(part, WoundType.ALL[(part.ordinal() + i * 3) % WoundType.ALL.length]));
            }
        }
        Body.Effects worst = body.effects(t);
        check(worst.slow() <= 0.6 && worst.weak() <= 0.6 && worst.mining() <= 0.7 && worst.haze() <= 1, "no effect ever stops the player");
        check(body.sprintSeconds(t) >= t.chestSprintSeconds, "sprinting stays possible");
        double pain = body.pain(t);
        body.painkillerSeconds = 100;
        near(body.pain(t), pain * t.painkillerLeft, 0.001, "painkillers");
    }

    private static void wire() {
        Tuning t = new Tuning();
        Body body = Preview.wounded();
        body.tourniquet[1] = 500;
        body.antibioticSeconds = 30;
        int[] sent = BodyWire.encode(body, t);
        Body got = BodyWire.decode(sent, t);
        check(BodyWire.same(sent, BodyWire.encode(got, t)), "a body survives the network");
        check(got.bleedingLevel(t) == body.bleedingLevel(t) && got.wounds.size() == body.wounds.size(),
                "the client sees the same bleeding");
        for (int i = 0; i < body.wounds.size(); i++) {
            check(Advice.next(got, got.wounds.get(i), t) == Advice.next(body, body.wounds.get(i), t), "the client gives the same advice");
        }
        BodyWire.decode(new int[]{1, 2}, t);
        BodyWire.decode(new int[40], t);
        int[] nonsense = new int[13 + 9];
        java.util.Arrays.fill(nonsense, Integer.MAX_VALUE);
        BodyWire.decode(nonsense, t);
        // A slow wound must not send a packet every second.
        Body slow = new Body();
        Wound w = slow.add(new Wound(Part.CHEST, WoundType.LACERATION));
        w.dressing = Dressing.BANDAGE;
        int packets = 0;
        int[] last = null;
        for (int second = 0; second < 1200; second++) {
            slow.tick(Surroundings.CALM, t);
            int[] now = BodyWire.encode(slow, t);
            packets += last == null || !BodyWire.same(last, now) ? 1 : 0;
            last = now;
        }
        check(packets < 60, "few packets for a healing wound: " + packets + " in 20 minutes");
    }

    private static void figure() {
        for (BodyFigure figure : BodyFigure.values()) {
            for (Part part : Part.ALL) {
                int[] b = figure.box(part);
                check(b[0] >= 0 && b[1] >= 0 && b[0] + b[2] <= figure.width && b[1] + b[3] <= figure.height,
                        "the picture of " + part.id + " fits");
                check(figure.at(b[0] + b[2] / 2.0, b[1] + b[3] / 2.0) == part, "a click on " + part.id + " finds it");
                for (Part other : Part.ALL) {
                    int[] o = figure.box(other);
                    check(other == part || b[0] + b[2] < o[0] || o[0] + o[2] < b[0] || b[1] + b[3] < o[1] || o[1] + o[3] < b[1],
                            part.id + " keeps a gap to " + other.id);
                }
            }
        }
        check(BodyFigure.LARGE.at(1, 1) == null, "the corner is empty");
    }

    /** The first news of a life and a wound after it. Version 0.1.1 crashed here in the game. */
    private static void changes() {
        Tuning t = new Tuning();
        for (WoundType type : WoundType.ALL) {
            Changes changes = new Changes();
            Body body = new Body();
            check(changes.read(body, t).isEmpty(), "nothing to say about a healthy body");
            Wound w = body.add(new Wound(Part.CHEST, type));
            var news = changes.read(BodyWire.decode(BodyWire.encode(body, t), t), t);
            check(news.size() == 1 && news.get(0).kind() == Changes.Kind.WOUND && news.get(0).wound().type == type,
                    "a new wound is told: " + type.id);
            check(changes.read(body, t).isEmpty(), "but only once");
            w.heal = 0.5;
            check(changes.read(body, t).isEmpty(), "healing is no bad news");
            w.heal = 0.2;
            check(changes.read(body, t).size() == 1, "a wound that opens again is told");
        }
        Changes changes = new Changes();
        Body body = new Body();
        body.add(new Wound(Part.CHEST, WoundType.BITE)).infection = 0.6;
        check(changes.read(body, t).isEmpty(), "old wounds at login are no news");
        body.add(new Wound(Part.NECK, WoundType.DEEP));
        body.tourniquet[0] = t.tourniquetSeconds + 1;
        body.bloodLoss = 0.4;
        body.wounds.get(0).infection = 0.8;
        var kinds = changes.read(body, t).stream().map(Changes.Change::kind).toList();
        check(kinds.equals(java.util.List.of(Changes.Kind.NECK, Changes.Kind.INFECTION, Changes.Kind.TOURNIQUET, Changes.Kind.BLOOD)),
                "all bad news at once: " + kinds);
        changes.forget();
        check(changes.read(body, t).isEmpty(), "a new life starts without memory");
    }

    /** Without hearts the fading must come early enough, for every bleeding wound at every place and with little health. */
    private static void sight() {
        check(Sight.fade(0, 1, 0) == 0 && Sight.danger(0, 1, 0) == 0, "a healthy player sees clearly");
        check(Sight.fade(0, 0.15, 0) > 0.3, "a player near death sees it without bleeding too");
        for (Tuning.Difficulty difficulty : Tuning.Difficulty.values()) {
            Tuning t = new Tuning().with(difficulty);
            for (WoundType type : WoundType.ALL) {
                for (Part part : new Part[]{Part.CHEST, Part.NECK, Part.GROIN}) {
                    for (double start : new double[]{1, 0.6, 0.3}) {
                        Body body = new Body();
                        body.add(new Wound(part, type));
                        double condition = start;
                        int seen = -1, warned = -1, second = 0;
                        for (; second < 3000 && condition > 0; second++) {
                            double rate = body.bleeding(t);
                            seen = seen < 0 && Sight.fade(body.bloodLoss, condition, rate) >= 0.3 ? second : seen;
                            warned = warned < 0 && Sight.danger(body.bloodLoss, condition, rate) > 0 ? second : warned;
                            condition -= body.tick(Surroundings.CALM, t);
                        }
                        String who = type.id + " at " + part.id + " from " + start + " on " + difficulty;
                        if (condition <= 0 && body.worstInfection() < 1) {
                            check(seen >= 0 && (seen <= 1 || second - seen >= 100),
                                    "the fading comes in time: " + who + ", " + (second - seen) + " s before death");
                            check(warned >= 0 && (warned <= 1 || second - warned >= 55),
                                    "the warning comes in time: " + who + ", " + (second - warned) + " s before death");
                        }
                    }
                }
            }
        }
    }

    /** Whatever was said before, the last seconds are told once more and look clearly darker, for bleeding and for illness. */
    private static void lastSeconds() {
        for (Tuning.Difficulty difficulty : Tuning.Difficulty.values()) {
            Tuning t = new Tuning().with(difficulty);
            for (int way = 0; way < 4; way++) {
                Body body = new Body();
                if (way < 2) {
                    body.add(new Wound(way == 0 ? Part.NECK : Part.CHEST, WoundType.DEEP));
                } else {
                    body.heat = way == 2 ? -1 : 1;
                    body.ill.set(way == 2 ? Illnesses.Kind.HYPOTHERMIA : Illnesses.Kind.HEAT, way == 2 ? 3 : 2, t);
                }
                Sight.LastCall call = new Sight.LastCall();
                java.util.List<Integer> said = new java.util.ArrayList<>();
                java.util.List<Double> dark = new java.util.ArrayList<>();
                double health = 20, owed = 0, shown = 0;
                int tick = 0;
                // Like the game: the client knows the health in steps of a quarter heart.
                for (; health > 0.01 && tick < 100_000; tick++) {
                    double rate = body.bleeding(t) + body.ill.loss(body, t), wanted = Sight.dark(health / 20, rate), before = shown;
                    shown = Sight.ease(shown, wanted);
                    check(Math.abs(shown - before) <= 0.0251, "the darkness never jumps");
                    dark.add(shown);
                    if (call.due(health / 20, rate)) {
                        said.add(tick);
                    }
                    if (tick % 20 == 19) {
                        owed += 20 * body.tick(Surroundings.CALM, t);
                        if (owed >= 0.5 || health <= 1) {
                            health -= owed;
                            owed = 0;
                        }
                    }
                }
                String who = "way " + way + " on " + difficulty;
                check(said.size() == 1, "the last warning comes once: " + who + " " + said);
                double left = (tick - said.get(0)) / 20.0;
                check(left >= 18 && left <= 32, "about 25 seconds before death: " + who + ", " + left);
                check(dark.get(tick - 1) > 0.85 && dark.get(tick - 20 * 15) > 0.55, "the last stretch is clearly darker: " + who);
                check(tick < 20 * 50 || dark.get(tick - 20 * 45) == 0, "and only the last stretch: " + who);
            }
        }
        Sight.LastCall call = new Sight.LastCall();
        check(call.due(0.1, 0.005) && !call.due(0.1, 0.005) && !call.due(0.1, 0.003), "small changes do not repeat it");
        check(!call.due(0.1, 0) && call.due(0.1, 0.005), "a new danger after a bandage does");
        double shown = 1;
        for (int i = 0; i < 41; i++) {
            shown = Sight.ease(shown, Sight.dark(0.1, 0));
        }
        check(shown < 1e-9, "after a bandage the darkness is gone in two seconds");
        check(Sight.dark(1, 0) == 0 && Sight.dark(0.05, 0) == 0, "without a loss there is none");
    }

    private static void sutures() {
        Tuning t = new Tuning();
        for (WoundType kind : new WoundType[]{WoundType.DEEP, WoundType.GUNSHOT}) {
            for (Treatment thread : new Treatment[]{Treatment.SUTURE_KIT, Treatment.SURGICAL_STITCH}) {
                for (double progress : new double[]{0.1, 0.4, 0.75, 0.9999}) {
                    Body patient = new Body();
                    Wound wound = patient.add(new Wound(Part.LEFT_LEG, kind));
                    thread.apply(patient, wound.part, wound, t);
                    wound.heal = progress;
                    wound.infection = 0.13;
                    wound.dressing = Dressing.BANDAGE;
                    Treatment pull = Treatment.REMOVE_STITCHES;
                    check(pull.fit(patient, wound.part, wound, t) > 0, "select either thread");
                    check(pull.fit(patient, Part.CHEST, wound, t) == 0, "do not pull another part");
                    check(pull.apply(patient, wound.part, wound, t) == Treatment.Leftover.DIRTY_BANDAGE, "return dirty wrap");
                    check(wound.heal == 0 && !wound.stitched && !wound.manualStitches
                            && patient.bleeding(t) > 0, "reopen even past impact threshold");
                    check(wound.infection == 0.13 && patient.wounds.contains(wound), "preserve wound and infection");
                    check(pull.fit(patient, wound.part, wound, t) == 0, "cannot remove twice");
                    check(Treatment.SUTURE_KIT.fit(patient, wound.part, wound, t) > 0, "can restitch");
                }
            }
        }
        for (Treatment method : new Treatment[]{Treatment.SUTURE_KIT, Treatment.SURGICAL_STITCH}) {
            for (boolean wrap : new boolean[]{true, false}) {
                Body b = new Body();
                Wound cut = b.add(new Wound(Part.CHEST, WoundType.DEEP));
                method.apply(b, cut.part, cut, t);
                boolean manual = method == Treatment.SUTURE_KIT;
                check(BodyWire.decode(BodyWire.encode(b, t), t).byId(cut.id).manualStitches == manual, "thread selection");
                if (wrap) {
                    Treatment.BANDAGE.apply(b, cut.part, cut, t);
                }
                cut.heal = 0.99999;
                Treatment remove = Treatment.REMOVE_STITCHES;
                check(remove.fit(b, cut.part, cut, t) > 0, "both threads allow early removal");
                check(remove.worst(b, t) == null, "no accidental removal via quick use");
                b.sleep(20, t);
                check(b.wounds.isEmpty() && cut.stitched == manual && b.bleeding(t) == 0, "healed stitches");
                b = BodyWire.decode(BodyWire.encode(b, t), t);
                check(b.healed.size() == (manual || wrap ? 1 : 0), "only retained supplies");
                if (manual) {
                    cut = b.byId(cut.id);
                    if (wrap) {
                        Treatment.REMOVE_DRESSING.apply(b, cut.part, cut, t);
                    }
                    check(remove.worst(b, t) == cut && Advice.next(b, cut, t) == remove, "tweezers after healing");
                    remove.apply(b, cut.part, cut, t);
                    check(b.healed.isEmpty() && b.bleeding(t) == 0, "clean removal");
                }
            }
        }
        for (WoundType type : new WoundType[]{WoundType.DEEP, WoundType.GUNSHOT}) {
            Body b = new Body();
            Wound w = b.add(new Wound(Part.LEFT_ARM, type));
            double open = b.bleeding(t);
            Treatment.BANDAGE.apply(b, w.part, w, t);
            b.sleep(20, t);
            check(w.heal == 0 && Math.abs(b.bleeding(t) / open - 0.825) < 1e-8, "a wrap alone cannot close it");
            double pain = b.pain(t);
            Treatment.SUTURE_KIT.apply(b, w.part, w, t);
            check(w.exposed() && b.bleeding(t) == 0 && b.pain(t) > pain, "stitches hurt and stop bleeding");
            check(Advice.next(b, w, t) == Treatment.BANDAGE, "cover even an unclean stitch");
            check(Treatment.RAG.fit(b, w.part, w, t) == 0, "a rag will not secure stitches");
            for (int i = 0; i < 300; i++) {
                b.tick(Surroundings.CALM, t);
            }
            check(w.stitched && w.heal > 0 && b.bleeding(t) == 0, "no deadline, exposed stitches heal");
            Body synced = BodyWire.decode(BodyWire.encode(b, t), t);
            check(synced.wounds.getFirst().exposed(), "client sees exposed sutures");
            check(Stitches.classify(true, false, true, 5.99, 10) == Impact.NONE, "short fall");
            check(Stitches.classify(true, false, true, 6, 1) == Impact.FALL, "six blocks");
            check(Stitches.classify(true, false, true, 7, 0) == Impact.NONE, "no health damage");
            check(Stitches.classify(false, true, true, 0, 9) == Impact.BLAST, "blast gets one roll");
            check(Stitches.classify(false, false, true, 0, 7.99) == Impact.NONE, "ordinary hit");
            check(Stitches.classify(false, false, false, 0, 12) == Impact.NONE, "non-impact");
            check(Stitches.classify(false, false, true, 0, 8) == Impact.HEAVY, "four hearts");
            near(Stitches.distance(5.688389, 0.311611), 6, 0.0001, "six block landing step");
            near(Stitches.distance(4.844478, 0.155522), 5, 0.0001, "five block landing step");
            near(Stitches.distance(0, 70), 0, 0.0001, "no airborne distance");
            near(Stitches.distance(6.1, 0), 6.1, 0.0001, "unknown landing step");
            for (Part location : Part.ALL) {
                for (Impact impact : Impact.values()) {
                    for (Dressing dressing : Dressing.ALL) {
                        Wound cut = new Wound(location, type);
                        cut.dressing = dressing;
                        cut.stitched = true;
                        double expected = switch (impact) {
                            case NONE -> 0;
                            case FALL -> location.isLeg() ? 0.2 : 0;
                            case BLAST -> location == Part.LEFT_ARM ? 0.4 : 0;
                            case HEAVY -> location == Part.LEFT_ARM ? 0.5 : 0;
                        };
                        if (dressing == Dressing.NONE || dressing == Dressing.RAG) {
                            expected *= 1.5;
                        }
                        for (double heal : new double[]{0, 0.1, 0.2, 0.39, 0.4, 0.8, 1}) {
                            cut.heal = heal;
                            near(Stitches.risk(cut, impact, Part.LEFT_ARM), expected * Math.max(0, 1 - 2.5 * heal), 1e-8, "risk");
                        }
                    }
                }
            }
            check(!Stitches.apply(b, Impact.FALL, Part.LEFT_ARM, () -> 0), "landing spares arms");
            check(!Stitches.apply(b, Impact.BLAST, Part.RIGHT_ARM, () -> 0), "blast respects side");
            check(!Stitches.apply(b, Impact.HEAVY, w.part, () -> 0.99), "failed roll");
            check(Stitches.apply(b, Impact.HEAVY, w.part, () -> 0), "direct heavy hit");
            check(!w.stitched && b.bleeding(t) == open && b.ache > 0, "blood and pain resume");
            check(Treatment.SUTURE_KIT.fit(b, w.part, w, t) > 0, "restitch after tear");
            check(!Stitches.apply(b, Impact.HEAVY, w.part, () -> 0), "no second tear");
            for (Treatment cover : new Treatment[]{Treatment.BANDAGE, Treatment.STERILE_BANDAGE, Treatment.FIRST_AID_KIT}) {
                b = new Body();
                w = b.add(new Wound(Part.CHEST, type));
                Treatment.SUTURE_KIT.apply(b, w.part, w, t);
                Treatment.PAINKILLERS.apply(b, w.part, w, t);
                check(b.pain(t) < pain, "analgesia reduces post-stitch pain");
                cover.apply(b, w.part, w, t);
                for (int i = 0; i < 150; i++) {
                    b.tick(Surroundings.CALM, t);
                }
                check(w.stitched && !w.exposed() && w.heal > 0 && b.bleeding(t) == 0, "secure with " + cover);
                check((w.infection > 0) == (cover == Treatment.BANDAGE), "infection prevention " + cover);
            }
        }
        HealthView screen = new HealthView();
        screen.body = new Body();
        Wound target = screen.body.add(new Wound(Part.LEFT_ARM, WoundType.DEEP));
        screen.select(target.part);
        screen.stock.put(Treatment.SUTURE_KIT, 5);
        for (int count : new int[]{0, 1, 16}) {
            screen.threadCount = count;
            Page page = new Page();
            screen.draw(page, 427, 240, 0, 0);
            check(page.said.contains("tmoa_health.message.need_thread") == (count == 0), "thread warning");
            boolean canStitch = false;
            for (int y = 0; y < 240; y += 4) {
                for (int x = 245; x < 360; x += 8) {
                    HealthView.Request request = screen.click(x, y);
                    canStitch |= request != null && request.treatment() == Treatment.SUTURE_KIT;
                }
            }
            check(canStitch == (count > 0), "thread required on screen");
            screen.surgicalCount = 16;
            screen.draw(new Page(), 427, 240, 0, 0);
            boolean standard = false, surgical = false;
            for (int y = 0; y < 240; y += 4) {
                for (int x = 245; x < 360; x += 8) {
                    HealthView.Request request = screen.click(x, y);
                    standard |= request != null && request.treatment() == Treatment.SUTURE_KIT;
                    surgical |= request != null && request.treatment() == Treatment.SURGICAL_STITCH;
                }
            }
            check(surgical && standard == (count > 0), "select the available thread types");
            screen.surgicalCount = 0;
        }
    }

    /** The screen draws in every state, names one thing and starts at the worst part. */
    private static void view() {
        sutures();
        Tuning t = new Tuning();
        HealthView view = new HealthView();
        Page page = new Page();
        view.draw(page, 427, 240, 0, 0);
        check(page.said.contains("tmoa_health.main.fine") && !page.said.contains("tmoa_health.status.pain"),
                "a healthy screen is short: " + page.said);
        // The body of a patient may come later than the screen.
        view.body = Preview.wounded();
        view.body.add(new Wound(Part.NECK, WoundType.LACERATION));
        view.condition = 0.4;
        view.draw(page, 427, 240, 0, 0);
        check(view.selected() == Part.LEFT_ARM || view.selected() == Part.NECK, "the most urgent part is chosen: " + view.selected());
        check(page.said.contains("tmoa_health.main.neck"), "the neck comes first");
        for (Treatment treatment : Treatment.ALL) {
            view.stock.put(treatment, 1);
        }
        int requests = 0;
        for (Part part : Part.ALL) {
            view.select(part);
            for (int[] size : new int[][]{{427, 240}, {320, 240}, {640, 360}}) {
                view.draw(page, size[0], size[1], size[0] * 2 / 3, size[1] * 3 / 4);
                check(page.outside(size[0], size[1]) == null, "everything stays inside: " + page.outside(size[0], size[1]));
                HealthView.Request request = view.click(size[0] * 2 / 3.0, size[1] * 3 / 4.0);
                requests += request == null ? 0 : 1;
                check(request == null || request.part() == part, "a button treats the chosen part");
            }
        }
        check(requests > 0, "a click on a button asks for a treatment");
        view.running = Treatment.SUTURE_KIT;
        view.progress = 0.5;
        view.draw(page, 427, 240, 0, 0);
        check(page.said.contains("tmoa_health.screen.hold_still"), "a treatment shows its progress");
        Body body = new Body();
        String[] order = new String[6];
        Wound w = body.add(new Wound(Part.CHEST, WoundType.LACERATION));
        order[0] = MainLine.of(body, 1, t);
        w.dressing = Dressing.BANDAGE;
        w.dirt = 0;
        order[1] = MainLine.of(body, 1, t);
        w.infection = 0.8;
        order[2] = MainLine.of(body, 1, t);
        w.infection = 1;
        order[3] = MainLine.of(body, 1, t);
        body.clear();
        order[4] = MainLine.of(body, 0.5, t);
        body.add(new Wound(Part.CHEST, WoundType.FRACTURE));
        order[5] = MainLine.of(body, 1, t);
        check(String.join(" ", order).equals("bleeding healing fever poisoned weak healing"),
                "the most important line: " + String.join(" ", order));
    }

    private static void hypothermia() {
        Illnesses.Kind kind = Illnesses.Kind.HYPOTHERMIA;
        for (Tuning.Difficulty difficulty : Tuning.Difficulty.values()) {
            Tuning t = new Tuning().with(difficulty);
            Simulator.Stay bare = new Simulator.Stay(t).stay(Simulator.snow(true, 0, 0), false, 600);
            check(bare.began(kind, 1) >= 30 && bare.began(kind, 1) <= 90, "the first sign warns early: " + bare.began(kind, 1));
            check(bare.cost < 0 && difficulty == Tuning.Difficulty.EASY || bare.cost > 240,
                    "but even without clothes it takes minutes until cold costs something: " + bare.cost);
            check(difficulty == Tuning.Difficulty.EASY || bare.cost > 0, "a night in the snow without clothes does");
            check(bare.died < 0 && bare.condition > 0.9, "one night alone does not kill: " + bare.condition);
            for (int light : new int[]{0, 13}) {
                Simulator.Stay dressed = new Simulator.Stay(t).stay(Simulator.snow(true, 4, light), false, 600)
                        .stay(Simulator.snow(false, 4, light), false, 600);
                check(dressed.cost < 0 && dressed.body.ill.chill == 0 && dressed.condition == 1,
                        "leather is enough for a night and a day in the snow, light " + light);
            }
            // Who goes to a fire at the first sign loses nothing.
            Simulator.Stay wise = new Simulator.Stay(t);
            while (wise.began(kind, 1) < 0) {
                wise.stay(Simulator.snow(true, 0, 0), false, 5);
            }
            wise.stay(new OwnHeat.Place(0, false, true, false, false, false, 13, 0, 0, false), false, 420);
            check(wise.condition >= 1 && wise.began(kind, 3) < 0 && wise.body.ill.chillStage == 0,
                    "a fire at the first sign ends it: " + wise.body.ill.chill);

            // In the greatest cold until death, then the way back.
            Body body = new Body();
            body.heat = -1;
            double condition = 1;
            int[] began = {0, -1, -1, -1};
            int second = 0, before = 0, cost = -1;
            for (; condition > 1e-9 && second < 10_000; second++) {
                condition -= body.tick(Surroundings.CALM, t);
                int stage = body.ill.chillStage;
                check(stage == before || stage == before + 1, "the stages come in order");
                check(condition == 1 || stage == 3, "only the last stage takes health");
                before = stage;
                began[stage] = began[stage] < 0 ? second : began[stage];
                cost = cost < 0 && body.effects(t).slow() > 0 ? second : cost;
            }
            check(cost >= 80 && began[2] > cost && began[3] > began[2] && second - cost > 480,
                    "from the first loss to death at the worst cold: " + (second - cost) + " s");
            check(!body.mayRegenerate(0.5, t), "food does not heal a freezing body");
            body.heat = -0.1;
            condition = 0.5;
            int warm = 0;
            boolean shivered = false;
            for (; body.ill.chillStage > 0 && warm < 10_000; warm++) {
                condition -= body.tick(Surroundings.CALM, t);
                check(body.ill.chillStage <= before && body.ill.chillStage >= before - 1, "and go back in order");
                before = body.ill.chillStage;
                shivered |= before == 1 || before == 2;
            }
            check(condition == 0.5 && shivered, "warmth stops the harm at once and the shivering returns");
            check(warm > 120 && warm <= t.recoverySeconds, "warming takes a while: " + warm);
        }
        Tuning t = new Tuning();
        Body dry = new Body(), wet = new Body();
        dry.heat = wet.heat = -0.9;
        wet.wet = 1;
        for (int i = 0; i < 300; i++) {
            dry.tick(Surroundings.CALM, t);
            wet.tick(Surroundings.CALM, t);
        }
        check(wet.ill.chill > 1.4 * dry.ill.chill, "wet clothes make it faster");
        double[] slow = new double[4], weak = new double[4];
        for (int stage = 0; stage <= 3; stage++) {
            Body cold = new Body();
            cold.ill.set(kind, stage, t);
            slow[stage] = cold.effects(t).slow();
            weak[stage] = cold.effects(t).weak();
            check(stage != 1 || cold.effects(t).mining() == 0 && !cold.ill.clumsy() && cold.sprintSeconds(t) == 0,
                    "shivering costs a little speed and strength, and nothing else");
        }
        check(slow[0] == 0 && weak[0] == 0, "who is warm loses nothing");
        check(slow[1] == 0.04 && slow[2] == 0.1 && slow[3] == 0.25, "the colder the slower");
        check(weak[1] == 0.06 && weak[2] == 0.1 && weak[3] == 0.25, "and the weaker");
        Body body = new Body();
        body.ill.set(kind, 2, t);
        body.heat = -0.7;
        check(body.ill.clumsy() && body.effects(t).mining() > 0.1, "cold hands are slow");
        check(Treatment.HEAT_PACK.fit(body, Part.CHEST, null, t) > 0, "a heat pack fits without a wound");
        double before = body.ill.chill;
        Treatment.HEAT_PACK.apply(body, Part.CHEST, null, t);
        check(body.ill.chill < before - 0.2 && body.ill.chillStage == 1, "and takes a stage back");
        check(Treatment.HEAT_PACK.fit(new Body(), Part.CHEST, null, t) == 0, "but not for a warm player");
        t.hypothermia = false;
        body.tick(Surroundings.CALM, t);
        check(body.ill.none(), "the switch ends it");
        // Cold but bearable, for days.
        t = new Tuning();
        Body used = new Body();
        used.heat = -0.5;
        for (int i = 0; i < 5000; i++) {
            used.tick(Surroundings.CALM, t);
        }
        check(used.ill.chill == 0 && used.ill.chillStage == 1 && used.effects(t).equals(Body.Effects.NONE)
                && used.sprintSeconds(t) == 0, "bearable cold makes shiver a little and costs nothing");
        used.heat = 0.5;
        for (int i = 0; i < 5000; i++) {
            used.tick(Surroundings.CALM, t);
        }
        check(used.ill.overheat == 0 && used.ill.heatStage == 1 && used.effects(t).equals(Body.Effects.NONE)
                && used.sprintSeconds(t) == 0 && used.ill.hunger() == 0, "bearable heat costs nothing either");
    }

    /**
     * What the client draws, whatever the health screen says in the same second. Cold and heat come by themselves here,
     * from a comfortable body on.
     */
    private static void firstSigns() {
        double[][] ways = {{0, 0}, {0, 1}, {1, -12}, {1, -2}, {1, 38}, {1, 35}, {0, 2}};
        for (Tuning.Difficulty difficulty : Tuning.Difficulty.values()) {
            Tuning t = new Tuning().with(difficulty);
            for (double[] way : ways) {
                Body body = new Body();
                HealthView view = new HealthView();
                double shiver = 0, swelter = 0;
                int icons = 0, first = -1, signs = 0;
                boolean seen = false;
                for (int second = 0; second < 1500; second++) {
                    boolean back = second >= 900;
                    if (way[0] == 1) {
                        body.heat = Simulator.outbreak(body.heat, back ? 20 : way[1], false);
                    } else if (second % OwnHeat.PERIOD == 0) {
                        OwnHeat.Place place = back ? new OwnHeat.Place(0.8, false, false, false, false, false, 14, 0, 0, false)
                                : way[1] == 0 ? Simulator.snow(true, 0, 0) : way[1] == 1 ? Simulator.nether(0)
                                        : new OwnHeat.Place(2, true, false, false, false, false, 0, 0, 4, false);
                        body.heat = OwnHeat.drift(body.heat, OwnHeat.target(place, 0), place);
                    }
                    body.tick(Surroundings.CALM, t);
                    Body client = BodyWire.decode(BodyWire.encode(body, t), t);
                    Page page = new Page();
                    view.body = client;
                    view.draw(page, 427, 240, 0, 0);
                    boolean named = page.said.stream().anyMatch(s -> s.startsWith("tmoa_health.status.heat")
                            || s.startsWith("tmoa_health.illness.") || s.equals("tmoa_health.main.chilled")
                            || s.equals("tmoa_health.main.hot"));
                    boolean icon = EffectRow.Sign.HYPOTHERMIA.stage(client, t) + EffectRow.Sign.HEAT.stage(client, t) > 0;
                    signs = body.ill.shiver(body.heat, signs, 15);
                    double cold = body.ill.shiver(body.heat), hot = client.ill.swelter(client.heat);
                    check(named == icon, "the icon comes and goes with the line in the health screen, second " + second);
                    check(icon == (cold > 0 || hot > 0 || client.ill.chillStage == 3) && (signs > 0) == (cold > 0),
                            "and so do the shivering and the yellow light, second " + second + " " + signs + " " + cold);
                    check(!page.said.contains("tmoa_health.status.heat"), "said once and not twice");
                    check(Math.abs(cold - shiver) < 0.06 || shiver == 0 && cold <= 0.36 || cold == 0
                            && (shiver <= 0.36 || body.ill.chillStage == 3) || shiver == 0 && body.ill.chillStage == 2,
                            "the shivering grows without a jump: " + shiver + " " + cold);
                    // The client hears of tenths and draws them softly.
                    check(Math.abs(hot - swelter) < 0.12 || swelter == 0 && hot <= 0.31 || hot == 0 && swelter <= 0.52,
                            "and so does the light: " + swelter + " " + hot);
                    check(body.effects(t).equals(Body.Effects.NONE) || body.ill.chill >= 0.2 || body.ill.overheat >= 0.35,
                            "the first signs are only a warning");
                    first = first < 0 && icon ? second : first;
                    icons += icon != seen ? 1 : 0;
                    seen = icon;
                    shiver = cold;
                    swelter = hot;
                }
                check(first > 20 && first < 420, "the first sign comes in time: " + first);
                check(icons == 2 && !seen, "it comes once and goes once: " + icons);
            }
            // At the border the heat goes up and down a little.
            Body body = new Body();
            int changes = 0, before = 0;
            for (int i = 0; i < 2000; i++) {
                body.heat = -0.24 + 0.02 * Math.sin(i * 0.7);
                body.tick(Surroundings.CALM, t);
                changes += body.ill.chillStage != before ? 1 : 0;
                before = body.ill.chillStage;
            }
            check(changes == 1, "nothing flickers at the border: " + changes);
            // A warm meal at the first sign must not blink either.
            body.heat = -0.4;
            body.tick(Surroundings.CALM, t);
            body.ill.warm(0.25);
            check(body.ill.chillStage == 1, "a heat pack leaves the sign until the body is warm");
        }
        Tuning off = new Tuning();
        off.hypothermia = false;
        Body body = new Body();
        body.heat = -0.6;
        body.tick(Surroundings.CALM, off);
        check(body.ill.none(), "without the illness there is no sign");
    }

    private static void clothes() {
        for (Tuning.Difficulty difficulty : Tuning.Difficulty.values()) {
            Tuning t = new Tuning().with(difficulty);
            Illnesses.Kind cold = Illnesses.Kind.HYPOTHERMIA, hot = Illnesses.Kind.HEAT;
            Simulator.Stay night = new Simulator.Stay(t).stay(Simulator.dressed(true, 1, false, 0), false, 600);
            check(night.began(cold, 1) < 0 && night.body.ill.none(),
                    "winter clothing keeps warm through a snowy night: " + night.body.heat);
            Simulator.Stay water = new Simulator.Stay(t).stay(Simulator.dressed(true, 1, true, 0), false, 600);
            check(water.began(cold, 1) > 0 && water.began(cold, 1) < 90 && water.cost > 0, "in water it hardly helps");
            // Out of the water: by a fire the shivering ends, and the clothes dry.
            Simulator.Stay wet = new Simulator.Stay(t).stay(Simulator.dressed(true, 1, true, 0), false, 60)
                    .stay(Simulator.dressed(true, 1, false, 13), false, 240);
            check(wet.body.wet == 0 && wet.body.ill.chillStage == 0, "a fire dries it");
            double last = -2;
            for (double share : new double[]{0, 0.15, 0.35, 0.65, 1}) {
                double now = OwnHeat.target(Simulator.dressed(true, share, false, 0), 0);
                check(now > last, "every piece helps");
                last = now;
            }
            check(OwnHeat.target(Simulator.dressed(true, 0.2 + 0.3, false, 0),
                    0) < OwnHeat.target(new OwnHeat.Place(0, true, true, false, false, false, 0, 2, 4, false, 0.5, 0), 0),
                    "leather and winter clothing add up");
            for (boolean open : new boolean[]{true, false}) {
                Simulator.Stay desert = new Simulator.Stay(t)
                        .stay(new OwnHeat.Place(2, open, false, false, false, false, 0, 0, 0, false, 0, 1), false, 3000);
                check(desert.began(hot, 1) < 0, "clothing against heat makes a desert comfortable: " + desert.body.heat);
            }
            Simulator.Stay bare = new Simulator.Stay(t).stay(Simulator.nether(0), false, 3000),
                    clad = new Simulator.Stay(t).stay(Simulator.nether(1), false, 3000);
            double longer = clad.began(hot, 1) / (double) bare.began(hot, 1);
            check(longer >= 3 && longer <= 4, "in the Nether it buys time, three to four times, and no more: " + longer);
        }
        check(OwnHeat.COVER[0] + OwnHeat.COVER[1] + OwnHeat.COVER[2] + OwnHeat.COVER[3] == 1, "a full set covers the whole body");
    }

    private static void heatIllness() {
        for (Tuning.Difficulty difficulty : Tuning.Difficulty.values()) {
            Tuning t = new Tuning().with(difficulty);
            // Half a day in the sun, half in the shade.
            Simulator.Stay desert = new Simulator.Stay(t);
            for (int i = 0; i < 6; i++) {
                desert.stay(new OwnHeat.Place(2, i % 2 == 0, i > 3, false, false, false, 0, 0, 4, false), false, 200);
            }
            check(desert.cost < 0 && desert.body.ill.overheat == 0 && desert.condition == 1, "a desert with some shade is bearable");
            Simulator.Stay nether = new Simulator.Stay(t).stay(new OwnHeat.Place(2, false, false, false, false, true, 10, 0, 4, false),
                    false, 4000);
            check(nether.cost < 0 && nether.body.ill.overheat == 0 && nether.began(Illnesses.Kind.HEAT, 1) > 0,
                    "the nether alone is felt but does no harm by the own rule");
            Body body = new Body();
            body.heat = 1;
            double condition = 1;
            int first = -1, second = 0;
            for (; condition > 1e-9 && second < 10_000; second++) {
                condition -= body.tick(Surroundings.CALM, t);
                first = first < 0 && body.ill.heatStage == 1 && !body.ill.early(Illnesses.Kind.HEAT) ? second : first;
            }
            check(first >= 120 && second - first > 480, "heat gives time to react: " + first + ", " + second);
            check(body.effects(t).weak() > 0.2, "heat stroke weakens");
            check(Treatment.SALINE.fit(body, Part.CHEST, null, t) > 0 && Treatment.COOLING_CLOTH.fit(body, Part.CHEST, null, t) > 0,
                    "saline and a cooling cloth fit");
            Treatment.SALINE.apply(body, Part.CHEST, null, t);
            Treatment.COOLING_CLOTH.apply(body, Part.CHEST, null, t);
            check(body.ill.heatStage == 1, "both together end a stroke");
            body.heat = 0;
            for (second = 0; body.ill.heatStage > 0; second++) {
                check(body.tick(Surroundings.CALM, t) == 0, "shade ends the harm");
            }
            check(second < t.recoverySeconds, "and the illness");
        }
    }

    private static void colds() {
        Tuning t = new Tuning();
        Illnesses.Kind kind = Illnesses.Kind.COLD;
        Body body = new Body();
        body.heat = -0.5;
        for (int i = 0; i < 5000; i++) {
            body.tick(Surroundings.CALM, t);
        }
        check(body.ill.stage(kind) == 0, "cold alone gives no cold");
        body.wet = 1;
        for (int i = 0; i < 300; i++) {
            body.tick(Surroundings.CALM, t);
        }
        check(body.ill.stage(kind) == 0, "five minutes wet and cold do not either");
        body.wet = 0;
        for (int i = 0; i < 700; i++) {
            body.tick(Surroundings.CALM, t);
        }
        check(body.ill.soaking == 0 && body.ill.cold == 0, "and are forgotten");
        body.wet = 1;
        for (int i = 0; i < 490; i++) {
            body.tick(Surroundings.CALM, t);
        }
        check(body.ill.stage(kind) == 1, "eight minutes do");
        check(Treatment.ANTIBIOTICS.fit(body, Part.CHEST, null, t) == 0, "antibiotics do not help a cold");
        check(body.sprintSeconds(t) > 30 && body.effects(t).equals(new Body.Effects(0, 0, 0, 0)), "a cold only costs breath");

        // How long it lasts, in days of 1200 seconds, and that it never gets worse for a fed or a warm player.
        double[][] lives = {{0, 18, 1.5, 1.8}, {0, 10, 2.4, 2.6}, {0, 3, 4.5, 5.2}, {-0.5, 18, 4.5, 5.2}};
        for (double[] life : lives) {
            Body ill = new Body();
            ill.heat = life[0];
            ill.ill.set(kind, 1, t);
            double lost = 0;
            int second = 0;
            for (; ill.ill.stage(kind) > 0 && second < 20_000; second++) {
                lost += ill.tick(new Surroundings(false, (int) life[1], false), t);
                check(ill.ill.lungs == 0, "no pneumonia for the warm or the fed");
            }
            check(lost == 0 && second / 1200.0 >= life[2] && second / 1200.0 <= life[3], "days of a cold: " + second / 1200.0);
        }
        Body ignored = new Body();
        ignored.heat = -0.5;
        ignored.ill.set(kind, 1, t);
        int second = 0;
        for (; ignored.ill.lungs == 0 && second < 20_000; second++) {
            ignored.tick(new Surroundings(false, 3, false), t);
        }
        near(second, t.pneumoniaSeconds, 0.02, "freezing and starving turns it into pneumonia");
        check(ignored.tick(new Surroundings(false, 3, false), t) > 0 && ignored.tick(new Surroundings(false, 10, false), t) == 0,
                "which only kills the starving");
        check(ignored.ill.deadly(ignored, 3, t) == kind, "and is named as the cause");
        check(Treatment.ANTIBIOTICS.fit(ignored, Part.CHEST, null, t) > 0, "antibiotics fit");
        Treatment.ANTIBIOTICS.apply(ignored, Part.CHEST, null, t);
        for (second = 0; ignored.ill.lungs > 0 && second < 20_000; second++) {
            ignored.tick(new Surroundings(false, 10, false), t);
        }
        check(second <= t.antibioticSeconds, "one dose cures it");
        Body rest = new Body();
        rest.ill.set(kind, 2, t);
        for (second = 0; rest.ill.lungs > 0 && second < 20_000; second++) {
            rest.tick(new Surroundings(false, 18, false), t);
        }
        check(second < 20_000, "without any it still passes, warm and fed, in " + second / 1200.0 + " days");
    }

    private static void stomach() {
        Tuning t = new Tuning();
        Illnesses.Kind kind = Illnesses.Kind.FOOD;
        Body body = new Body();
        for (int meal = 0; meal < 10; meal++) {
            body.ill.eat(t);
            for (int i = 0; i < 480; i++) {
                body.tick(Surroundings.CALM, t);
            }
            check(body.ill.stage(kind) == 0, "one piece now and then is harmless");
        }
        body = new Body();
        body.ill.eat(t);
        check(body.ill.stage(kind) == 0, "one piece");
        body.ill.eat(t);
        check(body.ill.stage(kind) == 1 && body.effects(t).weak() == 0, "the second is the warning");
        body.ill.eat(t);
        check(body.ill.stage(kind) == 2 && body.effects(t).weak() > 0.1 && body.ill.hunger() > 0, "the third makes ill");
        double lost = 0;
        int second = 0;
        Body drip = new Body();
        drip.ill.set(kind, 2, t);
        Treatment.SALINE.apply(drip, Part.CHEST, null, t);
        check(drip.ill.stomach == body.ill.stomach / 2, "saline halves it");
        for (; body.ill.stage(kind) == 2; second++) {
            lost += body.tick(new Surroundings(false, 8, false), t);
        }
        check(lost == 0 && second >= 420 && second <= 480, "it passes in minutes and takes no health: " + second);
        Wound w = new Wound(Part.CHEST, WoundType.SCRATCH);
        body.add(w);
        double well = body.healing(w, 14, t);
        body.ill.set(kind, 2, t);
        near(body.healing(w, 14, t), well / 2, 0.01, "wounds heal slower meanwhile");
    }

    private static void concussion() {
        Tuning t = new Tuning();
        check(Illnesses.blow(false, false, true, 3, false) < 0, "the hit of a zombie on the head is not enough");
        check(Illnesses.blow(false, false, true, 6, false) >= 0 && Illnesses.blow(false, false, true, 6, true) < 0,
                "a hard one is, but not with a helmet");
        check(Illnesses.blow(false, false, false, 19, false) < 0, "a hit on the leg never");
        check(Illnesses.blow(true, false, false, 5, false) < 0 && Illnesses.blow(true, false, false, 9, false) >= 0, "a long fall is");
        check(Illnesses.blow(false, true, false, 8, false) >= 0 && Illnesses.blow(false, true, false, 14, true) < 0, "a near explosion is");
        for (double over : new double[]{0, 3, 12}) {
            Body body = new Body();
            body.ill.knock(over, t);
            check(body.ill.concussion >= 55 && body.ill.concussion <= 125, "it lasts a minute or two: " + body.ill.concussion);
            check(body.effects(t).slow() == 0 && body.effects(t).haze() > 0, "and only dulls the senses");
        }
    }

    private static void illnessNews() {
        Tuning t = new Tuning();
        for (Illnesses.Kind kind : Illnesses.Kind.ALL) {
            Changes changes = new Changes();
            changes.read(new Body(), t);
            int told = 0;
            for (int stage = 1; stage <= kind.worst; stage++) {
                Body body = new Body();
                body.ill.set(kind, stage, t);
                Body seen = BodyWire.decode(BodyWire.encode(body, t), t);
                for (Illnesses.Kind other : Illnesses.Kind.ALL) {
                    check(seen.ill.stage(other) == (other == kind ? stage : 0), "the client knows " + kind.id + " " + stage);
                }
                var news = changes.read(seen, t);
                check(news.size() <= 1 && news.stream().allMatch(c -> c.kind() == Changes.Kind.ILLNESS && c.illness() == kind
                        && c.level() > 0), "one line at most");
                check(!news.isEmpty() || kind == Illnesses.Kind.HYPOTHERMIA && stage == 2,
                        "begin and danger are told: " + kind.id + " " + stage);
                told += news.size();
                check(changes.read(seen, t).isEmpty(), "once");
            }
            check(told <= 2, "two lines per illness: " + kind.id);
            Body before = new Body();
            before.ill.set(kind, kind.worst, t);
            check(new Changes().read(before, t).isEmpty(), "an illness at login is no news");
        }
        // Everything at once fits on every screen.
        Page page = new Page();
        HealthView view = new HealthView();
        view.virus = true;
        view.body = Preview.wounded();
        for (Illnesses.Kind kind : Illnesses.Kind.ALL) {
            view.body.ill.set(kind, kind.worst, t);
        }
        view.stock.put(Treatment.HEAT_PACK, 2);
        for (int[] size : new int[][]{{427, 240}, {320, 240}, {640, 360}}) {
            view.draw(page, size[0], size[1], 0, 0);
            check(page.outside(size[0], size[1]) == null, "illnesses stay inside of the screen: " + page.outside(size[0], size[1]));
        }
        page = new Page();
        view = new HealthView();
        view.body.ill.set(Illnesses.Kind.COLD, 1, t);
        view.draw(page, 427, 240, 0, 0);
        check(page.said.contains("tmoa_health.illness.cold.1") && page.said.contains("tmoa_health.main.ill"),
                "without Outbreak nobody speaks of a virus");
        view.virus = true;
        view.draw(page, 427, 240, 0, 0);
        check(page.said.contains("tmoa_health.illness.cold.1.not_virus"), "with it the cold says what it is not");
    }

    private static void swoon() {
        double[] far = new double[3];
        for (int stage = 0; stage <= 2; stage++) {
            Body body = new Body();
            body.ill.set(Illnesses.Kind.HEAT, stage, new Tuning());
            far[stage] = body.ill.swelter(0);
        }
        check(far[0] == 0 && far[1] > 0.5 && far[2] == 1, "a stroke is seen more clearly than exhaustion");
        double last = Swoon.yaw(0, 1);
        for (double s = 0; s < 120; s += 0.01) {
            check(Swoon.tint(s, 0) == 0 && Swoon.yaw(s, 0) == 0 && Swoon.pitch(s, 0) == 0 && Swoon.roll(s, 0) == 0, "nothing without heat");
            check(Swoon.tint(s, 1) <= 1 && Swoon.tint(s, 1) >= 0.7, "the tint is steady");
            check(Swoon.dizzy(s) >= 0.35 && Swoon.dizzy(s) <= 0.65, "dizziness is far below a potion");
            // At most two degrees per second: it sways and never shakes.
            check(Math.abs(Swoon.yaw(s, 1) - last) < 0.02, "the sway is slow");
            last = Swoon.yaw(s, 1);
        }
        double shown = 0;
        int ticks = 0;
        while (shown < 1) {
            shown = Swoon.ease(shown, 1);
            ticks++;
        }
        check(ticks >= 30 && ticks <= 60, "it comes softly: " + ticks);
    }

    private static void tremble() {
        int still = 0, frames = 0;
        double most = 0;
        for (double s = 0; s < 70; s += 1 / 60.0) {
            check(Tremble.at(s, 0, 5) == 0, "no shivering when warm or at the worst");
            check(Math.abs(Tremble.at(s, 0.35, 5) - 0.35 * Tremble.at(s, 1, 5)) < 1e-9, "the beat stays the same while the cold grows");
            double now = Tremble.at(s, 0.65, 5);
            still += now == 0 ? 1 : 0;
            frames++;
            most = Math.max(most, Math.abs(now));
            check(Math.abs(Tremble.at(s, 1, 5)) <= 1, "never more than the full strength");
        }
        check(most > 0.3 && most <= 0.65 && still > frames / 2, "short light bouts with pauses");
        for (double stage : new double[]{0.35, 0.65, 1}) {
            double pause = 0, longest = 0, shortest = 99, last = 0;
            for (double s = 0; s < 60; s += 0.001) {
                double now = Tremble.yaw(s, stage, 5);
                if (Tremble.at(s, stage, 5) == 0 && now == 0 && Tremble.pitch(s, stage, 5) == 0) {
                    pause += 0.001;
                } else {
                    if (pause > 0.5) {
                        longest = Math.max(longest, pause);
                        shortest = s > 5 ? Math.min(shortest, pause) : shortest;
                    }
                    pause = 0;
                }
                check(Math.abs(now - last) < 0.05, "the view never jumps");
                last = now;
            }
            check(shortest > 1.3 && longest < 3, "clear pauses, but cold is felt within three seconds: " + shortest + " " + longest);
            // No slow swaying: over a quarter of a second it evens out.
            for (double from = 0; from < 20; from += 0.1) {
                double sum = 0;
                for (int i = 0; i < 250; i++) {
                    sum += Tremble.yaw(from + i / 1000.0, stage, 5) / 250;
                }
                check(Math.abs(sum) < 0.09, "it trembles and does not sway: " + sum);
            }
        }
    }

    /** Beside the effects of the game, whatever the player has. */
    private static void icons() {
        for (int width : new int[]{320, 427, 640}) {
            for (int good = 0; good < 8; good++) {
                for (int bad = 0; bad < 8; bad++) {
                    // Where Gui.renderEffects puts them.
                    java.util.List<int[]> taken = new java.util.ArrayList<>();
                    for (int i = 1; i <= good; i++) {
                        taken.add(new int[]{width - 25 * i, 1});
                    }
                    for (int i = 1; i <= bad; i++) {
                        taken.add(new int[]{width - 25 * i, 27});
                    }
                    for (int index = 0; index < EffectRow.Sign.ALL.length + 1; index++) {
                        int x = EffectRow.x(width, bad, index), y = EffectRow.y(false);
                        for (int[] other : taken) {
                            check(Math.abs(other[0] - x) >= 24 || Math.abs(other[1] - y) >= 24,
                                    "an illness never covers an effect: " + good + " " + bad);
                        }
                        check(y == 27 && (width - x) % 25 == 0 && x + 24 < width, "and stands in line");
                        taken.add(new int[]{x, y});
                    }
                }
            }
        }
        float last = 0;
        for (int tick = 0; tick < 200; tick++) {
            float now = EffectRow.strength(tick);
            check(now >= last && now - last < 0.1, "one soft appearance, no blinking");
            last = now;
        }
        check(last == 1 && EffectRow.strength(0) == 0 && java.util.Arrays.stream(Illnesses.Kind.ALL).allMatch(EffectRow::shows),
                "every illness has an icon");
    }

    private static void coughing() {
        java.util.Random random = new java.util.Random(7);
        double[] pauses = new double[4];
        for (int way = 0; way < 4; way++) {
            Cough cough = new Cough();
            int coughs = 0, sneezes = 0, last = 0, shortest = 999, longest = 0, hours = 20 * 3600;
            for (int s = 1; s <= hours; s++) {
                Cough.Sound sound = cough.tick(way == 1 ? 2 : 1, way == 2, random::nextDouble);
                if (way == 3 && s % 50 == 0) {
                    cough.coughed();
                }
                if (sound == Cough.Sound.COUGH && (way < 3 || s > 50)) {
                    shortest = coughs++ == 0 ? shortest : Math.min(shortest, s - last);
                    longest = Math.max(longest, s - last);
                    last = s;
                } else if (sound == Cough.Sound.SNEEZE) {
                    sneezes++;
                }
            }
            pauses[way] = (double) hours / Math.max(1, coughs);
            if (way == 0) {
                check(shortest >= 25 && longest <= 70 && pauses[0] > 38 && pauses[0] < 48,
                        "a cold coughs every 25 to 60 seconds: " + shortest + " " + longest + " " + pauses[0]);
                check(sneezes > 0 && sneezes < coughs / 4, "and sneezes rarely");
            }
            check(way != 3 || coughs == 0, "never a cough beside the cough of the virus");
        }
        check(pauses[1] < 0.85 * pauses[0] && pauses[1] > 20, "a little more with pneumonia");
        near(pauses[2], 2 * pauses[0], 0.1, "half as often while crouching");
        Cough cough = new Cough();
        for (int s = 0; s < 1000; s++) {
            check(cough.tick(0, false, random::nextDouble) == Cough.Sound.NONE, "the healthy do not cough");
        }
        cough.tick(1, false, () -> 0);
        cough.soothe();
        for (int s = 0; s < 84; s++) {
            check(cough.tick(1, false, () -> 0) == Cough.Sound.NONE, "something warm gives a minute of rest");
        }
        double loud = Cough.range(Cough.Sound.COUGH, new Tuning());
        check(loud == 12 && Cough.range(Cough.Sound.SNEEZE, new Tuning()) == 8, "a cough is louder than a sneeze");
        Tuning deaf = new Tuning();
        deaf.coughRange = 0;
        check(!Cough.hears(0, Cough.range(Cough.Sound.COUGH, deaf), false, false), "and the setting can silence both");
        check(Cough.hears(11.9, loud, false, false) && !Cough.hears(12.1, loud, false, false), "twelve blocks");
        check(Cough.hears(5, loud, true, false) && !Cough.hears(7, loud, true, false), "half as far through a wall");
        check(!Cough.hears(1, loud, false, true), "who has a target is left alone");
    }

    /** Remembers which texts are asked for and where things are drawn. */
    private static final class Page extends Sketch {
        final java.util.Set<String> said = new java.util.HashSet<>();
        private final java.util.List<int[]> places = new java.util.ArrayList<>();
        private final java.util.List<String> names = new java.util.ArrayList<>();

        @Override
        public void text(String text, int x, int y, int colour) {
            names.add(text);
            places.add(new int[]{x, y, x + width(text), y + 8});
        }

        @Override
        public int width(String text) {
            return text.length() * 5;
        }

        @Override
        public void item(String id, int x, int y) {
            names.add(id);
            places.add(new int[]{x, y, x + 16, y + 16});
        }

        @Override
        public String tr(String key, Object... values) {
            said.add(key);
            return key.substring(key.lastIndexOf('.') + 1);
        }

        String outside(int width, int height) {
            for (int i = 0; i < places.size(); i++) {
                int[] p = places.get(i);
                if (p[0] < 0 || p[1] < 0 || p[2] > width || p[3] > height) {
                    return names.get(i) + " " + java.util.Arrays.toString(p);
                }
            }
            for (int at = 0; at < used; at += STRIDE) {
                if (quads[at] < 0 || quads[at + 1] < 0 || quads[at + 2] > width || quads[at + 3] > height) {
                    return "rectangle " + at / STRIDE;
                }
            }
            names.clear();
            places.clear();
            clear();
            return null;
        }
    }
}
