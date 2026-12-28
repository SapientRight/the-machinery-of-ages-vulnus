package dev.tmoa.health.body;

import dev.tmoa.health.HealthMod;
import dev.tmoa.health.rules.Body;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Makes a hurt player slower and weaker, with attributes of the game, so that other mods see it like any other change. */
public final class BodyEffects {
    /** Name of all our changes to speed, damage and mining. The client asks for it too. */
    public static final ResourceLocation MODIFIER = HealthMod.id("wounds");

    private BodyEffects() {
    }

    static void apply(ServerPlayer player, Body.Effects effects) {
        modify(player, Attributes.MOVEMENT_SPEED, -effects.slow());
        modify(player, Attributes.ATTACK_DAMAGE, -effects.weak());
        modify(player, Attributes.BLOCK_BREAK_SPEED, -effects.mining());
    }

    private static void modify(ServerPlayer player, Holder<Attribute> attribute, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        // Steps of two percent keep a healing wound from sending the attribute every second.
        double rounded = Math.round(amount * 50) / 50.0;
        AttributeModifier current = instance.getModifier(MODIFIER);
        if ((current == null ? 0 : current.amount()) == rounded) {
            return;
        }
        instance.removeModifier(MODIFIER);
        if (rounded != 0) {
            instance.addTransientModifier(new AttributeModifier(MODIFIER, rounded, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }
}
