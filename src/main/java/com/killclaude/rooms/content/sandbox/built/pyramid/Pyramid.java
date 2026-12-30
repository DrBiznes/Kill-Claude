package com.killclaude.rooms.content.sandbox.built.pyramid;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Tag;
import com.killclaude.enemy.boss.SphinxEntity;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.WoolStand;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Buried Pyramid (docs/layers/sandbox/PYRAMID.md), the second building for the wide spot of The Sandbox. A key opens a gate for as long as it is
 * in the lock, and there are never enough. The rooms are under the sand, twelve blocks by twelve in a grid; the boss waits in the pyramid itself.
 */
public final class Pyramid {
    public static final String ID = "pyramid";
    public static final Wings.Wing WING = new Wings.Wing(ID, null, EnemyEntities.SPHINX.id(), Blocks.ORANGE_WOOL, 0xE8913A,
            "A pyramid out of a mould, half buried. A key opens a gate only while it is in the lock, and players take it out again to use it elsewhere. Gates marked red are open until a key shuts them. Boss: the Sphinx, a stone cat that can't walk past an open tunnel, caught when the gate comes down behind it.");

    /** The middle of the pyramid, feet on the sand and feet in the rooms below. */
    static final int X = 83, Z = -50, F = 65, U = 51;

    static final BlockState EMPTY = Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState(), FULL = Blocks.GOLD_BLOCK.defaultBlockState();
    private static final BlockState BARS = Blocks.WAXED_COPPER_GRATE.defaultBlockState(), RED_BARS = Blocks.WAXED_OXIDIZED_COPPER_GRATE.defaultBlockState();

    // ---- Keys, gates and locks -----------------------------------------------------------------------------

    /** What the keys lie on, in the order they are found. */
    public static final List<BlockPos> STANDS = List.of(new BlockPos(66, U, -73), new BlockPos(72, U, -34), new BlockPos(73, U, -57));
    static final String GREAT_GATE = "pyr_great";
    static final List<BlockPos> GREAT = List.of(new BlockPos(98, U + 1, -63), new BlockPos(100, U + 1, -63), new BlockPos(104, U + 1, -63));
    /** Gates in the floor. They are open while a key is in. */
    static final Set<String> TRAPS = Set.of("pyr_trap_west", "pyr_trap_east");
    /** The four tunnels of the boss, two and two of them joined, and the rooms of the puzzle. */
    static final List<String> TUNNELS = List.of("pyr_tunnel_0", "pyr_tunnel_1", "pyr_tunnel_2", "pyr_tunnel_3");
    static final AABB PUZZLE = box(70, U - 1, -63, 108, U + 6, -38);
    static final Vec3 PUZZLE_IN = new Vec3(86.5, U, -43.5);

