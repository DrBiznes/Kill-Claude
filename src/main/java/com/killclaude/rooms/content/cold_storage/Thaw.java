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
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Thaw (docs/layers/cold_storage/README.md §4d): Cold Storage's sealed puzzle branch in the pump station.
 * One lever toggles each room between Frozen (solid ice, held fast) and Thawed (water, flows/floats/sinks).
 *
 * <ol>
 *   <li><b>The key in the ice</b>: thaw to sink the key onto the plate, freeze again to walk across.</li>
 *   <li><b>The barrel</b>: thaw so the barrel floats up with the water, freeze at height to step across.</li>
 *   <li><b>The wheel</b>: thaw so the waterfall turns the wheel and levels the bridge, freeze to cross.</li>
 *   <li><b>Breather with a small fight</b>: supplies + Tokens on ice that swim badly when thawed.</li>
 *   <li><b>Two pools</b>: one lever toggles two pools opposite each other (A frozen / B thawed).</li>
 *   <li><b>Boss — The Boiler</b>: central pool with two levers; freeze it while it wades in the water.</li>
 * </ol>
 */
public final class Thaw {
    private Thaw() {}

    public static final String ID = "thaw";
    /** Cold Storage's second sealed-branch plot (docs/layers/NEW_WORLD.md §1). */
    public static final BlockPos ORIGIN = new BlockPos(-1024, 112, -768);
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
        room1KeyInIce(site, s);
        room2Barrel(site, s);
        room3Wheel(site, s);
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

