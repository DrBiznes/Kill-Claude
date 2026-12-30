package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The museum (docs/HUB.md §2): the bestiary. Claude has seen a picture of a museum: columns, a gable, a glass vault. Round
 * the hall stand the cases, under a cloth until somebody has met what belongs there, and in the middle his greatest find, a chicken, put together from memory.
 * A stair to each side of the door leads up to the gallery that runs round the hall under the vault: every boss a player has beaten stands
 * there, as it was before.
 *
 * <p>In the wrong version the chicken has a leg too many and one column is upside down.
 */
public final class HubMuseum {
    private static final Plot PLOT = Homestead.plot("museum");
    private static final int F = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();
    private static final int X0 = CX - 9, X1 = CX + 9, Z0 = CZ - 7, Z1 = CZ + 4, WALL = F + 8;
    /** The gallery's floor. Whoever is up there stands a block higher. */
    private static final int G = F + 4;
    private static final Mix STONE = Mix.patches(Blocks.STONE_BRICKS, 8, Blocks.CRACKED_STONE_BRICKS, 1, Blocks.STONE_BRICKS, 4);

    /**
     * One place for a figure.
     *
     * @param feet  the block the figure stands in, on its plinth
     * @param faces the way it looks, into the hall
     */
    public record Case(BlockPos feet, Direction faces) {}

    /** Every case, in the order they fill: from the door round the hall, left first. Which enemy stands where is each player's own. */
    public static final List<Case> CASES = cases();

    /** How many of them are inside. Those have a cloth while they are free. */
    public static final int HALL = CASES.size() - 5;

    /**
     * Where the beaten bosses stand, up on the gallery, in the order they fill: from the west stair along the walls, then the side over the
     * door. Which boss stands where is each player's own, and a free place shows nothing.
     */
    public static final List<Case> GALLERY = gallery();

    /** Where the curator stands, and the screen with the bestiary is his. */
    public static final BlockPos DESK = new BlockPos(CX + 2, F + 1, Z1 - 2);

    private static List<Case> gallery() {
        List<Case> out = new ArrayList<>();
        for (int z = Z1 - 4; z >= Z0 + 2; z--) out.add(new Case(new BlockPos(X0 + 1, G + 1, z), Direction.EAST));
        for (int x = X0 + 1; x <= X1 - 1; x++) out.add(new Case(new BlockPos(x, G + 1, Z0 + 1), Direction.SOUTH));
        for (int z = Z0 + 2; z <= Z1 - 4; z++) out.add(new Case(new BlockPos(X1 - 1, G + 1, z), Direction.WEST));
        for (int x = CX + 6; x >= CX - 6; x--) out.add(new Case(new BlockPos(x, G + 1, Z1 - 2), Direction.NORTH));
        return List.copyOf(out);
    }

    private static List<Case> cases() {
        List<Case> out = new ArrayList<>();
        // Beside the door the stairs go up. Two cases each stand under them.
        for (int x : new int[] {CX - 6, CX - 8}) out.add(new Case(new BlockPos(x, F + 2, Z1 - 1), Direction.NORTH));
        for (int z = Z1 - 3; z >= Z0 + 2; z -= 2) out.add(new Case(new BlockPos(X0 + 1, F + 2, z), Direction.EAST));
        for (int x = CX - 7; x <= CX + 7; x += 2) out.add(new Case(new BlockPos(x, F + 2, Z0 + 1), Direction.SOUTH));
        for (int z = Z0 + 2; z <= Z1 - 3; z += 2) out.add(new Case(new BlockPos(X1 - 1, F + 2, z), Direction.WEST));
        for (int x : new int[] {CX + 8, CX + 6}) out.add(new Case(new BlockPos(x, F + 2, Z1 - 1), Direction.NORTH));
        // When the hall is full, the next ones stand between the columns outside.
        for (int x : new int[] {CX - 5, CX + 5, CX - 7, CX + 7, CX + 3}) out.add(new Case(new BlockPos(x, F + 2, Z1 + 1), Direction.SOUTH));
        return List.copyOf(out);
    }

    private final Site site;
    private final Sculpt s;
    private final boolean before;

    private HubMuseum(Site site, boolean before) {
        this.site = site;
        this.s = site.sculpt;
        this.before = before;
    }

    static void build(Site site, boolean before) {
        new HubMuseum(site, before).make();
    }

