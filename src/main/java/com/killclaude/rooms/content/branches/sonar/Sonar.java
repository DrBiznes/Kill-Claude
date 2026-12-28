package com.killclaude.rooms.content.branches.sonar;

import static com.killclaude.rooms.level.Site.air;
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
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Sonar, sealed puzzle-and-listening branch of The Cache (docs/layers/cache/README.md §7d):
 * six rooms culminating in The Angler's basin hall, where bells reveal the room and blind the boss.
 */
public final class Sonar {
    private Sonar() {}

    public static final String ID = "sonar";
    public static final BlockPos ORIGIN = new BlockPos(1024, 112, -768);

    public static final Wings.Wing WING = new Wings.Wing(
            ID,
            Sonar::build,
            EnemyEntities.ANGLER.id(),
            Blocks.LIGHT_BLUE_WOOL,
            0x4EA8DE,
            "A dim listening station beneath the sea. Ringing bells sends a wave of light through the rooms and dazes enemies. Boss: The Angler, blinded by ringing a bell while its shutter is open.");

    /** Calm dark-stone listening station palette; fight floors stay plain smooth stone/oak planks. */
    private static final Look STATION = new Look() {
        {
            base = Mix.of(Blocks.DEEPSLATE_BRICKS);
            body = Mix.of(Blocks.POLISHED_DEEPSLATE);
            course = frieze = Mix.of(Blocks.STONE_BRICKS);
            floor = (x, y, z, seed, depth) -> {
                int mx = Math.floorMod(x, 6), mz = Math.floorMod(z, 6);
                if (mx == 0 && mz == 0) return com.killclaude.rooms.building.BuildingBlocks.INSET_LIGHT.get().defaultBlockState();
                return (mx == 0 || mz == 0 ? Blocks.SMOOTH_STONE : Blocks.POLISHED_ANDESITE).defaultBlockState();
            };
            border = Mix.of(Blocks.DEEPSLATE_TILES);
            dark = Mix.of(Blocks.DARK_OAK_PLANKS);
            ceiling = Mix.of(Blocks.DEEPSLATE_BRICKS);
            roof = Mix.of(Blocks.DEEPSLATE_TILES);
            cover = Mix.of(Blocks.DARK_OAK_PLANKS);
            pier = under = fill = Mix.of(Blocks.DEEPSLATE_BRICKS);
            rock = Mix.of(Blocks.DEEPSLATE);
            rim = Mix.of(Blocks.WAXED_WEATHERED_COPPER);
            deck = Mix.of(Blocks.OAK_PLANKS);
            deckRim = Mix.of(Blocks.WAXED_CUT_COPPER);
            light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
            beam = shaft = jamb = Blocks.WAXED_WEATHERED_COPPER.defaultBlockState();
            foot = head = frame = stand = Blocks.CHISELED_DEEPSLATE.defaultBlockState();
            step = stair = Blocks.DEEPSLATE_BRICK_STAIRS;
            slab = Blocks.DEEPSLATE_BRICK_SLAB;
        }

        @Override
        public BlockState post(int bay, int v, int down) {
            return v % 6 == 3 && down > 1 ? light : shaft;
        }
    };

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0x504A2001L);
        site.mapInside = true;
        site.biome = Biomes.WARM_OCEAN;
        Sculpt s = site.sculpt;
        s.look = STATION;

        Halls.lobby(site, s, 0, 0, 1, Direction.SOUTH, null);
        firstBell(site, s);
        steppingStones(site, s);
        echo(site, s);
        listening(site, s);
        copyRoom(site, s);
        basinHall(site, s);
        Halls.woolRoom(site, s, ID, 0, 236, 1, Direction.NORTH);

        // Corridors carved after rooms.
        Halls.corridor(s, 0, 9, 0, 18, 1);
        Halls.corridor(s, 0, 46, 0, 54, 1);
        Halls.corridor(s, 0, 82, 0, 90, 1);
        Halls.corridor(s, 0, 116, 0, 124, 1);
        Halls.corridor(s, 0, 154, 0, 162, 1);
        Halls.corridor(s, 0, 178, 0, 188, 1);
        Halls.corridor(s, 0, 224, 0, 228, 1);

        // Gates.
        Halls.gate(site, s, "listen_in", 0, 1, 120, Direction.SOUTH, false);
        Halls.gate(site, s, "listen_out", 0, 1, 158, Direction.SOUTH, true);
        Halls.gate(site, s, "boss_in", 0, 1, 183, Direction.SOUTH, false);
        Halls.gate(site, s, "boss_out", 0, 1, 226, Direction.SOUTH, true);

        for (int lz : new int[] {13, 50, 86, 120, 158, 183, 226}) s.set(0, 6, lz, STATION.light);
        site.arrival("listening", 0.5, 1, 119.0, 0);
        site.arrival("boss", 0.5, 1, 181.0, 0);

        site.camera("lobby", -6, 5, -4, 2, 2, 8)
                .camera("first_bell", -10, 8, 20, 0, 2, 34)
                .camera("stepping", -10, 8, 56, 0, 2, 68)
                .camera("listening", -12, 9, 126, 0, 2, 140)
                .camera("basin", -14, 12, 192, 0, 3, 206)
                .camera("wool", 6, 5, 230, -2, 2, 238);
        return site;
    }

    // ---- Room 1: The First Bell (x -12..12, z 18..46) -------------------------------------------

    private static void firstBell(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-12, 1, 18, 12, 10, 46, 2), null, 1, Space.Bays.STRAIGHT);
        s.box(-14, 12, 16, 14, 12, 48, Blocks.DEEPSLATE_BRICKS);
        // Two baffled listening shelves forming a gentle S-bend through the room.
        s.box(-11, 1, 28, 3, 4, 29, Blocks.DARK_OAK_PLANKS);
        s.box(-3, 1, 37, 11, 4, 38, Blocks.DARK_OAK_PLANKS);
        SonarBells.place(site, s, "r1_a", 0, 1, 22, 1.0f);
        SonarBells.place(site, s, "r1_b", 5, 1, 33, 1.15f);
    }

    // ---- Room 2: Stepping Stones (x -12..12, z 54..82) ------------------------------------------

    private static void steppingStones(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-12, 1, 54, 12, 10, 82, 2), null, 1, Space.Bays.STRAIGHT);
        s.box(-14, 12, 52, 14, 12, 84, Blocks.DEEPSLATE_BRICKS);
        // Shallow 1-block water basin with broad smooth-stone stepping stones across it.
        for (int x = -10; x <= 10; x++) {
            for (int z = 60; z <= 76; z++) {
                s.set(x, -1, z, Blocks.DEEPSLATE_BRICKS);
                s.set(x, 0, z, Blocks.WATER);
            }
        }
        int[][] stones = {{0, 62}, {-3, 66}, {2, 69}, {-2, 72}, {0, 75}};
        for (int[] st : stones) {
            s.box(st[0] - 2, 0, st[1] - 1, st[0] + 2, 0, st[1] + 1, Blocks.SMOOTH_STONE);
        }
        SonarBells.place(site, s, "r2_a", 0, 1, 57, 1.0f);
        SonarBells.place(site, s, "r2_b", 0, 1, 79, 1.1f);
    }

    // ---- Room 3: Echo (x -12..12, z 90..116, high & low bells) ----------------------------------

    private static void echo(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-12, 1, 90, 12, 10, 116, 2), null, 1, Space.Bays.STRAIGHT);
        s.box(-14, 12, 88, 14, 12, 118, Blocks.DEEPSLATE_BRICKS);
        // Central dividing pillar with open aisles on both sides.
        s.box(-3, 1, 100, 3, 5, 106, Blocks.DEEPSLATE_BRICKS);
        SonarBells.place(site, s, "r3_high", -5, 1, 95, 1.45f);
        SonarBells.place(site, s, "r3_low", 5, 1, 95, 0.65f);
    }

    // ---- Room 4: Listening (x -14..14, z 124..154, fight + dazing bells) ------------------------

    private static void listening(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-14, 1, 124, 14, 11, 154, 2), null, 1, Space.Bays.STRAIGHT);
        s.box(-16, 13, 122, 16, 13, 156, Blocks.DEEPSLATE_BRICKS);
        SonarBells.place(site, s, "r4_w", -9, 1, 139, 1.0f);
        SonarBells.place(site, s, "r4_e", 9, 1, 139, 1.0f);

        site.fights.add(new Site.Fight("listening", box(-13, 1, 125, 13, 6, 153),
                List.of("listen_in"), List.of("listen_out"),
                List.of(ground(-8, 1, 132), ground(8, 1, 132), ground(-8, 1, 146), ground(8, 1, 146),
                        ground(0, 1, 148), air(-5, 6, 139), air(5, 6, 139)),
                14, 2, false, null, null)
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.GROUND, Tag.SHOOTER))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHIELDED), Asks.two(Tag.FLYING, Tag.BURSTER)));
    }

    // ---- Room 5: The Copy (x -10..10, z 162..178, breather + supplies) --------------------------

    private static void copyRoom(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-10, 1, 162, 10, 9, 178, 2), null, 1, Space.Bays.STRAIGHT);
        s.box(-12, 11, 160, 12, 11, 180, Blocks.DEEPSLATE_BRICKS);
        // Symmetric copper acoustic dishes on west and east walls.
        s.box(-9, 2, 168, -9, 5, 172, Blocks.WAXED_CUT_COPPER);
        s.box(9, 2, 168, 9, 5, 172, Blocks.WAXED_CUT_COPPER);
        site.supply("sonar_copy", 6, 1, 170, Direction.WEST);
    }

    // ---- Room 6: Boss — The Basin Hall (round, 36 across, centre (0, 1, 206), 4 bells) ----------

    private static void basinHall(Site site, Sculpt s) {
        int cz = 206, r = 18;
        Space.build(s, Sdf.cylinder(0.5, cz + 0.5, r, 1, 14), null, 1, Space.Bays.STRAIGHT);
        s.fill(Sdf.cylinder(0.5, cz + 0.5, r + 2, 15, 16), Mix.of(Blocks.DEEPSLATE_BRICKS));

        // Four bells around the hall to blind The Angler when its shutter opens.
        SonarBells.place(site, s, "boss_w", -10, 1, cz, 1.0f);
        SonarBells.place(site, s, "boss_e", 10, 1, cz, 1.0f);
        SonarBells.place(site, s, "boss_n", 0, 1, cz - 10, 1.15f);
        SonarBells.place(site, s, "boss_s", 0, 1, cz + 10, 0.85f);

        site.fights.add(new Site.Fight("boss", box(-16, 1, cz - 16, 16, 10, cz + 16),
                List.of("boss_in"), List.of("boss_out"),
                List.of(ground(-9, 1, cz - 8), ground(9, 1, cz - 8), ground(-9, 1, cz + 8), ground(9, 1, cz + 8)),
                0, 1, true, null, null));

        AnglerArena.build(site, "boss", new Vec3(0.5, 1.0, cz + 0.5), 15.0);
    }
}
