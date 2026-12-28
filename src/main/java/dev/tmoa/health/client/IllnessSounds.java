package dev.tmoa.health.client;

import dev.tmoa.health.HealthConfig;
import dev.tmoa.health.HealthMod;
import dev.tmoa.health.rules.Illnesses;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

/** The quiet sounds of an ill body, and the dull hearing after a blow to the head. */
final class IllnessSounds {
    // Only clients play them, so they need no place in the registry.
    private static final SoundEvent COUGH = sound("cough"), SNEEZE = sound("sneeze");
    /** Ticks of sprinting after which a hot or ill player is heard to catch breath. */
    private static final int LONG_SPRINT = 60;
    /** How much of all sound is left during a concussion. */
    private static final float DULL = 0.55F;

    /** Ticks until the next breath may be heard, so that it never becomes a nuisance. */
    private static int breathIn, sprinted;
    /** 1 is the volume that the player has set. */
    private static float loudness = 1;

    private IllnessSounds() {
    }

    private static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(HealthMod.id(name));
    }

    /** What the settings leave of the volume, 0 to 1. */
    private static float volume() {
        return HealthConfig.ILLNESS_SOUNDS.get() ? HealthConfig.ILLNESS_VOLUME.get() / 100F : 0;
    }

    /** @param cough or else a sneeze */
    static void cough(Entity who, boolean cough) {
        float volume = volume();
        if (volume > 0) {
            float pitch = 0.94F + 0.12F * who.level().random.nextFloat();
            who.level().playLocalSound(who, cough ? COUGH : SNEEZE, SoundSource.PLAYERS, volume, pitch);
        }
    }

    /** Every tick: a shaky breath now and then in the cold, and a heavy one after a sprint in the heat or with bad lungs. */
    static void tickBreath(LocalPlayer player, Illnesses ill, double trembling) {
        if (ill.none() || player.isCreative() || player.isSpectator()) {
            breathIn = 200;
            sprinted = 0;
            return;
        }
        RandomSource random = player.level().random;
        breathIn = Math.max(0, breathIn - 1);
        if (trembling > 0 && breathIn == 0) {
            breathIn = 700 + random.nextInt(500);
            breath(player, 0.1F + 0.1F * (float) trembling, 1.5F);
        }
        if (player.isSprinting()) {
            sprinted++;
            return;
        }
        if (sprinted >= LONG_SPRINT && breathIn < 600 && (ill.heatStage > 0 || ill.lungs > 0)) {
            breathIn = Math.max(breathIn, 300);
            breath(player, 0.25F, ill.lungs > 0 ? 1.15F : 0.8F);
        }
        sprinted = 0;
    }

    private static void breath(LocalPlayer player, float loud, float pitch) {
        float volume = volume();
        if (volume > 0) {
            player.playNotifySound(SoundEvents.PLAYER_BREATH, SoundSource.PLAYERS, loud * volume, pitch);
        }
    }

    /** Turns the whole sound down a little and back, without touching the option of the player. */
    static void tickHearing(Minecraft minecraft, boolean dull) {
        float wanted = dull ? DULL : 1;
        if (loudness == 1 && wanted == 1) {
            return;
        }
        if (loudness != wanted) {
            loudness = wanted > loudness ? Math.min(wanted, loudness + 0.02F) : Math.max(wanted, loudness - 0.05F);
        } else if (minecraft.level.getGameTime() % 20 != 0) {
            // Once per second again, in case the player moved the slider.
            return;
        }
        setMaster(minecraft);
    }

    /** Leaving the world must not leave the title screen quiet. */
    static void clearHearing() {
        if (loudness != 1) {
            loudness = 1;
            setMaster(Minecraft.getInstance());
        }
    }

    private static void setMaster(Minecraft minecraft) {
        float chosen = minecraft.options.getSoundSourceVolume(SoundSource.MASTER);
        minecraft.getSoundManager().updateSourceVolume(SoundSource.MASTER, chosen * loudness);
    }
}
