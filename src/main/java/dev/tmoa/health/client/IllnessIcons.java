package dev.tmoa.health.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.tmoa.health.HealthConfig;
import dev.tmoa.health.HealthMod;
import dev.tmoa.health.api.StatusIcons;
import dev.tmoa.health.rules.Illnesses;
import dev.tmoa.health.ui.EffectRow;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/**
 * Shows bleeding, infections and illnesses like status effects of the game, in line with the real ones. They are only
 * pictures. Other mods can add theirs with {@link StatusIcons}.
 */
@EventBusSubscriber(modid = HealthMod.ID, value = Dist.CLIENT)
final class IllnessIcons {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("hud/effect_background");
    private static final EffectRow.Sign[] SIGNS = EffectRow.Sign.ALL;
    private static final ResourceLocation[][] PICTURES = new ResourceLocation[SIGNS.length][];
    // One place for each own sign and then for each icon of another mod.
    /** Game time at which each icon appeared, or -1. */
    private static long[] since = {};
    /** The picture of each icon in this frame, or null. */
    private static ResourceLocation[] shown = {};

    static {
        for (int i = 0; i < SIGNS.length; i++) {
            PICTURES[i] = new ResourceLocation[SIGNS[i].worst + 1];
            for (int stage = 1; stage <= SIGNS[i].worst; stage++) {
                PICTURES[i][stage] = ResourceLocation.fromNamespaceAndPath(HealthMod.ID, SIGNS[i].picture(stage));
            }
        }
    }

    private IllnessIcons() {
    }

    /** Whether an icon tells of this illness, so that no line has to. */
    static boolean tells(Illnesses.Kind kind) {
        return EffectRow.shows(kind) && Minecraft.getInstance().level != null && HealthConfig.ILLNESS_ICONS.get();
    }

    @SubscribeEvent
    static void layers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.EFFECTS, HealthMod.id("illness_icons"), IllnessIcons::draw);
    }

    private static void draw(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        long now = minecraft.level.getGameTime();
        int count = look(now);
        if (count == 0 || hidden(minecraft, player)) {
            return;
        }
        int bad = bad(player), index = 0;
        double size = HealthConfig.ICON_SIZE.get() / 100.0;
        double left = EffectRow.left(graphics.guiWidth(), bad, count, size, HealthConfig.ICONS_LEFT.get());
        double y = EffectRow.y(minecraft.isDemo(), graphics.guiHeight(), size, HealthConfig.ICONS_DOWN.get());
        for (int i = 0; i < shown.length; i++) {
            if (shown[i] != null) {
                double x = EffectRow.x(graphics.guiWidth(), bad, index++, size, left);
                icon(graphics, shown[i], x, y, size, EffectRow.strength(now - since[i] + delta.getGameTimeDeltaPartialTick(false)));
            }
        }
    }

    /** Also while the icons are hidden, so that an old one does not appear anew afterwards. Returns how many there are. */
    private static int look(long now) {
        List<Supplier<ResourceLocation>> others = StatusIcons.all();
        if (since.length != SIGNS.length + others.size()) {
            since = new long[SIGNS.length + others.size()];
            shown = new ResourceLocation[since.length];
            Arrays.fill(since, -1);
        }
        int count = 0;
        for (int i = 0; i < since.length; i++) {
            shown[i] = i < SIGNS.length ? PICTURES[i][ClientBody.INSTANCE.signs[i]] : others.get(i - SIGNS.length).get();
            if (shown[i] == null) {
                since[i] = -1;
                continue;
            }
            count++;
            if (since[i] < 0 || since[i] > now) {
                since[i] = now;
            }
        }
        return count;
    }

    /** An open inventory lists the effects itself and leaves no room beside it. */
    private static boolean hidden(Minecraft minecraft, LocalPlayer player) {
        return minecraft.options.hideGui || player.isCreative() || player.isSpectator() || !HealthConfig.ILLNESS_ICONS.get()
                || minecraft.screen instanceof EffectRenderingInventoryScreen<?> inventory && inventory.canSeeEffects();
    }

    private static void icon(GuiGraphics graphics, ResourceLocation picture, double x, double y, double size, float strength) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale((float) size, (float) size, 1);
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, strength);
        graphics.blitSprite(BACKGROUND, 0, 0, EffectRow.FRAME, EffectRow.FRAME);
        graphics.blitSprite(picture, 3, 3, EffectRow.PICTURE, EffectRow.PICTURE);
        graphics.setColor(1, 1, 1, 1);
        pose.popPose();
    }

    /** Bad effects that the game shows. The same questions as in Gui.renderEffects. */
    private static int bad(LocalPlayer player) {
        int bad = 0;
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (effect.showIcon() && !effect.getEffect().value().isBeneficial()
                    && IClientMobEffectExtensions.of(effect).isVisibleInGui(effect)) {
                bad++;
            }
        }
        return bad;
    }
}
