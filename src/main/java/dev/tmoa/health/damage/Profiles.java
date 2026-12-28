package dev.tmoa.health.damage;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import dev.tmoa.health.HealthMod;
import dev.tmoa.health.rules.Profile;
import dev.tmoa.health.rules.ProfileTable;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Reads data/&lt;namespace&gt;/tmoa_health/profile and finds the profile of a hit. */
@EventBusSubscriber(modid = HealthMod.ID)
public final class Profiles extends SimpleJsonResourceReloadListener {
    private static final Profile NONE = new Profile("none", 0, List.of(), List.of(), List.of(), Profile.Aim.ATTACK,
            new double[0], 0, 0, null, true, false);
    /** The files as they were read, the most important first. Sorted into the table once the tags are known. */
    private static volatile List<Profile> all = List.of();
    private static volatile ProfileTable<DamageType, EntityType<?>, Item> table;

    private Profiles() {
        super(new GsonBuilder().create(), "tmoa_health/profile");
    }

    @SubscribeEvent
    static void onReload(AddReloadListenerEvent event) {
        event.addListener(new Profiles());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<Profile> read = new ArrayList<>();
        files.forEach((id, json) -> {
            try {
                Profile profile = Profile.read(id.toString(), json.getAsJsonObject());
                for (List<String> names : List.of(profile.damageTypes(), profile.attackers(), profile.weapons())) {
                    names.forEach(name -> ResourceLocation.parse(name.startsWith("#") ? name.substring(1) : name));
                }
                read.add(profile);
            } catch (RuntimeException e) {
                HealthMod.LOGGER.error("Skipped damage profile {}: {}", id, e.getMessage());
            }
        });
        // The id breaks ties, so the order never depends on the pack.
        read.sort(Comparator.comparingInt(Profile::priority).reversed().thenComparing(Profile::id));
        all = List.copyOf(read);
    }

    /** Tags are ready only now, after all listeners of the reload. */
    @SubscribeEvent
    static void onTags(TagsUpdatedEvent event) {
        if (event.getUpdateCause() != TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
            return;
        }
        event.getRegistryAccess().registry(Registries.DAMAGE_TYPE).ifPresent(damage -> {
            table = new ProfileTable<>(all, damage.stream().toList(), name -> named(damage, name),
                    name -> named(BuiltInRegistries.ENTITY_TYPE, name),
                    name -> named(BuiltInRegistries.ITEM, name));
            HealthMod.LOGGER.info("Loaded {} damage profiles for {} damage types", all.size(), damage.size());
        });
    }

    /** What a name or #tag means now. Empty for things that are not installed. */
    private static <T> Collection<T> named(Registry<T> registry, String name) {
        if (name.startsWith("#")) {
            return registry.getTag(TagKey.create(registry.key(), ResourceLocation.parse(name.substring(1))))
                    .map(tag -> tag.stream().map(Holder::value).toList()).orElse(List.of());
        }
        return registry.getOptional(ResourceLocation.parse(name)).map(List::of).orElse(List.of());
    }

    /** The profile of this damage. One that ignores everything when none fits, never null. */
    static Profile find(DamageSource source) {
        ProfileTable<DamageType, EntityType<?>, Item> now = table;
        if (now == null) {
            return NONE;
        }
        Entity attacker = source.getDirectEntity();
        ItemStack weapon = source.getWeaponItem();
        Profile found = now.find(source.type(), attacker == null ? null : attacker.getType(), 
                weapon == null || weapon.isEmpty() ? null : weapon.getItem());
        return found == null ? NONE : found;
    }
}
