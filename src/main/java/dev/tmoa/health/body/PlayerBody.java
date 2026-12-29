package dev.tmoa.health.body;

import dev.tmoa.health.api.TraumaApi;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Cough;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Profile;
import dev.tmoa.health.treatment.Treatments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

/**
 * The body of one player with what the server must remember around it. Attached to the player as
 * {@link dev.tmoa.health.HealthMod#BODY}. Only the body is saved, see {@link BodyStorage}; everything else is rebuilt while
 * playing.
 */
public final class PlayerBody {
    public final Body body = new Body();

    /**
     * Whether there is anything to do each second. True for a new object, so a loaded body is always looked at once. All
     * that a healthy player costs per tick is the look at this flag.
     */
    public boolean awake = true;
    /** Health lost to bleeding that is not yet taken, because small steps would send a packet every second. */
    public double owed;
    /** Where the player was a second ago, to know who keeps still. */
    double lastX, lastZ;

    // Told to clients
    /** Last body the client was told, or null when it must be told again. */
    public int[] sent;
    /** What the others were told to see, see {@link dev.tmoa.health.illness.VisibleSigns}. */
    public int signs;

    // Heat and wetness from another mod
    /** Game time until which another mod decides the body heat. */
    public long heatGivenUntil;
    /** The same for wet clothes. */
    public long wetGivenUntil;

    // The hit of this tick
    public Aimed aimed;
    /** Final downward movement, valid only while the server checks a landing. */
    public double landingStep;
    public Pending pending;
    public TraumaApi.Hit lastHit;

    // Treatment
    /** What this player is doing to a body, or null. */
    public Treatments.Action action;
    /** Who is treating this player, or null. */
    public ServerPlayer helper;

    public final Cough cough = new Cough();

    /** What the incoming damage will hit. Set before the armour counts, used after the damage is settled. */
    public record Aimed(DamageSource source, Profile profile, Part part, double armour, double fallBlocks) {
    }

    /** All damage of one tick. The two halves of a bullet and the pellets of a shotgun are one hit. */
    public static final class Pending {
        public Aimed aimed;
        public double amount, most;

        /** The strongest part of the damage decides where and how the hit lands. */
        public void add(Aimed next, double damage) {
            amount += damage;
            if (aimed == null || damage > most) {
                aimed = next;
                most = damage;
            }
        }
    }
}
