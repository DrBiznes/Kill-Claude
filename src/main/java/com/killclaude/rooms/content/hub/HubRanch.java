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
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The ranch (docs/SUBAGENTS.md §6): a meadow with a fence round it, a red barn, the album on its board and a bench with three
 * pots of paint. Who lives here, the toys and what is on the board differ for each player, so their own game draws those
 * ({@code subagent/client/Ranch*}). All positions are level coordinates.
 */
public final class HubRanch {
    private HubRanch() {}

    private static final Plot PLOT = Homestead.plot("ranch");
    private static final int G = PLOT.y(), F = G + 1, CX = PLOT.x(), CZ = PLOT.z();
    /** The fence's circle. */
    private static final double FENCE = 21;

    private static final int BX0 = CX + 7, BX1 = CX + 16, BZ0 = CZ - 8, BZ1 = CZ + 8;

    /** The middle of the meadow, on the ground, and how far the Subagents run from it. */
    public static final Vec3 MIDDLE = new Vec3(CX + 0.5, F, CZ + 0.5);
    public static final double RUN = FENCE - 2.2;
    /** Within this of the middle you are at the ranch. */
    public static final double REACH = FENCE + 1;

    /** In front of the barn's door. */
    public static final Vec3 DOOR = new Vec3(BX0 - 2.5, F, CZ + 0.5);

    /** The album: the board's upper left corner as you read it, looking north, and its size. The picture is drawn just in front of it. */
    private static final int AX = CX - 13, AZ = CZ - 15, AW = 9, AH = 5;
    public static final Vec3 ALBUM = new Vec3(AX, F + 1 + AH, AZ + 1.02);
    public static final double ALBUM_WIDE = AW, ALBUM_HIGH = AH;

    /** The seesaw's middle: its plank lies along x. The barrel rolls along z from here. */
    public static final Vec3 SEESAW = new Vec3(CX - 1.5, F, CZ - 9.5);
    public static final Vec3 BARREL = new Vec3(CX + 1.5, F, CZ + 10.5);
    public static final double SEESAW_HALF = 2.4, BARREL_HALF = 5;
    public static final Vec3 BALL = new Vec3(CX - 7.5, F, CZ + 3.5);

    /** Where the training dummy stands, on the ground. Three blocks round it are flat and empty. */
    public static final Vec3 DUMMY = new Vec3(CX - 1.5, F, CZ + 2.5);

    /** The tailor's bench, where outfits are made from what bosses left: a click opens it. */
    public static final BlockPos BENCH = new BlockPos(CX + 4, F, CZ + 13);

    /** Three pots of paint: gold, wool, magma. */
    public static final List<BlockPos> POTS = List.of(new BlockPos(CX - 12, F, CZ + 15), new BlockPos(CX - 10, F, CZ + 15), new BlockPos(CX - 8, F, CZ + 15));

    /** The wardrobe: hats lie on the counter, each with a scarf on the wall over it. At its end is where name tags are written. */
    private static final int WX = CX + 2, WZ = CZ - 16;
    public static final List<BlockPos> HATS = IntStream.range(0, 6).mapToObj(i -> new BlockPos(WX + i, F, WZ)).toList();
    public static final BlockPos TAG = new BlockPos(WX + 6, F, WZ);

    /** The rancher's desk, left of the way in: his book lies open on it, and he stands beside it. A click on the book is a click on him. */
    private static final int DX = CX - 12, DZ = CZ - 5;
    public static final BlockPos BOOK = new BlockPos(DX, F, DZ);

    /**
     * The errand board, right of the desk: its upper left corner as you read it, looking north, and its size. It has a column for each
     * errand, {@link #ERRAND_WIDE} wide, in the order of {@code Errand}. What is on it is each player's own.
     */
    private static final int EX = CX - 8, EZ = DZ, EW = 6, EH = 3;
    public static final Vec3 ERRANDS = new Vec3(EX, F + 1 + EH, EZ + 1.02);
    public static final double ERRANDS_WIDE = EW, ERRANDS_HIGH = EH;
    public static final int ERRAND_WIDE = 2;

