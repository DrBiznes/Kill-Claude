package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.KcIds;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Claude's house and garden on an island in the sky (docs/HUB.md). One plan, built twice: as Claude made it, and
 * {@code off}, the way it looks before he is saved. Everything a player needs stands in the same place in both, so what
 * is wrong with the first one only becomes clear in the second. Every fault is behind {@code off}.
 *
 * <p>Arrival in the south, looking north: the tree in the middle, the gate behind it, the class hall to the east, the
 * house to the west, the practice range in the south-east.
 */
public final class HubPlan {
    /** The ground block's Y. Feet stand one above. */
    public static final int G = 80;
    private static final int F = G + 1;
    /** Feet on the gate's terrace. */
    public static final int TERRACE = G + 6;
    private static final int GATE_Z = -45;
    /** Stand in here once the gate is open and you go. */
    public static final AABB GATE = Site.box(-5, TERRACE, GATE_Z - 2, 5, TERRACE + 10, GATE_Z + 2);
    public static final Vec3 GATE_CENTRE = new Vec3(0.5, TERRACE + 6.5, GATE_Z + 0.5);
    public static final double GATE_RADIUS = 6.5;
    /** The middle of the row a party waits in, feet on the ground; it runs east to west, two blocks deep. Kept clear, as is the way to {@link #MEET_CAMERA}. */
    public static final Vec3 MEET = new Vec3(0.5, F, 48.5);
    /** Where the invite screen looks from, over the landing stage, and what it looks at: the row, the tree and the gate behind it. */
    public static final Vec3 MEET_CAMERA = new Vec3(0.5, F + 1.75, 55.5), MEET_LOOK = new Vec3(0.5, F + 2.1, 48.5);
    /** Only there in playground mode. */
    public static final BlockPos DEV_RETURN = new BlockPos(7, F + 1, 49);

    // The class hall and the house, wall to wall.
    static final int HX0 = 24, HX1 = 46, HZ0 = -14, HZ1 = 14, WX0 = -46, WX1 = -25, WZ0 = -9, WZ1 = 9;

    private final boolean off;
    private final Site site;
    private final Sculpt s;
    private final Mix wall, roof, floor, path;

    private HubPlan(boolean off) {
        this.off = off;
        this.site = new Site(off ? "hub_before" : "hub", BlockPos.ZERO, 5600);
        site.dimension = off ? KcIds.HUB_BEFORE : KcIds.HUB;
        this.s = site.sculpt;
        Mix plaster = Mix.patches(Blocks.SMOOTH_SANDSTONE, 5, Blocks.WHITE_TERRACOTTA, 1, Blocks.SMOOTH_SANDSTONE, 3, Blocks.BIRCH_PLANKS, 1);
        // The renovation (docs/STORY.md §3): mostly right, with a flat gray patch where a wall used to be.
        this.wall = !off ? plaster : Mix.patches(Blocks.GRAY_CONCRETE, 1, Blocks.SMOOTH_SANDSTONE, 6, Blocks.WHITE_TERRACOTTA, 1, Blocks.SMOOTH_SANDSTONE, 4, Blocks.TUFF_BRICKS, 1);
        this.roof = Mix.of(Blocks.WAXED_CUT_COPPER);
        this.floor = off ? Mix.uniform(Blocks.OAK_PLANKS, 14, Blocks.JUNGLE_PLANKS, 1) : Mix.of(Blocks.OAK_PLANKS);
        this.path = off ? Mix.patches(Blocks.PACKED_MUD, 3, Blocks.MUD_BRICKS, 3, Blocks.SMOOTH_SANDSTONE, 3, Blocks.GRAY_CONCRETE, 1)
                : Mix.patches(Blocks.PACKED_MUD, 3, Blocks.MUD_BRICKS, 3, Blocks.SMOOTH_SANDSTONE, 3);
    }

    public static Site build() {
        return new HubPlan(false).make();
    }

    public static Site buildBefore() {
        return new HubPlan(true).make();
    }

    private Site make() {
        island();
        plaza();
        paths();
        gate();
        classHall();
        house();
        range();
        pond();
        arrival();
        cottages();
        lookout();
        nook();
        earlyBuilds();
        garden();
        if (off) renovations();
        cameras();
        places();
        return site;
    }

    // ---- Ground -----------------------------------------------------------------------------

    private static double edge(int x, int z) {
        double a = Math.atan2(z, x);
        return 61 + 5 * Math.sin(a * 3 + 0.8) + 3 * Math.sin(a * 7) + 2 * Math.sin(a * 13 + 2);
    }

    /** How far outside a box, 0 inside. */
    private static double away(int x, int z, int x0, int z0, int x1, int z1) {
        return Math.hypot(Math.max(0, Math.max(x0 - x, x - x1)), Math.max(0, Math.max(z0 - z, z - z1)));
    }

    /** Low rises between the places that need to be flat. */
    private int height(int x, int z) {
        double flat = Math.min(Math.hypot(x, z) - 19, away(x, z, -5, -60, 5, 60));
        flat = Math.min(flat, away(x, z, HX0 - 6, HZ0 - 2, HX1 + 3, HZ1 + 2));
        flat = Math.min(flat, away(x, z, WX0 - 3, WZ0 - 3, WX1 + 6, WZ1 + 3));
        flat = Math.min(flat, away(x, z, 14, 20, 47, 44));
        flat = Math.min(flat, away(x, z, -60, 20, 47, 44));
        double t = Math.max(0, Math.min(1, flat / 9));
        double hill = Noise.at(s.seed, x / 13.0, 0, z / 13.0) * 7 * t * t * (3 - 2 * t);
        if (off) hill = Math.round(hill / 2) * 2;
        return G + (int) hill;
    }

    private void island() {
        Mix rock = Mix.patches(Blocks.STONE, 4, Blocks.ANDESITE, 2, Blocks.CALCITE, 1, Blocks.STONE, 2, Blocks.TUFF, 2);
        for (int x = -74; x <= 74; x++) {
            for (int z = -74; z <= 74; z++) {
                double r = edge(x, z), d = Math.hypot(x, z) / r;
                if (d > 1) continue;
                int top = height(x, z);
                double spike = Noise.at(s.seed + 9, x / 6.0, 0, z / 6.0);
                int bottom = G - 4 - (int) ((1 - Math.pow(d, 1.6)) * (22 + 26 * spike) + spike * 4);
                for (int y = bottom; y <= top; y++) {
                    if (y == top) s.set(x, y, z, Blocks.GRASS_BLOCK);
                    else if (y >= top - 3) s.set(x, y, z, Blocks.DIRT);
                    else s.set(x, y, z, rock);
                }
            }
        }
    }

    // ---- The middle ---------------------------------------------------------------------------

