package dev.tmoa.health.item;

import dev.tmoa.health.rules.Treatment;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

/** Washed clean in water or a cauldron. Boiling is a normal cooking recipe. Neither makes it sterile, that takes alcohol. */
public final class DirtyClothItem extends Item {
    /** What it is when it is clean again. */
    private final Treatment clean;

    DirtyClothItem(Treatment clean, Properties properties) {
        super(properties);
        this.clean = clean;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.consume(wash(level, hit.getBlockPos(), stack));
    }

    private ItemStack wash(Level level, BlockPos pos, ItemStack stack) {
        level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.4F, 1.4F);
        return HealthItems.of(clean).toStack(stack.getCount());
    }

    /** One level of the water washes a whole stack. */
    public static ItemInteractionResult washInCauldron(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, ItemStack stack) {
        if (!(stack.getItem() instanceof DirtyClothItem dirty)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            player.setItemInHand(hand, dirty.wash(level, pos, stack));
            LayeredCauldronBlock.lowerFillLevel(state, level, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tmoa_health.effect.dirty").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tmoa_health.effect.dirty.boil").withStyle(ChatFormatting.GRAY));
    }
}
