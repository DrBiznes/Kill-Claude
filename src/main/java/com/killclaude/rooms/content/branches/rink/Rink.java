package com.killclaude.rooms.content.branches.rink;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Props;
import com.killclaude.rooms.style.Space;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Rink (docs/layers/cold_storage/README.md §4c): full 6-room ice hall branch + wool room.
 *
 * <ol>
 *   <li><b>Skate hire</b> (safe): two gates, two round plates — straight lane + corner bank shot.</li>
 *   <li><b>Practice ice</b> (first fight): Tokens in rows like pins, two curling stones.</li>
 *   <li><b>Bumpers</b> (fight): bumper posts in the ice that ricochet stones and sliding enemies, two waves.</li>
 *   <li><b>The changing room</b> (breather): supplies, benches, glass window looking ahead.</li>
 *   <li><b>Two halves</b> (fight): 5-wide pit across the middle ice with snow bridges on the flanks.</li>
 *   <li><b>Boss — The Goalkeeper</b>: 50x28 full rink with a garage-sized goal and two curling stones.</li>
 * </ol>
 */
public final class Rink {
    private Rink() {}

    static final int FEET = 1;

    // ---- Key local coordinates shared with RinkPlay and RinkGameTests ----------------------------
    static final BlockPos ROOM1_STONE = new BlockPos(0, FEET, 25);
    static final BlockPos ROOM1_PLATE = new BlockPos(0, FEET, 45);
    static final AABB ROOM1_PLATE_BOX = box(-2, FEET, 43, 2, FEET + 1, 47);
    static final BlockPos ROOM1_PLATE_2 = new BlockPos(7, FEET, 45);
    static final AABB ROOM1_PLATE_2_BOX = box(5, FEET, 43, 9, FEET + 1, 47);
    static final BlockPos ROOM1_RESET = new BlockPos(-11, FEET + 1, 25);

    static final BlockPos ROOM2_STONE_A = new BlockPos(-4, FEET, 72);
    static final BlockPos ROOM2_STONE_B = new BlockPos(4, FEET, 72);
    static final BlockPos ROOM2_RESET = new BlockPos(-15, FEET + 1, 68);
    static final BlockPos ROOM2_PINS_BTN = new BlockPos(15, FEET + 1, 68);

    /** Ten Token pin spots in four classic bowling-pin rows across the Practice ice. */
    static final List<BlockPos> ROOM2_PINS = List.of(
            new BlockPos(0, FEET, 79),
            new BlockPos(-2, FEET, 82), new BlockPos(2, FEET, 82),
            new BlockPos(-4, FEET, 85), new BlockPos(0, FEET, 85), new BlockPos(4, FEET, 85),
            new BlockPos(-6, FEET, 88), new BlockPos(-2, FEET, 88), new BlockPos(2, FEET, 88), new BlockPos(6, FEET, 88));

