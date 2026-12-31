package com.killclaude.rooms.style.monument;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.style.Monument.Plan.r;

import com.killclaude.rooms.style.Monument;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Cold Storage's: the harbour's fountain, frozen as it ran. A stone rim on the lake's ice, a bowl on a column, and three
 * jets that froze on their way down from it, one onto each socket. A wool colours its jet from the splash up to the bowl,
 * and the second one lights the top. The floor stays the clear ice it stands on, with what waits under it.
 */
public final class FrozenFountain implements Monument.Design {
    /** Where each socket's plinth is, and how many blocks high. */
    private static final int[][] SOCKETS = {{-5, 3, 1}, {-1, 1, 0}, {3, 3, 1}};
    private static final BlockState ICE = Blocks.PACKED_ICE.defaultBlockState(), STONE = Blocks.STONE_BRICKS.defaultBlockState();

    @Override
    public String id() {
        return "frozen_fountain";
    }

    @Override
    public void build(Monument.Plan p) {
        // The rim, open to the south.
        for (int dx = -9; dx < 9; dx++) for (int dz = -9; dz < 9; dz++) {
            double r = r(dx, dz);
            if (r > 7.2 && r <= 8.4 && !(dz > 0 && dx >= -2 && dx <= 1)) p.set(dx, 0, dz, STONE);
        }
        for (int i = 0; i < 12; i++) {
            double a = Math.PI / 2 + (i + 0.5) / 12 * Math.PI * 2;
            p.mark((int) Math.floor(Math.cos(a) * 7.8), 0, (int) Math.floor(Math.sin(a) * 7.8), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        }
        // Snow lies on the rim between the hours.
        for (int dx = -9; dx < 9; dx++) for (int dz = -9; dz < 9; dz++) {
            if (r(dx, dz) <= 7.2 || r(dx, dz) > 8.4 || dz > 0 && dx >= -2 && dx <= 1) continue;
            if (p.s.v.isAir(p.cx + dx, p.feet + 1, p.cz + dz) && p.s.roll(p.cx + dx, p.feet, p.cz + dz, 331) < 0.5) p.set(dx, 1, dz, Blocks.SNOW);
        }

        // The column and its bowl, with what ran over the edge.
        for (int dx = -1; dx <= 0; dx++) for (int dz = -3; dz <= -2; dz++) {
            for (int h = 0; h <= 4; h++) p.set(dx, h, dz, h == 2 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : STONE);
            p.set(dx, 5, dz, Blocks.BLUE_ICE);
            for (int h = 6; h <= 8; h++) p.wake(dx, h, dz, ICE, Blocks.SEA_LANTERN.defaultBlockState());
        }
        for (int dx = -4; dx <= 3; dx++) for (int dz = -6; dz <= 1; dz++) {
            double r = Math.hypot(dx + 0.5, dz + 2.5);
            if (r > 2.9 || r < 1) continue;
            p.set(dx, 4, dz, slab(Blocks.STONE_BRICK_SLAB, true));
            if (r > 2.1) p.set(dx, 5, dz, slab(Blocks.STONE_BRICK_SLAB, false));
            if (r > 2.1 && p.s.roll(p.cx + dx, p.feet + 3, p.cz + dz, 311) < 0.6) p.set(dx, 3, dz, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE);
        }

        int[] sockets = new int[3];
        for (int k = 0; k < 3; k++) {
            int x = SOCKETS[k][0], z = SOCKETS[k][1], up = SOCKETS[k][2];
            for (int i = 0; i < 4; i++) for (int h = 0; h <= up; h++) p.set(x + i % 2, h, z + i / 2, h == up ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : STONE);
            sockets[k] = p.socket(x, up + 1, z);
        }
        Set<BlockPos> taken = new HashSet<>();
        for (int k = 0; k < 3; k++) {
            int x = SOCKETS[k][0], z = SOCKETS[k][1], up = SOCKETS[k][2];
            // From the bowl over the top and down onto the back of the socket.
            Vec3 from = new Vec3(k - 1, 6.2, -1.6), to = new Vec3(x + 1, up + 3.6, z + (k == 1 ? -0.2 : 0.4));
            Vec3 over = new Vec3((from.x + to.x) / 2, k == 1 ? 6.8 : 10.2, (from.z + to.z) / 2);
            Set<BlockPos> jet = new LinkedHashSet<>();
            for (double t = 0; t <= 1; t += 0.02) {
                Vec3 at = from.scale((1 - t) * (1 - t)).add(over.scale(2 * t * (1 - t))).add(to.scale(t * t));
                for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                    BlockPos cell = BlockPos.containing(at.x + dx, at.y + dy, at.z + dz);
                    if (Vec3.atCenterOf(cell).distanceTo(at) <= 0.65 && cell.getY() <= 8) jet.add(cell);
                }
            }
            // And where it splashed, round the back of the plinth.
            for (int dx = -1; dx <= 2; dx++) for (int dz = -1; dz <= 1; dz++) {
                boolean edge = dx == -1 || dx == 2 || dz == -1;
                if (edge && p.s.roll(p.cx + x + dx, p.feet, p.cz + z + dz, 317) < 0.7) jet.add(new BlockPos(x + dx, 0, z + dz));
                if (dz == -1 && dx >= 0 && dx <= 1) jet.add(new BlockPos(x + dx, 1, z + dz));
            }
            for (BlockPos cell : jet) {
                if (taken.add(cell) && p.s.v.isAir(p.cx + cell.getX(), p.feet + cell.getY(), p.cz + cell.getZ())) p.bed(sockets[k], cell.getX(), cell.getY(), cell.getZ(), ICE, "stained_glass");
            }
        }
    }
}
