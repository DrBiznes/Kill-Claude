package com.killclaude.rooms.style;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Wooden houses of an early American harbor under snow: clapboard walls, white corner boards, small panes, brick chimneys. */
public final class Colonial {
    private Colonial() {}

    public enum Roof { SALTBOX, GABLE, GAMBREL, HIP, FRONT_GABLE }

    /** @param shutters a trapdoor, or null */
    public record Paint(Block wall, Block trim, Block shutters, Block door) {}

    public static final Paint WHITE = new Paint(BuildingBlocks.CLAPBOARD_WHITE.get(), Blocks.WHITE_CONCRETE, Blocks.DARK_OAK_TRAPDOOR, Blocks.CRIMSON_DOOR);
    public static final Paint RED = new Paint(BuildingBlocks.CLAPBOARD_RED.get(), Blocks.WHITE_CONCRETE, null, Blocks.DARK_OAK_DOOR);
    public static final Paint OCHRE = new Paint(BuildingBlocks.CLAPBOARD_OCHRE.get(), Blocks.WHITE_CONCRETE, Blocks.WARPED_TRAPDOOR, Blocks.WARPED_DOOR);
    public static final Paint SLATE = new Paint(BuildingBlocks.CLAPBOARD_SLATE.get(), Blocks.WHITE_CONCRETE, null, Blocks.MANGROVE_DOOR);
    public static final Paint SHINGLE = new Paint(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_OAK_LOG, Blocks.DARK_OAK_TRAPDOOR, Blocks.OAK_DOOR);
    public static final Paint BRICK = new Paint(Blocks.BRICKS, Blocks.SMOOTH_QUARTZ, Blocks.DARK_OAK_TRAPDOOR, Blocks.DARK_OAK_DOOR);
    public static final Paint GRAY = new Paint(BuildingBlocks.CLAPBOARD_GRAY.get(), Blocks.STRIPPED_SPRUCE_LOG, null, Blocks.SPRUCE_DOOR);

    /** A house: (x, z) is the middle of its front wall, y its ground floor's block, {@code half} its width to each side, {@code deep} its depth. */
    public record House(int x, int y, int z, Direction front, int half, int deep, int floors, Roof roof, Paint paint) {
        Direction right() {
            return front.getClockWise();
        }

        public int wx(int across, int back) {
            return x + right().getStepX() * across - front.getStepX() * back;
        }

        public int wz(int across, int back) {
            return z + right().getStepZ() * across - front.getStepZ() * back;
        }

        int eave() {
            return y + floors * 4 + 1;
        }

        /** The roof over a place, from its eave. Outside of the walls it hangs over by one. */
        double rise(double across, double back) {
            double front = back + 1, rear = deep + 1 - back, side = half + 1 - Math.abs(across);
            return switch (roof) {
                case GABLE -> Math.min(front, rear);
                case SALTBOX -> Math.min(front, Math.ceil(deep / 3.0) * 2 + 1 - back);
                case GAMBREL -> {
                    double in = Math.min(front, rear);
                    yield in <= 2 ? in * 2 : 4 + (in - 2) * 0.5;
                }
                case HIP -> Math.min(Math.min(front, rear), Math.min(side, 4)) * 0.75;
                case FRONT_GABLE -> side;
            };
        }
    }

    private static void put(Sculpt s, House h, int across, int y, int back, BlockState state) {
        s.set(h.wx(across, back), y, h.wz(across, back), state);
    }

    public static void house(Sculpt s, House h, boolean lit) {
        BlockState wall = h.paint.wall.defaultBlockState(), trim = h.paint.trim.defaultBlockState();
        for (int a = -h.half; a <= h.half; a++) for (int b = 0; b <= h.deep; b++) {
            boolean corner = Math.abs(a) == h.half && (b == 0 || b == h.deep), outer = Math.abs(a) == h.half || b == 0 || b == h.deep;
            for (int y = h.y - 6; y <= h.y; y++) put(s, h, a, y, b, (outer ? Blocks.STONE_BRICKS : Blocks.SPRUCE_PLANKS).defaultBlockState());
            int top = h.eave() + (int) Math.floor(h.rise(a, b)) - 1;
            for (int y = h.y + 1; y <= Math.max(top, h.y + 1); y++) put(s, h, a, y, b, !outer ? Sculpt.AIR : corner || y == h.eave() - 1 && b != h.deep ? trim : wall);
        }
        roof(s, h);
        for (int floor = 0; floor < h.floors; floor++) {
            int y = h.y + 2 + floor * 4;
            for (int a = -h.half + 2; a <= h.half - 2; a += h.half > 5 && h.half % 3 == 2 ? 3 : 2) {
                if (floor > 0 || Math.abs(a) > 1) window(s, h, a, y, 0, h.front, lit);
                if (y + 1 < h.eave() + h.rise(a, h.deep) - 1) window(s, h, a, y, h.deep, h.front.getOpposite(), lit);
            }
            for (int b = 2; b <= h.deep - 2; b += 3) for (int side = -1; side <= 1; side += 2) {
                if (y + 2 < h.eave() + h.rise(side * h.half, b)) window(s, h, side * h.half, y, b, side > 0 ? h.right() : h.right().getOpposite(), lit);
            }
        }
        door(s, h);
        chimney(s, h);
    }

