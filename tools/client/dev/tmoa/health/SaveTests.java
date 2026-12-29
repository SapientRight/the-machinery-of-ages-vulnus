package dev.tmoa.health;

import dev.tmoa.health.body.BodyStorage;
import dev.tmoa.health.body.PlayerBody;
import dev.tmoa.health.rules.Illnesses;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;
import dev.tmoa.health.rules.WoundType;
import net.minecraft.nbt.CompoundTag;

/** Saves and loads a body with the real data classes of the game. */
public final class SaveTests {
    private SaveTests() {
    }

    private static void check(boolean good, String promise) {
        if (!good) {
            throw new AssertionError(promise);
        }
    }

    public static int run() {
        Tuning t = Tuning.active;
        PlayerBody body = new PlayerBody();
        check(BodyStorage.INSTANCE.write(body, null) == null, "a healthy body is not written");
        body.body.add(new Wound(Part.CHEST, WoundType.BITE));
        body.body.bloodLoss = 0.3;
        CompoundTag old = BodyStorage.INSTANCE.write(body, null);
        // Exactly what 0.2.0 wrote: it had no other entry than these.
        check(!old.contains("ill"), "without an illness nothing new is written");
        PlayerBody loaded = BodyStorage.INSTANCE.read(null, old, null);
        check(loaded.body.ill.none() && loaded.body.wounds.size() == 1 && loaded.body.bloodLoss == 0.3, "a body of 0.2.0 loads");
        PlayerBody healed = new PlayerBody();
        Wound over = healed.body.add(new Wound(Part.LEFT_ARM, WoundType.BITE));
        over.dressing = dev.tmoa.health.rules.Dressing.STERILE;
        healed.body.wounds.clear();
        healed.body.leave(over);
        CompoundTag kept = BodyStorage.INSTANCE.write(healed, null);
        check(healed.body.healthy() && kept != null && kept.getList("wounds", 10).isEmpty(),
                "an old dressing alone is saved, and not as a wound");
        PlayerBody again = BodyStorage.INSTANCE.read(null, kept, null);
        check(again.body.wounds.isEmpty() && again.body.healed.size() == 1 && again.body.healed.get(0).over
                && again.body.healed.get(0).id == over.id
                && again.body.healed.get(0).type == WoundType.BITE && again.body.healed.get(0).dressing == over.dressing, "and comes back");
        check(again.body.add(new Wound(Part.LEFT_ARM, WoundType.BITE)).id > over.id, "a new wound gets a new number");
        check(!old.contains("healed") && loaded.body.healed.isEmpty(), "older saves have none");
        PlayerBody chilly = new PlayerBody();
        chilly.body.heat = -0.3;
        chilly.body.ill.feel(chilly.body, t);
        check(!chilly.body.healthy() && BodyStorage.INSTANCE.read(null, BodyStorage.INSTANCE.write(chilly, null), null)
                .body.ill.chillStage == 1, "the first sign of cold is saved");
        PlayerBody stitched = new PlayerBody();
        Wound cut = stitched.body.add(new Wound(Part.CHEST, WoundType.DEEP));
        cut.stitched = true;
        cut.heal = 0.2;
        CompoundTag woundData = BodyStorage.INSTANCE.write(stitched, null);
        woundData.getList("wounds", 10).getCompound(0).remove("manual_stitches");
        woundData.getList("wounds", 10).getCompound(0).putInt("exposedSeconds", 119);
        Wound restored = BodyStorage.INSTANCE.read(null, woundData, null).body.wounds.getFirst();
        check(restored.stitched && restored.heal == 0.2, "load a stitched wound from 0.5.0");
        check(!restored.manualStitches, "legacy stitches dissolve");
        cut.manualStitches = true;
        CompoundTag current = BodyStorage.INSTANCE.write(stitched, null);
        check(BodyStorage.INSTANCE.read(null, current, null).body.wounds.getFirst().manualStitches, "save standard thread");
        cut.heal = 1;
        stitched.body.sleep(20, t);
        CompoundTag retained = BodyStorage.INSTANCE.write(stitched, null);
        Wound pending = BodyStorage.INSTANCE.read(null, retained, null).body.healed.getFirst();
        check(pending.manualStitches && pending.over && !pending.dressed(), "save uncovered pending stitches");
        int passed = 12;
        for (Illnesses.Kind kind : Illnesses.Kind.ALL) {
            for (int stage = 1; stage <= kind.worst; stage++) {
                PlayerBody ill = new PlayerBody();
                ill.body.ill.set(kind, stage, t);
                CompoundTag tag = BodyStorage.INSTANCE.write(ill, null);
                check(tag != null, "an illness alone is written");
                Illnesses back = BodyStorage.INSTANCE.read(null, tag, null).body.ill, before = ill.body.ill;
                check(back.stage(kind) == stage && back.chill == before.chill && back.overheat == before.overheat
                        && back.cold == before.cold && back.lungs == before.lungs
                        && back.toxin == before.toxin && back.stomach == before.stomach && back.concussion == before.concussion,
                        "and comes back: " + kind.id + " " + stage);
                passed++;
            }
        }
        return passed;
    }
}
