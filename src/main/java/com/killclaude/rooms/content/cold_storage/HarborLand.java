package com.killclaude.rooms.content.cold_storage;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Land.Lobe;
import com.killclaude.rooms.sculpt.Noise;

/**
 * The ground of the harbor town (docs/layers/cold_storage/README.md §2): a frozen round harbor that opens to the sea in the north,
 * a town that climbs away from it in the south, a headland with a lighthouse in the east, and wooded hills behind all of it.
 */
final class HarborLand {
    private HarborLand() {}

    /** Where the harbor ends, the height of the quay, and where the headland is and how high. */
    static final int HARBOR = 76, QUAY = 62, HEAD_X = 110, HEAD_Z = -44, HEAD_TOP = 104;
    /** Beyond this the sea in the north is open. */
    static final int ICE_ENDS = 122;

    static final double[][] MAIN = {{0, 132, 76}, {0, 124, 76}, {0, 90, 64}, {0, 82, 62}, {0, 70, 62}};
    static final double[][] FRONT = arc(86, -98, 98, 62);
    static final double[][] HIGH = arc(113, -62, 62, 71);
    static final double[][] WEST_LANE = {{-62, 60, 62}, {-80, 56, 64}, {-94, 56, 66}};
    static final double[][] EAST_LANE = {{57, 64, 62}, {76, 66, 64}, {94, 66, 66}};
    static final double[][] HOTEL_LANE = {{-85, -12, 62}, {-78, -24, 64}, {-75, -34, 66}};
    static final double[][] HILL = {{85, 0, 62}, {100, 4, 68}, {120, -8, 77}, {134, -30, 86}, {130, -56, 94}, {114, -66, 100}, {106, -56, 104}};
    /** The slide, from the lighthouse down round the headland and out onto the harbor. */
    static final double[][] SLIDE = {{100, -46, 103}, {92, -56, 100}, {96, -72, 96}, {112, -80, 92}, {130, -74, 88}, {142, -56, 84}, {141, -34, 80}, {128, -18, 76}, {110, -16, 73}, {94, -24, 70}, {84, -38, 67}, {76, -50, 64}, {66, -50, 61}, {54, -38, 60}};

    private static double[][] arc(double r, double from, double to, double y) {
        int n = 24;
        double[][] out = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            double a = Math.toRadians(from + (to - from) * i / n);
            out[i] = new double[] {Math.sin(a) * r, Math.cos(a) * r, y};
        }
        return out;
    }

    static Land shape() {
        Land land = new Land(ColdStorage.HALF, ColdStorage.UNDER, 0xC01DL);
        land.terrace(ColdStorage.LAKE, 9, 0, new Lobe(-ColdStorage.HALF, 0, ColdStorage.HALF, 0, ColdStorage.HALF * 2));
        land.reshape((x, z, h) -> {
            double r = Math.hypot(x, z), rw = r + (Noise.fbm(0xC01D + 11, x / 30.0, z / 30.0, 3) - 0.5) * 7;
            // 0 in the open north, 1 where there is land.
            double west = Noise.step(-58, -84, x + (Noise.fbm(77, z / 20.0, x / 40.0, 2) - 0.5) * 16), east = Noise.step(60, 82, x), south = Noise.step(-40, 0, z);
            double shore = Math.max(south, z < 0 ? Math.max(west, east) : 1);
            double town = rw < HARBOR ? ColdStorage.LAKE : Math.min(QUAY, ColdStorage.LAKE + (rw - HARBOR) * 0.8) + 14 * Math.pow(Noise.step(92, 134, rw), 1.0);
            double hills = (11 * Noise.step(128, 146, rw) + 13 * Noise.step(143, 149, rw)) * (0.8 + 0.5 * Noise.fbm(0xC01D + 37, x / 26.0, z / 26.0, 3)) + (Noise.fbm(0xC01D + 23, x / 14.0, z / 14.0, 2) - 0.5) * 3 * Noise.step(94, 110, rw);
            double height = Noise.lerp(shore, ColdStorage.LAKE, town + hills);
            double hx = x - HEAD_X, hz = z - HEAD_Z, d = Math.hypot(hx, hz * 0.92) + (Noise.fbm(31, x / 16.0, z / 16.0, 3) - 0.5) * 9;
            double head = ColdStorage.LAKE + (HEAD_TOP - ColdStorage.LAKE) * Math.pow(Noise.step(56, 6, d), 0.85);
            height = Math.max(height, head);
            // Open water in the north, with a torn edge.
            if (z < 0 && height < ColdStorage.LAKE + 1 && rw > ICE_ENDS) height = ColdStorage.LAKE - 5;
            return height;
        });
        land.roads();
        land.road(4.2, 6, MAIN);
        land.road(3.6, 5, FRONT);
        land.road(3, 5, HIGH);
        for (double[][] lane : new double[][][] {WEST_LANE, EAST_LANE, HOTEL_LANE, HILL}) land.road(2.4, 5, lane);
        land.road(3.6, 4, SLIDE);
        for (Plot p : ColdStorage.PLOTS) land.plot(p.x(), p.z(), p.radius(), p.y(), p.radius() < 7 ? 3 : 6);
        land.plot(0, 0, ColdStorage.ARENA_EDGE, ColdStorage.LAKE, 2);
        land.reshape((x, z, h) -> x >= -44 && x <= 44 && z >= -74 && z <= -46 ? ColdStorage.LAKE : h);
        return land.settle();
    }
}