    private static void window(Sculpt s, House h, int a, int y, int b, Direction out, boolean lit) {
        int x = h.wx(a, b), z = h.wz(a, b);
        boolean light = lit && s.roll(x, y / 4, z, 91) < 0.72;
        for (int i = 0; i < 2; i++) {
            s.set(x, y + i, z, Blocks.GLASS_PANE);
            s.set(x - out.getStepX(), y + i, z - out.getStepZ(), light ? Blocks.OCHRE_FROGLIGHT : Blocks.BLACK_CONCRETE);
        }
        if (h.paint.shutters == null) return;
        Direction side = out.getClockWise();
        for (int d = -1; d <= 1; d += 2) for (int i = 0; i < 2; i++) {
            int sx = x + out.getStepX() + side.getStepX() * d, sz = z + out.getStepZ() + side.getStepZ() * d;
            if (s.v.isAir(sx, y + i, sz)) s.set(sx, y + i, sz, Sculpt.facing(h.paint.shutters, out).setValue(TrapDoorBlock.OPEN, true));
        }
    }

    private static void door(Sculpt s, House h) {
        for (int a = -1; a <= 1; a++) for (int y = 1; y <= 3; y++) put(s, h, a, h.y + y, 0, h.paint.trim.defaultBlockState());
        for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
            put(s, h, 0, h.y + (half == DoubleBlockHalf.LOWER ? 1 : 2), 0, h.paint.door.defaultBlockState().setValue(DoorBlock.FACING, h.front.getOpposite()).setValue(DoorBlock.HALF, half));
        }
        put(s, h, 0, h.y, -1, Sculpt.stairs(Blocks.STONE_BRICK_STAIRS, h.front.getOpposite(), false));
        put(s, h, 0, h.y - 1, -1, Blocks.STONE_BRICKS.defaultBlockState());
        for (int a = -1; a <= 1; a++) put(s, h, a, h.y + 4, -1, Sculpt.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
    }

