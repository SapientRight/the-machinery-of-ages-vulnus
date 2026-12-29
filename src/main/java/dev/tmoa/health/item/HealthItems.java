package dev.tmoa.health.item;

import dev.tmoa.health.HealthMod;
import dev.tmoa.health.rules.Treatment;
import dev.tmoa.health.ui.Outfit;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * All items and the creative tab. Treatments can share the same registered tool. Each
 * {@link Outfit} is one, so neither has to be listed here.
 */
public final class HealthItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HealthMod.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, HealthMod.ID);
    private static final Map<Treatment, DeferredItem<Item>> MEDICAL = new EnumMap<>(Treatment.class);
    private static final Map<Outfit, DeferredItem<Item>> CLOTHES = new EnumMap<>(Outfit.class);
    /** Dressings, cleaning, tools, medicine, blood, clothing. */
    private static final String[] ORDER = {
            "first_aid_kit", "rag", "bandage", "sterile_bandage", "dirty_rag", "dirty_bandage", "tourniquet", "splint",
            "fermented_mash", "medical_alcohol", "alcohol_wipe", "antiseptic", "tweezers", "suture_kit",
            "suture_thread", "surgical_thread", "burn_salve",
            "cooling_cloth", "heat_pack", "painkillers", "antibiotics", "saline", "empty_blood_bag", "blood_bag"};

    public static final DeferredItem<Item> DIRTY_RAG, DIRTY_BANDAGE, FERMENTED_MASH, MEDICAL_ALCOHOL, SUTURE_THREAD, SURGICAL_THREAD;

    static {
        for (Treatment treatment : Treatment.ALL) {
            if (treatment.needsItem() && treatment.tool() == treatment) {
                int uses = uses(treatment);
                MEDICAL.put(treatment, ITEMS.register(treatment.id, () -> new MedicalItem(treatment,
                        uses > 1 ? new Item.Properties().durability(uses).setNoRepair() : stack())));
            }
        }
        SUTURE_THREAD = ITEMS.register("suture_thread", () -> new SupplyItem("suture_thread", stack()));
        SURGICAL_THREAD = ITEMS.register("surgical_thread", () -> new SupplyItem("surgical_thread", stack()));
        DIRTY_RAG = ITEMS.register("dirty_rag", () -> new DirtyClothItem(Treatment.RAG, stack()));
        DIRTY_BANDAGE = ITEMS.register("dirty_bandage", () -> new DirtyClothItem(Treatment.BANDAGE, stack()));
        // The mash has the bottle of its water in it. Whoever uses up the alcohol gets the bottle back.
        FERMENTED_MASH = ITEMS.register("fermented_mash", () -> new SupplyItem("fermented_mash", stack()));
        MEDICAL_ALCOHOL = ITEMS.register("medical_alcohol",
                () -> new SupplyItem("medical_alcohol", stack().craftRemainder(Items.GLASS_BOTTLE)));
        for (Outfit outfit : Outfit.ALL) {
            CLOTHES.put(outfit, ITEMS.register(outfit.id, () -> new OutfitItem(outfit, new Item.Properties())));
        }
        // Right behind the last tab of the game. Of all tabs that could stand there the game takes the first by name, hence the 0.
        TABS.register("0_main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.tmoa_health"))
                .withTabsBefore(ResourceLocation.withDefaultNamespace("spawn_eggs"))
                .icon(() -> of(Treatment.FIRST_AID_KIT).toStack())
                .displayItems((parameters, output) -> sorted().forEach(output::accept)).build());
    }

    private HealthItems() {
    }

    /** Small stacks, so that a bag full of bandages is a choice. */
    private static Item.Properties stack() {
        return new Item.Properties().stacksTo(16);
    }

    /** How often one item can be used. */
    private static int uses(Treatment treatment) {
        return switch (treatment) {
            case ANTISEPTIC, BURN_SALVE -> 4;
            case SUTURE_KIT, FIRST_AID_KIT -> 5;
            case TWEEZERS -> 48;
            default -> 1;
        };
    }

    /** In the order of the tab, then whatever has no place in it: the clothes. */
    private static Set<Item> sorted() {
        Set<Item> all = new LinkedHashSet<>();
        for (String name : ORDER) {
            all.add(BuiltInRegistries.ITEM.get(HealthMod.id(name)));
        }
        ITEMS.getEntries().forEach(item -> all.add(item.get()));
        return all;
    }

    public static void register(IEventBus bus) {
        OutfitItem.MATERIALS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
    }

    public static DeferredItem<Item> of(Treatment treatment) {
        return MEDICAL.get(treatment.tool());
    }

    public static DeferredItem<Item> of(Outfit outfit) {
        return CLOTHES.get(outfit);
    }

    /** Null for everything that is not a medical item. */
    public static Treatment treatment(ItemStack stack) {
        return stack.getItem() instanceof MedicalItem item ? item.treatment : null;
    }

    public static boolean is(ItemStack stack, Treatment treatment) {
        return stack.getItem() instanceof MedicalItem item && item.treatment == treatment.tool();
    }
}
