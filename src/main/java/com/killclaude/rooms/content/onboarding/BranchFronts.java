package com.killclaude.rooms.content.onboarding;

import com.killclaude.physics.rope.RopeLook;
import com.killclaude.rooms.content.onboarding.built.drop_tower.DropTower;
import com.killclaude.rooms.content.onboarding.built.greenhouse.Greenhouse;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.physics.KinematicMover;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.content.onboarding.built.clock.ClockTower;
import com.killclaude.rooms.content.onboarding.built.playhouse.Playhouse;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Garden;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Looks;
import com.killclaude.rooms.style.Onb;
import com.killclaude.rooms.style.Props;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The seven branch entrances on {@link Terraces} (docs/layers/onboarding/ENTRANCES.md). Each is a building of its own that
 * tells you from across the lake what is behind it, in the look its branch has inside ({@link Looks}).
 *
 * <p>A slot is named after its branch, and so are its door, arrival, label and portal ({@code gate_<branch>}). The four
 * sealed branches have a lift car behind the door, the twin of the one their lobby starts with; the Drop Tower and the
 * Greenhouse are the branch themselves.
 */
final class BranchFronts {
    /** The plots this fills. */
    static final Set<String> SITES = Set.of("moving_parts", "containment", "load_test", "line_of_sight", "drop_tower", "greenhouse", ShedFront.ID);

    private static final BlockState GLASS = Blocks.YELLOW_STAINED_GLASS.defaultBlockState();

    private final Site site;
    private final Sculpt s;

    private BranchFronts(Site site, Sculpt s) {
        this.site = site;
        this.s = s;
    }

    /** @param buildings what stands on the tower's spot and on the house's */
    static void build(Site site, Sculpt s, List<String> buildings) {
        Look before = s.look;
        float depth = s.depth;
        s.depth = 0;
        BranchFronts fronts = new BranchFronts(site, s);
        fronts.station();
        fronts.playground();
        fronts.warehouse();
        fronts.observatory();
        if (buildings.contains(ClockTower.ID)) fronts.clockTower();
        else fronts.fairground();
        if (buildings.contains(Playhouse.ID)) fronts.playhouse();
        else fronts.greenhouse();
        new ShedFront(fronts, site, s).build();
        for (String id : SITES) fronts.lawn(Terraces.plot(id));
        s.look = before;
        s.depth = depth;
    }

    /** For {@code levelViews} and {@code roomShots}: every front from its road, and from far enough to judge its outline. */
    static void cameras(Site site) {
        ShedFront.cameras(site);
        site.camera("front_station", 70, 85, -70, 80, 94, -96).camera("front_station_door", 80, 86.6, -80, 77.6, 85, -90).camera("front_station_far", 52, 98, -66, 80, 92, -98).camera("front_station_back", 63, 91, -112, 84, 85, -102).camera("front_station_in", 78, 85, -87, 77, 85, -98)
                .camera("front_playground", -76, 71, -2, -104, 76, -6).camera("front_playground_far", -78, 90, 26, -108, 72, -8).camera("front_playground_in", -88, 74, 6, -112, 72, -10)
                .camera("front_warehouse", -50, 50, 58, -76, 56, 63).camera("front_warehouse_far", -34, 64, 98, -74, 52, 70).camera("front_warehouse_in", -69, 50, 57, -90, 52, 65).camera("front_quay", -54, 49, 76, -66, 52, 92)
                .camera("front_observatory", -72, 94, -72, -78, 101, -100).camera("front_observatory_far", -48, 104, -72, -78, 102, -100).camera("front_observatory_in", -78, 93, -90, -78, 97, -104)
                .camera("front_fair", 72, 71, -26, 100, 82, -36).camera("front_fair_far", 48, 84, 0, 104, 92, -34).camera("front_fair_side", 82, 76, 2, 94, 73, -22)
                .camera("front_greenhouse", 32, 50, 64, 60, 56, 68).camera("front_greenhouse_far", 26, 66, 92, 74, 56, 68).camera("fronts", 0, 120, 60, 0, 62, -30);
    }

    // ---- What they share -------------------------------------------------------------------------

    /**
     * The way into a sealed branch: a door in the building's front, and the car behind it.
     *
     * @param x,z   the middle of the door, in the front wall
     * @param cx,cz the middle of the car
     */
    void way(String id, int x, int f, int z, Direction faces, int cx, int cz) {
        Halls.car(s, cx, cz, f - 1, faces);
        Halls.gate(site, s, "gate_" + id, x, f, z, faces, true);
        // Where a door takes a window's place, the sill in front of it goes too.
        Direction right = faces.getCounterClockWise();
        for (int w = -2; w <= 2; w++) for (int h = 0; h <= 3; h++) s.set(x + faces.getStepX() + right.getStepX() * w, f + h, z + faces.getStepZ() + right.getStepZ() * w, Sculpt.AIR);
        site.slots.add(id);
        site.portals.add(new Site.Portal("gate_" + id, box(cx - 2, f, cz - 2, cx + 2, f + 2, cz + 2), true, "wing:" + id));
        site.arrival("gate_" + id, x + 0.5 + faces.getStepX() * 4, f, z + 0.5 + faces.getStepZ() * 4, faces.toYRot());
        site.labels.put("gate_" + id, new Vec3(x + 0.5 + faces.getStepX() * 1.6, f + 5.6, z + 0.5 + faces.getStepZ() * 1.6));
    }

    /** Claude's own cheerful words by the path. What was done to the place since is in the chat at the renovation. */
    void notice(int x, int f, int z, Direction faces, String id) {
        s.sign(x, f, z, faces, "killclaude.sign.front_" + id, 4);
        Direction right = faces.getCounterClockWise();
        s.set(x - right.getStepX() * 3, f, z - right.getStepZ() * 3, Blocks.OXEYE_DAISY);
    }