    private static void roof(Sculpt s, House h) {
        int eave = h.eave();
        for (int a = -h.half - 1; a <= h.half + 1; a++) for (int b = -1; b <= h.deep + 1; b++) {
            double at = h.rise(a, b), low = at, grow = 0;
            Direction up = h.front.getOpposite();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int da = d == h.right() ? 1 : d == h.right().getOpposite() ? -1 : 0, db = d == h.front ? -1 : d == h.front.getOpposite() ? 1 : 0;
                double next = h.rise(a + da, b + db);
                low = Math.min(low, next);
                if (next - at > grow) {
                    grow = next - at;
                    up = d;
                }
            }
            int y = eave + (int) Math.floor(at) - 1;
            int x = h.wx(a, b), z = h.wz(a, b);
            boolean rake = Math.abs(a) == h.half + 1 && h.roof != Roof.FRONT_GABLE && h.roof != Roof.HIP || h.roof == Roof.FRONT_GABLE && (b == -1 || b == h.deep + 1);
            double snow = Noise.at(s.seed + 5, x / 3.2, y / 2.0, z / 3.2);
            // Deep snow, thin snow, and where it has slid off.
            BuildingBlocks.Roof tiles = rake || snow > 0.7 ? BuildingBlocks.SHINGLES : BuildingBlocks.SHINGLES_SNOWY;
            boolean deep = !rake && snow < 0.45;
            for (int fill = eave + (int) Math.floor(low); fill < y; fill++) s.set(x, fill, z, tiles.block().get());
            if (grow >= 0.9) s.set(x, y, z, Sculpt.stairs(tiles.stairs().get(), up, false));
            else {
                s.set(x, y, z, deep ? Blocks.SNOW_BLOCK : tiles.block().get());
                if (at - Math.floor(at) >= 0.45) s.set(x, y + 1, z, Sculpt.slab(tiles.slab().get(), false));
            }
        }
        if (h.roof == Roof.HIP) for (int a = -h.half + 3; a <= h.half - 3; a++) for (int b = 3; b <= h.deep - 3; b++) {
            if (Math.abs(a) == h.half - 3 || b == 3 || b == h.deep - 3) put(s, h, a, eave + 3, b, Blocks.BIRCH_FENCE.defaultBlockState());
        }
    }

    private static void chimney(Sculpt s, House h) {
        int b = h.roof == Roof.SALTBOX ? (int) Math.ceil(h.deep / 3.0) : h.deep / 2, a = h.roof == Roof.FRONT_GABLE ? h.half - 1 : h.roof == Roof.HIP ? h.half - 1 : 0;
        int top = h.eave() + (int) Math.floor(h.rise(0, b)) + 2;
        for (int da = 0; da <= 1; da++) for (int db = 0; db <= 1; db++) for (int y = h.eave(); y <= top; y++) put(s, h, a - da, y, b + db, Blocks.BRICKS.defaultBlockState());
        put(s, h, a, top + 1, b, Blocks.CAMPFIRE.defaultBlockState());
        put(s, h, a - 1, top + 1, b + 1, Sculpt.slab(Blocks.BRICK_SLAB, false));
    }

    /** The meeting house: a white nave with tall windows, a square tower in front of it, and a spire. */
    public static void church(Sculpt s, int x, int y, int z, Direction front) {
        House nave = new House(x, y, z, front, 7, 24, 2, Roof.FRONT_GABLE, WHITE);
        house(s, nave, true);
        for (int b = 3; b <= 21; b += 4) for (int side = -1; side <= 1; side += 2) for (int i = 2; i <= 7; i++) {
            put(s, nave, side * 7, y + i, b, Blocks.GLASS_PANE.defaultBlockState());
            put(s, nave, side * 6, y + i, b, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        }
        BlockState white = BuildingBlocks.CLAPBOARD_WHITE.get().defaultBlockState(), trim = Blocks.WHITE_CONCRETE.defaultBlockState();
        tower(s, nave, 4, y - 6, y + 21, white, trim);
        for (int i = 0; i < 3; i++) put(s, nave, 0, y + 11 + i, -4, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        for (int a = -1; a <= 1; a++) for (int i = 17; i <= 19; i++) for (int b : new int[] {-4, 4}) put(s, nave, a, y + i, b, (a == 0 && i == 18 ? Blocks.BLACK_CONCRETE : Blocks.GOLD_BLOCK).defaultBlockState());
        // The open belfry, and the spire over it.
        for (int i = 22; i <= 28; i++) for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) {
            boolean post = Math.abs(a) == 3 && Math.abs(b) == 3 || Math.abs(a) + Math.abs(b) == 3 && (a == 0 || b == 0);
            if (i == 22 || i == 28 || post) put(s, nave, a, y + i, b, i == 22 || i == 28 ? trim : white);
        }
        put(s, nave, 0, y + 27, 0, Blocks.BELL.defaultBlockState().setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT, net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
        put(s, nave, 1, y + 23, 1, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        for (int i = 29; i <= 52; i++) {
            double r = 3.4 * (1 - (i - 29) / 24.0);
            for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) if (Math.hypot(a, b) <= r + 0.2) put(s, nave, a, y + i, b, (Noise.at(3, a, i / 4.0, b) > 0.6 ? BuildingBlocks.SHINGLES_SNOWY.block().get() : BuildingBlocks.SHINGLES.block().get()).defaultBlockState());
        }
        put(s, nave, 0, y + 53, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    private static void tower(Sculpt s, House at, int r, int y0, int y1, BlockState wall, BlockState trim) {
        for (int y = y0; y <= y1; y++) for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) {
            boolean corner = Math.abs(a) == r && Math.abs(b) == r, outer = Math.abs(a) == r || Math.abs(b) == r;
            boolean door = b == -r && Math.abs(a) <= 1 && y > at.y && y <= at.y + 4;
            put(s, at, a, y, b, !outer || door ? y <= at.y ? wall : Sculpt.AIR : corner || (y - at.y) % 9 == 0 ? trim : wall);
        }
    }

    /** A white lighthouse with a black lantern room. (x, z) is its middle, y the block it stands on. */
    public static void lighthouse(Sculpt s, int x, int y, int z, int high) {
        for (int i = -4; i <= high; i++) for (int a = -6; a <= 6; a++) for (int b = -6; b <= 6; b++) {
            double r = 5.2 - 2.2 * Math.max(0, i) / high, d = Math.hypot(a, b);
            if (d <= r) s.set(x + a, y + i, z + b, d > r - 1.2 ? i > high * 0.4 && i < high * 0.62 ? Blocks.RED_TERRACOTTA : Blocks.SMOOTH_QUARTZ : Blocks.WHITE_CONCRETE);
        }
        for (int a = -5; a <= 5; a++) for (int b = -5; b <= 5; b++) {
            double d = Math.hypot(a, b);
            if (d <= 4.6) s.set(x + a, y + high + 1, z + b, Blocks.DEEPSLATE_TILES);
            if (d <= 4.6 && d > 3.6) s.set(x + a, y + high + 2, z + b, Blocks.IRON_BARS);
            for (int i = 2; i <= 5; i++) if (d <= 2.5) s.set(x + a, y + high + i, z + b, d > 1.6 ? Blocks.GLASS : Blocks.OCHRE_FROGLIGHT);
            for (int i = 6; i <= 8; i++) if (d <= 3.4 - (i - 6) * 1.2) s.set(x + a, y + high + i, z + b, i == 6 ? Blocks.DEEPSLATE_TILES : Blocks.SNOW_BLOCK);
        }
    }
}
