package dev.tmoa.health.body;

import dev.tmoa.health.HealthMod;
import dev.tmoa.health.HealthNetwork;
import dev.tmoa.health.damage.DamageEvents;
import dev.tmoa.health.illness.IllnessEvents;
import dev.tmoa.health.illness.VisibleSigns;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Illnesses;
import dev.tmoa.health.rules.Surroundings;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.treatment.Treatments;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Lets time pass for the bodies of all players: one pass per hurt player per second. A healthy player costs one flag, and
 * one look at the body heat every five seconds.
 */
@EventBusSubscriber(modid = HealthMod.ID)
public final class BodyTicker {
    private static final int PERIOD = 20, IDLE_PERIOD = 100;

    private BodyTicker() {
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PlayerBody state = player.getData(HealthMod.BODY);
        if (!state.awake) {
            if (player.tickCount % IDLE_PERIOD == 0 && player.isAlive() && DamageEvents.mortal(player)) {
                idle(player, state);
            }
            return;
        }
        if (!player.isAlive()) {
            state.pending = null;
            Treatments.stop(player, state);
            return;
        }
        if (state.pending != null) {
            DamageEvents.settle(player, state);
            HealthNetwork.sync(player, state);
        }
        if (state.action != null) {
            Treatments.tick(player, state);
        }
        if (player.tickCount % PERIOD == 0) {
            second(player, state);
        }
    }

    /** The rare look at a healthy player, who may be getting cold or hot. */
    private static void idle(ServerPlayer player, PlayerBody state) {
        BodyHeat.update(player, state, Tuning.active, IDLE_PERIOD / PERIOD);
        Body body = state.body;
        state.awake |= exposed(body);
        body.ill.feel(body, Tuning.active);
        VisibleSigns.show(player, state, VisibleSigns.of(body, state.signs));
        HealthNetwork.sync(player, state);
    }

    private static void second(ServerPlayer player, PlayerBody state) {
        if (!DamageEvents.mortal(player)) {
            // In creative time stands still for the body, and nothing holds the player back.
            rest(player, state);
            return;
        }
        Body body = state.body;
        Tuning t = Tuning.active;
        BodyHeat.update(player, state, t, 1);
        if (body.healthy() && !exposed(body)) {
            rest(player, state);
            return;
        }
        double dx = player.getX() - state.lastX, dz = player.getZ() - state.lastZ;
        boolean still = dx * dx + dz * dz < 0.01;
        state.lastX = player.getX();
        state.lastZ = player.getZ();
        double full = player.getMaxHealth();
        body.refill((player.getHealth() - state.owed) / full);
        body.breathe(player.isSprinting() && !player.isPassenger(), t);
        // Asked before the second passes, or the wound that kills could already be gone.
        boolean poisoned = body.worstInfection() >= 1 && body.bleeding(t) <= 0;
        int food = player.getFoodData().getFoodLevel();
        boolean pressing = still && player.isCrouching() && state.action == null && player.getMainHandItem().isEmpty();
        state.owed += full * body.tick(new Surroundings(player.isInWater(), food, pressing, still), t);
        IllnessEvents.second(player, state);
        if (player.level().getDifficulty() == Difficulty.PEACEFUL) {
            // Wounds are still there and heal, but they do not kill.
            state.owed = body.bloodLoss = 0;
        }
        if (!takeOwed(player, state, poisoned, food, t)) {
            return;
        }
        BodyEffects.apply(player, body.effects(t));
        HealthNetwork.sync(player, state);
    }

    /** Nothing to do for this body until something wakes it. */
    private static void rest(ServerPlayer player, PlayerBody state) {
        BodyEffects.apply(player, Body.Effects.NONE);
        VisibleSigns.show(player, state, 0);
        HealthNetwork.sync(player, state);
        state.awake = state.action != null;
    }

    /** Takes the lost health in steps of a quarter heart. Returns false when the player died of it. */
    private static boolean takeOwed(ServerPlayer player, PlayerBody state, boolean poisoned, int food, Tuning t) {
        if (state.owed < 0.5 && !(state.owed > 0 && player.getHealth() <= 1)) {
            return true;
        }
        float left = player.getHealth() - (float) state.owed;
        state.owed = 0;
        if (left > 0.01F) {
            // Not as damage: that would flash, knock back and stop treatments every few seconds.
            player.setHealth(left);
            return true;
        }
        player.hurt(new DamageSource(player.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(cause(state.body, poisoned, food, t))), Float.MAX_VALUE);
        return player.isAlive();
    }

    /** What the death message says. Bleeding goes first, because it is what the player could have stopped. */
    private static ResourceKey<DamageType> cause(Body body, boolean poisoned, int food, Tuning t) {
        Illnesses.Kind ill = body.bleeding(t) > 0 ? null : body.ill.deadly(body, food, t);
        if (ill == null) {
            return poisoned ? HealthMod.BLOOD_POISONING : HealthMod.BLOOD_LOSS;
        }
        return switch (ill) {
            case HYPOTHERMIA -> HealthMod.HYPOTHERMIA;
            case HEAT -> HealthMod.HEAT_STROKE;
            default -> HealthMod.PNEUMONIA;
        };
    }

    /** From the first sign of cold or heat on every second counts. */
    private static boolean exposed(Body body) {
        return Math.abs(body.heat) >= Illnesses.FELT;
    }

    /** Asked by the food of the player before it heals, see FoodDataMixin. */
    public static boolean mayRegenerate(ServerPlayer player) {
        PlayerBody state = player.getData(HealthMod.BODY);
        return !state.awake || state.body.healthy() || !DamageEvents.mortal(player)
                || state.body.mayRegenerate(player.getHealth() / player.getMaxHealth(), Tuning.active);
    }

    /** The sleepers are still in bed when the night is skipped. */
    @SubscribeEvent
    static void onSleep(SleepFinishedTimeEvent event) {
        for (var sleeper : event.getLevel().players()) {
            if (sleeper instanceof ServerPlayer player && player.isSleeping()) {
                player.getData(HealthMod.BODY).body.sleep(player.getFoodData().getFoodLevel(), Tuning.active);
            }
        }
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        tellAgain(event.getEntity());
    }

    @SubscribeEvent
    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        tellAgain(event.getEntity());
    }

    @SubscribeEvent
    static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        tellAgain(event.getEntity());
    }

    @SubscribeEvent
    static void onGameMode(PlayerEvent.PlayerChangeGameModeEvent event) {
        event.getEntity().getData(HealthMod.BODY).awake = true;
    }

    /** The client forgets the body on login, respawn and dimension change. */
    private static void tellAgain(Player player) {
        PlayerBody state = player.getData(HealthMod.BODY);
        state.sent = null;
        state.signs = 0;
        state.awake = true;
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Treatments.stop(player, player.getData(HealthMod.BODY));
        }
    }
}
