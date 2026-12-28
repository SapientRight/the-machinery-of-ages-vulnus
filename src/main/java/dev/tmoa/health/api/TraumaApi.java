package dev.tmoa.health.api;

import dev.tmoa.health.body.ApiAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

import java.util.List;
import java.util.Optional;

/**
 * The public side of the mod. It stays the same in later versions, unlike every other class.
 * Ask {@code ModList.get().isLoaded("tmoa_health")} before touching this class, and call it on the server thread only.
 * <p>
 * Body parts: head, neck, chest, abdomen, groin, left_arm, right_arm, left_hand, right_hand, left_leg, right_leg,
 * left_foot, right_foot.<br>
 * Illnesses and their worst stage: hypothermia 3, heat 2, cold 2 (then it is pneumonia), food_poisoning 2, concussion 1.<br>
 * Wounds: scratch, bruise, laceration, bite, deep_wound, gunshot, burn, sprain, fracture, embedded_object, frostbite.
 */
public final class TraumaApi {
    public static final int VERSION = 4;

    private TraumaApi() {
    }

    /**
     * The last hit that a player took.
     *
     * @param part     the part it landed on
     * @param wound    the wound it made, or null
     * @param gameTime when it was settled, at the end of the tick of the hit
     */
    public record Hit(String part, String wound, long gameTime) {
    }

    /**
     * @param healed    0 to 1
     * @param infection 0 to 1; 0.25 red, 0.5 swollen, 0.75 fever, 1 blood poisoning
     */
    public record WoundInfo(int id, String part, String type, double healed, double infection, boolean dressed, boolean bleeding) {
    }

    /** Empty before the first hit of this life or since the login. To react to wounds, listen to {@link WoundMadeEvent} instead. */
    public static Optional<Hit> lastHit(ServerPlayer player) {
        return ApiAccess.lastHit(player);
    }

    /** All wounds that are not healed, oldest first. A dressing that is still worn on healed skin is no wound and not in here. */
    public static List<WoundInfo> wounds(ServerPlayer player) {
        return ApiAccess.wounds(player);
    }

    /**
     * Adds a wound without damage and without the rules of fairness. Posts {@link WoundMadeEvent}.
     *
     * @return false when the part is full or the player cannot be hurt
     * @throws IllegalArgumentException for an unknown part or wound
     */
    public static boolean addWound(ServerPlayer player, String part, String wound) {
        return ApiAccess.addWound(player, part, wound);
    }

    /**
     * Sets the body heat from -1 (freezing to death) over 0 (comfortable) to 1 (dying of heat). Call it at least every ten
     * seconds; after that the mod uses its own light rule again.
     */
    public static void setBodyHeat(ServerPlayer player, double heat) {
        ApiAccess.setBodyHeat(player, heat);
    }

    /** The body heat now, from -1 over 0 to 1, whoever set it. See also {@link BodyHeatTreatedEvent}. */
    public static double getBodyHeat(ServerPlayer player) {
        return ApiAccess.bodyHeat(player);
    }

    /**
     * Sets how wet the clothes are, 0 to 1. Optional, for a mod that also sets the body heat. Holds for ten seconds like
     * {@link #setBodyHeat}. Wet clothes speed up hypothermia, and being wet and cold for long gives a cold. Since version 2.
     */
    public static void setWetness(ServerPlayer player, double wetness) {
        ApiAccess.setWetness(player, wetness);
    }

    /**
     * Another mod just let this player cough, for example from a virus. Then the cough of a cold waits for a minute, so that
     * nobody coughs twice. Since version 3.
     */
    public static void coughed(ServerPlayer player) {
        ApiAccess.coughed(player);
    }

    /**
     * True while this mod slows, weakens and hurts a body that is too cold. A mod with its own temperature then only sets
     * the body heat and leaves harm, sounds and slowness to this mod. Works on both sides, once a world is loaded. Since
     * version 2.
     */
    public static boolean handlesCold() {
        return ApiAccess.handlesCold();
    }

    /** The same for a body that is too hot. Since version 2. */
    public static boolean handlesHeat() {
        return ApiAccess.handlesHeat();
    }

    /**
     * @param stage from 1 for the first signs up to worst
     */
    public record IllnessInfo(String id, int stage, int worst) {
    }

    /** All illnesses the player has now. Empty for a healthy player. Since version 2. */
    public static List<IllnessInfo> illnesses(ServerPlayer player) {
        return ApiAccess.illnesses(player);
    }

    /** The stage of one illness, or 0. Since version 2. */
    public static int illnessStage(ServerPlayer player, String id) {
        return ApiAccess.illnessStage(player, id);
    }

    /** Hears of wounds that did not happen. */
    @FunctionalInterface
    public interface ArmourListener {
        /**
         * @param part   the part that was hit
         * @param source the damage that would have left a wound there
         */
        void woundStopped(ServerPlayer player, String part, DamageSource source);
    }

    /**
     * Calls the listener on the server thread, at the end of the tick of the hit, when the armour over the hit part stopped
     * a wound. The health is lost all the same. Register once, while the game starts.
     */
    public static void onWoundStopped(ArmourListener listener) {
        ApiAccess.listen(listener);
    }

    /** Share of the blood that is missing, 0 to 1. */
    public static double bloodLoss(ServerPlayer player) {
        return ApiAccess.bloodLoss(player);
    }

    /** 0 to 1, with painkillers already counted. */
    public static double pain(ServerPlayer player) {
        return ApiAccess.pain(player);
    }

    /** Removes every wound, every illness and all blood loss. Does not change the health. */
    public static void healAll(ServerPlayer player) {
        ApiAccess.healAll(player);
    }
}