    /** Paving on the ground that is there, a little uneven at the edges. */
    void pave(int x0, int z0, int x1, int z1, int floor, Mix mix, double worn) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                boolean edge = x == Math.min(x0, x1) || x == Math.max(x0, x1) || z == Math.min(z0, z1) || z == Math.max(z0, z1);
                if (edge && s.roll(x, floor, z, 950) < worn || !s.v.isFull(x, floor, z) || !s.v.isOpen(x, floor + 1, z)) continue;
                s.set(x, floor, z, mix);
                s.set(x, floor + 1, z, Sculpt.AIR);
            }
        }
    }

    /** The bare building ground that is left over becomes garden again. */
    private void lawn(Plot p) {
        int r = p.radius() + 1;
        for (int x = p.x() - r; x <= p.x() + r; x++) {
            for (int z = p.z() - r; z <= p.z() + r; z++) {
                if (Math.hypot(x - p.x(), z - p.z()) > r || !s.v.isAir(x, p.y() + 1, z)) continue;
                BlockState there = s.v.at(x, p.y(), z);
                if (!there.is(Blocks.COARSE_DIRT) && !there.is(Blocks.GRASS_BLOCK) && !there.is(Blocks.MOSS_BLOCK) && !there.is(Blocks.ROOTED_DIRT)) continue;
                s.set(x, p.y(), z, Garden.GROUND);
                double k = s.roll(x, p.y(), z, 951), drift = com.killclaude.rooms.sculpt.Noise.at(952, x / 6.0, 0, z / 6.0);
                if (k < 0.16) s.set(x, p.y() + 1, z, Blocks.SHORT_GRASS);
                else if (k < 0.16 + Math.max(0, drift - 0.45) * 1.2) s.set(x, p.y() + 1, z, drift > 0.62 ? Blocks.OXEYE_DAISY : Blocks.WHITE_TULIP);
            }
        }
    }

    /**
     * Four outside walls in the current look: brick or timber foot, posts that stand out, a window in every bay and a
     * cornice. Odd sizes only; bays are counted from the middle of each side, so a door in the middle fits one.
     */
    void walls(int x0, int z0, int x1, int z1, int f, int height, int bay, boolean windows) {
        Look look = s.look;
        for (Direction out : Direction.Plane.HORIZONTAL) {
            boolean alongX = out.getAxis() == Direction.Axis.Z;
            int half = (alongX ? x1 - x0 : z1 - z0) / 2, mx = (x0 + x1) / 2, mz = (z0 + z1) / 2;
            int wall = out == Direction.NORTH ? z0 : out == Direction.SOUTH ? z1 : out == Direction.WEST ? x0 : x1;
            for (int w = -half; w <= half; w++) {
                int x = alongX ? mx + w : wall, z = alongX ? wall : mz + w;
                int in = Math.floorMod(w + bay / 2, bay) - bay / 2;
                boolean corner = Math.abs(w) == half, post = corner || Math.abs(in) == bay / 2 && half - Math.abs(w) > 2;
                for (int h = 0; h < height; h++) {
                    int y = f + h;
                    boolean window = windows && !post && half - Math.abs(w) > 2 && Math.abs(in) <= 1 && h >= 2 && h <= height - 3 && (h < height - 3 || in == 0);
                    s.set(x, y, z, window ? GLASS : (h < 2 ? look.base : h == height - 1 ? look.frieze : look.body).at(x, y, z, s.seed, 0));
                    if (window && h == 2) s.set(x + out.getStepX(), y - 1, z + out.getStepZ(), slab(look.slab, true));
                    if (post) s.set(x + out.getStepX(), y, z + out.getStepZ(), h == 0 ? look.foot : h == height - 1 ? look.head : look.post(1, h, height - h));
                    else if (h == height - 1) s.set(x + out.getStepX(), y, z + out.getStepZ(), stairs(look.step, out.getOpposite(), true));
                }
            }
        }
        s.box(x0, f - 1, z0, x1, f - 1, z1, look.floor);
        s.box(x0 + 1, f + height - 1, z0 + 1, x1 - 1, f + height - 1, z1 - 1, look.ceiling);
        s.clear(x0 + 1, f, z0 + 1, x1 - 1, f + height - 2, z1 - 1);
    }

    /** A gable roof whose eaves stand {@code over} blocks out. {@code y} is the first row above the walls. */
    void gable(int x0, int z0, int x1, int z1, int y, int over, boolean alongX, Block tile, Block ridge, Mix end, Block board) {
        int a0 = alongX ? x0 : z0, a1 = alongX ? x1 : z1, b0 = (alongX ? z0 : x0) - over, b1 = (alongX ? z1 : x1) + over;
        Direction up = alongX ? Direction.SOUTH : Direction.EAST;
        for (int i = 0; b0 + i <= b1 - i; i++) {
            int h = y - over + i;
            for (int a = a0 - over; a <= a1 + over; a++) {
                boolean verge = a == a0 - over || a == a1 + over;
                for (int side = 0; side < 2; side++) {
                    int b = side == 0 ? b0 + i : b1 - i, x = alongX ? a : b, z = alongX ? b : a;
                    if (b0 + i == b1 - i) s.set(x, h, z, slab(ridge, false));
                    else s.set(x, h, z, stairs(tile, side == 0 ? up : up.getOpposite(), false));
                    if (verge) s.set(x, h - 1, z, board);
                    else if (i > over && a >= a0 && a <= a1) s.set(x, h - 1, z, Blocks.SPRUCE_PLANKS);
                }
            }
            if (i <= over) continue;
            for (int b = b0 + i; b <= b1 - i; b++) for (int a : new int[] {a0, a1}) s.set(alongX ? a : b, h - 1, alongX ? b : a, end);
        }
    }

    /** A roof that slopes in from all four sides, with wooden hips. {@code steep} rows go straight up for every one in. */
    private int hip(int x0, int z0, int x1, int z1, int y, int steep, Block tile, Block full, BlockState hips) {
        int h = y;
        for (int i = 0; x0 + i <= x1 - i && z0 + i <= z1 - i; i++) {
            int ax = x0 + i, bx = x1 - i, az = z0 + i, bz = z1 - i;
            for (int k = 0; k < (i == 0 ? 1 : steep); k++, h++) {
                boolean last = i == 0 || k == steep - 1;
                for (int x = ax; x <= bx; x++) {
                    s.set(x, h, az, last ? stairs(tile, Direction.SOUTH, false) : full.defaultBlockState());
                    s.set(x, h, bz, last ? stairs(tile, Direction.NORTH, false) : full.defaultBlockState());
                }
                for (int z = az; z <= bz; z++) {
                    s.set(ax, h, z, last ? stairs(tile, Direction.EAST, false) : full.defaultBlockState());
                    s.set(bx, h, z, last ? stairs(tile, Direction.WEST, false) : full.defaultBlockState());
                }
                for (int x : new int[] {ax, bx}) for (int z : new int[] {az, bz}) s.set(x, h, z, hips);
            }
        }
        return h;
    }

    /** A round roof coming to a point, in stripes. */
    private void cone(double cx, double cz, double r, int y, int height, Block a, Block b, int stripes) {
        s.fill(Sdf.lathe(cx, cz, r + 1, y, y + height, h -> Math.max(0.6, r * Math.pow(1 - (h - y) / (height + 0.5), 1.25))), (x, h, z, seed, depth) -> {
            // On a small one, wedges turn to noise: rings instead.
            double turn = r < 4.5 ? h - y : (Math.atan2(z + 0.5 - cz, x + 0.5 - cx) / (Math.PI * 2) + 1) * stripes;
            return (Math.floorMod((int) Math.floor(turn), 2) == 0 ? a : b).defaultBlockState();
        });
        int px = (int) Math.floor(cx), pz = (int) Math.floor(cz);
        s.set(px, y + height + 1, pz, Blocks.SPRUCE_FENCE);
        s.set(px, y + height + 2, pz, Blocks.SPRUCE_FENCE);
        s.set(px, y + height + 3, pz, Blocks.YELLOW_WOOL);
        s.set(px + 1, y + height + 3, pz, Blocks.WHITE_WOOL);
    }

    void hang(int x, int y, int z) {
        s.set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private static BlockState log(Block block, Direction.Axis axis) {
        return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    // ---- Moving Parts: the garden station ----------------------------------------------------------

    /** A little station with a clock tower over the lift, a platform behind, and a line that goes into the cliff. */
    private void station() {
        s.look = Looks.RAILWAY;
        int f = Terraces.STATION + 1, x0 = 67, x1 = 89, z0 = -100, z1 = -86, cx = 78, cz = -94;
        s.clear(x0 - 3, f, z0 - 9, x1 + 3, f + 12, z1 + 5);
        walls(x0, z0, x1, z1, f, 9, 6, true);
        gable(x0, z0, x1, z1, f + 9, 2, true, Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB, s.look.body, Blocks.STRIPPED_SPRUCE_WOOD);
        // Two dormers, so the long roof has something to say.
        for (int x : new int[] {70, 86}) {
            s.box(x - 1, f + 10, z1 - 3, x + 1, f + 12, z1 - 1, s.look.body);
            s.set(x, f + 11, z1 - 1, s.look.light);
            gable(x - 1, z1 - 4, x + 1, z1 - 1, f + 13, 1, false, Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB, s.look.body, Blocks.STRIPPED_SPRUCE_WOOD);
        }
        clockTower(cx, cz, f + 9, f + 30);
        way("moving_parts", cx, f, z1, Direction.SOUTH, cx, cz);

        // The porch: a glass and timber canopy on four posts.
        for (int x : new int[] {71, 75, 81, 85}) {
            s.set(x, f, z1 + 4, s.look.foot);
            for (int h = 1; h < 6; h++) s.set(x, f + h, z1 + 4, Blocks.STRIPPED_SPRUCE_WOOD);
        }
        for (int x = 69; x <= 87; x++) {
            for (int d = 1; d <= 5; d++) s.set(x, f + 7 - d / 3, z1 + d, d == 5 || x == 69 || x == 87 ? slab(Blocks.SPRUCE_SLAB, false) : Math.floorMod(x - 75, 4) == 0 ? slab(Blocks.SPRUCE_SLAB, false) : slab(Blocks.BRICK_SLAB, false));
            if (x % 2 == 0) s.set(x, f + 5, z1 + 5, Blocks.BIRCH_TRAPDOOR.defaultBlockState().setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true).setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, Direction.SOUTH));
        }
        for (int x : new int[] {73, 83}) hang(x, f + 5, z1 + 3);
        pave(69, z1 + 1, 87, z1 + 6, f - 1, s.look.floor, 0.3);
        pave(68, z1 + 7, 80, z1 + 12, f - 1, Garden.PATH, 0.4);
        Props.bench(s, 71, f, z1 + 1, Direction.SOUTH, 3);
        Props.luggage(s, 84, f, z1 + 2);
        Props.flowerBed(s, 83, f, z1 + 7, 88, z1 + 9, Blocks.WHITE_TULIP, Blocks.OXEYE_DAISY);
        notice(65, f, z1 + 5, Direction.SOUTH, "moving_parts");

        // Waiting room.
        Props.bench(s, 69, f, z0 + 4, Direction.EAST, 1);
        for (int z = z0 + 5; z < z1 - 3; z++) s.set(68, f, z, stairs(Blocks.SPRUCE_STAIRS, Direction.WEST, false));
        s.box(87, f, z0 + 3, 87, f, z1 - 4, Blocks.SPRUCE_PLANKS);
        for (int z = z0 + 3; z <= z1 - 4; z += 2) s.set(87, f + 1, z, z % 4 == 0 ? Blocks.POTTED_OXEYE_DAISY.defaultBlockState() : Blocks.LANTERN.defaultBlockState());
        for (int[] l : new int[][] {{71, -90}, {71, -97}, {85, -90}, {85, -97}}) hang(l[0], f + 7, l[1]);

        platform(f);
        Props.renovation(s, 91 - 4, f, z1 + 1, Direction.SOUTH, "killclaude.sign.order_moving");
    }

    /** Nine across, a clock on every side, open under its roof with a bell in it. */
    private void clockTower(int cx, int cz, int y, int top) {
        for (int h = y - 1; h <= top; h++) {
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    int a = Math.max(Math.abs(dx), Math.abs(dz)), b = Math.min(Math.abs(dx), Math.abs(dz));
                    if (a < 4) continue;
                    boolean corner = b >= 3, open = h > top - 5 && h < top;
                    if (open && !corner) continue;
                    s.set(cx + dx, h, cz + dz, corner ? b == 4 ? Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState() : Blocks.BRICKS.defaultBlockState()
                            : h == top - 5 || h == top ? Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState() : s.look.body.at(cx + dx, h, cz + dz, s.seed, 0));
                }
            }
        }
        s.box(cx - 3, top - 5, cz - 3, cx + 3, top - 5, cz + 3, Blocks.SPRUCE_PLANKS);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Props.clock(s, cx + d.getStepX() * 4, top - 10, cz + d.getStepZ() * 4, d, 3);
            Direction right = d.getClockWise();
            for (int w = -4; w <= 4; w++) {
                int px = cx + d.getStepX() * 5 + right.getStepX() * w, pz = cz + d.getStepZ() * 5 + right.getStepZ() * w;
                s.set(px, top - 5, pz, stairs(Blocks.SPRUCE_STAIRS, d.getOpposite(), true));
                if (Math.abs(w) < 3) s.set(cx + d.getStepX() * 4 + right.getStepX() * w, top - 4, cz + d.getStepZ() * 4 + right.getStepZ() * w, Blocks.SPRUCE_FENCE);
            }
        }
        s.set(cx, top - 1, cz, Blocks.GOLD_BLOCK);
        s.set(cx, top - 2, cz, s.look.light);
        s.box(cx - 3, top, cz - 3, cx + 3, top, cz + 3, Blocks.SPRUCE_PLANKS);
        int peak = hip(cx - 5, cz - 5, cx + 5, cz + 5, top + 1, 2, Blocks.BRICK_STAIRS, Blocks.BRICKS, Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
        for (int h = peak; h < peak + 3; h++) s.set(cx, h, cz, Blocks.SPRUCE_FENCE);
        s.set(cx, peak + 3, cz, Blocks.WAXED_COPPER_BLOCK);
    }

    /** Behind the station: the platform under its own roof, two tracks' width of ballast, a train, and the tunnel. */
    private void platform(int f) {
        int track = -107, west = 58, tunnel = 0;
        for (int x = 94; x <= 116 && tunnel == 0; x++) if (s.v.isFull(x, f + 4, track) && s.v.isFull(x, f + 2, track - 1) && s.v.isFull(x, f + 2, track + 1)) tunnel = x;
        if (tunnel == 0) tunnel = 104;
        s.box(64, f - 1, -104, 92, f - 1, -101, (x, y, z, seed, depth) -> (z == -104 ? s.look.rim : s.look.floor).at(x, y, z, seed, depth));
        for (int x = 66; x <= 90; x += 6) {
            s.set(x, f, -103, s.look.foot);
            for (int h = 1; h < 6; h++) s.set(x, f + h, -103, Blocks.STRIPPED_SPRUCE_WOOD);
            hang(x + 3, f + 5, -102);
        }
        for (int x = 64; x <= 92; x++) for (int z = -105; z <= -103; z++) s.set(x, f + 6, z, z == -105 ? slab(Blocks.BIRCH_SLAB, true) : slab(Blocks.BRICK_SLAB, false));
        s.box(64, f + 6, -102, 92, f + 6, -102, slab(Blocks.BRICK_SLAB, true));
        for (int x = west; x <= tunnel + 9; x++) {
            boolean in = x >= tunnel;
            if (in) {
                for (int z = track - 4; z <= track + 4; z++) for (int h = -1; h <= 7; h++) s.set(x, f + h, z, x == tunnel + 9 ? Blocks.BLACK_CONCRETE : Blocks.BRICKS);
                s.clear(x, f, track - 2, x, f + 4, track + 2);
                s.clear(x, f + 5, track - 1, x, f + 5, track + 1);
                if (x == tunnel + 9) s.box(x, f, track - 2, x, f + 5, track + 2, Blocks.BLACK_CONCRETE);
            } else {
                for (int z = track - 2; z <= track + 2; z++) {
                    if (s.v.at(x, f, z).is(Blocks.BRICKS)) continue;
                    s.clear(x, f, z, x, f + 5, z);
                }
            }
            for (int z = track - 2; z <= track + 2; z++) s.set(x, f - 1, z, Math.abs(z - track) == 1 || Math.floorMod(x, 2) == 0 && Math.abs(z - track) < 2 ? Blocks.SPRUCE_PLANKS : Blocks.TUFF);
            for (int z : new int[] {track}) s.set(x, f, z, Blocks.RAIL.defaultBlockState().setValue(net.minecraft.world.level.block.RailBlock.SHAPE, net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST));
        }
        // The portal, proud of the rock, with the smile over it.
        for (int z = track - 5; z <= track + 5; z++) {
            for (int h = 0; h <= 9; h++) {
                int a = Math.abs(z - track);
                if (a <= 2 && h <= 4 || a <= 1 && h == 5 || h > 9 - Math.max(0, a - 3)) continue;
                boolean ring = a == 3 && h <= 5 || a == 2 && h == 5 || a <= 1 && h == 6;
                s.set(tunnel - 1, f + h, z, ring ? Blocks.CUT_SANDSTONE : Blocks.BRICKS);
            }
        }
        for (int z : new int[] {track - 2, track + 2}) s.set(tunnel - 1, f + 8, z, s.look.light);
        s.box(tunnel - 1, f + 7, track - 1, tunnel - 1, f + 7, track + 1, Blocks.POLISHED_DEEPSLATE);
        s.box(west - 1, f, track - 2, west - 1, f + 1, track + 2, Blocks.STRIPPED_SPRUCE_WOOD);
        s.set(west, f + 1, track, Blocks.SEA_LANTERN);
        // Where the line ends: what was left over from laying it.
        for (int i = 0; i < 3; i++) s.box(west - 4, f + i, track - 1 + i, west - 2, f + i, track + 2, log(Blocks.SPRUCE_LOG, Direction.Axis.X));
        s.box(west - 5, f - 1, track - 3, west - 1, f - 1, track + 3, Blocks.TUFF);
        Props.signal(s, 62, f, -104, Direction.EAST, 7);
        Props.signal(s, 93, f, -103, Direction.WEST, 7);
        // The train: an engine and two carriages, waiting.
        Props.engine(s, 87, f, track, Direction.EAST);
        carriage(78, f, track, Blocks.BIRCH_PLANKS);
        carriage(68, f, track, Blocks.TERRACOTTA);
    }

    private void carriage(int cx, int f, int cz, Block paint) {
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = cz - 1; z <= cz + 1; z++) {
                boolean end = Math.abs(x - cx) == 4;
                s.set(x, f, z, z == cz ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Math.abs(x - cx) == 3 ? log(Blocks.DARK_OAK_LOG, Direction.Axis.Z) : slab(Blocks.POLISHED_DEEPSLATE_SLAB, true));
                s.set(x, f + 1, z, paint);
                s.set(x, f + 2, z, Math.floorMod(x - cx, 2) == 0 || end ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : GLASS);
                s.set(x, f + 3, z, Blocks.SMOOTH_SANDSTONE);
                s.set(x, f + 4, z, slab(Blocks.SPRUCE_SLAB, false));
            }
        }
    }

    // ---- Containment: the walled playground ----------------------------------------------------------

    /** A round wall of toy blocks with a fort for a gate, and a play castle inside with the lift at its heart. */
    private void playground() {
        s.look = Looks.PLAYGROUND;
        Plot p = Terraces.plot("containment");
        int f = p.y() + 1, cx = p.x() - 2, cz = p.z(), gate = p.x() + 22;
        double mx = p.x() + 0.5, mz = p.z() + 0.5;
        s.clear(p.x() - 23, f, p.z() - 23, p.x() + 23, f + 3, p.z() + 23);
        Block[] paint = Props.PAINT;
        // The wall: birch foot, cream, a white coping, round windows with a painted ring in every other bay.
        s.fill(Sdf.cylinder(mx, mz, 22.6, f, f + 5).cut(Sdf.cylinder(mx, mz, 21, f, f + 5)), (x, y, z, seed, depth) -> {
            int h = y - f;
            double a = (Math.atan2(z - p.z(), x - p.x()) / (Math.PI * 2) + 1) * 18, t = Math.abs(a - Math.floor(a) - 0.5) * 7.6, d = Math.hypot(t, h - 3);
            if (h == 0) return Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState();
            if (h == 5) return Blocks.WHITE_CONCRETE.defaultBlockState();
            if (d < 1.2) return GLASS;
            return d < 2.3 && h > 0 ? paint((int) Math.floor(a)).defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        });
        s.clear(gate - 5, f, cz - 10, p.x() + 24, f + 5, cz + 10);
        for (int i = 0; i < 18; i++) {
            double a = i / 18.0 * Math.PI * 2;
            int px = (int) Math.floor(mx + Math.cos(a) * 21.8), pz = (int) Math.floor(mz + Math.sin(a) * 21.8);
            if (px >= gate - 6 && Math.abs(pz - cz) < 12) continue;
            toyPillar(px, f, pz, 7, i);
        }
        fort(gate, f, cz);
        castle(cx, f, cz);
        way("containment", gate, f, cz, Direction.EAST, cx, cz);

        // The yard.
        pave(cx + 6, cz - 2, gate + 3, cz + 2, f - 1, s.look.floor, 0);
        Props.hopscotch(s, gate - 11, f - 1, cz + 4, Direction.WEST);
        s.fill(Sdf.cylinder(cx + 7.5, cz - 13.5, 4.6, f - 1, f), (x, y, z, seed, depth) -> {
            boolean rim = Math.hypot(x + 0.5 - cx - 7.5, z + 0.5 - cz + 13.5) > 3.6;
            return rim ? Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState() : y == f ? Sculpt.AIR : Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        });
        s.set(cx + 7, f, cz - 15, Blocks.SANDSTONE_WALL);
        s.box(cx + 5, f, cz - 13, cx + 6, f, cz - 12, Blocks.CUT_SANDSTONE);
        s.set(cx + 5, f + 1, cz - 13, slab(Blocks.SANDSTONE_SLAB, false));
        swings(cx + 3, f, cz + 14);
        seesaw(cx - 12, f, cz + 12);
        Props.toyBlock(s, cx - 14, f, cz - 11, 3, paint[2]);
        Props.toyBlock(s, cx - 11, f, cz - 13, 2, paint[0]);
        Props.toyBlock(s, cx - 13, f + 3, cz - 11, 2, paint[1]);
        Props.toyBlock(s, cx + 14, f, cz + 11, 2, paint[0]);
        Props.renovation(s, gate + 1, f, cz + 8, Direction.EAST, "killclaude.sign.order_play");
        notice(gate + 4, f, cz - 7, Direction.EAST, "containment");
        for (int side : new int[] {-1, 1}) Props.lampPost(s, gate + 4, f, cz + side * 4, 3);
    }

    /** Yellow or pink. Green is kept for the slide, so that is what you see first. */
    private static Block paint(int i) {
        return Props.PAINT[Math.floorMod(i, 2) * 2];
    }

    /** A fat post of painted rings with a ball on top. */
    private void toyPillar(int x, int f, int z, int height, int first) {
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 1.3, f, f + height - 1), (bx, y, bz, seed, depth) -> (y == f ? Blocks.STRIPPED_BIRCH_WOOD : (y - f) % 3 == 0 ? Blocks.WHITE_CONCRETE : paint(first)).defaultBlockState());
        s.fill(Sdf.sphere(x + 0.5, f + height + 1, z + 0.5, 1.7), Mix.of(paint(first)));
        s.set(x, f + height + 2, z, s.look.light);
    }

    /** The gate: a toy fort's front, nineteen across, whose face is the smile. */
    private void fort(int x, int f, int cz) {
        for (int z = cz - 9; z <= cz + 9; z++) {
            int a = Math.abs(z - cz), top = a <= 4 ? 11 : 7;
            for (int h = 0; h <= top; h++) {
                for (int d = 0; d < 2; d++) {
                    BlockState state = h == 0 ? Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState() : h == top ? Blocks.WHITE_CONCRETE.defaultBlockState() : a == 4 && h > 0 ? Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState();
                    s.set(x - d, f + h, z, a <= 2 && h < 4 ? Sculpt.AIR : state);
                }
            }
            if (Math.floorMod(z - cz, 2) == 0) s.box(x - 1, f + top + 1, z, x, f + top + 1, z, paint((z - cz) / 2));
        }
        // Eyes and a smile.
        for (int side : new int[] {-1, 1}) s.box(x, f + 8, cz + side * 2, x, f + 9, cz + side * 2, s.look.light);
        for (int w = -2; w <= 2; w++) s.set(x, f + (Math.abs(w) == 2 ? 7 : 6), cz + w, Blocks.BROWN_TERRACOTTA);
        toyPillar(x, f, cz - 10, 10, 0);
        toyPillar(x, f, cz + 10, 10, 1);
        // The gate that now locks from outside: bars and a gray bolt across the top of it.
        s.box(x + 1, f + 4, cz - 3, x + 1, f + 4, cz + 3, Blocks.GRAY_CONCRETE);
        s.set(x + 1, f + 4, cz + 3, Blocks.SEA_LANTERN);
        for (int side : new int[] {-3, 3}) s.box(x + 1, f, cz + side, x + 1, f + 3, cz + side, Blocks.IRON_BARS);
    }

    /** Three towers and a slide that goes round the tallest. */
    private void castle(int cx, int f, int cz) {
        double mx = cx + 0.5, mz = cz + 0.5;
        s.clear(cx - 11, f, cz - 11, cx + 11, f + 34, cz + 11);
        Mix wall = (x, y, z, seed, depth) -> {
            int h = y - f;
            double a = (Math.atan2(z - cz, x - cx) / (Math.PI * 2) + 1) * 8, t = Math.abs(a - Math.round(a));
            if (h == 0) return Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState();
            if (h == 8 || h == 16) return Blocks.WHITE_CONCRETE.defaultBlockState();
            if (t < 0.12) return paint((int) Math.round(a)).defaultBlockState();
            if (Math.abs(t - 0.5) < 0.2 && (h >= 3 && h <= 5 || h >= 11 && h <= 13)) return GLASS;
            return Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        };
        s.fill(Sdf.cylinder(mx, mz, 7.4, f - 1, f - 1), s.look.floor);
        s.fill(Sdf.cylinder(mx, mz, 7.4, f, f + 8), wall);
        s.carve(Sdf.cylinder(mx, mz, 6.2, f, f + 7));
        // Battlements on the first tier, the second tier, and its hat.
        s.fill(Sdf.cylinder(mx, mz, 8.2, f + 8, f + 8), Mix.of(Blocks.WHITE_CONCRETE));
        s.fill(Sdf.cylinder(mx, mz, 8.2, f + 9, f + 9).cut(Sdf.cylinder(mx, mz, 7.2, f + 9, f + 9)), (x, y, z, seed, depth) -> Math.floorMod((int) Math.floor((Math.atan2(z - cz, x - cx) / (Math.PI * 2) + 1) * 24), 2) == 0
                ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : Sculpt.AIR);
        s.fill(Sdf.cylinder(mx, mz, 4.6, f + 9, f + 17), wall);
        cone(mx, mz, 6.2, f + 18, 10, Blocks.TERRACOTTA, Blocks.BRICKS, 8);
        for (int[] t : new int[][] {{-3, -8, 13, 0}, {-3, 8, 11, 2}}) {
            double tx = cx + t[0] + 0.5, tz = cz + t[1] + 0.5;
            int top = t[2], tone = t[3];
            s.fill(Sdf.cylinder(tx, tz, 2.7, f, f + top), (x, y, z, seed, depth) -> {
                int h = y - f;
                return h == 0 ? Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState() : h == top || h % 6 == 5 ? Blocks.WHITE_CONCRETE.defaultBlockState() : h % 6 == 3 && (x == cx + t[0] || z == cz + t[1]) ? GLASS : Props.PAINT[tone].defaultBlockState();
            });
            cone(tx, tz, 3.8, f + top + 1, 7, Blocks.TERRACOTTA, Blocks.BRICKS, 6);
        }
        // A way in, facing the gate.
        s.clear(cx + 5, f, cz - 1, cx + 8, f + 3, cz + 1);
        for (int w = -2; w <= 2; w++) {
            if (Math.abs(w) == 2) s.box(cx + 7, f, cz + w, cx + 8, f + 3, cz + w, Blocks.STRIPPED_BIRCH_WOOD);
            s.box(cx + 7, f + 4, cz + w, cx + 8, f + 4, cz + w, w == 0 ? s.look.light : Blocks.WHITE_CONCRETE.defaultBlockState());
        }
        // The slide: from the battlements, half way round and out over the yard, on birch posts.
        double turns = 0.62;
        for (double k = 0; k <= 1; k += 0.004) {
            double a = Math.PI * 0.2 + k * turns * Math.PI * 2, r = 10.2;
            int h = (int) Math.round(f + 8 - k * 8);
            for (double w = -1.4; w <= 1.4; w += 0.4) {
                int x = (int) Math.floor(mx + Math.cos(a) * (r + w)), z = (int) Math.floor(mz + Math.sin(a) * (r + w));
                if (Math.abs(w) > 1.1 && s.v.isAir(x, h + 1, z)) s.set(x, h + 1, z, slab(Blocks.BAMBOO_SLAB, false));
                if (!s.v.isAir(x, h, z) && !s.v.at(x, h, z).is(Blocks.BAMBOO_SLAB)) continue;
                s.set(x, h, z, Blocks.LIME_CONCRETE);
            }
            if (Math.round(k * 250) % 42 == 20) for (int y = f; y < h; y++) {
                int x = (int) Math.floor(mx + Math.cos(a) * r), z = (int) Math.floor(mz + Math.sin(a) * r);
                if (s.v.isAir(x, y, z)) s.set(x, y, z, Blocks.STRIPPED_BIRCH_WOOD);
            }
        }
    }

    private void swings(int x, int f, int z) {
        for (int end : new int[] {-4, 4}) {
            for (int h = 0; h < 6; h++) for (int side : new int[] {-1, 1}) s.set(x + end, f + h, z + side * (h < 2 ? 2 : h < 4 ? 1 : 0), Blocks.STRIPPED_BIRCH_WOOD);
        }
        s.box(x - 4, f + 6, z, x + 4, f + 6, z, log(Blocks.STRIPPED_BIRCH_WOOD, Direction.Axis.X));
        for (int at : new int[] {-2, 2}) {
            for (int h = 2; h < 6; h++) s.set(x + at, f + h, z, Blocks.CHAIN);
            s.set(x + at, f + 1, z, slab(Blocks.BIRCH_SLAB, true));
        }
    }

    private void seesaw(int x, int f, int z) {
        s.set(x, f, z, Props.PAINT[2]);
        for (int i = -4; i <= 4; i++) s.set(x + i, f + (i > 1 ? 2 : i < -1 ? 0 : 1), z, i > 1 || i < -1 ? slab(Blocks.BAMBOO_SLAB, i < -1 || i < 3) : slab(Blocks.BAMBOO_SLAB, i >= 0));
        s.set(x - 4, f + 1, z, Blocks.SPRUCE_FENCE);
        s.set(x + 4, f + 3, z, Blocks.SPRUCE_FENCE);
    }

    // ---- Load Test: the harbour warehouse ------------------------------------------------------------

    /** Timber on brick feet under one big roof, a quay with a crane, and a boat being loaded. */
    private void warehouse() {
        s.look = Looks.WAREHOUSE;
        int f = Terraces.LAWN + 1, x0 = -93, x1 = -67, z0 = 52, z1 = 70, cz = 61;
        s.clear(x0 - 3, f, z0 - 3, x1 + 8, f + 26, z1 + 3);
        walls(x0, z0, x1, z1, f, 10, 6, true);
        s.clear(x0 + 1, f, z0 + 1, x1 - 1, f + 9, z1 - 1);
        gable(x0, z0, x1, z1, f + 10, 2, true, Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB, Mix.of(Blocks.BIRCH_PLANKS), Blocks.STRIPPED_SPRUCE_WOOD);
        for (int x = x0 + 4; x < x1 - 1; x += 6) {
            s.box(x, f + 9, z0 + 1, x, f + 9, z1 - 1, log(Blocks.STRIPPED_SPRUCE_WOOD, Direction.Axis.Z));
            for (int h = f + 10; h < f + 18; h++) if (s.v.isAir(x, h, cz)) s.set(x, h, cz, Blocks.STRIPPED_SPRUCE_WOOD);
            hang(x, f + 8, cz - 6);
            hang(x, f + 8, cz + 6);
        }
        // A ridge vent the whole length, for the outline.
        for (int x = x0 + 6; x <= x1 - 6; x++) {
            for (int side : new int[] {-1, 1}) s.box(x, f + 19, cz + side, x, f + 21, cz + side, x % 3 == 0 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS);
            for (int w = -2; w <= 2; w++) s.set(x, f + 22 - Math.abs(w) / 2, cz + w, w == 0 ? slab(Blocks.BRICK_SLAB, false) : slab(Blocks.BRICK_SLAB, Math.abs(w) == 1));
        }
        front(x1, f, cz);
        way("load_test", x1, f, cz, Direction.EAST, x1 - 12, cz);
        s.box(x1 + 1, f + 4, cz - 3, x1 + 1, f + 4, cz + 3, Blocks.SPRUCE_PLANKS);

        // Inside: racks along the walls.
        for (int x = x0 + 3; x < x1 - 3; x += 5) {
            Props.barrels(s, x, f, z0 + 2, Direction.EAST);
            if (x < x1 - 9) s.box(x, f, z1 - 2, x + 1, f + (x % 2 == 0 ? 1 : 0), z1 - 2, Blocks.HAY_BLOCK);
        }
        pave(x1 + 1, cz - 5, x1 + 6, cz + 5, f - 1, s.look.floor, 0.25);
        pave(x1 + 7, cz - 1, x1 + 14, cz + 6, f - 1, Garden.PATH, 0.4);
        quay(f);
        Props.barrels(s, x1 + 2, f, cz + 6, Direction.SOUTH);
        s.box(x1 + 2, f, cz - 7, x1 + 3, f, cz - 6, Blocks.HAY_BLOCK);
        s.set(x1 + 2, f + 1, cz - 7, Blocks.HAY_BLOCK);
        notice(x1 + 6, f, cz - 8, Direction.EAST, "load_test");
        Props.renovation(s, x1 - 4, f, z1 + 1, Direction.SOUTH, "killclaude.sign.order_load");
        for (int side : new int[] {-1, 1}) Props.lampPost(s, x1 + 5, f, cz + side * 4, 4);
    }

    /** The gable towards the road: a barn door that is too big, two round windows and a beam between them that smiles. */
    private void front(int x, int f, int cz) {
        for (int w = -5; w <= 5; w++) {
            for (int h = 0; h <= 8; h++) {
                int a = Math.abs(w);
                BlockState state = a == 5 || h == 8 ? Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState() : a > 2 || h > 3 ? (Math.floorMod(w + h, 8) == 0 || Math.floorMod(w - h, 8) == 0 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS).defaultBlockState() : null;
                if (state != null) s.set(x, f + h, cz + w, state);
                s.set(x + 1, f + h, cz + w, a == 5 ? h == 0 ? s.look.foot : s.look.post(1, h, 9) : Sculpt.AIR);
            }
        }
        for (int side : new int[] {-1, 1}) {
            for (int w = -2; w <= 2; w++) for (int h = -2; h <= 2; h++) {
                double d = Math.hypot(w, h);
                if (d < 2.4) s.set(x, f + 13 + h, cz + side * 4 + w, d < 1.5 ? w == 0 && h == 0 ? s.look.light : GLASS : Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
            }
        }
        for (int w = -4; w <= 4; w++) s.set(x + 1, f + (Math.abs(w) == 4 ? 11 : Math.abs(w) == 3 ? 10 : 9), cz + w, Blocks.DARK_OAK_PLANKS);
        // The hoist, with nothing under it but the porch lamp.
        s.box(x - 1, f + 17, cz, x + 5, f + 17, cz, log(Blocks.STRIPPED_SPRUCE_WOOD, Direction.Axis.X));
        s.set(x + 3, f + 16, cz, Blocks.STRIPPED_SPRUCE_WOOD);
        for (int h = f + 15; h > f + 11; h--) s.set(x + 5, h + 1, cz, Blocks.CHAIN);
        hang(x + 5, f + 11, cz);
    }

    private void quay(int f) {
        int water = Terraces.LAWN - 1;
        // Planks where there is water below, brick where there is land.
        for (int x = -76; x <= -50; x++) {
            for (int z = 73; z <= 83; z++) {
                boolean rim = z == 83 || x == -50 || x == -76;
                s.clear(x, f, z, x, f + 5, z);
                int ground = s.top(x, z, f + 1, f - 14);
                if (ground == Integer.MIN_VALUE) continue;
                s.set(x, f - 1, z, rim ? s.look.rim : ground < water ? Mix.of(Blocks.SPRUCE_PLANKS) : s.look.border);
                for (int y = f - 2; y > ground; y--) if (rim && Math.floorMod(x, 4) == 0 || y == f - 2 && rim) s.set(x, y, z, Blocks.STRIPPED_SPRUCE_WOOD);
            }
        }
        for (int x = -74; x <= -50; x += 6) {
            s.box(x, f, 83, x, f + 1, 83, Blocks.STRIPPED_SPRUCE_WOOD);
            s.set(x, f + 1, 83, Blocks.HAY_BLOCK);
        }
        // The crane: a brick foot, a leaning mast and a load on its way over.
        int cx = -68, cz = 79;
        s.box(cx - 1, f, cz - 1, cx + 1, f + 1, cz + 1, Blocks.MUD_BRICKS);
        s.box(cx, f + 2, cz, cx, f + 19, cz, Blocks.STRIPPED_SPRUCE_WOOD);
        for (int h : new int[] {5, 11}) for (Direction d : Direction.Plane.HORIZONTAL) s.set(cx + d.getStepX(), f + h, cz + d.getStepZ(), Blocks.HAY_BLOCK);
        Vec3 foot = new Vec3(cx + 0.5, f + 8.5, cz + 0.5), tip = new Vec3(-58.5, f + 21.5, 89.5);
        s.cable(foot, tip, 0, Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
        s.cable(new Vec3(cx + 0.5, f + 9.5, cz + 0.5), tip.add(0, 1, 0), 0, Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
        s.rope(new Vec3(cx + 0.5, f + 19.5, cz + 0.5), tip.add(0, 1.4, 0), 0.8, RopeLook.ROPE);
        Props.slungLoad(s, -59, f + 9, 89);
        s.box(-74, f, 78, -73, f, 79, Blocks.HAY_BLOCK);
        Props.barrels(s, -62, f, 75, Direction.EAST);
        Props.barrels(s, -56, f, 74, Direction.EAST);

        boat(-59, water, 90);
    }

    /** A cargo boat, twelve long, with her sail down to a sensible size. */
    private void boat(int cx, int water, int cz) {
        for (int x = cx - 9; x <= cx + 9; x++) for (int z = cz - 5; z <= cz + 5; z++) if (s.v.at(x, water + 1, z).is(Blocks.LILY_PAD)) s.set(x, water + 1, z, Sculpt.AIR);
        for (int x = cx - 7; x <= cx + 7; x++) {
            double along = (x - cx) / 7.5, wide = 3.1 * Math.sqrt(Math.max(0, 1 - Math.pow(Math.abs(along), 2.4)));
            int sheer = Math.abs(x - cx) > 5 ? 2 : 1;
            for (int z = cz - 3; z <= cz + 3; z++) {
                double a = Math.abs(z - cz);
                if (a > wide) continue;
                boolean side = a > wide - 1 || Math.abs(x - cx) == 7;
                s.set(x, water - 1, z, Blocks.DARK_OAK_PLANKS);
                s.set(x, water, z, side ? Blocks.SPRUCE_PLANKS : Blocks.BIRCH_PLANKS);
                for (int h = 1; h <= sheer; h++) s.set(x, water + h, z, side ? h == sheer ? Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState() : Sculpt.AIR);
            }
        }
        for (int h = 1; h <= 10; h++) s.set(cx + 3, water + h, cz, Blocks.STRIPPED_SPRUCE_WOOD);
        for (int z = cz - 3; z <= cz + 3; z++) {
            s.set(cx + 3, water + 10, z, log(Blocks.STRIPPED_SPRUCE_WOOD, Direction.Axis.Z));
            for (int h = 5; h < 10; h++) s.set(cx + (h < 8 && Math.abs(z - cz) < 3 ? 5 : 4), water + h, z, (z - cz) % 2 == 0 ? Blocks.WHITE_WOOL : Blocks.WHITE_TERRACOTTA);
        }
        s.set(cx + 3, water + 11, cz, s.look.light);
        s.box(cx - 3, water + 1, cz - 1, cx - 2, water + 1, cz, Blocks.HAY_BLOCK);
        s.set(cx - 4, water + 1, cz + 1, Blocks.BARREL);
    }

    // ---- Line of Sight: the observatory ----------------------------------------------------------------

    /** A copper dome with a telescope through it, half in the cliff, looking out over everything. */
    private void observatory() {
        s.look = Looks.OBSERVATORY;
        int f = Terraces.CLIFFTOP + 1, cx = -78, cz = -101, front = -88;
        double mx = cx + 0.5, mz = cz + 0.5;
        int spring = f + 10;
        s.clear(cx - 14, f, cz - 8, cx + 14, f + 12, front + 5);
        s.carve(Sdf.sphere(mx, spring, mz, 13.6).cut(Sdf.box(cx - 20, 0, cz - 20, cx + 20, f - 1, cz + 20)));
        // The drum: dark foot, pale wall, tall charts between brass-topped columns.
        s.fill(Sdf.cylinder(mx, mz, 12.4, f - 1, f - 1), s.look.floor);
        s.fill(Sdf.cylinder(mx, mz, 11.4, f, spring - 1), (x, y, z, seed, depth) -> {
            int h = y - f;
            double a = (Math.atan2(z - cz, x - cx) / (Math.PI * 2) + 1) * 16, t = Math.abs(a - Math.round(a));
            if (h < 2) return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            if (h == 9) return Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
            if (t > 0.3 && h >= 3 && h <= 7) return h == 7 && t < 0.42 ? Blocks.CALCITE.defaultBlockState() : GLASS;
            return Blocks.CALCITE.defaultBlockState();
        });
        s.carve(Sdf.cylinder(mx, mz, 10, f, spring - 1));
        for (int i = 0; i < 16; i++) {
            double a = i / 16.0 * Math.PI * 2;
            int px = (int) Math.floor(mx + Math.cos(a) * 12), pz = (int) Math.floor(mz + Math.sin(a) * 12);
            for (int h = 0; h < 10; h++) s.set(px, f + h, pz, h == 0 ? s.look.foot : h >= 8 ? s.look.head : s.look.shaft);
        }
        s.fill(Sdf.cylinder(mx, mz, 13, spring, spring).cut(Sdf.cylinder(mx, mz, 10, spring, spring)), Mix.of(Blocks.POLISHED_DEEPSLATE));
        // The dome, copper outside and night inside, with a slit to the east for the telescope: side on to the lake, so its
        // outline is what you see from down there.
        double look = Math.toRadians(8);
        s.fill(Sdf.of(new double[] {cx - 13, spring, cz - 13, cx + 14, spring + 13, cz + 14}, (x, y, z) -> {
            double d = Math.sqrt((x - mx) * (x - mx) + (y - spring) * (y - spring) + (z - mz) * (z - mz));
            return Math.max(spring - y, Math.max(d - 12, 10 - d));
        }), (x, y, z, seed, depth) -> {
            double dx = x + 0.5 - mx, dz = z + 0.5 - mz, dy = y + 0.5 - spring, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double along = dx * Math.cos(look) + dz * Math.sin(look), across = Math.abs(-dx * Math.sin(look) + dz * Math.cos(look));
            if (along > 0 && across < 2.6 && dy > 2.5) return Sculpt.AIR;
            if (d < 11) return s.look.ceiling(x, y, z, 0, 0, seed, 0);
            if (along > 0 && across < 3.7 && dy > 1.5) return Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
            double a = (Math.atan2(dz, dx) / (Math.PI * 2) + 1) * 12, off = Math.abs(a - Math.round(a)) * Math.PI * 2 * Math.hypot(dx, dz) / 12;
            return off < 0.62 && Math.hypot(dx, dz) > 2 ? Blocks.WAXED_CUT_COPPER.defaultBlockState() : dy < 1 ? Blocks.CHISELED_SANDSTONE.defaultBlockState() : Blocks.WAXED_COPPER_BLOCK.defaultBlockState();
        });
        // The telescope: three tubes, each thinner than the last, on an arm from the dome's back wall.
        Vec3 way = new Vec3(Math.cos(look) * 0.84, 0.54, Math.sin(look) * 0.84).normalize(), from = new Vec3(mx, spring + 2, mz);
        tube(from.add(way.scale(-1)), from.add(way.scale(11)), 1.5, Blocks.WAXED_COPPER_BLOCK);
        tube(from.add(way.scale(11)), from.add(way.scale(19)), 2, Blocks.STRIPPED_DARK_OAK_WOOD);
        tube(from.add(way.scale(19)), from.add(way.scale(24)), 2.6, Blocks.WAXED_COPPER_BLOCK);
        s.fill(Sdf.sphere(from.x + way.x * 24.6, from.y + way.y * 24.6, from.z + way.z * 24.6, 1.7), Mix.of(s.look.light));

        facade(cx, f, front);
        way("line_of_sight", cx, f, front, Direction.SOUTH, cx, cz);
        s.box(cx - 3, f, cz + 6, cx + 3, f + 5, front - 1, (x, y, z, seed, depth) -> Math.abs(x - cx) == 3 ? (y < f + 2 ? Blocks.POLISHED_DEEPSLATE : Blocks.CALCITE).defaultBlockState()
                : y == f + 5 ? s.look.ceiling(x, y, z, 0, 0, seed, 0) : Sculpt.AIR);
        for (int z : new int[] {cz + 9, front - 2}) hang(cx, f + 4, z);

        // The terrace: an armillary sphere on a plinth, and a small telescope for whoever is waiting.
        pave(cx - 6, front + 1, cx + 6, front + 7, f - 1, s.look.floor, 0.15);
        pave(cx - 2, front + 8, cx + 4, front + 11, f - 1, Garden.PATH, 0.3);
        s.fill(Sdf.cylinder(cx - 10.5, front + 4.5, 2.4, f, f), Mix.of(Blocks.POLISHED_DEEPSLATE));
        s.set(cx - 11, f + 1, front + 4, Blocks.QUARTZ_PILLAR);
        Props.armillary(s, cx - 10.5, f + 5.5, front + 4.5, 3.2);
        Props.telescope(s, cx + 10, f, front + 5, Direction.EAST);
        Props.bench(s, cx + 6, f, front + 2, Direction.SOUTH, 3);
        notice(cx + 6, f, front + 9, Direction.SOUTH, "line_of_sight");
        for (int side : new int[] {-1, 1}) Props.lampPost(s, cx + side * 5, f, front + 5, 4);
        Props.renovation(s, cx + 5, f, front + 1, Direction.SOUTH, "killclaude.sign.order_sight");
    }

    private void tube(Vec3 a, Vec3 b, double r, Block skin) {
        s.fill(Sdf.capsule(a, b, r), Mix.of(skin));
    }

    /** The flat front of the observatory: a stone screen with a night sky over the door, and the smile among its stars. */
    private void facade(int cx, int f, int z) {
        for (int w = -9; w <= 9; w++) {
            int a = Math.abs(w), top = a <= 4 ? 11 : 8;
            for (int h = 0; h <= top; h++) {
                BlockState state = h < 2 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : h == top ? Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState() : Blocks.CALCITE.defaultBlockState();
                if (a <= 3 && h >= 6 && h < top) state = Blocks.CYAN_TERRACOTTA.defaultBlockState();
                s.set(cx + w, f + h, z, state);
                if (h > 1) s.set(cx + w, f + h, z - 1, Blocks.CALCITE);
            }
            s.set(cx + w, f + top + 1, z, slab(Blocks.SMOOTH_SANDSTONE_SLAB, false));
            if (a == 4 || a == 9) for (int h = 0; h <= top; h++) s.set(cx + w, f + h, z + 1, h == 0 ? s.look.foot : h >= top - 1 ? s.look.head : s.look.shaft);
        }
        for (int side : new int[] {-1, 1}) s.set(cx + side, f + 9, z, s.look.light);
        for (int w = -2; w <= 2; w++) s.set(cx + w, f + (Math.abs(w) == 2 ? 8 : 7), z, Math.abs(w) == 2 ? s.look.light : Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
        s.set(cx - 3, f + 10, z, s.look.light);
        s.set(cx + 3, f + 7, z, Blocks.LIGHT_GRAY_CONCRETE);
    }

    // ---- The Drop Tower: the fairground ----------------------------------------------------------------

    /** The tower is the branch. In front of it: an arch with bulbs, two booths, a carousel and flags over the lot. */
    private void fairground() {
        int x = 107, z = -35, floor = Terraces.SHOULDER, f = floor + 1;
        DropTower.build(site, s, x, z, floor);
        s.look = Looks.FAIRGROUND;
        int ax = 82;
        s.clear(ax - 1, f, z - 12, 91, f + 9, z + 12);
        for (int side : new int[] {-1, 1}) {
            int pz = z + side * 6;
            s.fill(Sdf.cylinder(ax + 0.5, pz + 0.5, 1.3, f, f + 9), (bx, y, bz, seed, depth) -> y == f ? Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState() : (y - f) % 4 == 3 ? s.look.light : Math.floorMod(y - f, 4) < 2 ? Blocks.YELLOW_CONCRETE.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState());
            cone(ax + 0.5, pz + 0.5, 2.6, f + 10, 4, Blocks.YELLOW_CONCRETE, Blocks.WHITE_CONCRETE, 8);
        }
        // The arch: a bow of boards with a bulb every other block, and the smile in the middle.
        for (int w = -5; w <= 5; w++) {
            int low = 6 + (int) Math.round(Math.sqrt(36 - w * w) * 0.55);
            for (int h = low; h <= low + 3; h++) s.set(ax, f + h, z + w, h == low || h == low + 3 ? Math.floorMod(w, 2) == 0 ? s.look.light : Blocks.YELLOW_CONCRETE.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState());
        }
        for (int side : new int[] {-1, 1}) s.set(ax, f + 12, z + side * 2, Blocks.BROWN_TERRACOTTA);
        for (int w = -2; w <= 2; w++) s.set(ax, f + (Math.abs(w) == 2 ? 11 : 10), z + w, Blocks.BROWN_TERRACOTTA);
        for (int side : new int[] {-1, 1}) Props.bunting(s, new Vec3(ax + 0.5, f + 9.5, z + side * 6 + 0.5), new Vec3(x - 10.5, f + 13.5, z + side * 9 + 0.5), 1.2);
        pave(ax - 2, z - 3, 92, z + 3, floor, s.look.floor, 0);
        pave(ax - 5, z - 1, ax - 3, z + 7, floor, Garden.PATH, 0.3);
        booth(84, f, z - 12);
        booth(84, f, z + 8);
        carousel(91, f, -12);
        Props.renovation(s, 83, f, z + 12, Direction.WEST, "killclaude.sign.order_drop");
        // Its scaffold stands free here, with nothing to lean on, and comes down during a run.
        s.box(83, f, z + 15, 83, f + 3, z + 15, Blocks.AIR);
        notice(ax + 1, f, z - 15 + 24 + 6, Direction.WEST, "drop_tower");
    }

    /** The other building for this spot. It has no yard: a paved way, two lamps and trees. */
    private void clockTower() {
        int x = 107, z = -35, floor = Terraces.SHOULDER, f = floor + 1;
        ClockTower.build(site, s, x, z, floor);
        pave(77, z - 2, x - 26, z + 2, floor, Garden.PATH, 0.3);
        for (int side : new int[] {-1, 1}) {
            Props.lampPost(s, x - 24, f, z + side * 5, 4);
            Props.flowerBed(s, x - 22, f, z + side * 5 - 1, x - 18, z + side * 5 + 1, Blocks.RED_TULIP, Blocks.WHITE_TULIP);
        }
        notice(x - 27, f, z + 6, Direction.WEST, ClockTower.ID);
    }

    /** A ticket booth five across, its counter towards the road. (x, z) is its north-west corner. */
    private void booth(int x, int f, int z) {
        for (int dx = 0; dx < 5; dx++) {
            for (int dz = 0; dz < 5; dz++) {
                boolean corner = dx % 4 == 0 && dz % 4 == 0, wall = dx % 4 == 0 || dz % 4 == 0;
                s.set(x + dx, f - 1, z + dz, Blocks.BIRCH_PLANKS);
                for (int h = 0; h < 5; h++) {
                    BlockState state = corner ? Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState() : !wall ? Sculpt.AIR : h == 4 ? Blocks.WHITE_CONCRETE.defaultBlockState()
                            : h == 0 ? (dx + dz) % 2 == 0 ? Blocks.YELLOW_CONCRETE.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState()
                            : dx == 0 ? h == 1 ? slab(Blocks.SPRUCE_SLAB, false) : Sculpt.AIR : Blocks.BIRCH_PLANKS.defaultBlockState();
                    s.set(x + dx, f + h, z + dz, state);
                }
            }
        }
        hang(x + 2, f + 4, z + 2);
        cone(x + 2.5, z + 2.5, 3.9, f + 5, 5, Blocks.YELLOW_CONCRETE, Blocks.WHITE_CONCRETE, 8);
    }

    /** It turns, slowly, and you can ride it: everything above the ground is one platform. */
    private void carousel(int x, int f, int z) {
        double cx = x + 0.5, cz = z + 0.5;
        s.clear(x - 6, f, z - 6, x + 6, f + 14, z + 6);
        s.fill(Sdf.cylinder(cx, cz, 5.6, f - 1, f - 1), (bx, y, bz, seed, depth) -> (Math.hypot(bx - x, bz - z) > 4.6 ? Blocks.WHITE_CONCRETE : Blocks.BIRCH_PLANKS).defaultBlockState());
        s.fill(Sdf.cylinder(cx, cz, 5.2, f, f), (bx, y, bz, seed, depth) -> slab(Math.hypot(bx - x, bz - z) > 4.2 ? Blocks.SMOOTH_SANDSTONE_SLAB : Blocks.BIRCH_SLAB, false));
        s.fill(Sdf.cylinder(cx, cz, 1.5, f, f + 5), (bx, y, bz, seed, depth) -> y == f + 3 ? s.look.light : (y - f) % 2 == 0 ? Blocks.YELLOW_CONCRETE.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState());
        for (int i = 0; i < 8; i++) {
            double a = i / 8.0 * Math.PI * 2;
            int px = (int) Math.floor(cx + Math.cos(a) * 4), pz = (int) Math.floor(cz + Math.sin(a) * 4);
            for (int h = 1; h < 6; h++) s.set(px, f + h, pz, Blocks.BIRCH_FENCE);
            // A horse, if you are kind about it.
            if (i % 2 == 0) s.set(px, f + 1 + i / 2 % 2, pz, i % 4 == 0 ? Blocks.CHERRY_PLANKS : Blocks.WHITE_CONCRETE);
        }
        s.fill(Sdf.cylinder(cx, cz, 5.8, f + 6, f + 6), (bx, y, bz, seed, depth) -> Math.hypot(bx - x, bz - z) > 4.8 ? (bx + bz) % 2 == 0 ? s.look.light : Blocks.WHITE_CONCRETE.defaultBlockState() : Blocks.BIRCH_PLANKS.defaultBlockState());
        cone(cx, cz, 5.8, f + 7, 5, Blocks.YELLOW_CONCRETE, Blocks.WHITE_CONCRETE, 8);
        site.body(new Site.Body("carousel", new BlockPos(x - 6, f, z - 6), new BlockPos(x + 6, f + 15, z + 6), 100, KinematicMover.turntable(Vec3.ZERO, 0.22), null, null));
    }

    // ---- The Greenhouse ------------------------------------------------------------------------------

    /** The dome is the branch. In front of its stairs: a pergola in flower, a potting shed, and a watering can. */
    /** The other building for this spot. */
    private void playhouse() {
        Playhouse.build(site, s);
        notice(40, Terraces.LAWN + 1, 74, Direction.WEST, Playhouse.ID);
    }

    private void greenhouse() {
        int x = 86, z = 68, floor = Terraces.LAWN, f = floor + 1;
        Greenhouse.build(site, s, x, z, floor);
        s.look = Looks.GLASSHOUSE;
        int ax = 42;
        for (int d = 0; d <= 4; d += 2) {
            for (int side : new int[] {-1, 1}) {
                s.set(ax + d, f, z + side * 4, s.look.foot);
                for (int h = 1; h < 6; h++) s.set(ax + d, f + h, z + side * 4, Blocks.STRIPPED_BIRCH_WOOD);
            }
            for (int w = -5; w <= 5; w++) s.set(ax + d, f + 6 + (Math.abs(w) < 3 ? 1 : 0), z + w, log(Blocks.STRIPPED_BIRCH_WOOD, Direction.Axis.Z));
        }
        for (int d = -1; d <= 5; d++) {
            for (int w = -5; w <= 5; w++) {
                int y = f + 7 + (Math.abs(w) < 3 ? 1 : 0);
                double r = s.roll(ax + d, y, z + w, 960);
                if (r < 0.72) s.set(ax + d, y, z + w, r < 0.3 ? Onb.FLOWERS : Onb.LEAVES);
                if (Math.abs(w) >= 4 && r > 0.45 && s.v.isAir(ax + d, y - 1, z + w)) s.set(ax + d, y - 1, z + w, r > 0.7 ? Onb.FLOWERS : Onb.LEAVES);
            }
        }
        hang(ax + 2, f + 6, z);
        pave(ax - 2, z - 3, ax + 2, z + 3, floor, s.look.floor, 0.2);
        shed(49, f, z + 9);
        wateringCan(51, f, z - 13);
        notice(ax, f, z + 8, Direction.WEST, "greenhouse");
    }

    private void shed(int x0, int f, int z0) {
        int x1 = x0 + 8, z1 = z0 + 6;
        s.clear(x0 - 2, f, z0 - 2, x1 + 2, f + 9, z1 + 2);
        s.box(x0 - 1, f - 3, z0 - 1, x1 + 1, f - 1, z1 + 1, s.look.floor);
        walls(x0, z0, x1, z1, f, 5, 6, false);
        gable(x0, z0, x1, z1, f + 5, 1, true, Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB, s.look.body, Blocks.STRIPPED_BIRCH_WOOD);
        s.clear(x0 - 1, f, z0 + 2, x0, f + 2, z0 + 4);
        // The smile, on the gable towards the road.
        for (int side : new int[] {-1, 1}) s.set(x0, f + 6, z0 + 3 + side, s.look.light);
        for (int w = -1; w <= 1; w++) s.set(x0, f + 5, z0 + 3 + w, Blocks.BROWN_TERRACOTTA);
        s.set(x0 + 1, f + 3, z0 + 3, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        s.box(x0 + 3, f, z1 - 1, x1 - 1, f, z1 - 1, Blocks.COMPOSTER);
        s.set(x0 + 4, f + 1, z1 - 1, Blocks.POTTED_FERN);
        s.set(x0 + 6, f + 1, z1 - 1, Blocks.POTTED_PINK_TULIP);
        s.set(x1 - 1, f, z0 + 1, Blocks.BARREL);
        Props.renovation(s, x0 + 5, f, z0 - 1, Direction.NORTH, "killclaude.sign.order_green");
    }

    /** As tall as a house. It leans over a bed of tulips and has been about to pour for some time. */
    private void wateringCan(int x, int f, int z) {
        double cx = x + 0.5, cz = z + 0.5;
        int low = f;
        for (int dx = -9; dx <= 5; dx++) for (int dz = -4; dz <= 4; dz++) {
            int top = s.top(x + dx, z + dz, f + 6, f - 8);
            if (top != Integer.MIN_VALUE) low = Math.min(low, top + 1);
        }
        s.clear(x - 9, f, z - 4, x + 5, f + 12, z + 4);
        s.fill(Sdf.cylinder(cx, cz, 4.2, low - 1, f - 1), Mix.of(Blocks.MUD_BRICKS));
        s.fill(Sdf.lathe(cx, cz, 4, f, f + 6, y -> y > f + 6 ? 2.4 : 3.6), (bx, y, bz, seed, depth) -> (y == f || y == f + 5 ? Blocks.WAXED_CUT_COPPER : Blocks.WAXED_COPPER_BLOCK).defaultBlockState());
        s.carve(Sdf.cylinder(cx, cz, 2.4, f + 5, f + 6));
        s.fill(Sdf.cylinder(cx, cz, 2.4, f + 4, f + 4), Mix.of(Blocks.WATER));
        s.fill(Sdf.capsule(new Vec3(cx - 3, f + 2, cz), new Vec3(cx - 8, f + 7.5, cz), 0.85), Mix.of(Blocks.WAXED_COPPER_BLOCK));
        s.fill(Sdf.sphere(cx - 8.4, f + 8, cz, 1.7), Mix.of(Blocks.WAXED_CUT_COPPER));
        s.fill(Sdf.of(new double[] {cx - 5, f + 3, cz - 1, cx + 7, f + 12, cz + 1}, (px, y, pz) -> Math.max(Math.abs(Math.hypot(px - cx - 2.4, y - f - 6) - 3.6) - 0.5, Math.max(Math.abs(pz - cz) - 0.6, f + 3.5 - y))), Mix.of(Blocks.STRIPPED_DARK_OAK_WOOD));
        for (int dz : new int[] {-1, 1}) s.set(x - 4 + 1, f + 3, z + dz * 2, s.look.light);
        // The road goes by under the spout.
        Props.flowerBed(s, x - 12, f, z - 3, x - 8, z + 3, Blocks.PINK_TULIP, Blocks.WHITE_TULIP);
    }
}
