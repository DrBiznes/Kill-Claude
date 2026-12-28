package com.killclaude.rooms.content.branches.finders_keepers;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Tag;
import com.killclaude.layout.Wings;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Finders Keepers (docs/layers/cache/README.md §7c): Claude's lost-property office, whole (Rooms 1-6 + The Magpie).
 */
public final class FindersKeepers {
    private FindersKeepers() {}

    public static final String ID = "finders_keepers";
    public static final BlockPos ORIGIN = new BlockPos(1024, 112, -384);

    public static final Wings.Wing WING = new Wings.Wing(ID, FindersKeepers::build, EnemyEntities.MAGPIE.id(), Blocks.GOLD_BLOCK, 0xE6B830,
            "Claude's lost-property office. Evictors steal five golden things from a plinth and carry them to wall holes; hit them to make them drop it and walk over it to return it. Boss: The Magpie, opened by letting it grab three golden things.");

    /** Plain lost-property office palette: dark oak trim/shelves, stone walls, oak plank & smooth stone fight floors. Never teal, blue, purple, red, or gold on fight floors. */
    private static final Look OFFICE = new Look() {
        {
            base = Mix.of(Blocks.POLISHED_ANDESITE);
            body = Mix.of(Blocks.SMOOTH_STONE);
            course = frieze = Mix.of(Blocks.STONE_BRICKS);
            floor = (x, y, z, seed, depth) -> {
                int mx = Math.floorMod(x, 6), mz = Math.floorMod(z, 6);
                if ((mx == 0 && mz == 0) || (mx == 3 && mz == 3)) return com.killclaude.rooms.building.BuildingBlocks.INSET_LIGHT.get().defaultBlockState();
                return (mx == 0 || mz == 0 ? Blocks.SMOOTH_STONE : Blocks.OAK_PLANKS).defaultBlockState();
            };
            border = Mix.of(Blocks.POLISHED_ANDESITE);
            dark = Mix.of(Blocks.DARK_OAK_PLANKS);
            ceiling = Mix.of(Blocks.SMOOTH_STONE);
            roof = Mix.of(Blocks.STONE_BRICKS);
            cover = Mix.of(Blocks.DARK_OAK_PLANKS);
            pier = under = fill = Mix.of(Blocks.STONE_BRICKS);
            rock = Mix.of(Blocks.STONE);
            rim = Mix.of(Blocks.POLISHED_ANDESITE);
            deck = Mix.of(Blocks.OAK_PLANKS);
            deckRim = Mix.of(Blocks.STRIPPED_DARK_OAK_WOOD);
            light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
            beam = shaft = jamb = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
            foot = head = frame = stand = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
            step = stair = Blocks.STONE_BRICK_STAIRS;
            slab = Blocks.STONE_BRICK_SLAB;
        }

        @Override
        public BlockState post(int bay, int v, int down) {
            return v % 6 == 3 && down > 1 ? light : shaft;
        }

        @Override
        public BlockState ceiling(int x, int y, int z, int fromMidX, int fromMidZ, long seed, float depth) {
            if (Math.floorMod(x, 6) == 0 && Math.floorMod(z, 6) == 0) return light;
            return super.ceiling(x, y, z, fromMidX, fromMidZ, seed, depth);
        }
    };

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
        gate(site, s, "boss_in", 181, false);
        gate(site, s, "boss_out", 226, true);

        // Corridor lighting and arrivals.
        for (int lz : new int[] {13, 49, 92, 116, 156, 181, 226}) s.set(0, 6, lz, OFFICE.light);
        site.arrival("shelves", 0.5, 1, 49.0, 0);
        site.arrival("turntable", 0.5, 1, 116.0, 0);
        site.arrival("boss", 0.5, 1, 179.0, 0);

