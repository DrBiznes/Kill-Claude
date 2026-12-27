package com.killclaude.rooms.content.onboarding;

import static com.killclaude.rooms.content.onboarding.Terraces.ARENA;
import static com.killclaude.rooms.content.onboarding.Terraces.BED;
import static com.killclaude.rooms.content.onboarding.Terraces.ISLAND;
import static com.killclaude.rooms.content.onboarding.Terraces.LAKE;
import static com.killclaude.rooms.content.onboarding.Terraces.SHELF;
import static com.killclaude.rooms.content.onboarding.Terraces.SHORE;
import static com.killclaude.rooms.content.onboarding.Terraces.WATER;
import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;
import static com.killclaude.rooms.level.Site.turret;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Garden;
import com.killclaude.run.Run;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Where layer 1 ends: a round assembly theatre that lies under the lake until somebody rings the bell
 * (docs/layers/onboarding/TERRAIN.md §4). The lake's bed is the floor, its rim is the seats, a colonnade stands on the
 * shore, and the island in the middle is the lift down. The fight itself is not in here; whatever fights here gets the
 * floor, the gates and the stages.
 *
 * <p>Stages: {@code lake_drained} (in layers too, {@code drain_<y>}), {@code island_gone}, {@code walks_gone},
 * {@code steps_gone}, {@code steps_back}, {@code arena_fight} and {@code arena_won}.
 */
final class FinaleArena {
    private FinaleArena() {}

    /** From the bell to the first wave: the ride down, then a moment to look round. */
    private static final int RIDE_STEP = 7, RIDE = (SHORE - BED) * 2 * RIDE_STEP, LOOK_ROUND = 30;
    private static final int BELL_Z = -12;
    /** Where the two streams cross the shore, as compass angles in degrees from east through south, and how far they reach to either side. */
    private static final double STREAM_IN = -61, STREAM_OUT = 133, STREAM_WIDTH = 9;

    private static final Mix STONE = Mix.patches(Blocks.SMOOTH_SANDSTONE, 3, Blocks.CUT_SANDSTONE, 1);
    private static final Block WALL = Blocks.WHITE_TERRACOTTA, TRIM = Blocks.CUT_SANDSTONE, PILLAR = Blocks.SMOOTH_SANDSTONE;

    static void build(Site site, Sculpt s) {
        basin(s);
        bed(s);
        wall(s);
        seats(s);
        shore(s);
        colonnade(s);
        steps(s, true, true);
        walks(s, s);
        island(s);
        bell(site, s);
        stages(site);
        fight(site);
        site.camera("arena_shore", -33, 60, 25, 6, 57, -10).camera("arena_bell", 9, 60.5, -27, -3, 59.5, -8).camera("arena_colonnade", 35, 58.6, 6, 30, 58, -20);
    }

    // ---- Measuring ---------------------------------------------------------------------------

    private static double r(int x, int z) {
        return Math.hypot(x + 0.5, z + 0.5);
    }

    private static double angle(int x, int z) {
        return Math.toDegrees(Math.atan2(z + 0.5, x + 0.5));
    }

    /** Degrees between two directions, 0 to 180. */
    private static double apart(double a, double b) {
        return Math.abs(((a - b) % 360 + 540) % 360 - 180);
    }

    private static BlockPos at(double degrees, double r, int y) {
        return new BlockPos((int) Math.floor(Math.cos(Math.toRadians(degrees)) * r), y, (int) Math.floor(Math.sin(Math.toRadians(degrees)) * r));
    }

    private static boolean stream(double degrees) {
        return apart(degrees, STREAM_IN) < STREAM_WIDTH || apart(degrees, STREAM_OUT) < STREAM_WIDTH;
    }

    /** How far off the nearest boardwalk's middle line. */
    private static double fromWalk(int x, int z) {
        return Math.min(Math.abs(x + 0.5), Math.abs(z + 0.5));
    }

    private interface Cell {
        void at(int x, int z, double r);
    }

