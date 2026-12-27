package com.killclaude.items.tool;

import com.killclaude.net.HookLoosePayload;
import com.killclaude.net.KcNetwork;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.SableBridge;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Which physics bodies come when hooked: small loose ones. Everything else that moves is caught only by
 * an anchor on it. The client can't tell a loose body from a driven one, so whoever holds a Hookshot is
 * told which ones near them are loose, or their mark would lie.
 */
public final class HookLoose {
    private HookLoose() {}

    private static final int EVERY = 5;
    private static final double NEAR = HookMotion.RANGE + 16;
    private static final Map<UUID, Set<UUID>> SENT = new HashMap<>();
    /** On the client: what the server last said. */
    private static volatile Set<UUID> told = Set.of();

    public static boolean comes(Level level, @Nullable UUID body) {
        if (body == null) return false;
        return level instanceof ServerLevel server ? comes(server, SableBridge.info(server, body)) : told.contains(body);
    }

    private static boolean comes(ServerLevel level, @Nullable SableBridge.Body body) {
        return body != null && !body.pinned() && body.mass() <= HookMotion.LIGHT_MASS && !KinematicMover.isPlatform(level, body.id());
    }

    static void tick(ServerPlayer player) {
        if (player.tickCount % EVERY != 0 || !(player.getMainHandItem().getItem() instanceof HookshotItem)) return;
        ServerLevel level = player.serverLevel();
        Set<UUID> now = new HashSet<>();
        for (SableBridge.Body body : SableBridge.bodies(level)) {
            if (body.position().distanceTo(player.position()) <= NEAR && comes(level, body)) now.add(body.id());
        }
        if (!now.equals(SENT.getOrDefault(player.getUUID(), Set.of()))) {
            SENT.put(player.getUUID(), now);
            KcNetwork.sendToPlayer(player, new HookLoosePayload(now));
        }
    }

    static void forget(ServerPlayer player) {
        SENT.remove(player.getUUID());
    }

    static void clear() {
        SENT.clear();
    }

    /** Client. */
    public static void told(Set<UUID> bodies) {
        told = Set.copyOf(bodies);
    }
}
