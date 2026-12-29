package com.killclaude.rooms.content.frontier;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;

/**
 * The town: one street of false fronts with less behind them than you would think, the stage stop at its foot, the station's
 * yard at its head, and the train that has been about to leave ever since. Places that do something are built by their own classes.
 */
final class Town {
    private Town() {}

    private static final int F = Frontier.FLOOR, Y = Frontier.YARD;
    /** Main Street runs from here north to here, ten blocks to a lot. */
    static final int STREET_SOUTH = 160, STREET_NORTH = 40, LOT = 10;
    /** The turntable, which is the arena. */
    static final double TABLE = 26;

    /** What a front is made of: wall, trim, the false front above the roof. */
    private record Wood(Block wall, Block trim, Block face, Block stair, Block slab, Block door, Block fence) {}

    private static final Wood SPRUCE = new Wood(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_DOOR, Blocks.SPRUCE_FENCE);
    private static final Wood DARK = new Wood(Blocks.DARK_OAK_PLANKS, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.DARK_OAK_DOOR, Blocks.DARK_OAK_FENCE);
    private static final Wood WHITE = new Wood(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_BIRCH_LOG, Blocks.BIRCH_PLANKS, Blocks.BIRCH_STAIRS, Blocks.BIRCH_SLAB, Blocks.SPRUCE_DOOR, Blocks.SPRUCE_FENCE);
    private static final Wood RED = new Wood(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.MANGROVE_PLANKS, Blocks.MANGROVE_STAIRS, Blocks.MANGROVE_SLAB, Blocks.SPRUCE_DOOR, Blocks.SPRUCE_FENCE);
    private static final Wood OAK = new Wood(Blocks.OAK_PLANKS, Blocks.STRIPPED_OAK_LOG, Blocks.OAK_PLANKS, Blocks.OAK_STAIRS, Blocks.OAK_SLAB, Blocks.OAK_DOOR, Blocks.OAK_FENCE);
    private static final Wood[] WOODS = {SPRUCE, WHITE, DARK, RED, OAK, SPRUCE, RED, WHITE, DARK, OAK, WHITE, SPRUCE};

    /** Whether plants and loose rocks stay away from here. */
    static boolean near(int x, int z) {
        return Math.abs(x) < 26 && z > STREET_NORTH - 6 && z < 186 || Math.hypot(x, z) < 44 || Math.abs(z) < 7 && x < 0 && x > -190;
    }

    static void build(Site site, Sculpt s, Land land) {
        street(s);
        stageStop(s);
        yard(s);
        station(s);
        railway(s, land);
        train(s);
        mast(s);
        mine(s);
        tunnel(s, land);
    }

    // ---- Main Street -----------------------------------------------------------------------------

    private static void street(Sculpt s) {
        for (int side = -1; side <= 1; side += 2) {
            for (int lot = 0; lot < 12; lot++) {
                int z1 = STREET_SOUTH - lot * LOT - 1, z0 = z1 - LOT + 2;
                Wood wood = WOODS[(lot * 5 + (side > 0 ? 3 : 0)) % WOODS.length];
                int high = 5 + (lot * 7 + side + 1) % 3, crown = 3 + (lot * 3 + (side > 0 ? 1 : 0)) % 3;
                if (side < 0) {
                    // West: the stage stop's rail (the Eye is seen over it), the road to the corral, the general store, the saloon, the road to the camp, the sheriff.
                    if (lot == 0 || lot == 1 || lot == 8) continue;
                    if (lot == 3) front(s, side, 115, 129, 12, 6, 4, WHITE, 2);
                    else if (lot == 4) continue;
                    else if (lot == 6) front(s, side, 78, 96, 16, 8, 4, RED, 1);
                    else if (lot == 7) continue;
                    else if (lot == 9) front(s, side, 55, 65, 10, 5, 3, DARK, 0);
                    else if (lot == 10) continue;
                    else front(s, side, z0, z1, 10, high, crown, wood, lot % 3);
                } else {
                    // East: the cantina, Few-Shot's hall (built by Gallery), the road to the ranch, the Lint Trap.
                    if (lot >= 6 && lot <= 9) continue;
                    if (lot == 2) front(s, side, 124, 136, 11, 6, 3, OAK, 1);
                    else if (lot == 3) continue;
                    else if (lot == 10) front(s, side, 44, 56, 10, 5, 4, WHITE, 2);
                    else if (lot == 11) continue;
                    else front(s, side, z0, z1, 10, high, crown, wood, lot % 3);
                }
            }
        }
        // Oil lamps along the boardwalks, both sides.
        for (int z = STREET_NORTH + 5; z <= STREET_SOUTH; z += 15) for (int side = -1; side <= 1; side += 2) lamp(s, side * 5, F + 1, z);
    }

