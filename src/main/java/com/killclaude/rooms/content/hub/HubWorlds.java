package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.world.miniature.MiniWorld;
import com.killclaude.world.miniature.WorldTableBlock;
import com.killclaude.world.miniature.WorldTables;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The workshop (docs/HUB.md §2b, §4a): Claude's drawing office for the worlds, where the monument stood. A worktable for each
 * world along three walls, open to the road so that the models show from the path, under a skylight. On the wall behind a
 * table hangs the wool of that world's branches, which each player's own game draws ({@code world/miniature/client}).
 *
 * <p>A place is a table for whoever has that world, and a cluttered bench for everybody else, so nobody can count the worlds.
 * In the wrong version one pane of the skylight is gray.
 */
public final class HubWorlds {
    private HubWorlds() {}

    private static final Plot PLOT = Homestead.plot("world_workshop");
    private static final int G = PLOT.y(), F = G + 1, CX = PLOT.x(), CZ = PLOT.z();
    /** The front, which is open, the back wall and the two side walls. */
    private static final int X0 = CX - 7, X1 = CX + 7, Z0 = CZ - 8, Z1 = CZ + 8;
    /** The beam the roof rests on. The roof climbs three more and is flat from there: the tube to the yard passes at 136. */
    private static final int EAVE = F + 5, RISE = 3;

    /**
     * A place for a worktable.
     *
     * @param table the block the table stands on the floor with. The wall is two blocks behind it
     * @param faces the way its front looks, into the room
     */
    public record Place(BlockPos table, Direction faces) {}

    /** Round the room from the north-west. {@link MiniWorld#place} says which world has which; one without a world is a bench until a world needs it. */
    public static final List<Place> PLACES = List.of(
            new Place(new BlockPos(CX - 5, F, Z0 + 2), Direction.SOUTH), new Place(new BlockPos(CX - 1, F, Z0 + 2), Direction.SOUTH),
            new Place(new BlockPos(X1 - 2, F, CZ - 4), Direction.WEST), new Place(new BlockPos(X1 - 2, F, CZ), Direction.WEST), new Place(new BlockPos(X1 - 2, F, CZ + 4), Direction.WEST),
            new Place(new BlockPos(CX - 1, F, Z1 - 2), Direction.NORTH), new Place(new BlockPos(CX - 5, F, Z1 - 2), Direction.NORTH));

    /** In front of the open side, looking in. The height is the ground's. */
    public static final Vec3 BEFORE_THEM = new Vec3(X0 - 2.5, F, CZ + 0.5);

    /** The place of a world's table. */
    public static Place of(int world) {
        return PLACES.get(MiniWorld.ALL.get(world).place());
    }

