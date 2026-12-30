package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The lighthouse (docs/HUB.md §2): stats. The keeper lives in the cottage at its foot and writes a log of every run; the
 * stair inside the tower leads up to a gallery from which you see the whole island.
 *
 * <p>In the wrong version one stripe is a block thicker than the others.
 */
public final class HubLighthouse {
    private static final Plot PLOT = Homestead.plot("lighthouse");
    private static final int F = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();
    private static final int TX = CX + 3, TZ = CZ, TOP = F + 28;
    private static final int X0 = CX - 8, X1 = CX - 1, Z0 = CZ - 3, Z1 = CZ + 3;

    /** The middle of the lamp. At night its beam goes round from here ({@code client/sky/HubNight}). */
    public static final Vec3 LAMP = new Vec3(TX + 0.5, TOP + 8, TZ + 0.5);
    /** The open book. Whoever uses it reads the log of their own runs ({@code world/hub/keepsakes/client/LogBook}). */
    public static final BlockPos LOG = new BlockPos(X0 + 2, F + 1, Z1 - 2);
    /** The shelves, one row over the other. Each player sees a book in them for every run they finished. */
    public static final List<BlockPos> BOOKS = books();

    private static List<BlockPos> books() {
        List<BlockPos> out = new ArrayList<>();
        for (int y = F + 1; y <= F + 3; y++) for (int z = Z0 + 1; z <= Z0 + 3; z++) out.add(new BlockPos(X0 + 1, y, z));
        return List.copyOf(out);
    }

    private HubLighthouse() {}

