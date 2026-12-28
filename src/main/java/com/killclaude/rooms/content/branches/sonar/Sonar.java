package com.killclaude.rooms.content.branches.sonar;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Tag;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.content.cache.SeaView;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Space;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Sonar, sealed puzzle-and-listening branch of The Cache (docs/layers/cache/README.md §7d):
 * six rooms culminating in The Angler's basin hall, where bells blind the boss. {@link SonarWave} is what a bell does.
 */
public final class Sonar {
    private Sonar() {}

    public static final String ID = "sonar";
    /** How fast the sound goes over the water, in blocks per tick. */
    static final double BRIDGE_SPEED = 0.4;
    public static final BlockPos ORIGIN = new BlockPos(1024, 112, -768);

    public static final Wings.Wing WING = new Wings.Wing(
            ID,
            Sonar::build,
            EnemyEntities.ANGLER.id(),
            Blocks.LIGHT_BLUE_WOOL,
            0x4EA8DE,
            "A dark listening station beneath the sea. A bell sends out a ring of light that travels: a bridge is only there where it has just been, chimes sound in the order it reaches them, and it dazes enemies. Bells wrapped in felt must be unwrapped first. Boss: The Angler, blinded by ringing a bell while its shutter is open.");

    /** A station of iron and brass, as The Cache is. Where there is a puzzle no lamp burns, so that the ring is the light. */
    private static final Look STATION = look(Blocks.OCHRE_FROGLIGHT, () -> Blocks.POLISHED_ANDESITE), DARK = look(Blocks.WAXED_WEATHERED_COPPER, BuildingBlocks.PANEL_DARK);

