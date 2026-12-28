package dev.tmoa.health.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Something to make medicine from. It does nothing by itself, so its tooltip says what it is for. */
public final class SupplyItem extends Item {
    private final String text;

    SupplyItem(String name, Properties properties) {
        super(properties);
        text = "tmoa_health.effect." + name;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(text).withStyle(ChatFormatting.GRAY));
    }
}
