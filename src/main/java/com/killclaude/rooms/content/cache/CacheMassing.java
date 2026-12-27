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
        doorHatches(s);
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

    /** Round copper pump tower on tall_spot (98, 46, -14): radius 13, height 52, copper bands & portholes. */
    private static void pumpTower(Sculpt s) {
        int cx = 98, cy = Cache.DOOR_FLOOR + 1, cz = -14;
        int r = 13, height = 52;
        int domeStart = cy + height - 9;

        for (int y = cy; y < cy + height; y++) {
            double ry = y < domeStart ? r : r * Math.sqrt(Math.max(0.0, 1.0 - Math.pow((y - domeStart) / 9.0, 2)));
            int span = (int) Math.ceil(ry) + 1;
            boolean band = y == cy || y == cy + 12 || y == cy + 24 || y == cy + 36 || y == domeStart;
            for (int dx = -span; dx <= span; dx++) {
                for (int dz = -span; dz <= span; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > ry + (band ? 0.8 : 0.0) || d < ry - 2.2) continue;
                    int x = cx + dx, z = cz + dz;
                    // Glowing round portholes at three heights around the tower.
                    double angle = Math.atan2(dz, dx);
                    double sector = Math.abs(((angle + Math.PI) % (Math.PI / 3)) - Math.PI / 6);
                    boolean porthole = y < domeStart - 2 && Math.abs((y - cy - 6) % 12) <= 1 && sector < 0.14;
                    if (porthole) {
                        s.set(x, y, z, Blocks.OCHRE_FROGLIGHT);
                    } else if (band) {
                        s.set(x, y, z, Blocks.CUT_COPPER);
                    } else {
                        double weather = Noise.at(420, x / 6.0, y / 8.0, z / 6.0);
                        s.set(x, y, z, weather > 0.72 ? Blocks.EXPOSED_COPPER : CachePalette.COPPER.at(x, y, z, s.seed, s.depth).getBlock());
                    }
                }
            }
        }
        // Entrance arch on the west side facing tall_spot approach.
        s.clear(cx - r - 2, cy, cz - 2, cx - r + 4, cy + 5, cz + 2);
        // Side steam pipe rising up the north flank.
        for (int y = cy; y <= cy + height - 4; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= 1) s.set(cx + dx, y, cz - r - 3 + dz, Blocks.CUT_COPPER);
                }
            }
        }
    }

    /** Blue hole shaft at (56, 44, -88) down to grotto (26) and copper diving bell hovering on a chain. */
    private static void divingBell(Sculpt s, boolean openRoof) {
        int cx = 56, cz = -88, holeR = 8;

        // Carve the blue hole from sand (44) down to grotto (26), with a dry curb at top and bottom.
        for (int dx = -holeR - 2; dx <= holeR + 2; dx++) {
            for (int dz = -holeR - 2; dz <= holeR + 2; dz++) {
                double d = Math.hypot(dx, dz);
                int x = cx + dx, z = cz + dz;
                if (d <= holeR) {
                    // Water column inside the blue hole (bottom pool at 27..43, stone basin floor at 26).
                    s.set(x, Cache.GROTTO, z, Blocks.PRISMARINE);
                    for (int y = Cache.GROTTO + 1; y <= Cache.SAND - 1; y++) s.set(x, y, z, Blocks.WATER);
                    s.set(x, Cache.SAND, z, Sculpt.AIR);
                } else if (d <= holeR + 1.5) {
                    // Solid stone rim at sand level and collar at grotto level so water never spills.
                    for (int y = Cache.GROTTO; y <= Cache.SAND; y++) s.set(x, y, z, Blocks.STONE_BRICKS);
                    s.set(x, Cache.SAND + 1, z, Blocks.SMOOTH_SANDSTONE_SLAB);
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
                    s.set(cx + dx, y, cz + dz, window ? Blocks.GLASS : (y == bellBase ? Blocks.GOLD_BLOCK : Blocks.COPPER_BLOCK));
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
                        s.set(x + back.getStepX(), y, z + back.getStepZ(), Blocks.CUT_COPPER);
                        s.set(x, y, z, d > 3.5 ? Blocks.COPPER_BLOCK : Blocks.EXPOSED_COPPER);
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

    /** Coral clusters and kelp columns along cavern margins and non-path terrain (never on fight floors or plots). */
    private static void flora(Sculpt s, Land land) {
        for (int x = -Cache.CAVERN_RADIUS + 4; x <= Cache.CAVERN_RADIUS - 4; x += 6) {
            for (int z = -Cache.CAVERN_RADIUS + 4; z <= Cache.CAVERN_RADIUS - 4; z += 6) {
                double d = Math.hypot(x, z);
                // Keep central mound, lagoon water, and all plots/roads completely free of coral and kelp.
                if (d < Cache.LAGOON_OUT + 4 || d > Cache.CAVERN_RADIUS - 4) continue;
                if (Cache.nearAnyPlot(x, z, 3) || land.kept(x, z) > 0.1 || land.paved(x, z)) continue;
                // Keep south causeway & entry ramp zone clear.
                if (z > 50 && Math.abs(x) < 16) continue;
                int y = land.top(x, z);
                if (y == Land.NONE || !s.v.isFull(x, y, z) || !s.v.isAir(x, y + 1, z)) continue;

                double roll = s.roll(x, y, z, 77);
                if (d > Cache.CAVERN_RADIUS - 26 && roll < 0.28) {
                    int variant = (int) (s.roll(x, y, z, 78) * 5);
                    CachePalette.coralCluster(s, x, y + 1, z, variant);
                } else if (roll > 0.84) {
                    int height = 4 + (int) (s.roll(x, y, z, 79) * 9);
                    CachePalette.kelpColumn(s, x, y + 1, z, height);
                }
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