    private void make() {
        shell();
        vault();
        portico();
        gallery(s);
        plinths();
        chicken();
        Lodge.path(s, CX + 0.5, CZ + 10.5, CX + 0.5, CZ + PLOT.radius() + 3, F, 2.8);
        Lodge.lawn(s, PLOT, (x, z) -> z > Z1 && Math.abs(x - CX) < 4);
        for (int side : new int[] {-1, 1}) {
            Lodge.bench(s, CX + side * 7, F + 1, CZ + 9, Direction.SOUTH);
            s.box(CX + side * 9, F + 1, Z1 + 2, CX + side * 9, F + 2, Z1 + 2, Blocks.FLOWERING_AZALEA_LEAVES);
        }
        site.labels.put("curator", Site.mid(DESK.getX(), DESK.getY(), DESK.getZ()));
        site.arrival("museum", CX + 0.5, F + 1, CZ + 11.5, 180);
        site.arrival("museum_gallery", CX + 7.5, G + 1, Z1 - 1.5, 150);
        site.camera("mus_gallery", CX + 7.5, G + 2.7, Z1 - 2.5, CX - 6, G + 1.5, Z0 + 1).camera("mus_up", CX + 0.5, F + 2.7, Z1 - 0.3, CX - 3, G + 3, Z0 + 1)
                .camera("mus_north", CX - 6.5, G + 2.7, Z0 + 2.5, CX + 6, G + 1.5, Z1 - 2);
        site.camera("mus_out", CX + 13, F + 7, CZ + 21, CX, F + 6, CZ).camera("mus_front", CX, F + 3, CZ + 22, CX, F + 7, CZ).camera("mus_in", CX + 1, F + 2.7, Z1 + 3, CX - 1, F + 5, Z0)
                .camera("mus_west", CX + 7.5, F + 3.5, Z1 - 2, CX - 5, F + 5, Z0 + 4).camera("mus_east", CX - 7, F + 4, Z1 - 2, CX + 7, F + 3, Z0 + 3).camera("mus_roof", CX + 18, F + 22, CZ + 12, CX, F + 7, CZ);
    }