        // Cameras for levelViews.
        site.camera("lobby", -6, 5, -4, 2, 2, 8)
                .camera("counter", -10, 8, 20, 2, 2, 33)
                .camera("counter_low", -6, 3, 21, 5, 2, 32)
                .camera("shelves", -13, 10, 56, 2, 2, 73)
                .camera("shelves_holes", 5, 5, 76, 15, 2, 70)
                .camera("shelves_low", 0, 3, 56, 0, 2, 74)
                .camera("turntable", -13, 10, 122, 0, 2, 136)
                .camera("vault", -14, 12, 190, 0, 3, 205)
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
        s.box(-14, 13, 16, 14, 13, 46, Blocks.STONE_BRICKS);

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
        Space.build(s, Sdf.slabRound(-16, 1, 54, 16, 12, 88, 2), null, 1, Space.Bays.STRAIGHT);
        // Seal rounded ceiling corners so no diagonal sunlight pinholes leak onto the floor.
        s.box(-18, 14, 52, 18, 14, 90, Blocks.STONE_BRICKS);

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
                16, 2, false, null, live -> TreasureHeist.onRoomClear(live, "shelves"))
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
        s.box(-12, 11, 94, 12, 11, 114, Blocks.STONE_BRICKS);
        // Coat racks & storage barrels along the side walls.
        for (int z = 99; z <= 109; z += 3) {
            s.box(-9, 1, z, -9, 3, z, Blocks.DARK_OAK_FENCE);
            s.set(-9, 4, z, Blocks.LANTERN);
            s.set(9, 1, z, Blocks.BARREL);
            s.set(9, 2, z, Blocks.BOOKSHELF);
        }
        site.supply("cloakroom", -6, 1, 104, Direction.EAST);
    }

    // ---- Room 4: The Turntable (x -16..16, z 120..152, 4 holes, 2 waves) ------------------------

    private static void turntable(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-16, 1, 120, 16, 12, 152, 3), null, 1, Space.Bays.STRAIGHT);
        s.box(-18, 14, 118, 18, 14, 154, Blocks.STONE_BRICKS);

        // Circular turning-floor inlay around the central plinth at (0, 1, 136).
        for (int dx = -7; dx <= 7; dx++) for (int dz = -7; dz <= 7; dz++) {
            double d = Math.hypot(dx, dz);
            if (d <= 7.2 && d >= 2.2) {
                s.set(dx, 0, 136 + dz, d > 6.2 ? Blocks.WAXED_CUT_COPPER : Blocks.DARK_OAK_PLANKS);
            }
        }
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
                18, 2, false, null, live -> TreasureHeist.onRoomClear(live, "turntable"))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.GROUND, Tag.SHOOTER))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHIELDED), Asks.two(Tag.FLYING, Tag.BURSTER)));

        List<TreasureHeist.Hole> holes = List.of(
                new TreasureHeist.Hole("nw", new BlockPos(-16, 1, 130), new BlockPos(-15, 1, 130), null),
                new TreasureHeist.Hole("sw", new BlockPos(-16, 1, 142), new BlockPos(-15, 1, 142), null),
                new TreasureHeist.Hole("ne", new BlockPos(16, 1, 130), new BlockPos(15, 1, 130), null),
                new TreasureHeist.Hole("se", new BlockPos(16, 1, 142), new BlockPos(15, 1, 142), null));
        TreasureHeist.attach(site, new TreasureHeist.Plan("turntable", box(-16, 1, 120, 16, 12, 152), new BlockPos(0, 1, 136), holes, false));
    }

    // ---- Room 5: The Scales (x -10..10, z 160..176, gather + supplies) --------------------------

    private static void scales(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-10, 1, 160, 10, 9, 176, 2), null, 1, Space.Bays.STRAIGHT);
        s.box(-12, 11, 158, 12, 11, 178, Blocks.STONE_BRICKS);
        // Decorative balance scale monument on the west side.
        s.box(-7, 1, 168, -7, 5, 168, Blocks.WAXED_CUT_COPPER);
        s.box(-7, 5, 165, -7, 5, 171, Blocks.WAXED_COPPER_BLOCK);
        s.set(-7, 4, 165, Blocks.CHAIN);
        s.set(-7, 3, 165, Blocks.GOLD_BLOCK);
        s.set(-7, 4, 171, Blocks.CHAIN);
        s.set(-7, 3, 171, Blocks.DEEPSLATE_BRICKS);
        site.supply("scales", 7, 1, 168, Direction.WEST);
    }

    // ---- Room 6: Boss — The Vault (round, 38 across, centre (0, 1, 205)) ------------------------

    private static void vault(Site site, Sculpt s) {
        int cz = 205, r = 19;
        Space.build(s, Sdf.cylinder(0.5, cz + 0.5, r, 1, 15), null, 1, Space.Bays.STRAIGHT);
        // Seal roof solid against pinholes.
        s.fill(Sdf.cylinder(0.5, cz + 0.5, r + 2, 16, 17), Mix.of(Blocks.STONE_BRICKS));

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
        s.box(cx - 1, feet - 1, cz - 1, cx + 1, feet - 1, cz + 1, Blocks.DEEPSLATE_TILES);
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
            s.box(x, feet - 1, cz - 1, x, feet - 1, cz + 1, Blocks.POLISHED_ANDESITE);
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
