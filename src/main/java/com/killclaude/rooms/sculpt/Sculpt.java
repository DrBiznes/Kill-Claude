package com.killclaude.rooms.sculpt;

import com.killclaude.physics.rope.RopeAnchor;
import com.killclaude.physics.rope.RopeBlockEntity;
import com.killclaude.physics.rope.RopeCurve;
import com.killclaude.physics.rope.RopeLook;
import com.killclaude.physics.rope.RopeModule;
import com.killclaude.rooms.building.JoinsNeighbours;
import com.killclaude.rooms.kit.Mix;
import java.util.Arrays;
import java.util.function.IntBinaryOperator;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

/** Builds on a {@link Volume}: the verbs an author writes a level with (ROOM_KIT §3a). */
public class Sculpt {
    public static final BlockState AIR = Blocks.AIR.defaultBlockState();

    public final Volume v;
    public final long seed;
    /** How deep into its wing the current work is, 0 to 1 (ROOM_KIT §2c). Palettes respond to it. */
    public float depth;
    /** What the shared pieces are made of here (ROOM_KIT §2e). */
    public com.killclaude.rooms.style.Look look = com.killclaude.rooms.style.Look.LAB;

    public Sculpt(Volume volume, long seed) {
        this.v = volume;
        this.seed = seed;
    }

    /** A number in [0, 1) that depends only on the place and the salt. */
    public double roll(int x, int y, int z, int salt) {
        return Mix.unit(Mix.hash(seed + salt * 0x5851F42D4C957F2DL, x, y, z));
    }

    // ---- Blocks -----------------------------------------------------------------------------

    public void set(int x, int y, int z, BlockState state) {
        v.set(x, y, z, state);
    }

    public void set(int x, int y, int z, Block block) {
        v.set(x, y, z, block.defaultBlockState());
    }

    public void set(int x, int y, int z, Mix mix) {
        v.set(x, y, z, mix.at(x, y, z, seed, depth));
    }

