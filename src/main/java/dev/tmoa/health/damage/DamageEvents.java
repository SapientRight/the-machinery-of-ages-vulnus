package dev.tmoa.health.damage;

import dev.tmoa.health.HealthConfig;
import dev.tmoa.health.HealthMod;
import dev.tmoa.health.api.TraumaApi;
import dev.tmoa.health.api.WoundMadeEvent;
import dev.tmoa.health.body.ApiAccess;
import dev.tmoa.health.body.PlayerBody;
import dev.tmoa.health.illness.IllnessEvents;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Profile;
import dev.tmoa.health.rules.Stitches;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;
import dev.tmoa.health.rules.WoundType;
import dev.tmoa.health.rules.Wounding;
import dev.tmoa.health.treatment.Treatments;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingUseTotemEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Turns damage into wounds. A hit goes through three steps: before the armour counts the part of the body is chosen, after
 * the damage is settled it is added up, and at the end of the tick the whole hit is judged by {@link Wounding}.
 */
@EventBusSubscriber(modid = HealthMod.ID)
public final class DamageEvents {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private DamageEvents() {
    }

    /** Machines such as the Deployer act through fake players. They have no body. */
    public static boolean mortal(ServerPlayer player) {
        return !player.isCreative() && !player.isSpectator() && !player.isFakePlayer();
    }