    private void shell() {
        for (int x = X0; x <= X1; x++) {
            for (int z = Z0; z <= Z1; z++) {
                boolean ex = x == X0 || x == X1, ez = z == Z0 || z == Z1;
                s.box(x, F - 2, z, x, F - 1, z, Lodge.FOOT);
                s.set(x, F, z, Math.floorMod(x - CX + z - CZ, 2) == 0 ? Blocks.POLISHED_ANDESITE : Blocks.CALCITE);
                s.clear(x, F + 1, z, x, WALL + 7, z);
                if (!ex && !ez) continue;
                // Pilasters with a foot and a head, and between them high windows, over the cases.
                boolean pier = ex && ez || ez && Math.floorMod(x - CX, 3) == 0 || ex && Math.floorMod(z - CZ, 3) == 1;
                for (int y = F + 1; y <= WALL; y++) {
                    if (y == F + 1 || y == WALL) s.set(x, y, z, Blocks.POLISHED_ANDESITE);
                    else if (!pier && y >= F + 5 && y <= F + 6) s.set(x, y, z, Blocks.GLASS_PANE);
                    else s.set(x, y, z, pier ? Mix.of(Blocks.CALCITE) : STONE);
                }
                s.set(x, WALL + 1, z, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
            }
        }
        // The cornice.
        for (int x = X0 - 1; x <= X1 + 1; x++) for (int z = Z0 - 1; z <= Z1 + 1; z++) {
            if (x >= X0 && x <= X1 && z >= Z0 && z <= Z1) continue;
            Direction in = x < X0 ? Direction.EAST : x > X1 ? Direction.WEST : z < Z0 ? Direction.SOUTH : Direction.NORTH;
            s.set(x, WALL, z, stairs(Blocks.STONE_BRICK_STAIRS, in, true));
            s.set(x, F, z, STONE);
        }
    }

    private static int vaultTop(int z) {
        double d = z + 0.5 - (Z0 + Z1 + 1) / 2.0, r = (Z1 - Z0 + 1) / 2.0 - 0.6;
        return Math.abs(d) >= r ? WALL : WALL + (int) Math.round(Math.sqrt(r * r - d * d));
    }

    /** Glass from wall to wall, on copper ribs. */
    private void vault() {
        for (int x = X0; x <= X1; x++) {
            boolean end = x == X0 || x == X1, rib = Math.floorMod(x - CX, 4) == 0;
            for (int z = Z0 + 1; z < Z1; z++) {
                int y = vaultTop(z), low = Math.min(y, Math.max(WALL, Math.min(vaultTop(z - 1), vaultTop(z + 1)) + 1));
                for (int h = end ? WALL + 1 : low; h <= y; h++) {
                    boolean skin = h >= low;
                    s.set(x, h, z, skin && (rib || end) ? Mix.of(Blocks.WAXED_CUT_COPPER) : end ? Mix.of(Blocks.GLASS_PANE) : Mix.of(Blocks.GLASS));
                }
            }
        }
    }

    private void portico() {
        int front = Z1 + 4;
        for (int x = CX - 8; x <= CX + 8; x++) for (int z = Z1 + 1; z <= front + 1; z++) {
            s.box(x, F - 2, z, x, F - 1, z, Lodge.FOOT);
            s.set(x, F, z, z == front + 1 || Math.abs(x - CX) == 8 ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE);
            s.clear(x, F + 1, z, x, WALL + 6, z);
        }
        for (int dx : new int[] {-7, -3, 3, 7}) {
            int x = CX + dx;
            boolean upsideDown = before && dx == 7;
            for (int y = F + 1; y < WALL; y++) s.set(x, y, front, Blocks.CALCITE);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                s.set(x + d.getStepX(), upsideDown ? WALL - 1 : F + 1, front + d.getStepZ(), stairs(Blocks.STONE_BRICK_STAIRS, d.getOpposite(), upsideDown));
                s.set(x + d.getStepX(), upsideDown ? F + 1 : WALL - 1, front + d.getStepZ(), slab(Blocks.STONE_BRICK_SLAB, !upsideDown));
            }
            s.set(x, F + 1, front, upsideDown ? Blocks.CHISELED_STONE_BRICKS : Blocks.POLISHED_ANDESITE);
            s.set(x, WALL - 1, front, upsideDown ? Blocks.POLISHED_ANDESITE : Blocks.CHISELED_STONE_BRICKS);
        }
        // The gable: a beam, a field, and a rim of copper.
        for (int x = CX - 9; x <= CX + 9; x++) {
            int up = (9 - Math.abs(x - CX)) / 2;
            for (int z = Z1 + 1; z <= front + 1; z++) {
                boolean edge = z == front + 1;
                if (Math.abs(x - CX) <= 8) s.set(x, WALL, z, edge ? Mix.of(Blocks.POLISHED_ANDESITE) : Lodge.BOARDS);
                for (int h = 1; h <= up; h++) if (z == front) s.set(x, WALL + h, z, STONE);
                boolean half = (9 - Math.abs(x - CX)) % 2 == 0;
                s.set(x, WALL + up + (half ? 1 : 1), z, half ? Mix.of(slab(Blocks.WAXED_CUT_COPPER_SLAB, false)) : Mix.of(Blocks.WAXED_CUT_COPPER));
            }
        }
        // What the place is about, in the middle of the gable: an egg.
        s.box(CX - 1, WALL + 1, front, CX + 1, WALL + 2, front, Blocks.CALCITE);
        s.set(CX, WALL + 3, front, Blocks.CALCITE);
        s.set(CX, WALL + 2, front, Blocks.WAXED_COPPER_BLOCK);
        s.clear(CX - 1, F + 1, Z1, CX + 1, F + 5, Z1);
        for (int y = F + 1; y <= F + 5; y++) for (int dx : new int[] {-2, 2}) s.set(CX + dx, y, Z1, Blocks.WAXED_CUT_COPPER);
        for (int dx = -2; dx <= 2; dx++) s.set(CX + dx, F + 6, Z1, Blocks.WAXED_CUT_COPPER);
        for (int dx : new int[] {-5, 5}) Lodge.hang(s, CX + dx, WALL - 1, Z1 + 2, 1);
        s.wallSign(CX - 3, F + 3, Z1 + 1, Direction.SOUTH, "killclaude.hub.museum.sign", 4);
    }

    private static boolean floor(int x, int z) {
        if (x <= X0 || x >= X1 || z <= Z0 || z >= Z1) return false;
        if (z == Z1 - 1) return Math.abs(x - CX) >= 7;
        return x <= X0 + 2 || x >= X1 - 2 || z <= Z0 + 2 || z >= Z1 - 3;
    }

