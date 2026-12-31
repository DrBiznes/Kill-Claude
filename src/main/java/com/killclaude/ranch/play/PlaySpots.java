package com.killclaude.ranch.play;

import com.killclaude.ranch.Building;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/**
 * Where one stands, bounces, sits and jumps off on the play things (docs/RANCH.md §4, §9), for whoever plays there. In level coordinates:
 * {@code HubLayout.LAND.world(...)} makes them places in the hub. What a play thing doesn't have at a level is an empty list.
 *
 * <p>The painters build to these numbers and a test holds them to it: each place has room for a Subagent and, but for {@link Place#FLOAT},
 * {@link Place#BOUNCE} and the slide, something under its feet.
 */
public final class PlaySpots {
    private PlaySpots() {}

    /**
     * @param feet where the feet are
     * @param yaw  where one looks there, as an entity's: 0 is south, 90 west, 180 north, -90 east
     */
    public record Spot(Vec3 feet, float yaw) {}

    public enum Place {
        /** Where one waits for a turn, the first in the row first. On the ground, outside of what is built. */
        QUEUE,
        /** Where one stands and looks on. On the ground, outside of what is built. */
        WATCH,
        /** The lower and the upper end of each ladder, by turns: foot, top, foot, top. */
        CLIMB,

        /** The middle of each mat, while one stands on it. Straight up from there it is free: 5 blocks at level 1 and 2, everything at 3. */
        BOUNCE,
        /** The ends of the springboards (trampoline 3) and of the diving boards (pool 3), the lower one first. A step forwards is a fall onto the mat or into the water. */
        EDGE,

        /** Where two fight. */
        FIGHTER,
        /** The four corners of the ring, one after the other round it. */
        CORNER,
        REFEREE,
        /** Seats on the benches beside the stage, facing the ring (level 3). The rows behind are full of straw heads. */
        CROWD,

        /** In the water, with the feet so far under that the head is out. */
        FLOAT,
        /** One spot each: where one sits down at the top of the slide, and where one is let go over the water. {@link PlaySpots#slide} is the way between. */
        SLIDE_TOP, SLIDE_BOTTOM,

        /** Where one waits for the train and gets on. */
        PLATFORM,
        /** The mouths of the tunnels (level 3), in and out by turns, on the rails and looking the way the train goes. */
        TUNNEL
    }

    private static final double X = HubRanch.MIDDLE.x - 0.5, F = HubRanch.MIDDLE.y, Z = HubRanch.MIDDLE.z - 0.5;
    private static final float SOUTH = 0, WEST = 90, NORTH = 180, EAST = -90;

    /** How high the mats of the trampolines are, and the floor of the ring from level 2 on, and the boards: over the ground. */
    public static final double MAT = 1.0625, RING = 1, LOW_SPRINGBOARD = 5, HIGH_SPRINGBOARD = 10, LOW_BOARD = 6, HIGH_BOARD = 12, SLIDE = 5;
    /** The water's surface, from the ground: in the tub of level 1, and in the pool. The pool is three blocks deep. */
    public static final double TUB = 0.89, WATER = -0.11;

    /** @param x east of the corner of the meadow's middle block, y over the ground, z south */
    private static Spot spot(double x, double y, double z, float yaw) {
        return new Spot(new Vec3(X + x, F + y, Z + z), yaw);
    }

    private static List<Spot> row(int count, double x, double y, double z, double dx, double dz, float yaw) {
        List<Spot> out = new ArrayList<>();
        for (int i = 0; i < count; i++) out.add(spot(x + i * dx, y, z + i * dz, yaw));
        return out;
    }

    /** Everything of that kind which this building has at that level. Not for the train's seats: {@link #seat}. */
    public static List<Spot> of(Building building, int level, Place place) {
        if (level < 1) return List.of();
        return switch (building) {
            case TRAMPOLINE -> trampoline(level, place);
            case SPARRING_STAGE -> stage(level, place);
            case SWIMMING_POOL -> pool(level, place);
            case RAILWAY -> railway(level, place);
            default -> List.of();
        };
    }

