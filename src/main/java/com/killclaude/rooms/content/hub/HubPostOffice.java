package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The post office (docs/HUB.md §2): round, with pigeonholes all the way about, and an envelope as big as a door over the
 * door. A second door in the south wall opens on the port's boardwalk. The roof is open in the middle, where the mail comes down: the station under it belongs to the mail tubes (§3).
 */
public final class HubPostOffice {
    private static final Plot PLOT = Homestead.plot("post_office");
    private static final int G = PLOT.y(), F = G + 1, CX = PLOT.x(), CZ = PLOT.z();
    /** Where the roof ends, and the hole for the pipe. */
    private static final int EAVE = G + 6;
    private static final double OUT = 8.4, HOLE = 3.6;

    private HubPostOffice() {}

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        double cx = CX + 0.5, cz = CZ + 0.5;
        s.fill(Sdf.cylinder(cx, cz, OUT, G - 1, G), Lodge.FOOT);
        s.carve(Sdf.cylinder(cx, cz, OUT + 1, F, EAVE + 8));
        s.fill(Sdf.cylinder(cx, cz, OUT - 1, G, G), Lodge.BOARDS);
        for (int x = CX - 9; x <= CX + 9; x++) {
            for (int z = CZ - 9; z <= CZ + 9; z++) {
                double d = Math.hypot(x - CX, z - CZ), turn = Math.atan2(z - CZ, x - CX) / (Math.PI * 2) * 16;
                double off = Math.abs(turn - Math.round(turn)) * Math.PI * 2 / 16 * d;
                if (d > OUT - 1.1 && d <= OUT - 0.1) {
                    boolean post = off < 0.72, window = !post && Math.floorMod((int) Math.floor(turn), 2) == 0;
                    for (int y = F; y < EAVE; y++) s.set(x, y, z, y == F ? Lodge.FOOT : post || y == EAVE - 1 ? Mix.of(Lodge.POST) : window && y < EAVE - 1 && y > F + 1 ? Mix.of(Blocks.GLASS_PANE) : Lodge.FILL);
                }
                roof(s, x, z, d);
                // Pigeonholes along the wall, behind the counter on both sides.
                if (d > OUT - 2.2 && d <= OUT - 1.1 && Math.abs(x - CX) > 4 && Math.abs(z - CZ) < 5) for (int y = F; y <= F + 2; y++) s.set(x, y, z, Math.floorMod(x + y + z, 3) == 0 ? Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, x < CX ? Direction.EAST : Direction.WEST) : facing(Blocks.CHISELED_BOOKSHELF, x < CX ? Direction.EAST : Direction.WEST));
            }
        }
        // Beams under the ring of the hole, and light on them.
        for (int i = 0; i < 8; i++) {
            double a = (i + 0.5) * Math.PI / 4;
            int x = (int) Math.round(CX + Math.cos(a) * 5), z = (int) Math.round(CZ + Math.sin(a) * 5);
            for (int y = EAVE + 5; y > F + 3; y--) if (!s.v.isAir(x, y, z)) {
                int under = y;
                while (!s.v.isAir(x, under, z)) under--;
                s.set(x, under, z, Lodge.HANGING);
                break;
            }
        }
        door(s, before);
        harbourDoor(s);
        // The counter: the postmaster behind it on the west side, parcels on the east.
        for (int z = CZ - 2; z <= CZ + 2; z++) {
            s.set(CX - 4, F, z, slab(Blocks.SPRUCE_SLAB, true));
            if (z != CZ) s.set(CX + 5, F, z, z % 2 == 0 ? Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP) : facing(Blocks.CHEST, Direction.WEST));
        }
        s.set(CX - 4, F + 1, CZ - 2, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        s.set(CX - 4, F + 1, CZ + 2, facing(Blocks.BELL, Direction.EAST));
        s.set(CX + 5, F + 1, CZ - 2, slab(Blocks.OAK_SLAB, false));
        s.set(CX + 5, F + 1, CZ + 1, Blocks.DECORATED_POT);
        site.labels.put("postmaster", Site.mid(CX - 5, F, CZ));
        // A letterbox by the road, for people in a hurry.
        s.set(CX - 4, F, CZ - 9 + 1, Blocks.SPRUCE_FENCE);
        s.set(CX - 4, F + 1, CZ - 9 + 1, facing(Blocks.BARREL, Direction.NORTH));
        Lodge.path(s, CX + 0.5, CZ - 10, CX + 0.5, CZ - 7, G, 2);
        Lodge.lawn(s, PLOT);
        site.camera("post_out", CX - 14, F + 6, CZ - 17, CX, F + 5, CZ).camera("post_in", CX + 1, F + 2.4, CZ - 5.5, CX - 3, F + 2.2, CZ + 3).camera("post_port", CX + 3, F + 4, CZ + 22, CX - 2, F + 1, CZ + 8).camera("post_top", CX + 12, F + 21, CZ - 14, CX, F + 6, CZ);
    }

    private static void roof(Sculpt s, int x, int z, double d) {
        if (d > 9.3 || d < HOLE) return;
        double h = EAVE + (9.3 - d) * 0.8;
        int top = (int) Math.floor(h);
        s.set(x, top, z, s.roll(x, top, z, 1501) < 0.13 ? Blocks.WAXED_EXPOSED_CUT_COPPER : Blocks.WAXED_CUT_COPPER);
        if (h - top >= 0.5) s.set(x, top + 1, z, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
        if (d < OUT - 1.1) s.set(x, top - 1, z, Lodge.FILL);
        if (d < HOLE + 1.1) s.box(x, top, z, x, EAVE + 6, z, Blocks.WAXED_COPPER_BLOCK);
    }

    /** The second door, in the south wall: it opens on the boardwalk that comes along the water from the landing's quay (HubLanding). */
    private static void harbourDoor(Sculpt s) {
        int z = CZ + 8;
        s.clear(CX - 1, F, z - 1, CX + 1, F + 2, z + 1);
        for (int side : new int[] {-1, 1}) {
            s.box(CX + side * 2, F, z, CX + side * 2, F + 3, z + 1, Lodge.POST);
            s.set(CX + side * 2, F + 2, z + 2, facing(Blocks.WALL_TORCH, Direction.SOUTH));
        }
        s.box(CX - 2, F + 3, z, CX + 2, F + 3, z + 1, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        // A small envelope over it, sealed in orange like the big one.
        s.box(CX - 1, F + 4, z + 1, CX + 1, F + 4, z + 1, Blocks.WHITE_WOOL);
        s.set(CX, F + 4, z + 1, Blocks.ORANGE_WOOL);
        for (int x = CX - 1; x <= CX + 1; x++) for (int dz = 0; dz <= 1; dz++) if (!s.v.isFull(x, G, z + dz)) s.set(x, G, z + dz, Blocks.SPRUCE_PLANKS);
    }

    /** The door, and over it an envelope on a board of its own, sealed in orange. */
    private static void door(Sculpt s, boolean before) {
        int z = CZ - 8;
        s.clear(CX - 1, F, z - 1, CX + 1, F + 2, z + 2);
        for (int side : new int[] {-1, 1}) s.box(CX + side * 2, F, z - 1, CX + side * 2, F + 3, z, Lodge.POST);
        s.box(CX - 2, F + 3, z - 1, CX + 2, F + 3, z, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        int y0 = F + 5;
        s.box(CX - 5, y0 - 1, z - 1, CX + 5, y0 + 6, z - 1, Blocks.SPRUCE_PLANKS);
        s.box(CX - 4, y0, z - 2, CX + 4, y0 + 5, z - 2, Blocks.WHITE_WOOL);
        for (int dx = -4; dx <= 4; dx++) s.set(CX + dx, y0 + 1 + Math.abs(dx) + (before && dx > 2 ? -1 : 0), z - 2, Blocks.LIGHT_GRAY_WOOL);
        s.box(CX, y0 + 1, z - 2, CX, y0 + 2, z - 2, Blocks.ORANGE_WOOL);
        for (int side : new int[] {-1, 1}) {
            s.set(CX + side, y0 + 1, z - 2, Blocks.ORANGE_WOOL);
            s.box(CX + side * 4, F + 3, z - 1, CX + side * 4, y0 - 2, z - 1, Blocks.SPRUCE_FENCE);
            s.set(CX + side * 2, F + 2, z - 2, facing(Blocks.WALL_TORCH, Direction.NORTH));
        }
        s.box(CX - 5, y0 + 7, z - 2, CX + 5, y0 + 7, z - 1, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
        s.wallSign(CX + 2, F + 1, z - 2, Direction.NORTH, "killclaude.hub." + (before ? "before" : "after") + ".sign.post", 4);
    }
}
