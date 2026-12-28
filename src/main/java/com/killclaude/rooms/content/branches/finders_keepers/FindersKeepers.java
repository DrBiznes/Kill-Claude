package com.killclaude.rooms.content.branches.finders_keepers;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Tag;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.building.Edges;
import com.killclaude.rooms.content.cache.SeaView;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Space;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Finders Keepers (docs/layers/cache/README.md §7c): Claude's lost-property office, whole (Rooms 1-6 + The Magpie).
 */
public final class FindersKeepers {
    private FindersKeepers() {}

    public static final String ID = "finders_keepers";
    public static final BlockPos ORIGIN = new BlockPos(1024, 112, -384);

    public static final Wings.Wing WING = new Wings.Wing(ID, FindersKeepers::build, EnemyEntities.MAGPIE.id(), Blocks.YELLOW_WOOL, 0xE6B830,
            "Claude's lost-property office. Evictors steal five golden things from a plinth and carry them to wall holes; hit them to make them drop it and walk over it to return it. One room has a turning floor with levers that reverse it. Before the boss: nine things on scales, one is brass and lighter, two weighings to find it. Boss: The Magpie, opened by letting it grab three golden things.");

    /**
     * Dark wood below, cream above, and in every bay a cabinet full of what people left somewhere. Fight floors stay plain: never teal, blue,
     * purple, red or gold on them.
     */
    private static class Office extends Look {
        private static final Block[] LOST = {Blocks.BARREL, Blocks.BARREL, Blocks.CHISELED_BOOKSHELF, Blocks.RED_WOOL, Blocks.DECORATED_POT, Blocks.BLUE_WOOL, Blocks.HAY_BLOCK, Blocks.YELLOW_WOOL, Blocks.NOTE_BLOCK,
                Blocks.CARVED_PUMPKIN, Blocks.GREEN_WOOL, Blocks.FLOWER_POT, Blocks.LANTERN, Blocks.TARGET, Blocks.WHITE_WOOL, Blocks.JUKEBOX};

        Office() {
            trim = BuildingBlocks.CACHE;
            base = course = border = Mix.of(Blocks.STRIPPED_DARK_OAK_WOOD);
            body = Mix.of(BuildingBlocks.PANEL_LIGHT.get());
            frieze = dark = cover = Mix.of(Blocks.DARK_OAK_PLANKS);
            floor = (x, y, z, seed, depth) -> (Math.floorMod(x, 6) == 3 || Math.floorMod(z, 6) == 3 ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.OAK_PLANKS).defaultBlockState();
            ceiling = Mix.of(Blocks.SPRUCE_PLANKS);
            roof = pier = under = fill = Mix.of(Blocks.DARK_OAK_PLANKS);
            rock = Mix.of(Blocks.STONE);
            rim = deckRim = Mix.of(BuildingBlocks.PANEL_BRASS.get());
            deck = Mix.of(Blocks.OAK_PLANKS);
            light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
            beam = shaft = jamb = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
            foot = head = stand = BuildingBlocks.PANEL_BRASS.get().defaultBlockState();
            frame = BuildingBlocks.TRIM_CACHE_CORNER.get().defaultBlockState();
            step = stair = Blocks.DARK_OAK_STAIRS;
            slab = Blocks.DARK_OAK_SLAB;
        }

        @Override
        public BlockState post(int bay, int v, int down) {
            return v % 6 == 3 && down > 1 ? light : shaft;
        }

        @Override
        public BlockState ceiling(int x, int y, int z, int fromMidX, int fromMidZ, long seed, float depth) {
            return Math.floorMod(fromMidX, 8) == 4 && Math.floorMod(fromMidZ, 8) == 4 ? light : super.ceiling(x, y, z, fromMidX, fromMidZ, seed, depth);
        }

        /** Two rows of pigeonholes, higher than a thief's hole is. */
        @Override
        protected @Nullable BlockState bay(Space.Cell c, int h, int floor) {
            double t = Math.abs(c.t());
            if (floor > 0 || t > 3.1 || h < 4 || h > 8) return null;
            if (c.layer() > 0) return Blocks.DARK_OAK_PLANKS.defaultBlockState();
            if (h % 2 == 0 || Math.round(t) % 2 == 1) return Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
            double r = roll(c, 5);
            if (r < 0.2) return Sculpt.AIR;
            BlockState thing = LOST[(int) (roll(c, 6) * LOST.length)].defaultBlockState();
            if (thing.hasProperty(BlockStateProperties.FACING)) return thing.setValue(BlockStateProperties.FACING, c.in());
            return thing.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? thing.setValue(BlockStateProperties.HORIZONTAL_FACING, c.in()) : thing;
        }
    }