    private static double radius(int y) {
        return 5.3 - 1.5 * (y - F) / (TOP - F);
    }

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        Lodge.house(s, F, List.of(Lodge.wing(X0, Z0, X1, Z1, F + 5, true)), Mix.of(Blocks.WHITE_TERRACOTTA), Lodge.BOARDS, Lodge.SPRUCE);
        tower(s, before);
        lamp(s);
        Lodge.doorway(s, CX - 5, F, Z0, Direction.NORTH, 0, 3);
        // From the cottage into the tower.
        s.clear(X1 - 1, F + 1, TZ, TX - 3, F + 3, TZ);
        for (int x = X1 - 1; x <= TX - 3; x++) s.set(x, F, TZ, Blocks.SPRUCE_PLANKS);
        s.set(X1 - 1, F + 4, TZ, Lodge.HANGING);
        room(s);
        s.wallSign(CX - 7, F + 3, Z0 - 1, Direction.NORTH, "killclaude.hub.lighthouse.sign", 4);
        Lodge.path(s, CX - 4.5, Z0 - 1.5, CX - 1.5, CZ - PLOT.radius() - 1, F, 1.6);
        Lodge.lawn(s, PLOT, (x, z) -> z < Z0 && Math.abs(x - CX + 3) < 4);
        site.labels.put("lighthouse_keeper", Site.mid(X0 + 4, F + 1, Z1 - 2));
        site.arrival("lighthouse", CX - 4.5, F + 1, Z0 - 2.5, 0).arrival("lighthouse_top", TX + 0.5, TOP + 1, TZ - 4.5, 135);
        site.camera("lh_out", CX - 30, F + 12, CZ - 14, CX + 2, F + 15, CZ).camera("lh_near", CX - 12, F + 4, CZ - 14, CX, F + 7, CZ).camera("lh_far", 30, 118, 96, TX, F + 14, TZ)
                .camera("lh_in", CX - 2.5, F + 3, CZ - 1.5, X0 + 1, F + 2, CZ + 1).camera("lh_stairs", TX - 2.5, F + 2.7, TZ + 0.5, TX + 2, F + 5, TZ - 2).camera("lh_gallery", TX - 4.5, TOP + 2.7, TZ - 1, -10, 125, -30).camera("lh_top", TX - 10, TOP + 8, TZ - 9, TX, TOP + 2, TZ);
    }

    private static void tower(Sculpt s, boolean before) {
        s.fill(Sdf.cylinder(TX + 0.5, TZ + 0.5, 5.9, F - 3, F), Lodge.FOOT);
        for (int y = F + 1; y <= TOP; y++) {
            double r = radius(y);
            int band = (y - F - 1 - (before && y > F + 14 ? 1 : 0)) / 5;
            for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > r) continue;
                if (d <= r - 1.15) s.set(TX + dx, y, TZ + dz, Sculpt.AIR);
                else if (y <= F + 2) s.set(TX + dx, y, TZ + dz, Lodge.BRICK);
                else {
                    // A slit where the stair passes, on four sides in turn.
                    boolean slit = y % 5 >= 3 && (band % 2 == 0 ? dz == 0 && dx != 0 : dx == 0 && dz != 0) && y > F + 5;
                    s.set(TX + dx, y, TZ + dz, slit ? Blocks.GLASS_PANE : band % 2 == 0 ? Blocks.CALCITE : Blocks.ORANGE_TERRACOTTA);
                }
            }
        }
        for (int x = TX - 3; x <= TX + 3; x++) for (int z = TZ - 3; z <= TZ + 3; z++) if (Math.hypot(x - TX, z - TZ) < 3.6) s.set(x, F, z, Lodge.BOARDS);
        // The gallery's floor goes on first and the stair cuts its own way through it.
        s.fill(Sdf.cylinder(TX + 0.5, TZ + 0.5, 6.2, TOP, TOP), Mix.of(Blocks.SPRUCE_PLANKS));
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
            double d = Math.hypot(dx, dz);
            if (d <= 6.2 && d > 5.2) s.set(TX + dx, TOP, TZ + dz, Blocks.WAXED_CUT_COPPER);
            if (d <= 5 && d > 3.8) s.set(TX + dx, TOP - 1, TZ + dz, Blocks.WAXED_CUT_COPPER);
        }
        s.box(TX, F + 1, TZ, TX, TOP - 1, TZ, Lodge.POST);
        stair(s);
        s.ringRail(TX + 0.5, TZ + 0.5, 6.2, TOP + 1, Blocks.SPRUCE_FENCE.defaultBlockState(), a -> false);
    }

    /** Half a step at a time round the post, twelve to a turn, so that there is room to jump under the next one. */
    private static void stair(Sculpt s) {
        for (int half = 0; half < 2 * (TOP - F); half++) {
            int y = F + 1 + half / 2;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                // The first step is beside the way in from the cottage, which comes from the west.
                if (dx == 0 && dz == 0 || Math.floorMod(Math.round(Math.atan2(dz, dx) / Math.PI * 6), 12) != (7 + half) % 12) continue;
                s.set(TX + dx, y, TZ + dz, slab(Blocks.SPRUCE_SLAB, half % 2 == 1));
                s.clear(TX + dx, y + 1, TZ + dz, TX + dx, Math.min(y + 4, TOP + 4), TZ + dz);
            }
        }
    }

    private static void lamp(Sculpt s) {
        int y0 = TOP + 1;
        // The lamp room stands on four legs over the gallery, so that the stair comes out under it.
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            double d = Math.hypot(dx, dz);
            int x = TX + dx, z = TZ + dz;
            if (d < 4.3) s.set(x, y0 + 4, z, d > 3.3 ? Blocks.WAXED_CUT_COPPER : Blocks.SPRUCE_PLANKS);
            if (Math.abs(dx) == 3 && Math.abs(dz) == 2 || Math.abs(dx) == 2 && Math.abs(dz) == 3) s.box(x, y0, z, x, y0 + 3, z, Lodge.POST);
            if (d > 2.7 && d < 3.7) s.box(x, y0 + 5, z, x, y0 + 8, z, dx == 0 || dz == 0 ? Mix.of(Blocks.WAXED_CUT_COPPER) : Mix.of(Blocks.GLASS));
            for (int h = 0; h < 4; h++) if (d < 4.4 - h * 1.15) s.set(x, y0 + 9 + h, z, Blocks.WAXED_CUT_COPPER);
            if (d < 1.5) s.box(x, y0 + 6, z, x, y0 + 7, z, d < 0.5 ? Blocks.OCHRE_FROGLIGHT : Blocks.SEA_LANTERN);
        }
        s.set(TX, y0 + 5, TZ, Blocks.WAXED_COPPER_BLOCK);
        s.set(TX, y0 + 8, TZ, Blocks.WAXED_COPPER_BLOCK);
        s.set(TX, y0 + 13, TZ, Blocks.LIGHTNING_ROD);
    }

    private static void room(Sculpt s) {
        for (BlockPos p : BOOKS) s.set(p.getX(), p.getY(), p.getZ(), facing(Blocks.CHISELED_BOOKSHELF, Direction.EAST));
        s.set(LOG.getX(), LOG.getY(), LOG.getZ(), facing(Blocks.LECTERN, Direction.EAST).setValue(BlockStateProperties.HAS_BOOK, true));
        s.set(X0 + 1, F + 1, Z1 - 1, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(X0 + 1, F + 2, Z1 - 1, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        // His bed, a stove and a chest of things the sea brought.
        s.set(X1 - 2, F + 1, Z1 - 1, facing(Blocks.WHITE_BED, Direction.WEST).setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
        s.set(X1 - 1, F + 1, Z1 - 1, facing(Blocks.WHITE_BED, Direction.WEST).setValue(BlockStateProperties.BED_PART, BedPart.FOOT));
        s.set(X1 - 1, F + 1, Z0 + 1, facing(Blocks.SMOKER, Direction.WEST));
        s.set(X1 - 1, F + 2, Z0 + 1, Blocks.SEA_PICKLE.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false).setValue(BlockStateProperties.PICKLES, 3));
        Lodge.hang(s, CX - 5, F + 6, CZ, 1);
        for (int x = X0 + 3; x <= X0 + 5; x++) for (int z = CZ - 1; z <= CZ; z++) s.set(x, F + 1, z, (x + z) % 2 == 0 ? Blocks.LIGHT_BLUE_CARPET : Blocks.WHITE_CARPET);
    }
}