    public static Site build() {
        Site site = new Site(RinkTuning.LEVEL_ID, RinkTuning.ORIGIN, 0x214C01DL);
        site.biome = Biomes.ICE_SPIKES;
        site.mapInside = true;
        Sculpt s = site.sculpt;
        s.look = RinkLook.HALL;
        s.depth = 0.15f;

        Halls.lobby(site, s, 0, 0, FEET, Direction.SOUTH, null);
        lobbyBenches(s);
        skateHire(site, s);
        practiceIce(site, s);
        bumpers(site, s);
        changingRoom(site, s);
        twoHalves(site, s);
        bossRink(site, s);
        Halls.woolRoom(site, s, "rink", 0, 298, FEET, Direction.NORTH);

        // Passages and gates between spaces.
        Halls.corridor(s, 0, 9, 0, 19, FEET);
        Halls.corridor(s, 0, 53, 0, 65, FEET);
        Halls.gate(site, s, "skate_out", 0, FEET, 57, Direction.SOUTH, true);
        Halls.gate(site, s, "practice_in", 0, FEET, 61, Direction.SOUTH, false);

        Halls.corridor(s, 0, 101, 0, 111, FEET);
        Halls.gate(site, s, "practice_out", 0, FEET, 105, Direction.SOUTH, true);
        Halls.gate(site, s, "bumpers_in", 0, FEET, 108, Direction.SOUTH, false);

        Halls.corridor(s, 0, 149, 0, 159, FEET);
        Halls.gate(site, s, "bumpers_out", 0, FEET, 153, Direction.SOUTH, true);

        Halls.corridor(s, 0, 177, 0, 187, FEET);
        Halls.gate(site, s, "halves_in", 0, FEET, 182, Direction.SOUTH, false);

        Halls.corridor(s, 0, 223, 0, 233, FEET);
        Halls.gate(site, s, "halves_out", 0, FEET, 227, Direction.SOUTH, true);
        Halls.gate(site, s, "boss_in", 0, FEET, 230, Direction.SOUTH, false);

        Halls.corridor(s, 0, 281, 0, 290, FEET);
        Halls.gate(site, s, "boss_out", 0, FEET, 285, Direction.SOUTH, true);

        for (int[] m : new int[][] {
                {18, 0}, {54, 1}, {64, 0}, {102, 1}, {110, 0}, {150, 1},
                {158, 0}, {178, 1}, {186, 0}, {224, 1}, {232, 0}, {282, 1}}) {
            Halls.mouth(s, 0, FEET, m[0], m[1] == 0 ? Direction.SOUTH : Direction.NORTH);
        }

        site.hints(RinkTuning.LEVEL_ID)
                .step("plates", live -> !live.facts().has("plate", "r1_plate") || !live.facts().has("plate", "r1_plate_2"))
                .step("practice", live -> !live.isCleared("practice"))
                .step("bumpers", live -> !live.isCleared("bumpers"))
                .step("halves", live -> !live.isCleared("two_halves"))
                .step("boss", live -> !live.isCleared("goalkeeper"))
                .step("wool", live -> true);

        site.camera("lobby", -6, 5, -4, 1, 2, 8)
                .camera("hire_in", -8, 6, 20, 0, 1, 45)
                .camera("practice_in", -12, 8, 66, 1, 1, 90)
                .camera("bumpers", -12, 8, 114, 0, 1, 134)
                .camera("changing", -8, 5, 162, 0, 2, 174)
                .camera("halves", -12, 8, 190, 0, 1, 208)
                .camera("boss", -12, 10, 238, 0, 2, 276);
        return site;
    }

    private static void lobbyBenches(Sculpt s) {
        for (int side : new int[] {-7, 7}) {
            s.clear(side - 1, FEET, -1, side + 1, FEET + 2, 1);
            s.box(side - 1, FEET - 1, -1, side + 1, FEET - 1, 1, Blocks.SNOW_BLOCK);
            Direction face = side < 0 ? Direction.EAST : Direction.WEST;
            for (int z = -1; z <= 1; z++) s.set(side, FEET, z, Sculpt.stairs(Blocks.SPRUCE_STAIRS, face, false));
        }
    }

    /** Room 1: Skate hire (safe). Straight plate + corner-bounce plate, each respawning a curling stone. */
    private static void skateHire(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-11, FEET, 18, 11, 16, 54, 1);
        Space.build(s, hall, Space.gable(-11, 11, 9, 0.42), FEET, Space.Bays.STRAIGHT);
        trusses(s, 11, 10, 18, 54);

        s.box(-11, 0, 18, 11, 0, 54, Blocks.SNOW_BLOCK);
        s.box(-3, 0, 23, 9, 0, 49, Blocks.PACKED_ICE);
        s.box(-3, 0, 23, 3, 0, 23, Blocks.RED_TERRACOTTA);
        // West board along the main lane; east corner board to bank a stone onto plate 2.
        s.box(-4, FEET, 27, -4, FEET, 42, (bx, by, bz, seed, depth) -> (bz == 27 || bz == 42) ? Blocks.BRICKS.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState());
        s.box(4, FEET, 27, 4, FEET, 38, (bx, by, bz, seed, depth) -> (bz == 27 || bz == 38) ? Blocks.BRICKS.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState());
        // Far angled corner bumper at z = 50, x = 5..9 so banking a stone sends it onto plate 2.
        s.box(4, FEET, 50, 9, FEET, 50, Blocks.WHITE_CONCRETE);
        s.set(9, FEET, 49, Blocks.BRICKS);

