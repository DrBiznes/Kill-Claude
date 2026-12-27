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

/**
 * The Rink (J1, docs/layers/cold_storage/README.md §4c): first two rooms for playtesting ice sliding.
 *
 * <ol>
 *   <li><b>Skate hire</b> (safe): one curling stone, one clear ice lane with snow walkways beside it,
 *       and a round plate that opens the gate and brings out a new stone each time.</li>
 *   <li><b>Practice ice</b> (first fight): snow walkway round the edge, pale clear ice in the middle,
 *       rink boards round the ice, two curling stones, and Tokens lined up in rows like pins.</li>
 * </ol>
 */
public final class Rink {
    private Rink() {}

    static final int FEET = 1;

    // ---- Key local coordinates shared with RinkPlay and RinkGameTests ----------------------------
    static final BlockPos ROOM1_STONE = new BlockPos(0, FEET, 25);
    static final BlockPos ROOM1_PLATE = new BlockPos(0, FEET, 45);
    static final AABB ROOM1_PLATE_BOX = box(-2, FEET, 43, 2, FEET + 1, 47);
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
        // Keep moss/rock out of the spruce-and-snow walls.
        s.depth = 0.15f;

        Halls.lobby(site, s, 0, 0, FEET, Direction.SOUTH, null);
        lobbyBenches(s);
        skateHire(site, s);
        practiceIce(site, s);
        exitVestibule(site, s);

        // Passages and gates between spaces.
        Halls.corridor(s, 0, 9, 0, 19, FEET);
        Halls.corridor(s, 0, 53, 0, 65, FEET);
        Halls.gate(site, s, "skate_out", 0, FEET, 57, Direction.SOUTH, true);
        Halls.gate(site, s, "practice_in", 0, FEET, 61, Direction.SOUTH, false);
        Halls.corridor(s, 0, 101, 0, 110, FEET);
        Halls.gate(site, s, "practice_out", 0, FEET, 105, Direction.SOUTH, true);

        Halls.mouth(s, 0, FEET, 18, Direction.SOUTH);
        Halls.mouth(s, 0, FEET, 54, Direction.NORTH);
        Halls.mouth(s, 0, FEET, 64, Direction.SOUTH);
        Halls.mouth(s, 0, FEET, 102, Direction.NORTH);