    /**
     * A building with a false front on the street: a boarded walk under an awning, a door, two windows, and a square face taller
     * than the roof behind it.
     *
     * @param side   -1 west of the street, 1 east
     * @param deep   how far it goes back from the street
     * @param crown  how much higher than the roof the false front is
     * @param shape  0 a flat top, 1 stepped, 2 with a raised middle
     */
    static void front(Sculpt s, int side, int z0, int z1, int deep, int high, int crown, Wood wood, int shape) {
        int face = side * 7, back = side * (7 + deep), mid = (z0 + z1) / 2;
        int x0 = Math.min(face, back), x1 = Math.max(face, back);
        s.box(x0, F, z0, x1, F, z1, Mesa.PLANKS);
        s.box(x0, F + 1, z0, x1, F + high, z1, wood.wall());
        s.clear(x0 + 1, F + 1, z0 + 1, x1 - 1, F + high - 1, z1 - 1);
        for (int x : new int[] {x0, x1}) for (int z : new int[] {z0, z1}) s.box(x, F + 1, z, x, F + high, z, wood.trim());
        // The false front, a block proud of the wall.
        for (int z = z0; z <= z1; z++) {
            int edge = Math.min(z - z0, z1 - z), top = F + high + crown - (shape == 1 && edge < 2 ? 2 - edge : 0) + (shape == 2 && edge >= (z1 - z0) / 2 - 1 ? 1 : 0);
            s.box(face, F + 1, z, face, top, z, edge == 0 ? wood.trim() : wood.face());
            s.set(face - side, top, z, Sculpt.stairs(wood.stair(), side > 0 ? Direction.EAST : Direction.WEST, true));
        }
        // Door and windows.
        Direction out = side > 0 ? Direction.WEST : Direction.EAST;
        door(s, face, F + 1, mid, out, wood.door());
        for (int z : new int[] {mid - 3, mid + 3}) if (z > z0 + 1 && z < z1 - 1) s.box(face, F + 2, z - 1 + (z > mid ? 0 : 1), face, F + 3, z + (z > mid ? 0 : 1), Blocks.GLASS_PANE);
        if (high >= 7) for (int z = z0 + 2; z <= z1 - 2; z += 3) s.box(face, F + 5, z, face, F + 6, z, Blocks.GLASS_PANE);
        // The walk and its awning.
        int walk = side * 5, post = side * 5;
        s.box(Math.min(walk, face - side), F, z0, Math.max(walk, face - side), F, z1, Mesa.PLANKS);
        s.box(Math.min(walk, face - side), F + 4, z0, Math.max(walk, face - side), F + 4, z1, Sculpt.slab(wood.slab(), false));
        for (int z = z0; z <= z1; z += Math.max(3, (z1 - z0) / 2)) s.box(post, F + 1, z, post, F + 3, z, wood.fence());
        s.box(post, F + 1, z1, post, F + 3, z1, wood.fence());
        s.set(side * 6, F + 3, mid + 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    static void door(Sculpt s, int x, int y, int z, Direction faces, Block door) {
        BlockState state = door.defaultBlockState().setValue(DoorBlock.FACING, faces);
        s.set(x, y, z, state.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        s.set(x, y + 1, z, state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    static void lamp(Sculpt s, int x, int y, int z) {
        s.box(x, y, z, x, y + 3, z, Blocks.SPRUCE_FENCE);
        s.set(x, y + 4, z, Blocks.LANTERN);
    }

    /** Where you climb down: a coach with no horses in the shafts, and a rail with one tied up for each of you. */
    private static void stageStop(Sculpt s) {
        int z = 176;
        s.box(-3, F, 168, 3, F, 180, Mesa.EARTH);
        // The coach, across the end of the street.
        s.box(-3, F + 2, z, 3, F + 2, z + 3, Blocks.DARK_OAK_PLANKS);
        s.box(-3, F + 3, z, 3, F + 5, z + 3, Blocks.MANGROVE_PLANKS);
        s.clear(-2, F + 3, z + 1, 2, F + 4, z + 2);
        s.box(-3, F + 6, z, 3, F + 6, z + 3, Sculpt.slab(Blocks.DARK_OAK_SLAB, false));
        for (int x : new int[] {-1, 1}) s.box(x, F + 4, z, x, F + 4, z, Blocks.AIR);
        for (int x : new int[] {-3, 2}) for (int dz : new int[] {-1, 4}) s.box(x, F + 1, z + dz, x + 1, F + 2, z + dz, Blocks.POLISHED_BLACKSTONE_WALL);
        s.box(-4, F + 3, z + 1, -4, F + 3, z + 2, Sculpt.slab(Blocks.DARK_OAK_SLAB, false));
        // The hitching rail, on the west side so that nothing stands between you and the Eye.
        for (int k = 0; k < 9; k++) s.set(-9, F + 1, 152 + k, Blocks.SPRUCE_FENCE);
        s.box(-11, F, 150, -7, F, 162, Mesa.EARTH);
        s.set(-10, F + 1, 151, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
    }

    // ---- The station ---------------------------------------------------------------------------

    /** The yard and its turntable: flat, planks and ballast, open above. Promised to every final boss. */
    /** The boards of the turntable at this place. */
    static Mix table(int x, int z) {
        return Math.abs(z) <= 2 ? Mesa.PLANKS : Math.floorMod((int) Math.floor(Math.atan2(z, x) * 16 / Math.PI), 2) == 0 ? Mix.of(Blocks.SPRUCE_PLANKS) : Mix.of(Blocks.STRIPPED_SPRUCE_WOOD);
    }

    private static void yard(Sculpt s) {
        for (int x = -34; x <= 34; x++) for (int z = -34; z <= 34; z++) {
            double d = Math.hypot(x, z);
            if (d > 33.5) continue;
            boolean bridge = Math.abs(z) <= 2;
            Mix floor = d > TABLE + 1 ? (d > 31 ? Mesa.EARTH : Mesa.BALLAST) : d > TABLE - 1.2 ? Mix.of(Blocks.SMOOTH_STONE) : bridge ? Mesa.PLANKS
                    : Math.floorMod((int) Math.floor(Math.atan2(z, x) * 16 / Math.PI), 2) == 0 ? Mix.of(Blocks.SPRUCE_PLANKS) : Mix.of(Blocks.STRIPPED_SPRUCE_WOOD);
            s.set(x, Y, z, floor);
            s.set(x, Y - 1, z, Mesa.SOIL);
        }
    }

    /** A hall west of the way north, and the clock tower straight up the street from the stage stop. */
    private static void station(Sculpt s) {
        s.box(-24, Y, -45, -5, Y, -35, Mesa.PLANKS);
        s.box(-24, Y + 1, -45, -5, Y + 7, -35, Blocks.SPRUCE_PLANKS);
        s.clear(-23, Y + 1, -44, -6, Y + 6, -36);
        for (int x = -24; x <= -5; x++) for (int k = 0; k <= 5; k++) {
            s.set(x, Y + 8 + Math.min(k, 3), -45 + k, k < 3 ? Sculpt.stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false) : Blocks.DARK_OAK_PLANKS.defaultBlockState());
            s.set(x, Y + 8 + Math.min(k, 3), -35 - k, k < 3 ? Sculpt.stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false) : Blocks.DARK_OAK_PLANKS.defaultBlockState());
        }
        for (int x = -21; x <= -8; x += 4) s.box(x, Y + 2, -35, x + 1, Y + 4, -35, Blocks.GLASS_PANE);
        door(s, -14, Y + 1, -35, Direction.SOUTH, Blocks.SPRUCE_DOOR);
        // A platform with an awning along its front.
        s.box(-25, Y + 5, -34, -5, Y + 5, -32, Sculpt.slab(Blocks.DARK_OAK_SLAB, false));
        for (int x = -25; x <= -5; x += 5) s.box(x, Y + 1, -32, x, Y + 4, -32, Blocks.SPRUCE_FENCE);
        // The tower.
        s.box(-4, Y, -43, 4, Y + 30, -35, Blocks.SPRUCE_PLANKS);
        for (int x : new int[] {-4, 4}) for (int z : new int[] {-43, -35}) s.box(x, Y, z, x, Y + 30, z, Blocks.STRIPPED_SPRUCE_LOG);
        s.clear(-3, Y + 1, -42, 3, Y + 29, -36);
        s.clear(-1, Y + 1, -35, 1, Y + 4, -35);
        s.box(-5, Y + 22, -44, 5, Y + 22, -34, Blocks.DARK_OAK_PLANKS);
        // Four faces, pale, with hands.
        for (Direction way : Direction.Plane.HORIZONTAL) {
            int cx = way.getStepX() * 4, cz = -39 + way.getStepZ() * 4;
            for (int a = -2; a <= 2; a++) for (int h = -2; h <= 2; h++) {
                if (Math.hypot(a, h) > 2.6) continue;
                s.set(cx + (way.getAxis() == Direction.Axis.Z ? a : 0), Y + 26 + h, cz + (way.getAxis() == Direction.Axis.X ? a : 0), a == 0 && h >= 0 || h == 0 && a >= 0 && a < 2 ? Blocks.BLACK_CONCRETE : Blocks.SMOOTH_QUARTZ);
            }
        }
        for (int k = 0; k <= 5; k++) s.box(-5 + k, Y + 31 + k, -44 + k, 5 - k, Y + 31 + k, -34 - k, k == 5 ? Blocks.DARK_OAK_PLANKS : Blocks.DARK_OAK_PLANKS);
        s.box(0, Y + 37, -39, 0, Y + 40, -39, Blocks.IRON_BARS);
    }

    /** The monument: a mast with three signal arms, and each wool raises one. Here they are all down. */
    private static void mast(Sculpt s) {
        int x = 14, z = 28;
        s.box(x - 1, Y + 1, z - 1, x + 1, Y + 1, z + 1, Blocks.STONE_BRICKS);
        s.box(x, Y + 2, z, x, Y + 17, z, Blocks.STRIPPED_SPRUCE_LOG);
        for (int k = 0; k < 3; k++) {
            int y = Y + 8 + k * 4;
            for (int a = 1; a <= 4; a++) s.set(x - a, y - (a > 1 ? 1 : 0) - (a > 3 ? 1 : 0), z, a == 4 ? Blocks.WHITE_CONCRETE : Blocks.RED_CONCRETE);
            s.set(x + 1, y, z, Blocks.LANTERN);
        }
    }

    // ---- The line and the train ------------------------------------------------------------------

    /** Two rails on sleepers along the middle of the bank. Only the straight has real rails: the bend is laid in iron and timber. */
    private static void railway(Sculpt s, Land land) {
        BlockState rail = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.EAST_WEST);
        for (int x = -182; x <= 26; x++) {
            boolean yard = x > -34;
            for (int z = -2; z <= 2; z++) {
                if (!yard) s.set(x, Y, z, Math.floorMod(x, 2) == 0 && Math.abs(z) <= 2 ? Mix.of(Blocks.DARK_OAK_PLANKS) : Mesa.BALLAST);
                else if (Math.floorMod(x, 2) == 0 && Math.hypot(x, z) > TABLE + 1) s.set(x, Y, z, Blocks.DARK_OAK_PLANKS);
            }
            s.set(x, Y + 1, -1, rail);
            s.set(x, Y + 1, 1, rail);
        }
        double[][] line = Frontier.RAILWAY;
        for (int i = 1; i + 1 < line.length; i++) {
            double[] a = line[i], b = line[i + 1];
            double len = Math.hypot(b[0] - a[0], b[1] - a[1]), nx = -(b[1] - a[1]) / len, nz = (b[0] - a[0]) / len;
            for (double t = 0; t <= len; t += 0.5) {
                double cx = a[0] + (b[0] - a[0]) * t / len, cz = a[1] + (b[1] - a[1]) * t / len;
                for (double w = -2; w <= 2; w += 0.5) {
                    int x = (int) Math.floor(cx + nx * w), z = (int) Math.floor(cz + nz * w), y = land.top(x, z);
                    if (y == Land.NONE || x > -182 && Math.abs(z) <= 2) continue;
                    boolean sleeper = Math.floorMod((int) t, 2) == 0;
                    s.set(x, y, z, Math.abs(Math.abs(w) - 1) < 0.3 ? Mix.of(Blocks.IRON_BLOCK) : sleeper ? Mix.of(Blocks.DARK_OAK_PLANKS) : Mesa.BALLAST);
                }
            }
        }
        // A buffer at the far side of the table, where the line ends.
        s.box(27, Y + 1, -2, 28, Y + 2, 2, Blocks.DARK_OAK_PLANKS);
        for (int z = -2; z <= 2; z += 2) s.set(26, Y + 2, z, Blocks.RED_CONCRETE);
    }

    /** First x of each car, from the engine back; every one is {@link #CAR} long. */
    static final int ENGINE_FRONT = -46, ENGINE = 13, CAR = 10, CARS = 11;

    static int carEast(int car) {
        return ENGINE_FRONT - ENGINE - 1 - car * (CAR + 1);
    }

    /** A locomotive and eleven cars on the line into the station, with the middle of the train under the Eye. It is a street that is a train. */
    private static void train(Sculpt s) {
        engine(s);
        // Tender, mail van, coach, baggage (a branch's door), coach, flat, box, coach, box, flat, caboose.
        String kinds = "TMCBCFXCXFK";
        for (int car = 0; car < CARS; car++) {
            int x1 = carEast(car), x0 = x1 - CAR + 1;
            char kind = kinds.charAt(car);
            for (int x = x0 + 1; x <= x1 - 1; x += 1) if ((x - x0) % 7 < 2) for (int z : new int[] {-1, 1}) s.set(x, Y + 2, z, Blocks.POLISHED_BLACKSTONE_WALL);
            s.box(x0, Y + 3, -2, x1, Y + 3, 2, Blocks.DARK_OAK_PLANKS);
            s.set(x1 + 1, Y + 3, 0, Blocks.CHAIN.defaultBlockState().setValue(net.minecraft.world.level.block.ChainBlock.AXIS, Direction.Axis.X));
            if (kind == 'F') {
                for (int x : new int[] {x0, x1}) for (int z : new int[] {-2, 2}) s.box(x, Y + 4, z, x, Y + 4, z, Blocks.SPRUCE_FENCE);
                continue;
            }
            if (kind == 'T') {
                s.box(x0, Y + 4, -2, x1, Y + 5, 2, Blocks.POLISHED_BLACKSTONE);
                s.box(x0 + 1, Y + 5, -1, x1 - 1, Y + 5, 1, Blocks.COAL_BLOCK);
                continue;
            }
            Block wall = kind == 'K' ? Blocks.MANGROVE_PLANKS : kind == 'C' ? Blocks.SPRUCE_PLANKS : kind == 'M' ? Blocks.DARK_OAK_PLANKS : kind == 'B' ? Blocks.OAK_PLANKS : Blocks.STRIPPED_SPRUCE_WOOD;
            s.box(x0, Y + 4, -2, x1, Y + 6, 2, wall);
            s.clear(x0 + 1, Y + 4, -1, x1 - 1, Y + 6, 1);
            s.box(x0, Y + 7, -2, x1, Y + 7, 2, Blocks.DARK_OAK_PLANKS);
            for (int z : new int[] {-3, 3}) s.box(x0, Y + 7, z, x1, Y + 7, z, Sculpt.slab(Blocks.DARK_OAK_SLAB, false));
            if (kind == 'C' || kind == 'K') for (int x = x0 + 1; x <= x1 - 1; x += 2) for (int z : new int[] {-2, 2}) s.set(x, Y + 5, z, Blocks.GLASS_PANE);
            if (kind == 'K') s.box(x0 + 3, Y + 8, -1, x1 - 3, Y + 9, 1, Blocks.MANGROVE_PLANKS);
            if (kind == 'B' || kind == 'X') s.box(x0 + 3, Y + 4, 2, x0 + 6, Y + 6, 2, kind == 'B' ? Blocks.SPRUCE_TRAPDOOR : Blocks.DARK_OAK_PLANKS);
            // Ends you can walk through, car to car.
            for (int x : new int[] {x0, x1}) s.clear(x, Y + 4, 0, x, Y + 5, 0);
        }
    }

    private static void engine(Sculpt s) {
        int front = ENGINE_FRONT, back = front - ENGINE + 1;
        for (int x = back + 1; x <= front - 1; x++) if ((front - x) % 4 < 2) for (int z : new int[] {-1, 1}) s.set(x, Y + 2, z, Blocks.POLISHED_BLACKSTONE_WALL);
        s.box(back, Y + 3, -2, front, Y + 3, 2, Blocks.POLISHED_BLACKSTONE);
        s.fill(Sdf.capsule(new Vec3(back + 5, Y + 6, 0.5), new Vec3(front - 0.5, Y + 6, 0.5), 2.3), Mix.of(Blocks.BLACK_CONCRETE));
        s.box(front - 2, Y + 8, 0, front - 2, Y + 11, 0, Blocks.POLISHED_BLACKSTONE_WALL);
        s.box(front - 3, Y + 12, -1, front - 1, Y + 12, 1, Blocks.POLISHED_BLACKSTONE);
        s.set(front - 6, Y + 9, 0, Blocks.GOLD_BLOCK);
        // The cab.
        s.box(back, Y + 4, -2, back + 4, Y + 8, 2, Blocks.MANGROVE_PLANKS);
        s.clear(back + 1, Y + 4, -1, back + 3, Y + 7, 1);
        s.clear(back, Y + 4, 0, back, Y + 6, 0);
        for (int z : new int[] {-2, 2}) s.box(back + 1, Y + 6, z, back + 3, Y + 6, z, Blocks.AIR);
        s.box(back - 1, Y + 9, -3, back + 5, Y + 9, 3, Sculpt.slab(Blocks.DARK_OAK_SLAB, false));
        // The plough on its nose, and a lamp.
        for (int k = 0; k < 3; k++) s.box(front + 1 + k, Y + 2, -2 + k, front + 1 + k, Y + 3 - k / 2, 2 - k, Blocks.IRON_BARS);
        s.set(front, Y + 6, 0, Blocks.SEA_LANTERN);
    }

    // ---- Doors in the Rim ------------------------------------------------------------------------

    /** Short Fuse's mine mouth: timbers, a lamp, and a board nailed across. */
    private static void mine(Sculpt s) {
        int x = -122, y = Frontier.FLOOR + 6, z = -122;
        s.clear(x - 2, y + 1, z - 6, x + 2, y + 4, z + 2);
        s.box(x - 2, y + 1, z - 7, x + 2, y + 4, z - 7, Blocks.DARK_OAK_PLANKS);
        for (int dz = -6; dz <= 2; dz += 4) {
            for (int dx : new int[] {-3, 3}) s.box(x + dx, y + 1, z + dz, x + dx, y + 4, z + dz, Blocks.STRIPPED_SPRUCE_LOG);
            s.box(x - 3, y + 5, z + dz, x + 3, y + 5, z + dz, Blocks.STRIPPED_SPRUCE_WOOD);
        }
        s.set(x, y + 4, z + 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** Where the line goes into the Rim. */
    private static void tunnel(Sculpt s, Land land) {
        int x = -208;
        for (int z = -112; z >= -150; z--) {
            if (land.top(x, z) < Y + 8) continue;
            for (int dx = -3; dx <= 3; dx++) for (int h = 1; h <= 7 - Math.abs(dx) / 2; h++) s.set(x + dx, Y + h, z, z < -124 ? Blocks.BLACK_CONCRETE.defaultBlockState() : Sculpt.AIR);
            if (z > -124 && Math.floorMod(z, 3) == 0) {
                for (int dx : new int[] {-4, 4}) s.box(x + dx, Y + 1, z, x + dx, Y + 6, z, Blocks.STRIPPED_SPRUCE_LOG);
                s.box(x - 4, Y + 7, z, x + 4, Y + 7, z, Blocks.STRIPPED_SPRUCE_WOOD);
            }
        }
    }
}
