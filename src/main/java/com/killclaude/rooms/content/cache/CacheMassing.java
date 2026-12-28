package com.killclaude.rooms.content.cache;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.CachePalette;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stand-in massing at the right size and place for The Cache (docs/layers/cache/README.md §2, §4, §5).
 * Built only when {@code !bare}; each piece is replaced as its real branch or landmark arrives.
 */
final class CacheMassing {
    private CacheMassing() {}

    static void build(Sculpt s, Land land, boolean openRoof) {
        giantChest(s, openRoof);
        hangingWreck(s, openRoof);
        pumpTower(s);
        divingBell(s, openRoof);
        grottoAnchor(s);
        flora(s, land);
    }

    /**
     * Giant chest on the central mound at (0, 0): 66x62 outside (x -33..33, z -31..31), y 49..72,
     * dark oak planks with gold trim, 3 keyholes on the south lock, arched lid on 4 chains up to the
     * skylight rim, and an open flat dark-oak arena (radius 26) inside at y=48.
     */
    private static void giantChest(Sculpt s, boolean openRoof) {
        int y0 = Cache.MOUND + 1; // 49
        int y1 = Cache.MOUND + 24; // 72
        int hx = 33, hz = 31;

        // Flat dark-oak arena floor inside (radius 26 at y=48, no gold on fight floor).
        for (int x = -hx; x <= hx; x++) {
            for (int z = -hz; z <= hz; z++) {
                double d = Math.hypot(x, z);
                if (d <= 26.5) s.set(x, Cache.MOUND, z, Blocks.DARK_OAK_PLANKS);
                else s.set(x, Cache.MOUND, z, Blocks.DARK_OAK_PLANKS);
            }
        }

        // Chest box walls (3 blocks thick), hollow inside.
        for (int y = y0; y <= y1; y++) {
            for (int x = -hx; x <= hx; x++) {
                for (int z = -hz; z <= hz; z++) {
                    boolean shell = Math.abs(x) >= hx - 2 || Math.abs(z) >= hz - 2;
                    if (!shell) {
                        s.set(x, y, z, Sculpt.AIR);
                        continue;
                    }
                    boolean edgeY = y <= y0 + 2 || y >= y1 - 2;
                    boolean corner = Math.abs(x) >= hx - 4 && Math.abs(z) >= hz - 4;
                    boolean rib = Math.abs(x) <= 2 || Math.abs(Math.abs(x) - 16) <= 1;
                    boolean band = (edgeY || corner || rib) && (Math.abs(x) == hx || Math.abs(z) == hz);
                    if (band) s.set(x, y, z, CachePalette.CHEST_GOLD);
                    else s.set(x, y, z, CachePalette.CHEST_WOOD);
                }
            }
        }

        // South lock plate at z = 32 with 3 dark keyholes (one per wool).
        int lockZ = hz + 1; // 32 (leaves z = 34 completely clear!)
        s.box(-9, y0 + 7, lockZ, 9, y1 - 4, lockZ, CachePalette.CHEST_GOLD);
        for (int kx : new int[] {-5, 0, 5}) {
            // Keyhole: wider circle top, narrow slot below.
            s.box(kx - 1, y0 + 13, lockZ, kx + 1, y0 + 15, lockZ, Blocks.DEEPSLATE_BRICKS);
            s.box(kx, y0 + 10, lockZ, kx, y0 + 12, lockZ, Blocks.DEEPSLATE_BRICKS);
        }

        // Arched chest lid (y = 73..86) with gold ribs, slightly ajar on the south face.
        int lidBase = y1 + 1;
        for (int x = -hx; x <= hx; x++) {
            for (int z = -hz; z <= hz; z++) {
                double normZ = z / (double) hz;
                int arch = (int) Math.round(13.0 * Math.sqrt(Math.max(0.0, 1.0 - normZ * normZ * 0.85)));
                int topY = lidBase + arch;
                boolean endCap = Math.abs(x) >= hx - 2;
                boolean goldBand = Math.abs(x) >= hx - 4 || Math.abs(x) <= 2 || Math.abs(Math.abs(x) - 16) <= 1 || Math.abs(z) >= hz - 2;
                if (endCap) {
                    for (int y = lidBase; y <= topY; y++) {
                        s.set(x, y, z, (goldBand || y >= topY - 1) ? CachePalette.CHEST_GOLD : CachePalette.CHEST_WOOD);
                    }
                } else {
                    for (int y = Math.max(lidBase, topY - 2); y <= topY; y++) {
                        s.set(x, y, z, goldBand ? CachePalette.CHEST_GOLD : CachePalette.CHEST_WOOD);
                    }
                }
            }
        }

        // Warm interior lanterns high up inside the chest so the arena is lit.
        for (int lx : new int[] {-16, 0, 16}) {
            for (int lz : new int[] {-16, 0, 16}) {
                s.set(lx, y1 - 1, lz, Blocks.OCHRE_FROGLIGHT);
            }
        }

        // 4 heavy chains from lid corners up to the skylight rim.
        int[][] chains = {{-30, -28}, {30, -28}, {-30, 28}, {30, 28}};
        for (int[] c : chains) {
            int topY = openRoof ? Cache.OPEN_ROOF_Y : Cache.ceilingY(c[0], c[1]) + 1;
            heavyChain(s, c[0], lidBase + 8, c[1], topY);
        }
    }

