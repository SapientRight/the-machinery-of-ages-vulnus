package dev.tmoa.health.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.tmoa.health.client.OwnSenses;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Dizziness after a hard blow, with the picture that the game itself draws for nausea. The effect is not given to the
 * player, because milk would end it and it would show a second icon, and the strength kept in the player also drives the
 * purple picture of the portal. So only the two answers that the drawing asks for are changed. If another mod replaces the
 * method, the picture keeps still and nothing breaks.
 */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @ModifyExpressionValue(method = "renderLevel", require = 0, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/util/Mth;lerp(FFF)F"))
    private float tmoa_health$dizzy(float strength) {
        return Math.max(strength, OwnSenses.dizziness());
    }

    /** Asked only for the speed: nausea turns slowly, a portal fast. */
    @ModifyExpressionValue(method = "renderLevel", require = 0, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/player/LocalPlayer;hasEffect(Lnet/minecraft/core/Holder;)Z"))
    private boolean tmoa_health$slowly(boolean nausea) {
        return nausea || OwnSenses.dizziness() > 0;
    }
}