    private static List<Spot> trampoline(int level, Place place) {
        return switch (place) {
            case QUEUE -> row(5, level == 3 ? -9 : -7, 0, -6.2, 1.2, 0, NORTH);
            case WATCH -> List.of(spot(-2.9, 0, -5, 150), spot(-1.4, 0, -6.5, 120), spot(-1.3, 0, -10, WEST), spot(-1.3, 0, -12.5, WEST));
            case BOUNCE -> switch (level) {
                case 1 -> List.of(spot(-7, MAT, -10.5, SOUTH));
                case 2 -> List.of(spot(-10, MAT, -10.5, SOUTH), spot(-7, MAT, -10.5, SOUTH), spot(-4, MAT, -10.5, SOUTH));
                default -> List.of(spot(-6.6, MAT, -11.5, SOUTH), spot(-4.4, MAT, -9.5, SOUTH));
            };
            case CLIMB -> level < 3 ? List.of() : List.of(spot(-10.5, 0, -7.5, NORTH), spot(-10.5, HIGH_SPRINGBOARD, -7.5, NORTH));
            case EDGE -> level < 3 ? List.of() : List.of(spot(-7.6, LOW_SPRINGBOARD, -9.5, EAST), spot(-7.6, HIGH_SPRINGBOARD, -11.5, EAST));
            default -> List.of();
        };
    }

    private static List<Spot> stage(int level, Place place) {
        double floor = level == 1 ? 0.0625 : RING;
        return switch (place) {
            case FIGHTER -> List.of(spot(4.3, floor, -9.5, EAST), spot(6.7, floor, -9.5, WEST));
            case REFEREE -> List.of(spot(5.5, floor, -11.4, SOUTH));
            case CORNER -> List.of(spot(3, floor, -12, -45), spot(8, floor, -12, 45), spot(8, floor, -7, 135), spot(3, floor, -7, -135));
            case CROWD -> {
                List<Spot> out = new ArrayList<>();
                if (level >= 3) for (int i = 0; i < 5; i++) {
                    out.add(spot(1.5, 0.5, -12 + i * 1.25, EAST));
                    out.add(spot(9.5, 0.5, -12 + i * 1.25, WEST));
                }
                yield out;
            }
            case WATCH -> row(7, 2, 0, -3.4, 1.15, 0, NORTH);
            case QUEUE -> row(3, -0.8, 0, -4.4, -0.2, -1.2, EAST);
            default -> List.of();
        };
    }

    private static List<Spot> pool(int level, Place place) {
        if (level == 1) return switch (place) {
            case FLOAT -> List.of(spot(-10.3, TUB - 0.45, 7.8, -60), spot(-8.7, TUB - 0.45, 9.2, 120));
            case QUEUE -> row(3, -9.5, 0, 3.2, -1.2, 0, SOUTH);
            case WATCH -> List.of(spot(-13, 0, 6, -60), spot(-13, 0, 10, -120), spot(-6.4, 0, 11.5, 130), spot(-7, 0, 5, 60));
            default -> List.of();
        };
        return switch (place) {
            case FLOAT -> List.of(spot(-10.4, WATER - 0.45, 7.2, -60), spot(-7.2, WATER - 0.45, 6.6, 90), spot(-10.6, WATER - 0.45, 9.8, -120), spot(-7, WATER - 0.45, 9.4, 100));
            case SLIDE_TOP -> List.of(spot(-12.5, SLIDE, 11.4, NORTH));
            case SLIDE_BOTTOM -> List.of(spot(-10.6, 0.45, 5.6, EAST));
            case CLIMB -> level == 2 ? List.of(spot(-11.5, 0, 12.5, WEST), spot(-11.5, SLIDE, 12.5, WEST))
                    : List.of(spot(-11.5, 0, 12.5, WEST), spot(-11.5, SLIDE, 12.5, WEST), spot(-5.5, 0, 12.5, WEST), spot(-5.5, HIGH_BOARD, 12.5, WEST));
            case EDGE -> level == 2 ? List.of() : List.of(spot(-9.5, LOW_BOARD, 9.3, NORTH), spot(-7.5, HIGH_BOARD, 9.3, NORTH));
            case QUEUE -> row(4, -11.5, 0, 13.6, 1.2, 0, WEST);
            case WATCH -> row(5, -12.5, 0, 3.2, 1.3, 0, SOUTH);
            default -> List.of();
        };
    }

