package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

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
 * The ranch (docs/SUBAGENTS.md §6 and §6b): an open meadow with a rail fence round it and the boards of the ranch along its edge.
 * The barn stands on its east side ({@link RanchBarn}), the ranch house on a knoll behind it ({@link RanchHouse}), and the
 * windmill, pond, orchard and fields round about ({@link RanchGrounds}). Who lives here, the toys and what is on the boards differ
 * for each player, so their own game draws those ({@code subagent/client/Ranch*}). All positions are level coordinates.
 */
public final class HubRanch {
    private HubRanch() {}

    private static final Plot PLOT = Homestead.plot("ranch");
    private static final int G = PLOT.y(), F = G + 1, CX = PLOT.x(), CZ = PLOT.z();
    /** The fence is an eight-cornered ring: this far to its four straight sides, and {@link #CORNER} for both added to its cut corners. */
    static final int FENCE = 21;
    private static final double CORNER = FENCE * 1.41;

    /** The middle of the meadow, on the ground, and how far the Subagents run from it. */
    public static final Vec3 MIDDLE = new Vec3(CX + 0.5, F, CZ + 0.5);
    public static final double RUN = FENCE - 2.2;
    /** Within this of the middle you are at the ranch: the meadow, the barn and the yard before the house. */
    public static final double REACH = 37;

    /** In front of the barn's door. */
    public static final Vec3 DOOR = new Vec3(RanchBarn.X0 - 3.5, F, CZ + 0.5);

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
    public static final Vec3 DUMMY = new Vec3(CX + 9.5, F, CZ + 9.5);