    /** The block a world's table stands on the floor with. */
    public static BlockPos at(int world) {
        return of(world).table();
    }

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        s.clear(X0 - 1, F, Z0 - 1, X1 + 1, EAVE + RISE, Z1 + 1);
        floor(s);
        walls(s);
        roof(s, before);
        things(s);
        for (int i = 0; i < PLACES.size(); i++) {
            Place place = PLACES.get(i);
            int world = -1;
            for (int w = 0; w < MiniWorld.ALL.size(); w++) if (MiniWorld.ALL.get(w).place() == i) world = w;
            // A number past the last world: a bench for everybody.
            s.set(place.table().getX(), F, place.table().getZ(), WorldTables.BLOCK.get().defaultBlockState()
                    .setValue(WorldTableBlock.WORLD, world < 0 ? WorldTableBlock.NO_WORLD : world).setValue(WorldTableBlock.FACING, place.faces()));
        }
        Lodge.path(s, PLOT.approach().getX() - 3, CZ + 0.5, X0 - 2, CZ + 0.5, G, 2.3);
        Lodge.lawn(s, PLOT);
        s.chat(X0 - 3, F, CZ + 6, "killclaude.hub.sign.worlds");
        site.camera("shop_front", X0 - 9, F + 3, CZ + 3, X1, F + 2, CZ).camera("shop_in", X0 + 0.5, F + 2.2, CZ + 0.5, X1, F + 2, CZ + 0.5)
                .camera("shop_north", CX + 2, F + 2.4, Z1 - 4, CX - 4, F + 2, Z0).camera("shop_south", CX + 2, F + 2.4, Z0 + 4, CX - 4, F + 2, Z1)
                .camera("shop_roof", X0 - 10, F + 14, CZ + 12, CX, F + 4, CZ);
    }

    /** Stone, as the monument's was, with its ring of copper laid straight. */
    private static void floor(Sculpt s) {
        for (int x = X0 - 1; x <= X1; x++) {
            for (int z = Z0; z <= Z1; z++) {
                s.box(x, G - 2, z, x, G - 1, z, Lodge.FOOT);
                int in = Math.min(Math.min(x - X0, X1 - x), Math.min(z - Z0, Z1 - z));
                if (in == 4) s.set(x, G, z, Blocks.WAXED_CUT_COPPER);
                else s.set(x, G, z, Lodge.BRICK);
            }
        }
        // A rug in the middle, where you stand to look round.
        for (int x = CX - 2; x <= CX; x++) for (int z = CZ - 2; z <= CZ + 2; z++) s.set(x, F, z, Math.abs(z - CZ) == 2 || x != CX - 1 ? Blocks.ORANGE_CARPET : Blocks.WHITE_CARPET);
    }

    private static boolean board(int along, int middle) {
        return Math.abs(along - middle) <= 1;
    }

    private static void walls(Sculpt s) {
        for (int wx = X0; wx <= X1; wx++) {
            for (int wz = Z0; wz <= Z1; wz++) {
                int x = wx, z = wz;
                boolean north = z == Z0, south = z == Z1, back = x == X1, front = x == X0;
                if (!north && !south && !back && !front) continue;
                boolean corner = (north || south) && (back || front);
                BlockState beam = Lodge.POST.setValue(RotatedPillarBlock.AXIS, north || south ? Direction.Axis.X : Direction.Axis.Z);
                s.set(x, EAVE, z, corner ? Lodge.POST : beam);
                if (front && !corner) {
                    // Open, but for two posts.
                    if (Math.abs(z - CZ) == 3) s.box(x, F, z, x, EAVE - 1, z, Lodge.POST);
                    continue;
                }
                boolean pinned = back ? PLACES.stream().anyMatch(p -> p.faces() == Direction.WEST && board(z, p.table().getZ()))
                        : PLACES.stream().anyMatch(p -> p.faces() == (north ? Direction.SOUTH : Direction.NORTH) && board(x, p.table().getX()));
                boolean post = corner || (back ? Math.abs(z - CZ) % 4 == 2 : x == CX - 3 || x == CX + 1);
                boolean window = !back && x > CX + 2 && x < X1 - 1;
                for (int y = F; y < EAVE; y++) {
                    if (post) s.set(x, y, z, Lodge.POST);
                    else if (y <= F + 1) s.set(x, y, z, Lodge.BRICK);
                    else if (pinned) s.set(x, y, z, Lodge.BOARDS);
                    else if (window && y <= F + 3) s.set(x, y, z, Blocks.GLASS_PANE);
                    else s.set(x, y, z, Lodge.FILL);
                }
            }
        }
    }

    /** Copper that climbs three blocks from every side, and a flat top of glass over the middle. */
    private static void roof(Sculpt s, boolean before) {
        int x0 = X0 - 1, x1 = X1 + 1, z0 = Z0 - 1, z1 = Z1 + 1;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int kx = Math.min(x - x0, x1 - x), kz = Math.min(z - z0, z1 - z), k = Math.min(kx, kz), y = EAVE + Math.min(k, RISE);
                if (k >= RISE) {
                    boolean glass = k >= RISE + 2 && x != CX && Math.floorMod(z - CZ, 3) != 0;
                    boolean odd = before && x == CX + 2 && z == CZ - 2;
                    s.set(x, y, z, glass ? odd ? Blocks.LIGHT_GRAY_STAINED_GLASS : Blocks.GLASS : Blocks.WAXED_CUT_COPPER);
                } else if (kx == kz) {
                    s.set(x, y, z, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
                } else {
                    Direction up = kx < kz ? x - x0 < x1 - x ? Direction.EAST : Direction.WEST : z - z0 < z1 - z ? Direction.SOUTH : Direction.NORTH;
                    s.set(x, y, z, stairs(s.roll(x, y, z, 1701) < 0.16 ? Blocks.WAXED_EXPOSED_CUT_COPPER_STAIRS : Blocks.WAXED_CUT_COPPER_STAIRS, up, false));
                }
            }
        }
        for (int z : new int[] {CZ - 4, CZ + 4}) Lodge.hang(s, CX - 2, EAVE + RISE - 1, z, 2);
        Lodge.hang(s, CX + 3, EAVE + RISE - 1, CZ, 2);
    }

    /** What a drawing office has in its corners, and by its way in. */
    private static void things(Sculpt s) {
        Lodge.clutter(s, X1 - 1, F, Z0 + 1, Direction.SOUTH);
        s.set(X1 - 3, F, Z0 + 1, Blocks.CARTOGRAPHY_TABLE);
        s.set(X1 - 1, F, Z1 - 1, Blocks.CRAFTING_TABLE);
        s.set(X1 - 2, F, Z1 - 1, Blocks.BOOKSHELF);
        s.set(X1 - 2, F + 1, Z1 - 1, Blocks.FLOWER_POT);
        s.set(X1 - 1, F + 1, Z1 - 1, Blocks.BOOKSHELF);
        s.set(X1 - 3, F, Z1 - 1, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        // Rolled plans by the posts of the way in.
        s.set(X0, F, Z0 + 1, Blocks.STONECUTTER);
        s.set(X0, F, Z1 - 1, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(X0, F + 1, Z1 - 1, Blocks.LANTERN);
    }
}
