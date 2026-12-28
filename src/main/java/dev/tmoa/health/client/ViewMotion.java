package dev.tmoa.health.client;

import dev.tmoa.health.HealthConfig;
import dev.tmoa.health.HealthMod;
import dev.tmoa.health.body.BodyEffects;
import dev.tmoa.health.ui.Swoon;
import dev.tmoa.health.ui.Tremble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The own view shivers in the cold and sways in the heat. Only the drawn picture moves: the game takes the target of the
 * crosshair and every shot from the player, and nothing here may ever turn the player. check.py watches over that.
 */
@EventBusSubscriber(modid = HealthMod.ID, value = Dist.CLIENT)
final class ViewMotion {
    /** The field of view of the game itself, and how much narrower other mods made it: the sight of a gun. */
    private static double plainFov = 1, zoom = 1;

    private ViewMotion() {
    }

    /** With a bow, a spyglass or the sight of a gun. */
    static boolean aiming(LocalPlayer player) {
        return zoom < 0.95 || player.isUsingItem()
                && (player.getUseItem().getItem() instanceof ProjectileWeaponItem || player.isScoping());
    }

    @SubscribeEvent
    static void onView(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (TremblingPose.still() && OwnSenses.cool() || player == null || minecraft.screen != null || minecraft.isPaused()
                || event.getCamera().isDetached() || event.getCamera().getEntity() != player || unwanted(minecraft)) {
            return;
        }
        float partial = (float) event.getPartialTick();
        double seconds = (player.tickCount + event.getPartialTick()) / 20;
        double strength = HealthConfig.VIEW_SHIVER.get() / 100.0 * (aiming(player) ? 0.3 : 1);
        shiver(event, seconds, OwnSenses.shaking(partial), player.getId(), strength);
        sway(event, seconds, strength * OwnSenses.heat(partial));
    }

    /** Players who get sick from a moving picture have already said so in the options of the game. */
    private static boolean unwanted(Minecraft minecraft) {
        return minecraft.options.screenEffectScale().get() <= 0 || minecraft.options.damageTiltStrength().get() <= 0;
    }

    static void sway(ViewportEvent.ComputeCameraAngles event, double seconds, double heat) {
        if (heat > 0) {
            event.setYaw(event.getYaw() + (float) Swoon.yaw(seconds, heat));
            event.setPitch(event.getPitch() + (float) Swoon.pitch(seconds, heat));
            event.setRoll(event.getRoll() + (float) Swoon.roll(seconds, heat));
        }
    }

    static void shiver(ViewportEvent.ComputeCameraAngles event, double seconds, double trembling, int seed, double strength) {
        if (trembling > 0 && strength > 0) {
            event.setYaw(event.getYaw() + (float) (strength * Tremble.yaw(seconds, trembling, seed)));
            event.setPitch(event.getPitch() + (float) (strength * Tremble.pitch(seconds, trembling, seed)));
            event.setRoll(event.getRoll() + (float) (strength * Tremble.roll(seconds, trembling, seed)));
        }
    }

    /** The game narrows the picture of a slow player. Wounds and cold slow the feet, but they leave the picture alone. */
    @SubscribeEvent
    static void onSlow(ComputeFovModifierEvent event) {
        AttributeInstance speed = event.getPlayer().getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeModifier ours = speed == null ? null : speed.getModifier(BodyEffects.MODIFIER);
        double walking = event.getPlayer().getAbilities().getWalkingSpeed();
        if (ours != null && walking > 0) {
            double more = event.getFovModifier() * (widen(speed.getValue(), walking, ours.amount()) - 1);
            double scale = Minecraft.getInstance().options.fovEffectScale().get();
            event.setNewFovModifier((float) (event.getNewFovModifier() + more * scale));
        }
    }

    /** How much wider the picture would be without our slowness. The game uses (speed / walking + 1) / 2. */
    static double widen(double speed, double walking, double slowness) {
        return (speed / (1 + slowness) / walking + 1) / (speed / walking + 1);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void beforeZoom(ViewportEvent.ComputeFov event) {
        if (event.usedConfiguredFov()) {
            plainFov = event.getFOV();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void afterZoom(ViewportEvent.ComputeFov event) {
        if (event.usedConfiguredFov()) {
            zoom = event.getFOV() / Math.max(1, plainFov);
        }
    }
}
