package com.killclaude.physics.torpedo;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** The tubes of one place, and who climbs into them. {@link #tick} it while players are near. Server thread only. */
public final class Tubes {
    /** Between two shots of the same tube. */
    private static final int AGAIN = TorpedoEntity.LOAD + 24;

    private final List<Tube> tubes;
    private final String owner;
    private final Consumer<TorpedoEntity> made;
    private final Map<String, Long> busy = new HashMap<>();
    /** Who got out again, or came down in one: they have to step out of it first. */
    private final Set<UUID> notYet = new HashSet<>();

    /**
     * @param tubes in the world
     * @param owner of the bodies its spent torpedoes are ({@link com.killclaude.physics.PhysicsRegistry})
     * @param made  gets each torpedo, to tag it
     */
    public Tubes(List<Tube> tubes, String owner, Consumer<TorpedoEntity> made) {
        this.tubes = List.copyOf(tubes);
        this.owner = owner;
        this.made = made;
    }

    public void tick(ServerLevel level, List<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            if (player.isPassenger()) {
                if (player.getVehicle() instanceof TorpedoEntity) notYet.add(player.getUUID());
                continue;
            }
            Tube in = null;
            for (Tube tube : tubes) if (tube.cradle().intersects(player.getBoundingBox())) in = tube;
            if (in == null) notYet.remove(player.getUUID());
            else if (!player.isSpectator() && player.isAlive() && !player.getAbilities().flying && !notYet.contains(player.getUUID()) && busy.getOrDefault(in.id(), 0L) <= level.getGameTime()) {
                TorpedoEntity torpedo = TorpedoEntity.load(player, in, owner);
                if (torpedo == null) continue;
                made.accept(torpedo);
                busy.put(in.id(), level.getGameTime() + AGAIN);
            }
        }
    }
}