    /** Which errand's column this block of the board is, or -1. */
    public static int errandAt(BlockPos at) {
        return at.getZ() == EZ && at.getY() > F && at.getY() <= F + EH && at.getX() >= EX && at.getX() < EX + EW ? (at.getX() - EX) / ERRAND_WIDE : -1;
    }

    /** The postcards: the board's upper left corner as you read it, looking south, and its size. The pictures are drawn just in front of it. */
    private static final int PX = CX + 10, PZ = CZ + 17, PW = 7, PH = 3;
    public static final Vec3 CARDS = new Vec3(PX + 1, F + 1 + PH, PZ - 0.02);
    public static final double CARDS_WIDE = PW, CARDS_HIGH = PH;

    /** What they dig up has its place, in the order of {@code Find}. Only the first two are big enough to walk round. */
    public static final List<Vec3> FINDS = List.of(at(-13.5, 7.5), at(-3, 5.5), at(-18.9, -5.5), at(-2, 19.4), at(-16.2, -11), at(-17.2, 10));

    private static Vec3 at(double x, double z) {
        return new Vec3(CX + 0.5 + x, F, CZ + 0.5 + z);
    }

    /** Where nobody runs, seen from above. */
    public static final List<AABB> TAKEN = List.of(
            new AABB(BX0 - 1, F, BZ0 - 2, BX1 + 3, F + 9, BZ1 + 5),
            new AABB(AX - 2, F, AZ - 2, AX + AW + 5, F + 6, AZ + 4),
            new AABB(CX - 15, F, CZ + 13, CX - 5, F + 4, CZ + 18),
            new AABB(WX - 1, F, WZ - 2, WX + 8, F + 4, WZ + 3),
            new AABB(PX - PW, F, PZ - 3, PX + 2, F + 6, PZ + 2),
            new AABB(DX - 2, F, DZ - 1, DX + 3, F + 4, DZ + 2),
            new AABB(EX - 1, F, EZ - 1, EX + EW + 1, F + 5, EZ + 3),
            new AABB(DUMMY.x - 2, F, DUMMY.z - 2, DUMMY.x + 2, F + 3, DUMMY.z + 2),
            new AABB(BENCH.getX() - 1, F, BENCH.getZ() - 1, BENCH.getX() + 2, F + 3, BENCH.getZ() + 2));

    /** Beds of hay in the barn for whoever is having a nap. */
    public static final List<Vec3> BEDS = beds();

