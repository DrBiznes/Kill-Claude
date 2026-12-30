package com.killclaude.rooms.content.frontier;

import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import java.util.List;

/**
 * What stands out of the open ground, in the way of Arches: fins (thin walls of red rock) with arches a horse fits under, the Eye,
 * the Spires and the Hat. All of it is shape, laid over the land once that is blocks.
 */
public final class Rocks {
    private Rocks() {}

    /**
     * An arch through a fin.
     *
     * @param at   blocks along the fin from its first end
     * @param half half its width on the ground
     * @param high of the opening, over the ground
     */
    record Arch(double at, double half, double high) {}

    /**
     * A thin wall of rock from (ax, az) to (bx, bz), highest in the middle.
     *
     * @param thick at the foot. It is about half that at the crest
     * @param round how square its outline is: 1.6 falls away early, 3.2 stays high and drops at the ends
     */
    public record Fin(String id, double ax, double az, double bx, double bz, double high, double thick, double round, List<Arch> arches) {
        double length() {
            return Math.hypot(bx - ax, bz - az);
        }

        /** The middle of an arch, on the ground. */
        public double[] under(int arch) {
            double t = arches.get(arch).at / length();
            return new double[] {ax + (bx - ax) * t, az + (bz - az) * t};
        }

        Sdf shape(long seed) {
            double len = length(), ux = (bx - ax) / len, uz = (bz - az) / len, pad = thick + 3;
            double[] bounds = {Math.min(ax, bx) - pad, Frontier.FLOOR - 6, Math.min(az, bz) - pad, Math.max(ax, bx) + pad, Frontier.FLOOR + high + 3, Math.max(az, bz) + pad};
            return Sdf.of(bounds, (x, y, z) -> {
                double along = (x - ax) * ux + (z - az) * uz, across = -(x - ax) * uz + (z - az) * ux, up = y - Frontier.FLOOR;
                double k = Math.min(1, Math.abs(along * 2 / len - 1));
                double crest = high * Math.pow(1 - Math.pow(k, round), 1 / round) * (0.86 + 0.14 * Noise.at(seed, along / 11.0, 0, 3));
                for (Arch arch : arches) {
                    if (up >= 0.5 && Math.pow(Math.abs(along - arch.at) / arch.half, 2.4) + Math.pow(Math.max(0, up - 0.5) / arch.high, 2.4) < 1) return 1;
                }
                double half = thick / 2 * (1.3 - 0.75 * Math.max(0, Math.min(1, up / high))) + (Noise.at(seed + 1, x / 6.0, y / 9.0, z / 6.0) - 0.5) * 1.3;
                return Math.max(Math.abs(across) - half, up - crest);
            });
        }
    }

    private static Fin fin(String id, double ax, double az, double bx, double bz, double high, double thick, Arch... arches) {
        return new Fin(id, ax, az, bx, bz, high, thick, 2.2, List.of(arches));
    }

    /** The great arch, with the railway through it: 64 high and 7 thick, its opening 48 wide and 46 high. */
    static final Fin EYE = new Fin("eye", -112, -44, -112, 34, 64, 8, 3.4, List.of(new Arch(39, 24, 46)));

    /** The camp's two, which stand end on to the stage stop and frame the Eye from there. */
    static final Fin CAMP_EAST = fin("camp_east", -48, 51, -72, 14, 46, 6, new Arch(21, 5, 9)), CAMP_WEST = fin("camp_west", -72, 66, -96, 29, 52, 6, new Arch(24, 5.5, 10));

    /** The Windows: five in a row, an arch in each, never two in line. A slalom on a horse. */
    public static final List<Fin> WINDOWS = List.of(
            fin("window_1", 102, 140, 102, 196, 44, 6, new Arch(15, 5, 9)),
            fin("window_2", 124, 138, 124, 198, 56, 6.5, new Arch(41, 5, 10)),
            fin("window_3", 146, 142, 146, 196, 40, 6, new Arch(19, 5.5, 9)),
            fin("window_4", 168, 138, 168, 198, 52, 6.5, new Arch(44, 5, 10)),
            fin("window_5", 190, 142, 190, 196, 46, 6, new Arch(25, 6, 11)));

    /** The rest of the country: each one a different ride past, or under. */
    static final List<Fin> LONERS = List.of(
            fin("west_wall", -176, 92, -150, 152, 50, 6.5, new Arch(34, 6, 11)),
            fin("south_west", -62, 186, -108, 196, 38, 6, new Arch(22, 5, 9)),
            fin("north_east", 92, -38, 132, -72, 56, 7, new Arch(28, 6.5, 12)),
            fin("far_west", -196, 96, -204, 30, 44, 6),
            fin("east_gate", 62, -58, 84, -90, 42, 6, new Arch(18, 5, 9)));

    static List<Fin> fins() {
        java.util.ArrayList<Fin> all = new java.util.ArrayList<>(List.of(EYE, CAMP_EAST, CAMP_WEST));
        all.addAll(WINDOWS);
        all.addAll(LONERS);
        return all;
    }

    /** {x, z, height, radius at the foot}. */
    static final double[][] SPIRES = {{172, -70, 62, 5.5}, {186, -64, 48, 4.5}, {178, -48, 70, 6}, {193, -51, 40, 4}};

    /** A balanced rock on a thin neck, south of the ranch. */
    static final int HAT_X = 111, HAT_Z = 129;

    static void build(Sculpt s) {
        long seed = 0xF100;
        for (Fin fin : fins()) s.fill(fin.shape(seed += 7), Mesa.ROCK);
        for (double[] spire : SPIRES) {
            long salt = seed += 7;
            s.fill(Sdf.lathe(spire[0] + 0.5, spire[1] + 0.5, spire[3] + 2, Frontier.FLOOR - 4, Frontier.FLOOR + spire[2], y -> {
                double up = (y - Frontier.FLOOR) / spire[2];
                // Hard beds stick out as collars on the way up.
                return spire[3] * (1 - 0.72 * Math.max(0, up)) + (Noise.at(salt, 1, y / 5.0, 2) - 0.4) * 1.6;
            }), Mesa.ROCK);
        }
        hat(s);
    }

    private static void hat(Sculpt s) {
        int y = Frontier.FLOOR;
        s.fill(Sdf.lathe(HAT_X + 0.5, HAT_Z + 0.5, 4, y - 2, y + 10, h -> 1.5 + Math.pow(Math.abs(h - y - 5) / 5.5, 2) * 1.6), Mesa.ROCK);
        s.fill(Sdf.ellipsoid(HAT_X + 0.5, y + 14, HAT_Z + 0.5, 5.6, 4.4, 5.2).rough(0xF1A7, 5, 0.8), Mesa.ROCK);
    }
}