    /**
     * Two blocks wide along three walls and over the way in: the bosses stand at the wall, with the windows behind them, and over the door
     * with their backs to the stairs. The rail is a trapdoor of iron on the edge, so that it takes no room and nobody can fold it down.
     */
    private void gallery(Sculpt s) {
        for (int x = X0 + 1; x < X1; x++) for (int z = Z0 + 1; z < Z1; z++) {
            if (!floor(x, z)) continue;
            boolean wall = x == X0 + 1 || x == X1 - 1 || z == Z0 + 1 || z >= Z1 - 2;
            s.set(x, G, z, wall ? Blocks.SMOOTH_STONE : Blocks.POLISHED_ANDESITE);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int nx = x + d.getStepX(), nz = z + d.getStepZ();
                boolean inside = nx > X0 && nx < X1 && nz > Z0 && nz < Z1;
                // Not where the stair comes up.
                if (inside && !floor(nx, nz) && !(nz == Z1 - 1 && Math.abs(nx - CX) == 6 && z == Z1 - 1)) s.set(x, G + 1, z, rail(d));
            }
        }
        for (int side : new int[] {-1, 1}) {
            for (int i = 0; i < 4; i++) {
                int x = CX + side * (3 + i);
                s.set(x, F + 1 + i, Z1 - 1, stairs(Blocks.STONE_BRICK_STAIRS, side > 0 ? Direction.EAST : Direction.WEST, false));
                // The last step is free underneath, for a case.
                if (i < 3) for (int y = F + 1; y <= F + i; y++) s.set(x, y, Z1 - 1, STONE);
            }
            // Light under it, where the cases are.
            Lodge.hang(s, CX + side * 7, G - 1, CZ - 2, 0);
            Lodge.hang(s, CX + side * 4, G - 1, Z0 + 2, 0);
            Lodge.hang(s, CX + side * 5, G - 1, Z1 - 3, 0);
        }
        Lodge.hang(s, CX, G - 1, Z1 - 3, 0);
    }

    private static BlockState rail(Direction edge) {
        return facing(Blocks.IRON_TRAPDOOR, edge.getOpposite()).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN, true);
    }

    /** The figure or the cloth on it is drawn by each player's own game ({@code world/hub/keepsakes/client}). */
    private void plinths() {
        for (int i = 0; i < HALL; i++) s.set(CASES.get(i).feet().getX(), F + 1, CASES.get(i).feet().getZ(), Blocks.CHISELED_STONE_BRICKS);
        // Outside nobody knows yet what they are for.
        for (int i = HALL; i < CASES.size(); i++) s.set(CASES.get(i).feet().getX(), F + 1, CASES.get(i).feet().getZ(), Blocks.POLISHED_ANDESITE);
        for (int dx : new int[] {-6, 6}) for (int dz : new int[] {-4, 0}) {
            int top = vaultTop(CZ + dz) - 1;
            Lodge.hang(s, CX + dx, top, CZ + dz, Math.max(1, top - F - 6));
        }
    }

    /** Nobody has told him how big they are. */
    private void chicken() {
        int z = CZ - 2, f = F + 1;
        BlockState x = Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), y = Blocks.BONE_BLOCK.defaultBlockState(), across = x.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        for (int px = CX - 4; px <= CX + 4; px++) for (int pz = z - 2; pz <= z + 2; pz++) if (Math.hypot((px - CX) * 0.6, pz - z) < 2.6) s.set(px, F, pz, Blocks.SMOOTH_STONE);
        for (int side : new int[] {-1, 1}) leg(CX + 1, z + side, y, x);
        if (before) leg(CX + 3, z, y, x);
        s.box(CX - 2, f + 5, z, CX + 3, f + 5, z, x);
        // Ribs, a breastbone, and wings.
        for (int px : new int[] {CX - 2, CX}) for (int side : new int[] {-1, 1}) {
            s.set(px, f + 5, z + side, across);
            s.box(px, f + 3, z + side, px, f + 4, z + side, y);
        }
        s.box(CX - 3, f + 2, z, CX, f + 2, z, x);
        for (int side : new int[] {-1, 1}) s.box(CX + 1, f + 5, z + side * 2, CX + 3, f + 5, z + side * 2, x);
        s.set(CX + 4, f + 6, z, y);
        s.set(CX + 5, f + 7, z, y);
        s.box(CX - 3, f + 5, z, CX - 3, f + 7, z, y);
        s.box(CX - 5, f + 8, z - 1, CX - 3, f + 9, z + 1, Blocks.BONE_BLOCK);
        for (int side : new int[] {-1, 1}) s.set(CX - 4, f + 9, z + side, Blocks.BLACK_CONCRETE);
        s.box(CX - 6, f + 8, z, CX - 6, f + 8, z, Blocks.YELLOW_TERRACOTTA);
        s.set(CX - 4, f + 10, z, Blocks.RED_TERRACOTTA);
        // In the open middle, not under the gallery.
        s.chat(CX - 3, f, z + 2, "killclaude.hub.museum.chicken");
    }

    private void leg(int x, int z, BlockState up, BlockState along) {
        s.box(x, F + 1, z, x, F + 5, z, up);
        s.set(x - 1, F + 1, z, along);
    }
}