    /** Step one. Picks the part before the armour counts, because only the piece over that part protects. */
    @SubscribeEvent(priority = EventPriority.LOW)
    static void onIncoming(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !mortal(player)) {
            return;
        }
        DamageSource source = event.getSource();
        PlayerBody state = player.getData(HealthMod.BODY);
        PlayerBody.Aimed aimed = state.aimed = aim(player, source);
        if (aimed != null && player.getArmorValue() > 0 && HealthConfig.ARMOUR_BY_PART.get() && !source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            Part part = aimed.part();
            // As strong as a full suit of this piece, so that a complete armour protects like in vanilla.
            double covered = aimed.armour() / part.slot.share;
            event.addReductionModifier(DamageContainer.Reduction.ARMOR,
                    (container, reduction) -> armourOfPart(player, source, container.getNewDamage(), reduction, covered));
        }
    }

    /** The reduction by armour, corrected for the piece over the part that was hit. */
    private static float armourOfPart(ServerPlayer player, DamageSource source, float damage, float reduction, double covered) {
        double worn = 0;
        for (Part.Slot slot : Part.Slot.values()) {
            worn += armour(player, slot);
        }
        // Armour that does not come from the four pieces protects the whole body.
        float points = player.getArmorValue(), toughness = (float) player.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        double other = Math.max(0, points - worn);
        float usual = CombatRules.getDamageAfterAbsorb(player, damage, source, points, toughness);
        float here = CombatRules.getDamageAfterAbsorb(player, damage, source, (float) Math.min(30, covered + other), toughness);
        // Only the difference is added, so what other mods did to the reduction stays.
        return Math.max(0, Math.min(damage, reduction + usual - here));
    }

    /** Null when this damage makes no wounds. */
    private static PlayerBody.Aimed aim(ServerPlayer player, DamageSource source) {
        Profile profile = Profiles.find(source);
        if (profile.ignore()) {
            return null;
        }
        Part part = profile.part(player.getRandom()::nextDouble, height(player, source));
        double blocks = source.is(DamageTypeTags.IS_FALL)
                ? Stitches.distance(player.fallDistance, player.getData(HealthMod.BODY).landingStep) : 0;
        return new PlayerBody.Aimed(source, profile, part, armour(player, part.slot) * part.cover, blocks);
    }

    private static double armour(ServerPlayer player, Part.Slot slot) {
        return player.getItemBySlot(SLOTS[slot.ordinal()]).getItem() instanceof ArmorItem armour ? armour.getDefense() : 0;
    }

    /** Where a projectile struck, 0 at the feet and 1 at the top of the head, or -1. */
    private static double height(ServerPlayer player, DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (direct == null || direct == source.getEntity()) {
            return -1;
        }
        // A fast bullet may already be past the player, so follow its path to the middle of the body.
        Vec3 at = direct.position(), way = direct.getDeltaMovement();
        double flat = way.x * way.x + way.z * way.z;
        double y = at.y;
        if (flat > 0.01) {
            double back = ((player.getX() - at.x) * way.x + (player.getZ() - at.z) * way.z) / flat;
            y += way.y * Math.max(-2, Math.min(2, back));
        }
        double height = (y - player.getY()) / player.getBbHeight();
        return height < -0.3 || height > 1.3 ? -1 : Math.max(0, Math.min(1, height));
    }

    /** Step two. The last to be asked, so that every other mod has had its say about the damage. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0 || !mortal(player)) {
            return;
        }
        PlayerBody state = player.getData(HealthMod.BODY);
        PlayerBody.Aimed aimed = state.aimed;
        state.aimed = null;
        // Cold, hunger and bleeding go on during a treatment. Only a real hit stops it.
        if ((state.action != null || state.helper != null) && Profiles.find(event.getSource()).interrupts()) {
            Treatments.interrupt(player, state);
        }
        if (aimed != null && aimed.source() != event.getSource()) {
            // Another mod hurt the player again in the middle of this damage.
            aimed = aim(player, event.getSource());
        }
        if (aimed == null) {
            return;
        }
        state.awake = true;
        if (state.pending == null) {
            state.pending = new PlayerBody.Pending();
        }
        state.pending.add(aimed, event.getNewDamage());
    }

    /** Step three. Called at the end of the tick, when all damage of the tick is known. */
    public static void settle(ServerPlayer player, PlayerBody state) {
        PlayerBody.Pending hit = state.pending;
        state.pending = null;
        PlayerBody.Aimed aimed = hit.aimed;
        double full = player.getMaxHealth();
        if (!state.body.wounds.isEmpty()) {
            Stitches.Impact impact = Stitches.classify(aimed.source().is(DamageTypeTags.IS_FALL),
                    aimed.source().is(DamageTypeTags.IS_EXPLOSION), aimed.profile().dose() == null && aimed.profile().interrupts(),
                    aimed.fallBlocks(), hit.most);
            if (impact != Stitches.Impact.NONE && Stitches.apply(state.body, impact, aimed.part(), player.getRandom()::nextDouble)) {
                player.displayClientMessage(Component.translatable("tmoa_health.message.reopened"), true);
            }
        }
        Wound wound = Wounding.hit(state.body, aimed.profile(), aimed.part(), hit.amount * 20 / full, player.getHealth() / full,
                aimed.armour(), Tuning.active,
                player.getRandom()::nextDouble);
        IllnessEvents.knock(player, state.body, aimed.source(), aimed.part() == Part.HEAD, hit.amount * 20 / full);
        state.lastHit = new TraumaApi.Hit(aimed.part().id, wound == null ? null : wound.type.id, player.level().getGameTime());
        if (wound != null) {
            made(player, wound, aimed.source());
        } else if (state.body.armourStopped) {
            ApiAccess.woundStopped(player, aimed.part().id, aimed.source());
        }
    }

    /**
     * Everything that follows a new wound: the body wakes up, a sound, and the news for other mods.
     *
     * @param source null for a wound that does not come from damage
     */
    public static void made(ServerPlayer player, Wound wound, DamageSource source) {
        player.getData(HealthMod.BODY).awake = true;
        if (wound.type.bleeding != WoundType.Bleeding.NONE) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 0.5F, 0.6F);
        } else if (wound.type == WoundType.FRACTURE) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.TURTLE_EGG_CRACK, SoundSource.PLAYERS, 1F, 0.5F);
        }
        NeoForge.EVENT_BUS.post(new WoundMadeEvent(player, wound.id, wound.part.id, wound.type.id, source));
    }

    /** A totem saves the life it was made for: it also closes the wounds. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onTotem(LivingUseTotemEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerBody state = player.getData(HealthMod.BODY);
            state.body.clear();
            state.pending = null;
            state.owed = 0;
        }
    }

    /** Glass broken with a bare hand cuts it in one of four cases, and mostly leaves only a scratch. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !HealthConfig.GLASS_CUTS.get() || !mortal(player)) {
            return;
        }
        boolean glass = event.getState().is(Tags.Blocks.GLASS_BLOCKS) || event.getState().is(Tags.Blocks.GLASS_PANES);
        if (!glass || !player.getMainHandItem().isEmpty() || player.getRandom().nextInt(4) != 0) {
            return;
        }
        PlayerBody state = player.getData(HealthMod.BODY);
        Wound wound = Wounding.put(state.body, player.getRandom().nextInt(3) == 0 ? Part.LEFT_HAND : Part.RIGHT_HAND,
                player.getRandom().nextInt(8) == 0 ? WoundType.LACERATION : WoundType.SCRATCH, Tuning.active);
        if (wound != null) {
            player.displayClientMessage(Component.translatable("tmoa_health.message.glass"), true);
            made(player, wound, null);
        }
    }
}