        site.camera("r1", -8, 6, 21, 0, 1, 40)
                .camera("r2", -8, 6, 61, 0, 2, 80)
                .camera("r3", -8, 7, 103, 0, 2, 122)
                .camera("r5", -9, 7, 188, 0, 1, 212)
                .camera("boss", -12, 9, 237, 0, 2, 256);
        return site;
    }

    /** Room 1: The key in the ice (z 18..50). Thaw to sink the heavy key onto the plate; freeze to walk across. */
    private static void room1KeyInIce(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-10, FEET, 18, 10, 13, 50, 1);
        Space.build(s, hall, Space.gable(-10, 10, 9, 0.38), FEET, Space.Bays.STRAIGHT);
        s.box(-10, 0, 18, 10, 0, 50, Blocks.SNOW_BLOCK);
        // Pool at x -6..6, z 29..41 (frozen by default so LevelChecks sees walkable ice, thaws to water).
        s.box(-7, -3, 28, 7, -3, 42, Blocks.POLISHED_DEEPSLATE);
        s.box(-6, -2, 29, 6, -1, 41, Blocks.WATER);
        s.box(-6, 0, 29, 6, 0, 41, Blocks.PACKED_ICE);
        // Heavy gold key suspended in the ice at (0, 1, 35) over copper plate at (0, -2, 35).
        s.set(0, FEET, 35, Blocks.GOLD_BLOCK);
        s.set(0, -2, 35, Blocks.CHISELED_COPPER);

        site.stage("r1_thawed", o -> {
            o.box(-6, 0, 29, 6, 0, 41, Blocks.WATER);
            o.set(0, FEET, 35, Sculpt.AIR);
            o.set(0, -1, 35, Blocks.GOLD_BLOCK);
            o.set(0, -2, 35, Blocks.OCHRE_FROGLIGHT);
        });

        thawLever(site, s, "r1_lever", -7, FEET, 24, Direction.EAST, live -> {
            boolean thawed = toggle(live, "r1");
            if (thawed) {
                live.stage("r1_thawed");
                if (live.facts().mark("thaw", "r1_solved")) {
                    live.openDoor("r1_out");
                    live.sound(new BlockPos(0, FEET, 35), SoundEvents.IRON_DOOR_OPEN, 1.2f, 0.9f);
                }
            } else {
                live.unstage("r1_thawed");
            }
            mist(live, 0, FEET + 1, 35, thawed);
        });
        lamps(s, 9, new int[] {24, 35, 46});
        s.text(6, FEET, 22, "killclaude.sign.thaw.r1", 2);
        site.arrival("room_1", 0.5, FEET, 20.5, 0);
    }

    /** Room 2: The barrel (z 58..92). Thaw to float the barrel up to the switch ledge; freeze to hold it in place. */
    private static void room2Barrel(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-10, FEET, 58, 10, 14, 92, 1);
        Space.build(s, hall, Space.gable(-10, 10, 9, 0.38), FEET, Space.Bays.STRAIGHT);
        s.box(-10, 0, 58, 10, 0, 92, Blocks.SNOW_BLOCK);
        s.box(-6, -2, 68, 6, -1, 82, Blocks.WATER);
        s.box(-6, 0, 68, 6, 0, 82, Blocks.PACKED_ICE);
        // Barrel in pool center
        s.box(-1, FEET, 74, 1, FEET + 1, 76, Blocks.BARREL);
        // Raised plate plinth on east wall with a stepped ice ledge (reachable when frozen at height)
        s.box(7, FEET, 73, 9, FEET + 1, 77, Blocks.PACKED_ICE);
        s.set(8, FEET + 2, 75, Blocks.LEVER.defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        site.interacts.add(new Site.Interact("r2_plate", new BlockPos(8, FEET + 2, 75), (live, player) -> {
            if (live.facts().mark("thaw", "r2_solved")) {
                live.openDoor("r2_out");
                live.sound(new BlockPos(8, FEET + 2, 75), SoundEvents.IRON_DOOR_OPEN, 1.2f, 0.9f);
            }
        }));

        site.stage("r2_thawed", o -> {
            o.box(-6, 0, 68, 6, 0, 82, Blocks.WATER);
            o.clear(-1, FEET, 74, 1, FEET + 1, 76);
            o.box(-1, FEET + 1, 74, 1, FEET + 2, 76, Blocks.BARREL);
        });
        thawLever(site, s, "r2_lever", -7, FEET, 64, Direction.EAST, live -> {
            boolean thawed = toggle(live, "r2");
            if (thawed) live.stage("r2_thawed");
            else live.unstage("r2_thawed");
            mist(live, 0, FEET + 1, 75, thawed);
        });
        lamps(s, 9, new int[] {64, 75, 86});
        site.arrival("room_2", 0.5, FEET, 60.5, 0);
    }

    /** Room 3: The wheel (z 100..136). Thaw so the waterfall turns the wheel and levels the bridge; freeze to lock it. */
    private static void room3Wheel(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-11, FEET, 100, 11, 15, 136, 1);
        Space.build(s, hall, Space.gable(-11, 11, 10, 0.38), FEET, Space.Bays.STRAIGHT);
        s.box(-11, 0, 100, 11, 0, 136, Blocks.SNOW_BLOCK);
        // Frozen waterfall on the east wall + timber bridge across the central channel
        s.box(9, FEET, 115, 10, FEET + 7, 121, Blocks.PACKED_ICE);
        s.box(-8, -2, 113, 8, -1, 123, Blocks.WATER);
        s.box(-8, 0, 113, 8, 0, 123, Blocks.PACKED_ICE);
        s.box(-3, 0, 113, 3, 0, 123, Blocks.SPRUCE_PLANKS);

        site.stage("r3_thawed", o -> {
            o.box(9, FEET, 115, 10, FEET + 7, 121, Blocks.WATER);
            o.box(-8, 0, 113, 8, 0, 123, Blocks.WATER);
            o.box(-3, 0, 113, 3, 0, 123, Blocks.SPRUCE_PLANKS);
        });
        thawLever(site, s, "r3_lever", -8, FEET, 107, Direction.EAST, live -> {
            boolean thawed = toggle(live, "r3");
            if (thawed) {
                live.stage("r3_thawed");
            } else {
                live.unstage("r3_thawed");
                if (live.facts().mark("thaw", "r3_solved")) {
                    live.openDoor("r3_out");
                    live.sound(new BlockPos(0, FEET, 124), SoundEvents.IRON_DOOR_OPEN, 1.2f, 0.9f);
                }
            }
            mist(live, 0, FEET + 1, 118, thawed);
        });
        lamps(s, 10, new int[] {106, 118, 130});
        site.arrival("room_3", 0.5, FEET, 102.5, 0);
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

    /** Room 5: Two pools (z 184..224). One lever toggles Pool A and Pool B opposite each other. */
    private static void room5TwoPools(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-11, FEET, 184, 11, 14, 224, 1);
        Space.build(s, hall, Space.gable(-11, 11, 9, 0.38), FEET, Space.Bays.STRAIGHT);
        s.box(-11, 0, 184, 11, 0, 224, Blocks.SNOW_BLOCK);
        // Pool A (z 192..200) and Pool B (z 208..216), middle snow island z 201..207
        s.box(-8, -2, 192, 8, -1, 200, Blocks.WATER);
        s.box(-8, 0, 192, 8, 0, 200, Blocks.PACKED_ICE);
        s.box(-8, -2, 208, 8, -1, 216, Blocks.WATER);
        s.box(-8, 0, 208, 8, 0, 216, Blocks.PACKED_ICE);

        site.stage("r5_flip", o -> {
            o.box(-8, 0, 192, 8, 0, 200, Blocks.WATER);
            o.box(-8, 0, 208, 8, 0, 216, Blocks.PACKED_ICE);
        });
        java.util.function.Consumer<LiveSite> toggleFn = live -> {
            boolean flipped = toggle(live, "r5");
            if (flipped) {
                live.stage("r5_flip");
                if (live.facts().mark("thaw", "r5_solved")) {
                    live.openDoor("r5_out");
                    live.sound(new BlockPos(0, FEET, 220), SoundEvents.IRON_DOOR_OPEN, 1.2f, 0.9f);
                }
            } else {
                live.unstage("r5_flip");
            }
            mist(live, 0, FEET + 1, 204, flipped);
        };
        thawLever(site, s, "r5_lever_a", -8, FEET, 188, Direction.EAST, toggleFn);
        thawLever(site, s, "r5_lever_b", -8, FEET, 204, Direction.EAST, toggleFn);
        lamps(s, 9, new int[] {189, 204, 219});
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
        s.set(x, feet + 1, z, Blocks.LEVER.defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, facing));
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