        for (int z : new int[] {24, 32, 40, 48}) hangingLamp(s, 0, 11, z);
        for (int z : new int[] {28, 44}) Props.bench(s, -9, FEET, z, Direction.EAST, 3);

        roundPlate(site, s, "r1_plate", ROOM1_PLATE.getX(), FEET, ROOM1_PLATE.getZ(), ROOM1_PLATE_BOX);
        roundPlate(site, s, "r1_plate_2", ROOM1_PLATE_2.getX(), FEET, ROOM1_PLATE_2.getZ(), ROOM1_PLATE_2_BOX);
        curlingStone(site, s, "r1_stone", ROOM1_STONE.getX(), FEET, ROOM1_STONE.getZ());
        Halls.reset(site, s, "r1_", ROOM1_RESET.getX(), ROOM1_RESET.getY(), ROOM1_RESET.getZ(), Direction.EAST);

        site.arrival("room_1", 0.5, FEET, 20.5, 0);
    }

    /** Room 2: Practice ice (first fight). Tokens in rows like pins, two curling stones. */
    private static void practiceIce(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-15, FEET, 64, 15, 19, 102, 2);
        Space.build(s, hall, Space.gable(-15, 15, 10, 0.4), FEET, Space.Bays.STRAIGHT);
        trusses(s, 15, 11, 64, 102);

        s.box(-15, 0, 64, 15, 0, 102, Blocks.SNOW_BLOCK);
        s.box(-10, 0, 69, 10, 0, 97, Blocks.PACKED_ICE);
        rinkBoards(s, 68, 98, 10);

        for (int z : new int[] {71, 83, 95}) {
            hangingLamp(s, -6, 12, z);
            hangingLamp(s, 6, 12, z);
        }
        hangingLamp(s, 0, 14, 83);
        Props.bench(s, -13, FEET, 75, Direction.EAST, 3);
        Props.bench(s, -13, FEET, 91, Direction.EAST, 3);
        Props.bench(s, 13, FEET, 75, Direction.WEST, 3);
        Props.bench(s, 13, FEET, 91, Direction.WEST, 3);
        scoreboard(s, 0, 9, 102);

        curlingStone(site, s, "r2_stone_a", ROOM2_STONE_A.getX(), FEET, ROOM2_STONE_A.getZ());
        curlingStone(site, s, "r2_stone_b", ROOM2_STONE_B.getX(), FEET, ROOM2_STONE_B.getZ());
        Halls.reset(site, s, "r2_", ROOM2_RESET.getX(), ROOM2_RESET.getY(), ROOM2_RESET.getZ(), Direction.EAST);

        List<Site.Spawn> spawns = ROOM2_PINS.stream().map(p -> ground(p.getX(), p.getY(), p.getZ())).toList();
        site.fights.add(new Site.Fight("practice", box(-13, FEET, 68, 13, FEET + 6, 98),
                Halls.ids("practice_in"), Halls.ids("practice_out"), spawns, 5, 2, false, null, null).only("token"));

        site.supply("practice", 13, FEET, 66, Direction.WEST, SupplyKind.SUPPLY);
        site.arrival("room_2", 0.5, FEET, 66.5, 0);
    }

    /** Room 3: Bumpers (z 110..150). Posts in the ice that bounce stones and sliding enemies on; two waves. */
    private static void bumpers(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-15, FEET, 110, 15, 19, 150, 2);
        Space.build(s, hall, Space.gable(-15, 15, 10, 0.4), FEET, Space.Bays.STRAIGHT);
        trusses(s, 15, 11, 110, 150);

        s.box(-15, 0, 110, 15, 0, 150, Blocks.SNOW_BLOCK);
        s.box(-11, 0, 115, 11, 0, 145, Blocks.PACKED_ICE);
        rinkBoards(s, 114, 146, 11);

        // Five cushioned red-and-white bumper posts spaced across the ice sheet (leaving wide lanes round them).
        for (int[] post : new int[][] {{-5, 123}, {5, 123}, {0, 130}, {-6, 138}, {6, 138}}) {
            s.box(post[0], FEET, post[1], post[0] + 1, FEET + 2, post[1] + 1, Blocks.RED_TERRACOTTA);
            s.box(post[0], FEET + 1, post[1], post[0] + 1, FEET + 1, post[1] + 1, Blocks.WHITE_CONCRETE);
            s.set(post[0], FEET + 3, post[1], Blocks.LANTERN);
        }
        for (int z : new int[] {118, 130, 142}) {
            hangingLamp(s, -7, 12, z);
            hangingLamp(s, 7, 12, z);
        }
        curlingStone(site, s, "r3_stone_a", -5, FEET, 118);
        curlingStone(site, s, "r3_stone_b", 5, FEET, 118);

        List<Site.Spawn> spawns = List.of(
                ground(-8, FEET, 126), ground(8, FEET, 126),
                ground(-3, FEET, 134), ground(3, FEET, 134),
                ground(-8, FEET, 142), ground(8, FEET, 142),
                ground(0, FEET, 142), ground(0, FEET, 121));
        site.fights.add(new Site.Fight("bumpers", box(-13, FEET, 114, 13, FEET + 6, 146),
                Halls.ids("bumpers_in"), Halls.ids("bumpers_out"), spawns, 7, 2, false, null, null));
        site.arrival("room_3", 0.5, FEET, 112.5, 0);
    }

    /** Room 4: The changing room (z 158..178). Breather with supplies, benches, and lockers. */
    private static void changingRoom(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-11, FEET, 158, 11, 12, 178, 1);
        Space.build(s, hall, Space.gable(-11, 11, 8, 0.35), FEET, Space.Bays.STRAIGHT);

        s.box(-11, 0, 158, 11, 0, 178, Blocks.SPRUCE_PLANKS);
        for (int z : new int[] {163, 173}) {
            Props.bench(s, -8, FEET, z, Direction.EAST, 3);
            Props.bench(s, 8, FEET, z, Direction.WEST, 3);
            hangingLamp(s, 0, 9, z);
        }
        // Warm lockers along the side walls
        s.box(-11, FEET, 165, -11, FEET + 3, 171, Blocks.BARREL);
        s.box(11, FEET, 165, 11, FEET + 3, 171, Blocks.BARREL);
        site.supply("changing_supply", -5, FEET, 168, Direction.EAST, SupplyKind.SUPPLY);
        site.supply("changing_food", 5, FEET, 168, Direction.WEST, SupplyKind.SUPPLY);
        site.arrival("room_4", 0.5, FEET, 160.5, 0);
    }

    /**
     * Room 5: Two halves (z 186..224). A 5-wide pit across the middle ice (z 203..207, x -9..9)
     * with snow bridges on both flanks (x -13..-10 and x 10..13) so players cross cleanly while
     * sliding enemies drop into the pit.
     */
    private static void twoHalves(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-15, FEET, 186, 15, 19, 224, 2);
        Space.build(s, hall, Space.gable(-15, 15, 10, 0.4), FEET, Space.Bays.STRAIGHT);
        trusses(s, 15, 11, 186, 224);

        s.box(-15, 0, 186, 15, 0, 224, Blocks.SNOW_BLOCK);
        // Two clear ice halves: north half z 190..202, south half z 208..220
        s.box(-9, 0, 190, 9, 0, 202, Blocks.PACKED_ICE);
        s.box(-9, 0, 208, 9, 0, 220, Blocks.PACKED_ICE);

        // 5-wide open ice pit across the middle (x -9..9, z 203..207) over dark floor at y = -7
        s.box(-10, -8, 202, 10, -7, 208, Blocks.BLACK_CONCRETE);
        s.clear(-9, -6, 203, 9, 0, 207);
        site.pits.add(box(-9, -6, 203, 9, -2, 207));

        for (int z : new int[] {194, 205, 216}) {
            hangingLamp(s, -7, 12, z);
            hangingLamp(s, 7, 12, z);
        }
        curlingStone(site, s, "r5_stone_a", -4, FEET, 194);
        curlingStone(site, s, "r5_stone_b", 4, FEET, 194);

        List<Site.Spawn> spawns = List.of(
                ground(-6, FEET, 198), ground(6, FEET, 198),
                ground(-6, FEET, 211), ground(6, FEET, 211),
                ground(0, FEET, 215), ground(-8, FEET, 218),
                ground(8, FEET, 218), ground(0, FEET, 200));
        site.fights.add(new Site.Fight("two_halves", box(-13, FEET, 189, 13, FEET + 6, 221),
                Halls.ids("halves_in"), Halls.ids("halves_out"), spawns, 8, 2, false, null, null));
        site.arrival("room_5", 0.5, FEET, 188.5, 0);
    }

    /**
     * Room 6: Boss — The Goalkeeper (z 232..282, x -14..14, full 50x28 rink).
     * Snow walkways along the boards, clear pale ice in the middle, garage-sized red goal at z = 278
     * with a flashing goal lamp above it, and two curling stones always on the ice.
     */
    private static void bossRink(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-14, FEET, 232, 14, 20, 282, 2);
        Space.build(s, hall, Space.gable(-14, 14, 11, 0.38), FEET, Space.Bays.STRAIGHT);
        trusses(s, 14, 12, 232, 282);

        // Snow walkways along the boards, clear pale ice in the middle (never blue ice!)
        s.box(-14, 0, 232, 14, 0, 282, Blocks.SNOW_BLOCK);
        s.box(-11, 0, 237, 11, 0, 279, Blocks.PACKED_ICE);
        // Subtle red goal line across the ice in front of the net
        s.box(-11, 0, 276, 11, 0, 276, Blocks.RED_TERRACOTTA);

        // Garage-sized red goal frame at z = 278, width x = -7..7, height 6, iron bars net at back
        int gz = GoalkeeperArena.GOAL_Z;
        s.box(-7, FEET, gz, -7, FEET + 5, gz, Blocks.RED_CONCRETE);
        s.box(7, FEET, gz, 7, FEET + 5, gz, Blocks.RED_CONCRETE);
        s.box(-7, FEET + 5, gz, 7, FEET + 5, gz, Blocks.RED_CONCRETE);
        // Goal net ceiling and side netting (leaving z=280..282 clear at x=-2..2 for the exit corridor to the wool room)
        s.box(-7, FEET, gz + 1, -7, FEET + 4, gz + 2, Blocks.IRON_BARS);
        s.box(7, FEET, gz + 1, 7, FEET + 4, gz + 2, Blocks.IRON_BARS);
        s.box(-6, FEET + 5, gz + 1, 6, FEET + 5, gz + 2, Blocks.IRON_BARS);

        // Goal lamp above the crossbar (lights up warm ochre/red when scored on)
        s.box(-2, FEET + 6, gz, 2, FEET + 7, gz, Blocks.POLISHED_DEEPSLATE);
        s.box(-1, FEET + 6, gz, 1, FEET + 7, gz, Blocks.RED_STAINED_GLASS);
        site.stage("goal_lamp_lit", o -> o.box(-1, FEET + 6, gz, 1, FEET + 7, gz, Blocks.OCHRE_FROGLIGHT));

        for (int z : new int[] {240, 254, 268}) {
            hangingLamp(s, -7, 13, z);
            hangingLamp(s, 7, 13, z);
        }
        hangingLamp(s, 0, 15, 254);

        curlingStone(site, s, "boss_stone_a", GoalkeeperArena.STONE_A.getX(), FEET, GoalkeeperArena.STONE_A.getZ());
        curlingStone(site, s, "boss_stone_b", GoalkeeperArena.STONE_B.getX(), FEET, GoalkeeperArena.STONE_B.getZ());

        List<Site.Spawn> spawns = List.of(
                ground(-6, FEET, 264), ground(6, FEET, 264),
                ground(0, FEET, 268), ground(-8, FEET, 256), ground(8, FEET, 256));
        site.fights.add(new Site.Fight("goalkeeper", box(-12, FEET, 236, 12, FEET + 8, 277),
                Halls.ids("boss_in"), Halls.ids("boss_out"), spawns, 0, 1, true, null, null));
        GoalkeeperArena.build(site, "goalkeeper", new Vec3(0.5, FEET, 274.5));
        site.supply("boss_pre", 12, FEET, 234, Direction.WEST, SupplyKind.SUPPLY);
        site.arrival("boss", 0.5, FEET, 235.5, 0);
    }

    /** Low white-and-red rink boards framing clear ice, with wide gates on all four sides. */
    private static void rinkBoards(Sculpt s, int z0, int z1, int halfX) {
        int midZ = (z0 + z1) / 2;
        for (int x : new int[] {-halfX - 1, halfX + 1}) {
            for (int z = z0 + 1; z <= z1 - 1; z++) {
                if (Math.abs(z - midZ) <= 2) continue;
                boolean post = z == z0 + 1 || z == z1 - 1 || Math.abs(z - midZ) == 3;
                s.set(x, FEET, z, post ? Blocks.BRICKS : Blocks.WHITE_CONCRETE);
            }
        }
        for (int z : new int[] {z0, z1}) {
            for (int x = -halfX; x <= halfX; x++) {
                if (x >= -3 && x <= 3) continue;
                boolean post = Math.abs(x) == halfX || Math.abs(x) == 4;
                s.set(x, FEET, z, post ? Blocks.BRICKS : Blocks.WHITE_CONCRETE);
            }
        }
    }

    private static void roundPlate(Site site, Sculpt s, String id, int cx, int feet, int cz, AABB box) {
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 2.5, feet - 1, feet - 1), s.look.dark);
        s.box(cx - 1, feet - 1, cz - 1, cx + 1, feet - 1, cz + 1, Blocks.CHISELED_COPPER);
        BlockState lit = s.look.light;
        site.stage(id + "_lit", o -> o.box(cx - 1, feet - 1, cz - 1, cx + 1, feet - 1, cz + 1, lit));
        site.sensors.add(new Site.Sensor(id, box, false, RinkTuning.STONE_MASS * 0.7, live -> {
            if (live.facts().mark("plate", id)) {
                live.stage(id + "_lit");
                live.sound(new BlockPos(cx, feet, cz), SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON, 1.3f, 0.7f);
                if (live.facts().has("plate", "r1_plate") && live.facts().has("plate", "r1_plate_2")) {
                    live.openDoor("skate_out");
                }
            }
            respawnRoom1Stone(live);
        }, null));
        site.onSetup.add(live -> {
            if (!live.facts().has("plate", id)) return;
            live.stage(id + "_lit");
            if (live.facts().has("plate", "r1_plate") && live.facts().has("plate", "r1_plate_2")) {
                live.openDoor("skate_out");
            }
        });
    }

    private static void respawnRoom1Stone(LiveSite live) {
        live.after(20, () -> {
            if (live.playersHere().isEmpty()) return;
            live.putBody("r1_stone_extra", live.site.world(ROOM1_STONE), RinkTuning.STONE_BLOCK.defaultBlockState(), RinkTuning.STONE_MASS);
            live.sound(ROOM1_STONE, SoundEvents.STONE_PLACE, 0.9f, 1.1f);
        });
    }

    private static void curlingStone(Site site, Sculpt s, String id, int x, int y, int z) {
        s.set(x, y, z, RinkTuning.STONE_BLOCK);
        site.body(new Site.Body(id, new BlockPos(x, y, z), new BlockPos(x, y, z), RinkTuning.STONE_MASS, null, null, null));
    }

    private static void trusses(Sculpt s, int half, int y, int z0, int z1) {
        int mid = Math.floorDiv(z0 + z1, 2);
        for (int z = z0 + 2; z <= z1 - 2; z++) {
            if (Math.floorMod(z - mid, 8) == 0) Props.truss(s, -half, half, y, y + 6, z);
        }
    }

    private static void hangingLamp(Sculpt s, int x, int topY, int z) {
        for (int y = topY; y >= topY - 2; y--) s.set(x, y, z, Blocks.CHAIN);
        s.set(x, topY - 3, z, s.look.light);
    }

    private static void scoreboard(Sculpt s, int cx, int y0, int z) {
        s.box(cx - 4, y0, z, cx + 4, y0 + 3, z, Blocks.POLISHED_DEEPSLATE);
        s.box(cx - 3, y0 + 1, z, cx - 2, y0 + 2, z, Blocks.OCHRE_FROGLIGHT);
        s.box(cx + 2, y0 + 1, z, cx + 3, y0 + 2, z, Blocks.OCHRE_FROGLIGHT);
        s.set(cx, y0 + 2, z, Blocks.BRICKS);
        s.set(cx, y0 + 1, z, Blocks.BRICKS);
    }
}
