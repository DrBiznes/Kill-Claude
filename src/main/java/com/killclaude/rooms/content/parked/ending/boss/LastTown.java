package com.killclaude.rooms.content.parked.ending.boss;

import com.killclaude.layout.Layer;
import com.killclaude.rooms.content.hub.Homestead;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Volume;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Where the last fight is (docs/FINALE.md §2): the hub's yard and the houses round it, torn out of its island and hanging in the
 * open. It is cut from the hub's own plan, so it is always the town the party knows. The town itself is never touched.
 * Coordinates are the hub's: x is east, z is south, and the yard lies round (0, 0).
 */
public final class LastTown {
    private LastTown() {}

    public static final String ID = "last_town";
    public static final Layer LAYER = Layer.stage(ID, LastTown::build);
    public static final BlockPos ORIGIN = new BlockPos(-2048, 0, -2048);

    /** Where feet go in the yard. */
    public static final int FLOOR = Homestead.YARD + 1;
    /** The arena's middle, and how far it goes. */
    public static final Vec3 MIDDLE = new Vec3(0.5, FLOOR, 0.5);
    public static final double RADIUS = 24;
    /** Where he sits, and where he stands afterwards: in a hole. He looks south. */
    public static final Vec3 HIS_PLACE = new Vec3(0.5, FLOOR, -13.5);
    static final double HOLE = 8.5;
    /** The blocks deleted in the third part: out to here, and this deep. */
    static final int DELETED = 30;

    /** What falls out of a special delivery. Plain, and nothing opens when it is clicked. */
    public static final Block CRATE = Blocks.STRIPPED_OAK_WOOD;

    /** The houses he wears: round by round, and the last one on his chest. */
    static final List<String> HOUSES = List.of("class_hall", "world_workshop", "claude_house");
    /** How far the piece of town goes. */
    private static final double EDGE = 84;

    /** Everything about one is in {@link LastFight}. */
    public static Site build() {
        Site whole = Levels.get("homestead_before").join();
        Site site = new Site(ID, ORIGIN, 0x1A57L);
        cut(whole.volume, site.volume);
        yard(site.volume);
        for (String house : HOUSES) tear(site, Homestead.plot(house));
        table(site);
        porch(site, "porch_1", 1);
        porch(site, "porch_2", -1);
        int ground = FLOOR - 1;
        while (site.volume.isAir(0, ground, 31)) ground--;
        site.arrival("in", 0.5, ground + 1, 31.5, 180);
        for (int z = -9; z < 9; z++) {
            double half = Math.sqrt(81 - (z + 0.5) * (z + 0.5));
            site.pits.add(new AABB(0.5 - half, FLOOR - 10, z - 14, 0.5 + half, FLOOR - 4, z - 13));
        }
        whole(site);
        site.pits.add(Site.box(-300, -48, -300, 300, FLOOR - 14, 300));
        site.camera("front", 0.5, FLOOR + 14, 42, 0.5, FLOOR + 3, -8);
        site.camera("yard", 20, FLOOR + 9, 22, -4, FLOOR, -8);
        site.camera("above", 0.5, FLOOR + 90, 60, 0.5, FLOOR, 0);
        site.camera("side", 120, FLOOR + 10, 90, 0, FLOOR - 8, 0);
        site.camera("arrival", 0.5, ground + 2.6, 31.5, 0.5, FLOOR + 3, -14);
        site.onSetup.add(LastTown::begin);
        return site;
    }

    /** The table lies over the hole until his mask is off, and he waits for the party. */
    private static void begin(LiveSite live) {
        live.stage("table");
        live.play(new Waiting(live));
    }

    // ---- The piece of land ----------------------------------------------------------------------

    /** How deep the land goes at this distance from the middle, or 0 beyond its edge. */
    private static double depth(int x, int z) {
        double far = Math.hypot(x, z), edge = EDGE + (Noise.at(811, x / 13.0, 0, z / 13.0) - 0.5) * 22;
        if (far > edge) return 0;
        return 5 + 20 * (1 - Math.pow(far / edge, 2)) + Noise.at(812, x / 6.0, 0, z / 6.0) * 7;
    }

