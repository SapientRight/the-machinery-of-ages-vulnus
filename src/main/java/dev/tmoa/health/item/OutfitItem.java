package dev.tmoa.health.item;

import dev.tmoa.health.HealthMod;
import dev.tmoa.health.ui.Outfit;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;

/** Clothing against cold or heat, worn as armour. What it does for the body heat is in the item tags and in OwnHeat. */
public final class OutfitItem extends ArmorItem {
    static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, HealthMod.ID);
    private static final Type[] TYPES = {Type.HELMET, Type.CHESTPLATE, Type.LEGGINGS, Type.BOOTS};
    /** As much protection as chainmail, and as much as iron. */
    private static final Holder<ArmorMaterial> WINTER = material("winter", 2, 5, 4, 1), HEAT = material("heat", 2, 6, 5, 2);

    private final Outfit outfit;

    OutfitItem(Outfit outfit, Properties properties) {
        super(outfit.warm() ? WINTER : HEAT, TYPES[outfit.place],
                properties.durability(TYPES[outfit.place].getDurability(outfit.warm() ? 12 : 15)));
        this.outfit = outfit;
    }

    private static Holder<ArmorMaterial> material(String name, int... points) {
        return MATERIALS.register(name, () -> new ArmorMaterial(Util.make(new EnumMap<>(Type.class), map -> {
            for (int i = 0; i < TYPES.length; i++) {
                map.put(TYPES[i], points[i]);
            }
        }), 10, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.LEATHER),
                List.of(new ArmorMaterial.Layer(HealthMod.id(name))), 0, 0));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(outfit.warm() ? "tmoa_health.effect.warm_clothing" : "tmoa_health.effect.heat_clothing")
                .withStyle(ChatFormatting.GRAY));
    }
}
