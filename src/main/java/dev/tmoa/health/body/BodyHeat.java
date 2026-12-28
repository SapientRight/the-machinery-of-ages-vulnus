package dev.tmoa.health.body;

import dev.tmoa.health.HealthConfig;
import dev.tmoa.health.HealthMod;
import dev.tmoa.health.damage.DamageEvents;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.OwnHeat;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;
import dev.tmoa.health.rules.WoundType;
import dev.tmoa.health.rules.Wounding;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.neoforged.fml.ModList;

/**
 * Body heat, wet clothes and frostbite. Looks at the place of the player for {@link OwnHeat}, but only while no other mod
 * gives a body heat through the API.
 */
final class BodyHeat {
    private static final EquipmentSlot[] CLOTHES = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** What freezes first. */
    private static final Part[] ENDS = {Part.LEFT_HAND, Part.RIGHT_HAND, Part.LEFT_FOOT, Part.RIGHT_FOOT};
    private static final TagKey<Item> WARM = TagKey.create(Registries.ITEM, HealthMod.id("warm_clothing"));
    private static final TagKey<Item> COOL = TagKey.create(Registries.ITEM, HealthMod.id("heat_clothing"));
    /** Block light from which a fire is near enough to dry clothes. */
    private static final int FIRE_LIGHT = 13;
    private static final int PERIOD = OwnHeat.PERIOD * 20;
    private static final boolean OUTBREAK = ModList.get().isLoaded("tmoa_outbreak");

    private BodyHeat() {
    }

    /** @param seconds how many seconds this call stands for, for the chance of frostbite */
    static void update(ServerPlayer player, PlayerBody state, Tuning t, int seconds) {
        Body body = state.body;
        if (player.tickCount % PERIOD == 0) {
            long now = player.level().getGameTime();
            // Outbreak has its own weather. Until it hands over the body heat, cold and heat are its business alone.
            boolean own = HealthConfig.OWN_TEMPERATURE.get() && !OUTBREAK;
            if (now >= state.wetGivenUntil) {
                body.wet = own ? wet(player, body.wet) : 0;
            }
            if (now >= state.heatGivenUntil) {
                body.heat = own ? drift(player, body.heat, body.wet) : 0;
            }
        }
        frostbite(player, body, t, seconds);
    }

    /** Bare hands and feet freeze by chance, and more often the colder the body is. */
    private static void frostbite(ServerPlayer player, Body body, Tuning t, int seconds) {
        double cold = -body.heat - t.frostbiteCold;
        if (cold <= 0) {
            return;
        }
        double chance = t.frostbiteChance * seconds / 60 * cold / Math.max(0.01, 1 - t.frostbiteCold);
        if (player.getRandom().nextDouble() >= chance) {
            return;
        }
        Part part = ENDS[player.getRandom().nextInt(ENDS.length)];
        boolean covered = part.isLeg() && !player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
        if (covered || body.on(part).stream().anyMatch(w -> w.type == WoundType.FROSTBITE)) {
            return;
        }
        Wound wound = Wounding.put(body, part, WoundType.FROSTBITE, t);
        if (wound != null) {
            DamageEvents.made(player, wound, null);
        }
    }

    /** Share of the body under clothes of this tag, 0 to 1. */
    private static double worn(ServerPlayer player, TagKey<Item> tag) {
        double share = 0;
        for (int i = 0; i < CLOTHES.length; i++) {
            share += player.getItemBySlot(CLOTHES[i]).is(tag) ? OwnHeat.COVER[i] : 0;
        }
        return share;
    }

    private static double wet(ServerPlayer player, double wet) {
        boolean water = player.isInWater(), rain = !water && player.isInWaterRainOrBubble();
        return OwnHeat.wet(wet, water, rain, light(player) >= FIRE_LIGHT, OwnHeat.PERIOD, worn(player, WARM));
    }

    private static int light(ServerPlayer player) {
        return player.level().getBrightness(LightLayer.BLOCK, player.blockPosition());
    }

    private static double drift(ServerPlayer player, double heat, double wet) {
        ServerLevel level = player.serverLevel();
        BlockPos at = player.blockPosition();
        int leather = 0, armour = 0;
        for (EquipmentSlot slot : CLOTHES) {
            ItemStack stack = player.getItemBySlot(slot);
            // Clothing against heat must not count as the metal that makes a desert worse.
            if (stack.getItem() instanceof ArmorItem worn && !stack.is(COOL)) {
                armour++;
                leather += worn.getMaterial().value() == ArmorMaterials.LEATHER.value() ? 1 : 0;
            }
        }
        OwnHeat.Place place = new OwnHeat.Place(level.getBiome(at).value().getBaseTemperature(), level.canSeeSky(at), level.isNight(),
                player.isInWater(), player.isInPowderSnow, level.dimensionType().ultraWarm(), light(player), leather, armour,
                player.hasEffect(MobEffects.FIRE_RESISTANCE), worn(player, WARM), worn(player, COOL));
        return OwnHeat.drift(heat, OwnHeat.target(place, wet), place);
    }
}
