package com.killclaude.rooms.content.cache;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.phys.Vec3;

/**
 * The giant chest's lock (monument), ship's bell, and finale arena for The Collector
 * (docs/layers/cache/README.md §2, §4; docs/BOSSES.md §42).
 *
 * <p>Arena promise: centre (0, 0), radius 26 clear, floor 48 (feet 49), dark oak planks,
 * no piers, open above. The three wool sockets sit before the south lock plate.
 */
final class CacheChest {
    private CacheChest() {}

    static final int FEET = Cache.MOUND + 1; // 49
    static final double ARENA_RADIUS = 26.0;
    private static final int LOCK_Z = 34;
    private static final int BELL_X = 8, BELL_Z = 36;

    static void build(Site site, Sculpt s) {
        // Ensure a walkable south entrance archway into the chest arena (Step 5 animates the lid & ramp).
        for (int x = -4; x <= 4; x++) {
            for (int z = 28; z <= 33; z++) {
                s.set(x, Cache.MOUND, z, Blocks.DARK_OAK_PLANKS);
                for (int y = FEET; y <= FEET + 7; y++) {
                    s.set(x, y, z, Sculpt.AIR);
                }
            }
        }

        // Three wool sockets (the monument) right in front of the south lock plate.
        for (int kx : new int[] {-5, 0, 5}) {
            s.set(kx, FEET, LOCK_Z, Blocks.WAXED_CUT_COPPER);
            BlockPos sock = new BlockPos(kx, FEET + 1, LOCK_Z);
            s.set(sock.getX(), sock.getY(), sock.getZ(), RoomBlocks.WOOL_SOCKET.get());
            site.monument.add(sock);
        }
        s.sign(-8, FEET, LOCK_Z + 1, Direction.SOUTH, "killclaude.sign.monument", 4);

        // Ship's bell beside the lock to start the finale.
        s.box(BELL_X - 1, FEET, BELL_Z, BELL_X - 1, FEET + 3, BELL_Z, Blocks.DARK_OAK_LOG);
        s.box(BELL_X + 1, FEET, BELL_Z, BELL_X + 1, FEET + 3, BELL_Z, Blocks.DARK_OAK_LOG);
        BlockState beam = Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int x = BELL_X - 1; x <= BELL_X + 1; x++) s.set(x, FEET + 3, BELL_Z, beam);
        s.set(BELL_X, FEET + 2, BELL_Z, Blocks.BELL.defaultBlockState()
                .setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING)
                .setValue(BellBlock.FACING, Direction.SOUTH));
        BlockPos bellPos = new BlockPos(BELL_X, FEET + 2, BELL_Z);
        site.interacts.add(new Site.Interact("finale_bell", bellPos, (live, player) -> live.run.ringBell(player)));
        site.examBell = bellPos;
        s.set(BELL_X + 2, FEET, BELL_Z, Blocks.DARK_OAK_FENCE);
        s.set(BELL_X + 2, FEET + 1, BELL_Z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        s.sign(BELL_X + 2, FEET, BELL_Z + 1, Direction.SOUTH, "killclaude.sign.cache_bell", 4);

        // Finale floor, trigger, spawns, and gate closure during the Collector fight.
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8.0 + i * Math.PI / 4.0;
            site.examSpawns.add(ground((int) Math.floor(Math.cos(a) * 21), FEET, (int) Math.floor(Math.sin(a) * 21)));
        }
        for (int i = 0; i < 4; i++) {
            site.examSpawns.add(air(i % 2 == 0 ? 14 : -14, FEET + 9, i < 2 ? 14 : -14));
        }
        int r = (int) ARENA_RADIUS;
        site.examTrigger = box(-r, FEET, -r, r - 1, FEET + 8, r - 1);
        site.examFloor = new Site.ExamFloor(new Vec3(0, FEET, 0), ARENA_RADIUS, 0, new Vec3(0.5, FEET, 38.5));

        site.stage("chest_shut", o -> {
            for (int x = -4; x <= 4; x++) {
                for (int y = FEET; y <= FEET + 7; y++) {
                    o.set(x, y, 31, Blocks.DARK_OAK_PLANKS);
                }
            }
        });
        site.examDelay = 20;
        site.onExamStart = CacheChest::startFight;
        site.onExamWon = live -> live.unstage("chest_shut");
    }

    private static void startFight(LiveSite live) {
        live.clearMonument();
        // Pull everyone inside the chest arena and close the front behind them.
        hold(live);
        live.stage("chest_shut");
        live.after(live.site.examDelay + 20, () -> keepIn(live));
    }

    private static void hold(LiveSite live) {
        for (ServerPlayer player : live.playersHere()) {
            Vec3 at = player.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
            double r = Math.hypot(at.x, at.z);
            if (player.isSpectator() || r < ARENA_RADIUS - 1 && at.y >= FEET - 1) continue;
            live.run.teleport(player, live.site.world(new Vec3(0.5, FEET, 20.5)), 180);
        }
    }

    private static void keepIn(LiveSite live) {
        if (!live.fighting()) return;
        hold(live);
        live.after(20, () -> keepIn(live));
    }
}
