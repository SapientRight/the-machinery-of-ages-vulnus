package dev.tmoa.health.illness;

import dev.tmoa.health.HealthMod;
import dev.tmoa.health.HealthNetwork;
import dev.tmoa.health.body.PlayerBody;
import dev.tmoa.health.rules.Body;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * What everyone sees and hears of an ill player, packed into one number: the first four bits are the strength of the
 * trembling from 0 to 15, then one bit each for sweat, a sneeze and a cough. The first two last until the next number, a
 * sneeze and a cough are over at once.
 */
@EventBusSubscriber(modid = HealthMod.ID)
public final class VisibleSigns {
    public static final int TREMBLE = 15, SWEAT = 16, SNEEZE = 32, COUGH = 64;

    private VisibleSigns() {
    }

    /** @param before the signs until now, so that the trembling does not change with every small step of the cold */
    public static int of(Body body, int before) {
        return body.ill.shiver(body.heat, before & TREMBLE, TREMBLE) | (body.ill.heatStage > 0 ? SWEAT : 0);
    }

    /** Tells everyone in sight, but only when something changed. */
    public static void show(ServerPlayer player, PlayerBody state, int signs) {
        if (signs != state.signs) {
            state.signs = signs;
            send(player, signs);
        }
    }

    static void send(ServerPlayer player, int signs) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new HealthNetwork.Signs(player.getId(), signs));
    }

    /** Someone comes into sight who already trembles. */
    @SubscribeEvent
    static void onSeen(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seen && event.getEntity() instanceof ServerPlayer viewer) {
            int signs = seen.getData(HealthMod.BODY).signs;
            if (signs != 0) {
                PacketDistributor.sendToPlayer(viewer, new HealthNetwork.Signs(seen.getId(), signs));
            }
        }
    }
}
