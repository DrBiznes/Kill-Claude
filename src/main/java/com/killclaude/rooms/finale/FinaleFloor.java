package com.killclaude.rooms.finale;

import com.killclaude.enemy.boss.ExamYard;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The floor of a layer's last fight, whatever the layer. A final boss knows nothing else of the map: what it needs it puts on
 * the floor and takes away again. Points are world coordinates, blocks count from the middle of the floor.
 */
public final class FinaleFloor {
    private static final int[][] CORNERS = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};
    private static final int PIER = 12, PIER_HEIGHT = 5;

    private final LiveSite live;
    private final Site.ExamFloor floor;
    /** The block the middle of the floor is the bottom of. */
    private final BlockPos middle;
    /** What was where, before the fight put something of its own there. */
    private final Map<BlockPos, BlockState> before = new HashMap<>();

    FinaleFloor(LiveSite live) {
        this.live = live;
        this.floor = Objects.requireNonNull(live.site.examFloor, () -> live.site.id + " has no floor for its last fight");
        this.middle = BlockPos.containing(floor.centre());
    }

    public LiveSite live() {
        return live;
    }

    /** Middle of the floor, at foot height. */
    public Vec3 centre() {
        return live.site.world(floor.centre());
    }

    /** How far from the middle a boss's own middle may go. */
    public double radius() {
        return floor.radius();
    }

    /** Middles of the four piers, at foot height: three across and five high. Only for a boss that has {@link #raisePiers} called. */
    public List<Vec3> piers() {
        double out = floor.piers() == 0 ? PIER : floor.piers();
        List<Vec3> spots = new ArrayList<>();
        for (int[] corner : CORNERS) spots.add(centre().add(corner[0] * out, 0, corner[1] * out));
        return spots;
    }

    /** For a boss that needs piers: brings up four where the level has none. Whoever stands there is lifted onto one. */
    public void raisePiers() {
        if (floor.piers() != 0) return;
        for (int[] corner : CORNERS) {
            BlockPos foot = middle.offset(corner[0] * PIER, 0, corner[1] * PIER);
            for (int y = 0; y < PIER_HEIGHT; y++) {
                Block block = y == 0 || y == PIER_HEIGHT - 1 ? Blocks.CUT_SANDSTONE : y == PIER_HEIGHT - 2 ? Blocks.TERRACOTTA : Blocks.SMOOTH_SANDSTONE;
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) live.set(foot.offset(x, y, z), block.defaultBlockState());
            }
            BlockPos world = live.site.world(foot);
            AABB inside = new AABB(world).inflate(1, 0, 1).expandTowards(0, PIER_HEIGHT - 1, 0);
            for (ServerPlayer player : live.playersHere()) {
                if (player.getBoundingBox().intersects(inside)) live.run.teleport(player, new Vec3(player.getX(), world.getY() + PIER_HEIGHT, player.getZ()), player.getYRot());
            }
        }
    }

    /** The block at a point, counted from the middle. */
    public BlockPos at(Vec3 world) {
        return BlockPos.containing(world).subtract(live.site.origin).subtract(middle);
    }

    /**
     * @param y 0 is where feet are, -1 the floor itself. Null puts back what was there before this fight first changed it. That is
     *          not what the level was built with: every layer clears its floor for the last fight
     */
    public void set(int x, int y, int z, @Nullable BlockState state) {
        BlockPos at = middle.offset(x, y, z);
        if (state == null) {
            BlockState was = before.remove(at);
            if (was != null) live.set(at, was);
            return;
        }
        before.putIfAbsent(at, live.level.getBlockState(live.site.world(at)));
        live.set(at, state);
    }

    /** The block that is there now, counted as for {@link #set}. */
    public BlockState get(int x, int y, int z) {
        return live.level.getBlockState(live.site.world(middle.offset(x, y, z)));
    }

    /** This floor as a boss sees it. @param id whose line {@code killclaude.boss.<id>.free} is said at the end */
    public ExamYard yard(String id) {
        return new ExamYard() {
            @Override
            public Vec3 middle() {
                return centre();
            }

            @Override
            public double radius() {
                return FinaleFloor.this.radius();
            }

            @Override
            public @Nullable Vec3 keeperGoes() {
                return FinaleFloor.this.keeperGoes();
            }

            @Override
            public BlockState get(int x, int y, int z) {
                return FinaleFloor.this.get(x, y, z);
            }

            @Override
            public void set(int x, int y, int z, BlockState state) {
                FinaleFloor.this.set(x, y, z, state);
            }

            @Override
            public void done() {
                say(Component.translatable("killclaude.boss." + id + ".free"));
            }
        };
    }

    /** Where the Keeper goes once they are out, or null to stay. */
    public @Nullable Vec3 keeperGoes() {
        return floor.keeperGoes() == null ? null : live.site.world(floor.keeperGoes());
    }

    /** To everybody. */
    public void say(Component line) {
        live.run.say(line);
    }
}
