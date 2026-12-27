package com.killclaude.world;

import com.killclaude.KcIds;
import com.killclaude.ai.model.Paid;
import com.killclaude.playground.PlaygroundBuilder;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

/**
 * The dev playground: a flat dimension holding an open copy of the test arena, ranges, yards and
 * button boards ({@code com.killclaude.playground}), so playtests need no typed commands. See docs/dev/PLAYGROUND.md.
 */
public final class Playground {
    private Playground() {}

    /**
     * Set by {@code gradlew runPlayground}: the client opens the playground's save by itself. On a dedicated server
     * ({@code -Dkillclaude.dev.playground=true}) it makes the server a playground. To ask whether a running world is the
     * playground's, use {@link #owns}.
     */
    public static final boolean DEV_MODE = Boolean.getBoolean("killclaude.dev.playground");

    /** The playground's own save folder. The main menu's Playground button and {@code runPlayground} make and open it. */
    public static final String WORLD_ID = "kc_playground";

    /** Ground block Y; the same as the arena floor so arena coordinates work unchanged. */
    public static final int GROUND_Y = ArenaLayout.FLOOR_Y;
    public static final double STAND_Y = GROUND_Y + 1;

    /** In the middle of the plaza, north of the arena, facing it. */
    public static final Vec3 SPAWN = new Vec3(0.0, STAND_Y, -46.0);
    public static final float SPAWN_YAW = 0.0f;

    /** Is this the playground's save, and not the game's? Everyone who logs in to it lands in the playground. */
    public static boolean owns(MinecraftServer server) {
        if (server.isDedicatedServer()) return DEV_MODE;
        return server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString().equals(WORLD_ID);
    }

    public static boolean isPlayground(Level level) {
        return level != null && level.dimension() == KcIds.PLAYGROUND;
    }

    /**
     * Sends a player to the hub spawn, building the playground first if needed. Coming from another
     * dimension they arrive in adventure mode and respawn here from then on.
     *
     * @return false if this world has no playground dimension or the move was vetoed
     */
    public static boolean enter(ServerPlayer player) {
        ServerLevel playground = player.server.getLevel(KcIds.PLAYGROUND);
        if (playground == null || !player.isAlive()) return false;
        // An arena stash holds the player's real inventory: put it back before going anywhere.
        if (ArenaSession.hasStash(player)) ArenaSession.restore(player);
        PlaygroundBuilder.ensureBuilt(playground);
        Paid.inPlayground();
        boolean arriving = !isPlayground(player.level());
        player.stopRiding();
        teleportToSpawn(player, playground);
        if (!isPlayground(player.level())) return false;
        if (arriving) player.setGameMode(GameType.ADVENTURE);
        player.setRespawnPosition(KcIds.PLAYGROUND, BlockPos.containing(SPAWN), SPAWN_YAW, true, false);
        return true;
    }

    static void teleportToSpawn(ServerPlayer player, ServerLevel playground) {
        player.teleportTo(playground, SPAWN.x, SPAWN.y, SPAWN.z, Set.of(), SPAWN_YAW, 0.0f);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.fallDistance = 0;
        player.clearFire();
    }
}