    /**
     * Hanging shipwreck over wide_spot (x -118..-59, z -52..-14, y 54..74) on 4 chains up to the ceiling.
     * Sand underneath (y=44) stays completely clear.
     */
    private static void hangingWreck(Sculpt s, boolean openRoof) {
        double cx = -88.5, cz = -33.0;
        double halfLen = 29.5, halfBeam = 19.0;
        int keelY = 54, deckY = 68, railY = 74;

        for (int x = -118; x <= -59; x++) {
            // Bow points east (+x, tapers sharper), stern is west (-x, wider).
            double nx = (x - cx) / halfLen; // -1 stern .. +1 bow
            double taper = nx > 0 ? Math.pow(1.0 - nx, 0.65) : Math.pow(1.0 + nx * 0.45, 0.5);
            double maxZ = halfBeam * taper;
            for (int y = keelY; y <= railY; y++) {
                double ny = (y - keelY) / (double) (deckY - keelY); // 0 keel .. 1 deck
                double widthAtY = ny >= 1.0 ? maxZ : maxZ * Math.sqrt(Math.max(0.05, ny));
                int sheer = (int) Math.round(nx * nx * 3.0);
                int zSpan = (int) Math.ceil(widthAtY);
                for (int dz = -zSpan; dz <= zSpan; dz++) {
                    int z = (int) Math.round(cz) + dz;
                    double adz = Math.abs(dz);
                    boolean hull = adz >= widthAtY - 1.8 && adz <= widthAtY + 0.5 && y <= railY + sheer;
                    boolean deck = y == deckY + sheer / 2 && adz < widthAtY - 1.0;
                    boolean keel = y <= keelY + 1 && adz <= 1.5;
                    if (hull || keel) {
                        // Portholes along the south-facing side of the hull.
                        boolean porthole = dz > 0 && y == deckY - 4 && Math.floorMod(x, 7) == 0;
                        // Occasional broken planks for shipwreck silhouette.
                        boolean gap = y > deckY + 1 && Noise.at(401, x / 5.0, y / 4.0, z / 5.0) > 0.72;
                        if (gap) continue;
                        if (porthole) s.set(x, y, z, Blocks.OCHRE_FROGLIGHT);
                        else s.set(x, y, z, (y == railY + sheer || keel) ? Blocks.DARK_OAK_LOG : Blocks.DARK_OAK_PLANKS);
                    } else if (deck) {
                        s.set(x, y, z, Blocks.SPRUCE_PLANKS);
                    }
                }
            }
        }

        // Two masts with tattered white wool sails.
        for (int mx : new int[] {-102, -78}) {
            int mastTop = openRoof ? Math.min(Cache.OPEN_ROOF_Y - 2, 92) : 92;
            s.box(mx, deckY, -33, mx, mastTop, -33, Blocks.DARK_OAK_LOG);
            s.box(mx, deckY + 14, -41, mx, deckY + 14, -25, Blocks.DARK_OAK_LOG);
            for (int sy = deckY + 6; sy <= deckY + 18; sy++) {
                for (int sz = -40; sz <= -26; sz++) {
                    if (Noise.at(409, mx, sy / 4.0, sz / 4.0) < 0.65) s.set(mx + 1, sy, sz, Blocks.WHITE_WOOL);
                }
            }
        }

        // 4 chains suspending the hull from the cavern ceiling.
        int[][] chains = {{-110, -44}, {-110, -22}, {-68, -42}, {-68, -24}};
        for (int[] c : chains) {
            int topY = openRoof ? Cache.OPEN_ROOF_Y : Cache.ceilingY(c[0], c[1]) + 1;
            heavyChain(s, c[0], railY, c[1], topY);
        }
    }

