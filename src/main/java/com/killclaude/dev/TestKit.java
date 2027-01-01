package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What game tests share: a floor of their own in the arena dimension, a player without a client, and a Token that stands still. */
public final class TestKit {
    private TestKit() {}

    /**
     * A 15x24 stone floor in the arena dimension (a combat zone: pipeline damage only lands there; on the
     * test server it is the Nether stand-in), clear air above it, chunks kept loaded. It must sit inside
     * the arena's bounds ({@code ArenaLayout.inBounds}) or the player is put back on the arena spawn.
     */
    public static BlockPos floor(GameTestHelper helper, BlockPos base) {
        ServerLevel level = arena(helper);
        int cx = base.getX() >> 4, cz = base.getZ() >> 4;
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = cz - 4; z <= cz + 4; z++) level.getChunk(x, z);
        }
        // Wide enough that a shot that flies on past the player stays in ticking chunks.
        for (int x = cx - 2; x <= cx + 2; x++) {
            for (int z = cz - 2; z <= cz + 2; z++) level.setChunkForced(x, z, true);
        }
        // In a new world the chunks are still being made, and until they are, nothing in them can be found or moves.
        long giveUp = System.nanoTime() + 30_000_000_000L;
        for (int x = (base.getX() - 7) >> 4; x <= (base.getX() + 7) >> 4; x++) {
            for (int z = (base.getZ() - 6) >> 4; z <= (base.getZ() + 18) >> 4; z++) {
                BlockPos in = new BlockPos((x << 4) + 8, base.getY(), (z << 4) + 8);
                while (!level.isPositionEntityTicking(in) && System.nanoTime() < giveUp) {
                    if (!level.getChunkSource().pollTask()) Thread.onSpinWait();
                }
            }
        }
        for (int x = -7; x <= 7; x++) {
            for (int z = -6; z <= 18; z++) {
                level.setBlock(base.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 3);
                for (int y = 1; y <= 6; y++) level.setBlock(base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
            }
        }
        return base;
    }

    public static ServerLevel arena(GameTestHelper helper) {
        ServerLevel arena = helper.getLevel().getServer().getLevel(KcIds.ARENA);
        if (arena == null) throw new IllegalStateException("no arena dimension " + KcIds.ARENA.location());
        return arena;
    }

    public static LivingEntity token(ServerLevel level, Vec3 at) {
        Entity e = BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level);
        if (!(e instanceof LivingEntity living)) throw new IllegalStateException("no Token");
        e.moveTo(at.x, at.y, at.z, 180f, 0f);
        if (e instanceof Mob mob) mob.setNoAi(true);
        level.addFreshEntity(e);
        return living;
    }

    public static void check(GameTestHelper helper, boolean ok, String message) {
        if (ok) return;
        KillClaude.LOGGER.error("[test] FAIL {}", message);
        helper.fail(message);
    }

    /** Starts building every level, side by side in the background. Whoever then asks for them one by one waits for the slowest, not for the sum. */
    public static void startLevels() {
        Levels.ids().forEach(Levels::get);
    }

    /**
     * Looks at every level, several at once, each on one thread because a {@link com.killclaude.rooms.sculpt.Volume} can't be read by two.
     *
     * @return what {@code look} found, with the level's id before it
     */
    public static List<String> inEveryLevel(Function<Site, List<String>> look) {
        startLevels();
        return Levels.ids().parallelStream().flatMap(id -> look.apply(Levels.get(id).join()).stream().map(found -> id + ": " + found)).toList();
    }

    /**
     * For a test with a long timeout, instead of {@code helper.onEachTick}. That one books every tick until the timeout at once, and
     * the framework goes through all of them on every tick: with two million, that took fifty times as long as the test itself.
     */
    public static void eachTick(GameTestHelper helper, Runnable task) {
        helper.startSequence().thenWaitUntil(() -> {
            helper.runAfterDelay(1, task);
            // How a sequence is told to come back next tick.
            helper.fail("not done in time");
        });
    }

    public static void leave(ServerPlayer player) {
        player.getServer().getPlayerList().remove(player);
    }

    public static ServerPlayer fakePlayer(ServerLevel level) {
        return fakePlayer(level, UUID.randomUUID());
    }

    public static ServerPlayer fakePlayer(ServerLevel level, UUID id) {
        GameProfile profile = new GameProfile(id, "kc-test");
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }
}