    private static List<Vec3> beds() {
        List<Vec3> out = new ArrayList<>();
        // The way in stays free.
        for (int row = 0; row < 3; row++) for (int side : new int[] {-1, 1}) for (int i = 2; i <= 6; i += 2) out.add(Site.mid(BX1 - 2 - row * 2, F, CZ + side * i));
        return List.copyOf(out);
    }

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        fence(s, before);
        barn(s, before);
        album(s);
        paint(s);
        wardrobe(s);
        cards(s);
        toys(s);
        desk(s);
        errands(s);
        s.set(BENCH.getX(), BENCH.getY(), BENCH.getZ(), Blocks.LOOM);
        Lodge.path(s, CX - 25, CZ + 0.5, CX - 17, CZ + 0.5, G, 2.4);
        Lodge.path(s, CX - 17, CZ + 0.5, BX0 - 1, CZ + 0.5, G, 2);
        // Trodden where they play.
        Lodge.lawn(s, PLOT, (x, z) -> x < BX0 && Math.abs(z - CZ) < 3 || Math.hypot(x - BALL.x, z - BALL.z) < 3 || Math.abs(x - SEESAW.x) < 4 && Math.abs(z - SEESAW.z) < 1.6 || Math.abs(x - BARREL.x) < 1.6 && Math.abs(z - BARREL.z) < 6);
        // Mown, or nobody would see them in the grass.
        for (int x = CX - 20; x <= CX + 20; x++) for (int z = CZ - 20; z <= CZ + 20; z++) {
            if (Math.hypot(x - CX, z - CZ) >= FENCE - 1 || s.v.isAir(x, F, z) || !s.v.at(x, F, z).canBeReplaced() && !(s.v.at(x, F, z).getBlock() instanceof BushBlock)) continue;
            // None before the pots and the board, where it would catch the click.
            int px = x, pz = z;
            if (s.roll(x, F, z, 1421) > 0.12 || TAKEN.stream().anyMatch(box -> box.inflate(1).contains(px + 0.5, F + 0.5, pz + 0.5))) s.set(x, F, z, Sculpt.AIR);
        }
        s.sign(CX - 18, F, CZ + 4, Direction.WEST, "killclaude.ranch.sign", 4);
        site.labels.put("rancher", Site.mid(DX + 2, F, DZ + 1));
        site.arrival("ranch", CX - 19.5, F, CZ + 0.5, -90);
        site.camera("ranch_out", CX - 27, F + 10, CZ + 15, CX + 3, F + 1, CZ).camera("ranch_in", CX - 18, F + 2, CZ + 1, CX + 9, F + 3, CZ).camera("ranch_barn", BX0 + 0.5, F + 1.7, CZ, BX1, F + 1, CZ - 3)
                .camera("ranch_album", AX + 4.5, F + 2.4, AZ + 10, AX + 4.5, F + 3, AZ).camera("ranch_paint", CX - 11, F + 2, CZ + 9, CX - 11, F + 1, CZ + 16)
                .camera("ranch_wardrobe", WX + 3, F + 2, WZ + 7, WX + 3.5, F + 1, WZ).camera("ranch_errands", EX + 3, F + 2.2, EZ + 6, EX + 3, F + 2.4, EZ).camera("ranch_cards", PX - 2.5, F + 2.4, PZ - 7, PX - 2.5, F + 2.4, PZ);
    }

    private static void fence(Sculpt s, boolean before) {
        for (int x = CX - 22; x <= CX + 22; x++) {
            for (int z = CZ - 22; z <= CZ + 22; z++) {
                // Closed side to side: whatever has a neighbour further in than the circle, also over a corner.
                double d = Math.hypot(x - CX, z - CZ);
                if (d <= FENCE || Math.hypot(Math.max(Math.abs(x - CX) - 1, 0), Math.max(Math.abs(z - CZ) - 1, 0)) > FENCE) continue;
                boolean gate = x < CX && Math.abs(z - CZ) <= 2;
                if (gate) continue;
                boolean post = Math.floorMod(x * 5 + z * 3, 7) == 0;
                s.set(x, F, z, post ? Blocks.SPRUCE_LOG : Blocks.SPRUCE_FENCE);
                if (post && Math.floorMod(x + z, 3) == 0) s.set(x, F + 1, z, Blocks.LANTERN);
            }
        }
        // The arch you come in by. In the first hub somebody measured one side twice.
        for (int side : new int[] {-1, 1}) s.box(CX - 21, F, CZ + side * 3, CX - 21, F + (before && side > 0 ? 5 : 4), CZ + side * 3, Lodge.POST);
        s.box(CX - 21, F + 5, CZ - 4, CX - 21, F + 5, CZ + 4, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        s.box(CX - 21, F + 4, CZ - 1, CX - 21, F + 4, CZ + 1, Blocks.STRIPPED_SPRUCE_WOOD);
        // A face over the gate: two eyes and a line, like theirs.
        s.box(CX - 21, F + 6, CZ - 1, CX - 21, F + 7, CZ + 1, Blocks.TERRACOTTA);
        for (int side : new int[] {-1, 1}) {
            s.set(CX - 22, F + 7, CZ + side, facing(Blocks.POLISHED_BLACKSTONE_BUTTON, Direction.WEST));
            s.set(CX - 21, F + 4, CZ + side * 2, Lodge.HANGING);
        }
        s.set(CX - 21, F + 8, CZ, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
    }

    private static void barn(Sculpt s, boolean before) {
        Mix red = Mix.patches(Blocks.MANGROVE_PLANKS, 6, Blocks.STRIPPED_MANGROVE_WOOD, 1);
        Lodge.house(s, G, List.of(Lodge.wing(BX0, BZ0, BX1, BZ1, F + 6, false)), red, Lodge.BOARDS, Lodge.SPRUCE);
        Lodge.doorway(s, BX0, G, CZ, Direction.WEST, 2, 4);
        // White boards over the door and up the corners, as a barn has them.
        for (int z = CZ - 4; z <= CZ + 4; z++) s.set(BX0 - 1, F + 5, z, facing(Blocks.BIRCH_TRAPDOOR, Direction.WEST).setValue(BlockStateProperties.OPEN, true));
        for (int side : new int[] {-1, 1}) s.box(BX0 - 1, F, CZ + side * 4, BX0 - 1, F + 4, CZ + side * 4, facing(Blocks.BIRCH_TRAPDOOR, Direction.WEST).setValue(BlockStateProperties.OPEN, true));
        for (Vec3 bed : BEDS) {
            BlockPos at = BlockPos.containing(bed);
            s.set(at.getX(), G, at.getZ(), Blocks.HAY_BLOCK);
            s.set(at.getX(), F, at.getZ(), Math.floorMod(at.getX() / 2 + at.getZ(), 3) == 0 ? Blocks.ORANGE_CARPET : Blocks.WHITE_CARPET);
        }
        for (int z : new int[] {CZ - 5, CZ, CZ + 5}) Lodge.hang(s, (BX0 + BX1) / 2, F + 8, z, 2);
        for (int side : new int[] {-1, 1}) {
            int z = side < 0 ? BZ0 + 1 : BZ1 - 1;
            s.box(BX0 + 1, F, z, BX0 + 2, F + 1, z, Blocks.HAY_BLOCK);
            s.set(BX0 + 1, F + 2, z, Blocks.HAY_BLOCK);
        }
        // A silo's worth of hay outside, stacked by somebody who read about pyramids.
        for (int k = 0; k < 3; k++) s.box(BX0 + 2 + k, F + k, BZ1 + 3, BX0 + 6 - k, F + k, BZ1 + 3 + (k == 0 ? 1 : 0), Blocks.HAY_BLOCK);
        // A trough by the door, and one cup too many.
        for (int i = 0; i < 3; i++) s.set(BX0 - 2, F, CZ - 5 - i, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, before && i == 1 ? 1 : 3));
    }

    /** A board under a little roof. What is on it is each player's own. */
    private static void album(Sculpt s) {
        s.box(AX, F + 1, AZ, AX + AW - 1, F + AH, AZ, Blocks.DARK_OAK_PLANKS);
        for (int x : new int[] {AX - 1, AX + AW}) s.box(x, F, AZ, x, F + AH, AZ, Lodge.POST);
        s.box(AX, F, AZ, AX + AW - 1, F, AZ, Lodge.FOOT);
        for (int x = AX - 2; x <= AX + AW + 1; x++) {
            s.set(x, F + AH + 1, AZ + 1, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, Direction.NORTH, false));
            s.set(x, F + AH + 1, AZ, Blocks.SPRUCE_PLANKS);
            s.set(x, F + AH + 2, AZ, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
            s.set(x, F + AH + 1, AZ - 1, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, Direction.SOUTH, false));
        }
        for (int x : new int[] {AX - 1, AX + AW}) s.set(x, F + AH, AZ + 1, Lodge.HANGING);
    }

    private static void paint(Sculpt s) {
        for (BlockPos pot : POTS) {
            s.set(pot.getX(), pot.getY() - 1, pot.getZ(), Blocks.SPRUCE_PLANKS);
            s.set(pot.getX(), pot.getY(), pot.getZ(), Blocks.CAULDRON);
        }
        int x0 = POTS.getFirst().getX() - 1, x1 = POTS.getLast().getX() + 1, z = POTS.getFirst().getZ();
        s.box(x0, F, z + 1, x1, F + 2, z + 1, Blocks.SPRUCE_PLANKS);
        for (int x = x0; x <= x1; x++) s.set(x, F + 3, z, slab(Blocks.SPRUCE_SLAB, false));
        for (int x = x0; x <= x1; x++) s.set(x, F + 3, z + 1, slab(Blocks.SPRUCE_SLAB, false));
        for (int x : new int[] {x0, x1}) s.box(x, F, z, x, F + 2, z, Blocks.SPRUCE_FENCE);
        s.sign(POTS.get(1).getX() - 4, F, z - 1, Direction.NORTH, "killclaude.ranch.paint.sign", 4);
    }

    private static void wardrobe(Sculpt s) {
        int x1 = WX + 6;
        s.box(WX, F, WZ, x1 - 1, F, WZ, Blocks.STRIPPED_SPRUCE_WOOD);
        s.set(TAG.getX(), F, WZ, facing(Blocks.LECTERN, Direction.SOUTH));
        s.box(WX, F, WZ - 1, x1, F + 2, WZ - 1, Blocks.SPRUCE_PLANKS);
        for (int x : new int[] {WX - 1, x1 + 1}) s.box(x, F, WZ - 1, x, F + 2, WZ - 1, Lodge.POST);
        for (int x = WX - 1; x <= x1 + 1; x++) {
            s.set(x, F + 3, WZ - 1, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
            s.set(x, F + 3, WZ, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
        }
        for (int x : new int[] {WX - 1, x1 + 1}) s.box(x, F, WZ, x, F + 2, WZ, Blocks.SPRUCE_FENCE);
        s.sign(WX - 1, F, WZ + 1, Direction.SOUTH, "killclaude.ranch.clothes.sign", 4);
    }

    /** What is on it is each player's own, too. */
    private static void cards(Sculpt s) {
        int x0 = PX - PW + 1;
        s.box(x0, F + 1, PZ, PX, F + PH, PZ, Blocks.DARK_OAK_PLANKS);
        for (int x : new int[] {x0 - 1, PX + 1}) s.box(x, F, PZ, x, F + PH, PZ, Lodge.POST);
        for (int x = x0 - 1; x <= PX + 1; x++) {
            s.set(x, F + PH + 1, PZ, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
            s.set(x, F + PH + 1, PZ - 1, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
        }
    }

    /** A counter under a little roof, like the wardrobe's, with the book on it and room beside it for whoever keeps it. */
    private static void desk(Sculpt s) {
        s.set(DX - 1, F, DZ, Blocks.BARREL);
        s.set(DX - 1, F + 1, DZ, Blocks.LANTERN);
        s.set(DX, F, DZ, facing(Blocks.LECTERN, Direction.SOUTH).setValue(BlockStateProperties.HAS_BOOK, true));
        s.set(DX + 1, F, DZ, Blocks.STRIPPED_SPRUCE_WOOD);
        s.set(DX + 1, F + 1, DZ, Blocks.FLOWER_POT);
        for (int x : new int[] {DX - 2, DX + 2}) s.box(x, F, DZ, x, F + 2, DZ, Blocks.SPRUCE_FENCE);
        for (int x = DX - 2; x <= DX + 2; x++) s.set(x, F + 3, DZ, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
        s.set(DX + 2, F, DZ - 1, Blocks.HAY_BLOCK);
    }

    /** A board on two posts under the same little roof. */
    private static void errands(Sculpt s) {
        s.box(EX, F + 1, EZ, EX + EW - 1, F + EH, EZ, Blocks.DARK_OAK_PLANKS);
        for (int x : new int[] {EX - 1, EX + EW}) s.box(x, F, EZ, x, F + EH, EZ, Lodge.POST);
        s.box(EX, F, EZ, EX + EW - 1, F, EZ, Lodge.FOOT);
        for (int x = EX - 1; x <= EX + EW; x++) {
            s.set(x, F + EH + 1, EZ, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
            s.set(x, F + EH + 1, EZ + 1, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
        }
    }

    private static void toys(Sculpt s) {
        // What the plank turns on.
        s.set((int) Math.floor(SEESAW.x), F, (int) Math.floor(SEESAW.z), slab(Blocks.SPRUCE_SLAB, false));
        // Something to roll against at both ends.
        for (int side : new int[] {-1, 1}) s.set((int) Math.floor(BARREL.x), F, (int) Math.floor(BARREL.z + side * (BARREL_HALF + 1.5)), Blocks.HAY_BLOCK);
    }

    /** Whether this is on the ranch's ground, in level coordinates. */
    public static boolean on(double x, double z) {
        return Math.hypot(x - MIDDLE.x, z - MIDDLE.z) < REACH;
    }
}
