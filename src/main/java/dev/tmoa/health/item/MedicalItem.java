package dev.tmoa.health.item;

import dev.tmoa.health.HealthConfig;
import dev.tmoa.health.rules.Treatment;
import dev.tmoa.health.treatment.Treatments;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Use it to treat yourself, or use it on another player. */
public final class MedicalItem extends Item {
    public final Treatment treatment;

    MedicalItem(Treatment treatment, Properties properties) {
        super(properties);
        this.treatment = treatment;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            Treatments.quick(server, server, treatment);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer giver && target instanceof ServerPlayer patient && HealthConfig.TREAT_OTHERS.get()) {
            Treatments.quick(giver, patient, treatment);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tmoa_health.effect." + treatment.id).withStyle(ChatFormatting.GRAY));
    }
}
