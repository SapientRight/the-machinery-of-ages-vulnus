package dev.tmoa.health.api;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Posted on the game bus of the server right after a wound was made or a small one was torn open again. For a hit this is
 * at the end of the tick of the hit. The names are listed in {@link TraumaApi}.
 */
public final class WoundMadeEvent extends PlayerEvent {
    private final ServerPlayer player;
    private final int id;
    private final String part, wound;
    private final DamageSource source;

    public WoundMadeEvent(ServerPlayer player, int id, String part, String wound, DamageSource source) {
        super(player);
        this.player = player;
        this.id = id;
        this.part = part;
        this.wound = wound;
        this.source = source;
    }

    public ServerPlayer getServerPlayer() {
        return player;
    }

    /** The number of the wound in {@link TraumaApi#wounds}. */
    public int getWoundId() {
        return id;
    }

    public String getPart() {
        return part;
    }

    /** For example scratch, laceration or bite. */
    public String getWound() {
        return wound;
    }

    /** Null for wounds that do not come from damage. */
    public DamageSource getSource() {
        return source;
    }

    /** What touched the player: the zombie, or the arrow and not its archer. Null when there is none. */
    public Entity getDirectAttacker() {
        return source == null ? null : source.getDirectEntity();
    }
}
