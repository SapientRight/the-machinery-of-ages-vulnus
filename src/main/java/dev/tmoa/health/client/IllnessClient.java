package dev.tmoa.health.client;

import dev.tmoa.health.HealthConfig;
import dev.tmoa.health.HealthMod;
import dev.tmoa.health.illness.IllnessEvents;
import dev.tmoa.health.rules.Illnesses;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/**
 * The clock of everything an illness does on a client. Each tick it tells {@link OwnSenses}, {@link SignsInSight} and
 * {@link IllnessSounds} how the body is, and it clears them when the world changes.
 */
@EventBusSubscriber(modid = HealthMod.ID, value = Dist.CLIENT)
final class IllnessClient {
    private IllnessClient() {
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        Illnesses ill = ClientBody.INSTANCE.own.ill;
        boolean mortal = player.isAlive() && !player.isCreative() && !player.isSpectator();
        boolean concussed = mortal && ill.concussion > 0;
        // Also in the pause menu, or its volume slider would not show what it does.
        IllnessSounds.tickHearing(minecraft, concussed && HealthConfig.MUFFLED_SOUNDS.get());
        if (minecraft.isPaused()) {
            return;
        }
        double trembling = mortal ? SignsInSight.trembling(player.getId()) : 0;
        double swelter = mortal ? ill.swelter(ClientBody.INSTANCE.own.heat) : 0;
        OwnSenses.tick(swelter, trembling, concussed, ViewMotion.aiming(player));
        SignsInSight.tickSweat(minecraft, player);
        IllnessSounds.tickBreath(player, ill, trembling);
    }

    /** The server slows the bow as well. Without this the picture would show it ready too early. */
    @SubscribeEvent
    static void onDraw(LivingEntityUseItemEvent.Tick event) {
        if (event.getEntity() instanceof LocalPlayer player && !player.isCreative() && ClientBody.INSTANCE.own.ill.clumsy()) {
            IllnessEvents.slowDown(event);
        }
    }

    @SubscribeEvent
    static void onGone(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() && !SignsInSight.none()) {
            SignsInSight.forget(event.getEntity().getId());
        }
    }

    /** Another dimension or a new life. */
    @SubscribeEvent
    static void onClone(ClientPlayerNetworkEvent.Clone event) {
        SignsInSight.forgetAll();
        OwnSenses.clear();
    }

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        SignsInSight.forgetAll();
        OwnSenses.clear();
        IllnessSounds.clearHearing();
    }
}
