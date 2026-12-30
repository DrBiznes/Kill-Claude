package com.killclaude.rooms.content.cold_storage;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Onb;
import com.killclaude.rooms.style.Props;
import com.killclaude.rooms.style.Space;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Thaw (docs/layers/cold_storage/README.md §4d): Cold Storage's sealed puzzle branch in the pump station.
 * One lever for each room says whether its water is ice.
 *
 * <ol>
 *   <li><b>The weight</b>: on ice a heavy thing slides until something stops it. Thaw, and it sinks onto the plate under it.</li>
 *   <li><b>The barrels</b>: the water climbs and falls, and frozen it is a floor at the height it had. Two plates at two heights.</li>
 *   <li><b>The shaft</b>: the falling water turns three pieces of it. Frozen in line they are the way across, and drive the door.</li>
 *   <li><b>Breather with a small fight</b>: supplies, and Tokens on ice that swim badly when it thaws.</li>
 *   <li><b>Two pools</b>: one lever freezes the one and thaws the other.</li>
 *   <li><b>Boss, The Boiler</b>: central pool with two levers; freeze it while it wades in the water.</li>
 * </ol>
 * The pools' rules are {@link PoolMap}'s, and a game test looks for their shortest solutions.
 */
public final class Thaw {
    private Thaw() {}

    public static final String ID = "thaw";
    /** Cold Storage's second sealed-branch plot (docs/layers/NEW_WORLD.md §1). */
    public static final BlockPos ORIGIN = new BlockPos(-1024, 112, -800);
    static final int FEET = 1;

    static final BlockPos BOSS_LEVER_NORTH = new BlockPos(0, FEET + 1, 241);
    static final BlockPos BOSS_LEVER_SOUTH = new BlockPos(0, FEET + 1, 267);

    private static final WeakHashMap<LiveSite, Set<String>> THAWED = new WeakHashMap<>();

    private static boolean toggle(LiveSite live, String key) {
        Set<String> set = THAWED.computeIfAbsent(live, k -> new HashSet<>());
        if (set.contains(key)) {
            set.remove(key);
            return false;
        }
        set.add(key);
        return true;
    }

