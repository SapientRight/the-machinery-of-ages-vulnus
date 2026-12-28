package dev.tmoa.health.client;

import dev.tmoa.health.HealthConfig;
import dev.tmoa.health.illness.VisibleSigns;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

/** The {@link VisibleSigns} of all players in sight, as the server told them, and the sweat that they show. */
final class SignsInSight {
    /** By entity id. Nobody without signs is in here, so an empty map means that nothing has to be drawn. */
    private static final Int2IntOpenHashMap SIGNS = new Int2IntOpenHashMap();
    private static final int LASTING = VisibleSigns.TREMBLE | VisibleSigns.SWEAT;
    /** Ticks between two drops, and the square of the distance from which they are seen. */
    private static final int SWEAT_PERIOD = 30, SWEAT_RANGE = 400;
    private static int sweatIn;

    private SignsInSight() {
    }

    /** News of the server. A cough and a sneeze are heard now and not remembered. */
    static void sign(int entity, int signs) {
        int lasting = signs & LASTING;
        if (lasting == 0) {
            SIGNS.remove(entity);
        } else {
            SIGNS.put(entity, lasting);
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (lasting != signs && minecraft.level != null) {
            Entity who = minecraft.level.getEntity(entity);
            if (who != null) {
                IllnessSounds.cough(who, (signs & VisibleSigns.COUGH) != 0);
            }
        }
    }

    static int of(int entity) {
        return SIGNS.get(entity);
    }

    /** How strongly a player trembles, 0 to 1. */
    static double trembling(int entity) {
        return (of(entity) & VisibleSigns.TREMBLE) / (double) VisibleSigns.TREMBLE;
    }

    static boolean none() {
        return SIGNS.isEmpty();
    }

    static void forget(int entity) {
        SIGNS.remove(entity);
    }

    /** Another dimension or a new life: the server tells anew who is in sight. */
    static void forgetAll() {
        SIGNS.clear();
    }

    /** One drop at a time. The own ones are only seen from outside. */
    static void tickSweat(Minecraft minecraft, LocalPlayer self) {
        if (SIGNS.isEmpty() || !HealthConfig.SWEAT.get() || --sweatIn > 0) {
            return;
        }
        sweatIn = SWEAT_PERIOD;
        boolean outside = !minecraft.options.getCameraType().isFirstPerson();
        for (Int2IntMap.Entry entry : SIGNS.int2IntEntrySet()) {
            Entity who = (entry.getIntValue() & VisibleSigns.SWEAT) == 0 ? null : minecraft.level.getEntity(entry.getIntKey());
            if (who != null && who.distanceToSqr(self) < SWEAT_RANGE && !who.isInvisible() && (who != self || outside)) {
                drop(minecraft, who);
            }
        }
    }

    private static void drop(Minecraft minecraft, Entity who) {
        RandomSource random = minecraft.level.random;
        double x = who.getX() + (random.nextDouble() - 0.5) * 0.6, z = who.getZ() + (random.nextDouble() - 0.5) * 0.6;
        minecraft.level.addParticle(ParticleTypes.FALLING_WATER, x, who.getEyeY() - 0.05, z, 0, 0, 0);
    }
}