    static final List<KeyGate> GATES = List.of(
            through("pyr_first", "one", "between", new BlockPos(66, U + 1, -64), new BlockPos(66, U + 1, -63), Blocks.YELLOW_CONCRETE),
            through("pyr_second", "between", "gallery", new BlockPos(65, U + 1, -52), new BlockPos(65, U + 1, -50), Blocks.LIGHT_BLUE_CONCRETE),
            new KeyGate("pyr_niche_west", List.of("gallery", "west"), List.of(new BlockPos(63, U + 1, -38)), List.of("gallery"), true, Blocks.YELLOW_CONCRETE),
            new KeyGate("pyr_niche_east", List.of("gallery", "east"), List.of(new BlockPos(80, U + 1, -38)), List.of("gallery"), true, Blocks.LIGHT_BLUE_CONCRETE),
            new KeyGate("pyr_niche_supply", List.of("gallery", "supply"), List.of(new BlockPos(69, U + 1, -38)), List.of("gallery"), false, Blocks.WHITE_CONCRETE),
            new KeyGate("pyr_niche_key", List.of("gallery", "second"), List.of(new BlockPos(74, U + 1, -38)), List.of("gallery"), false, Blocks.PINK_CONCRETE),
            one("pyr_north", "a", "b", "a", new BlockPos(91, U + 1, -49), Blocks.ORANGE_CONCRETE),
            one("pyr_west", "b", "c", "b", new BlockPos(84, U + 1, -55), Blocks.MAGENTA_CONCRETE),
            one("pyr_south", "d", "e", "e", new BlockPos(104, U + 1, -52), Blocks.LIME_CONCRETE),
            one("pyr_east", "a", "d", "d", new BlockPos(97, U + 1, -42), Blocks.CYAN_CONCRETE),
            one("pyr_trap_west", "cellar", "pit", "cellar", new BlockPos(95, U + 1, -67), Blocks.YELLOW_CONCRETE),
            one("pyr_trap_east", "cellar", "pit", "cellar", new BlockPos(95, U + 1, -78), Blocks.LIGHT_BLUE_CONCRETE),
            one("pyr_tunnel_0", "chamber", "north_west", "chamber", new BlockPos(88, F + 1, -57), Blocks.YELLOW_CONCRETE),
            one("pyr_tunnel_1", "chamber", "north_west", "chamber", new BlockPos(92, F + 1, -57), Blocks.LIGHT_BLUE_CONCRETE),
            one("pyr_tunnel_2", "chamber", "south_east", "chamber", new BlockPos(78, F + 1, -43), Blocks.ORANGE_CONCRETE),
            one("pyr_tunnel_3", "chamber", "south_east", "chamber", new BlockPos(74, F + 1, -43), Blocks.LIME_CONCRETE));

    private static KeyGate through(String id, String a, String b, BlockPos in, BlockPos out, Block colour) {
        return new KeyGate(id, List.of(a, b), List.of(in, out), List.of(a, b), false, colour);
    }

    private static KeyGate one(String id, String a, String b, String from, BlockPos lock, Block colour) {
        return new KeyGate(id, List.of(a, b), List.of(lock), List.of(from), false, colour);
    }

    static KeyGate gate(String id) {
        return GATES.stream().filter(g -> g.id().equals(id)).findFirst().orElseThrow();
    }

    /** Where a lock is, for the robot. */
    public static BlockPos lock(String id) {
        return gate(id).faces().getFirst();
    }

    // ---- Looks ---------------------------------------------------------------------------------------------

    private static final Look STONE = new Look() {
        {
            trim = BuildingBlocks.SANDBOX;
            base = under = pier = Mix.of(Blocks.CUT_SANDSTONE);
            body = fill = rock = Mix.of(Blocks.SMOOTH_SANDSTONE);
            course = frieze = Mix.of(Blocks.CHISELED_SANDSTONE);
            floor = (x, y, z, seed, depth) -> (Math.floorMod(x, 4) == 0 || Math.floorMod(z, 4) == 0 ? Blocks.CUT_SANDSTONE : BuildingBlocks.PANEL_SAND.get()).defaultBlockState();
            border = Mix.of(Blocks.CUT_SANDSTONE);
            dark = rim = Mix.of(Blocks.STRIPPED_ACACIA_WOOD);
            ceiling = roof = Mix.of(Blocks.SMOOTH_SANDSTONE);
            deck = Mix.of(Blocks.CUT_SANDSTONE);
            deckRim = Mix.of(BuildingBlocks.HAZARD_STRIPE.get());
            light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
            beam = shaft = jamb = Blocks.STRIPPED_ACACIA_WOOD.defaultBlockState();
            foot = head = frame = stand = Blocks.CHISELED_SANDSTONE.defaultBlockState();
            step = stair = Blocks.SMOOTH_SANDSTONE_STAIRS;
            slab = Blocks.SMOOTH_SANDSTONE_SLAB;
        }
    };

    private final Site site;
    private final Sculpt s;

    private Pyramid(Site site, Sculpt s) {
        this.site = site;
        this.s = s;
    }