    /** @param tile pale where there is a fight, so that enemies and warnings stand out */
    private static Look look(Block lamp, Supplier<? extends Block> tile) {
        return new Look() {
            {
                trim = BuildingBlocks.CACHE;
                base = course = frieze = Mix.of(BuildingBlocks.HULL_PLATE.get());
                body = Mix.of(BuildingBlocks.PANEL_VERDIGRIS.get());
                // Hatches of five by five between iron.
                floor = (x, y, z, seed, depth) -> (Math.floorMod(x, 6) == 3 || Math.floorMod(z, 6) == 3 ? BuildingBlocks.HULL_PLATE.get() : tile.get()).defaultBlockState();
                border = Mix.of(BuildingBlocks.HULL_PLATE.get());
                dark = Mix.of(Blocks.DARK_OAK_PLANKS);
                ceiling = roof = Mix.of(BuildingBlocks.HULL_PLATE.get());
                cover = Mix.of(BuildingBlocks.PANEL_BRASS.get());
                pier = under = fill = Mix.of(BuildingBlocks.HULL_PLATE.get());
                rock = Mix.of(Blocks.DEEPSLATE);
                rim = Mix.of(BuildingBlocks.PANEL_BRASS.get());
                deck = Mix.of(Blocks.OAK_PLANKS);
                deckRim = Mix.of(BuildingBlocks.PANEL_BRASS.get());
                light = lamp.defaultBlockState();
                beam = shaft = jamb = BuildingBlocks.PANEL_BRASS.get().defaultBlockState();
                foot = head = stand = BuildingBlocks.HULL_PLATE.get().defaultBlockState();
                frame = BuildingBlocks.TRIM_CACHE_CORNER.get().defaultBlockState();
                step = stair = Blocks.DEEPSLATE_BRICK_STAIRS;
                slab = Blocks.DEEPSLATE_BRICK_SLAB;
            }

            @Override
            public BlockState post(int bay, int v, int down) {
                return v % 6 == 3 && down > 1 ? light : shaft;
            }
        };
    }

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0x504A2001L);
        site.mapInside = true;
        site.biome = Biomes.WARM_OCEAN;
        Sculpt s = site.sculpt;
        s.look = STATION;

        Halls.lobby(site, s, 0, 0, 1, Direction.SOUTH, null);
        s.look = DARK;
        firstBell(site, s);
        bridge(site, s);
        tune(site, s);
        copyRoom(site, s);
        s.look = STATION;
        listening(site, s);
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
        Halls.gate(site, s, "bell_out", 0, 1, 50, Direction.SOUTH, true);
        Halls.gate(site, s, "tune_out", 0, 1, 118, Direction.SOUTH, true);
        Halls.gate(site, s, "listen_in", 0, 1, 122, Direction.SOUTH, false);
        Halls.gate(site, s, "listen_out", 0, 1, 158, Direction.SOUTH, true);
        Halls.gate(site, s, "boss_in", 0, 1, 183, Direction.SOUTH, false);
        Halls.gate(site, s, "boss_out", 0, 1, 226, Direction.SOUTH, true);

        for (int lz : new int[] {13, 52, 86, 120, 160, 180, 226}) s.set(0, 6, lz, STATION.light);
        site.arrival("listening", 0.5, 1, 120.0, 0);
        site.arrival("boss", 0.5, 1, 181.0, 0);

        site.camera("lobby", -6, 6, 2, 4, 2, 9)
                .camera("first_bell", -7, 7, 19.5, 2, 4, 40)
                .camera("first_window", 4, 4, 24, -20, 3, 25)
                .camera("stepping", -7, 7, 55.5, 2, 1, 72)
                .camera("bridge_window", 3, 4, 63, -20, 3, 69)
                .camera("tune", -7, 7, 92, 2, 2, 104)
                .camera("copy", 6, 7, 163, -2, 1, 172)
                .camera("listening", -6, 5, 126, 3, 5, 142)
                .camera("skylight", 0, 3, 131, 0, 14, 142)
                .camera("basin", -8, 5, 192, 4, 6, 210)
                .camera("basin_window", 4, 5, 206, -20, 6, 206)
                .camera("wool", 6, 5, 230, -2, 2, 238);
        return site;
    }

    /** Takes the floor out, down to water that nobody drowns in. What stands on the wall's foot keeps a pillar under it. */
    static void pit(Sculpt s, int x0, int z0, int x1, int z1) {
        for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) {
            boolean in = x >= x0 && x <= x1 && z >= z0 && z <= z1 && s.v.isOpen(x, 1, z);
            for (int y = -7; y <= -1; y++) s.set(x, y, z, in && y > -7 ? y < -3 ? Blocks.WATER : Blocks.AIR : BuildingBlocks.HULL_PLATE.get());
            if (in) s.set(x, 0, z, Blocks.AIR);
        }
    }

    /** Up out of the water, on the near side only. */
    static void ladder(Sculpt s, int x, int z) {
        for (int y = -5; y <= 0; y++) s.set(x, y, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
    }

    /** Where you can fall it is never quite dark. */
    static void edge(Sculpt s, int x0, int x1, int z) {
        for (int x = x0 + 1; x < x1; x += 3) if (s.v.isAir(x, 1, z)) s.set(x, 1, z, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 5));
    }

    /** A pressure hull: a round roof on ribs. It leaves ten blocks of height over the middle, and seven along the walls. */
    private static void hull(Sculpt s, int z0, int z1) {
        Space.build(s, Sdf.slabRound(-12, 1, z0, 12, 12, z1, 1), Space.barrel(-12, 12, 6, 5.4, true), 1, Space.Bays.STRAIGHT);
    }

    /** The sea on both sides. It glows no more than it must, or the ring would not be the light. */
    private static void seaBeside(Sculpt s, int z, int half, boolean flush) {
        SeaView.window(s, -13, 4, z, Direction.WEST, half, 2, 6, 4, flush);
        SeaView.window(s, 13, 4, z, Direction.EAST, half, 2, 6, 4, flush);
    }

    /** The door's ear is the narrow end of a horn. */
    private static void horn(Sculpt s, int x, int y, int z) {
        for (int dx = -5; dx <= 5; dx++) for (int dy = 0; dy <= 4; dy++) {
            double r = Math.hypot(dx, dy);
            if (r > 4.4 || r < 1.2 || y + dy > 10) continue;
            if (r > 3.3) s.set(x + dx, y + dy, z, BuildingBlocks.PANEL_BRASS.get());
            else s.set(x + dx, y + dy, z + 1, r > 2.2 ? Blocks.WAXED_CUT_COPPER : Blocks.WAXED_COPPER_BLOCK);
        }
    }

    // ---- Room 1: The First Bell (x -12..12, z 18..46) -------------------------------------------

    /** The door listens. The first bell doesn't reach it, the last one does and hangs out of everybody's reach, and the one between them is wrapped up. */
    private static void firstBell(Site site, Sculpt s) {
        hull(s, 18, 46);
        seaBeside(s, 24, 3, false);
        seaBeside(s, 40, 3, false);
        // Two shelves to walk round.
        shelf(s, -11, 3, 28);
        shelf(s, -3, 11, 37);
        BlockPos ear = new BlockPos(0, 7, 46);
        s.box(-1, 7, 46, 1, 8, 46, Blocks.WAXED_CUT_COPPER);
        s.set(0, 7, 46, Blocks.OCHRE_FROGLIGHT);
        horn(s, 0, 8, 46);
        SonarWave wave = new SonarWave(site, "first", box(-12, 1, 18, 13, 11, 47), 0.4, 14.5)
                .bell(s, "door", 0, 1, 22, 1.0f, false)
                .bell(s, "felt", 7, 1, 33, 1.15f, true)
                .hanging(s, "high", -4, 7, 40, 1.4f, false, 10);
        wave.ear(ear, live -> {
            if (!live.facts().mark(ID, "first_bell")) return;
            live.sound(ear, SoundEvents.BEACON_ACTIVATE, 1.2f, 1.4f);
            live.openDoor("bell_out");
        });
        site.onSetup.add(live -> {
            if (live.facts().has(ID, "first_bell")) live.openDoor("bell_out");
        });
    }

    private static void shelf(Sculpt s, int x0, int x1, int z) {
        for (int x = x0; x <= x1; x++) for (int y = 1; y <= 4; y++) for (int dz = 0; dz <= 1; dz++) {
            boolean post = Math.floorMod(x - x0, 4) == 0 || x == x1;
            s.set(x, y, z + dz, post ? Blocks.DARK_OAK_LOG : y == 4 ? Blocks.DARK_OAK_PLANKS : s.roll(x, y, z, 7) < 0.3 ? Blocks.CHISELED_BOOKSHELF : Blocks.BOOKSHELF);
        }
    }

    // ---- Room 2: The bridge (x -12..12, z 54..82) -----------------------------------------------

    private static void bridge(Site site, Sculpt s) {
        hull(s, 54, 82);
        seaBeside(s, 68, 7, true);
        SonarBridge.build(site, s, new SonarWave(site, "bridge", box(-12, 1, 54, 13, 11, 83), BRIDGE_SPEED, 20));
    }

    // ---- Room 3: The tune (x -12..12, z 90..116) ------------------------------------------------

    private static void tune(Site site, Sculpt s) {
        hull(s, 90, 116);
        // Slow, so that the order can be heard. The two bells don't reach each other.
        SonarTune.build(site, s, new SonarWave(site, "tune", box(-12, 1, 90, 13, 11, 117), 0.25, 20.5));
    }

    // ---- Room 4: Listening (x -14..14, z 124..154, fight + dazing bells) ------------------------

    private static void listening(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-14, 1, 124, 14, 11, 154, 9), null, 1, Space.Bays.STRAIGHT);
        s.box(-17, 13, 121, 17, 13, 157, BuildingBlocks.HULL_PLATE.get());
        SeaView.skylight(s, 0, 12, 139, 8, 10, 7, 12);
        SeaView.window(s, -15, 5, 139, Direction.WEST, 3, 2, 7, 12);
        SeaView.window(s, 15, 5, 139, Direction.EAST, 3, 2, 7, 12);
        new SonarWave(site, "listening", box(-14, 1, 124, 15, 12, 155), 0.6, 16)
                .bell(s, "west", -9, 1, 139, 1.0f, false)
                .bell(s, "east", 9, 1, 139, 1.0f, false);

        site.fights.add(new Site.Fight("listening", box(-13, 1, 125, 13, 6, 153),
                List.of("listen_in"), List.of("listen_out"),
                List.of(ground(-8, 1, 132), ground(8, 1, 132), ground(-8, 1, 146), ground(8, 1, 146),
                        ground(0, 1, 148), air(-5, 6, 139), air(5, 6, 139)),
                7, 2, false, null, null)
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHOOTER))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHIELDED), Asks.two(Tag.FLYING, Tag.BURSTER)));
    }

    // ---- Room 5: The Copy (x -10..10, z 162..178, breather + supplies) --------------------------

    private static void copyRoom(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-10, 1, 162, 10, 9, 178, 2), null, 1, Space.Bays.STRAIGHT);
        s.box(-12, 11, 160, 12, 11, 180, BuildingBlocks.HULL_PLATE.get());
        SonarCopy.build(site, s, new SonarWave(site, "copy", box(-10, 1, 162, 11, 10, 179), 0.4, 18));
        site.supply("sonar_copy", -6, 1, 177, Direction.EAST);
    }

    // ---- Room 6: Boss — The Basin Hall (round, 36 across, centre (0, 1, 206), 4 bells) ----------

    private static void basinHall(Site site, Sculpt s) {
        int cz = 206, r = 18;
        Space.build(s, Sdf.cylinder(0.5, cz + 0.5, r, 1, 18), Space.dome(0.5, cz + 0.5, r, 9, 8), 1, Space.Bays.round(0.5, cz + 0.5, 16));
        // The two big windows of the station, with the deep behind them. The wall bends away from the middle of each, so they stand a little in front of it.
        SeaView.window(s, -17, 6, cz, Direction.WEST, 6, 3, 10, 9);
        SeaView.window(s, 17, 6, cz, Direction.EAST, 6, 3, 10, 9);

        // Dim, not dark: whoever fights has to see the floor and what is coming.
        for (int x = -15; x <= 15; x += 6) for (int z = cz - 15; z <= cz + 15; z += 6) if (s.v.isAir(x, 4, z)) s.set(x, 4, z, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 8));
        // None of them reaches another, and every one reaches past the middle.
        SonarWave wave = new SonarWave(site, "boss", box(-18, 1, cz - 18, 19, 15, cz + 19), 0.8, 14)
                .bell(s, "west", -10, 1, cz, 1.0f, false)
                .bell(s, "east", 10, 1, cz, 1.0f, false)
                .bell(s, "north", 0, 1, cz - 10, 1.15f, false)
                .bell(s, "south", 0, 1, cz + 10, 0.85f, false);

        site.fights.add(new Site.Fight("boss", box(-16, 1, cz - 16, 16, 10, cz + 16),
                List.of("boss_in"), List.of("boss_out"),
                List.of(ground(-9, 1, cz - 8), ground(9, 1, cz - 8), ground(-9, 1, cz + 8), ground(9, 1, cz + 8)),
                0, 1, true, null, null));

        AnglerArena.build(site, wave, "boss", new Vec3(0.5, 1.0, cz + 0.5), 15.0);
    }
}