    private static List<Spot> railway(int level, Place place) {
        return switch (place) {
            // At level 3 it is a real platform, half a block high.
            case PLATFORM -> level == 1 ? row(4, -6.5, 0, 14.2, 1.3, 0, SOUTH) : level == 2 ? row(7, -4.5, 0, 19.4, 1.5, 0, SOUTH) : row(7, -4.5, 0.5, 19.4, 1.5, 0, SOUTH);
            case WATCH -> level == 1 ? List.of(spot(-3, 0, 17.5, SOUTH), spot(3, 0, 17.5, SOUTH)) : List.of(spot(12, 0, 6, EAST), spot(12, 0, -6, EAST), spot(-17, 0, -8, 45), spot(-17, 0, 8, 135));
            case TUNNEL -> {
                List<Spot> out = new ArrayList<>();
                if (level >= 3) for (double[] end : TUNNELS) {
                    RailLine line = RailLine.of(level);
                    Vec3 at = line.at(end[0]), way = line.at(end[0] + 0.5).subtract(at);
                    out.add(new Spot(at, (float) Math.toDegrees(Math.atan2(-way.x, way.z))));
                }
                yield out;
            }
            default -> List.of();
        };
    }

    /** How far along the line, from where the engine stops, each tunnel begins and ends: one in the south-west, one in the north-west. */
    static final double[][] TUNNELS = {{10}, {19}, {42.5}, {51.5}};

    // ---- The slide ---------------------------------------------------------------------------------

    private static final double[][] CHUTE = {{-12.5, 5, 11.4}, {-12.5, 4.9, 10.6}, {-12.5, 1.6, 6.9}, {-12.3, 1.15, 6.1}, {-11.7, 0.8, 5.7}, {-10.6, 0.45, 5.6}};

    /** The way down the slide, of level 2 on: 0 is its top, 1 its lower end. */
    public static Vec3 slide(double share) {
        double all = 0;
        for (int i = 1; i < CHUTE.length; i++) all += point(i).distanceTo(point(i - 1));
        double left = Math.clamp(share, 0, 1) * all;
        for (int i = 1; i < CHUTE.length; i++) {
            double step = point(i).distanceTo(point(i - 1));
            if (left <= step) return point(i - 1).lerp(point(i), left / step);
            left -= step;
        }
        return point(CHUTE.length - 1);
    }

    private static Vec3 point(int i) {
        return new Vec3(X + CHUTE[i][0], F + CHUTE[i][1], Z + CHUTE[i][2]);
    }

    // ---- The train ---------------------------------------------------------------------------------

    /** How high one sits over the rails. */
    private static final double SEAT = 0.4;

    /** How many can sit on the train: two in the cart of level 1, and later one in the engine's cab and two in each car. People are put in from the last seat on, so pets take the first. */
    public static int seats(int level) {
        RailLine line = RailLine.of(level);
        return line == null ? 0 : level == 1 ? 2 : 1 + 2 * (line.cars() - 1);
    }

    /** Which car that seat is in, 0 is the first. */
    public static int carOf(int level, int seat) {
        return level == 1 ? 0 : (seat + 1) / 2;
    }

    /**
     * Where that seat is now, on either side. The same for everybody.
     *
     * @param seat 0 is the driver's
     * @param time {@code Level.getGameTime}, and on a client plus the partial tick: a pet that is put there each frame sits still in its car
     */
    public static Spot seat(int level, int seat, double time) {
        int number = carOf(level, seat);
        RailLine.Car car = RailLine.of(level).car(number, time);
        // The driver stands at the back of the engine; in a car one sits before the other.
        double ahead = level > 1 && seat == 0 ? -0.35 : (level == 1 ? seat == 0 : seat % 2 == 1) ? 0.32 : -0.38;
        double yaw = Math.toRadians(car.yaw());
        return new Spot(car.feet().add(-Math.sin(yaw) * ahead, SEAT, Math.cos(yaw) * ahead), car.yaw());
    }
}
