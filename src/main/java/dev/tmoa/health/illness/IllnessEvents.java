package dev.tmoa.health.illness;

import dev.tmoa.health.HealthMod;
import dev.tmoa.health.body.PlayerBody;
import dev.tmoa.health.damage.DamageEvents;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Cough;
import dev.tmoa.health.rules.Illnesses;
import dev.tmoa.health.rules.Tuning;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/** What brings illnesses in the world and what they do there. The rules are in {@link Illnesses}. */
@EventBusSubscriber(modid = HealthMod.ID)
public final class IllnessEvents {
    private static final TagKey<Item> SPOILED = tag("spoiled_food"), WARM = tag("warm_food"), COOL = tag("cool_food");
    /** Body heat that a warm or a cool meal gives. */
    private static final double MEAL_HEAT = 0.15;
    /** More mobs than this are not called by one cough, so that a horde costs no more than a group. */
    private static final int MOST_CALLED = 24;

    private IllnessEvents() {
    }

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, HealthMod.id(name));
    }

    @SubscribeEvent
    static void onEaten(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !DamageEvents.mortal(player)) {
            return;
        }
        ItemStack meal = event.getItem();
        PlayerBody state = player.getData(HealthMod.BODY);
        Body body = state.body;
        if (meal.is(SPOILED)) {
            body.ill.eat(Tuning.active);
            state.awake = true;
        }
        // The mod that sets the body heat counts its meals itself.
        boolean ownHeat = player.level().getGameTime() >= state.heatGivenUntil;
        if (meal.is(WARM)) {
            if (ownHeat) {
                body.heat = Math.max(body.heat, Math.min(0, body.heat + MEAL_HEAT));
            }
            body.ill.warm(0.08);
            state.cough.soothe();
        } else if (meal.is(COOL)) {
            if (ownHeat) {
                body.heat = Math.min(body.heat, Math.max(0, body.heat - MEAL_HEAT));
            }
            body.ill.cool(0.12);
        }
    }

    /** Cold hands draw a bow a third slower. Asked on both sides, so that the picture fits. */
    public static void slowDown(LivingEntityUseItemEvent.Tick event) {
        if (event.getItem().getItem() instanceof ProjectileWeaponItem && event.getEntity().tickCount % 4 == 0) {
            event.setDuration(event.getDuration() + 1);
        }
    }

    @SubscribeEvent
    static void onDraw(LivingEntityUseItemEvent.Tick event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getData(HealthMod.BODY).body.ill.clumsy()
                && DamageEvents.mortal(player)) {
            slowDown(event);
        }
    }

    /** A hard blow, a long fall or an explosion. The damage is what came through the armour. */
    public static void knock(ServerPlayer player, Body body, DamageSource source, boolean head, double damage) {
        boolean fall = source.is(DamageTypeTags.IS_FALL), explosion = source.is(DamageTypeTags.IS_EXPLOSION);
        // Hunger, poison or fire hurt without a blow. A falling anvil has no attacker, but it does strike the head.
        boolean struck = source.getDirectEntity() != null || source.is(DamageTypeTags.DAMAGES_HELMET);
        if (!fall && !explosion && (!struck || source.is(DamageTypeTags.IS_FIRE))) {
            return;
        }
        boolean helmet = player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof ArmorItem;
        body.ill.knock(Illnesses.blow(fall, explosion, head, damage, helmet), Tuning.active);
    }

    /** Once per second for a player whose body is not healthy. */
    public static void second(ServerPlayer player, PlayerBody state) {
        Illnesses ill = state.body.ill;
        if (ill.hunger() > 0 && !player.hasEffect(MobEffects.HUNGER)) {
            // Spoiled food already gives the hunger of the game for a while. Never both.
            player.causeFoodExhaustion((float) ill.hunger());
        }
        Cough.Sound sound = state.cough.tick(ill.stage(Illnesses.Kind.COLD), player.isCrouching(), player.getRandom()::nextDouble);
        if (sound != Cough.Sound.NONE && !player.isUnderWater()) {
            VisibleSigns.send(player, state.signs | (sound == Cough.Sound.COUGH ? VisibleSigns.COUGH : VisibleSigns.SNEEZE));
            int called = lure(player, Cough.range(sound, Tuning.active));
            HealthMod.LOGGER.debug("{} at {}: {} mobs called", sound, player.blockPosition(), called);
        }
        VisibleSigns.show(player, state, VisibleSigns.of(state.body, state.signs));
    }

    /** Mobs without a target come to the place of the sound. They do not know who it was, and nobody follows the player. */
    private static int lure(ServerPlayer player, double range) {
        if (range <= 0) {
            return 0;
        }
        int called = 0;
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(range, range / 2, range),
                mob -> mob instanceof Enemy && mob.getTarget() == null)) {
            double distance = mob.distanceTo(player);
            // The look for a wall is only worth its price where a wall would change the answer.
            boolean wall = distance > range / 2 && distance <= range && !mob.hasLineOfSight(player);
            if (Cough.hears(distance, range, wall, mob.getTarget() != null)
                    && mob.getNavigation().moveTo(player.getX(), player.getY(), player.getZ(), 1) && ++called >= MOST_CALLED) {
                break;
            }
        }
        return called;
    }
}
