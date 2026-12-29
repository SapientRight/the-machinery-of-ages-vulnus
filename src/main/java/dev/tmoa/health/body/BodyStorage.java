package dev.tmoa.health.body;

import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Dressing;
import dev.tmoa.health.rules.Illnesses;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Wound;
import dev.tmoa.health.rules.WoundType;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;

/**
 * Writes a body into the data of its player and reads it back.
 * <p>
 * The names of the tags are part of every existing world. They may be added to, but never renamed or given another
 * meaning. A tag that is missing reads as 0, which is right for bodies of older versions.
 */
public final class BodyStorage implements IAttachmentSerializer<CompoundTag, PlayerBody> {
    public static final BodyStorage INSTANCE = new BodyStorage();

    private BodyStorage() {
    }

    @Override
    public PlayerBody read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
        PlayerBody state = new PlayerBody();
        Body b = state.body;
        b.bloodLoss = tag.getDouble("blood_loss");
        b.painkillerSeconds = tag.getDouble("painkillers");
        b.antibioticSeconds = tag.getDouble("antibiotics");
        b.ache = tag.getDouble("ache");
        b.heat = tag.getDouble("heat");
        b.recentHits = tag.getInt("recent_hits");
        b.sinceHit = tag.getDouble("since_hit");
        b.heavyCooldown = tag.getDouble("heavy_cooldown");
        for (int i = 0; i < b.tourniquet.length; i++) {
            if (tag.contains("tourniquet_" + i)) {
                b.tourniquet[i] = tag.getDouble("tourniquet_" + i);
            }
        }
        // Not there in bodies of version 0.2.0 and older, which then have no illness.
        readIllnesses(b.ill, tag.getCompound("ill"));
        ListTag wounds = tag.getList("wounds", Tag.TAG_COMPOUND);
        for (int i = 0; i < wounds.size(); i++) {
            Wound wound = readWound(wounds.getCompound(i));
            if (wound != null) {
                b.restore(wound);
            }
        }
        // Since 0.3.6. Older versions do not look at it.
        ListTag healed = tag.getList("healed", Tag.TAG_COMPOUND);
        for (int i = 0; i < healed.size(); i++) {
            Wound wound = readWound(healed.getCompound(i));
            if (wound != null) {
                b.leave(wound);
            }
        }
        return state;
    }

    private static void readIllnesses(Illnesses ill, CompoundTag tag) {
        ill.chill = tag.getDouble("chill");
        ill.chillStage = Math.max(0, Math.min(Illnesses.Kind.HYPOTHERMIA.worst, tag.getInt("chill_stage")));
        ill.overheat = tag.getDouble("overheat");
        ill.heatStage = Math.max(0, Math.min(Illnesses.Kind.HEAT.worst, tag.getInt("heat_stage")));
        ill.soaking = tag.getDouble("soaking");
        ill.cold = tag.getDouble("cold");
        ill.neglect = tag.getDouble("neglect");
        ill.lungs = tag.getDouble("lungs");
        ill.toxin = tag.getDouble("toxin");
        ill.stomach = tag.getDouble("stomach");
        ill.concussion = tag.getDouble("concussion");
    }

    /** Null for a part or a wound that this version does not know, so that a world of a later version still loads. */
    private static Wound readWound(CompoundTag tag) {
        Part part = Part.byId(tag.getString("part"));
        WoundType type = WoundType.byId(tag.getString("type"));
        if (part == null || type == null) {
            return null;
        }
        Wound w = new Wound(part, type);
        w.id = tag.getInt("id");
        w.heal = tag.getDouble("heal");
        w.dirt = tag.getDouble("dirt");
        w.infection = tag.getDouble("infection");
        w.dressing = Dressing.ALL[Math.floorMod(tag.getInt("dressing"), Dressing.ALL.length)];
        w.dressingDirt = tag.getDouble("dressing_dirt");
        w.cleanSeconds = tag.getDouble("clean");
        w.manualStitches = tag.getBoolean("manual_stitches");
        w.stitched = w.manualStitches || tag.getBoolean("stitched");

        w.lodged = tag.getBoolean("lodged");
        w.splinted = tag.getBoolean("splinted");
        w.cooled = tag.getBoolean("cooled");
        w.salved = tag.getBoolean("salved");
        return w;
    }

    /** Null, so nothing at all, for a healthy player. */
    @Override
    public CompoundTag write(PlayerBody state, HolderLookup.Provider provider) {
        Body b = state.body;
        if (b.healthy() && b.heat == 0 && b.healed.isEmpty()) {
            return null;
        }
        CompoundTag tag = new CompoundTag();
        tag.putDouble("blood_loss", b.bloodLoss);
        tag.putDouble("painkillers", b.painkillerSeconds);
        tag.putDouble("antibiotics", b.antibioticSeconds);
        tag.putDouble("ache", b.ache);
        tag.putDouble("heat", b.heat);
        tag.putInt("recent_hits", b.recentHits);
        tag.putDouble("since_hit", b.sinceHit);
        tag.putDouble("heavy_cooldown", b.heavyCooldown);
        for (int i = 0; i < b.tourniquet.length; i++) {
            if (b.tourniquet[i] >= 0) {
                tag.putDouble("tourniquet_" + i, b.tourniquet[i]);
            }
        }
        if (!b.ill.none()) {
            tag.put("ill", writeIllnesses(b.ill));
        }
        ListTag wounds = new ListTag();
        b.wounds.forEach(wound -> wounds.add(writeWound(wound)));
        tag.put("wounds", wounds);
        if (!b.healed.isEmpty()) {
            ListTag healed = new ListTag();
            b.healed.forEach(wound -> healed.add(writeHealed(wound)));
            tag.put("healed", healed);
        }
        return tag;
    }

    private static CompoundTag writeIllnesses(Illnesses ill) {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("chill", ill.chill);
        tag.putInt("chill_stage", ill.chillStage);
        tag.putDouble("overheat", ill.overheat);
        tag.putInt("heat_stage", ill.heatStage);
        tag.putDouble("soaking", ill.soaking);
        tag.putDouble("cold", ill.cold);
        tag.putDouble("neglect", ill.neglect);
        tag.putDouble("lungs", ill.lungs);
        tag.putDouble("toxin", ill.toxin);
        tag.putDouble("stomach", ill.stomach);
        tag.putDouble("concussion", ill.concussion);
        return tag;
    }

    private static CompoundTag writeWound(Wound w) {
        CompoundTag tag = writeHealed(w);
        tag.putDouble("heal", w.heal);
        tag.putDouble("dirt", w.dirt);
        tag.putDouble("infection", w.infection);
        tag.putDouble("dressing_dirt", w.dressingDirt);
        tag.putDouble("clean", w.cleanSeconds);
        tag.putBoolean("stitched", w.stitched);
        tag.putBoolean("manual_stitches", w.manualStitches);
        tag.putBoolean("lodged", w.lodged);
        tag.putBoolean("splinted", w.splinted);
        tag.putBoolean("cooled", w.cooled);
        tag.putBoolean("salved", w.salved);
        return tag;
    }

    /** Of a healed wound only the place, the kind, the dressing and standard stitches are left. */
    private static CompoundTag writeHealed(Wound w) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("id", w.id);
        tag.putString("part", w.part.id);
        tag.putString("type", w.type.id);
        tag.putInt("dressing", w.dressing.ordinal());
        tag.putBoolean("manual_stitches", w.manualStitches);
        return tag;
    }
}