    private static void cut(Volume from, Volume to) {
        from.forEachSection((key, states) -> {
            int sx = SectionPos.x(key) << 4, sy = SectionPos.y(key) << 4, sz = SectionPos.z(key) << 4;
            if (Math.hypot(sx + 8, sz + 8) > EDGE + 28) return;
            for (int i = 0; i < 4096; i++) {
                BlockState state = states[i];
                if (state == null || state.isAir()) continue;
                int x = sx + (i & 15), y = sy + (i >> 8), z = sz + (i >> 4 & 15);
                double deep = depth(x, z);
                // Water would hang there in walls.
                if (deep == 0 || y < Homestead.YARD - deep || !state.getFluidState().isEmpty()) continue;
                // Without the ditches the fields would dry out bit by bit while people are here.
                if (state.is(Blocks.FARMLAND)) state = state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.MOISTURE, 0);
                // Sand with nothing under it would fall.
                boolean hangs = state.getBlock() instanceof FallingBlock && y - 1 < Homestead.YARD - deep;
                to.set(x, y, z, hangs ? Blocks.SANDSTONE.defaultBlockState() : state);
            }
        });
        from.blockEntities().long2ObjectEntrySet().forEach(entry -> {
            BlockPos at = BlockPos.of(entry.getLongKey());
            if (!to.isAir(at.getX(), at.getY(), at.getZ())) to.blockEntity(at.getX(), at.getY(), at.getZ(), entry.getValue().copy());
        });
    }

    /** What is left of the lawn, by one noise for bare ground and one for how it was torn. */
    private static Block ground(int x, int z) {
        if (Noise.at(815, x / 6.0, 0, z / 6.0) < 0.5) return Blocks.GRASS_BLOCK;
        double torn = Noise.at(817, x / 3.0, 0, z / 3.0);
        return torn < 0.4 ? Blocks.COARSE_DIRT : torn < 0.62 ? Blocks.ROOTED_DIRT : Blocks.GRAVEL;
    }

    /** Level, open to the sky, and with the hole he will stand in. */
    private static void yard(Volume v) {
        int out = (int) RADIUS + 5;
        for (int x = -out; x <= out; x++) {
            for (int z = -out; z <= out; z++) {
                double far = Math.hypot(x, z);
                if (far > RADIUS + 1.5 + Noise.at(813, x / 4.0, 0, z / 4.0) * 3) continue;
                for (int y = FLOOR; y < FLOOR + 90; y++) clear(v, x, y, z);
                boolean hole = Math.hypot(x, z + 14) < HOLE + (Noise.at(814, x / 3.0, 0, z / 3.0) - 0.5) * 1.5;
                int bottom = (int) (Homestead.YARD - depth(x, z));
                for (int y = bottom; y < FLOOR; y++) {
                    if (hole && y > FLOOR - 9) clear(v, x, y, z);
                    else if (hole && y == FLOOR - 9) v.set(x, y, z, Blocks.BLACK_CONCRETE.defaultBlockState());
                    else if (y == FLOOR - 1) v.set(x, y, z, ground(x, z).defaultBlockState());
                    else if (v.isOpen(x, y, z)) v.set(x, y, z, (y > FLOOR - 5 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
                }
            }
        }
    }

    private static void clear(Volume v, int x, int y, int z) {
        if (v.get(x, y, z) == null) return;
        v.set(x, y, z, null);
        v.blockEntities().remove(BlockPos.asLong(x, y, z));
    }

    /** Takes a house out of the ground. What stood there comes back as the stage {@code mend_<id>}. */
    private static void tear(Site site, Plot plot) {
        Volume v = site.volume;
        Map<BlockPos, BlockState> stood = new LinkedHashMap<>();
        int r = plot.radius() + 1;
        if (plot.id().equals(CELLAR)) fill(v, plot, stood);
        for (int y = plot.y(); y < plot.y() + 48; y++) {
            for (int x = plot.x() - r; x <= plot.x() + r; x++) {
                for (int z = plot.z() - r; z <= plot.z() + r; z++) {
                    double far = Math.hypot(x - plot.x(), z - plot.z());
                    BlockState state = v.get(x, y, z);
                    if (far > r || state == null || state.isAir()) continue;
                    boolean told = v.blockEntities().containsKey(BlockPos.asLong(x, y, z));
                    if (!told) stood.putIfAbsent(new BlockPos(x, y, z), state);
                    if (y == plot.y()) v.set(x, y, z, (Noise.at(816, x / 3.0, 0, z / 3.0) > 0.5 || v.isAir(x, y - 1, z) ? Blocks.COARSE_DIRT : Blocks.GRAVEL).defaultBlockState());
                    else clear(v, x, y, z);
                }
            }
        }
        site.stages.put("mend_" + plot.id(), new Site.Stage("mend_" + plot.id(), stood));
    }

    /** The workshop has a floor under its floor (HubWorlds). It comes back with the house; until then nobody falls into it. */
    private static final String CELLAR = "world_workshop";
    private static final int CELLAR_DEEP = 9;

    private static void fill(Volume v, Plot plot, Map<BlockPos, BlockState> stood) {
        int r = plot.radius() + 1;
        for (int x = plot.x() - r; x <= plot.x() + r; x++) {
            for (int z = plot.z() - r; z <= plot.z() + r; z++) {
                if (Math.hypot(x - plot.x(), z - plot.z()) > r) continue;
                for (int y = plot.y() - CELLAR_DEEP; y <= plot.y(); y++) {
                    if (!v.isOpen(x, y, z)) continue;
                    BlockState state = v.get(x, y, z);
                    boolean told = v.blockEntities().containsKey(BlockPos.asLong(x, y, z));
                    stood.put(new BlockPos(x, y, z), state == null || told ? Blocks.AIR.defaultBlockState() : state);
                    clear(v, x, y, z);
                    v.set(x, y, z, (y == plot.y() ? Blocks.COARSE_DIRT : y > plot.y() - 4 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
                }
            }
        }
    }

    // ---- What is only there for a while ------------------------------------------------------------

    /** Green felt in a wooden rim, as big as the yard. */
    private static void table(Site site) {
        site.stage("table", s -> {
            int out = (int) RADIUS + 1;
            for (int x = -out; x <= out; x++) {
                for (int z = -out; z <= out; z++) {
                    double far = Math.hypot(x, z);
                    if (far > RADIUS + 0.4) continue;
                    BlockState top = (far > RADIUS - 1 ? Blocks.STRIPPED_DARK_OAK_WOOD : far > RADIUS - 2 || Math.abs(far - 9) < 0.5 ? Blocks.WHITE_CONCRETE : Blocks.GREEN_CONCRETE).defaultBlockState();
                    s.set(x, FLOOR - 1, z, top);
                    if (site.volume.isAir(x, FLOOR - 2, z)) s.set(x, FLOOR - 2, z, Blocks.DARK_OAK_PLANKS);
                }
            }
        });
    }

    /** Grass over the hole, for when everything is mended. */
    private static void whole(Site site) {
        site.stage("whole", s -> {
            for (int x = -12; x <= 12; x++) {
                for (int z = -26; z <= -2; z++) {
                    if (Math.hypot(x, z + 14) > 11 || !site.volume.isAir(x, FLOOR - 1, z)) continue;
                    s.set(x, FLOOR - 1, z, Blocks.GRASS_BLOCK);
                    s.set(x, FLOOR - 2, z, Blocks.DIRT);
                }
            }
        });
    }

    /** A corner of a mended house that comes to stand in the yard: a wall against the light and a roof against what falls. */
    private static void porch(Site site, String id, int side) {
        site.stage(id, s -> {
            for (int along = -3; along <= 3; along++) {
                for (int out = 0; out < 4; out++) {
                    int x = side * 15 + along, z = 6 + out;
                    for (int y = FLOOR; y < FLOOR + 4; y++) {
                        boolean wall = out == 0, post = out == 3 && Math.abs(along) == 3;
                        if (post) s.set(x, y, z, Blocks.STRIPPED_OAK_LOG);
                        else if (wall) s.set(x, y, z, Math.abs(along) == 3 ? Blocks.STRIPPED_OAK_LOG : y == FLOOR ? Blocks.STONE_BRICKS : side > 0 ? Blocks.WHITE_TERRACOTTA : Blocks.SPRUCE_PLANKS);
                    }
                    s.set(x, FLOOR + 4, z, Blocks.ORANGE_TERRACOTTA.defaultBlockState());
                }
            }
        });
    }

    // ---- The tower ---------------------------------------------------------------------------------

    /** One block of the way up. Its blocks are laid together. */
    record Step(int number, Vec3 feet, Map<BlockPos, BlockState> blocks, int landing) {}

    static final int LANDINGS = 4, RISE = 10, STEPS = RISE * 2;
    private static final double OUT = 13;
    static final double LANDING_WIDE = 6.5;

    /** From the ground to the last landing, in order. A landing comes after every {@value #STEPS} steps, and its number is in the last of them. */
    static List<Step> tower() {
        List<Step> steps = new java.util.ArrayList<>();
        // Begins in the south, where the party stands, and goes round to the east.
        double angle = Math.PI / 2;
        java.util.Set<BlockPos> taken = new java.util.HashSet<>();
        // Which step a column belongs to, by how high it is: two steps never lie over each other in one.
        Map<Long, Integer> columns = new java.util.HashMap<>();
        for (int landing = 1; landing <= LANDINGS; landing++) {
            for (int i = 1; i <= STEPS; i++) {
                angle -= 1.05 / OUT;
                int half = (landing - 1) * STEPS + i;
                steps.add(step(steps.size(), angle, half, taken, columns));
            }
            angle -= LANDING_WIDE / OUT;
            Vec3 middle = around(angle, FLOOR + landing * RISE);
            Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
            int wide = (int) LANDING_WIDE + 1;
            for (int x = -wide; x <= wide; x++) {
                for (int z = -wide; z <= wide; z++) {
                    BlockPos at = BlockPos.containing(middle.x + x, FLOOR + landing * RISE - 1, middle.z + z);
                    double far = Math.hypot(at.getX() + 0.5 - middle.x, at.getZ() + 0.5 - middle.z);
                    if (far > LANDING_WIDE) continue;
                    blocks.put(at, (far > LANDING_WIDE - 1 ? Blocks.STRIPPED_OAK_WOOD : Blocks.ORANGE_TERRACOTTA).defaultBlockState());
                }
            }
            blocks.keySet().removeAll(taken);
            taken.addAll(blocks.keySet());
            steps.add(new Step(steps.size(), middle, blocks, landing));
            angle -= LANDING_WIDE / OUT;
        }
        return steps;
    }

    private static Vec3 around(double angle, double y) {
        return new Vec3(0.5 + Math.cos(angle) * OUT, y, 0.5 + Math.sin(angle) * OUT);
    }

    /** @param half how many half blocks over the yard its top is */
    private static Step step(int number, double angle, int half, java.util.Set<BlockPos> taken, Map<Long, Integer> columns) {
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        int y = FLOOR + (half - 1) / 2;
        BlockState state = Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, half % 2 == 1 ? SlabType.BOTTOM : SlabType.DOUBLE);
        for (double out = OUT - 1.5; out <= OUT + 1.5; out += 0.5) {
            for (double turn = -0.55; turn <= 0.55; turn += 0.55) {
                double a = angle + turn / OUT;
                BlockPos at = BlockPos.containing(0.5 + Math.cos(a) * out, y, 0.5 + Math.sin(a) * out);
                // The step before keeps what it has.
                long column = BlockPos.asLong(at.getX(), 0, at.getZ());
                if (taken.contains(at) || half - columns.getOrDefault(column, -99) < 10 && columns.getOrDefault(column, -99) != half) continue;
                columns.put(column, half);
                blocks.put(at, state);
            }
        }
        taken.addAll(blocks.keySet());
        return new Step(number, around(angle, FLOOR + half / 2.0), blocks, 0);
    }

    /** Everywhere in the yard, for whoever has to know who takes part. */
    static AABB arena() {
        return new AABB(MIDDLE, MIDDLE).inflate(RADIUS - 1, 0, RADIUS - 1).setMinY(FLOOR - 2).setMaxY(FLOOR + 8);
    }
}
