package dev.tmoa.health.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.tmoa.health.HealthConfig;
import dev.tmoa.health.HealthMod;
import dev.tmoa.health.HealthNetwork;
import dev.tmoa.health.ui.Sight;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;

/** The key of the health screen, and the look at the own body in every tick: danger, heartbeat and messages. */
@EventBusSubscriber(modid = HealthMod.ID, value = Dist.CLIENT)
public final class HealthClient {
    static final KeyMapping OPEN = new KeyMapping("key.tmoa_health.screen", KeyConflictContext.IN_GAME, KeyModifier.NONE,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.tmoa_health");
    /** Enhanced Visuals has its own heartbeat for low health. Two hearts at once would be odd. */
    private static final boolean OTHER_HEARTBEAT = ModList.get().isLoaded("enhancedvisuals");
    private static boolean withAlt;
    /** Ticks until the next beat of the heart. */
    private static int beat;

    private HealthClient() {
    }

    @SubscribeEvent
    static void keys(RegisterKeyMappingsEvent event) {
        event.register(OPEN);
        // Any early moment that only a client has will do.
        HealthNetwork.receiver = ClientBody.INSTANCE;
    }

    /** ALT and H belong to other mods. The key is remembered with the modifiers of its press, not those of the next tick. */
    @SubscribeEvent
    static void onKey(InputEvent.Key event) {
        if (event.getAction() == GLFW.GLFW_PRESS && OPEN.matches(event.getKey(), event.getScanCode())) {
            withAlt = (event.getModifiers() & GLFW.GLFW_MOD_ALT) != 0;
        }
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        while (OPEN.consumeClick()) {
            if (!withAlt && !Screen.hasAltDown() && minecraft.screen == null && !player.isSpectator()) {
                minecraft.setScreen(new HealthScreen(-1, null));
            }
        }
        withAlt = false;
        if (!minecraft.isPaused()) {
            watch(player, minecraft.level.getGameTime());
        }
    }

    private static void watch(LocalPlayer player, long now) {
        ClientBody known = ClientBody.INSTANCE;
        known.tickTreatment();
        boolean safe = player.isCreative() || player.isSpectator() || !player.isAlive();
        double condition = ClientBody.condition(player);
        double blood = safe ? 0 : known.bleeding(player), drain = safe ? 0 : known.draining(player);
        double danger = safe ? 0 : Sight.danger(known.own.bloodLoss, condition, blood);
        known.watch(danger, condition, blood, drain, now);
        if (danger > 0 && !OTHER_HEARTBEAT && HealthConfig.HEARTBEAT.get() && --beat <= 0) {
            // Faster, louder and higher the closer death is.
            beat = (int) (34 - 16 * danger);
            player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, (float) (0.4 + 0.6 * danger),
                    (float) (0.9 + 0.2 * danger));
        }
    }

    /** Answers of the server above the hotbar. Without all messages only those stay that explain why an item did nothing. */
    @SubscribeEvent
    static void onAnswer(ClientChatReceivedEvent.System event) {
        if (!event.isOverlay() || HealthConfig.ALL_MESSAGES.get()
                || !(event.getMessage().getContents() instanceof TranslatableContents text)) {
            return;
        }
        String key = text.getKey();
        if (key.startsWith("tmoa_health.message.") && !key.endsWith(".nothing") && !key.endsWith(".too_weak")) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientBody.INSTANCE.forget();
    }

    @SubscribeEvent
    static void onRespawn(ClientPlayerNetworkEvent.Clone event) {
        ClientBody.INSTANCE.forget();
    }
}
