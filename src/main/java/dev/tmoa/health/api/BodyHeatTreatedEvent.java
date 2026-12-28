package dev.tmoa.health.api;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Posted on the game bus of the server right after a heat pack or a cooling cloth changed the body heat of a player. A mod
 * that sets the heat itself with {@link TraumaApi#setBodyHeat} adds {@link #getChange} to its own number here. Otherwise
 * its next call undoes the treatment. Not posted when nothing changed.
 */
public final class BodyHeatTreatedEvent extends PlayerEvent {
    private final ServerPlayer player, giver;
    private final String treatment;
    private final double before, after;

    public BodyHeatTreatedEvent(ServerPlayer player, ServerPlayer giver, String treatment, double before, double after) {
        super(player);
        this.player = player;
        this.giver = giver;
        this.treatment = treatment;
        this.before = before;
        this.after = after;
    }

    /** The player whose heat changed. */
    public ServerPlayer getServerPlayer() {
        return player;
    }

    /** Who gave the treatment. Often the same player. */
    public ServerPlayer getGiver() {
        return giver;
    }

    /** heat_pack or cooling_cloth. */
    public String getTreatment() {
        return treatment;
    }

    public double getHeatBefore() {
        return before;
    }

    public double getHeatAfter() {
        return after;
    }

    /** Positive for warmer. It never carries the heat past 0. */
    public double getChange() {
        return after - before;
    }
}
