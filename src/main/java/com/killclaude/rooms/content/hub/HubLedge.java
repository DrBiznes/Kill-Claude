package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.world.plane.Planes;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The ledge (docs/HUB.md §3a): the air mail. South of the last tube station a launch deck runs out over the cliff, with a
 * paper plane waiting at its end. The station itself is {@link HubTubes}'s; everything here stands in front of it.
 */
public final class HubLedge {
    private HubLedge() {}

    /** The deck: from the middle to its rails, and how far south of the plot's middle it begins and ends. */
    private static final int HALF = 2, FROM = 7, TO = 19;

    /** Where the plane waits, nose over the end of the deck, and how far it may go. In the level's own coordinates. */
    public static Planes.Field field() {
        Plot p = Homestead.plot("ledge");
        return new Planes.Field(List.of(new Planes.Pad(new Vec3(p.x() + 0.5, p.y() + 1, p.z() + TO - 0.5), 0)), new Vec3(0, 0, 0), 190);
    }

    /** Where it is in the world. */
    public static Planes.Field inWorld() {
        return World.FIELD;
    }

    private static final class World {
        private static final Planes.Field FIELD = field().moved(Vec3.atLowerCornerOf(Homestead.ORIGIN));
    }

    static void build(Site site, Land land, boolean before) {
        Sculpt s = site.sculpt;
        Plot p = Homestead.plot("ledge");
        int x = p.x(), z = p.z(), y = p.y(), f = y + 1;
        BlockState beam = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        // From the station's door to the deck.
        for (int dz = 4; dz < FROM; dz++) for (int dx = -1; dx <= 1; dx++) s.set(x + dx, y, z + dz, dx == 0 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
        for (int dz = FROM; dz <= TO; dz++) {
            for (int dx = -HALF; dx <= HALF; dx++) {
                for (int up = 1; up <= 4; up++) s.set(x + dx, y + up, z + dz, Sculpt.AIR);
                // The copper down its middle is what the plane is thrown along.
                s.set(x + dx, y, z + dz, dx == 0 ? Blocks.WAXED_CUT_COPPER.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
            for (int side : new int[] {-HALF, HALF}) {
                s.set(x + side, y - 1, z + dz, beam);
                if (dz < TO) s.set(x + side, f, z + dz, Blocks.SPRUCE_FENCE);
            }
        }
        // The end, where nobody should stand long.
        for (int dx = -HALF; dx <= HALF; dx++) s.set(x + dx, y, z + TO, Math.floorMod(dx, 2) == 0 ? Blocks.ORANGE_TERRACOTTA : Blocks.WHITE_CONCRETE);
        for (int side : new int[] {-HALF, HALF}) {
            s.set(x + side, f + 1, z + TO - 1, Blocks.LANTERN);
            // A gate of the station's own wood and copper, which the deck runs out through.
            for (int up = 0; up < 4; up++) s.set(x + side, f + up, z + FROM, Blocks.STRIPPED_SPRUCE_LOG);
            s.set(x + side, f + 4, z + FROM, Blocks.WAXED_CUT_COPPER);
            s.set(x + side / HALF, f + 3, z + FROM, Lodge.HANGING);
            // Struts from under the deck back into the cliff.
            for (int k = 0; k < 16; k++) {
                int sy = y - 2 - k, sz = z + TO - 3 - k;
                if (land.top(x + side, sz) >= sy) break;
                s.set(x + side, sy, sz, Blocks.SPRUCE_LOG);
                s.set(x + side, sy, sz - 1, Blocks.SPRUCE_LOG);
            }
        }
        for (int dx = 1 - HALF; dx < HALF; dx++) s.set(x + dx, f + 4, z + FROM, Blocks.WAXED_CUT_COPPER_SLAB);
        // The windsock. Where things are slightly off, one ring of it has faded.
        int wx = x - 4, wz = z + 6;
        for (int up = 0; up < 6; up++) s.set(wx, f + up, wz, Blocks.SPRUCE_FENCE);
        for (int i = 1; i <= 3; i++) s.set(wx, f + 5, wz + i, i == 2 ? before ? Blocks.LIGHT_GRAY_WOOL : Blocks.WHITE_WOOL : Blocks.ORANGE_WOOL);
        // Letters waiting to be folded.
        s.set(x + 4, f, z + 5, facing(Blocks.BARREL, Direction.WEST));
        s.set(x + 5, f, z + 5, Blocks.CARTOGRAPHY_TABLE);
        s.set(x + 4, f + 1, z + 5, Blocks.WHITE_CARPET);
        s.set(x + 5, f, z + 4, Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, Direction.UP));
        s.set(x + 5, f + 1, z + 4, Blocks.WHITE_CARPET);
        s.sign(x + 3, f, z + 6, Direction.NORTH, "killclaude.hub." + (before ? "before" : "after") + ".sign.ledge", 4);
        // And a seat for whoever only came for the view.
        Lodge.bench(s, x - 5, f, z + 4, Direction.SOUTH);
        site.camera("ledge_at", x + 16, y + 12, z + 26, x, y + 2, z + 8).camera("ledge_side", x - 22, y + 5, z + 14, x, y + 1, z + 12)
                .camera("ledge_deck", x + 0.5, y + 3.6, z + 3, x + 0.5, y + 1, z + TO).camera("ledge_under", x + 14, y - 14, z + 30, x, y - 2, z + 12);
    }
}