        site.camera("lobby", -6, 5, -4, 1, 2, 8)
                .camera("hire_in", -8, 6, 20, 0, 1, 45)
                .camera("hire_plate", 8, 6, 51, 0, 1, 25)
                .camera("practice_in", -12, 8, 66, 1, 1, 90)
                .camera("practice_far", 12, 9, 99, -2, 2, 72);
        return site;
    }

    /** Replace the lobby's garden planters with warm spruce benches and lanterns for an ice hall. */
    private static void lobbyBenches(Sculpt s) {
        for (int side : new int[] {-7, 7}) {
            s.clear(side - 1, FEET, -1, side + 1, FEET + 2, 1);
            s.box(side - 1, FEET - 1, -1, side + 1, FEET - 1, 1, Blocks.SNOW_BLOCK);
            Direction face = side < 0 ? Direction.EAST : Direction.WEST;
            for (int z = -1; z <= 1; z++) s.set(side, FEET, z, Sculpt.stairs(Blocks.SPRUCE_STAIRS, face, false));
        }
    }

    /**
     * Room 1: Skate hire (introduce, safe).
     * One curling stone, one clear pale-ice lane with snow walkways on both sides, and a round plate
     * in front of the locked exit gate.
     */
    private static void skateHire(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-11, FEET, 18, 11, 16, 54, 1);
        Space.build(s, hall, Space.gable(-11, 11, 9, 0.42), FEET, Space.Bays.STRAIGHT);
        trusses(s, 11, 10, 18, 54);

        // Snow walkways everywhere (grip), clear pale ice lane down the centre (x -3..3, z 23..49).
        s.box(-11, 0, 18, 11, 0, 54, Blocks.SNOW_BLOCK);
        s.box(-3, 0, 23, 3, 0, 49, Blocks.PACKED_ICE);
        // Subtle red hog line behind the firing mark (stone itself rests on PACKED_ICE at z = 25).
        s.box(-3, 0, 23, 3, 0, 23, Blocks.RED_TERRACOTTA);
        // Low 1-block rink lane boards along the sides of the ice lane, leaving wide openings at both ends.
        for (int x : new int[] {-4, 4}) {
            s.box(x, FEET, 27, x, FEET, 42, (bx, by, bz, seed, depth) -> (bz == 27 || bz == 42) ? Blocks.BRICKS.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState());
        }
        // Warm overhead lanterns along the lane so light level stays >= 10 everywhere.
        for (int z : new int[] {24, 32, 40, 48}) hangingLamp(s, 0, 11, z);
        // Plain skate-hire benches centred in the bays along the snow walkways.
        for (int z : new int[] {28, 44}) {
            Props.bench(s, -9, FEET, z, Direction.EAST, 3);
            Props.bench(s, 9, FEET, z, Direction.WEST, 3);
        }

        // Round target plate ("the house") at z = 45: dark ring with copper centre that lights warm ochre when hit.
        roundPlate(site, s, "r1_plate", ROOM1_PLATE.getX(), FEET, ROOM1_PLATE.getZ());
        // The curling stone at the firing line.
        curlingStone(site, s, "r1_stone", ROOM1_STONE.getX(), FEET, ROOM1_STONE.getZ());
        Halls.reset(site, s, "r1_", ROOM1_RESET.getX(), ROOM1_RESET.getY(), ROOM1_RESET.getZ(), Direction.EAST);

        s.text(6, FEET, 22, "killclaude.sign.rink.hire", 2);
        site.arrival("room_1", 0.5, FEET, 20.5, 0);
    }

    /**
     * Room 2: Practice ice (first fight).
     * Snow walkway round the edge, pale clear ice in the middle (never blue), low white-and-red rink
     * boards with wide gates, two curling stones, and ten Tokens in rows like pins.
     */
    private static void practiceIce(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-15, FEET, 64, 15, 19, 102, 2);
        Space.build(s, hall, Space.gable(-15, 15, 10, 0.4), FEET, Space.Bays.STRAIGHT);
        trusses(s, 15, 11, 64, 102);

        // Snow perimeter all around (grip), pale packed ice in the middle (x -10..10, z 69..97).
        s.box(-15, 0, 64, 15, 0, 102, Blocks.SNOW_BLOCK);
        s.box(-10, 0, 69, 10, 0, 97, Blocks.PACKED_ICE);
        // Subtle rink centre/goal lines outside the play ice (on the boards) so the ice stays one continuous sliding sheet.
        rinkBoards(s);

        // Warm lights over the ice and along the perimeter (light >= 10 everywhere).
        for (int z : new int[] {71, 83, 95}) {
            hangingLamp(s, -6, 12, z);
            hangingLamp(s, 6, 12, z);
        }
        hangingLamp(s, 0, 14, 83);
        // Benches centred in the bays along the snow perimeter, and a simple warm scoreboard above the far exit.
        Props.bench(s, -13, FEET, 75, Direction.EAST, 3);
        Props.bench(s, -13, FEET, 91, Direction.EAST, 3);
        Props.bench(s, 13, FEET, 75, Direction.WEST, 3);
        Props.bench(s, 13, FEET, 91, Direction.WEST, 3);
        scoreboard(s, 0, 9, 102);

        // Two curling stones waiting at the near end of the ice.
        curlingStone(site, s, "r2_stone_a", ROOM2_STONE_A.getX(), FEET, ROOM2_STONE_A.getZ());
        curlingStone(site, s, "r2_stone_b", ROOM2_STONE_B.getX(), FEET, ROOM2_STONE_B.getZ());
        Halls.reset(site, s, "r2_", ROOM2_RESET.getX(), ROOM2_RESET.getY(), ROOM2_RESET.getZ(), Direction.EAST);

        // Fight: Tokens in rows like pins (2 waves so the fight feels brisk and punchy).
        List<Site.Spawn> spawns = ROOM2_PINS.stream().map(p -> ground(p.getX(), p.getY(), p.getZ())).toList();
        site.fights.add(new Site.Fight("practice", box(-13, FEET, 68, 13, FEET + 6, 98),
                Halls.ids("practice_in"), Halls.ids("practice_out"), spawns, 10, 2, false, null, null).only("token"));

        site.supply("practice", 13, FEET, 66, Direction.WEST, SupplyKind.SUPPLY);
        s.text(6, FEET, 66, "killclaude.sign.rink.practice", 2);
        site.arrival("room_2", 0.5, FEET, 66.5, 0);
    }

    /** Small holding room beyond Practice ice until Room 3 (Bumpers) is added in the next slice. */
    private static void exitVestibule(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-5, FEET, 109, 5, 8, 117, 1);
        Space.build(s, hall, null, FEET, Space.Bays.STRAIGHT);
        s.box(-5, 0, 109, 5, 0, 117, Blocks.SNOW_BLOCK);
        s.set(0, 7, 113, s.look.light);
    }

    /** Low white-and-red rink boards framing the clear ice, with wide 5-block gates on all four sides. */
    private static void rinkBoards(Sculpt s) {
        // West and east boards (x = -11 and x = 11, z = 69..97) with a 5-block gate at z = 81..85.
        for (int x : new int[] {-11, 11}) {
            for (int z = 69; z <= 97; z++) {
                if (z >= 81 && z <= 85) continue;
                boolean post = z == 69 || z == 80 || z == 86 || z == 97;
                s.set(x, FEET, z, post ? Blocks.BRICKS : Blocks.WHITE_CONCRETE);
            }
        }
        // North and south boards (z = 68 and z = 98, x = -10..10) with wide 7-block entry/exit openings at x = -3..3.
        for (int z : new int[] {68, 98}) {
            for (int x = -10; x <= 10; x++) {
                if (x >= -3 && x <= 3) continue;
                boolean post = Math.abs(x) == 10 || Math.abs(x) == 4;
                s.set(x, FEET, z, post ? Blocks.BRICKS : Blocks.WHITE_CONCRETE);
            }
        }
    }

    /** A round plate on the ice lane: hit a curling stone onto it to open the gate and spawn a new stone. */
    private static void roundPlate(Site site, Sculpt s, String id, int cx, int feet, int cz) {
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 2.7, feet - 1, feet - 1), s.look.dark);
        s.box(cx - 1, feet - 1, cz - 1, cx + 1, feet - 1, cz + 1, Blocks.CHISELED_COPPER);
        BlockState lit = s.look.light;
        site.stage(id + "_lit", o -> o.box(cx - 1, feet - 1, cz - 1, cx + 1, feet - 1, cz + 1, lit));
        site.sensors.add(new Site.Sensor(id, ROOM1_PLATE_BOX, false, RinkTuning.STONE_MASS * 0.7, live -> {
            if (live.facts().mark("plate", id)) {
                live.stage(id + "_lit");
                live.sound(new BlockPos(cx, feet, cz), SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON, 1.3f, 0.7f);
                live.openDoor("skate_out");
            }
            // A new stone comes each time (Cold Storage §4c).
            respawnRoom1Stone(live);
        }, null));
        site.onSetup.add(live -> {
            if (!live.facts().has("plate", id)) return;
            live.stage(id + "_lit");
            live.openDoor("skate_out");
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

    /** A warm froglight on a short spruce drop chain from the rafters. */
    private static void hangingLamp(Sculpt s, int x, int topY, int z) {
        for (int y = topY; y >= topY - 2; y--) s.set(x, y, z, Blocks.CHAIN);
        s.set(x, topY - 3, z, s.look.light);
    }

    /** A simple dark-frame scoreboard high on the far wall of Practice ice. */
    private static void scoreboard(Sculpt s, int cx, int y0, int z) {
        s.box(cx - 4, y0, z, cx + 4, y0 + 3, z, Blocks.POLISHED_DEEPSLATE);
        s.box(cx - 3, y0 + 1, z, cx - 2, y0 + 2, z, Blocks.OCHRE_FROGLIGHT);
        s.box(cx + 2, y0 + 1, z, cx + 3, y0 + 2, z, Blocks.OCHRE_FROGLIGHT);
        s.set(cx, y0 + 2, z, Blocks.BRICKS);
        s.set(cx, y0 + 1, z, Blocks.BRICKS);
    }
}