    private static final Look OFFICE = new Office();

    /** Where the gold is kept: iron, brass, and drawers with a lock on each. */
    private static final Look STRONGROOM = new Office() {
        {
            base = body = frieze = ceiling = roof = Mix.of(BuildingBlocks.HULL_PLATE.get());
            border = Mix.of(BuildingBlocks.HULL_PLATE.get());
            floor = (x, y, z, seed, depth) -> {
                double r = Math.hypot(x - VAULT.getX(), z - VAULT.getZ());
                return (Math.abs(r - 8) < 0.6 || Math.abs(r - 15) < 0.6 ? BuildingBlocks.HULL_PLATE.get() : Blocks.POLISHED_ANDESITE).defaultBlockState();
            };
            beam = shaft = jamb = BuildingBlocks.PANEL_BRASS.get().defaultBlockState();
            foot = head = BuildingBlocks.HULL_PLATE.get().defaultBlockState();
        }

        @Override
        protected @Nullable BlockState bay(Space.Cell c, int h, int floor) {
            if (floor > 0 || Math.abs(c.t()) > c.half() - 1.4 || h < 4 || h > 8) return null;
            return c.layer() > 0 ? null : h == 6 ? BuildingBlocks.PANEL_BRASS.get().defaultBlockState() : BuildingBlocks.TRIM_CACHE_CORNER.get().defaultBlockState();
        }
    };

