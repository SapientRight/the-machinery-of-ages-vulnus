package dev.tmoa.health;

import com.mojang.logging.LogUtils;
import dev.tmoa.health.body.BodyStorage;
import dev.tmoa.health.body.PlayerBody;
import dev.tmoa.health.item.DirtyClothItem;
import dev.tmoa.health.item.HealthItems;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.slf4j.Logger;

import java.util.function.Supplier;

/** The start of the mod on both sides. The part that only a client has is in {@code client.HealthClientMod}. */
@Mod(HealthMod.ID)
public final class HealthMod {
    public static final String ID = "tmoa_health";
    public static final Logger LOGGER = LogUtils.getLogger();

    // What a player can die of. The files are in data/tmoa_health/damage_type.
    public static final ResourceKey<DamageType> BLOOD_LOSS = death("blood_loss");
    public static final ResourceKey<DamageType> BLOOD_POISONING = death("blood_poisoning");
    public static final ResourceKey<DamageType> HYPOTHERMIA = death("hypothermia");
    public static final ResourceKey<DamageType> HEAT_STROKE = death("heat_stroke");
    public static final ResourceKey<DamageType> PNEUMONIA = death("pneumonia");

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ID);
    /** The body of every player. Not copied on death, so a new life always starts unhurt. */
    public static final Supplier<AttachmentType<PlayerBody>> BODY = ATTACHMENTS.register("body",
            () -> AttachmentType.builder(PlayerBody::new).serialize(BodyStorage.INSTANCE).copyHandler((old, holder, provider) -> {
                CompoundTag saved = BodyStorage.INSTANCE.write(old, provider);
                return saved == null ? null : BodyStorage.INSTANCE.read(holder, saved, provider);
            }).build());

    public HealthMod(IEventBus bus, ModContainer container) {
        ATTACHMENTS.register(bus);
        HealthItems.register(bus);
        bus.addListener(HealthConfig::onLoad);
        bus.addListener(HealthConfig::onReload);
        bus.addListener(HealthMod::setup);
        container.registerConfig(ModConfig.Type.SERVER, HealthConfig.SERVER_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, HealthConfig.CLIENT_SPEC);
    }

    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            CauldronInteraction.WATER.map().put(HealthItems.DIRTY_RAG.get(), DirtyClothItem::washInCauldron);
            CauldronInteraction.WATER.map().put(HealthItems.DIRTY_BANDAGE.get(), DirtyClothItem::washInCauldron);
        });
    }

    private static ResourceKey<DamageType> death(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, id(name));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