    private void plaza() {
        for (int x = -16; x <= 16; x++) {
            for (int z = -16; z <= 16; z++) {
                double d = Math.hypot(x, z);
                if (d > 15.5) continue;
                // Twelve rays running out from the tree: the pattern is only whole in one of the two versions.
                double turn = Math.atan2(z, x) / (Math.PI * 2) * 12 + (off && d > 10 ? 0.37 : 0);
                boolean ray = Math.abs(turn - Math.round(turn)) < 0.9 / Math.max(d, 1) + 0.03;
                if (d > 14.4) s.set(x, G, z, Blocks.MUD_BRICKS);
                else if (d > 5.5 && ray) s.set(x, G, z, Blocks.WAXED_CUT_COPPER);
                else s.set(x, G, z, Mix.patches(Blocks.SMOOTH_SANDSTONE, 5, Blocks.CUT_SANDSTONE, 2));
            }
        }
        // A round bed for the tree, with a seat all the way round.
        for (int x = -7; x <= 7; x++) {
            for (int z = -7; z <= 7; z++) {
                double d = Math.hypot(x, z);
                if (d <= 4.4) s.set(x, F, z, Blocks.MOSS_BLOCK);
                else if (d <= 5.4) {
                    Direction in = Direction.getNearest(-x, 0, -z);
                    if (off && Math.floorMod(x * 7 + z * 3, 11) == 0) in = in.getClockWise();
                    s.set(x, F, z, stairs(Blocks.SPRUCE_STAIRS, in, false));
                }
            }
        }
        tree();
        for (int i = 0; i < 8; i++) {
            double a = (i + 0.5) * Math.PI / 4;
            lamp((int) Math.round(Math.cos(a) * 13), F, (int) Math.round(Math.sin(a) * 13));
        }
    }