    private static final BlockPos VAULT = new BlockPos(0, 1, 205);

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0x4C4F5354L);
        site.mapInside = true;
        site.biome = Biomes.WARM_OCEAN;
        Sculpt s = site.sculpt;
        s.look = OFFICE;

        Halls.lobby(site, s, 0, 0, 1, Direction.SOUTH, null);
        counter(site, s);
        shelves(site, s);
        cloakroom(site, s);
        turntable(site, s);
        scales(site, s);
        vault(site, s);
        s.look = OFFICE;
        Halls.woolRoom(site, s, ID, 0, 236, 1, Direction.NORTH);

        // Corridors carved after rooms so they open cleanly through the walls.
        Halls.corridor(s, 0, 9, 0, 18, 1);
        Halls.corridor(s, 0, 44, 0, 54, 1);
        Halls.corridor(s, 0, 88, 0, 96, 1);
        Halls.corridor(s, 0, 112, 0, 120, 1);
        Halls.corridor(s, 0, 152, 0, 160, 1);
        Halls.corridor(s, 0, 176, 0, 186, 1);
        Halls.corridor(s, 0, 224, 0, 228, 1);

        // Gates.
        gate(site, s, "counter_out", 47, true);
        gate(site, s, "shelves_in", 51, false);
        gate(site, s, "shelves_out", 91, true);
        gate(site, s, "turntable_in", 116, false);
        gate(site, s, "turntable_out", 156, true);
        gate(site, s, "scales_out", 178, true);
        gate(site, s, "boss_in", 182, false);
        gate(site, s, "boss_out", 226, true);

        // Corridor lighting and arrivals.
        for (int lz : new int[] {13, 49, 92, 116, 156, 180, 226}) s.set(0, 6, lz, OFFICE.light);
        site.arrival("shelves", 0.5, 1, 49.0, 0);
        site.arrival("turntable", 0.5, 1, 116.0, 0);
        site.arrival("boss", 0.5, 1, 180.0, 0);

        // Cameras for levelViews.
        site.camera("lobby", -6, 6, 2, 4, 2, 9)
                .camera("counter", -8, 7, 20, 2, 3, 36)
                .camera("shelves", -4, 9, 56, 3, 5, 80)
                .camera("shelves_low", 0, 3, 74, 6, 5, 89)
                .camera("cloakroom", -3, 6, 97, 3, 2, 106)
                .camera("turntable", -10, 9, 124, 2, 3, 138)
                .camera("scales", 4, 6, 161, -4, 2, 171)
                .camera("vault", -8, 7, 192, 3, 4, 210)
                .camera("wool", 6, 5, 230, -2, 2, 238);
        return site;
    }

    private static void gate(Site site, Sculpt s, String id, int z, boolean shut) {
        Halls.gate(site, s, id, 0, 1, z, Direction.SOUTH, shut);
    }

    // ---- Room 1: The Counter (x -12..12, z 18..44, floor y 1) -----------------------------------

    private static void counter(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-12, 1, 18, 12, 11, 44, 2), null, 1, Space.Bays.STRAIGHT);
        // Seal rounded ceiling corners so no diagonal sunlight pinholes leak onto the floor.
        s.box(-14, 13, 16, 14, 13, 46, Blocks.DARK_OAK_PLANKS);
        // The post comes in through brass pipes, one for each side.
        for (int side : new int[] {-1, 1}) Halls.pipe(s, new Vec3(side * 7.5, 10.4, 17), new Vec3(side * 7.5, 10.4, 45), 0.7);

        // Central low dark treasure plinth at (0, 1, 31).
        plinth(s, 0, 1, 31);

        // Lost-property reception counter in the north-west so the room reads as "The Counter"
        // while keeping both west and east thief-hole lanes wide open.
        s.box(-9, 1, 22, -4, 1, 22, Blocks.DARK_OAK_PLANKS);
        s.box(-9, 2, 22, -4, 2, 22, Sculpt.slab(Blocks.OAK_SLAB, false));
        s.set(-9, 1, 22, Blocks.STRIPPED_DARK_OAK_WOOD);
        s.set(-4, 1, 22, Blocks.STRIPPED_DARK_OAK_WOOD);

        // Two opposite wall holes at west (-12, 1, 31) and east (12, 1, 31), each with a glowing lamp overhead.
        thiefHole(s, -12, 1, 31, Direction.WEST);
        thiefHole(s, 12, 1, 31, Direction.EAST);

        // Fight: 4 Tokens in between, plus one Evictor thief from each opposite hole. Gate counter_out opens on clear.
        site.fights.add(new Site.Fight("counter", box(-11, 1, 19, 11, 6, 43), List.of(), List.of("counter_out"),
                List.of(ground(-5, 1, 28), ground(5, 1, 28), ground(-5, 1, 34), ground(5, 1, 34)),
                4, 1, false, null, live -> TreasureHeist.onRoomClear(live, "counter"))
                .only("token"));

        TreasureHeist.Hole westHole = new TreasureHeist.Hole("west", new BlockPos(-12, 1, 31), new BlockPos(-11, 1, 31), null);
        TreasureHeist.Hole eastHole = new TreasureHeist.Hole("east", new BlockPos(12, 1, 31), new BlockPos(11, 1, 31), null);
        TreasureHeist.attach(site, new TreasureHeist.Plan("counter", box(-12, 1, 18, 12, 10, 44), new BlockPos(0, 1, 31),
                List.of(westHole, eastHole), true));
    }

    // ---- Room 2: Shelves A to F (x -16..16, z 54..88, floor y 1) --------------------------------

    private static void shelves(Site site, Sculpt s) {
        // A long hall under a round roof, and at its far end the sea.
        Space.build(s, Sdf.slabRound(-16, 1, 54, 16, 16, 88, 1), Space.barrel(-16, 16, 10, 5.6, true), 1, Space.Bays.STRAIGHT);
        for (int side : new int[] {-1, 1}) SeaView.window(s, side * 10, 6, 89, Direction.SOUTH, 3, 2, 5, 12);

        // Central low dark treasure plinth at (0, 1, 71).
        plinth(s, 0, 1, 71);

        // Six shelf blocks (A, B, C on the west; D, E, F on the east) with aisle-facing wall signs.
        shelfRow(site, s, "A", -12, -6, 59, true);
        shelfRow(site, s, "B", -12, -6, 65, true);
        shelfRow(site, s, "C", -12, -6, 77, true);
        shelfRow(site, s, "D", 6, 12, 59, false);
        shelfRow(site, s, "E", 6, 12, 65, false);
        shelfRow(site, s, "F", 6, 12, 77, false);

        // Two wall holes with glowing lamps above them: west (-16, 1, 71) and east (16, 1, 71).
        thiefHole(s, -16, 1, 71, Direction.WEST);
        thiefHole(s, 16, 1, 71, Direction.EAST);

        // Tippable shelf beside the west hole: stands at (-15, 1..4, 68..69) with lever at (-14, 2, 69).
        tippableShelf(site, s, "west", -15, -14, -16, Direction.EAST);
        // Tippable shelf beside the east hole: stands at (15, 1..4, 68..69) with lever at (14, 2, 69).
        tippableShelf(site, s, "east", 15, 14, 16, Direction.WEST);

        // Two waves of enemies (Token, Pop-up, Speculator, Captcha via Asks) + Evictor thieves from unblocked holes.
        site.fights.add(new Site.Fight("shelves", box(-15, 1, 55, 15, 6, 87), List.of("shelves_in"), List.of("shelves_out"),
                List.of(ground(-8, 1, 62), ground(8, 1, 62), ground(-8, 1, 82), ground(8, 1, 82), ground(0, 1, 83),
                        ground(-14, 1, 62), ground(14, 1, 62), Site.air(-6, 7, 71), Site.air(6, 7, 71)),
                6, 2, false, null, live -> TreasureHeist.onRoomClear(live, "shelves"))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.FLYING, Tag.BURSTER))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHOOTER), Asks.one(Tag.GROUND, Tag.SHIELDED)));

        site.supply("shelves", 14, 1, 85, Direction.WEST);

        TreasureHeist.Hole westHole = new TreasureHeist.Hole("west", new BlockPos(-16, 1, 71), new BlockPos(-15, 1, 71), "shelf_west");
        TreasureHeist.Hole eastHole = new TreasureHeist.Hole("east", new BlockPos(16, 1, 71), new BlockPos(15, 1, 71), "shelf_east");
        TreasureHeist.attach(site, new TreasureHeist.Plan("shelves", box(-16, 1, 54, 16, 11, 88), new BlockPos(0, 1, 71),
                List.of(westHole, eastHole), false));
    }

    // ---- Room 3: The Cloakroom (x -10..10, z 96..112, breather + supplies) ----------------------

    private static void cloakroom(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-10, 1, 96, 10, 9, 112, 2), null, 1, Space.Bays.STRAIGHT);
        s.box(-12, 11, 94, 12, 11, 114, Blocks.DARK_OAK_PLANKS);
        // Two rows of coats nobody came back for, and a trunk under every other one.
        Block[] coats = {Blocks.RED_BANNER, Blocks.LIGHT_GRAY_BANNER, Blocks.GREEN_BANNER, Blocks.YELLOW_BANNER, Blocks.BROWN_BANNER, Blocks.CYAN_BANNER, Blocks.ORANGE_BANNER};
        for (int side : new int[] {-1, 1}) {
            for (int z = 98; z <= 110; z++) s.set(side * 7, 4, z, BuildingBlocks.PANEL_BRASS.get());
            for (int z = 98; z <= 110; z += 2) s.set(side * 7, 1, z, coats[Math.floorMod(z / 2 + side, coats.length)].defaultBlockState().setValue(BlockStateProperties.ROTATION_16, side < 0 ? 12 : 4));
            for (int z = 97; z <= 111; z += 14) s.box(side * 7, 1, z, side * 7, 4, z, Blocks.STRIPPED_DARK_OAK_WOOD);
            for (int z = 99; z <= 109; z += 5) s.set(side * 9, 1, z, Blocks.BARREL);
        }
        site.supply("cloakroom", -6, 1, 104, Direction.EAST);
    }

    // ---- Room 4: The Turntable (x -16..16, z 120..152, 4 holes, 2 waves) ------------------------

    private static void turntable(Site site, Sculpt s) {
        // Eight sides and a round roof, because the floor turns.
        Space.build(s, Sdf.slabRound(-16, 1, 120, 16, 17, 152, 8), Space.dome(0.5, 136.5, 21, 10, 7), 1, Space.Bays.STRAIGHT);

        Turntable.build(site, s, new BlockPos(0, 1, 136));
        plinth(s, 0, 1, 136);

        // Four wall holes (two west, two east).
        thiefHole(s, -16, 1, 130, Direction.WEST);
        thiefHole(s, -16, 1, 142, Direction.WEST);
        thiefHole(s, 16, 1, 130, Direction.EAST);
        thiefHole(s, 16, 1, 142, Direction.EAST);

        site.fights.add(new Site.Fight("turntable", box(-15, 1, 121, 15, 6, 151), List.of("turntable_in"), List.of("turntable_out"),
                List.of(ground(-8, 1, 126), ground(8, 1, 126), ground(-8, 1, 146), ground(8, 1, 146),
                        ground(0, 1, 148), ground(-12, 1, 136), ground(12, 1, 136),
                        Site.air(-6, 7, 136), Site.air(6, 7, 136)),
                7, 2, false, null, live -> TreasureHeist.onRoomClear(live, "turntable"))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHOOTER))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.FLYING, Tag.BURSTER)));

        List<TreasureHeist.Hole> holes = List.of(
                new TreasureHeist.Hole("nw", new BlockPos(-16, 1, 130), new BlockPos(-15, 1, 130), null),
                new TreasureHeist.Hole("sw", new BlockPos(-16, 1, 142), new BlockPos(-15, 1, 142), null),
                new TreasureHeist.Hole("ne", new BlockPos(16, 1, 130), new BlockPos(15, 1, 130), null),
                new TreasureHeist.Hole("se", new BlockPos(16, 1, 142), new BlockPos(15, 1, 142), null));
        TreasureHeist.attach(site, new TreasureHeist.Plan("turntable", box(-16, 1, 120, 16, 12, 152), new BlockPos(0, 1, 136), holes, false));
    }

    // ---- Room 5: The Scales (x -10..10, z 160..176, puzzle + supplies) --------------------------

    private static void scales(Site site, Sculpt s) {
        s.look = STRONGROOM;
        Space.build(s, Sdf.slabRound(-10, 1, 160, 10, 12, 176, 1), Space.barrel(-10, 10, 7, 4.6, true), 1, Space.Bays.STRAIGHT);
        LostScales.build(site, s);
        site.supply("scales", -4, 1, 162, Direction.SOUTH);
    }

    // ---- Room 6: Boss — The Vault (round, 38 across, centre (0, 1, 205)) ------------------------

    private static void vault(Site site, Sculpt s) {
        int cz = VAULT.getZ(), r = 19;
        Space.build(s, Sdf.cylinder(0.5, cz + 0.5, r, 1, 19), Space.dome(0.5, cz + 0.5, r, 10, 8.5), 1, Space.Bays.round(0.5, cz + 0.5, 16));

        // Two thief holes for round 2 Evictors.
        thiefHole(s, -18, 1, cz, Direction.WEST);
        thiefHole(s, 18, 1, cz, Direction.EAST);

        site.fights.add(new Site.Fight("boss", box(-17, 1, cz - 17, 17, 10, cz + 17),
                List.of("boss_in"), List.of("boss_out"),
                List.of(ground(-10, 1, cz - 8), ground(10, 1, cz - 8), ground(-10, 1, cz + 8), ground(10, 1, cz + 8)),
                0, 1, true, null, null));

        MagpieArena.build(site, "boss", new Vec3(0.5, 1.0, cz + 0.5), 16.0,
                List.of(new BlockPos(-17, 1, cz), new BlockPos(17, 1, cz)));
    }

    // ---- Shared architectural helpers -----------------------------------------------------------

    /** A 3x3 low dark deepslate-slab plinth so Evictors easily reach the items and gold pops visually. */
    private static void plinth(Sculpt s, int cx, int feet, int cz) {
        s.box(cx - 1, feet - 1, cz - 1, cx + 1, feet - 1, cz + 1, BuildingBlocks.PANEL_DARK.get());
        Edges.border(s, BuildingBlocks.EDGE_STRIP_LIGHT.get(), cx - 2, feet, cz - 2, cx + 2, cz + 2);
        s.box(cx - 1, feet, cz - 1, cx + 1, feet, cz + 1, Sculpt.slab(Blocks.DEEPSLATE_TILE_SLAB, false));
    }

    /** A recessed dark wall hole (2 high, 3 wide mouth) framed in dark oak with a glowing lamp overhead. */
    private static void thiefHole(Sculpt s, int wallX, int feet, int cz, Direction intoWall) {
        int dx = intoWall.getStepX();
        // Frame jambs & lintel on the wall face.
        s.box(wallX, feet, cz - 2, wallX, feet + 3, cz - 2, Blocks.STRIPPED_DARK_OAK_WOOD);
        s.box(wallX, feet, cz + 2, wallX, feet + 3, cz + 2, Blocks.STRIPPED_DARK_OAK_WOOD);
        s.box(wallX, feet + 3, cz - 1, wallX, feet + 3, cz + 1, Blocks.STRIPPED_DARK_OAK_WOOD);
        // Glowing lamp right above the hole mouth.
        s.set(wallX, feet + 3, cz, Blocks.OCHRE_FROGLIGHT);
        // Dark recess 2 deep, sealed at the back so it never opens to the void.
        for (int d = 0; d <= 1; d++) {
            int x = wallX + dx * d;
            s.box(x, feet, cz - 1, x, feet + 1, cz + 1, Sculpt.AIR);
            s.box(x, feet - 1, cz - 1, x, feet - 1, cz + 1, Blocks.DARK_OAK_PLANKS);
            s.box(x, feet + 2, cz - 1, x, feet + 2, cz + 1, Blocks.DARK_OAK_PLANKS);
        }
        int backX = wallX + dx * 2;
        s.box(backX, feet - 1, cz - 2, backX, feet + 3, cz + 2, Blocks.BLACK_CONCRETE);
    }

    /** A dark oak lost-property shelf unit with bookshelves, barrels, and a wall sign on its aisle-facing end. */
    private static void shelfRow(Site site, Sculpt s, String letter, int x0, int x1, int z0, boolean signOnEast) {
        s.box(x0, 1, z0, x1, 4, z0 + 1, Blocks.DARK_OAK_PLANKS);
        for (int x = x0 + 1; x <= x1 - 1; x++) {
            s.set(x, 2, z0, Blocks.BOOKSHELF);
            s.set(x, 2, z0 + 1, Blocks.BOOKSHELF);
            s.set(x, 3, z0, (x & 1) == 0 ? Blocks.BARREL : Blocks.BOOKSHELF);
            s.set(x, 3, z0 + 1, (x & 1) == 0 ? Blocks.BOOKSHELF : Blocks.BARREL);
        }
        s.box(x0, 4, z0, x1, 4, z0 + 1, Sculpt.slab(Blocks.DARK_OAK_SLAB, false));

        int signX = signOnEast ? x1 + 1 : x0 - 1;
        Direction signFace = signOnEast ? Direction.EAST : Direction.WEST;
        BlockPos signPos = new BlockPos(signX, 3, z0);
        s.set(signPos.getX(), signPos.getY(), signPos.getZ(),
                Blocks.DARK_OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, signFace));
        site.onSetup.add(live -> {
            if (live.level.getBlockEntity(live.site.world(signPos)) instanceof SignBlockEntity sign) {
                sign.setText(new SignText()
                        .setMessage(1, Component.literal(letter))
                        .setColor(DyeColor.WHITE)
                        .setHasGlowingText(true), true);
                sign.setWaxed(true);
            }
        });
    }

    /**
     * An upright shelf standing beside a wall hole, with a lever to tip it over and block the hole.
     * Tipping one shelf automatically lifts the other so at most one hole is shut at a time.
     *
     * @param shelfX x of the upright shelf (1 block inside the wall)
     * @param leverX x of the interactive lever facing into the room
     * @param wallX  x of the wall hole mouth
     * @param leverFace direction the lever faces into the room
     */
    private static void tippableShelf(Site site, Sculpt s, String side, int shelfX, int leverX, int wallX, Direction leverFace) {
        // Upright shelf at z = 68..69, y = 1..4.
        s.box(shelfX, 1, 68, shelfX, 4, 69, Blocks.DARK_OAK_PLANKS);
        s.set(shelfX, 2, 68, Blocks.BOOKSHELF);
        s.set(shelfX, 3, 69, Blocks.BARREL);
        BlockState lever = Blocks.LEVER.defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, leverFace);
        s.set(leverX, 2, 69, lever);

        site.interacts.add(new Site.Interact("tip_" + side, new BlockPos(leverX, 2, 69),
                (live, player) -> TreasureHeist.tipShelf(live, "shelves", side, player)));

        int minX = Math.min(shelfX, wallX), maxX = Math.max(shelfX, wallX);
        site.stage("shelf_" + side, o -> {
            // Clear upright shelf and lever.
            o.box(shelfX, 1, 68, shelfX, 4, 69, Sculpt.AIR);
            o.set(leverX, 2, 69, Sculpt.AIR);
            // Fallen shelf blocks seal the hole mouth (z = 70..72, y = 1..2).
            o.box(minX, 1, 70, maxX, 2, 72, Blocks.DARK_OAK_PLANKS);
            o.set(shelfX, 2, 71, Blocks.BOOKSHELF);
            // Turn off the hole's glowing lamp so players see at a glance it is blocked.
            o.set(wallX, 4, 71, Blocks.DARK_OAK_PLANKS);
        });
    }
}
