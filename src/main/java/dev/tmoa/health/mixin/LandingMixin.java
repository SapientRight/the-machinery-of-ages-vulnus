package dev.tmoa.health.mixin;

import dev.tmoa.health.HealthMod;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Observe the last packet of a fall without changing vanilla damage or movement. */
@Mixin(ServerPlayer.class)
abstract class LandingMixin {
    @Inject(method = "doCheckFallDamage(DDDZ)V", at = @At("HEAD"))
    private void tmoa_health$beforeLanding(double dx, double dy, double dz, boolean ground, CallbackInfo ci) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (ground && dy < 0 && player.fallDistance > 0) {
            player.getData(HealthMod.BODY).landingStep = -dy;
        }
    }

    @Inject(method = "doCheckFallDamage(DDDZ)V", at = @At("RETURN"))
    private void tmoa_health$afterLanding(double dx, double dy, double dz, boolean ground, CallbackInfo ci) {
        if (ground && dy < 0) {
            ((ServerPlayer) (Object) this).getData(HealthMod.BODY).landingStep = 0;
        }
    }
}
