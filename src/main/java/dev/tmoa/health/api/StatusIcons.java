package dev.tmoa.health.api;

import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * Lets another mod put an icon in line with the signs of this one, so that the two never cover each other. Client side only.
 * Like {@link TraumaApi} it stays the same in later versions. Since version 4 of the API.
 */
public final class StatusIcons {
    private static final List<Supplier<ResourceLocation>> OTHERS = new CopyOnWriteArrayList<>();

    private StatusIcons() {
    }

    /**
     * Register once, while the game starts. The supplier is asked in every frame, so it should only look something up.
     *
     * @param sprite a sprite of 18 by 18 pixels from textures/gui/sprites, or null while there is nothing to show
     */
    public static void register(Supplier<ResourceLocation> sprite) {
        OTHERS.add(Objects.requireNonNull(sprite));
    }

    /** For this mod. */
    public static List<Supplier<ResourceLocation>> all() {
        return OTHERS;
    }
}
