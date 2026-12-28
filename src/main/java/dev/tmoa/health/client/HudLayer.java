package dev.tmoa.health.client;

import dev.tmoa.health.HealthConfig;
import dev.tmoa.health.HealthMod;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.ui.HudView;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.Set;

/**
 * The few things that may stand on the screen while playing: a line of warning, the bar of a treatment and, for players who
 * ask for it, a small body in a corner. The hearts are taken away here. By default the screen stays clean.
 */
@EventBusSubscriber(modid = HealthMod.ID, value = Dist.CLIENT)
final class HudLayer {
    /**
     * The hearts, and what other mods draw on them: AppleSkin the health that food would give, Farmer's Delight the health
     * of its comfort effect. Without the hearts these would hang in the air.
     */
    private static final Set<ResourceLocation> HEARTS = Set.of(VanillaGuiLayers.PLAYER_HEALTH,
            ResourceLocation.fromNamespaceAndPath("appleskin", "health_restored"),
            ResourceLocation.fromNamespaceAndPath("farmersdelight", "comfort"));
    private static final int TEXT = 0xFFE4E2D8, BAR_BACK = 0xFF3A3D35, BAR = 0xFFF0EAD2, BAR_WIDTH = 90;
    private static final int LINE_HEIGHT = 10, ABOVE_HOTBAR = 72, MARGIN = 4;

    // The corner figure, drawn anew only when something about it changed.
    private static GuiCanvas figure;
    private static Body figureBody;
    private static long figureLook;

    private HudLayer() {
    }

    @SubscribeEvent
    static void register(RegisterGuiLayersEvent event) {
        event.registerAboveAll(HealthMod.id("body"), HudLayer::draw);
    }

    @SubscribeEvent
    static void hideHearts(RenderGuiLayerEvent.Pre event) {
        if (HEARTS.contains(event.getName()) && !HealthConfig.SHOW_HEARTS.get()) {
            event.setCanceled(true);
        }
    }

    private static void draw(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || player.isCreative() || player.isSpectator()) {
            return;
        }
        ClientBody known = ClientBody.INSTANCE;
        boolean hurt = known.hurt || player.getHealth() < player.getMaxHealth() - 0.5F;
        if (hurt && HealthConfig.CORNER_FIGURE.get() && !minecraft.getDebugOverlay().showDebugScreen()) {
            corner(graphics, known, ClientBody.condition(player));
        }
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        int y = height - ABOVE_HOTBAR - LINE_HEIGHT * known.messages.lines.size();
        for (Messages.Line line : known.messages.lines) {
            graphics.drawCenteredString(minecraft.font, line.text(), width / 2, y, line.colour());
            y += LINE_HEIGHT;
        }
        // The health screen has its own bar.
        if (known.running != null && !(minecraft.screen instanceof HealthScreen)) {
            treatment(graphics, known, delta.getGameTimeDeltaPartialTick(false));
        }
    }

    private static void corner(GuiGraphics graphics, ClientBody known, double condition) {
        HealthConfig.Corner corner = HealthConfig.CORNER.get();
        int x = corner.right() ? graphics.guiWidth() - HudView.WIDTH - MARGIN : MARGIN;
        int y = corner.bottom() ? graphics.guiHeight() - HudView.HEIGHT - MARGIN : MARGIN;
        // Place and condition in one number: the figure can only look different when this or the body changed.
        long look = Math.round(condition * HudView.HEIGHT) + ((long) x << 26) + ((long) y << 42);
        if (figure == null) {
            figure = new GuiCanvas();
        }
        if (figureBody != known.own || figureLook != look) {
            figureBody = known.own;
            figureLook = look;
            figure.clear();
            HudView.draw(figure, known.own, condition, Tuning.active, x, y);
        }
        figure.show(graphics);
    }

    private static void treatment(GuiGraphics graphics, ClientBody known, float partial) {
        int middle = graphics.guiWidth() / 2, x = middle - BAR_WIDTH / 2, y = graphics.guiHeight() / 2 + 18;
        graphics.drawCenteredString(Minecraft.getInstance().font, known.runningText, middle, y, TEXT);
        graphics.fill(x, y + 11, x + BAR_WIDTH, y + 15, BAR_BACK);
        double share = Math.min(1, known.progress(partial));
        graphics.fill(x, y + 11, x + (int) (BAR_WIDTH * share), y + 15, BAR);
    }
}