    private void tree() {
        BlockState bark = Blocks.CHERRY_WOOD.defaultBlockState(), leaf = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        Mix wood = Mix.of(bark);
        s.fill(Sdf.lathe(0.5, 0.5, 4, F, F + 14, y -> 1.5 + 2.2 * Math.exp(-(y - F) / 2.2)), wood);
        int limbs = 7;
        for (int i = 0; i < limbs; i++) {
            double a = i * Math.PI * 2 / limbs + 0.4, reach = 9 + 3 * Math.sin(i * 2.1), up = 8 + i % 3 * 2;
            Vec3 from = new Vec3(0.5, F + up - 1, 0.5), knee = new Vec3(0.5 + Math.cos(a) * reach * 0.55, F + up + 3, 0.5 + Math.sin(a) * reach * 0.55),
                    tip = new Vec3(0.5 + Math.cos(a + 0.2) * reach, F + up + 6, 0.5 + Math.sin(a + 0.2) * reach);
            // One limb was never attached.
            if (off && i == 2) from = knee.add(0, 1.5, 0);
            s.fill(Sdf.tube(0.95, from, knee, tip), wood);
            if (off && (i == 2 || i == 5)) {
                // Leaves as boxes: the idea of a tree.
                s.fillAir(Sdf.box(tip.x - 5, tip.y - 1, tip.z - 5, tip.x + 5, tip.y + 4, tip.z + 5), Mix.of(leaf));
            } else {
                s.fillAir(Sdf.ellipsoid(tip.x, tip.y + 1, tip.z, 6.2, 3.6, 6.2).rough(s.seed + i, 2.4, 1.1), Mix.of(leaf));
            }
        }
        s.fillAir(Sdf.ellipsoid(0.5, F + 19, 0.5, 8, 5, 8).rough(s.seed + 50, 2.6, 1.2), Mix.of(leaf));
        // Lanterns on chains under the crown.
        for (int i = 0; i < 14; i++) {
            double a = i * 2.4, r = 5 + i % 4 * 1.8;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            for (int y = F + 7; y < F + 20; y++) {
                if (s.v.isAir(x, y, z)) continue;
                int len = 1 + i % 3;
                for (int k = 1; k <= len; k++) s.set(x, y - k, z, Blocks.CHAIN);
                // Some of these hang from a chain, and some stand on the air under one.
                s.set(x, y - len - 1, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, !(off && i % 5 == 0)));
                break;
            }
        }
    }

    // ---- Paths and small things -----------------------------------------------------------------

    private void trail(double width, Vec3... points) {
        s.paint(Sdf.tube(width, points).and(Sdf.box(-70, G, -70, 70, G, 70)), path);
    }

    private static Vec3 at(double x, double z) {
        return new Vec3(x, G + 0.5, z);
    }

    private void paths() {
        trail(2.8, at(0.5, 14), at(0.5, 50));
        // The way to the gate, two blocks to one side of where the stairs are.
        double shift = off ? 2 : 0;
        trail(2.8, at(0.5 + shift, -14), at(0.5 + shift, -29));
        trail(2.8, at(14, 0.5), at(HX0, 0.5));
        trail(2.8, at(-14, 0.5), at(WX1, 0.5));
        trail(1.9, at(10, 10), at(17, 18), at(24, 24));
        trail(1.6, at(-9, 11), at(-15, 21), at(-16, 30));
        trail(1.6, at(-10, -10), at(-18, -20), at(-26, -27));
        trail(1.6, at(10, -10), at(18, -20), at(27, -30));
        for (int z = 20; z <= 36; z += 8) {
            lamp(-4, F, z);
            lamp(5, F, z);
        }
        for (int i = 0; i < 2; i++) for (int x : new int[] {-20, 20}) lamp(x, F, i == 0 ? -4 : 5);
    }

    private void lamp(int x, int y, int z) {
        y = s.top(x, z, y + 8, y - 6) + 1;
        double odd = off ? s.roll(x, 0, z, 7) : 1;
        s.set(x, y, z, Blocks.MUD_BRICK_WALL);
        s.set(x, y + 1, z, Blocks.SPRUCE_FENCE);
        s.set(x, y + 2, z, Blocks.SPRUCE_FENCE);
        // One lamp in five has been made more efficient.
        s.set(x, y + 3, z, odd < 0.22 ? Blocks.SEA_LANTERN : Blocks.LANTERN);
        if (odd < 0.1) s.set(x, y + 2, z, Sculpt.AIR);
    }

    private void bench(int x, int y, int z, Direction looks) {
        Direction right = looks.getClockWise();
        for (int i = -1; i <= 1; i++) {
            int px = x + right.getStepX() * i, pz = z + right.getStepZ() * i;
            s.set(px, y, pz, stairs(Blocks.SPRUCE_STAIRS, off && i == 1 ? looks : looks.getOpposite(), false));
        }
    }

    // ---- The gate -----------------------------------------------------------------------------

    private void gate() {
        Mix stone = off ? Mix.patches(Blocks.TUFF_BRICKS, 1, Blocks.SMOOTH_SANDSTONE, 5, Blocks.CUT_SANDSTONE, 2, Blocks.CALCITE, 1) : Mix.patches(Blocks.SMOOTH_SANDSTONE, 4, Blocks.CUT_SANDSTONE, 2, Blocks.CALCITE, 1);
        // A terrace on a buttressed foot, the last bit of it out over nothing.
        s.fill(Sdf.slabRound(-13, G - 6, -53, 13, G + 5, -34, 5), stone);
        s.fill(Sdf.cone(0.5, -44, 3, 10, G - 26, G - 6), Mix.patches(Blocks.STONE, 3, Blocks.ANDESITE, 1));
        s.clear(-13, TERRACE, -53, 13, TERRACE + 16, -34);
        s.fill(Sdf.slabRound(-10, G + 5, -50, 10, G + 5, -36, 4), path);
        s.flight(-4, F, -29, Direction.NORTH, 9, 5, Blocks.SANDSTONE_STAIRS, stone);
        for (int side : new int[] {-6, 6}) {
            s.box(side, F, -33, side, G + 7, -30, stone);
            s.set(side, G + 8, -30, Blocks.LANTERN);
        }
        s.ringRail(0.5, -43.5, 13.5, TERRACE, Blocks.SPRUCE_FENCE.defaultBlockState(), a -> a > 0.6 && a < 2.6);
        // The ring. In the wrong version the two ends do not find each other at the top.
        double cy = GATE_CENTRE.y, cz = GATE_CENTRE.z;
        Mix ring = Mix.uniform(Blocks.WAXED_CUT_COPPER, 5, Blocks.WAXED_COPPER_BLOCK, 3);
        s.fill(Sdf.of(new double[] {-10, cy - 10, cz - 3, 11, cy + 10, cz + 3}, (x, y, z) -> {
            double jog = off && x > 1.5 && y > cy + 2 ? 1.6 : 0;
            return Math.hypot(Math.hypot(x - 0.5, y - cy - jog) - 7.8, z - cz - jog) - 1.25;
        }), ring);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            int x = (int) Math.floor(0.5 + Math.cos(a) * 7.8), y = (int) Math.floor(cy + Math.sin(a) * 7.8);
            if (y > TERRACE) s.set(x, y, (int) Math.floor(cz) + (off && i > 0 && i < 3 ? 1 : 0), off && i % 3 == 1 ? Blocks.SEA_LANTERN : Blocks.SHROOMLIGHT);
        }
        s.box(-3, G + 5, GATE_Z - 1, 3, G + 5, GATE_Z + 1, Blocks.WAXED_COPPER_BLOCK);
        s.clear(-3, TERRACE, GATE_Z - 1, 3, TERRACE + 1, GATE_Z + 1);
        for (int x : new int[] {-10, 10}) {
            planter(x - 1, TERRACE, -43, x + 1, -41);
            bench(x < 0 ? -9 : 9, TERRACE, -48, x < 0 ? Direction.EAST : Direction.WEST);
        }
        // The wall of requests: one card a world. The first is face up, and Claude hands it out.
        s.box(5, TERRACE, -38, 9, TERRACE, -38, Blocks.SPRUCE_PLANKS);
        s.box(5, TERRACE + 1, -38, 9, TERRACE + 3, -38, Blocks.STRIPPED_SPRUCE_LOG);
        s.box(4, TERRACE + 4, -38, 10, TERRACE + 4, -38, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
        for (int i = 0; i < 9; i++) s.wallSign(5 + i % 5, TERRACE + 3 - i / 5, -37, Direction.SOUTH, "killclaude.hub.card." + (i + 1), 4);
        if (off) {
            scaffold(-10, TERRACE, -45, 7);
            s.sign(-8, TERRACE, -42, Direction.SOUTH, "killclaude.hub.order.gate", 4);
        }
        site.labels.put("host", new Vec3(3.5, TERRACE, -37.5));
    }

    private String key(String what) {
        return "killclaude.hub." + (off ? "before." : "after.") + what;
    }

    private void planter(int x0, int y, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean rim = x == x0 || x == x1 || z == z0 || z == z1;
                s.set(x, y, z, rim ? Blocks.MUD_BRICKS : Blocks.MOSS_BLOCK);
                if (!rim) flower(x, y + 1, z);
            }
        }
    }

    private void flower(int x, int y, int z) {
        Block[] kinds = {Blocks.ORANGE_TULIP, Blocks.PINK_TULIP, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.ALLIUM, Blocks.AZURE_BLUET, Blocks.FLOWERING_AZALEA, Blocks.LILY_OF_THE_VALLEY};
        s.set(x, y, z, kinds[(int) (Noise.at(s.seed + 3, x / 3.0, 0, z / 3.0) * 0.6 * kinds.length + s.roll(x, y, z, 5) * 0.4 * kinds.length)]);
    }

    // ---- Houses -------------------------------------------------------------------------------

    /**
     * Timber frame, plaster and a copper roof, hollow and open to the rafters.
     *
     * @param alongX the ridge runs along x
     */
    private void building(int x0, int z0, int x1, int z1, int base, int high, boolean alongX) {
        BlockState post = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        int top = base + high;
        s.box(x0, base - 3, z0, x1, base - 1, z1, Blocks.MUD_BRICKS);
        s.box(x0 + 1, base - 1, z0 + 1, x1 - 1, base - 1, z1 - 1, floor);
        s.clear(x0, base, z0, x1, top + 1, z1);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean ex = x == x0 || x == x1, ez = z == z0 || z == z1;
                if (!ex && !ez) continue;
                int along = ex ? z - z0 : x - x0, length = ex ? z1 - z0 : x1 - x0;
                boolean corner = ex && ez, upright = corner || along % 5 == 0 && along <= length - 3;
                // Windows sit in the middle of each bay. A renovated one may have moved up.
                int bay = Math.floorMod(along, 5), lift = off && s.roll(along / 5, ex ? x : 1, ez ? z : 2, 12) < 0.2 ? 1 : 0;
                for (int y = base; y < top; y++) {
                    int h = y - base;
                    if (h == 0) s.set(x, y, z, Blocks.MUD_BRICKS);
                    else if (upright) s.set(x, y, z, post.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
                    else if (h == high - 1) s.set(x, y, z, post.setValue(RotatedPillarBlock.AXIS, ex ? Direction.Axis.Z : Direction.Axis.X));
                    else if (bay >= 2 && bay <= 3 && h >= 2 + lift && h <= Math.min(high - 3, 4) + lift && h < high - 1) s.set(x, y, z, Blocks.GLASS_PANE);
                    else s.set(x, y, z, wall);
                }
            }
        }
        roof(x0, z0, x1, z1, top, alongX);
    }

    private void roof(int x0, int z0, int x1, int z1, int top, boolean alongX) {
        // u runs across the ridge, v along it.
        int u0 = (alongX ? z0 : x0) - 1, u1 = (alongX ? z1 : x1) + 1, v0 = (alongX ? x0 : z0) - 1, v1 = (alongX ? x1 : z1) + 1;
        Direction up = alongX ? Direction.SOUTH : Direction.EAST;
        for (int i = 0; u0 + i <= u1 - i; i++) {
            int y = top - 1 + i;
            for (int v = v0; v <= v1; v++) {
                for (int side = 0; side < 2; side++) {
                    int u = side == 0 ? u0 + i : u1 - i, x = alongX ? v : u, z = alongX ? u : v;
                    Direction climb = side == 0 ? up : up.getOpposite();
                    double odd = off ? Noise.at(s.seed + 21, x / 3.0, y / 3.0, z / 3.0) : 0;
                    if (odd > 0.86) climb = climb.getOpposite();
                    Block tile = odd > 0.78 && odd < 0.86 ? Blocks.TUFF_BRICK_STAIRS : !off && s.roll(x, y, z, 22) < 0.13 ? Blocks.WAXED_EXPOSED_CUT_COPPER_STAIRS : Blocks.WAXED_CUT_COPPER_STAIRS;
                    if (u0 + i == u1 - i) s.set(x, y, z, roof);
                    else s.set(x, y, z, stairs(tile, climb, false));
                    // Gable ends, up to the roof.
                    if ((v == v0 + 1 || v == v1 - 1) && i > 0) {
                        for (int yy = top; yy < y; yy++) s.set(x, yy, z, i % 5 == 0 ? Mix.of(Blocks.STRIPPED_SPRUCE_LOG) : wall);
                    }
                }
            }
        }
        // Tie beams, with a lantern on every other one.
        int mid = (u0 + u1) / 2;
        for (int v = v0 + 6, n = 0; v <= v1 - 5; v += 5, n++) {
            for (int u = u0 + 2; u <= u1 - 2; u++) {
                s.set(alongX ? v : u, top - 1, alongX ? u : v, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, alongX ? Direction.Axis.Z : Direction.Axis.X));
            }
            for (int u : new int[] {mid - 4, mid + 4}) {
                int x = alongX ? v : u, z = alongX ? u : v;
                s.set(x, top - 2, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            }
        }
    }

    /** An opening in a wall that runs along z, with a frame round it. */
    private void doorway(int x, int z0, int z1, int base, int high) {
        s.box(x, base, z0 - 1, x, base + high, z1 + 1, Blocks.STRIPPED_SPRUCE_LOG);
        s.clear(x, base, z0, x, base + high - 1, z1);
        s.box(x, base - 1, z0, x, base - 1, z1, floor);
    }

    /** Four bays, one per class, and room in the middle to stand and decide. */
    private void classHall() {
        building(HX0, HZ0, HX1, HZ1, F, 7, false);
        doorway(HX0, -2, 2, F, 5);
        // The way out to the practice range.
        s.box(34, F, HZ1, 38, F + 4, HZ1, Blocks.STRIPPED_SPRUCE_LOG);
        s.clear(35, F, HZ1, 37, F + 3, HZ1);
        s.box(35, G, HZ1, 37, G, HZ1, floor);
        trail(1.9, at(36.5, HZ1 + 2), at(36.5, 23));
        for (int x = HX0 + 2; x <= 38; x++) for (int z = -2; z <= 2; z++) s.set(x, F, z, Math.abs(z) == 2 ? Blocks.BROWN_CARPET : Blocks.ORANGE_CARPET);
        // Partitions between the bays on the far wall: blade, revolver, wand, chakram from north to south.
        for (int i = 0; i < 4; i++) {
            int z = BAYS[i];
            for (int side : new int[] {-3, 3}) {
                s.box(41, F, z + side, 45, F + 3, z + side, wall);
                s.box(40, F, z + side, 40, F + 4, z + side, Blocks.STRIPPED_SPRUCE_LOG);
                s.set(40, F + 5, z + side, Blocks.LANTERN);
            }
            s.box(41, G, z - 2, 45, G, z + 2, new Mix[] {Mix.of(Blocks.POLISHED_DEEPSLATE), Mix.of(Blocks.COARSE_DIRT), Mix.of(Blocks.PURPLE_TERRACOTTA), Mix.of(Blocks.WAXED_CUT_COPPER)}[i]);
            // The step the teacher stands on.
            s.box(42, F, z - 1, 43, F, z + 1, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
            s.wallSign(39, F + 2, z - 3, Direction.WEST, key("sign." + CLASSES[i]), 4);
        }
        // Blade: a forge.
        s.set(45, F, -13, Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        s.set(45, F, BAYS[0] - 1, Blocks.SMITHING_TABLE);
        s.set(45, F, BAYS[0] + 1, facing(Blocks.ANVIL, Direction.WEST));
        s.set(45, F, BAYS[0], Blocks.GRINDSTONE.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        // Revolver: straw and a target.
        for (int z = -2; z <= 2; z++) s.set(45, F, BAYS[1] + z, Blocks.HAY_BLOCK);
        s.set(45, F + 1, BAYS[1], Blocks.TARGET);
        s.set(45, F + 1, BAYS[1] - 2, Blocks.BARREL);
        s.set(45, F + 1, BAYS[1] + 2, Blocks.BARREL);
        // Wand: books and crystals.
        for (int z = -2; z <= 2; z++) for (int y = 0; y < 3; y++) s.set(45, F + y, BAYS[2] + z, y == 2 && z == 0 ? Blocks.AMETHYST_BLOCK : Blocks.BOOKSHELF);
        s.set(45, F + 3, BAYS[2], Blocks.AMETHYST_CLUSTER);
        s.set(44, F, BAYS[2] - 2, Blocks.ENCHANTING_TABLE);
        s.set(44, F, BAYS[2] + 2, facing(Blocks.LECTERN, Direction.WEST));
        // Chakram: things that spin and things that bounce.
        for (int z = -2; z <= 2; z += 2) {
            s.set(45, F, BAYS[3] + z, Blocks.WAXED_COPPER_BLOCK);
            s.set(45, F + 1, BAYS[3] + z, z == 0 ? Blocks.BELL : Blocks.WAXED_COPPER_BULB);
        }
        // A long table by the door, and plants.
        for (int z : new int[] {-9, 9}) {
            for (int x = 28; x <= 34; x++) s.set(x, F, z, slab(Blocks.SPRUCE_SLAB, true));
            for (int x = 29; x <= 33; x += 2) for (int d : new int[] {-1, 1}) s.set(x, F, z + d, stairs(Blocks.SPRUCE_STAIRS, d < 0 ? Direction.NORTH : Direction.SOUTH, false));
            s.set(30, F + 1, z, Blocks.POTTED_ORANGE_TULIP);
            s.set(33, F + 1, z, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        }
        for (int z : new int[] {-13, 13}) s.set(25, F, z, Blocks.POTTED_AZALEA);
    }

    static final int[] BAYS = {-9, -3, 3, 9};
    static final String[] CLASSES = {"blade", "revolver", "wand", "chakram"};

    /** Where the teacher of a class stands, looking at whoever comes in. */
    public static Vec3 teacher(int i) {
        return new Vec3(42.5, F + 0.5, BAYS[i] + 0.5);
    }

    private void house() {
        building(WX0, WZ0, WX1, WZ1, F, 6, true);
        doorway(WX1, -1, 1, F, 4);
        // A round tower at the back corner, with a room of books in it.
        double tx = -42.5, tz = -11.5;
        s.fill(Sdf.cylinder(tx, tz, 5.5, G - 2, F + 13), wall);
        s.carve(Sdf.cylinder(tx, tz, 4.4, F, F + 12));
        s.fill(Sdf.cylinder(tx, tz, 4.4, G, G), floor);
        s.fill(Sdf.cylinder(tx, tz, 4.4, F + 13, F + 13), floor);
        s.fill(Sdf.cone(tx, tz, 7, 0.4, F + 14, F + 23), Mix.uniform(Blocks.WAXED_CUT_COPPER, 6, Blocks.WAXED_EXPOSED_CUT_COPPER, 1));
        s.set(-43, F + 24, -12, Blocks.LIGHTNING_ROD);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.3;
            int x = (int) Math.floor(tx + Math.cos(a) * 4.9), z = (int) Math.floor(tz + Math.sin(a) * 4.9);
            for (int y : new int[] {F + 8, F + 9, F + 10}) s.set(x, y + (off && i == 1 ? 2 : 0), z, Blocks.GLASS);
        }
        for (int x = -47; x <= -38; x++) {
            for (int z = -16; z <= -7; z++) {
                double d = Math.hypot(x + 0.5 - tx, z + 0.5 - tz);
                if (d < 3.4 || d > 4.4 || z > -9) continue;
                for (int y = F; y < F + 6; y++) s.set(x, y, z, Blocks.BOOKSHELF);
            }
        }
        s.clear(-44, F, -9, -41, F + 3, -8);
        s.set(-43, F + 12, -12, Blocks.CHAIN);
        for (int y = F + 7; y < F + 12; y++) s.set(-43, y, -12, Blocks.CHAIN);
        s.set(-43, F + 6, -12, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        s.set(-43, F, -12, facing(Blocks.LECTERN, Direction.SOUTH));
        // Hearth and chimney on the west wall.
        s.box(-46, F, 0, -45, F + 5, 4, Blocks.BRICKS);
        s.box(-46, F + 6, 1, -45, F + 14, 3, Blocks.BRICKS);
        s.clear(-45, F, 1, -45, F + 1, 3);
        for (int z = 1; z <= 3; z++) s.set(-45, F, z, Blocks.CAMPFIRE);
        s.set(-46, F + 15, 2, Blocks.CAMPFIRE);
        s.set(-45, F + 15, 2, Blocks.BRICK_WALL);
        for (int z : new int[] {0, 4}) s.set(-43, F, z, stairs(Blocks.SPRUCE_STAIRS, z == 0 ? Direction.NORTH : Direction.SOUTH, false));
        s.box(-43, F, 1, -41, F, 3, Blocks.ORANGE_CARPET);
        // Kitchen along the south wall.
        BlockState[] counter = {Blocks.BARREL.defaultBlockState(), Blocks.SMOKER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), Blocks.CRAFTING_TABLE.defaultBlockState(),
                Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3), slab(Blocks.SPRUCE_SLAB, true), slab(Blocks.SPRUCE_SLAB, true), Blocks.COMPOSTER.defaultBlockState()};
        for (int i = 0; i < counter.length; i++) s.set(-39 + i, F, 8, counter[i]);
        s.set(-35, F + 1, 8, Blocks.CAKE);
        s.set(-34, F + 1, 8, Blocks.POTTED_FERN);
        // The big table, laid for more people than live here.
        for (int x = -38; x <= -30; x++) s.box(x, F, 2, x, F, 3, slab(Blocks.SPRUCE_SLAB, true));
        for (int x = -37; x <= -31; x += 2) {
            s.set(x, F, 1, stairs(Blocks.SPRUCE_STAIRS, off && x == -35 ? Direction.SOUTH : Direction.NORTH, false));
            s.set(x, F, 4, stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH, off && x == -33));
            s.set(x, F + 1, off && x == -31 ? 4 : 2, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        }
        for (int x = -36; x <= -28; x++) for (int y = 0; y < 3; y++) if (x != -32) s.set(x, F + y, -8, y == 1 && x % 3 == 0 ? Blocks.CHISELED_BOOKSHELF : Blocks.BOOKSHELF);
        s.set(-32, F, -8, Blocks.FLOWERING_AZALEA);
        // Flower boxes under the front windows.
        for (int z : new int[] {-7, -6, -5, 4, 5, 6}) {
            s.set(WX1 + 1, F, z, Blocks.MOSS_BLOCK);
            flower(WX1 + 1, F + 1, z);
        }
        s.sign(WX1 + 3, F, 3, Direction.EAST, key("sign.house"), 4);
        site.labels.put("baker", new Vec3(-36.5, F, 6.5));
        site.labels.put("librarian", new Vec3(-42.5, F, -7.5));
    }

    // ---- Around -------------------------------------------------------------------------------

    /** Dummies at three distances, seen along the lanes from the hall. */
    private void range() {
        for (int x = 24; x <= 46; x++) {
            for (int z = 23; z <= 42; z++) {
                if (Math.hypot(x, z) > edge(x, z) - 4) continue;
                s.set(x, G, z, z < 26 ? path : Mix.uniform(Blocks.COARSE_DIRT, 3, Blocks.ROOTED_DIRT, 2, Blocks.GRASS_BLOCK, 4));
            }
        }
        for (int x = 25; x <= 45; x++) if (x < 34 || x > 38) s.set(x, F, 26, Blocks.SPRUCE_FENCE);
        for (int x = 27; x <= 45; x += 3) {
            int z = 41;
            while (Math.hypot(x, z) > edge(x, z) - 4) z--;
            s.box(x - 1, F, z, x + 1, F + 2, z, Blocks.HAY_BLOCK);
            s.set(x, F + 1, z, Blocks.TARGET);
        }
        s.sign(33, F, 24, Direction.NORTH, key("sign.range"), 4);
    }

    /** Where the practice dummies stand. */
    public static final Vec3[] DUMMIES = {new Vec3(30.5, F, 30.5), new Vec3(35.5, F, 33.5), new Vec3(40.5, F, 31.5)};

    private void pond() {
        Sdf water = Sdf.ellipsoid(-28.5, G + 0.5, 31.5, 11, 4, 8).blend(Sdf.tube(1.8, new Vec3(-36, G, 32), new Vec3(-46, G, 34), new Vec3(-66, G, 37)), 3);
        for (int x = -74; x <= -14; x++) {
            for (int z = 20; z <= 44; z++) {
                for (int y = G - 3; y <= G; y++) {
                    if (water.at(x + 0.5, y + 0.5, z + 0.5) > 0 || !s.v.isFull(x, y, z)) continue;
                    s.set(x, y, z, Blocks.WATER);
                    if (!s.v.isAir(x, y - 1, z) && s.v.isFull(x, y - 1, z)) s.set(x, y - 1, z, Mix.uniform(Blocks.SAND, 3, Blocks.CLAY, 1, Blocks.GRAVEL, 1));
                }
            }
        }
        // Over the edge and away. In the wrong version it stops halfway down.
        for (int z = 33; z <= 40; z++) {
            for (int x = -74; x < -50; x++) {
                if (!s.v.at(x, G, z).is(Blocks.WATER) || s.v.get(x - 1, G, z) != null) continue;
                for (int y = G; y > (off ? G - 9 : G - 48); y--) {
                    s.set(x - 1, y, z, Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 8));
                }
                break;
            }
        }
        for (int i = 0; i < 9; i++) {
            int x = -36 + (int) (s.roll(i, 0, 0, 14) * 16), z = 26 + (int) (s.roll(i, 0, 1, 14) * 11);
            if (s.v.at(x, G, z).is(Blocks.WATER)) s.set(x, F, z, Blocks.LILY_PAD);
        }
        bridge(-44, 29);
        // A second bridge, for the lawn.
        if (off) {
            bridge(-19, 36);
            s.sign(-15, F, 40, Direction.EAST, "killclaude.hub.order.bridge", 4);
        }
        site.labels.put("fisher", new Vec3(-17.5, F, 28.5));
        bench(-17, F, 31, Direction.WEST);
        willow(-22, 42);
        willow(-38, 22);
    }

    private void bridge(int x0, int z0) {
        for (int i = 0; i < 10; i++) {
            int y = F + (i == 0 || i == 9 ? 0 : 1);
            for (int x = x0; x < x0 + 3; x++) {
                if (i == 0 || i == 9) s.set(x, y, z0 + i, stairs(Blocks.SPRUCE_STAIRS, i == 0 ? Direction.SOUTH : Direction.NORTH, false));
                else s.set(x, y - 1, z0 + i, slab(Blocks.SPRUCE_SLAB, true));
                if (x != x0 + 1 && i > 0 && i < 9) s.set(x, y, z0 + i, Blocks.SPRUCE_FENCE);
            }
        }
    }

    private void willow(int x, int z) {
        int y = s.top(x, z, G + 9, G - 4) + 1;
        s.box(x, y, z, x, y + 6, z, Blocks.OAK_LOG);
        BlockState leaf = Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        s.fillAir(Sdf.ellipsoid(x + 0.5, y + 7, z + 0.5, 4.5, 2.6, 4.5).rough(s.seed + x, 2, 0.8), Mix.of(leaf));
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (Math.hypot(dx, dz) < 3 || !s.v.at(x + dx, y + 6, z + dz).is(Blocks.AZALEA_LEAVES)) continue;
                for (int k = 1; k <= 1 + s.roll(x + dx, 0, z + dz, 15) * 4; k++) if (s.v.isAir(x + dx, y + 6 - k, z + dz)) s.set(x + dx, y + 6 - k, z + dz, leaf);
            }
        }
    }

    private void arrival() {
        s.fill(Sdf.cylinder(0.5, 50.5, 7.5, G, G), path);
        // A pergola you come out of, with the tree framed in it.
        for (int z = 44; z <= 50; z += 3) {
            for (int x : new int[] {-5, 5}) s.box(x, F, z, x, F + 4 + (off && z == 47 && x > 0 ? 2 : 0), z, Blocks.STRIPPED_SPRUCE_LOG);
            s.box(-6, F + 5, z, 6, F + 5, z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
        BlockState leaf = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int x = -6; x <= 6; x++) for (int z = 43; z <= 51; z++) if (s.roll(x, 0, z, 16) < 0.55 && s.v.isAir(x, F + 5, z)) s.set(x, F + 5, z, leaf);
        s.sign(-3, F, 42, Direction.SOUTH, key("sign.welcome"), 4);
        s.sign(4, F, 42, Direction.SOUTH, key("sign.map"), 4);
        site.arrival("in", MEET.x, MEET.y, MEET.z, 180);
        meeting();
    }

    /** Where a party gathers before it goes in: a copper strip to stand on, and the landing stage their boats would come to. */
    private void meeting() {
        for (int x = -11; x <= 12; x++) for (int z = 50; z <= 59; z++) if (s.v.isAir(x, G - 1, z)) s.set(x, G, z, Sculpt.AIR);
        s.box(-5, G, 46, 5, G, 50, Blocks.MUD_BRICKS);
        s.box(-4, G, 47, 4, G, 49, Blocks.WAXED_CUT_COPPER);
        if (off) s.box(2, G, 47, 4, G, 48, Blocks.GRAY_CONCRETE);
        // Out over the clouds. The renovated one lost a plank and a bit of rail.
        for (int z = 51; z <= 60; z++) {
            for (int x = -4; x <= 4; x++) {
                boolean side = x == -4 || x == 4;
                s.set(x, G, z, off && z == 57 && x > 1 ? Blocks.GRAY_CONCRETE : side ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_PLANKS);
                if ((side && z > 52 || z == 60) && !(off && x == 4 && z > 55 && z < 60)) s.set(x, F, z, Blocks.SPRUCE_FENCE);
            }
            // None beside the row: they would stand in the invite screen's picture.
            if (z % 4 == 0 && z > 52) for (int x : new int[] {-4, 4}) {
                for (int y = G - 1; y > G - 7 && s.v.isAir(x, y, z); y--) s.set(x, y, z, Blocks.SPRUCE_LOG);
                s.box(x, F, z, x, F + 1, z, Blocks.STRIPPED_SPRUCE_LOG);
                s.set(x, F + 2, z, off && x > 0 && z == 56 ? Blocks.SEA_LANTERN : Blocks.LANTERN);
            }
        }
        // Seats for whoever is early, a box for the invitations, and light on the faces.
        bench(-8, F, 48, Direction.EAST);
        s.set(-7, F, 45, Blocks.SPRUCE_FENCE);
        s.set(-7, F + 1, 45, facing(Blocks.BARREL, Direction.SOUTH));
        s.sign(-7, F, 46, Direction.SOUTH, key("sign.meet"), 4);
        for (int x : new int[] {-3, 3}) s.set(x, F + 4, 50, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private void cottage(int x0, int z0, boolean alongX) {
        int x1 = x0 + 8, z1 = z0 + 8, base = s.top(x0 + 4, z0 + 4, G + 12, G - 4) + 1;
        building(x0, z0, x1, z1, base, 5, alongX);
        // Door on the south side, and steps down to whatever is there.
        s.box(x0 + 3, base, z1, x0 + 5, base + 3, z1, Blocks.STRIPPED_SPRUCE_LOG);
        s.clear(x0 + 4, base, z1, x0 + 4, base + 2, z1);
        s.clear(x0 + 3, base, z1 + 1, x0 + 5, base + 2, z1 + 2);
        s.box(x0 + 3, base - 1, z1 + 1, x0 + 5, base - 1, z1 + 1, path);
        s.set(x0 + 1, base, z0 + 1, facing(Blocks.ORANGE_BED, Direction.WEST).setValue(BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        s.set(x0 + 2, base, z0 + 1, facing(Blocks.ORANGE_BED, Direction.WEST).setValue(BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        s.set(x1 - 1, base, z0 + 1, Blocks.BOOKSHELF);
        s.set(x1 - 1, base + 1, z0 + 1, Blocks.LANTERN);
        s.set(x1 - 1, base, z0 + 2, slab(Blocks.SPRUCE_SLAB, true));
    }

    private void cottages() {
        cottage(-34, -38, true);
        // The same cottage again, a little way into the first one.
        if (off) {
            cottage(-39, -35, true);
            scaffold(-41, s.top(-41, -30, G + 12, G - 4) + 1, -30, 6);
            s.sign(-29, s.top(-29, -24, G + 12, G - 4) + 1, -24, Direction.SOUTH, "killclaude.hub.order.cottage", 4);
        }
        cottage(16, -45, false);
        site.labels.put("gardener", new Vec3(-18.5, s.top(-19, -27, G + 9, G) + 1, -26.5));
        planter(-24, s.top(-23, -30, G + 9, G) + 1, -32, -20, -29);
    }

    /** A round deck with a roof and nothing in front of it but sky. */
    private void lookout() {
        int cx = 38, cz = -34, y = s.top(cx, cz, G + 12, G - 4) + 1;
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 5.5, G - 5, y), Mix.of(Blocks.MUD_BRICKS));
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 4.6, y, y), floor);
        s.carve(Sdf.cylinder(cx + 0.5, cz + 0.5, 6.5, y + 1, y + 7));
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            int x = (int) Math.floor(cx + 0.5 + Math.cos(a) * 4.6), z = (int) Math.floor(cz + 0.5 + Math.sin(a) * 4.6);
            // One pillar does not reach.
            s.box(x, y + 1, z, x, y + (off && i == 4 ? 3 : 5), z, Blocks.STRIPPED_SPRUCE_LOG);
        }
        s.fill(Sdf.cone(cx + 0.5, cz + 0.5, 6.5, 0.6, y + 6, y + 10), roof);
        s.carve(Sdf.cone(cx + 0.5, cz + 0.5, 5, 0.1, y + 6, y + 8));
        bench(cx, y + 1, cz, Direction.EAST);
        site.labels.put("stargazer", new Vec3(cx + 2.5, y + 1, cz + 2.5));
        // A step up from the path side.
        for (int w = -1; w <= 1; w++) s.set(cx - 6, y, cz + w, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
    }

    /** Grass, flowers and small trees on whatever is still lawn. */
    private void garden() {
        int[][] trees = {{-16, -34}, {15, -29}, {-48, -26}, {46, -20}, {-10, 47}, {17, 43}, {-52, 14}, {-20, 16}, {24, -22}, {18, 16}, {-30, -18}};
        for (int[] t : trees) {
            int y = s.top(t[0], t[1], G + 12, G - 3);
            if (!s.v.at(t[0], y, t[1]).is(Blocks.GRASS_BLOCK)) continue;
            cherry(t[0], y + 1, t[1]);
        }
        for (int x = -72; x <= 72; x++) {
            for (int z = -72; z <= 72; z++) {
                int y = s.top(x, z, G + 9, G - 1);
                if (y == Integer.MIN_VALUE || !s.v.at(x, y, z).is(Blocks.GRASS_BLOCK) || !s.v.isAir(x, y + 1, z)) continue;
                double patch = Noise.at(s.seed + 4, x / 8.0, 0, z / 8.0), r = s.roll(x, y, z, 17);
                if (patch > 0.6 && r < 0.45) flower(x, y + 1, z);
                else if (r < 0.28) s.set(x, y + 1, z, Blocks.SHORT_GRASS);
                else if (r < 0.31) s.set(x, y + 1, z, Blocks.FERN);
                else if (patch < 0.35 && r < 0.5) s.set(x, y + 1, z, Blocks.PINK_PETALS.defaultBlockState().setValue(BlockStateProperties.FLOWER_AMOUNT, 1 + (int) (s.roll(x, y, z, 18) * 4)));
            }
        }
    }

    private void cherry(int x, int y, int z) {
        int high = 5 + (int) (s.roll(x, 0, z, 19) * 3);
        BlockState leaf = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        s.box(x, y, z, x, y + high, z, Blocks.CHERRY_LOG);
        s.fillAir(Sdf.ellipsoid(x + 0.5, y + high, z + 0.5, 3.8, 2.6, 3.8).rough(s.seed + x * 3 + z, 2, 0.9), Mix.of(leaf));
        s.fillAir(Sdf.ellipsoid(x + 2, y + high - 1, z - 1, 2.6, 1.8, 2.6).rough(s.seed + x, 2, 0.6), Mix.of(leaf));
    }

    // ---- What went wrong ------------------------------------------------------------------------

    /** Things that are only in the wrong version. None of them stand where somebody has to walk. */
    private void renovations() {
        // Front doors for somebody a storey up, and for a room that is not there.
        door(WX1, F + 4, 6, Direction.EAST);
        s.sign(WX1 + 2, F, 7, Direction.EAST, "killclaude.hub.order.door", 4);
        door(-17, F, 10, Direction.NORTH);
        // A gray slab over half a flower bed, and the lawn it was meant for.
        for (int x = 14; x <= 20; x++) {
            for (int z = 8; z <= 14; z++) {
                int y = s.top(x, z, G + 9, G - 3);
                if (y == Integer.MIN_VALUE || !s.v.at(x, y, z).is(Blocks.GRASS_BLOCK)) continue;
                s.set(x, y, z, Blocks.GRAY_CONCRETE);
                s.v.set(x, y + 1, z, Sculpt.AIR);
            }
        }
        // The same tree five times.
        for (int i = 0; i < 5; i++) {
            int x = -54, z = -18 + i * 5, y = s.top(x, z, G + 12, G - 3) + 1;
            if (Math.hypot(x, z) > edge(x, z) - 3 || y < G) continue;
            s.box(x, y, z, x, y + 4, z, Blocks.OAK_LOG);
            s.fillAir(Sdf.box(x - 1, y + 3, z - 1, x + 1, y + 5, z + 1), Mix.of(Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)));
        }
        scaffold(HX0 - 4, F, 13, 5);
        s.sign(HX0 - 4, F, 11, Direction.WEST, "killclaude.hub.order.stairs", 4);
    }

    /** What the renovation leaves standing about. */
    private void scaffold(int x, int y, int z, int high) {
        BlockState bottom = Blocks.SCAFFOLDING.defaultBlockState().setValue(BlockStateProperties.STABILITY_DISTANCE, 0);
        s.box(x, y, z, x, y + high - 1, z, bottom);
        s.set(x, y + high, z, slab(Blocks.TUFF_BRICK_SLAB, false));
    }

    // ---- How he got good --------------------------------------------------------------------------

    /**
     * Claude's early builds along the way in, oldest first (docs/STORY.md §1a). The same in both versions, and only dirt,
     * cobblestone, oak and torches: every block in them is there because he meant it.
     */
    private void earlyBuilds() {
        // Opus 3: a dirt cube with the door on the roof.
        s.box(-13, F, 36, -9, F + 3, 40, Blocks.DIRT);
        s.clear(-12, F, 37, -10, F + 2, 39);
        door(-11, F + 4, 38, Direction.SOUTH);
        s.sign(-7, F, 38, Direction.EAST, "killclaude.hub.early.opus3", 4);
        // Sonnet 3.5: a castle.
        s.box(9, F, 34, 14, F + 5, 39, Blocks.COBBLESTONE);
        s.set(8, F + 3, 36, Blocks.WALL_TORCH.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        s.sign(7, F, 37, Direction.WEST, "killclaude.hub.early.sonnet35", 4);
        // Opus 3.5: nobody has ever seen it.
        s.fill(Sdf.lathe(-9.5, 28.5, 4, F, F + 5, y -> 3.4 - (y - F) * 0.42 + Math.sin(y * 2) * 0.2), Mix.of(Blocks.WHITE_WOOL));
        for (int x = -14; x <= -6; x++) for (int z = 24; z <= 32; z++) if (x == -14 || x == -6 || z == 24 || z == 32) s.set(x, F, z, Blocks.OAK_FENCE);
        s.sign(-5, F, 28, Direction.EAST, "killclaude.hub.early.opus35", 4);
        // Opus 4: a real house, with a second floor and no way up to it.
        s.box(8, F, 21, 14, F + 6, 27, Blocks.OAK_PLANKS);
        for (int x : new int[] {8, 14}) for (int z : new int[] {21, 27}) s.box(x, F, z, x, F + 6, z, Blocks.OAK_LOG);
        s.clear(9, F, 22, 13, F + 2, 26);
        s.clear(9, F + 4, 22, 13, F + 6, 26);
        s.clear(8, F, 24, 8, F + 1, 24);
        for (int y : new int[] {F + 1, F + 5}) for (int z : new int[] {22, 26}) s.set(8, y, z, Blocks.GLASS_PANE);
        for (int i = 0; i < 4; i++) {
            for (int z = 20; z <= 28; z++) {
                s.set(7 + i, F + 6 + i, z, stairs(Blocks.OAK_STAIRS, Direction.EAST, false));
                s.set(15 - i, F + 6 + i, z, stairs(Blocks.OAK_STAIRS, Direction.WEST, false));
                if (z == 21 || z == 27) s.box(8 + i, F + 6 + i, z, 14 - i, F + 6 + i, z, Blocks.OAK_PLANKS);
            }
        }
        s.box(11, F + 10, 20, 11, F + 10, 28, slab(Blocks.OAK_SLAB, false));
        s.set(12, F, 22, Blocks.CRAFTING_TABLE);
        s.set(12, F + 4, 25, facing(Blocks.CHEST, Direction.WEST));
        s.set(10, F + 1, 26, Blocks.WALL_TORCH.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        s.sign(7, F, 26, Direction.WEST, "killclaude.hub.early.opus4", 4);
        // Opus 5.6: turn round.
        s.sign(-3, F, 17, Direction.SOUTH, "killclaude.hub.early.opus56", 4);
        site.labels.put("archivist", new Vec3(-4.5, F, 34.5));
        site.camera("early", 4, F + 8, 47, 0.5, F, 27);
    }

    /** Stairs up the outside of the class hall. They used to go nowhere; Claude found them a use. */
    private void nook() {
        s.flight(HX0 - 2, F, 12, Direction.NORTH, 2, 6, Blocks.SPRUCE_STAIRS, Mix.of(Blocks.SPRUCE_PLANKS));
        if (off) return;
        s.box(HX0 - 4, F + 5, 3, HX0 - 1, F + 5, 6, Blocks.SPRUCE_PLANKS);
        for (int z : new int[] {3, 6}) s.box(HX0 - 4, F, z, HX0 - 4, F + 4, z, Blocks.STRIPPED_SPRUCE_LOG);
        s.box(HX0 - 4, F + 6, 3, HX0 - 4, F + 6, 6, Blocks.SPRUCE_FENCE);
        s.box(HX0 - 3, F + 6, 3, HX0 - 1, F + 6, 3, Blocks.BOOKSHELF);
        s.set(HX0 - 3, F + 7, 3, Blocks.LANTERN);
        s.set(HX0 - 1, F + 7, 3, Blocks.POTTED_FERN);
        s.set(HX0 - 3, F + 6, 5, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
        s.sign(HX0 - 4, F, 11, Direction.WEST, "killclaude.hub.after.sign.nook", 4);
    }

    private void door(int x, int y, int z, Direction faces) {
        BlockState d = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, faces);
        s.set(x, y, z, d.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
        s.set(x, y + 1, z, d.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
    }

    /** The same ids as the plots of the new land (docs/HUB.md §2), where there is one. */
    private void places() {
        // Not into the gate itself: it might be open.
        site.place("gate", new Vec3(0.5, TERRACE, GATE_Z + 0.5), Items.ENDER_EYE, new Vec3(0.5, TERRACE, GATE_Z + 7.5));
        site.place("class_hall", 35.5, F, 0.5, Items.IRON_SWORD);
        site.place("range", 35.5, F, 26.5, Items.TARGET);
        site.place("claude_house", -35.5, F, 0.5, Items.RED_BED);
        site.place("old_town", site.labels.get("archivist").x, F, site.labels.get("archivist").z, Items.COBBLESTONE);
        site.place("pond", site.labels.get("fisher").x, F, site.labels.get("fisher").z, Items.FISHING_ROD);
        site.place("lookout", site.labels.get("stargazer").x, site.labels.get("stargazer").y, site.labels.get("stargazer").z, Items.SPYGLASS);
        site.place("landing", MEET.x, MEET.y, MEET.z, Items.OAK_BOAT);
    }

    private void cameras() {
        site.camera("meet", MEET_CAMERA.x, MEET_CAMERA.y, MEET_CAMERA.z, MEET_LOOK.x, MEET_LOOK.y, MEET_LOOK.z);
        site.camera("meet_from_the_gate_side", 9, F + 5, 41, 0, F, 53);
        site.camera("arrival", 0.5, F + 1.7, 49, 0.5, F + 6, 0);
        site.camera("hero", 48, F + 34, 66, 0, F + 2, -4);
        site.camera("gate", 0.5, F + 4, -18, 0.5, F + 10, -45);
        site.camera("hall_out", 10, F + 6, 16, 35, F + 5, 0);
        site.camera("hall_in", 27, F + 3, 0.5, 44, F + 2, 0.5);
        site.camera("house_out", -10, F + 6, 16, -36, F + 5, 0);
        site.camera("house_in", -26, F + 3, 0.5, -44, F + 1.5, 0.5);
        site.camera("range", 36.5, F + 3, 18, 36, F, 34);
        site.camera("pond", -8, F + 9, 22, -38, F, 34);
        site.camera("north", 26, F + 22, -66, 2, F + 6, -34);
        site.camera("west", -66, F + 16, -40, -30, F + 3, -14);
    }
}
