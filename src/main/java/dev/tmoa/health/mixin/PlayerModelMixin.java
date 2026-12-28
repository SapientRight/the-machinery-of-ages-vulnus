package dev.tmoa.health.mixin;

import dev.tmoa.health.client.TremblingPose;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shivering arms. The game poses the arms and draws them in one go, and no event lies between, so a render layer or an
 * event comes too early or too late. It only adds to what is there. If another mod replaces the method, the arms keep
 * still and nothing breaks.
 */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"), require = 0)
    private void tmoa_health$shiver(LivingEntity entity, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch,
                                     CallbackInfo info) {
        TremblingPose.arms((PlayerModel<?>) (Object) this, entity, age);
    }
}
