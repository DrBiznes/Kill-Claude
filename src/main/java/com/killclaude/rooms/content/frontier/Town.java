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

    /** Whether plants and loose rocks stay away from here. */
    static boolean near(int x, int z) {
        return Math.abs(x) < 26 && z > STREET_NORTH - 6 && z < 186 || Math.hypot(x, z) < 44 || Math.abs(z) < 7 && x < 0 && x > -190;
    }

    static void build(Site site, Sculpt s, Land land) {
        Street.build(site, s);
        stageStop(s);
        yard(s);
        station(s);
        railway(s, land);
        train(s);
        // For the last fight: the locomotive leaves the line, because it is the one on the turntable now. The tender and the cars stay.
        site.stage("engine_gone", o -> {
            o.clear(ENGINE_FRONT - ENGINE + 1, Y + 1, -3, ENGINE_FRONT + 3, DECK + 9, 3);
            for (int x = ENGINE_FRONT - ENGINE + 1; x <= ENGINE_FRONT + 3; x++) for (int z : new int[] {-1, 1}) o.set(x, Y + 1, z, RAIL);
        });
        mast(s);
        mine(s);
        tunnel(s, land);
    }

    static void door(Sculpt s, int x, int y, int z, Direction faces, Block door) {
        BlockState state = door.defaultBlockState().setValue(DoorBlock.FACING, faces);
        s.set(x, y, z, state.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        s.set(x, y + 1, z, state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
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
        for (int k = 0; k < 3; k++) arm(s, k, false);
    }

    /** One of the mast's three arms, hanging or raised. */
    static void arm(Sculpt s, int k, boolean up) {
        int x = 14, z = 28, y = Y + 8 + k * 4;
        for (int a = 1; a <= 4; a++) {
            s.set(x - a, y - (a > 1 ? 1 : 0) - (a > 3 ? 1 : 0), z, Sculpt.AIR);
            s.set(x - a, y + (a > 1 ? 1 : 0), z, Sculpt.AIR);
        }
        for (int a = 1; a <= 4; a++) s.set(x - a, up ? y + (a > 1 ? 1 : 0) : y - (a > 1 ? 1 : 0) - (a > 3 ? 1 : 0), z, a == 4 ? Blocks.WHITE_CONCRETE : up ? Blocks.LIME_CONCRETE : Blocks.RED_CONCRETE);
        s.set(x + 1, y, z, up ? Blocks.LANTERN : Blocks.SOUL_LANTERN);
    }

    // ---- The line and the train ------------------------------------------------------------------

    /** Two rails on sleepers along the middle of the bank. Only the straight has real rails: the bend is laid in iron and timber. */
    private static void railway(Sculpt s, Land land) {
        for (int x = -182; x <= 26; x++) {
            boolean yard = x > -34;
            for (int z = -2; z <= 2; z++) {
                if (!yard) s.set(x, Y, z, Math.floorMod(x, 2) == 0 && Math.abs(z) <= 2 ? Mix.of(Blocks.DARK_OAK_PLANKS) : Mesa.BALLAST);
                else if (Math.floorMod(x, 2) == 0 && Math.hypot(x, z) > TABLE + 1) s.set(x, Y, z, Blocks.DARK_OAK_PLANKS);
            }
            // No rails under the train: its wheels stand on the sleepers.
            if (x >= TRAIN_BACK && x <= ENGINE_FRONT + 3) continue;
            s.set(x, Y + 1, -1, RAIL);
            s.set(x, Y + 1, 1, RAIL);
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

    /** The last block of the caboose. */
    static final int TRAIN_BACK = ENGINE_FRONT - ENGINE - 1 - (CARS - 1) * (CAR + 1) - CAR + 1;
    /**
     * The floor of every car and of the engine. The train rests on the ground (james, 2026-12-30): its wheels stand on the
     * sleepers, where the rails would be, and the line has rails only where no train is.
     */
    public static final int DECK = Y + 2;
    private static final BlockState RAIL = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.EAST_WEST);

    /** A locomotive and eleven cars on the line into the station, with the middle of the train under the Eye. It is a street that is a train. */
    private static void train(Sculpt s) {
        engine(s);
        // Tender, mail van, coach, baggage (a branch's door), coach, flat, box, coach, box, flat, caboose.
        String kinds = "TMCBCFXCXFK";
        for (int car = 0; car < CARS; car++) {
            int x1 = carEast(car), x0 = x1 - CAR + 1;
            char kind = kinds.charAt(car);
            for (int x = x0 + 1; x <= x1 - 1; x += 1) if ((x - x0) % 7 < 2) for (int z : new int[] {-1, 1}) s.set(x, DECK - 1, z, Blocks.POLISHED_BLACKSTONE_WALL);
            s.box(x0, DECK, -2, x1, DECK, 2, Blocks.DARK_OAK_PLANKS);
            s.set(x1 + 1, DECK, 0, Blocks.CHAIN.defaultBlockState().setValue(net.minecraft.world.level.block.ChainBlock.AXIS, Direction.Axis.X));
            if (kind == 'F') {
                for (int x : new int[] {x0, x1}) for (int z : new int[] {-2, 2}) s.box(x, DECK + 1, z, x, DECK + 1, z, Blocks.SPRUCE_FENCE);
                continue;
            }
            if (kind == 'T') {
                s.box(x0, DECK + 1, -2, x1, DECK + 2, 2, Blocks.POLISHED_BLACKSTONE);
                s.box(x0 + 1, DECK + 2, -1, x1 - 1, DECK + 2, 1, Blocks.COAL_BLOCK);
                continue;
            }
            Block wall = kind == 'K' ? Blocks.MANGROVE_PLANKS : kind == 'C' ? Blocks.SPRUCE_PLANKS : kind == 'M' ? Blocks.DARK_OAK_PLANKS : kind == 'B' ? Blocks.OAK_PLANKS : Blocks.STRIPPED_SPRUCE_WOOD;
            s.box(x0, DECK + 1, -2, x1, DECK + 3, 2, wall);
            s.clear(x0 + 1, DECK + 1, -1, x1 - 1, DECK + 3, 1);
            s.box(x0, DECK + 4, -2, x1, DECK + 4, 2, Blocks.DARK_OAK_PLANKS);
            for (int z : new int[] {-3, 3}) s.box(x0, DECK + 4, z, x1, DECK + 4, z, Sculpt.slab(Blocks.DARK_OAK_SLAB, false));
            if (kind == 'C' || kind == 'K') for (int x = x0 + 1; x <= x1 - 1; x += 2) for (int z : new int[] {-2, 2}) s.set(x, DECK + 2, z, Blocks.GLASS_PANE);
            if (kind == 'K') s.box(x0 + 3, DECK + 5, -1, x1 - 3, DECK + 6, 1, Blocks.MANGROVE_PLANKS);
            if (kind == 'B' || kind == 'X') s.box(x0 + 3, DECK + 1, 2, x0 + 6, DECK + 3, 2, kind == 'B' ? Blocks.SPRUCE_TRAPDOOR : Blocks.DARK_OAK_PLANKS);
            // Ends you can walk through, car to car.
            for (int x : new int[] {x0, x1}) s.clear(x, DECK + 1, 0, x, DECK + 2, 0);
        }
    }

    private static void engine(Sculpt s) {
        int front = ENGINE_FRONT, back = front - ENGINE + 1;
        for (int x = back + 1; x <= front - 1; x++) if ((front - x) % 4 < 2) for (int z : new int[] {-1, 1}) s.set(x, DECK - 1, z, Blocks.POLISHED_BLACKSTONE_WALL);
        s.box(back, DECK, -2, front, DECK, 2, Blocks.POLISHED_BLACKSTONE);
        s.fill(Sdf.capsule(new Vec3(back + 5, DECK + 3, 0.5), new Vec3(front - 0.5, DECK + 3, 0.5), 2.3), Mix.of(Blocks.BLACK_CONCRETE));
        s.box(front - 2, DECK + 5, 0, front - 2, DECK + 8, 0, Blocks.POLISHED_BLACKSTONE_WALL);
        s.box(front - 3, DECK + 9, -1, front - 1, DECK + 9, 1, Blocks.POLISHED_BLACKSTONE);
        s.set(front - 6, DECK + 6, 0, Blocks.GOLD_BLOCK);
        // The cab.
        s.box(back, DECK + 1, -2, back + 4, DECK + 5, 2, Blocks.MANGROVE_PLANKS);
        s.clear(back + 1, DECK + 1, -1, back + 3, DECK + 4, 1);
        s.clear(back, DECK + 1, 0, back, DECK + 3, 0);
        for (int z : new int[] {-2, 2}) s.box(back + 1, DECK + 3, z, back + 3, DECK + 3, z, Blocks.AIR);
        s.box(back - 1, DECK + 6, -3, back + 5, DECK + 6, 3, Sculpt.slab(Blocks.DARK_OAK_SLAB, false));
        // The plough on its nose, and a lamp.
        for (int k = 0; k < 3; k++) s.box(front + 1 + k, DECK - 1, -2 + k, front + 1 + k, DECK - k / 2, 2 - k, Blocks.IRON_BARS);
        s.set(front, DECK + 3, 0, Blocks.SEA_LANTERN);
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
