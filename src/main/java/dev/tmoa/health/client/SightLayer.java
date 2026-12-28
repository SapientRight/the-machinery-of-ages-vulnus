package dev.tmoa.health.client;

import dev.tmoa.health.HealthConfig;
import dev.tmoa.health.HealthMod;
import dev.tmoa.health.ui.Sight;
import dev.tmoa.health.ui.Swoon;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * What a hurt or hot player has before the eyes: fading colours, a warm light, a haze. Everything is a thin cover over the
 * finished picture, so it works with every shader pack. The strengths are in {@link Sight} and {@link Swoon}.
 */
@EventBusSubscriber(modid = HealthMod.ID, value = Dist.CLIENT)
final class SightLayer {
    private static final int BLACK = 0x0A0303, EDGE = 0x140404, GREY = 0x6A6A6A, SUN = 0xF0B428, MIST = 0xB8B4AC;

    private SightLayer() {
    }

    @SubscribeEvent
    static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, HealthMod.id("sight"), SightLayer::draw);
    }

    private static void draw(GuiGraphics graphics, DeltaTracker delta) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isCreative() || player.isSpectator()) {
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(false);
        double seconds = (player.tickCount + partial) / 20.0;
        if (HealthConfig.FADING.get() && player.isAlive()) {
            fading(graphics, player, partial);
        }
        if (HealthConfig.HEAT_TINT.get()) {
            sun(graphics, Swoon.tint(seconds, OwnSenses.heat(partial)));
        }
        if (HealthConfig.HAZE.get()) {
            haze(graphics, ClientBody.INSTANCE.haze, 0.75 + 0.25 * Math.sin(seconds * 1.3));
        }
    }

    private static void fading(GuiGraphics graphics, LocalPlayer player, float partial) {
        ClientBody known = ClientBody.INSTANCE;
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        double fade = Sight.fade(known.own.bloodLoss, ClientBody.condition(player), known.bleeding(player) + known.draining(player));
        double dark = known.darkBefore + (known.dark - known.darkBefore) * partial;
        if (dark > 0.01) {
            graphics.fill(0, 0, width, height, cover(Sight.DARK * dark, BLACK));
        }
        if (fade > 0.02) {
            // Grey over everything takes the colours out without hiding anything.
            graphics.fill(0, 0, width, height, cover(Sight.GREY * fade, GREY));
            int edge = cover(Sight.EDGE * fade, EDGE);
            graphics.fillGradient(0, 0, width, height / 3, edge, EDGE);
            graphics.fillGradient(0, height - height / 3, width, height, EDGE, edge);
        }
    }

    /** The sun in the eyes: warm from above, hardly anything below. */
    private static void sun(GuiGraphics graphics, double heat) {
        if (heat > 0.01) {
            int width = graphics.guiWidth(), height = graphics.guiHeight();
            graphics.fill(0, 0, width, height, cover(Swoon.TINT * heat, SUN));
            graphics.fillGradient(0, 0, width, height * 3 / 5, cover(Swoon.TINT_TOP * heat, SUN), SUN);
        }
    }

    /** @param wave the haze comes and goes slowly, so that the eyes do not get used to it */
    private static void haze(GuiGraphics graphics, double haze, double wave) {
        if (haze > 0.03) {
            int width = graphics.guiWidth(), height = graphics.guiHeight();
            double strength = Math.min(1, haze) * wave;
            int mist = cover(0.32 * strength, MIST);
            graphics.fill(0, 0, width, height, cover(0.1 * strength, MIST));
            graphics.fillGradient(0, 0, width, height / 2, mist, MIST);
            graphics.fillGradient(0, height / 2, width, height, MIST, mist);
        }
    }

    /** The colour with this share of cover. A colour without any is fully clear. */
    private static int cover(double share, int colour) {
        return (int) (255 * Math.max(0, Math.min(1, share))) << 24 | colour;
    }
}