    /**
     * Copper pump house stand-in on tall_spot (98, 46, -14): wider stepped stone/copper foot,
     * riveted copper shaft, 4 big flanged pipes arching down into the sand, an external spoked
     * flywheel on the SW flank facing the cavern center, and a pitched conical copper roof with
     * overhanging eaves and a glowing lantern cupola.
     */
    private static void pumpTower(Sculpt s) {
        int cx = 98, cy = Cache.DOOR_FLOOR + 1, cz = -14; // cy = 47
        int shaftR = 14; // The Pump House is 12.2 inside (PumpHouse), and the rest is wall.
        int eaveY = cy + 41; // 88
        int roofTop = eaveY + 14; // 102

        // 1. Wider stepped foot (y = 47..53, radius 16 -> 14.5 -> 13) with stone brick base and copper trim.
        for (int y = cy; y <= cy + 6; y++) {
            double ry = y <= cy + 2 ? 17.0 : y <= cy + 4 ? 15.8 : 14.8;
            boolean trim = y == cy + 2 || y == cy + 4 || y == cy + 6;
            int span = (int) Math.ceil(ry) + 1;
            for (int dx = -span; dx <= span; dx++) {
                for (int dz = -span; dz <= span; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > ry + (trim ? 0.5 : 0.0) || d < shaftR - 2.2) continue;
                    int x = cx + dx, z = cz + dz;
                    if (trim) {
                        s.set(x, y, z, Blocks.WAXED_CUT_COPPER);
                    } else if (y <= cy + 2) {
                        s.set(x, y, z, (dx + dz) % 4 == 0 ? Blocks.DEEPSLATE_BRICKS : Blocks.STONE_BRICKS);
                    } else {
                        s.set(x, y, z, Blocks.STONE_BRICKS);
                    }
                }
            }
        }