    private static final Look PUMP_STATION = new Look() {
        {
            dark = Mix.of(Blocks.POLISHED_DEEPSLATE);
            roof = Mix.of(Blocks.SPRUCE_PLANKS);
            deck = Onb.DECK;
            deckRim = Mix.of(Blocks.SPRUCE_PLANKS);
            stand = Blocks.SPRUCE_LOG.defaultBlockState();
            light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        }
    };

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0x74A0C01DL);
        site.biome = Biomes.ICE_SPIKES;
        site.mapInside = true;
        Sculpt s = site.sculpt;
        s.look = PUMP_STATION;
        s.depth = 0.15f;

        Halls.lobby(site, s, 0, 0, FEET, Direction.SOUTH, null);
        room1Weight(site, s);
        room2Barrels(site, s);
        room3Shaft(site, s);
        room4BreatherFight(site, s);
        room5TwoPools(site, s);
        room6BoilerBoss(site, s);
        Halls.woolRoom(site, s, ID, 0, 292, FEET, Direction.NORTH);

        Halls.corridor(s, 0, 9, 0, 19, FEET);
        Halls.corridor(s, 0, 49, 0, 59, FEET);
        Halls.gate(site, s, "r1_out", 0, FEET, 54, Direction.SOUTH, true);

        Halls.corridor(s, 0, 91, 0, 101, FEET);
        Halls.gate(site, s, "r2_out", 0, FEET, 96, Direction.SOUTH, true);

        Halls.corridor(s, 0, 135, 0, 145, FEET);
        Halls.gate(site, s, "r3_out", 0, FEET, 140, Direction.SOUTH, true);

        Halls.corridor(s, 0, 175, 0, 185, FEET);
        Halls.gate(site, s, "r4_in", 0, FEET, 143, Direction.SOUTH, false);
        Halls.gate(site, s, "r4_out", 0, FEET, 180, Direction.SOUTH, true);

        Halls.corridor(s, 0, 223, 0, 233, FEET);
        Halls.gate(site, s, "r5_out", 0, FEET, 227, Direction.SOUTH, true);
        Halls.gate(site, s, "boss_in", 0, FEET, 230, Direction.SOUTH, false);

        Halls.corridor(s, 0, 275, 0, 284, FEET);
        Halls.gate(site, s, "boss_out", 0, FEET, 279, Direction.SOUTH, true);

        for (int[] m : new int[][] {
                {18, 0}, {50, 1}, {58, 0}, {92, 1}, {100, 0}, {136, 1},
                {144, 0}, {176, 1}, {184, 0}, {224, 1}, {232, 0}, {276, 1}}) {
            Halls.mouth(s, 0, FEET, m[0], m[1] == 0 ? Direction.SOUTH : Direction.NORTH);
        }

        site.hints(ID)
                .step("weight", live -> !live.facts().has(ID, "r1"))
                .step("barrels", live -> !live.facts().has(ID, "r2"))
                .step("shaft", live -> !live.facts().has(ID, "r3"))
                .step("pond", live -> !live.isCleared("thaw_pond"))
                .step("pools", live -> !live.facts().has(ID, "r5"))
                .step("boss", live -> !live.isCleared("boiler"))
                .step("wool", live -> true);

        site.camera("r1", -8, 6, 21, 0, 1, 40)
                .camera("r2", -8, 6, 61, 0, 2, 80)
                .camera("r3", -8, 7, 103, 0, 2, 122)
                .camera("r5", -9, 7, 188, 0, 1, 212)
                .camera("boss", -12, 9, 237, 0, 2, 256);
        return site;
    }

    static final PoolMap FIRST = new PoolMap(3, 0,
            "0. 0. ^^ 0. 0. 0. 0.",
            "0. 0. 0. 0. 0. 0. 3s",
            "3s 0. w0 ^^ 0. 0. 0.",
            "0. 0. 0. 0. 0. 0. 0.",
            "0. 0. 0. 0. 0. 0. 0.",
            "^^ 0. W. 0. ^^ 0. 0.",
            "0. 0. 0. 0. 0. 0. 0.");
    static final PoolMap SECOND = new PoolMap(5, 0,
            "## ## ## ## b5 ## b2 ##",
            "0. 0. 1s 0. 0. 0. 0. 0.",
            "0. 0. ^^ 0. 0. 0. B. 0.",
            "2s 0. 0. 0. 3s 0. 0. 0.",
            "0. 0. 2s 0. 0. 0. B. 0.",
            "0. 0. 4s 0. 0. 0. 0. 0.",
            "0. 0. 0. 0. 0. 0. 0. 0.");
    static final PoolMap THIRD = new PoolMap(4, 6,
            "## 0. 0. 0. 0. 0. 0. 0.",
            "## 0. 0. 0. ^^ ^^ 0. 0.",
            "b4 0. 0. 3s 0. 0. 0. 0.",
            "## 0. 0. 0. 0. 0. 0. 0.",
            "## 0. 0. 0. 0. 0. 0. 0.",
            "## 1s 0. w0 0. 0. 0. 0.",
            "## ## ## 1. ## ## 3. ##",
            "## 0. 0. 0. 0. 1s 0. 0.",
            "## 0. B. 1s 0. 0. 0. 0.",
            "## 0. 1s 0. 0. 0. 0. 0.",
            "## 0. 3s W. 0. 0. 0. 0.",
            "## 0. 0. 0. 0. 0. 0. 0.",
            "## 0. 0. 0. 0. 0. 0. 0.");

    /** Room 1 (z 18..50): a weight on the ice and a plate you see through it. Slide it over the plate, thaw, and it goes down. */
    private static void room1Weight(Site site, Sculpt s) {
        hall(s, 10, 18, 50, 13, 9);
        PoolPlay.author(site, s, new PoolPlay.Pool("r1", FIRST, -7, FEET, 28, false, List.of(new BlockPos(-9, FEET, 25)), List.of(Direction.NORTH), new BlockPos(9, FEET + 1, 25), "r1_out"));
        dress(site, s, 10, 18, 50);
        site.arrival("room_1", 0.5, FEET, 20.5, 0);
    }

    /** Room 2 (z 58..92): the water climbs and falls now, and how high it stands when it freezes is where the floor is. */
    private static void room2Barrels(Site site, Sculpt s) {
        hall(s, 11, 58, 92, 15, 11);
        PoolPlay.author(site, s, new PoolPlay.Pool("r2", SECOND, -8, FEET, 69, true, List.of(new BlockPos(-10, FEET, 66)), List.of(Direction.NORTH), new BlockPos(10, FEET + 1, 66), "r2_out"));
        dress(site, s, 11, 58, 92);
        site.arrival("room_2", 0.5, FEET, 60.5, 0);
    }

    /** Room 3 (z 100..136): falling water turns the pieces of a shaft over a drop. Stop them when they lie in line. */
    private static void room3Shaft(Site site, Sculpt s) {
        ThawShaft.build(site, s, FEET);
        site.arrival("room_3", 0.5, FEET, 102.5, 0);
    }

    private static void hall(Sculpt s, int half, int z0, int z1, int top, int eaves) {
        Space.build(s, Sdf.slabRound(-half, FEET, z0, half, top, z1, 1), Space.gable(-half, half, eaves, 0.38), FEET, Space.Bays.STRAIGHT);
        s.box(-half, 0, z0, half, 0, z1, Blocks.SNOW_BLOCK);
    }

    /** A strip of planks to walk on between the doors and the pool, and what a pump station has standing about. */
    private static void dress(Site site, Sculpt s, int half, int z0, int z1) {
        for (int z : new int[] {z0 + 1, z1 - 1}) s.box(-2, 0, z - 1, 2, 0, z + 1, Blocks.SPRUCE_PLANKS);
        for (int side : new int[] {-1, 1}) {
            Halls.pipe(s, new Vec3(side * (half - 0.4), 8.5, z0 + 1), new Vec3(side * (half - 0.4), 8.5, z1 - 1), 0.8);
            Props.barrels(s, side * (half - 2), FEET, z1 - 2, side < 0 ? Direction.EAST : Direction.WEST);
        }
    }

    /** Room 4: Breather with a small fight (z 144..176). Tokens on ice; thaw it and they swim badly. */
    private static void room4BreatherFight(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-12, FEET, 144, 12, 14, 176, 1);
        Space.build(s, hall, Space.gable(-12, 12, 9, 0.38), FEET, Space.Bays.STRAIGHT);
        s.box(-12, 0, 144, 12, 0, 176, Blocks.SNOW_BLOCK);
        s.box(-7, -2, 152, 7, -1, 168, Blocks.WATER);
        s.box(-7, 0, 152, 7, 0, 168, Blocks.PACKED_ICE);
        site.stage("r4_thawed", o -> o.box(-7, 0, 152, 7, 0, 168, Blocks.WATER));

        thawLever(site, s, "r4_lever", -9, FEET, 150, Direction.EAST, live -> {
            boolean thawed = toggle(live, "r4");
            if (thawed) live.stage("r4_thawed");
            else live.unstage("r4_thawed");
            live.set(new BlockPos(-9, FEET + 1, 150), PoolBlocks.lever(Direction.EAST, !thawed));
            mist(live, 0, FEET + 1, 160, thawed);
        });
        site.supply("thaw_supply", 9, FEET, 148, Direction.WEST, SupplyKind.SUPPLY);
        List<Site.Spawn> spawns = List.of(
                ground(-4, FEET, 156), ground(4, FEET, 156),
                ground(-4, FEET, 164), ground(4, FEET, 164), ground(0, FEET, 160));
        site.fights.add(new Site.Fight("thaw_pond", box(-10, FEET, 148, 10, FEET + 6, 172),
                Halls.ids("r4_in"), Halls.ids("r4_out"), spawns, 6, 1, false, null, null).only("token"));
        lamps(s, 9, new int[] {150, 160, 170});
        site.arrival("room_4", 0.5, FEET, 146.5, 0);
    }

    /** Room 5 (z 184..224): two pools and one lever. While one is ice the other is water, and a wall with two gaps is between them. */
    private static void room5TwoPools(Site site, Sculpt s) {
        hall(s, 11, 184, 224, 15, 11);
        PoolPlay.author(site, s, new PoolPlay.Pool("r5", THIRD, -8, FEET, 191, true, List.of(new BlockPos(-10, FEET, 188), new BlockPos(10, FEET, 206)),
                List.of(Direction.NORTH, Direction.WEST), new BlockPos(10, FEET + 1, 188), "r5_out"));
        dress(site, s, 11, 184, 224);
        site.arrival("room_5", 0.5, FEET, 186.5, 0);
    }

    /** Room 6: Boss — The Boiler (z 232..276, 36 across). Ring of floor round a central freeze/thaw pool. */
    private static void room6BoilerBoss(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-18, FEET, 232, 18, 20, 276, 3);
        Space.build(s, hall, Space.gable(-18, 18, 11, 0.36), FEET, Space.Bays.STRAIGHT);
        s.box(-18, 0, 232, 18, 0, 276, Blocks.SNOW_BLOCK);

        // Central circular pool (radius 8) at (0, 254), frozen by default for walkability checks, thawed during fight.
        int pz = BoilerArena.POOL_Z;
        s.fill(Sdf.cylinder(0.5, pz + 0.5, BoilerArena.POOL_R + 0.5, -2, -1), com.killclaude.rooms.kit.Mix.of(Blocks.WATER));
        s.fill(Sdf.cylinder(0.5, pz + 0.5, BoilerArena.POOL_R + 0.5, 0, 0), com.killclaude.rooms.kit.Mix.of(Blocks.PACKED_ICE));
        site.stage("r6_thawed", o -> o.fill(Sdf.cylinder(0.5, pz + 0.5, BoilerArena.POOL_R + 0.5, 0, 0), com.killclaude.rooms.kit.Mix.of(Blocks.WATER)));

        // Two freeze/thaw levers (north & south of the pool) for Round 2 heated-lever mechanic.
        thawLever(site, s, "r6_lever_north", BOSS_LEVER_NORTH.getX(), FEET, BOSS_LEVER_NORTH.getZ(), Direction.SOUTH,
                live -> BoilerArena.flipLever(live, 0));
        thawLever(site, s, "r6_lever_south", BOSS_LEVER_SOUTH.getX(), FEET, BOSS_LEVER_SOUTH.getZ(), Direction.NORTH,
                live -> BoilerArena.flipLever(live, 1));

        for (int z : new int[] {240, 254, 268}) {
            s.set(-10, 10, z, Blocks.OCHRE_FROGLIGHT);
            s.set(10, 10, z, Blocks.OCHRE_FROGLIGHT);
        }
        s.set(0, 12, pz, Blocks.OCHRE_FROGLIGHT);

        List<Site.Spawn> spawns = List.of(
                ground(-11, FEET, pz), ground(11, FEET, pz),
                ground(0, FEET, pz - 11), ground(0, FEET, pz + 11));
        site.fights.add(new Site.Fight("boiler", box(-16, FEET, 235, 16, FEET + 8, 273),
                Halls.ids("boss_in"), Halls.ids("boss_out"), spawns, 0, 1, true, null, null));
        BoilerArena.build(site, "boiler", new Vec3(0.5, FEET, pz + 0.5));
        site.supply("boiler_pre", 13, FEET, 235, Direction.WEST, SupplyKind.SUPPLY);
        site.arrival("boss", 0.5, FEET, 235.5, 0);
    }

    private static void thawLever(Site site, Sculpt s, String id, int x, int feet, int z, Direction facing,
                                  java.util.function.Consumer<LiveSite> onFlip) {
        s.set(x, feet, z, Blocks.IRON_BLOCK);
        s.set(x, feet + 1, z, PoolBlocks.lever(facing, true));
        site.interacts.add(new Site.Interact(id, new BlockPos(x, feet + 1, z), (live, player) -> onFlip.accept(live)));
    }

    private static void mist(LiveSite live, int x, int y, int z, boolean thawed) {
        Vec3 w = live.site.world(new Vec3(x + 0.5, y, z + 0.5));
        live.sound(new BlockPos(x, y, z), thawed ? SoundEvents.BUCKET_EMPTY : SoundEvents.GLASS_PLACE, 1.2f, thawed ? 0.85f : 1.2f);
        live.level.sendParticles(ParticleTypes.CLOUD, w.x, w.y + 0.6, w.z, 25, 3.0, 0.5, 3.0, 0.03);
    }

    private static void lamps(Sculpt s, int topY, int[] zs) {
        for (int z : zs) {
            s.set(0, topY, z, Blocks.OCHRE_FROGLIGHT);
        }
    }
}
