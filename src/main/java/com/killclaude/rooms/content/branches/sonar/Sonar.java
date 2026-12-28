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

    /** Dark stone and copper. Where there is a puzzle no lamp burns, so that the ring is the light. */
    private static final Look STATION = look(Blocks.OCHRE_FROGLIGHT), DARK = look(Blocks.WAXED_WEATHERED_COPPER);

    private static Look look(Block lamp) {
        return new Look() {
            {
                base = Mix.of(Blocks.DEEPSLATE_BRICKS);
                body = Mix.of(Blocks.POLISHED_DEEPSLATE);
                course = frieze = Mix.of(Blocks.STONE_BRICKS);
                floor = (x, y, z, seed, depth) -> (Math.floorMod(x, 6) == 0 || Math.floorMod(z, 6) == 0 ? Blocks.SMOOTH_STONE : Blocks.POLISHED_ANDESITE).defaultBlockState();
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
                light = lamp.defaultBlockState();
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

        site.camera("lobby", -6, 5, -4, 2, 2, 8)
                .camera("first_bell", -10, 8, 20, 0, 2, 34)
                .camera("stepping", -10, 8, 56, 0, 2, 68)
                .camera("tune", -10, 8, 92, 2, 2, 104)
                .camera("copy", 0, 8, 162, 0, 0, 172)
                .camera("listening", -12, 9, 126, 0, 2, 140)
                .camera("basin", -14, 12, 192, 0, 3, 206)
                .camera("wool", 6, 5, 230, -2, 2, 238);
        return site;
    }

    /** Takes the floor out, down to water that nobody drowns in. What stands on the wall's foot keeps a pillar under it. */
    static void pit(Sculpt s, int x0, int z0, int x1, int z1) {
        for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) {
            boolean in = x >= x0 && x <= x1 && z >= z0 && z <= z1 && s.v.isOpen(x, 1, z);
            for (int y = -7; y <= -1; y++) s.set(x, y, z, in && y > -7 ? y < -3 ? Blocks.WATER : Blocks.AIR : Blocks.DEEPSLATE_BRICKS);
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

    // ---- Room 1: The First Bell (x -12..12, z 18..46) -------------------------------------------

    /** The door listens. The first bell doesn't reach it, the last one does and hangs out of everybody's reach, and the one between them is wrapped up. */
    private static void firstBell(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-12, 1, 18, 12, 10, 46, 2), null, 1, Space.Bays.STRAIGHT);
        s.box(-14, 12, 16, 14, 12, 48, Blocks.DEEPSLATE_BRICKS);
        // Two shelves to walk round.
        shelf(s, -11, 3, 28);
        shelf(s, -3, 11, 37);
        BlockPos ear = new BlockPos(0, 7, 46);
        s.box(-1, 7, 46, 1, 8, 46, Blocks.WAXED_CUT_COPPER);
        s.set(0, 7, 46, Blocks.OCHRE_FROGLIGHT);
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
        Space.build(s, Sdf.slabRound(-12, 1, 54, 12, 10, 82, 2), null, 1, Space.Bays.STRAIGHT);
        s.box(-14, 12, 52, 14, 12, 84, Blocks.DEEPSLATE_BRICKS);
        SonarBridge.build(site, s, new SonarWave(site, "bridge", box(-12, 1, 54, 13, 11, 83), BRIDGE_SPEED, 20));
    }

    // ---- Room 3: The tune (x -12..12, z 90..116) ------------------------------------------------

    private static void tune(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-12, 1, 90, 12, 10, 116, 2), null, 1, Space.Bays.STRAIGHT);
        s.box(-14, 12, 88, 14, 12, 118, Blocks.DEEPSLATE_BRICKS);
        // Slow, so that the order can be heard. The two bells don't reach each other.
        SonarTune.build(site, s, new SonarWave(site, "tune", box(-12, 1, 90, 13, 11, 117), 0.25, 20.5));
    }

    // ---- Room 4: Listening (x -14..14, z 124..154, fight + dazing bells) ------------------------

    private static void listening(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-14, 1, 124, 14, 11, 154, 2), null, 1, Space.Bays.STRAIGHT);
        s.box(-16, 13, 122, 16, 13, 156, Blocks.DEEPSLATE_BRICKS);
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
        s.box(-12, 11, 160, 12, 11, 180, Blocks.DEEPSLATE_BRICKS);
        SonarCopy.build(site, s, new SonarWave(site, "copy", box(-10, 1, 162, 11, 10, 179), 0.4, 18));
        site.supply("sonar_copy", -6, 1, 177, Direction.EAST);
    }

    // ---- Room 6: Boss — The Basin Hall (round, 36 across, centre (0, 1, 206), 4 bells) ----------

    private static void basinHall(Site site, Sculpt s) {
        int cz = 206, r = 18;
        Space.build(s, Sdf.cylinder(0.5, cz + 0.5, r, 1, 14), null, 1, Space.Bays.STRAIGHT);
        s.fill(Sdf.cylinder(0.5, cz + 0.5, r + 2, 15, 16), Mix.of(Blocks.DEEPSLATE_BRICKS));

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