        // 2. Main riveted copper tower shaft (y = 54..88, radius 12) with portholes and horizontal bands.
        for (int y = cy + 7; y <= eaveY; y++) {
            boolean band = y == cy + 16 || y == cy + 26 || y == cy + 36 || y == eaveY;
            int span = shaftR + 2;
            for (int dx = -span; dx <= span; dx++) {
                for (int dz = -span; dz <= span; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > shaftR + (band ? 0.8 : 0.0) || d < shaftR - 2.2) continue;
                    int x = cx + dx, z = cz + dz;
                    double angle = Math.atan2(dz, dx);
                    double sector = Math.abs(((angle + Math.PI) % (Math.PI / 3)) - Math.PI / 6);
                    boolean porthole = y < eaveY - 2 && Math.abs((y - cy - 11) % 10) <= 1 && sector < 0.14;
                    if (porthole) {
                        s.set(x, y, z, Blocks.OCHRE_FROGLIGHT);
                    } else if (band) {
                        s.set(x, y, z, Blocks.WAXED_CUT_COPPER);
                    } else {
                        double weather = Noise.at(420, x / 6.0, y / 8.0, z / 6.0);
                        s.set(x, y, z, weather > 0.72
                                ? Blocks.WAXED_EXPOSED_COPPER
                                : CachePalette.COPPER.at(x, y, z, s.seed, s.depth).getBlock());
                    }
                }
            }
        }

        // 3. Pitched conical copper roof with overhanging eaves (y = 88..102) and lantern cupola (y = 102..113).
        // Under-eave corbel ring at eaveY - 1.
        for (int dx = -15; dx <= 15; dx++) {
            for (int dz = -15; dz <= 15; dz++) {
                double d = Math.hypot(dx, dz);
                if (d >= shaftR && d <= 14.2) {
                    double a = Math.atan2(dz, dx);
                    int seg = Math.floorMod((int) Math.round(a / (Math.PI / 8)), 2);
                    if (seg == 0) s.set(cx + dx, eaveY - 1, cz + dz, Blocks.DEEPSLATE_BRICKS);
                }
            }
        }
        // Overhanging eave skirt + conical pitched copper roof.
        for (int y = eaveY; y <= roofTop; y++) {
            double t = (y - eaveY) / (double) (roofTop - eaveY); // 0 at eaves .. 1 at cupola base
            double ry = y == eaveY ? 16.6 : 16.0 * (1.0 - t) + 4.2 * t;
            int span = (int) Math.ceil(ry) + 1;
            for (int dx = -span; dx <= span; dx++) {
                for (int dz = -span; dz <= span; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > ry || d < Math.max(0.0, ry - 2.2)) continue;
                    int x = cx + dx, z = cz + dz;
                    double angle = Math.atan2(dz, dx);
                    double rib = Math.abs(((angle + Math.PI) % (Math.PI / 4)) - Math.PI / 8);
                    if (y == eaveY || y == roofTop) {
                        s.set(x, y, z, Blocks.WAXED_CUT_COPPER);
                    } else if (rib < 0.08) {
                        s.set(x, y, z, Blocks.WAXED_CUT_COPPER);
                    } else {
                        double p = Noise.at(425, x / 5.0, y / 5.0, z / 5.0);
                        s.set(x, y, z, p > 0.55 ? Blocks.WAXED_WEATHERED_COPPER : Blocks.WAXED_EXPOSED_COPPER);
                    }
                }
            }
        }
        // Glowing lantern cupola + pointed copper cap + chimney finial (y = 102..113).
        for (int y = roofTop + 1; y <= roofTop + 5; y++) {
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > 4.2) continue;
                    if (d <= 2.2) {
                        s.set(cx + dx, y, cz + dz, y <= roofTop + 4 ? Blocks.OCHRE_FROGLIGHT : Blocks.WAXED_CUT_COPPER);
                    } else if (d >= 3.2) {
                        boolean pillar = Math.abs(dx) <= 1 || Math.abs(dz) <= 1;
                        if (pillar || y == roofTop + 5) s.set(cx + dx, y, cz + dz, Blocks.WAXED_CUT_COPPER);
                    }
                }
            }
        }
        for (int y = roofTop + 6; y <= roofTop + 9; y++) {
            double ry = 4.6 - (y - (roofTop + 5)) * 1.05;
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    if (Math.hypot(dx, dz) <= ry) s.set(cx + dx, y, cz + dz, Blocks.WAXED_WEATHERED_COPPER);
                }
            }
        }
        s.box(cx, roofTop + 10, cz, cx, roofTop + 12, cz, Blocks.WAXED_CUT_COPPER);

        // 4. Four big flanged intake/outflow pipes arching out of the tower and plunging straight into the sand.
        double[][] pipes = {
                {70.0, cy + 20, 18.5},   // south-southeast (visible from arrive & hero)
                {112.0, cy + 14, 18.5},  // south-southwest (visible from arrive, hero & pump_house)
                {-135.0, cy + 24, 18.0}, // northwest
                {-35.0, cy + 18, 18.0}   // northeast
        };
        for (double[] p : pipes) {
            pumpPipe(s, cx, cy, cz, Math.toRadians(p[0]), (int) p[1], p[2]);
        }

        // 5. Large external spoked flywheel (radius 8) on the SW flank (139 deg) facing the cavern center.
        pumpFlywheel(s, cx, cy + 19, cz, Math.toRadians(139.0), 14.5, 8.0);

        // 6. Entrance arch on the west side facing tall_spot approach (75, 47, -14).
        s.clear(cx - 17, cy, cz - 2, cx - shaftR + 4, cy + 5, cz + 2);
        for (int y = cy; y <= cy + 6; y++) {
            s.set(cx - 16, y, cz - 3, Blocks.WAXED_CUT_COPPER);
            s.set(cx - 16, y, cz + 3, Blocks.WAXED_CUT_COPPER);
        }
        s.box(cx - 16, cy + 6, cz - 3, cx - 16, cy + 6, cz + 3, Blocks.WAXED_CUT_COPPER);
        s.set(cx - 17, cy + 5, cz, Blocks.LANTERN);
    }

    /** A 3x3 flanged copper pipe arching out from the pump tower wall and plunging down into the sand. */
    private static void pumpPipe(Sculpt s, int cx, int baseY, int cz, double angle, int exitY, double outR) {
        double cos = Math.cos(angle), sin = Math.sin(angle);
        // Horizontal run from inside the shaft (r = 10) out to the elbow (r = outR).
        for (double r = 10.0; r <= outR; r += 0.5) {
            int px = (int) Math.round(cx + cos * r);
            int pz = (int) Math.round(cz + sin * r);
            int py = exitY + (r > outR - 2.0 ? -1 : 0);
            boolean collar = Math.abs(r - 13.5) < 0.4 || Math.abs(r - (outR - 0.5)) < 0.4;
            pipeBlob(s, px, py, pz, collar);
        }
        // Vertical plunge straight down into the sand with flanged collars and a stone/copper base plinth.
        int ex = (int) Math.round(cx + cos * outR);
        int ez = (int) Math.round(cz + sin * outR);
        for (int y = baseY - 2; y <= exitY - 1; y++) {
            boolean collar = y == baseY || y == baseY + 6 || y == baseY + 12 || y == exitY - 2;
            pipeBlob(s, ex, y, ez, collar);
        }
        // Heavy stone collar where the pipe enters the sand.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.hypot(dx, dz) <= 2.3) {
                    s.set(ex + dx, baseY - 1, ez + dz, Blocks.STONE_BRICKS);
                    if (Math.hypot(dx, dz) >= 1.4) s.set(ex + dx, baseY, ez + dz, Blocks.DEEPSLATE_BRICKS);
                }
            }
        }
    }

    private static void pipeBlob(Sculpt s, int x, int y, int z, boolean collar) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int m = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                    if (!collar && m > 2) continue;
                    s.set(x + dx, y + dy, z + dz, collar
                            ? (m == 3 ? Blocks.DEEPSLATE_BRICKS : Blocks.WAXED_CUT_COPPER)
                            : Blocks.WAXED_EXPOSED_COPPER);
                }
            }
        }
    }

    /** External spoked flywheel mounted on a tower flank so its circular silhouette faces the cavern center. */
    private static void pumpFlywheel(Sculpt s, int cx, int wy, int cz, double angle, double distOut, double wheelR) {
        double nx = Math.cos(angle), nz = Math.sin(angle); // outward normal (axle direction)
        double tx = -nz, tz = nx;                          // horizontal tangent along the wheel face

        // Heavy axle shaft connecting tower interior (r = 10) out through the wheel hub (distOut + 1.5).
        for (double r = 10.0; r <= distOut + 1.5; r += 0.5) {
            int ax = (int) Math.round(cx + nx * r);
            int az = (int) Math.round(cz + nz * r);
            for (int dy = -1; dy <= 1; dy++) {
                for (int du = -1; du <= 1; du++) {
                    if (Math.abs(dy) + Math.abs(du) > 1) continue;
                    int x = (int) Math.round(ax + tx * du);
                    int z = (int) Math.round(az + tz * du);
                    s.set(x, wy + dy, z, r > distOut ? Blocks.WAXED_CUT_COPPER : Blocks.DEEPSLATE_BRICKS);
                }
            }
        }

        // Wheel rim (radius wheelR-1.3 .. wheelR) and 8 radial spokes.
        int span = (int) Math.ceil(wheelR) + 1;
        for (int u = -span; u <= span; u++) {
            for (int v = -span; v <= span; v++) {
                double d = Math.hypot(u, v);
                if (d > wheelR + 0.3) continue;
                boolean rim = d >= wheelR - 1.35;
                boolean hub = d <= 2.1;
                boolean spoke = !rim && !hub && (Math.abs(u) <= 0.6 || Math.abs(v) <= 0.6 || Math.abs(Math.abs(u) - Math.abs(v)) <= 0.7);
                if (!rim && !hub && !spoke) continue;

                // Give the rim 2 blocks of depth so it reads strongly from oblique angles.
                double n0 = rim ? distOut - 0.6 : distOut;
                double n1 = rim ? distOut + 0.6 : distOut;
                for (double rn = n0; rn <= n1 + 0.01; rn += 0.6) {
                    int x = (int) Math.round(cx + nx * rn + tx * u);
                    int y = wy + v;
                    int z = (int) Math.round(cz + nz * rn + tz * u);
                    if (rim) {
                        s.set(x, y, z, d > wheelR - 0.55 ? Blocks.WAXED_CUT_COPPER : Blocks.WAXED_COPPER_BLOCK);
                    } else if (hub) {
                        s.set(x, y, z, Blocks.WAXED_CUT_COPPER);
                    } else {
                        s.set(x, y, z, (Math.abs(u) <= 1 || Math.abs(v) <= 1) ? Blocks.DEEPSLATE_BRICKS : Blocks.DARK_OAK_LOG);
                    }
                }
            }
        }
    }

    /** Reflective blue pool stand-in at (56, 44, -88) (Step 3 adds the deep shaft) and copper diving bell hovering on a chain. */
    private static void divingBell(Sculpt s, boolean openRoof) {
        int cx = 56, cz = -88, holeR = 8;

        // Reflective blue pool stand-in flush with the sand (Step 3 replaces this with the deep diving-bell shaft).
        for (int dx = -holeR - 2; dx <= holeR + 2; dx++) {
            for (int dz = -holeR - 2; dz <= holeR + 2; dz++) {
                double d = Math.hypot(dx, dz);
                int x = cx + dx, z = cz + dz;
                if (d <= holeR) {
                    s.set(x, Cache.SAND - 2, z, Blocks.DARK_PRISMARINE);
                    s.set(x, Cache.SAND - 1, z, Blocks.WATER);
                    s.set(x, Cache.SAND, z, Sculpt.AIR);
                } else if (d <= holeR + 1.5) {
                    s.set(x, Cache.SAND - 1, z, Blocks.STONE_BRICKS);
                    s.set(x, Cache.SAND, z, Blocks.SMOOTH_SANDSTONE);
                }
            }
        }

        // Copper diving bell frame hovering at y = 54..63.
        int bellBase = Cache.SAND + 10; // 54
        int bellTop = bellBase + 9; // 63
        for (int y = bellBase; y <= bellTop; y++) {
            double r = y <= bellBase + 5 ? 4.2 : 4.2 * Math.sqrt(Math.max(0.0, 1.0 - Math.pow((y - (bellBase + 5)) / 4.5, 2)));
            int span = (int) Math.ceil(r);
            for (int dx = -span; dx <= span; dx++) {
                for (int dz = -span; dz <= span; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > r || d < r - 1.3) continue;
                    boolean window = y >= bellBase + 2 && y <= bellBase + 4 && (Math.abs(dx) <= 1 || Math.abs(dz) <= 1);
                    s.set(cx + dx, y, cz + dz, window ? Blocks.GLASS : (y == bellBase ? Blocks.GOLD_BLOCK : Blocks.WAXED_COPPER_BLOCK));
                }
            }
        }
        // Floor & warm lantern inside the bell.
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.hypot(dx, dz) <= 3.2) s.set(cx + dx, bellBase, cz + dz, Blocks.DARK_OAK_PLANKS);
            }
        }
        s.set(cx, bellTop - 2, cz, Blocks.LANTERN);

        // Chain from bell top up to the ceiling.
        int topY = openRoof ? Cache.OPEN_ROOF_Y : Cache.ceilingY(cx, cz) + 1;
        heavyChain(s, cx, bellTop + 1, cz, topY);
    }

    /** Round copper door hatch rings with wheels at the four door plots. */
    private static void doorHatches(Sculpt s) {
        for (String id : new String[] {"door_west", "door_east", "door_north", "door_high"}) {
            Plot p = Cache.plot(id);
            Direction face = p.faces();
            Direction back = face.getOpposite();
            Direction side = face.getClockWise();
            // Place hatch at the back edge of the plot so the front stays open.
            int hx = p.x() + back.getStepX() * 5;
            int hy = p.y() + 6;
            int hz = p.z() + back.getStepZ() * 5;

            for (int u = -7; u <= 7; u++) {
                for (int v = -6; v <= 7; v++) {
                    double d = Math.hypot(u, v);
                    if (d > 6.8) continue;
                    int x = hx + side.getStepX() * u;
                    int y = hy + v;
                    int z = hz + side.getStepZ() * u;
                    if (y <= p.y()) continue;
                    if (d > 4.6) {
                        // Outer ring of rock.
                        for (int t = 0; t <= 1; t++) {
                            s.set(x + back.getStepX() * t, y, z + back.getStepZ() * t, (u + v) % 3 == 0 ? Blocks.PRISMARINE : Blocks.STONE);
                        }
                    } else {
                        // Copper hatch plate.
                        s.set(x + back.getStepX(), y, z + back.getStepZ(), Blocks.WAXED_CUT_COPPER);
                        s.set(x, y, z, d > 3.5 ? Blocks.WAXED_COPPER_BLOCK : Blocks.WAXED_EXPOSED_COPPER);
                        // Wheel in the center of the hatch.
                        boolean wheel = (Math.abs(u) <= 2 && v == 0) || (Math.abs(v) <= 2 && u == 0);
                        if (wheel) s.set(x + face.getStepX(), y, z + face.getStepZ(), Blocks.DEEPSLATE_BRICKS);
                    }
                }
            }
            // Warm lantern above the hatch.
            s.set(hx + face.getStepX(), hy + 6, hz + face.getStepZ(), Blocks.LANTERN);
        }
    }

    /**
     * Giant half-buried weathered copper & deepslate ship's anchor leaning against the far east grotto
     * wall behind the glowing grotto pool, visible straight ahead from the grotto stair door (66, 26, -112)
     * past the Reroll Shrine plot. Built only when {@code !bare}.
     */
    private static void grottoAnchor(Sculpt s) {
        int cz = -112;
        int baseY = Cache.GROTTO; // 26

        // Leaning shank rising from the pool floor (x=82, y=26) up against the east wall (x=86, y=35).
        for (int h = 0; h <= 9; h++) {
            int y = baseY + h;
            int x = 82 + (h * 4) / 9;
            s.set(x, y, cz, (h % 3 == 0) ? Blocks.WAXED_WEATHERED_COPPER : Blocks.DEEPSLATE_BRICKS);
            s.set(x + 1, y, cz, Blocks.DEEPSLATE_BRICKS);
        }

        // Top iron/copper anchor ring & chain disappearing into the grotto ceiling rock.
        s.set(86, baseY + 10, cz - 1, Blocks.WAXED_CUT_COPPER);
        s.set(86, baseY + 10, cz + 1, Blocks.WAXED_CUT_COPPER);
        s.set(86, baseY + 11, cz, Blocks.WAXED_CUT_COPPER);
        s.set(86, baseY + 10, cz, Blocks.CHAIN);

        // Wooden & copper crossbar (stock) across the upper shank (y = 33..34, z = -116..-108).
        int stockX = 85;
        int stockY = baseY + 7; // 33
        for (int dz = -4; dz <= 4; dz++) {
            boolean tip = Math.abs(dz) == 4;
            s.set(stockX, stockY, cz + dz, tip ? Blocks.WAXED_CUT_COPPER : Blocks.DARK_OAK_LOG);
            if (Math.abs(dz) <= 1) s.set(stockX - 1, stockY, cz + dz, Blocks.WAXED_CUT_COPPER);
        }

        // Wide curved flukes (arms) sweeping north and south out of the glowing pool (y = 26..30).
        int[][] flukeOffsets = {
                // {dx_from_82, dy_from_26, dz}
                {0, 0, -1}, {0, 0, 1},
                {0, 1, -2}, {0, 1, 2},
                {0, 1, -3}, {0, 1, 3},
                {1, 2, -4}, {1, 2, 4},
                {1, 3, -5}, {1, 3, 5},
                {0, 4, -5}, {0, 4, 5},
        };
        for (int[] f : flukeOffsets) {
            int fx = 82 + f[0], fy = baseY + f[1], fz = cz + f[2];
            boolean barb = Math.abs(f[2]) >= 4 && f[1] >= 2;
            s.set(fx, fy, fz, barb ? Blocks.WAXED_WEATHERED_COPPER : Blocks.DEEPSLATE_BRICKS);
            s.set(fx + 1, fy, fz, Blocks.DEEPSLATE_BRICKS);
        }

        // Draped hanging moss and warm lanterns hanging from the crossbar ends.
        s.set(stockX - 1, stockY + 1, cz - 3, Blocks.MOSS_BLOCK);
        s.set(stockX - 1, stockY + 1, cz + 2, Blocks.MOSS_BLOCK);
        s.set(stockX - 1, stockY - 1, cz - 3, Blocks.PRISMARINE_WALL);
        s.set(stockX - 1, stockY - 2, cz - 3, Blocks.PRISMARINE_WALL);
        s.set(stockX - 1, stockY - 1, cz + 3, Blocks.PRISMARINE_WALL);
        s.set(stockX, stockY - 1, cz - 4, Blocks.CHAIN);
        s.set(stockX, stockY - 2, cz - 4, Blocks.LANTERN);
        s.set(stockX, stockY - 1, cz + 4, Blocks.CHAIN);
        s.set(stockX, stockY - 2, cz + 4, Blocks.LANTERN);
    }

    /**
     * Coral clusters along the outer cavern wall margins and tall slender kelp arranged in 6 distinct
     * dense stands/groves with wide open pale sand between them (never on fight floors, roads, or plots).
     */
    private static void flora(Sculpt s, Land land) {
        // 1. Single-colour coral clusters hugging the outer cavern wall margins.
        for (int x = -Cache.CAVERN_RADIUS + 4; x <= Cache.CAVERN_RADIUS - 4; x += 6) {
            for (int z = -Cache.CAVERN_RADIUS + 4; z <= Cache.CAVERN_RADIUS - 4; z += 6) {
                double d = Math.hypot(x, z);
                if (d <= Cache.CAVERN_RADIUS - 26 || d > Cache.CAVERN_RADIUS - 4) continue;
                if (Cache.nearAnyPlot(x, z, 3) || land.kept(x, z) > 0.1 || land.paved(x, z)) continue;
                if (z > 50 && Math.abs(x) < 16) continue;
                int y = land.top(x, z);
                if (y == Land.NONE || !s.v.isFull(x, y, z) || !s.v.isAir(x, y + 1, z)) continue;

                if (s.roll(x, y, z, 77) < 0.28) {
                    int variant = (int) (s.roll(x, y, z, 78) * 5);
                    CachePalette.coralCluster(s, x, y + 1, z, variant);
                }
            }
        }

        // 2. Six distinct dense kelp groves (tall 8..20 slender stalks) with wide open sand between them.
        // {centerX, centerZ, radius, stalkCount}
        int[][] kelpStands = {
                {-62, 86, 6, 11},  // SW foreground grove (left frame from entry)
                {-78, 14, 6, 10},  // West cavern / wreck shadow grove
                {-56, -98, 6, 10}, // NW cavern wall grove
                {78, 92, 6, 11},   // SE foreground grove (right frame from entry)
                {64, 24, 5, 9},    // East lagoon margin grove (south of pump tower)
                {-32, -62, 5, 8}   // NW lagoon edge grove
        };
        for (int si = 0; si < kelpStands.length; si++) {
            int cx = kelpStands[si][0];
            int cz = kelpStands[si][1];
            int rad = kelpStands[si][2];
            int targetCount = kelpStands[si][3];

            int placed = 0;
            int[] px = new int[targetCount];
            int[] pz = new int[targetCount];
            for (int attempt = 0; attempt < targetCount * 6 && placed < targetCount; attempt++) {
                double a = s.roll(cx + attempt * 7, si, cz, 81) * Math.PI * 2;
                double dist = Math.sqrt(s.roll(cx, si + attempt * 11, cz, 82)) * rad;
                int kx = cx + (int) Math.round(Math.cos(a) * dist);
                int kz = cz + (int) Math.round(Math.sin(a) * dist);

                double dOrigin = Math.hypot(kx, kz);
                if (dOrigin < Cache.LAGOON_OUT + 4 || dOrigin > Cache.CAVERN_RADIUS - 5) continue;
                if (Cache.nearAnyPlot(kx, kz, 3) || land.kept(kx, kz) > 0.1 || land.paved(kx, kz)) continue;
                if (kz > 50 && Math.abs(kx) < 16) continue;

                // Keep stalks slightly spaced inside the stand so individual slender fronds read cleanly.
                boolean tooClose = false;
                for (int j = 0; j < placed; j++) {
                    if (Math.hypot(kx - px[j], kz - pz[j]) < 1.8) {
                        tooClose = true;
                        break;
                    }
                }
                if (tooClose) continue;

                int y = land.top(kx, kz);
                if (y == Land.NONE || !s.v.isFull(kx, y, kz) || !s.v.isAir(kx, y + 1, kz)) continue;

                // Taller stalks (14..20) near the center of the stand, shorter (8..14) near the rim.
                double centerBias = Math.max(0.0, 1.0 - dist / (rad + 0.5));
                int height = 8 + (int) Math.round(centerBias * 7.0 + s.roll(kx, y, kz, 83) * 5.5);
                height = Math.max(8, Math.min(20, height));
                CachePalette.kelpColumn(s, kx, y + 1, kz, height);
                px[placed] = kx;
                pz[placed] = kz;
                placed++;
            }
        }
    }

    /** Thick vertical chain column made of alternating deepslate bricks and iron chains. */
    private static void heavyChain(Sculpt s, int x, int y0, int z, int y1) {
        for (int y = y0; y <= y1; y++) {
            BlockState state = (y & 1) == 0 ? Blocks.DEEPSLATE_BRICKS.defaultBlockState() : Blocks.CHAIN.defaultBlockState();
            s.set(x, y, z, state);
        }
    }
}