    public void box(int x0, int y0, int z0, int x1, int y1, int z1, Mix mix) {
        for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) set(x, y, z, mix);
            }
        }
    }

    public void box(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        box(x0, y0, z0, x1, y1, z1, Mix.of(block));
    }

    public void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        box(x0, y0, z0, x1, y1, z1, Mix.of(state));
    }

    public void clear(int x0, int y0, int z0, int x1, int y1, int z1) {
        box(x0, y0, z0, x1, y1, z1, AIR);
    }

    // ---- Shapes -----------------------------------------------------------------------------

    private interface Cell {
        void at(int x, int y, int z, double d);
    }

    private static void each(Sdf shape, Cell cell) {
        double[] b = shape.bounds();
        for (int y = (int) Math.floor(b[1]); y <= (int) Math.ceil(b[4]); y++) {
            for (int z = (int) Math.floor(b[2]); z <= (int) Math.ceil(b[5]); z++) {
                for (int x = (int) Math.floor(b[0]); x <= (int) Math.ceil(b[3]); x++) {
                    double d = shape.at(x + 0.5, y + 0.5, z + 0.5);
                    if (d <= 0) cell.at(x, y, z, d);
                }
            }
        }
    }

    public void fill(Sdf shape, Mix mix) {
        each(shape, (x, y, z, d) -> set(x, y, z, mix));
    }

    /** Only where nothing solid stands yet. */
    public void fillAir(Sdf shape, Mix mix) {
        each(shape, (x, y, z, d) -> {
            if (v.isAir(x, y, z)) set(x, y, z, mix);
        });
    }

    public void carve(Sdf shape) {
        each(shape, (x, y, z, d) -> v.set(x, y, z, AIR));
    }

    /** Changes the material of what is already solid. */
    public void paint(Sdf shape, Mix mix) {
        each(shape, (x, y, z, d) -> {
            if (v.isFull(x, y, z)) set(x, y, z, mix);
        });
    }

    /** Hollow: walls of a thickness around emptied space. */
    public void room(Sdf inside, double wall, Mix mix) {
        Sdf outside = inside.grow(wall);
        each(outside, (x, y, z, d) -> {
            if (inside.at(x + 0.5, y + 0.5, z + 0.5) > 0) set(x, y, z, mix);
            else v.set(x, y, z, AIR);
        });
    }

    /** Repaints solid blocks in a box that have air above: floors, ledges, the tops of rocks. */
    public void paintTops(int x0, int y0, int z0, int x1, int y1, int z1, double chance, int salt, Mix mix) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = y0; y <= y1; y++) {
                    if (v.isFull(x, y, z) && v.isAir(x, y + 1, z) && Noise.at(seed + salt, x / 5.0, y / 5.0, z / 5.0) < chance) set(x, y, z, mix);
                }
            }
        }
    }

    // ---- Terrain ----------------------------------------------------------------------------

    /**
     * Ground from a height map: {@code surface} on flat parts, {@code rock} on steep ones, solid down
     * to {@code thickness} under the lowest neighbour. Height {@code Integer.MIN_VALUE} leaves a hole.
     */
    public void terrain(int x0, int z0, int x1, int z1, IntBinaryOperator height, int thickness, Mix surface, Mix soil, Mix rock) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int h = height.applyAsInt(x, z);
                if (h == Integer.MIN_VALUE) continue;
                int low = h, high = h;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        int n = height.applyAsInt(x + dx, z + dz);
                        if (n == Integer.MIN_VALUE) continue;
                        low = Math.min(low, n);
                        high = Math.max(high, n);
                    }
                }
                boolean steep = h - low >= 3 || high - h >= 4;
                for (int y = Math.min(low, h) - thickness; y <= h; y++) {
                    set(x, y, z, steep ? rock : y == h ? surface : y >= h - 2 ? soil : rock);
                }
            }
        }
    }

    /** Highest solid block in a column at or below {@code from}, or Integer.MIN_VALUE. */
    public int top(int x, int z, int from, int to) {
        for (int y = from; y >= to; y--) if (!v.isOpen(x, y, z)) return y;
        return Integer.MIN_VALUE;
    }

    // ---- Architecture -----------------------------------------------------------------------

    public static BlockState stairs(Block block, Direction up, boolean upsideDown) {
        return block.defaultBlockState().setValue(StairBlock.FACING, up).setValue(StairBlock.HALF, upsideDown ? Half.TOP : Half.BOTTOM);
    }

    public static BlockState slab(Block block, boolean top) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    public static BlockState facing(Block block, Direction dir) {
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return state.setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
        return state.setValue(BlockStateProperties.FACING, dir);
    }

    /**
     * A straight flight. The first step is at (x, y, z), {@code steps} steps climb towards {@code up},
     * and the flight is {@code width} wide to the right of the climb. Solid underneath, clear above.
     */
    public void flight(int x, int y, int z, Direction up, int width, int steps, Block stair, Mix under) {
        Direction right = up.getClockWise();
        for (int i = 0; i < steps; i++) {
            for (int w = 0; w < width; w++) {
                int px = x + up.getStepX() * i + right.getStepX() * w, pz = z + up.getStepZ() * i + right.getStepZ() * w;
                set(px, y + i, pz, stairs(stair, up, false));
                for (int d = 1; d <= Math.min(i + 1, 3); d++) set(px, y + i - d, pz, under);
                for (int a = 1; a <= 4; a++) v.set(px, y + i + a, pz, AIR);
            }
        }
    }

    /** A stair turning around a centre, {@code r0} to {@code r1} from it. One block up every {@code run} blocks of the middle line. Returns the angle it ends at. */
    public double spiral(double cx, double cz, double r0, double r1, int y0, int y1, double fromAngle, boolean clockwise, double run, Mix tread, Mix edge) {
        double mid = (r0 + r1) / 2, perBlock = run / mid * (clockwise ? 1 : -1), end = fromAngle + perBlock * (y1 - y0);
        double lo = Math.min(fromAngle, end), hi = Math.max(fromAngle, end);
        int r = (int) Math.ceil(r1);
        for (int x = (int) cx - r - 1; x <= cx + r + 1; x++) {
            for (int z = (int) cz - r - 1; z <= cz + r + 1; z++) {
                double dx = x + 0.5 - cx, dz = z + 0.5 - cz, d = Math.hypot(dx, dz);
                if (d < r0 || d > r1) continue;
                double a = Math.atan2(dz, dx);
                while (a > lo) a -= Math.PI * 2;
                for (a += Math.PI * 2; a <= hi + 1e-9; a += Math.PI * 2) {
                    double h = y0 + (a - fromAngle) / perBlock;
                    int y = (int) Math.floor(h);
                    if (y < y0 || y > y1) continue;
                    boolean rim = d > r1 - 1.01 || (r0 > 1 && d < r0 + 1.01);
                    set(x, y, z, rim ? edge : tread);
                    set(x, y - 1, z, edge);
                    // The half step is what makes it a ramp and not a row of hops.
                    if (!rim && h - y >= 0.5 && y < y1) set(x, y + 1, z, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
                    else v.set(x, y + 1, z, AIR);
                    for (int up = 2; up <= 4; up++) v.set(x, y + up, z, AIR);
                }
            }
        }
        return end;
    }

    private record Hung(Vec3 a, Vec3 b, double sag, RopeLook look) {}

    private final java.util.List<Hung> ropes = new java.util.ArrayList<>();

    /**
     * A rope or chain between any two points (ROOM_KIT §4k): the only way to build one that isn't straight up or straight along.
     * It has no collision, and sways when somebody brushes it. Put the ends on the face of the block that holds them, not inside it.
     *
     * @param sag how far the middle hangs below the straight line, in blocks
     */
    public void rope(Vec3 a, Vec3 b, double sag, RopeLook look) {
        ropes.add(new Hung(a, b, sag, look));
    }

    /** Last of all, when it is known which cells are free: the rope needs one of those it goes through. */
    private void hangRopes() {
        for (Hung hung : ropes) {
            Hung rope = new Hung(held(hung, true), held(hung, false), hung.sag, hung.look);
            BlockPos cell = null;
            for (int i = 0; i <= 200 && cell == null; i++) {
                BlockPos at = BlockPos.containing(RopeCurve.at(rope.a, rope.b, rope.sag, i / 200.0));
                if (v.isAir(at.getX(), at.getY(), at.getZ()) || v.at(at.getX(), at.getY(), at.getZ()).equals(Blocks.WATER.defaultBlockState())) cell = at;
            }
            if (cell == null) throw new IllegalStateException("A rope has no free cell on its way from " + rope.a + " to " + rope.b);
            boolean wet = !v.isAir(cell.getX(), cell.getY(), cell.getZ());
            set(cell.getX(), cell.getY(), cell.getZ(), RopeModule.BLOCK.get().defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, wet));
            v.blockEntity(cell.getX(), cell.getY(), cell.getZ(), RopeBlockEntity.data(cell, rope.a, rope.b, rope.sag, rope.look));
        }
        ropes.clear();
    }

    /** Whether a rope's bracket can sit on this block ({@link RopeAnchor}). */
    public static boolean holds(Volume v, BlockPos p) {
        BlockState state = v.at(p.getX(), p.getY(), p.getZ());
        return !state.isAir() && !state.liquid() && !state.is(RopeModule.BLOCK.get()) && !state.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, p).isEmpty();
    }

    /** A rope that hangs straight down may end in the air: its lower end is loose, and nothing is missing there. */
    public static boolean dangles(Vec3 end, Vec3 other) {
        return end.y < other.y - 1 && Math.hypot(end.x - other.x, end.z - other.z) < 0.5;
    }

    /**
     * An end as the level wrote it, or moved onto the nearest block when it was written into the air: the game draws a bracket on
     * the block an end holds on to, and an end beside nothing would get none. Levels aim at masts and beams that were shaped by
     * formulas, and miss by a block.
     */
    private Vec3 held(Hung rope, boolean first) {
        Vec3 end = first ? rope.a : rope.b, other = first ? rope.b : rope.a;
        Vec3 away = RopeCurve.at(rope.a, rope.b, rope.sag, first ? 0.02 : 0.98).subtract(end).normalize();
        if (dangles(end, other) || RopeAnchor.find(p -> holds(v, p), end, away) != null) return end;
        // Through a ceiling or a wall on its way: it ends where it goes in, on the side you see it from.
        boolean open = false;
        for (int i = 100; i <= 200; i++) {
            Vec3 at = RopeCurve.at(rope.a, rope.b, rope.sag, first ? 1 - i / 200.0 : i / 200.0);
            boolean solid = holds(v, BlockPos.containing(at));
            if (open && solid) return at;
            open |= !solid;
        }
        BlockPos cell = BlockPos.containing(end);
        Vec3 best = end;
        double least = 5 * 5;
        for (BlockPos at : BlockPos.betweenClosed(cell.offset(-5, -5, -5), cell.offset(5, 5, 5))) {
            if (!holds(v, at)) continue;
            Vec3 on = new Vec3(Math.clamp(end.x, at.getX(), at.getX() + 1.0), Math.clamp(end.y, at.getY(), at.getY() + 1.0), Math.clamp(end.z, at.getZ(), at.getZ() + 1.0));
            // Only a side the rope can come away from.
            Vec3 out = end.subtract(Vec3.atCenterOf(at));
            if (holds(v, at.relative(net.minecraft.core.Direction.getNearest(out.x, out.y, out.z))) || on.distanceToSqr(end) >= least) continue;
            least = on.distanceToSqr(end);
            best = on;
        }
        return best;
    }

    /** A line of blocks between two points, hanging {@code sag} blocks in the middle. Not for chains and ropes: {@link #rope}. */
    public void cable(Vec3 a, Vec3 b, double sag, BlockState state) {
        int steps = (int) (a.distanceTo(b) * 2);
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            int x = (int) Math.floor(a.x + (b.x - a.x) * t), y = (int) Math.floor(a.y + (b.y - a.y) * t - sag * 4 * t * (1 - t)),
                    z = (int) Math.floor(a.z + (b.z - a.z) * t);
            if (v.isAir(x, y, z)) set(x, y, z, state);
        }
    }

    /** A fence along the edge of whatever is solid on layer {@code y - 1} inside a circle's rim, skipping where {@code gap} says so. */
    public void ringRail(double cx, double cz, double r, int y, BlockState rail, java.util.function.DoublePredicate gapAtAngle) {
        int n = (int) Math.ceil(r) + 1;
        for (int x = (int) cx - n; x <= cx + n; x++) {
            for (int z = (int) cz - n; z <= cz + n; z++) {
                double dx = x + 0.5 - cx, dz = z + 0.5 - cz, d = Math.hypot(dx, dz);
                if (d > r || d <= r - 1.0 || gapAtAngle.test(Math.atan2(dz, dx)) || v.isAir(x, y - 1, z)) continue;
                set(x, y, z, rail);
            }
        }
    }

    // ---- Text and signs ---------------------------------------------------------------------

    /** Text in the air at eye level, over the spot you would stand on: the game explains something. {@code lines} translated lines from {@code key.1} on. */
    public void text(int x, int feet, int z, String key, int lines, String... keybinds) {
        hang(x, feet, z, com.killclaude.rooms.text.FloatingTextEntity.text(key, lines, keybinds));
    }

    /** The same from one key, with its line breaks in it. */
    public void text(int x, int feet, int z, String key) {
        text(x, feet, z, key, 0);
    }

    /** Somebody asked Claude for this, and he built it: two chat bubbles, {@code key.ask} and {@code key.reply}. */
    public void chat(int x, int feet, int z, String key) {
        hang(x, feet, z, com.killclaude.rooms.text.FloatingTextEntity.chat(key, false));
    }

    /** The same at a renovation (STORY §3). Claude never wrote that answer, and the star beside it is gray. */
    public void workOrder(int x, int feet, int z, String key) {
        hang(x, feet, z, com.killclaude.rooms.text.FloatingTextEntity.chat(key, true));
    }

    private void hang(int x, int feet, int z, CompoundTag text) {
        set(x, feet + 1, z, com.killclaude.rooms.text.TextModule.BLOCK.get().defaultBlockState());
        v.blockEntity(x, feet + 1, z, text);
    }

    /** A real sign, where a real place would have one (ROOM_KIT §4c). On a post, the same on both sides; {@code lines} translated lines from {@code key.1} on. */
    public void sign(int x, int y, int z, Direction faces, String key, int lines, String... keybinds) {
        set(x, y, z, Blocks.BIRCH_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION,
                net.minecraft.world.level.block.state.properties.RotationSegment.convertToSegment(faces)));
        v.blockEntity(x, y, z, bothSides(key, lines, keybinds));
    }

    /** A sign on the wall behind it. */
    public void wallSign(int x, int y, int z, Direction faces, String key, int lines, String... keybinds) {
        set(x, y, z, Blocks.BIRCH_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, faces));
        v.blockEntity(x, y, z, signText(key, lines, keybinds));
    }

    /** A sign on chains under the block above it, the same on both sides. Its lines hold about ten letters. */
    public void hangingSign(int x, int y, int z, Direction faces, String key, int lines, String... keybinds) {
        set(x, y, z, Blocks.BIRCH_HANGING_SIGN.defaultBlockState().setValue(net.minecraft.world.level.block.CeilingHangingSignBlock.ROTATION,
                net.minecraft.world.level.block.state.properties.RotationSegment.convertToSegment(faces)));
        v.blockEntity(x, y, z, bothSides(key, lines, keybinds));
    }

    private static CompoundTag bothSides(String key, int lines, String... keybinds) {
        CompoundTag tag = signText(key, lines, keybinds);
        tag.put("back_text", tag.getCompound("front_text").copy());
        return tag;
    }

    /** @param keybinds names like {@code key.use}: every line gets them as {@code %1$s} on, and each player sees the caps of their own buttons */
    private static CompoundTag signText(String key, int lines, String... keybinds) {
        String with = keybinds.length == 0 ? "" : Arrays.stream(keybinds).map(k -> "{\"keybind\":\"" + k + "\"}").collect(Collectors.joining(",", ",\"with\":[", "]"));
        CompoundTag tag = new CompoundTag();
        for (String side : new String[] {"front_text", "back_text"}) {
            ListTag messages = new ListTag();
            for (int i = 1; i <= 4; i++) {
                messages.add(StringTag.valueOf(side.equals("front_text") && i <= lines ? "{\"translate\":\"" + key + "." + i + "\"" + with + "}" : "\"\""));
            }
            CompoundTag text = new CompoundTag();
            text.put("messages", messages);
            text.putString("color", "black");
            text.putBoolean("has_glowing_text", false);
            tag.put(side, text);
        }
        tag.putBoolean("is_waxed", true);
        return tag;
    }

    // ---- Finishing --------------------------------------------------------------------------

    /**
     * Joins panes, bars, fences and our own panels to their neighbours, and stops whatever would grow or change by itself: a level
     * must still be what was authored after an hour of play. Run once, after everything is built.
     */
    public void connect() {
        hangRopes();
        v.forEachSection((key, states) -> {
            int sx = net.minecraft.core.SectionPos.x(key) << 4, sy = net.minecraft.core.SectionPos.y(key) << 4, sz = net.minecraft.core.SectionPos.z(key) << 4;
            for (int i = 0; i < 4096; i++) {
                BlockState state = states[i];
                if (state == null) continue;
                if (state.hasProperty(BlockStateProperties.AGE_25)) states[i] = state.setValue(BlockStateProperties.AGE_25, 25);
                else if (state.is(Blocks.GRASS_BLOCK)) {
                    BlockState over = v.at(sx + (i & 15), sy + (i >> 8) + 1, sz + (i >> 4 & 15));
                    boolean dark = over.getLightBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO) >= 15;
                    if (dark || over.canOcclude() || !over.getFluidState().isEmpty()) states[i] = Blocks.ROOTED_DIRT.defaultBlockState();
                }
            }
        });
        settleFalls();
        java.util.List<long[]> cells = new java.util.ArrayList<>();
        v.forEachSection((key, states) -> {
            for (int i = 0; i < 4096; i++) {
                if (states[i] != null && (states[i].getBlock() instanceof CrossCollisionBlock || states[i].getBlock() instanceof JoinsNeighbours)) {
                    cells.add(new long[] {(net.minecraft.core.SectionPos.x(key) << 4) + (i & 15), (net.minecraft.core.SectionPos.y(key) << 4) + (i >> 8),
                            (net.minecraft.core.SectionPos.z(key) << 4) + (i >> 4 & 15)});
                }
            }
        });
        for (long[] cell : cells) {
            int x = (int) cell[0], y = (int) cell[1], z = (int) cell[2];
            BlockState state = v.get(x, y, z);
            if (state.getBlock() instanceof JoinsNeighbours block) {
                v.set(x, y, z, block.joined(state, dir -> v.at(x + dir.getStepX(), y + dir.getStepY(), z + dir.getStepZ())));
                continue;
            }
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockState next = v.at(x + dir.getStepX(), y, z + dir.getStepZ());
                boolean sturdy = !Block.isExceptionForConnection(next)
                        && next.isFaceSturdy(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO, dir.getOpposite());
                boolean joins = state.getBlock() instanceof IronBarsBlock ? sturdy || next.getBlock() instanceof IronBarsBlock
                        : sturdy || next.getBlock() instanceof FenceBlock || next.getBlock() instanceof net.minecraft.world.level.block.FenceGateBlock;
                state = state.setValue(net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(dir), joins);
            }
            v.set(x, y, z, state);
        }
    }

    /** Water on its way down, as the game would leave it: a lip beside its source flows, and what hangs under nothing is gone. */
    private void settleFalls() {
        java.util.List<BlockPos> falls = new java.util.ArrayList<>();
        BlockState falling = Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 8), source = Blocks.WATER.defaultBlockState();
        v.forEachSection((key, states) -> {
            BlockPos corner = net.minecraft.core.SectionPos.of(key).origin();
            for (int i = 0; i < 4096; i++) if (states[i] == falling) falls.add(corner.offset(i & 15, i >> 8, i >> 4 & 15));
        });
        // From the top, so a column that lost its head goes with it.
        falls.sort(java.util.Comparator.comparingInt(p -> -p.getY()));
        for (BlockPos p : falls) {
            if (!v.at(p.getX(), p.getY() + 1, p.getZ()).getFluidState().isEmpty()) continue;
            boolean fed = false;
            for (Direction dir : Direction.Plane.HORIZONTAL) fed |= v.at(p.getX() + dir.getStepX(), p.getY(), p.getZ() + dir.getStepZ()) == source;
            v.set(p.getX(), p.getY(), p.getZ(), fed ? source.setValue(BlockStateProperties.LEVEL, 1) : AIR);
        }
    }
}