    private static void ring(double from, double to, Cell cell) {
        int n = (int) Math.ceil(to) + 1;
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) if (r(x, z) > from && r(x, z) <= to) cell.at(x, z, r(x, z));
    }

    // ---- The bowl ----------------------------------------------------------------------------

    private static void basin(Sculpt s) {
        ring(-1, ARENA + 5, (x, z, r) -> {
            int top = r > ARENA ? SHELF : BED;
            for (int y = BED - 5; y <= top; y++) s.set(x, y, z, Garden.ROCK);
            for (int y = top + 1; y <= WATER; y++) s.set(x, y, z, Land.WATER);
        });
    }

    /**
     * Plain on purpose, because attacks are drawn on it. Two seams, and a face inside the inner one, all in one dark stone.
     */
    private static void bed(Sculpt s) {
        ring(-1, ARENA, (x, z, r) -> {
            boolean seam = Math.abs(r - 13) < 0.5 || Math.abs(r - 20.5) < 0.5;
            s.set(x, BED, z, seam || face(x, z, r) ? Blocks.DRIPSTONE_BLOCK : Blocks.SMOOTH_SANDSTONE);
        });
        // Cover, under water until the lake goes. Flat on top.
        for (int[] p : PIERS) {
            for (int y = BED + 1; y <= BED + 5; y++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        boolean end = y == BED + 1 || y == BED + 5, corner = dx != 0 && dz != 0;
                        BlockState stone = end ? TRIM.defaultBlockState() : corner ? logged(Blocks.SANDSTONE_WALL.defaultBlockState(), true)
                                : (y == BED + 4 ? Blocks.TERRACOTTA : PILLAR).defaultBlockState();
                        s.set(p[0] + dx, y, p[1] + dz, stone);
                    }
                }
            }
        }
    }

    private static final int[][] PIERS = {{12, 12}, {-13, 12}, {-13, -13}, {12, -13}};

    /** It looks up at whoever stands in the south, the way people come. */
    private static boolean face(int x, int z, double r) {
        double wide = Math.abs(x + 0.5);
        boolean eye = wide > 3.4 && wide < 6 && z >= -7 && z <= -4;
        boolean mouth = r > 7 && r <= 8.7 && z + 0.5 > wide * 0.35;
        return eye || mouth;
    }

    private static BlockState logged(BlockState state, boolean wet) {
        return state.hasProperty(BlockStateProperties.WATERLOGGED) ? state.setValue(BlockStateProperties.WATERLOGGED, wet) : state;
    }

    /** Sixteen bays between pillars: four with steps, four with a round window, and eight gates for whatever comes in. */
    private static void wall(Sculpt s) {
        double half = Math.toRadians(11.25) * ARENA;
        ring(ARENA - 1.1, ARENA + 5, (x, z, r) -> {
            double a = angle(x, z);
            int bay = Math.floorMod((int) Math.round(a / 22.5), 16);
            double side = Math.toRadians((a - bay * 22.5 + 540) % 360 - 180) * ARENA, off = Math.abs(side), edge = half - off;
            if (r <= ARENA) {
                // Pillars stand out of the wall: a wide foot, a round shaft, and a head that carries the rim.
                for (int y = BED + 1; y <= SHELF; y++) {
                    double wide = y == BED + 1 || y == SHELF - 1 ? 1.7 : y == SHELF ? 99 : 0.95;
                    if (edge > wide || y == SHELF && bay % 4 == 0 && off < 3) continue;
                    s.set(x, y, z, y == SHELF ? logged(Sculpt.slab(Blocks.CUT_SANDSTONE_SLAB, true), true) : (y == BED + 1 || y == SHELF - 1 ? TRIM : PILLAR).defaultBlockState());
                }
                return;
            }
            if (r > ARENA + 2.4) return;
            for (int y = BED + 1; y <= SHELF; y++) s.set(x, y, z, y == BED + 1 || y == SHELF ? TRIM : y == SHELF - 1 ? Blocks.TERRACOTTA : WALL);
        });
        for (int bay = 0; bay < 16; bay++) {
            if (bay % 2 == 1) gate(s, bay * 22.5);
            else if (bay % 4 == 2) window(s, bay * 22.5, bay == RENOVATED_BAY);
            else panel(s, bay * 22.5);
        }
    }

    /** North-east, under the colonnade's renovated end. */
    private static final int RENOVATED_BAY = 14;

    private static void gate(Sculpt s, double degrees) {
        double turn = Math.toRadians(degrees);
        ring(ARENA, ARENA + 5, (x, z, r) -> {
            double along = (x + 0.5) * Math.cos(turn) + (z + 0.5) * Math.sin(turn), off = Math.abs((z + 0.5) * Math.cos(turn) - (x + 0.5) * Math.sin(turn));
            if (along < 0 || off > 2.9) return;
            boolean way = off <= 1.9 && r <= ARENA + 3.9;
            if (way) s.set(x, BED, z, Blocks.MUD_BRICKS);
            for (int y = BED + 1; y <= BED + 4; y++) {
                if (way && y < BED + 4) s.set(x, y, z, r <= ARENA + 1 ? logged(Blocks.BIRCH_FENCE.defaultBlockState(), true) : Land.WATER);
                else s.set(x, y, z, r <= ARENA + 1.2 ? Blocks.STRIPPED_BIRCH_WOOD : Blocks.MUD_BRICKS);
            }
        });
    }

    /** Behind the steps: a wooden panel with a slim light on either side, so the wall is not bare once they are gone. */
    private static void panel(Sculpt s, double degrees) {
        double turn = Math.toRadians(degrees);
        ring(ARENA, ARENA + 1.2, (x, z, r) -> {
            double along = (x + 0.5) * Math.cos(turn) + (z + 0.5) * Math.sin(turn), off = Math.abs((z + 0.5) * Math.cos(turn) - (x + 0.5) * Math.sin(turn));
            if (along < 0 || off > 3) return;
            for (int y = BED + 2; y <= SHELF - 2; y++) {
                if (off < 2) s.set(x, y, z, y == BED + 2 || y == SHELF - 2 || off > 1 ? Blocks.STRIPPED_BIRCH_WOOD : Blocks.BIRCH_PLANKS);
                else if (y > BED + 2 && y < SHELF - 2) s.set(x, y, z, Blocks.OCHRE_FROGLIGHT);
            }
        });
    }

    private static BlockPos gateSpot(double degrees) {
        return at(degrees, ARENA + 2.2, BED + 1);
    }

    /** Lit from behind. The renovated one is square, gray, cold and not quite in the middle. */
    private static void window(Sculpt s, double degrees, boolean renovated) {
        window(s, degrees, renovated, renovated ? Blocks.SEA_LANTERN : Blocks.OCHRE_FROGLIGHT, true);
    }

    private static void window(Sculpt s, double degrees, boolean renovated, Block light, boolean frame) {
        double turn = Math.toRadians(degrees);
        ring(ARENA, ARENA + 2.4, (x, z, r) -> {
            double along = (x + 0.5) * Math.cos(turn) + (z + 0.5) * Math.sin(turn), off = (z + 0.5) * Math.cos(turn) - (x + 0.5) * Math.sin(turn);
            if (along < 0) return;
            for (int y = BED + 2; y <= SHELF - 2; y++) {
                double up = y - (BED + 4), wide = renovated ? Math.max(Math.abs(off - 0.8), Math.abs(up)) : Math.hypot(off, up);
                if (wide < 1.75) s.set(x, y, z, light);
                else if (wide < 2.85 && frame) s.set(x, y, z, renovated ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.STRIPPED_BIRCH_WOOD);
            }
        });
    }

    /** The shelf round the bowl, knee-deep: two curved rows of stone benches for an audience that is not there. */
    private static void seats(Sculpt s) {
        ring(ARENA, 33.4, (x, z, r) -> {
            if (r > ARENA + 5 && s.v.isFull(x, WATER, z)) return;
            double a = angle(x, z);
            s.set(x, SHELF, z, r < ARENA + 1.3 ? Mix.of(TRIM).at(x, SHELF, z, s.seed, 0) : STONE.at(x, SHELF, z, s.seed, 0));
            boolean aisle = fromWalk(x, z) < 4 || Math.abs(Math.abs(x + 0.5) - Math.abs(z + 0.5)) < 2.4;
            if (aisle || stream(a)) return;
            if (r > 28 && r <= 29.3) s.set(x, WATER, z, logged(Sculpt.slab(Blocks.SMOOTH_SANDSTONE_SLAB, false), true));
            else if (r > 30.6 && r <= 31.9) s.set(x, WATER, z, PILLAR);
        });
    }

    // ---- The shore ---------------------------------------------------------------------------

    /** A stone edge, so the lake is a made thing, and posts with a lantern where the boardwalks start. */
    private static void shore(Sculpt s) {
        ring(33.4, 38.4, (x, z, r) -> {
            double a = angle(x, z);
            boolean paved = roofed(a, 1.5);
            // Past the edge the ground is the garden's, but the lake's old puddles there are filled in.
            if (stream(a) || r > 35 && !paved && s.v.isFull(x, SHORE, z)) return;
            for (int y = SHELF - 1; y < SHORE; y++) s.set(x, y, z, Garden.ROCK);
            s.set(x, SHORE, z, r <= 34.4 ? Mix.of(TRIM).at(x, SHORE, z, s.seed, 0) : paved ? STONE.at(x, SHORE, z, s.seed, 0) : Garden.GROUND.at(x, SHORE, z, s.seed, 0));
            for (int y = SHORE + 1; y <= SHORE + 3; y++) if (!s.v.isAir(x, y, z)) s.set(x, y, z, Sculpt.AIR);
        });
        for (int side : new int[] {-90, 90}) {
            for (int way = -1; way <= 1; way += 2) {
                for (double more : new double[] {8, 17}) {
                    double a = side + way * more;
                    if (stream(a)) continue;
                    BlockPos p = at(a, 34.6, SHORE);
                    s.set(p.getX(), SHORE, p.getZ(), TRIM);
                    s.set(p.getX(), SHORE + 1, p.getZ(), TRIM);
                    s.set(p.getX(), SHORE + 2, p.getZ(), more < 10 ? Blocks.CHISELED_SANDSTONE : Blocks.LANTERN);
                    if (more < 10) s.set(p.getX(), SHORE + 3, p.getZ(), Blocks.LANTERN);
                }
            }
        }
    }

    private static final double[] COLUMNS = {9, 16.5, 24, 31.5, 39};
    private static final double INNER = 34.5, OUTER = 37.6, RIDGE = 36.05;
    private static final int CEILING = SHORE + 6;

    /** Under one of the four roofs, which lie to either side of the west and the east boardwalk. */
    private static boolean roofed(double degrees, double more) {
        double off = Math.min(apart(degrees, 0), apart(degrees, 180));
        return off > COLUMNS[0] - more && off < COLUMNS[4] + more;
    }

    /** The end that was made more efficient: from here on, in the north-east. */
    private static boolean renovated(double degrees) {
        return degrees < -28 && degrees > -45;
    }

    /** Two rows of columns under a tiled roof, open to both sides. North and south stay free: that is where the view is. */
    private static void colonnade(Sculpt s) {
        ring(32.9, 39.2, (x, z, r) -> {
            double a = angle(x, z), off = Math.abs(r - RIDGE);
            if (!roofed(a, 1.6)) return;
            boolean gray = renovated(a);
            if (gray) {
                // Poured flat, and it stops where the bucket was empty.
                if (a > -37 && off < 2.6) s.set(x, CEILING, z, Blocks.LIGHT_GRAY_CONCRETE);
                return;
            }
            int half = (int) Math.floor((3.2 - off) * 1.1);
            if (off < 2.35) s.set(x, CEILING, z, off > 1.1 && off < 2.1 ? Blocks.STRIPPED_BIRCH_WOOD : Blocks.BIRCH_PLANKS);
            for (int h = 0; h <= half; h += 2) {
                boolean top = h + 2 > half;
                s.set(x, CEILING + (off < 2.35 ? 1 : 0) + h / 2, z, top && half % 2 == 0 ? Sculpt.slab(Blocks.BRICK_SLAB, false) : Blocks.BRICKS.defaultBlockState());
            }
        });
        for (int side = 0; side <= 180; side += 180) {
            for (int way = -1; way <= 1; way += 2) {
                for (int i = 0; i < COLUMNS.length; i++) {
                    double a = side + way * COLUMNS[i];
                    boolean last = side == 0 && way < 0 && i == 4;
                    column(s, at(a, INNER, SHORE), last);
                    column(s, at(a, OUTER, SHORE), false);
                    if (i == 4) continue;
                    double mid = side + way * (COLUMNS[i] + COLUMNS[i + 1]) / 2;
                    boolean gray = renovated(mid);
                    if (!gray || i < 3) {
                        BlockPos lamp = at(mid, RIDGE, CEILING - 1);
                        if (gray) s.set(lamp.getX(), CEILING, lamp.getZ(), Blocks.SEA_LANTERN);
                        else s.set(lamp.getX(), lamp.getY(), lamp.getZ(), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                    }
                    // A bench with a view of the water in every other bay.
                    if (i % 2 == 0 && !gray) {
                        ring(INNER - 0.6, INNER + 0.4, (x, z, r) -> {
                            if (apart(angle(x, z), mid) < 2.3) s.set(x, SHORE + 1, z, Sculpt.slab(Blocks.BIRCH_SLAB, false));
                        });
                    }
                }
            }
        }
        scaffold(s);
    }

    /** A wide foot, a slim shaft and a head that opens out under the beam. */
    private static void column(Sculpt s, BlockPos p, boolean unfinished) {
        int x = p.getX(), z = p.getZ();
        s.set(x, SHORE + 1, z, TRIM);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int fx = x + d.getStepX(), fz = z + d.getStepZ();
            if (s.v.isAir(fx, SHORE + 1, fz) && s.v.isFull(fx, SHORE, fz)) s.set(fx, SHORE + 1, fz, Sculpt.slab(Blocks.CUT_SANDSTONE_SLAB, false));
            if (!unfinished) s.set(fx, CEILING - 1, fz, Sculpt.stairs(Blocks.BIRCH_STAIRS, d.getOpposite(), true));
        }
        for (int y = SHORE + 2; y < CEILING - (unfinished ? 2 : 0); y++) s.set(x, y, z, Blocks.STRIPPED_BIRCH_LOG);
        if (!unfinished) s.set(x, CEILING, z, Blocks.STRIPPED_BIRCH_WOOD);
    }

    /** The renovation: a column that misses its roof, with the paperwork on it. */
    private static void scaffold(Sculpt s) {
        BlockPos p = at(-COLUMNS[4], INNER, SHORE), q = at(-COLUMNS[4], OUTER, SHORE);
        for (int[] d : new int[][] {{1, 1}, {1, 2}, {2, 1}}) {
            for (int y = SHORE + 1; y <= CEILING - (d[0] == 2 ? 2 : 0); y++) {
                s.set(p.getX() + d[0], y, p.getZ() + d[1], Blocks.SCAFFOLDING.defaultBlockState().setValue(net.minecraft.world.level.block.ScaffoldingBlock.DISTANCE, 0));
            }
        }
        s.wallSign(q.getX() + 1, SHORE + 3, q.getZ(), Direction.EAST, "killclaude.sign.assembly_order", 4);
    }

    // ---- What goes away ------------------------------------------------------------------------

    /** Four flights from the bed to the shelf, one under the end of each boardwalk. */
    private static void steps(Sculpt s, boolean there, boolean wet) {
        for (Direction out : Direction.Plane.HORIZONTAL) {
            Direction side = out.getClockWise();
            for (int i = 0; i < SHELF - BED; i++) {
                for (int w = -2; w <= 1; w++) {
                    int far = (int) ARENA - (SHELF - BED) + i + (out.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 1 : 0);
                    int x = out.getStepX() * far + Math.abs(side.getStepX()) * w, z = out.getStepZ() * far + Math.abs(side.getStepZ()) * w;
                    for (int y = BED + 1; y <= BED + 1 + i; y++) {
                        BlockState stone = y == BED + 1 + i ? logged(Sculpt.stairs(Blocks.SMOOTH_SANDSTONE_STAIRS, out, false), wet) : Blocks.SMOOTH_SANDSTONE.defaultBlockState();
                        s.set(x, y, z, there ? stone : Sculpt.AIR);
                    }
                }
            }
        }
    }

    /** Birch boardwalks from the shore to the island, with a lantern on every pile. On anything but {@code built} it takes them away. */
    private static void walks(Sculpt built, Sculpt s) {
        boolean there = s == built;
        for (Direction out : Direction.Plane.HORIZONTAL) {
            Direction side = out.getClockWise();
            for (int i = (int) ISLAND; i <= (int) LAKE + 6; i++) {
                for (int w = -3; w <= 2; w++) {
                    int far = i + (out.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 1 : 0);
                    int x = out.getStepX() * far + Math.abs(side.getStepX()) * w, z = out.getStepZ() * far + Math.abs(side.getStepZ()) * w;
                    // Planks that lie on the shore stay there.
                    if (r(x, z) < ISLAND || r(x, z) > (there ? LAKE + 6 : 33.4)) continue;
                    if (w == -3 || w == 2) {
                        // Piles beside the planks. They reach a little way into the water, no more.
                        if (i < 14 || i > 30 || i % 5 != 0) continue;
                        for (int y = r(x, z) > ARENA ? WATER : WATER - 1; y <= SHORE + 1; y++) s.set(x, y, z, there ? logged((y <= SHORE ? Blocks.STRIPPED_BIRCH_LOG : Blocks.BIRCH_FENCE).defaultBlockState(), false) : Sculpt.AIR);
                        s.set(x, SHORE + 2, z, there ? Blocks.LANTERN.defaultBlockState() : Sculpt.AIR);
                        continue;
                    }
                    if (there ? s.v.isFull(x, SHORE, z) : !built.v.at(x, SHORE, z).is(Blocks.STRIPPED_BIRCH_WOOD) && !built.v.at(x, SHORE, z).is(Blocks.BIRCH_PLANKS)) continue;
                    s.set(x, SHORE, z, there ? (w == -2 || w == 1 ? Blocks.STRIPPED_BIRCH_WOOD : Blocks.BIRCH_PLANKS).defaultBlockState() : Sculpt.AIR);
                }
            }
        }
    }

    private static void island(Sculpt s) {
        ring(-1, ISLAND, (x, z, r) -> {
            // Narrower under water, so it stands like a table.
            for (int y = BED + 1; y <= SHORE; y++) {
                double wide = y >= WATER ? ISLAND : 6 + 3 * Math.pow((y - BED) / (double) (WATER - BED), 3);
                if (r <= wide) s.set(x, y, z, y == SHORE ? deck(r) : Garden.ROCK.at(x, y, z, s.seed, 0));
            }
        });
    }

    private static BlockState deck(double r) {
        return (r > ISLAND - 1.1 ? TRIM : PILLAR).defaultBlockState();
    }

    /** Two school bells under a little roof over the north boardwalk, just off the island, with the tower behind them. */
    private static void bell(Site site, Sculpt s) {
        bellHouse(s, true);
        s.wallSign(-3, SHORE + 2, BELL_Z + 1, Direction.SOUTH, "killclaude.sign.assembly", 4);
        for (int x = -1; x <= 0; x++) site.interacts.add(new Site.Interact("finale_bell_" + (x + 1), new BlockPos(x, SHORE + 3, BELL_Z), (live, player) -> live.run.ringBell(player)));
        site.examBell = new BlockPos(0, SHORE + 3, BELL_Z);
    }

    private static void bellHouse(Sculpt s, boolean there) {
        if (!there) {
            for (int x = -4; x <= 3; x++) for (int z = BELL_Z - 1; z <= BELL_Z + 1; z++) for (int y = WATER - 1; y <= SHORE + 7; y++) if (y > SHORE || x < -2 || x > 1) s.set(x, y, z, Sculpt.AIR);
            return;
        }
        for (int x : new int[] {-3, 2}) {
            for (int y = WATER - 1; y <= SHORE + 3; y++) s.set(x, y, BELL_Z, y == SHORE + 1 ? TRIM : Blocks.STRIPPED_BIRCH_LOG);
        }
        for (int x = -4; x <= 3; x++) {
            s.set(x, SHORE + 4, BELL_Z, Blocks.STRIPPED_BIRCH_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            s.set(x, SHORE + 4, BELL_Z - 1, Sculpt.stairs(Blocks.BRICK_STAIRS, Direction.SOUTH, false));
            s.set(x, SHORE + 4, BELL_Z + 1, Sculpt.stairs(Blocks.BRICK_STAIRS, Direction.NORTH, false));
            s.set(x, SHORE + 5, BELL_Z, Sculpt.slab(Blocks.BRICK_SLAB, false));
        }
        for (int x = -1; x <= 0; x++) {
            s.set(x, SHORE + 3, BELL_Z, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING).setValue(BellBlock.FACING, Direction.NORTH));
        }
    }

    // ---- Stages --------------------------------------------------------------------------------

    private static void stages(Site site) {
        Sculpt s = site.sculpt;
        for (int y = BED + 1; y <= WATER; y++) {
            int layer = y;
            site.stage("drain_" + y, o -> drain(s, o, layer));
        }
        site.stage("lake_drained", o -> {
            for (int y = BED + 1; y <= WATER; y++) drain(s, o, y);
        });
        // With whatever stands on it: the monument and its blooms, which only exist during a run. Four of its hour marks
        // lie in the floor just past the island's edge, and would stay behind when it sinks.
        site.stage("island_bare", o -> ring(-1, ISLAND + 0.6, (x, z, r) -> {
            for (int y = r <= ISLAND ? SHORE + 1 : SHORE; y <= SHORE + 9; y++) o.set(x, y, z, Sculpt.AIR);
        }));
        site.stage("island_gone", o -> ring(-1, ISLAND + 0.6, (x, z, r) -> {
            for (int y = r <= ISLAND ? BED + 1 : SHORE; y <= SHORE + 9; y++) o.set(x, y, z, Sculpt.AIR);
        }));
        site.stage("walks_gone", o -> {
            walks(s, o);
            bellHouse(o, false);
        });
        site.stage("steps_gone", o -> steps(o, false, false));
        site.stage("steps_back", o -> steps(o, true, false));
        site.stage("arena_fight", o -> {
            for (int bay = 2; bay < 16; bay += 4) window(o, bay * 22.5, bay == RENOVATED_BAY, Blocks.SEA_LANTERN, false);
            ring(ARENA, ARENA + 1, (x, z, r) -> {
                for (int y = BED + 1; y < BED + 4; y++) if (s.v.at(x, y, z).is(Blocks.BIRCH_FENCE)) o.set(x, y, z, Sculpt.AIR);
            });
        });
        // Every window warm again, the renovated one too.
        site.stage("arena_won", o -> {
            for (int bay = 2; bay < 16; bay += 4) window(o, bay * 22.5, bay == RENOVATED_BAY, Blocks.OCHRE_FROGLIGHT, false);
        });
    }

    private static void drain(Sculpt s, Sculpt o, int y) {
        ring(-1, LAKE + 8.6, (x, z, r) -> {
            BlockState there = s.v.at(x, y, z);
            if (r > LAKE + 7) {
                // The streams in and out are shut off, or they would run down into the fight.
                if (y == WATER && r < LAKE + 8.6) for (int deep = SHELF - 4; deep <= WATER; deep++) if (s.v.at(x, deep, z).is(Blocks.WATER)) o.set(x, deep, z, STONE);
            } else if (there.is(Blocks.WATER)) {
                o.set(x, y, z, Sculpt.AIR);
            } else if (there.hasProperty(BlockStateProperties.WATERLOGGED) && there.getValue(BlockStateProperties.WATERLOGGED)) {
                o.set(x, y, z, logged(there, false));
            }
        });
    }

    // ---- The fight's side of it ------------------------------------------------------------------

    private static void fight(Site site) {
        for (int bay = 1; bay < 16; bay += 2) {
            BlockPos p = gateSpot(bay * 22.5);
            site.examSpawns.add(ground(p.getX(), p.getY(), p.getZ()));
        }
        for (int i = 0; i < 4; i++) site.examSpawns.add(air(i % 2 == 0 ? 9 : -10, SHELF, i < 2 ? 9 : -10));
        site.examSpawns.add(turret(PIERS[0][0], BED + 6, PIERS[0][1]));
        site.examSpawns.add(turret(PIERS[2][0], BED + 6, PIERS[2][1]));
        site.examTrigger = box(-10, SHORE + 1, BELL_Z - 7, 9, SHORE + 5, 9);
        var walk = Terraces.plot("keeper_walk");
        // The middle is where four blocks meet.
        site.examFloor = new Site.ExamFloor(new Vec3(0, BED + 1, 0), 20, 12.5, new Vec3(walk.x() + 0.5, walk.y() + 1, walk.z() + 0.5));
        site.examDelay = RIDE + LOOK_ROUND;
        site.onExamStart = FinaleArena::start;
        site.onExamWon = FinaleArena::won;
    }

    /** The island is the lift: it goes down half a block at a time, and the water goes just ahead of it. */
    private static void start(LiveSite live) {
        face(live, "off");
        live.clearMonument();
        live.stage("island_bare");
        // Whoever stands on the boardwalk by the bell comes along.
        for (ServerPlayer player : live.playersHere()) {
            Vec3 at = player.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
            double r = Math.hypot(at.x, at.z);
            if (player.isSpectator() || r < ISLAND - 1.2) continue;
            live.run.teleport(player, live.site.world(new Vec3(at.x / r * 7, SHORE + 1, at.z / r * 7)), player.getYRot());
        }
        live.stage("walks_gone");
        for (int half = 1; half <= (SHORE - BED) * 2; half++) {
            int step = half;
            live.after(half * RIDE_STEP, () -> sink(live, step));
        }
        live.after(RIDE - 20, () -> live.stage("steps_gone"));
        live.after(RIDE + LOOK_ROUND - 1, () -> {
            face(live, "angry");
            live.stage("arena_fight");
            for (int bay = 1; bay < 16; bay += 2) live.sound(gateSpot(bay * 22.5), SoundEvents.FENCE_GATE_OPEN, 1f, 0.6f);
        });
        live.after(RIDE + LOOK_ROUND + 20, () -> keepIn(live, new HashMap<>()));
    }

    private static void sink(LiveSite live, int half) {
        int y = SHORE - half / 2;
        if (half % 2 == 1) {
            if (y - 1 > BED) live.stage("drain_" + (y - 1));
            ring(-1, ISLAND, (x, z, r) -> live.set(new BlockPos(x, y, z), Sculpt.slab(r > ISLAND - 1.1 ? Blocks.CUT_SANDSTONE_SLAB : Blocks.SMOOTH_SANDSTONE_SLAB, false)));
        } else {
            // The lower one first, so nobody falls further than the half step.
            ring(-1, ISLAND, (x, z, r) -> {
                BlockPos low = new BlockPos(x, y, z);
                live.set(low, y == BED ? live.site.authored(low) : deck(r));
                live.set(low.above(), Sculpt.AIR);
            });
        }
        if (half % 4 == 1) live.sound(new BlockPos(0, y, 0), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, 2f, 0.6f);
        if (half % 4 == 3) live.sound(new BlockPos(0, y, 0), SoundEvents.GRINDSTONE_USE, 0.6f, 0.5f);
        if (y - 1 <= BED) return;
        for (int i = 0; i < 12; i++) {
            Vec3 at = live.site.world(Vec3.atCenterOf(at(i * 30 + half * 11, 11 + (i % 3) * 5, y - 1)));
            live.level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.5, at.z, 12, 1.5, 0.1, 1.5, 0.1);
        }
    }

    /** The seats are for watching. Nobody shoots from there while the fight is on: a gust takes them back in. */
    private static void keepIn(LiveSite live, Map<UUID, Integer> gusts) {
        if (!live.fighting()) return;
        for (ServerPlayer player : live.playersHere()) {
            Vec3 at = player.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
            double r = Math.hypot(at.x, at.z);
            if (player.isSpectator() || r < ARENA || r > LAKE + 12 || at.y < SHELF) {
                gusts.remove(player.getUUID());
                continue;
            }
            // Caught on something, or holding on: the fourth one takes them all the way.
            if (gusts.merge(player.getUUID(), 1, Integer::sum) > 3) {
                gusts.remove(player.getUUID());
                live.run.teleport(player, live.site.world(new Vec3(at.x / r * 23, BED + 1, at.z / r * 23)), player.getYRot());
                continue;
            }
            player.setDeltaMovement(-at.x / r * 1.1, 0.45, -at.z / r * 1.1);
            player.hurtMarked = true;
            player.resetFallDistance();
            live.level.sendParticles(ParticleTypes.GUST, player.getX(), player.getY() + 0.5, player.getZ(), 1, 0, 0, 0, 0);
            live.sound(player.blockPosition().subtract(live.site.origin), SoundEvents.WIND_CHARGE_BURST.value(), 1f, 0.9f);
        }
        live.after(10, () -> keepIn(live, gusts));
    }

    private static void won(LiveSite live) {
        face(live, "smile");
        live.stage("steps_back");
        live.stage("arena_won");
        for (int i = 0; i < 4; i++) {
            int pier = i;
            live.after(10 + i * 8, () -> {
                BlockPos top = new BlockPos(PIERS[pier][0], BED + 6, PIERS[pier][1]);
                Vec3 at = live.site.world(Vec3.atCenterOf(top));
                live.level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, at.x, at.y + 1, at.z, 60, 0.5, 1, 0.5, 0.4);
                live.sound(top, SoundEvents.BELL_BLOCK, 1.5f, 0.8f + pier * 0.15f);
            });
        }
    }

    /** The Host Tower looks on, once it stands there. */
    private static void face(LiveSite live, String mood) {
        if (live.site.stages.containsKey("tower_face_" + mood)) live.stage("tower_face_" + mood);
    }
}
