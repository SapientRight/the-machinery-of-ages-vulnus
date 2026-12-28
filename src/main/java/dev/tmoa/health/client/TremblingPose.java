package dev.tmoa.health.client;

import dev.tmoa.health.HealthConfig;
import dev.tmoa.health.HealthMod;
import dev.tmoa.health.ui.Tremble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** Cold players tremble: their arms and body for everyone, the held item for oneself. */
@EventBusSubscriber(modid = HealthMod.ID, value = Dist.CLIENT)
public final class TremblingPose {
    private TremblingPose() {
    }

    /** Nobody in sight shivers or sweats, and the own shivering has faded. Then no frame costs more than this. */
    static boolean still() {
        return SignsInSight.none() && OwnSenses.calm();
    }

    /** Where the trembling of this player is now, -1 to 1. */
    private static double now(Entity player, float partial) {
        boolean own = player == Minecraft.getInstance().player;
        double strength = own ? OwnSenses.shaking(partial) : SignsInSight.trembling(player.getId());
        if (strength <= 0 || !HealthConfig.TREMBLING.get()) {
            return 0;
        }
        return Tremble.at((player.tickCount + partial) / 20.0, strength, player.getId());
    }

    /** Called by PlayerModelMixin after the game has posed the arms. With another player model it may do nothing. */
    public static void arms(PlayerModel<?> model, Entity player, float age) {
        // The hand in first person is posed with an age of 0 and has its own trembling.
        if (still() || age == 0) {
            return;
        }
        float now = (float) now(player, age - player.tickCount);
        if (now != 0) {
            shake(model, now);
        }
    }

    /** At most three degrees, on top of whatever the arms do. */
    static void shake(PlayerModel<?> model, float now) {
        model.rightArm.xRot += 0.05F * now;
        model.leftArm.xRot -= 0.05F * now;
        model.rightArm.zRot += 0.025F * now;
        model.leftArm.zRot += 0.025F * now;
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
    }

    /** The game keeps the pose around every entity, so nothing has to be put back. */
    @SubscribeEvent
    static void onPlayer(RenderPlayerEvent.Pre event) {
        if (!still()) {
            double now = now(event.getEntity(), event.getPartialTick());
            if (now != 0) {
                event.getPoseStack().translate(0.005 * now, 0, 0.003 * now);
            }
        }
    }

    /** Only the hands move, by about two pixels. */
    @SubscribeEvent
    static void onHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!still() && player != null && event.getHand() == InteractionHand.MAIN_HAND) {
            double now = now(player, event.getPartialTick());
            if (now != 0) {
                event.getPoseStack().translate(0.0035 * now, 0.0025 * now, 0);
            }
        }
    }
}
