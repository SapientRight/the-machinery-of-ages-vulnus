package dev.tmoa.health.body;

import dev.tmoa.health.HealthMod;
import dev.tmoa.health.HealthNetwork;
import dev.tmoa.health.api.TraumaApi;
import dev.tmoa.health.damage.DamageEvents;
import dev.tmoa.health.rules.Illnesses;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;
import dev.tmoa.health.rules.WoundType;
import dev.tmoa.health.rules.Wounding;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** The inside of {@link TraumaApi}: turns names into parts and wounds. Other mods use only that class. */
public final class ApiAccess {
    /** Replaced as a whole, because it is read on every hit and hardly ever changed. */
    private static volatile TraumaApi.ArmourListener[] armour = {};
    /** Ticks for which a value from another mod holds. */
    private static final int GIVEN_TICKS = 200;

    private ApiAccess() {
    }

    private static PlayerBody state(ServerPlayer player) {
        return player.getData(HealthMod.BODY);
    }

    public static Optional<TraumaApi.Hit> lastHit(ServerPlayer player) {
        return Optional.ofNullable(state(player).lastHit);
    }

    public static List<TraumaApi.WoundInfo> wounds(ServerPlayer player) {
        PlayerBody state = state(player);
        return state.body.wounds.stream().map(w -> new TraumaApi.WoundInfo(w.id, w.part.id, w.type.id, w.heal, w.infection, w.dressed(),
                state.body.bleeding(w, Tuning.active) > 0)).toList();
    }

    public static boolean addWound(ServerPlayer player, String part, String wound) {
        Part where = Part.byId(part);
        WoundType type = WoundType.byId(wound);
        if (where == null || type == null) {
            throw new IllegalArgumentException("Unknown body part or wound: " + part + ", " + wound);
        }
        if (!DamageEvents.mortal(player) || !player.isAlive()) {
            return false;
        }
        Wound made = Wounding.put(state(player).body, where, type, Tuning.active);
        if (made == null) {
            return false;
        }
        DamageEvents.made(player, made, null);
        HealthNetwork.sync(player, state(player));
        return true;
    }

    public static void setBodyHeat(ServerPlayer player, double heat) {
        PlayerBody state = state(player);
        state.heatGivenUntil = player.level().getGameTime() + GIVEN_TICKS;
        state.body.heat = Double.isNaN(heat) ? 0 : Math.max(-1, Math.min(1, heat));
        // The first signs must not wait for the next look at a resting body.
        state.awake |= Math.abs(state.body.heat) >= Illnesses.FELT;
    }

    public static double bodyHeat(ServerPlayer player) {
        return state(player).body.heat;
    }

    public static void setWetness(ServerPlayer player, double wetness) {
        PlayerBody state = state(player);
        state.wetGivenUntil = player.level().getGameTime() + GIVEN_TICKS;
        state.body.wet = Double.isNaN(wetness) ? 0 : Math.max(0, Math.min(1, wetness));
    }

    public static void coughed(ServerPlayer player) {
        state(player).cough.coughed();
    }

    public static boolean handlesCold() {
        return Tuning.active.hypothermia;
    }

    public static boolean handlesHeat() {
        return Tuning.active.heatIllness;
    }

    public static List<TraumaApi.IllnessInfo> illnesses(ServerPlayer player) {
        Illnesses ill = state(player).body.ill;
        return Arrays.stream(Illnesses.Kind.ALL).filter(kind -> ill.stage(kind) > 0)
                .map(kind -> new TraumaApi.IllnessInfo(kind.id, ill.stage(kind), kind.worst)).toList();
    }

    public static int illnessStage(ServerPlayer player, String id) {
        Illnesses.Kind kind = Illnesses.Kind.byId(id);
        if (kind == null) {
            throw new IllegalArgumentException("Unknown illness: " + id);
        }
        return state(player).body.ill.stage(kind);
    }

    public static synchronized void listen(TraumaApi.ArmourListener listener) {
        TraumaApi.ArmourListener[] more = Arrays.copyOf(armour, armour.length + 1);
        more[armour.length] = Objects.requireNonNull(listener);
        armour = more;
    }

    /** Called by {@link DamageEvents} when only the armour prevented a wound. */
    public static void woundStopped(ServerPlayer player, String part, DamageSource source) {
        for (TraumaApi.ArmourListener listener : armour) {
            listener.woundStopped(player, part, source);
        }
    }

    public static double bloodLoss(ServerPlayer player) {
        return state(player).body.bloodLoss;
    }

    public static double pain(ServerPlayer player) {
        return state(player).body.pain(Tuning.active);
    }

    public static void healAll(ServerPlayer player) {
        PlayerBody state = state(player);
        double heat = state.body.heat;
        state.body.clear();
        state.body.heat = heat;
        state.owed = 0;
        state.awake = true;
        HealthNetwork.sync(player, state);
    }
}