    /** Takes 26 blocks round its middle, four more to the north under the sand, 24 down and 27 up. The door faces west. */
    public static void build(Site site, Sculpt s) {
        Look before = s.look;
        float depth = s.depth;
        s.look = STONE;
        s.depth = 0;
        Pyramid pyramid = new Pyramid(site, s);
        pyramid.shell();
        pyramid.below();
        pyramid.gallery();
        pyramid.cellar();
        pyramid.chamber();
        pyramid.entrance();
        for (KeyGate gate : GATES) pyramid.dress(gate);
        pyramid.rules();
        s.look = before;
        s.depth = depth;
    }

    // ---- Outside --------------------------------------------------------------------------------------------

    /** Four steps, turned out of a mould: each has a rim and a row of studs. */
    private void shell() {
        s.box(X - 26, U - 3, Z - 26, X + 26, F - 1, Z + 26, Mix.of(Blocks.SANDSTONE));
        s.box(X - 2, U - 12, Z - 33, X + 27, F - 3, Z - 27, Mix.of(Blocks.SANDSTONE));
        int[] half = {26, 20, 14, 8}, from = {F, F + 8, F + 15, F + 21}, to = {F + 7, F + 14, F + 20, F + 26};
        for (int i = 0; i < 4; i++) {
            int r = half[i], y0 = from[i], y1 = to[i];
            s.box(X - r, y0, Z - r, X + r, y1, Z + r, (bx, y, bz, seed, depth) -> {
                boolean edge = Math.abs(bx - X) == r || Math.abs(bz - Z) == r;
                int along = Math.abs(bx - X) == r ? bz : bx;
                if (edge && y == y1) return Blocks.CUT_RED_SANDSTONE.defaultBlockState();
                if (edge && y >= y0 + 2 && y <= y0 + 3 && Math.floorMod(along, 6) < 2) return Blocks.CUT_SANDSTONE.defaultBlockState();
                return (y == y0 ? Blocks.CUT_SANDSTONE : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
            });
        }
        // A handprint's worth of sand against its east side and its corners.
        for (int bx = X - 29; bx <= X + 29; bx++) for (int bz = Z - 29; bz <= Z + 29; bz++) {
            int out = Math.max(Math.abs(bx - X), Math.abs(bz - Z)) - 26;
            if (out < 1 || bx < X - 18) continue;
            int high = (int) Math.round((bx - X) / 12.0 + Math.min(Math.abs(bx - X), Math.abs(bz - Z)) / 9.0 - out * 0.9);
            for (int h = 0; h < high; h++) s.set(bx, F + h, bz, h == high - 1 ? Blocks.SAND : Blocks.SANDSTONE);
        }
        // Its flag.
        s.box(X, F + 27, Z, X, F + 33, Z, Blocks.STRIPPED_ACACIA_WOOD);
        s.box(X + 1, F + 31, Z, X + 4, F + 33, Z, Blocks.ORANGE_WOOL);
    }

    // ---- Below ----------------------------------------------------------------------------------------------

    /** Of a room in the grid: eleven by eleven, with walls of two between them. */
    private static int gx(int column) {
        return X - 25 + 13 * column;
    }

    private static int gz(int row) {
        return Z - 25 + 13 * row;
    }

    private void room(int x0, int z0, int x1, int z1, int feet, int high) {
        s.box(x0, feet - 1, z0, x1, feet - 1, z1, s.look.floor);
        s.clear(x0, feet, z0, x1, feet + high - 1, z1);
        for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) {
            boolean ex = x < x0 || x > x1, ez = z < z0 || z > z1;
            if (ex == ez) continue;
            int along = ex ? z - z0 : x - x0;
            for (int h = 0; h < high; h++) {
                Block block = h == 0 ? Blocks.CUT_SANDSTONE : h == high - 1 ? along % 3 == 0 ? Blocks.YELLOW_TERRACOTTA : Blocks.BLUE_TERRACOTTA
                        : h == high - 2 && along % 5 == 2 ? Blocks.OCHRE_FROGLIGHT : Blocks.SMOOTH_SANDSTONE;
                s.set(x, feet + h, z, h == 2 && high > 5 ? BuildingBlocks.SANDBOX.along(ex ? Direction.Axis.Z : Direction.Axis.X) : block.defaultBlockState());
            }
        }
        // A painted night with stars that shine.
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean star = Math.floorMod(x * 7 + z * 11, 23) == 0;
            s.set(x, feet + high, z, star ? Blocks.OCHRE_FROGLIGHT : Math.floorMod(x + z, 9) == 0 ? Blocks.CYAN_TERRACOTTA : Blocks.BLUE_TERRACOTTA);
        }
        if (x1 - x0 < 8 || z1 - z0 < 8 || high > 6) return;
        for (int x : new int[] {x0, x1}) for (int z : new int[] {z0, z1}) {
            s.box(x, feet, z, x, feet + high - 2, z, Blocks.CUT_RED_SANDSTONE);
            s.set(x, feet + high - 1, z, Blocks.CHISELED_RED_SANDSTONE);
        }
        s.set(x1 - 1, feet, z1, Blocks.SMOOTH_SANDSTONE_SLAB);
        s.set(x1, feet, z1 - 1, Blocks.SAND);
        s.set(x0 + 1, feet, z0, Blocks.DECORATED_POT);
    }

    private void below() {
        room(gx(0), gz(0), gx(0) + 10, gz(0) + 10, U, 6);
        room(gx(0), gz(1), gx(0) + 10, gz(1) + 9, U, 6);
        // a, b, c, d and e of the five rooms.
        for (int[] at : new int[][] {{2, 2}, {2, 1}, {1, 1}, {3, 2}, {3, 1}}) room(gx(at[0]), gz(at[1]), gx(at[0]) + 10, gz(at[1]) + 10, U, 6);
        // The way that is always open, from b to e.
        s.clear(95, U, -58, 96, U + 3, -56);
        site.door("pyr_north", 88, U, -51, 90, U + 3, -50, BARS, true);
        site.door("pyr_west", 82, U, -58, 83, U + 3, -56, BARS, true);
        site.door("pyr_south", 101, U, -51, 103, U + 3, -50, BARS, true);
        site.door("pyr_east", 95, U, -45, 96, U + 3, -43, BARS, true);
        site.door("pyr_first", 63, U, -64, 65, U + 3, -63, BARS, true);
        s.clear(101, U, -64, 103, U + 4, -64);
        site.door(GREAT_GATE, 101, U, -63, 103, U + 4, -63, Blocks.CHISELED_RED_SANDSTONE.defaultBlockState(), true);
        for (int x = 100; x <= 104; x++) s.set(x, U + 5, -63, Blocks.GOLD_BLOCK);
        for (BlockPos lock : GREAT) lock(lock, Blocks.CHISELED_RED_SANDSTONE);
        for (BlockPos stand : STANDS) s.set(stand.getX(), stand.getY(), stand.getZ(), Blocks.CHISELED_SANDSTONE);
        // Puts every key back in the pocket.
        BlockPos bell = new BlockPos(93, U, -40);
        s.set(bell.getX(), bell.getY(), bell.getZ(), Blocks.CHISELED_SANDSTONE);
        s.set(bell.getX(), bell.getY() + 1, bell.getZ(), Blocks.BELL);
        site.interacts.add(new Site.Interact("pyr_reset", bell.above(), (live, player) -> Keys.of(live).reset()));
        s.text(91, U, -40, "killclaude.sign.pyramid_bell", 2);
    }

    private void lock(BlockPos at, Block colour) {
        s.set(at.getX(), at.getY() - 1, at.getZ(), colour);
        s.set(at.getX(), at.getY(), at.getZ(), EMPTY);
        s.set(at.getX(), at.getY() + 1, at.getZ(), colour);
    }

    /** The colour of a gate round its lock and over its opening. */
    private void dress(KeyGate gate) {
        for (BlockPos face : gate.faces()) lock(face, gate.colour());
        if (TRAPS.contains(gate.id())) return;
        for (BlockPos cell : site.doors.get(gate.id()).cells()) {
            BlockPos over = cell.above();
            if (!site.doors.get(gate.id()).cells().contains(over)) s.set(over.getX(), over.getY(), over.getZ(), gate.red() ? Blocks.RED_CONCRETE : gate.colour());
        }
    }

    // ---- The gallery ----------------------------------------------------------------------------------------

    private void gallery() {
        int z0 = gz(2), z1 = z0 + 10;
        room(58, z0, 81, z1, U, 6);
        // The gate from the north, and right behind it the one a fight shuts.
        s.clear(62, U, -51, 64, U + 3, -51);
        site.door("pyr_second", 62, U, -52, 64, U + 3, -52, BARS, true);
        site.door("pyr_gallery_in", 62, U, -50, 64, U + 3, -50, Blocks.CUT_RED_SANDSTONE.defaultBlockState(), false);
        site.door("pyr_gallery_out", 82, U, -45, 83, U + 3, -43, Blocks.CUT_RED_SANDSTONE.defaultBlockState(), true);
        room(58, -36, 64, -30, U, 5);
        room(75, -36, 81, -30, U, 5);
        room(66, -36, 68, -33, U, 4);
        room(71, -36, 73, -33, U, 4);
        s.set(STANDS.get(1).getX(), U, STANDS.get(1).getZ(), Blocks.CHISELED_SANDSTONE);
        site.door("pyr_niche_west", 60, U, -38, 62, U + 3, -37, RED_BARS, false);
        site.door("pyr_niche_east", 77, U, -38, 79, U + 3, -37, RED_BARS, false);
        site.door("pyr_niche_supply", 66, U, -38, 68, U + 2, -37, BARS, true);
        site.door("pyr_niche_key", 71, U, -38, 73, U + 2, -37, BARS, true);
        site.supply("pyr_niche", 67, U, -33, Direction.NORTH);
        for (int x : new int[] {66, 74}) s.box(x, U, -45, x, U + 1, -44, Blocks.CUT_SANDSTONE);
    }

    // ---- The cellar -----------------------------------------------------------------------------------------

    private void cellar() {
        room(84, -80, 107, -66, U, 6);
        for (int x : new int[] {88, 98}) {
            String id = x == 88 ? "pyr_trap_west" : "pyr_trap_east";
            s.clear(x, U - 10, -75, x + 4, U - 2, -71);
            for (int y : new int[] {U - 9, U - 5}) for (int[] at : new int[][] {{x - 1, -73}, {x + 5, -73}}) s.set(at[0], y, at[1], s.look.light);
            site.door(id, x, U - 1, -75, x + 4, U - 1, -71, Blocks.CUT_RED_SANDSTONE.defaultBlockState(), true);
            site.pits.add(box(x, U - 10, -75, x + 4, U - 6, -71));
        }
        for (String id : TRAPS) post(lock(id), U);
        site.door("pyr_cellar_out", 83, U, -74, 83, U + 3, -72, Blocks.CUT_RED_SANDSTONE.defaultBlockState(), true);
    }

    private void post(BlockPos lock, int feet) {
        s.box(lock.getX(), feet, lock.getZ(), lock.getX(), feet + 2, lock.getZ(), Blocks.CUT_SANDSTONE);
    }

    // ---- In the pyramid -------------------------------------------------------------------------------------

    private void chamber() {
        // Along the north side: up from the cellar, and a supply before the boss.
        room(66, -75, 90, -69, F, 6);
        s.flight(81, U, -72, Direction.WEST, 3, 14, s.look.stair, s.look.under);
        s.clear(82, U, -74, 82, U + 4, -72);
        site.supply("pyr_boss", 88, F, -74, Direction.SOUTH);

        room(66, -67, 100, -33, F, 13);
        Mix block = (x, y, z, seed, depth) -> (y == F + 7 ? Blocks.CUT_RED_SANDSTONE : y == F ? Blocks.CUT_SANDSTONE : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
        s.box(66, F, -67, 75, F + 7, -58, block);
        s.box(91, F, -42, 100, F + 7, -33, block);
        s.clear(69, F, -64, 75, F + 2, -62);
        s.clear(69, F, -64, 71, F + 2, -58);
        s.clear(91, F, -38, 97, F + 2, -36);
        s.clear(95, F, -42, 97, F + 2, -36);
        site.door("pyr_tunnel_0", 75, F, -64, 75, F + 2, -62, BARS, true);
        site.door("pyr_tunnel_1", 69, F, -58, 71, F + 2, -58, BARS, true);
        site.door("pyr_tunnel_2", 91, F, -38, 91, F + 2, -36, BARS, true);
        site.door("pyr_tunnel_3", 95, F, -42, 97, F + 2, -42, BARS, true);
        for (String id : TUNNELS) post(lock(id), F);
        // Whose house this is.
        String[] cat = {"b.........b", "bb.......bb", "bpb.....bpb", "bbbbbbbbbbb", "bgggggggggb", "bgyygggyygb", "bgggggggggb", "bggggpggggb", ".bggpgpggb.", "..bbbbbbb.."};
        for (int row = 0; row < cat.length; row++) for (int i = 0; i < 11; i++) {
            Block paint = switch (cat[row].charAt(i)) {
                case 'b' -> Blocks.BLUE_CONCRETE;
                case 'g' -> Blocks.ORANGE_TERRACOTTA;
                case 'y' -> Blocks.OCHRE_FROGLIGHT;
                case 'p' -> Blocks.PINK_TERRACOTTA;
                default -> null;
            };
            if (paint != null) s.set(X - 5 + i, F + 11 - row, -32, paint);
        }
        Halls.gate(site, s, "pyr_chamber_in", 83, F, -68, Direction.NORTH, false);
        for (int bx : new int[] {76, 83, 90}) for (int bz : new int[] {-57, -50, -43}) s.set(bx, F + 13, bz, s.look.light);
        site.arrival("boss_" + ID, 83.5, F, -71.5, 180);

        // The wool, across from the way out.
        room(103, -54, 108, -46, F, 6);
        s.clear(102, F, -52, 102, F + 3, -48);
        site.door("pyr_wool", 101, F, -52, 101, F + 3, -48, Blocks.CHISELED_RED_SANDSTONE.defaultBlockState(), true);
        site.door("pyr_home", 65, F, -52, 65, F + 3, -48, Blocks.CHISELED_RED_SANDSTONE.defaultBlockState(), true);
        WoolStand.build(site, s, ID, 106, F, Z, Direction.WEST);
    }

    private void entrance() {
        room(58, -54, 64, -46, F, 6);
        site.door("pyr_home", 65, F, -52, 65, F + 3, -48, Blocks.CHISELED_RED_SANDSTONE.defaultBlockState(), true);
        s.clear(58, F, -55, 60, F + 4, -55);
        s.flight(60, U, -69, Direction.SOUTH, 3, 14, s.look.stair, s.look.under);
                Halls.gate(site, s, "gate_" + ID, 57, F, Z, Direction.WEST, true);
        s.clear(58, F, -52, 58, F + 3, -48);
        // Under a heap of sand, until somebody hits the spade.
        s.box(53, F - 1, -56, 56, F - 1, -44, Blocks.CUT_SANDSTONE);
        for (int side : new int[] {-1, 1}) {
            int near = Z + side * 4, far = Z + side * 7;
            s.box(54, F, Math.min(near, far), 56, F + 9, Math.max(near, far), (x, y, z, seed, depth) -> (y == F + 9 || y == F ? Blocks.CUT_RED_SANDSTONE : x == 54 && Math.abs(z - Z) == 5 && y > F + 1 && y < F + 8 ? y % 2 == 0 ? Blocks.ORANGE_WOOL : Blocks.BLUE_TERRACOTTA : Blocks.CUT_SANDSTONE).defaultBlockState());
            s.set(53, F + 4, Z + side * 5, s.look.light);
        }
        s.box(54, F + 5, -53, 56, F + 7, -47, (x, y, z, seed, depth) -> (y == F + 7 ? Blocks.CUT_RED_SANDSTONE : y == F + 6 && z % 2 == 0 ? Blocks.YELLOW_TERRACOTTA : Blocks.BLUE_TERRACOTTA).defaultBlockState());
        s.clear(53, F, -53, 56, F + 4, -47);
        site.door("pyr_sand", 54, F, -53, 55, F + 4, -47, Blocks.SAND.defaultBlockState(), true);
        s.box(52, F, -45, 52, F + 2, -45, Blocks.STRIPPED_ACACIA_WOOD);
        s.box(52, F, -46, 52, F, -44, Blocks.RED_CONCRETE);
        s.set(52, F + 3, -45, Blocks.RED_CONCRETE);
        for (int y = F; y <= F + 3; y++) site.interacts.add(new Site.Interact("pyr_dig_" + (y - F), new BlockPos(52, y, -45), (live, player) -> dig(live)));
        s.text(52, F, -47, "killclaude.sign.pyramid_dig", 3);
        site.slots.add(ID);
        site.arrival("gate_" + ID, 50.5, F, Z + 0.5, 90);
        site.arrival("in_" + ID, 62.5, F, Z + 0.5, -90);
        site.labels.put("gate_" + ID, new Vec3(52.8, F + 6, Z + 0.5));
        site.buildings.put(ID, new Site.Building(ID, List.of(box(56, U - 12, Z - 33, X + 27, F + 34, Z + 27)), box(55, F, Z - 2, 56, F + 2, Z + 2)));
    }

    private static int keysFound(LiveSite live) {
        int found = 0;
        for (int i = 0; i < STANDS.size(); i++) if (live.facts().has(ID, "key_" + i)) found++;
        return found;
    }

    private static void dig(LiveSite live) {
        if (live.facts().has(ID, "dug")) return;
        live.facts().mark(ID, "dug");
        live.openDoor("pyr_sand");
    }

    // ---- What happens ---------------------------------------------------------------------------------------

    private void rules() {
        site.hints(ID)
                .step("keys", live -> keysFound(live) < STANDS.size() && !live.facts().has(ID, "great"), live -> new Object[] {String.valueOf(keysFound(live))})
                .step("great", live -> !live.facts().has(ID, "great"))
                .step("boss", live -> !live.isCleared("pyr_chamber"))
                .step("wool", live -> true);
        List<Site.Spawn> niches = new ArrayList<>();
        for (int x : new int[] {60, 62, 77, 79}) for (int z : new int[] {-34, -31}) niches.add(ground(x, U, z));
        site.fights.add(new Site.Fight("pyr_gallery", box(60, U, -47, 80, U + 3, -40), List.of("pyr_gallery_in"), List.of("pyr_gallery_out"), niches, 14, 2, false, null, null).without(Tag.FLYING)
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHOOTER)).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.GROUND, Tag.SHOOTER)));

        List<Site.Spawn> cellar = new ArrayList<>();
        for (int x : new int[] {86, 90, 95, 100, 105}) for (int z : new int[] {-78, -67}) if (x != 95) cellar.add(ground(x, U, z));
        site.door("pyr_cellar_in", 101, U, -65, 103, U + 4, -65, Blocks.CUT_RED_SANDSTONE.defaultBlockState(), false);
        site.fights.add(new Site.Fight("pyr_cellar", box(86, U, -78, 105, U + 3, -68), List.of("pyr_cellar_in"), List.of("pyr_cellar_out"), cellar, 16, 3, false, null, null).without(Tag.FLYING)
                .wave(Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHIELDED)).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.HEAVY)));

        site.fights.add(new Site.Fight("pyr_chamber", box(77, F, -64, 90, F + 3, -36), List.of("pyr_chamber_in"), List.of("pyr_wool", "pyr_home"), List.of(ground(83, F, -50)), 0, 1, true, null,
                live -> live.run.say(Component.translatable("killclaude.boss.sphinx.free"))));
        site.bosses.put("pyr_chamber", new Site.Boss(EnemyEntities.SPHINX.id(), new Vec3(83.5, F, -44.5), (live, boss) -> ((SphinxEntity) boss).setArena(arena(live)),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.sphinx.round" + round)), player -> {}));

        AABB house = box(56, U - 12, Z - 33, X + 27, F + 14, Z + 27);
        site.onSetup.add(live -> {
            if (live.facts().has(ID, "dug")) live.openDoor("pyr_sand");
            Keys.start(live, house);
        });
        site.mapInsides.add(box(57, U - 1, Z - 32, X + 26, F + 14, Z + 26));
        site.camera("pyr_far", 36, F + 26, -12, X, F + 8, Z).camera("pyr_door", 40, F + 5, -44, 57, F + 4, -50).camera("pyr_hall", 63, F + 4, -47, 58, F, -56)
                .camera("pyr_one", 67, U + 4, -74, 64, U + 1, -64).camera("pyr_gallery", 80, U + 4, -48, 66, U + 1, -38).camera("pyr_a", 85, U + 4, -40, 90, U + 1, -50)
                .camera("pyr_b", 93, U + 4, -53, 85, U + 1, -57).camera("pyr_d", 106, U + 4, -40, 99, U + 1, -47).camera("pyr_e", 98, U + 4, -53, 103, U + 1, -63)
                .camera("pyr_cellar", 106, U + 5, -66, 90, U, -74).camera("pyr_up", 89, F + 3, -70, 70, F, -73).camera("pyr_chamber", 81, F + 9, -65, 84, F, -46)
                .camera("pyr_chamber_south", 68, F + 8, -36, 84, F, -54).camera("pyr_wool", 103.5, F + 3, -53, 107, F + 1, -49);
    }

    private static SphinxEntity.Arena arena(LiveSite live) {
        Vec3[] fronts = {new Vec3(79, F, -62.5), new Vec3(70.5, F, -54.5), new Vec3(88, F, -36.5), new Vec3(96.5, F, -45)};
        Vec3[] corners = {new Vec3(70.5, F, -62.5), new Vec3(96.5, F, -36.5)};
        return new SphinxEntity.Arena() {
            @Override
            public Vec3 middle() {
                return live.site.world(new Vec3(83.5, F, -49.5));
            }

            @Override
            public Vec3 front(int tunnel) {
                return live.site.world(fronts[tunnel]);
            }

            @Override
            public Vec3 corner(int tunnel) {
                return live.site.world(corners[tunnel / 2]);
            }

            @Override
            public boolean isOpen(int tunnel) {
                return Keys.of(live).isOpen(TUNNELS.get(tunnel));
            }

            @Override
            public Vec3 post(int tunnel) {
                return live.site.world(Vec3.atBottomCenterOf(lock(TUNNELS.get(tunnel)).below()));
            }

            @Override
            public Vec3 keepOut(Vec3 at, double margin) {
                Vec3 p = at.subtract(Vec3.atLowerCornerOf(live.site.origin));
                double x = Math.clamp(p.x, 66 + margin, 101 - margin), z = Math.clamp(p.z, -67 + margin, -32 - margin);
                // Out of the two blocks the tunnels run through, by the nearer side.
                double west = 76 + margin, north = -57 + margin, east = 91 - margin, south = -42 - margin;
                if (x < west && z < north) {
                    if (west - x < north - z) x = west;
                    else z = north;
                }
                if (x > east && z > south) {
                    if (x - east < z - south) x = east;
                    else z = south;
                }
                return live.site.world(new Vec3(x, p.y, z));
            }
        };
    }
}
