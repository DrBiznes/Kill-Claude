package com.killclaude.rooms.content.cold_storage.built.ice_hotel;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.content.cold_storage.ColdStorage;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Frost;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Ice Hotel from outside, on {@code tall_spot} (-100, 66, -34) (docs/layers/cold_storage/README.md §4b): a wide lobby with a columned portico to
 * the east, three stepped floors with snowy balconies over it, a mansard roof with lit dormers, and a slender clock tower on the south-east corner.
 * Its floors are hollow; {@link IceHotel} furnishes them.
 */
public final class HotelShell {
    private HotelShell() {}

    /** Where feet are on each floor, from the street up. The sauna is as wide as the ballroom over it. */
    static final int LOBBY = 67, SAUNA = 78, BALLROOM = 84, BREAKFAST = 94, TOP = 104;

    private static final BlockState HANGING_LANTERN = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);

    public static void build(Sculpt s) {
        Plot p = ColdStorage.plot("tall_spot");
        int cx = p.x(), cy = p.y(), cz = p.z();

        // Floor 1: grand lobby base (29x33: x -115..-87, z -50..-18, y = 67..77)
        int x10 = cx - 15, x11 = cx + 13;
        int z10 = cz - 16, z11 = cz + 16;
        hotelTier(s, x10, x11, z10, z11, LOBBY, LOBBY + 10, true, cz, true);

        // Floor 2 & 3: recessed main tiers (23x27: x -112..-90, z -47..-21)
        int x20 = x10 + 3, x21 = x11 - 3;
        int z20 = z10 + 3, z21 = z11 - 3;
        hotelTier(s, x20, x21, z20, z21, SAUNA, SAUNA + 5, false, cz, false);
        hotelTier(s, x20, x21, z20, z21, BALLROOM, BALLROOM + 9, false, cz, false);
        hotelTier(s, x20, x21, z20, z21, BREAKFAST, BREAKFAST + 9, false, cz, true);

        // Floor 4: recessed penthouse tier (17x21: x -109..-93, z -44..-24, y = cy+32..cy+39)
        int x40 = x20 + 3, x41 = x21 - 3;
        int z40 = z20 + 3, z41 = z21 - 3;
        hotelTier(s, x40, x41, z40, z41, TOP, TOP + 7, false, cz, false);

        // Everything over the top floor stands six blocks higher than the mountain house it was drawn as: the sauna went in below.
        int up = cy + 6;
        // Steep pitched/stepped snowy mansard roof (y = cy+40..cy+47 -> 106..113) + brick-red ridge crest
        for (int step = 0; step <= 7; step++) {
            int rx = step;
            int rz = step / 2;
            s.box(x40 - 1 + rx, up + 40 + step, z40 - 1 + rz, x41 + 1 - rx, up + 40 + step, z41 + 1 - rz,
                    step % 3 == 2 ? Blocks.SNOW_BLOCK : Blocks.OXIDIZED_CUT_COPPER);
        }
        s.box(cx - 2, up + 48, cz - 7, cx, up + 48, cz + 7, Blocks.BRICKS);
        s.box(cx - 1, up + 49, cz - 7, cx - 1, up + 49, cz + 7, Blocks.SNOW_BLOCK);

        // Glowing gabled dormer windows projecting from the mansard roof slopes
        for (int dz : new int[] {cz - 5, cz, cz + 5}) {
            // East slope dormers
            s.box(x41 - 2, up + 40, dz - 2, x41 + 1, up + 44, dz + 2, Blocks.SNOW_BLOCK);
            s.box(x41 + 1, up + 41, dz - 1, x41 + 1, up + 43, dz + 1, Blocks.OCHRE_FROGLIGHT);
            s.box(x41 - 1, up + 45, dz - 1, x41 + 1, up + 45, dz + 1, Blocks.SNOW_BLOCK);
            // West slope dormers
            s.box(x40 - 1, up + 40, dz - 2, x40 + 2, up + 44, dz + 2, Blocks.SNOW_BLOCK);
            s.box(x40 - 1, up + 41, dz - 1, x40 - 1, up + 43, dz + 1, Blocks.OCHRE_FROGLIGHT);
            s.box(x40 - 1, up + 45, dz - 1, x40 + 1, up + 45, dz + 1, Blocks.SNOW_BLOCK);
        }
        for (int dx : new int[] {cx - 5, cx - 1}) {
            // South slope dormers (clear of SE tower)
            s.box(dx - 2, up + 40, z41 - 2, dx + 2, up + 44, z41 + 1, Blocks.SNOW_BLOCK);
            s.box(dx - 1, up + 41, z41 + 1, dx + 1, up + 43, z41 + 1, Blocks.OCHRE_FROGLIGHT);
            s.box(dx - 1, up + 45, z41 - 1, dx + 1, up + 45, z41 + 1, Blocks.SNOW_BLOCK);
        }
        // Brick-red chimney on the NW roof slope
        s.box(cx - 6, up + 44, cz - 7, cx - 5, up + 52, cz - 6, Blocks.BRICKS);
        s.box(cx - 6, up + 53, cz - 7, cx - 5, up + 53, cz - 6, Blocks.SNOW_BLOCK);

        // Tall slender SE corner clock/bell tower: centered at (cx+9, cz+12) = (-91, -22), 9x9 shaft
        int tx = cx + 9, tz = cz + 12;
        s.box(tx - 4, cy + 1, tz - 4, tx + 4, up + 48, tz + 4, Blocks.SMOOTH_QUARTZ);
        s.clear(tx - 2, cy + 2, tz - 2, tx + 2, up + 47, tz + 2);
        for (int sx : new int[] {tx - 4, tx + 4}) {
            for (int sz : new int[] {tz - 4, tz + 4}) {
                s.box(sx, cy + 1, sz, sx, up + 48, sz, Blocks.WHITE_CONCRETE);
            }
        }
        for (int sy : new int[] {LOBBY + 10, SAUNA + 5, BALLROOM + 9, BREAKFAST + 9, up + 40}) {
            s.box(tx - 4, sy, tz - 4, tx + 4, sy, tz + 4, Blocks.SNOW_BLOCK);
            s.clear(tx - 2, sy, tz - 2, tx + 2, sy, tz + 2);
        }
        // Tall narrow glowing slit windows on each tier of the tower shaft
        int[][] towerSlits = {{LOBBY + 2, LOBBY + 7}, {SAUNA + 2, SAUNA + 3}, {BALLROOM + 2, BALLROOM + 6}, {BREAKFAST + 2, BREAKFAST + 6}, {TOP + 2, TOP + 5}, {up + 42, up + 46}};
        for (int[] band : towerSlits) {
            s.box(tx, band[0], tz + 4, tx, band[1], tz + 4, Blocks.OCHRE_FROGLIGHT);
            s.box(tx, band[0], tz - 4, tx, band[1], tz - 4, Blocks.OCHRE_FROGLIGHT);
            s.box(tx + 4, band[0], tz, tx + 4, band[1], tz, Blocks.OCHRE_FROGLIGHT);
            s.box(tx - 4, band[0], tz, tx - 4, band[1], tz, Blocks.OCHRE_FROGLIGHT);
        }
        // Belfry cornice & glowing clock/lantern belfry (y = cy+48..cy+55 -> 114..121)
        s.box(tx - 5, up + 48, tz - 5, tx + 5, up + 48, tz + 5, Blocks.SNOW_BLOCK);
        s.box(tx - 4, up + 49, tz - 4, tx + 4, up + 54, tz + 4, Blocks.SMOOTH_QUARTZ);
        for (int sx : new int[] {tx - 4, tx + 4}) {
            for (int sz : new int[] {tz - 4, tz + 4}) {
                s.box(sx, up + 49, sz, sx, up + 54, sz, Blocks.WHITE_CONCRETE);
            }
        }
        // Four warm glowing clock faces with dark deepslate clock hands
        s.box(tx - 2, up + 50, tz + 4, tx + 2, up + 53, tz + 4, Blocks.OCHRE_FROGLIGHT);
        s.box(tx - 2, up + 50, tz - 4, tx + 2, up + 53, tz - 4, Blocks.OCHRE_FROGLIGHT);
        s.box(tx + 4, up + 50, tz - 2, tx + 4, up + 53, tz + 2, Blocks.OCHRE_FROGLIGHT);
        s.box(tx - 4, up + 50, tz - 2, tx - 4, up + 53, tz + 2, Blocks.OCHRE_FROGLIGHT);
        for (int[] face : new int[][] {{tx, tz + 4}, {tx, tz - 4}, {tx + 4, tz}, {tx - 4, tz}}) {
            s.set(face[0], up + 51, face[1], Blocks.DEEPSLATE_TILES);
            s.set(face[0], up + 52, face[1], Blocks.DEEPSLATE_TILES);
        }
        // Belfry eave with brick-red trim & pointed snowy spire peaking at y = cy+62 (128)
        s.box(tx - 5, up + 55, tz - 5, tx + 5, up + 55, tz + 5, Blocks.BRICKS);
        s.box(tx - 4, up + 56, tz - 4, tx + 4, up + 56, tz + 4, Blocks.SNOW_BLOCK);
        s.box(tx - 3, up + 57, tz - 3, tx + 3, up + 57, tz + 3, Blocks.OXIDIZED_CUT_COPPER);
        s.box(tx - 3, up + 58, tz - 3, tx + 3, up + 58, tz + 3, Blocks.OXIDIZED_CUT_COPPER);
        s.box(tx - 2, up + 59, tz - 2, tx + 2, up + 59, tz + 2, Blocks.OXIDIZED_CUT_COPPER);
        s.box(tx - 1, up + 60, tz - 1, tx + 1, up + 60, tz + 1, Blocks.OXIDIZED_CUT_COPPER);
        s.box(tx - 1, up + 61, tz - 1, tx + 1, up + 61, tz + 1, Blocks.GOLD_BLOCK);
        s.set(tx, up + 62, tz, Blocks.OCHRE_FROGLIGHT);

        // Prominent arched/columned red-carpeted east entrance portico (x = -86..-80; approach x=-75 is 5 blocks clear)
        s.box(x11 - 1, cy, cz - 7, x11 + 8, cy, cz + 7, Blocks.SMOOTH_QUARTZ);
        s.box(x11 - 2, cy, cz - 2, x11 + 9, cy, cz + 2, Blocks.RED_WOOL); // flush inlaid red carpet to x=-78
        s.clear(x11 - 2, cy + 1, cz - 5, x11 + 6, cy + 8, cz + 5);
        
        // Four grand blue-ice & smooth-quartz portico columns along x = x11 + 7 (-80)
        for (int pz : new int[] {cz - 6, cz - 3, cz + 3, cz + 6}) {
            s.set(x11 + 7, cy + 1, pz, Blocks.SMOOTH_QUARTZ);
            s.box(x11 + 7, cy + 2, pz, x11 + 7, cy + 8, pz, Blocks.WHITE_CONCRETE);
            s.set(x11 + 7, cy + 9, pz, Blocks.SMOOTH_QUARTZ);
        }
        // Solid portico soffit/entablature at y = cy+9 (red-and-white awning underside + quartz outer rim)
        for (int az = cz - 7; az <= cz + 7; az++) {
            Block stripe = Math.floorMod(az, 2) == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL;
            s.box(x11 + 1, cy + 9, az, x11 + 6, cy + 9, az, stripe);
        }
        s.box(x11 + 7, cy + 9, cz - 7, x11 + 7, cy + 9, cz + 7, Blocks.SMOOTH_QUARTZ);
        s.box(x11 + 1, cy + 9, cz - 7, x11 + 7, cy + 9, cz - 7, Blocks.SMOOTH_QUARTZ);
        s.box(x11 + 1, cy + 9, cz + 7, x11 + 7, cy + 9, cz + 7, Blocks.SMOOTH_QUARTZ);
        // Arch haunches framing the central portico entrance bay
        s.set(x11 + 7, cy + 8, cz - 2, Blocks.SMOOTH_QUARTZ);
        s.set(x11 + 7, cy + 8, cz + 2, Blocks.SMOOTH_QUARTZ);
        // Pitched snowy portico gable/pediment with brick-red fascia trim & glowing rose window
        for (int step = 0; step <= 4; step++) {
            s.box(x11 + 1, cy + 10 + step, cz - 7 + step, x11 + 7, cy + 10 + step, cz + 7 - step, Blocks.SNOW_BLOCK);
            s.set(x11 + 7, cy + 10 + step, cz - 7 + step, Blocks.BRICKS);
            s.set(x11 + 7, cy + 10 + step, cz + 7 - step, Blocks.BRICKS);
        }
        s.box(x11 + 7, cy + 11, cz - 1, x11 + 7, cy + 12, cz + 1, Blocks.OCHRE_FROGLIGHT);

        // Supported hanging lanterns directly under the solid portico soffit (y = cy+9) + flanking lamp posts
        s.set(x11 + 6, cy + 8, cz - 4, HANGING_LANTERN);
        s.set(x11 + 6, cy + 8, cz + 4, HANGING_LANTERN);
        s.set(x11 + 2, cy + 8, cz - 4, HANGING_LANTERN);
        s.set(x11 + 2, cy + 8, cz + 4, HANGING_LANTERN);
        s.set(x11 + 8, cy, cz - 7, Blocks.SNOW_BLOCK);
        s.set(x11 + 8, cy, cz + 7, Blocks.SNOW_BLOCK);
        Frost.lamp(s, x11 + 8, cy + 1, cz - 7);
        Frost.lamp(s, x11 + 8, cy + 1, cz + 7);
    }

    private static void hotelTier(Sculpt s, int x0, int x1, int z0, int z1, int y0, int y1,
                                  boolean skipEastFoyer, int foyerZ, boolean balconyParapet) {
        s.box(x0, y0, z0, x1, y1 - 1, z1, Blocks.SMOOTH_QUARTZ);
        s.clear(x0 + 2, y0, z0 + 2, x1 - 2, y1 - 1, z1 - 2);

        // Blue-ice corner pilasters
        for (int px : new int[] {x0, x1}) {
            for (int pz : new int[] {z0, z1}) {
                s.box(px - 1, y0, pz - 1, px + 1, y1 - 1, pz + 1, Blocks.WHITE_CONCRETE);
            }
        }

        // Warm lit windows on all four walls
        int winY0 = y0 + 2;
        int winY1 = Math.max(winY0 + 2, y1 - 3);
        for (int wz = z0 + 4; wz <= z1 - 4; wz += 5) {
            if (!(skipEastFoyer && Math.abs(wz - foyerZ) <= 6)) {
                s.box(x1, winY0, wz - 1, x1, winY1, wz + 1, Blocks.OCHRE_FROGLIGHT);
                s.box(x1 + 1, winY0 - 1, wz - 1, x1 + 1, winY0 - 1, wz + 1, Blocks.SNOW_BLOCK);
            }
            s.box(x0, winY0, wz - 1, x0, winY1, wz + 1, Blocks.OCHRE_FROGLIGHT);
            s.box(x0 - 1, winY0 - 1, wz - 1, x0 - 1, winY0 - 1, wz + 1, Blocks.SNOW_BLOCK);
        }
        for (int wx = x0 + 4; wx <= x1 - 4; wx += 5) {
            s.box(wx - 1, winY0, z0, wx + 1, winY1, z0, Blocks.OCHRE_FROGLIGHT);
            s.box(wx - 1, winY0 - 1, z0 - 1, wx + 1, winY0 - 1, z0 - 1, Blocks.SNOW_BLOCK);
            s.box(wx - 1, winY0, z1, wx + 1, winY1, z1, Blocks.OCHRE_FROGLIGHT);
            s.box(wx - 1, winY0 - 1, z1 + 1, wx + 1, winY0 - 1, z1 + 1, Blocks.SNOW_BLOCK);
        }

        // Overhanging snow-block floor cornice / terrace cap
        s.box(x0 - 1, y1, z0 - 1, x1 + 1, y1, z1 + 1, Blocks.SNOW_BLOCK);
        if (balconyParapet) {
            // Low snowy balcony parapet around the setback terrace edge
            s.box(x0, y1 + 1, z0, x1, y1 + 1, z1, Blocks.SNOW_BLOCK);
            s.clear(x0 + 1, y1 + 1, z0 + 1, x1 - 1, y1 + 1, z1 - 1);
        }
    }

    /** Its rooms are of ice. From outside that shows nowhere: every bit of it that the open air touches gets the wall's boards. */
    public static void clad(Sculpt s) {
        BlockState wall = BuildingBlocks.CLAPBOARD_WHITE.get().defaultBlockState();
        BlockPos low = new BlockPos(-132, 64, -66), high = new BlockPos(-64, 152, -4);
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>(List.of(high));
        while (!next.isEmpty()) {
            BlockPos at = next.poll();
            for (Direction way : Direction.values()) {
                BlockPos p = at.relative(way);
                if (p.getX() < low.getX() || p.getY() < low.getY() || p.getZ() < low.getZ() || p.getX() > high.getX() || p.getY() > high.getY() || p.getZ() > high.getZ()) continue;
                BlockState there = s.v.at(p.getX(), p.getY(), p.getZ());
                if (there.is(Blocks.BLUE_ICE) || there.is(Blocks.PACKED_ICE)) s.set(p.getX(), p.getY(), p.getZ(), wall);
                else if (there.isAir() && seen.add(p)) next.add(p);
            }
        }
    }
}