    /** The tailor's bench, where outfits are made from what bosses left: a click opens it. */
    public static final BlockPos BENCH = new BlockPos(CX + 11, F, CZ - 16);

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
            new AABB(RanchBarn.X0 - 2, F, CZ - 10, RanchBarn.X1 + 2, F + 16, CZ + 11),
            new AABB(AX - 2, F, AZ - 2, AX + AW + 2, F + 9, AZ + 4),
            new AABB(CX - 15, F, CZ + 13, CX - 5, F + 6, CZ + 19),
            new AABB(WX - 1, F, WZ - 2, WX + 12, F + 6, WZ + 3),
            new AABB(PX - PW - 1, F, PZ - 2, PX + 3, F + 7, PZ + 2),
            new AABB(DX - 2, F, DZ - 1, DX + 3, F + 5, DZ + 2),
            new AABB(EX - 1, F, EZ - 1, EX + EW + 1, F + 6, EZ + 3),
            new AABB(DUMMY.x - 2, F, DUMMY.z - 2, DUMMY.x + 2, F + 3, DUMMY.z + 2),
            // The four flag posts round the training yard.
            flag(-4, -4), flag(4, -4), flag(-4, 4), flag(4, 4));

    private static AABB flag(int dx, int dz) {
        int x = (int) Math.floor(DUMMY.x) + dx, z = (int) Math.floor(DUMMY.z) + dz;
        return new AABB(x - 0.2, F, z - 0.2, x + 1.2, F + 4, z + 1.2);
    }

    /** Beds of hay in the barn for whoever is having a nap. */
    public static final List<Vec3> BEDS = beds();

    private static List<Vec3> beds() {
        List<Vec3> out = new ArrayList<>();
        // Three stalls on each side of the aisle, three beds in each; the way down the middle stays free.
        for (int row = 0; row < 3; row++) for (int side : new int[] {-1, 1}) for (int i = 3; i <= 7; i += 2) out.add(Site.mid(RanchBarn.X1 - 2 - row * 4, F, CZ + side * i));
        return List.copyOf(out);
    }

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        fence(s);
        gate(s, before);
        RanchBarn.build(s, before);
        RanchHouse.build(s);
        RanchGrounds.build(s);
        album(s);
        paint(s);
        wardrobe(s);
        cards(s);
        toys(s);
        desk(s);
        errands(s);
        training(s);
        tailor(s);
        Lodge.path(s, CX - 25, CZ + 0.5, CX - 17, CZ + 0.5, G, 2.4);
        Lodge.path(s, CX - 17, CZ + 0.5, RanchBarn.X0 - 1, CZ + 0.5, G, 2.2);
        // Ways across the meadow to the boards.
        Lodge.path(s, CX - 8, CZ + 0.5, CX - 8, CZ - 13, G, 1.4);
        Lodge.path(s, CX + 6, CZ + 0.5, CX + 6, CZ - 14, G, 1.4);
        // Trodden where they play.
        Lodge.lawn(s, PLOT, (x, z) -> x < RanchBarn.X0 && Math.abs(z - CZ) < 3 || Math.hypot(x - BALL.x, z - BALL.z) < 3 || Math.abs(x - SEESAW.x) < 4 && Math.abs(z - SEESAW.z) < 1.6 || Math.abs(x - BARREL.x) < 1.6 && Math.abs(z - BARREL.z) < 6);
        // Mown, or nobody would see them in the grass.
        for (int x = CX - 20; x <= CX + 20; x++) for (int z = CZ - 20; z <= CZ + 20; z++) {
            if (!meadow(x, z, 1) || s.v.isAir(x, F, z) || !s.v.at(x, F, z).canBeReplaced() && !(s.v.at(x, F, z).getBlock() instanceof BushBlock)) continue;
            // None before the pots and the boards, where it would catch the click.
            int px = x, pz = z;
            if (s.roll(x, F, z, 1421) > 0.07 || TAKEN.stream().anyMatch(box -> box.inflate(1).contains(px + 0.5, F + 0.5, pz + 0.5))) s.set(x, F, z, Sculpt.AIR);
        }
        s.sign(CX - 18, F, CZ + 4, Direction.WEST, "killclaude.ranch.sign", 4, "key.use", "key.sneak");
        site.labels.put("rancher", Site.mid(DX + 2, F, DZ + 1));
        site.arrival("ranch", CX - 19.5, F, CZ + 0.5, -90);
        cameras(site);
    }

    private static void cameras(Site site) {
        site.camera("ranch_corner", CX - 18, F + 1, CZ + 24, CX - 11, F - 1, CZ + 17).camera("ranch_fence_below", CX - 25, F - 0.5, CZ + 23, CX - 12, F, CZ + 14).camera("ranch_creek", CX + 26, F, CZ + 66, CX + 18, F - 3, CZ + 43).camera("ranch_field", CX + 17, F + 8, CZ + 10, CX + 31, F, CZ + 25).camera("ranch_corner_up", CX - 26, F + 14, CZ + 26, CX - 14, F - 1, CZ + 14)
                .camera("ranch_out", CX - 30, F + 13, CZ + 24, CX + 16, F + 3, CZ - 8).camera("ranch_in", CX - 17, F + 2, CZ + 1, CX + 22, F + 6, CZ - 2)
                .camera("ranch_approach", CX - 34, F + 3, CZ + 2, CX + 10, F + 5, CZ - 2)
                .camera("ranch_aerial", CX - 30, F + 44, CZ + 44, CX + 14, F, CZ - 4).camera("ranch_back", CX + 70, F + 30, CZ + 46, CX + 16, F + 3, CZ - 4)
                .camera("ranch_barn", RanchBarn.X0 + 1.5, F + 3, CZ + 0.5, RanchBarn.X1, F + 3, CZ + 0.5).camera("ranch_loft", RanchBarn.X0 + 9.5, F + 7.6, CZ + 6.5, RanchBarn.X0 + 2, F + 6, CZ - 4)
                .camera("ranch_barn_front", CX - 2, F + 4, CZ + 6, RanchBarn.X0, F + 7, CZ - 1)
                .camera("ranch_house", CX + 8, F + 8, CZ - 6, CX + 26, F + 10, CZ - 34).camera("ranch_house_in", CX + 19.5, F + 7, CZ - 31.3, CX + 32, F + 6, CZ - 37)
                .camera("ranch_house_up", CX + 19, F + 12, CZ - 31, CX + 32, F + 11, CZ - 37)
                .camera("ranch_mill", CX + 14, F + 6, CZ + 18, CX + 37, F + 12, CZ + 31).camera("ranch_pond", CX + 22, F + 7, CZ + 24, CX + 8, F - 2, CZ + 42)
                .camera("ranch_dummy", CX + 1, F + 4, CZ + 2, CX + 11, F + 1, CZ + 11)
                .camera("ranch_album", AX + 4.5, F + 2.4, AZ + 10, AX + 4.5, F + 3, AZ).camera("ranch_paint", CX - 11, F + 2, CZ + 9, CX - 11, F + 1, CZ + 16)
                .camera("ranch_wardrobe", WX + 4, F + 2.4, WZ + 9, WX + 4.5, F + 1.4, WZ).camera("ranch_errands", EX + 3, F + 2.2, EZ + 6, EX + 3, F + 2.4, EZ).camera("ranch_cards", PX - 2.5, F + 2.4, PZ - 7, PX - 2.5, F + 2.4, PZ);
    }

    /** Whether this column is inside the fence, at least {@code in} blocks. */
    private static boolean meadow(int x, int z, double in) {
        int dx = Math.abs(x - CX), dz = Math.abs(z - CZ);
        return Math.max(dx, dz) <= FENCE - in && dx + dz <= CORNER - in;
    }

    /** A rail fence, eight-cornered, with a post every few blocks and now and then a lantern. The barn closes its east side. */
    private static void fence(Sculpt s) {
        for (int x = CX - FENCE - 1; x <= CX + FENCE + 1; x++) {
            for (int z = CZ - FENCE - 1; z <= CZ + FENCE + 1; z++) {
                // Closed side to side: whatever has a neighbour inside, also over a corner.
                if (meadow(x, z, 0) || x >= RanchBarn.X0 - 1 && Math.abs(z - CZ) <= 10) continue;
                boolean edge = false;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) edge |= meadow(x + dx, z + dz, 0);
                // The ways out: to the road, up to the house and down to the pond.
                int dx = x - CX, dz = z - CZ;
                if (!edge || dx < 0 && Math.abs(dz) <= 3 || dx >= 13 && dz >= -15 && dz <= -12 || dx >= 12 && dz >= 14 && dz <= 17) continue;
                boolean post = Math.floorMod(x + z, 5) == 0 || Math.floorMod(x - z, 9) == 0;
                // Where the land falls away from the meadow's edge, it is banked up under the fence.
                for (int y = G; y > G - 8 && !s.v.isFull(x, y, z); y--) s.set(x, y, z, y == G ? Blocks.GRASS_BLOCK : Blocks.DIRT);
                s.set(x, F, z, post ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_FENCE);
                if (post) s.set(x, F + 1, z, Math.floorMod(x + z, 15) == 0 ? Blocks.LANTERN : Blocks.SPRUCE_SLAB);
            }
        }
    }

    /** Two stone piers with lanterns and a timber arch. The face over it has two eyes and a line, like theirs. */
    private static void gate(Sculpt s, boolean before) {
        int gx = CX - 21;
        for (int side : new int[] {-1, 1}) {
            int z = CZ + side * 4, high = before && side > 0 ? 7 : 6;
            s.box(gx - 1, F, z - 1, gx, F + 1, z + 1, Lodge.FOOT);
            s.box(gx - 1, F + 2, z - 1, gx, F + 2, z + 1, Blocks.STONE_BRICK_SLAB);
            s.box(gx - 1, F + 2, z, gx, F + 3, z, Lodge.BRICK);
            s.box(gx, F + 2, z, gx, F + high, z, Lodge.POST);
            s.set(gx - 1, F + 4, z, Blocks.LANTERN);
            s.set(gx, F + high + 1, z, Blocks.LANTERN);
        }
        s.box(gx, F + 6, CZ - 5, gx, F + 6, CZ + 5, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        for (int side : new int[] {-1, 1}) {
            s.set(gx, F + 5, CZ + side * 3, stairs(Blocks.SPRUCE_STAIRS, side < 0 ? Direction.NORTH : Direction.SOUTH, true));
            s.set(gx, F + 5, CZ + side * 2, Lodge.HANGING);
        }
        // The board hangs in the middle of the beam, with a little roof of its own.
        s.box(gx, F + 6, CZ - 1, gx, F + 8, CZ + 1, Blocks.STRIPPED_OAK_WOOD);
        s.box(gx, F + 9, CZ - 1, gx, F + 9, CZ + 1, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
        for (int side : new int[] {-1, 1}) {
            s.set(gx, F + 8, CZ + side * 2, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, side < 0 ? Direction.SOUTH : Direction.NORTH, false));
            s.set(gx - 1, F + 8, CZ + side, facing(Blocks.POLISHED_BLACKSTONE_BUTTON, Direction.WEST));
        }
        s.set(gx - 1, F + 7, CZ, facing(Blocks.DARK_OAK_TRAPDOOR, Direction.WEST).setValue(BlockStateProperties.OPEN, true));
    }

    /** A ring of trodden sand for the dummy, and a flag at each corner. */
    private static void training(Sculpt s) {
        int dx0 = (int) Math.floor(DUMMY.x), dz0 = (int) Math.floor(DUMMY.z);
        for (int x = dx0 - 5; x <= dx0 + 5; x++) for (int z = dz0 - 5; z <= dz0 + 5; z++) {
            double d = Math.hypot(x - dx0, z - dz0);
            if (d > 4.3) continue;
            s.set(x, G, z, d > 3.3 ? Blocks.RED_TERRACOTTA : d > 1.3 ? Blocks.SMOOTH_SANDSTONE : d > 0.5 ? Blocks.CHISELED_SANDSTONE : Blocks.HAY_BLOCK);
            s.set(x, F, z, Sculpt.AIR);
        }
        for (int ox : new int[] {-4, 4}) for (int oz : new int[] {-4, 4}) {
            s.box(dx0 + ox, F, dz0 + oz, dx0 + ox, F + 1, dz0 + oz, Blocks.SPRUCE_FENCE);
            s.set(dx0 + ox, F + 2, dz0 + oz, ox * oz > 0 ? Blocks.RED_CARPET : Blocks.WHITE_CARPET);
        }
    }

    /** The tailor's corner beside the wardrobe: the loom under the same roof, bolts of cloth and a looking glass. */
    private static void tailor(Sculpt s) {
        int x0 = WX + 8, x1 = WX + 10, z = CZ - 16;
        s.box(x0, F, z - 1, x1, F + 2, z - 1, Blocks.SPRUCE_PLANKS);
        s.box(x1 + 1, F, z - 1, x1 + 1, F + 2, z - 1, Lodge.POST);
        s.box(x1 + 1, F, z + 1, x1 + 1, F + 2, z + 1, Blocks.SPRUCE_FENCE);
        s.set(BENCH.getX(), BENCH.getY(), BENCH.getZ(), Blocks.LOOM);
        // Bolts of cloth, and a glass to see yourself in.
        s.set(x0, F, z, Blocks.RED_WOOL);
        s.set(x0, F + 1, z, Blocks.YELLOW_WOOL);
        s.set(x1, F, z, Blocks.BLUE_WOOL);
        s.set(x1, F + 1, z, Blocks.WHITE_WOOL);
        s.set(x0, F + 2, z - 1, Blocks.GREEN_WOOL);
        s.set(x0 + 1, F + 1, z - 1, Blocks.LIGHT_BLUE_STAINED_GLASS);
        s.set(x0 + 1, F + 2, z - 1, Blocks.LIGHT_BLUE_STAINED_GLASS);
        s.set(x1, F + 2, z - 1, Blocks.PURPLE_WOOL);
        s.set(x1, F + 2, z, Lodge.HANGING);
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
        gable(s, x0 - 1, x1 + 1, z, F + 3);
        for (int x : new int[] {x0, x1}) s.box(x, F, z, x, F + 2, z, Blocks.SPRUCE_FENCE);
        s.sign(POTS.get(1).getX() - 4, F, z - 1, Direction.NORTH, "killclaude.ranch.paint.sign", 4, "key.use", "key.sneak");
    }

    private static void wardrobe(Sculpt s) {
        int x1 = WX + 6;
        s.box(WX, F, WZ, x1 - 1, F, WZ, Blocks.STRIPPED_SPRUCE_WOOD);
        s.set(TAG.getX(), F, WZ, facing(Blocks.LECTERN, Direction.SOUTH));
        s.box(WX, F, WZ - 1, x1, F + 2, WZ - 1, Blocks.SPRUCE_PLANKS);
        for (int x : new int[] {WX - 1, x1 + 1}) s.box(x, F, WZ - 1, x, F + 2, WZ - 1, Lodge.POST);
        gable(s, WX - 1, x1 + 5, WZ, F + 3);
        for (int x : new int[] {WX - 1, x1 + 1}) s.box(x, F, WZ, x, F + 2, WZ, Blocks.SPRUCE_FENCE);
        s.sign(WX - 1, F, WZ + 1, Direction.SOUTH, "killclaude.ranch.clothes.sign", 4, "key.use", "key.sneak");
    }

    /** What is on it is each player's own, too. */
    private static void cards(Sculpt s) {
        int x0 = PX - PW + 1;
        s.box(x0, F + 1, PZ, PX, F + PH, PZ, Blocks.DARK_OAK_PLANKS);
        for (int x : new int[] {x0 - 1, PX + 1}) s.box(x, F, PZ, x, F + PH, PZ, Lodge.POST);
        gable(s, x0 - 2, PX + 2, PZ, F + PH + 1);
        // Behind it, flowers along the foot.
        for (int x = x0; x <= PX; x++) {
            s.set(x, F, PZ + 1, x % 3 == 0 ? Blocks.HAY_BLOCK.defaultBlockState() : Blocks.FLOWERING_AZALEA.defaultBlockState());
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
        gable(s, DX - 3, DX + 3, DZ, F + 3);
        s.set(DX + 2, F, DZ - 1, Blocks.HAY_BLOCK);
    }

    /** A board on two posts under the same little roof. */
    private static void errands(Sculpt s) {
        s.box(EX, F + 1, EZ, EX + EW - 1, F + EH, EZ, Blocks.DARK_OAK_PLANKS);
        for (int x : new int[] {EX - 1, EX + EW}) s.box(x, F, EZ, x, F + EH, EZ, Lodge.POST);
        s.box(EX, F, EZ, EX + EW - 1, F, EZ, Lodge.FOOT);
        gable(s, EX - 2, EX + EW + 1, EZ, F + EH + 1);
        // Behind it, a bale and a barrel somebody forgot.
        s.set(EX + 1, F, EZ - 1, Blocks.HAY_BLOCK);
        s.set(EX + 2, F, EZ - 1, Blocks.BARREL);
    }

    /** The little roof every board stands under: a ridge along x and a course of tiles to each side. */
    private static void gable(Sculpt s, int x0, int x1, int z, int y) {
        for (int x = x0; x <= x1; x++) {
            s.set(x, y, z - 1, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, Direction.SOUTH, false));
            s.set(x, y, z, Blocks.SPRUCE_PLANKS);
            s.set(x, y + 1, z, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
            s.set(x, y, z + 1, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, Direction.NORTH, false));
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
