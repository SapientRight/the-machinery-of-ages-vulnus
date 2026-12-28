package dev.tmoa.health.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.tmoa.health.body.BodyTicker;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A bleeding player does not heal from food, and does not burn the food for it either.
 * <p>
 * LivingHealEvent cannot do this: it does not say where the healing comes from, so it would also stop potions and golden
 * apples, and the food would be used up all the same. Only the answer to "is the player hurt" is
 * changed, so other mods can change the same method. If one replaces the method, this does nothing instead of crashing.
 */
@Mixin(FoodData.class)
abstract class FoodDataMixin {
    @ModifyExpressionValue(method = "tick", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;isHurt()Z"))
    private boolean tmoa_health$waitForTheWounds(boolean hurt, Player player) {
        return hurt && (!(player instanceof ServerPlayer server) || BodyTicker.mayRegenerate(server));
    }
}
