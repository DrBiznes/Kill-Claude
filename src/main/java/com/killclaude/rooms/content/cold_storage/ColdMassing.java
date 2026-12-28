package com.killclaude.rooms.content.cold_storage;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Frost;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Full-scale stand-in silhouettes for every landmark, plot, and environmental detail in Cold Storage
 * (docs/layers/cold_storage/README.md §1, §2, §3, §9). Each stand-in gives way when its final build arrives.
 *
 * <p>No FallingBlock or PowderSnowBlock is used anywhere. Warm lighting (lanterns, ochre froglights) is
 * used on all buildings and doors; cold sea lanterns appear only on Grok's five gray snowmen.
 */
final class ColdMassing {
    private ColdMassing() {}

    private static final BlockState HANGING_LANTERN = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);

    static void build(Site site, Sculpt s, Land land) {
        icebreaker(s);
        iceHotel(s);
        entryShed(s);
        claudeSnowman(site, s, land);
        site.sights.put("snowmen", grokSnowmen(s, land));
    }

    // ---- Landmarks --------------------------------------------------------------------------

    /**
     * Red-and-black icebreaker broadside to the entry at x -44..44, z -74..-46, bow west, stern east
     * with Grok's flat gray stern patch, tilted ~11.5 degrees in roll (~5 blocks vertical drop across
     * the beam, starboard/north high and port/south low) with a gentle bow-up pitch, sitting in a
     * shallow broken black-water lead.
     */
    private static void icebreaker(Sculpt s) {
        double cx = 0.0, cy = ColdStorage.LAKE, cz = -60.0;

        // 1. Broken black water collar (only 2 blocks deep over solid BLACK_CONCRETE bed at y=57..58).
        for (int x = -51; x <= 51; x++) {
            for (int z = -80; z <= -40; z++) {
                double hb = shipHalfBeam(x - cx);
                double edgeNoise = (Noise.at(911, x / 6.0, 0, z / 6.0) - 0.5) * 4.5;
                double dxOut = Math.max(0, Math.abs(x - cx) - 43.0);
                double dzOut = Math.max(0, Math.abs(z - cz) - hb);
                double dist = Math.hypot(dxOut, dzOut) + edgeNoise * 0.45;
                if (dist <= 4.0) {
                    s.set(x, ColdStorage.LAKE - 3, z, Blocks.BLACK_CONCRETE);
                    s.set(x, ColdStorage.LAKE - 2, z, Blocks.BLACK_CONCRETE);
                    s.set(x, ColdStorage.LAKE - 1, z, Blocks.WATER);
                    s.set(x, ColdStorage.LAKE, z, Blocks.WATER);
                    s.clear(x, ColdStorage.LAKE + 1, z, x, ColdStorage.LAKE + 4, z);
                } else if (dist <= 6.2 && Noise.at(912, x / 3.5, 0, z / 3.5) > 0.58) {
                    // Upended broken ice chunks around the smashed lead.
                    s.set(x, ColdStorage.LAKE, z, Blocks.PACKED_ICE);
                    s.set(x, ColdStorage.LAKE + 1, z, Noise.at(913, x / 2.5, 0, z / 2.5) > 0.5 ? Blocks.SNOW_BLOCK : Blocks.PACKED_ICE);
                }
            }
        }

        // 2. Tilted hull, spruce deck, warmly lit tiered superstructure, red/black funnel, yellow mast & crane.
        double pitch = Math.toRadians(3.5); // gentle bow-up (west, -x) pitch
        double roll = Math.toRadians(11.5); // starboard/north high, port/south low (~5-block drop across 25-block beam)
        double cp = Math.cos(pitch), sp = Math.sin(pitch);
        double cr = Math.cos(roll), sr = Math.sin(roll);

        for (int x = -50; x <= 50; x++) {
            for (int z = -80; z <= -40; z++) {
                for (int y = ColdStorage.LAKE - 1; y <= ColdStorage.LAKE + 48; y++) {
                    double dx = x + 0.5 - cx;
                    double dy = y + 0.5 - cy;
                    double dz = z + 0.5 - cz;
                    double lx = dx * cp - dy * sp;
                    double ty = dx * sp + dy * cp;
                    double ly = ty * cr + dz * sr;
                    double lz = -ty * sr + dz * cr;

                    BlockState placed = shipBlock(x, y, z, lx, ly, lz, s);
                    if (placed != null) {
                        s.set(x, y, z, placed);
                    }
                }
            }
        }
    }

    private static double shipHalfBeam(double lx) {
        if (lx < -43.5 || lx > 43.5) return 0.0;
        if (lx < -12.0) {
            double t = (-12.0 - lx) / 31.5;
            return 12.5 * Math.pow(Math.max(0.0, 1.0 - t), 0.72);
        }
        if (lx > 26.0) {
            double t = (lx - 26.0) / 17.5;
            return 12.5 * Math.sqrt(Math.max(0.0, 1.0 - t * t * 0.85));
        }
        return 12.5;
    }

    private static BlockState shipBlock(int wx, int wy, int wz, double lx, double ly, double lz, Sculpt s) {
        // Hull: ly in [-7, 12.2] so the raised starboard/bow keel stays solidly submerged in the water collar
        if (ly >= -7.0 && ly <= 12.2 && lx >= -43.5 && lx <= 43.5) {
            double hb = shipHalfBeam(lx);
            double flare = ly < 4.0 ? 0.65 + 0.35 * Math.max(0.0, (ly + 7.0) / 11.0) : 1.0;
            double beam = hb * flare;
            double az = Math.abs(lz);
            if (az <= beam) {
                boolean shell = az > beam - 1.5 || lx < -41.5 || lx > 41.5;
                // Grok's flat gray stern patch (§9: "The ship's stern painted over in flat gray")
                boolean grokStern = lx >= 31.0;
                if (ly <= 9.2) {
                    if (grokStern && shell) return Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
                    if (ly <= 4.3) return Frost.HULL_RED.at(wx, wy, wz, s.seed, 0);
                    if (ly <= 5.4 && shell) return Blocks.WHITE_CONCRETE.defaultBlockState();
                    return Frost.HULL_BLACK.at(wx, wy, wz, s.seed, 0);
                }
                // Walkable spruce deck at ly ~ 9.2..10.4
                if (ly <= 10.4) {
                    if (shell) return (grokStern ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.BLACK_CONCRETE).defaultBlockState();
                    return Blocks.SPRUCE_PLANKS.defaultBlockState();
                }
                // Bulwark rail around the perimeter of the deck
                if (ly <= 12.0 && shell) {
                    if (grokStern) return Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
                    return (ly > 11.1 ? Blocks.SPRUCE_PLANKS : Blocks.BLACK_CONCRETE).defaultBlockState();
                }
            }
        }

        // Superstructure Tier 1: lx -4..26, ly 10.2..18.5, lz -9.2..9.2
        BlockState tier1 = superTier(lx, ly, lz, -4.0, 26.0, 10.2, 18.5, 9.2, false);
        if (tier1 != null) return tier1;

        // Superstructure Tier 2: lx 0..22, ly 18.5..24.5, lz -7.2..7.2
        BlockState tier2 = superTier(lx, ly, lz, 0.0, 22.0, 18.5, 24.5, 7.2, false);
        if (tier2 != null) return tier2;

        // Superstructure Tier 3 (bridge with orange roof): lx 2..15, ly 24.5..29.5, lz -6.0..6.0
        BlockState tier3 = superTier(lx, ly, lz, 2.0, 15.0, 24.5, 29.5, 6.0, true);
        if (tier3 != null) return tier3;

        // Red-and-black funnel: lx 14.5..21.5, ly 24.5..38.0, lz -3.2..3.2
        if (lx >= 14.5 && lx <= 21.5 && Math.abs(lz) <= 3.2 && ly >= 24.5 && ly <= 38.0) {
            if (ly >= 34.5) return Blocks.BLACK_CONCRETE.defaultBlockState();
            if (ly >= 33.4) return Blocks.WHITE_CONCRETE.defaultBlockState();
            return Frost.HULL_RED.at(wx, wy, wz, s.seed, 0);
        }

        // Yellow bridge mast + crossbars + crow's nest
        if (ly >= 29.0 && ly <= 44.0) {
            if (Math.hypot(lx - 7.0, lz) <= 0.85) return Blocks.YELLOW_CONCRETE.defaultBlockState();
            if (Math.abs(ly - 36.5) <= 0.7 && Math.abs(lx - 7.0) <= 0.8 && Math.abs(lz) <= 4.5) return Blocks.YELLOW_CONCRETE.defaultBlockState();
            if (Math.abs(ly - 40.5) <= 0.7 && Math.abs(lx - 7.0) <= 0.8 && Math.abs(lz) <= 2.8) return Blocks.YELLOW_CONCRETE.defaultBlockState();
            if (ly >= 42.5 && ly <= 43.8 && Math.abs(lx - 7.0) <= 0.8 && Math.abs(lz) <= 1.2) return Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        }

        // Yellow bow crane pedestal (lx -11..-9, ly 10..21) and angled boom reaching west-upward
        if (Math.hypot(lx + 10.0, lz) <= 1.3 && ly >= 10.2 && ly <= 21.5) {
            return Blocks.YELLOW_CONCRETE.defaultBlockState();
        }
        if (lx >= -29.0 && lx <= -9.5 && Math.abs(lz) <= 1.1) {
            double boomY = 20.5 + (-10.0 - lx) * 0.65;
            if (Math.abs(ly - boomY) <= 1.0) return Blocks.YELLOW_CONCRETE.defaultBlockState();
        }

        return null;
    }

    private static BlockState superTier(double lx, double ly, double lz,
                                        double x0, double x1, double y0, double y1, double halfZ, boolean orangeRoof) {
        if (lx < x0 || lx > x1 || ly < y0 || ly > y1 || Math.abs(lz) > halfZ) return null;
        if (ly > y1 - 1.1) {
            return (orangeRoof ? Blocks.ORANGE_TERRACOTTA : Blocks.SNOW_BLOCK).defaultBlockState();
        }
        boolean outer = lx < x0 + 1.1 || lx > x1 - 1.1 || Math.abs(lz) > halfZ - 1.1;
        if (!outer) return Blocks.WHITE_CONCRETE.defaultBlockState();

        // Warm lit windows spaced across every storey so the whole superstructure glows warmly.
        int iy = (int) Math.floor(ly - y0);
        int ix = (int) Math.floor(lx);
        int iz = (int) Math.floor(lz);
        boolean windowBand = iy >= 2 && iy <= (int) (y1 - y0) - 2 && (iy % 3 != 0);
        boolean sideFace = Math.abs(lz) > halfZ - 1.1;
        boolean winSlot = sideFace ? Math.floorMod(ix, 3) != 0 : Math.floorMod(iz, 3) != 0;
        if (windowBand && winSlot) {
            return Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        }
        return Blocks.WHITE_CONCRETE.defaultBlockState();
    }

    /**
     * The Snow Globe stand-in at {@code wide_spot} (92, 62, -14), radius 24:
     * dark wood & gold cylindrical foot, glass dome, warm lit house and snowy pines inside.
     */
    private static void snowGlobe(Sculpt s) {
        Plot p = ColdStorage.plot("wide_spot");
        int cx = p.x(), cy = p.y(), cz = p.z();
        double r = 24.0;

        // Dark wood & gold cylindrical foot (y = cy..cy+9)
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, r, cy, cy + 1), Mix.of(Blocks.BLACK_CONCRETE));
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, r - 0.5, cy + 2, cy + 6), Mix.of(Blocks.DARK_OAK_PLANKS));
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, r + 0.2, cy + 7, cy + 8), Mix.of(Blocks.GOLD_BLOCK));
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, r - 0.8, cy + 9, cy + 9), Mix.of(Blocks.DARK_OAK_PLANKS));

        // West entrance arch carved into the foot facing approach (61, 63, -14)
        s.clear(cx - 25, cy + 1, cz - 3, cx - 17, cy + 6, cz + 3);
        s.box(cx - 24, cy, cz - 3, cx - 17, cy, cz + 3, Blocks.SPRUCE_PLANKS);
        Frost.lamp(s, cx - 25, cy + 1, cz - 4);
        Frost.lamp(s, cx - 25, cy + 1, cz + 4);
        s.set(cx - 21, cy + 6, cz, Blocks.OCHRE_FROGLIGHT);

        // Snowy floor inside the globe at y = cy + 9
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, r - 1.5, cy + 9, cy + 9), Frost.SNOW);
        // Gentle snow drifts inside
        for (int x = cx - 21; x <= cx + 21; x++) {
            for (int z = cz - 21; z <= cz + 21; z++) {
                double d = Math.hypot(x - cx, z - cz);
                if (d < 20.5 && d > 9.0) {
                    int drift = (int) Math.floor(Noise.at(921, x / 7.0, 0, z / 7.0) * 2.6);
                    for (int h = 1; h <= drift; h++) s.set(x, cy + 9 + h, z, Blocks.SNOW_BLOCK);
                }
            }
        }

        // Glass dome rising from y = cy + 9 to cy + 43 (sphere center at y = cy + 19, radius 24 -> r=22 at foot rim)
        double domeY = cy + 19.0;
        Sdf domeShell = Sdf.sphere(cx + 0.5, domeY, cz + 0.5, r).shell(1.35)
                .and(Sdf.box(cx - 26, cy + 9, cz - 26, cx + 26, cy + 45, cz + 26));
        s.fill(domeShell, (x, y, z, seed, depth) -> {
            double frost = Noise.at(922, x / 5.0, y / 5.0, z / 5.0);
            return (frost > 0.72 ? Blocks.WHITE_STAINED_GLASS : Blocks.GLASS).defaultBlockState();
        });

        // Warm lit cottage inside the globe (clearly visible through the glass from the entry)
        int hy = cy + 10;
        s.box(cx - 6, hy, cz - 5, cx + 6, hy + 6, cz + 5, Frost.TIMBER);
        s.clear(cx - 5, hy + 1, cz - 4, cx + 5, hy + 5, cz + 4);
        // Glowing warm windows on all four walls
        for (int dx : new int[] {-3, 0, 3}) {
            s.box(cx + dx, hy + 2, cz + 5, cx + dx, hy + 4, cz + 5, Blocks.OCHRE_FROGLIGHT);
            s.box(cx + dx, hy + 2, cz - 5, cx + dx, hy + 4, cz - 5, Blocks.OCHRE_FROGLIGHT);
        }
        for (int dz : new int[] {-2, 2}) {
            s.box(cx - 6, hy + 2, cz + dz, cx - 6, hy + 4, cz + dz, Blocks.OCHRE_FROGLIGHT);
            s.box(cx + 6, hy + 2, cz + dz, cx + 6, hy + 4, cz + dz, Blocks.OCHRE_FROGLIGHT);
        }
        // Pitched snowy roof + brick-red chimney
        for (int step = 0; step <= 6; step++) {
            s.box(cx - 7, hy + 7 + step, cz - 6 + step, cx + 7, hy + 7 + step, cz + 6 - step, Blocks.SNOW_BLOCK);
        }
        s.box(cx + 3, hy + 8, cz - 3, cx + 4, hy + 15, cz - 2, Blocks.RED_TERRACOTTA);

        // Mini snow-laden spruces inside the globe
        Frost.spruce(s, cx - 12, hy, cz - 9, 7);
        Frost.spruce(s, cx + 12, hy, cz + 8, 6);
    }

    /**
     * The Ice Hotel stand-in at {@code tall_spot} (-100, 66, -34), radius 24, approach (-75, 67, -34):
     * wider grand lobby base with a columned red-carpeted east portico, stepped upper floors with snowy
     * wrap-around balconies, steep pitched mansard roof with glowing dormers, and a tall slender SE
     * corner clock/bell tower with a glowing belfry and snowy spire peaking at y=128.
     */
    private static void iceHotel(Sculpt s) {
        Plot p = ColdStorage.plot("tall_spot");
        int cx = p.x(), cy = p.y(), cz = p.z(); // (-100, 66, -34)

        // Floor 1: grand lobby base (29x33: x -115..-87, z -50..-18, y = cy+1..cy+11)
        int x10 = cx - 15, x11 = cx + 13;
        int z10 = cz - 16, z11 = cz + 16;
        hotelTier(s, x10, x11, z10, z11, cy + 1, cy + 11, true, cz, true);

        // Floor 2 & 3: recessed main tiers (23x27: x -112..-90, z -47..-21)
        int x20 = x10 + 3, x21 = x11 - 3;
        int z20 = z10 + 3, z21 = z11 - 3;
        hotelTier(s, x20, x21, z20, z21, cy + 12, cy + 21, false, cz, false);
        hotelTier(s, x20, x21, z20, z21, cy + 22, cy + 31, false, cz, true);

        // Floor 4: recessed penthouse tier (17x21: x -109..-93, z -44..-24, y = cy+32..cy+39)
        int x40 = x20 + 3, x41 = x21 - 3;
        int z40 = z20 + 3, z41 = z21 - 3;
        hotelTier(s, x40, x41, z40, z41, cy + 32, cy + 39, false, cz, false);

        // Steep pitched/stepped snowy mansard roof (y = cy+40..cy+47 -> 106..113) + brick-red ridge crest
        for (int step = 0; step <= 7; step++) {
            int rx = step;
            int rz = step / 2;
            s.box(x40 - 1 + rx, cy + 40 + step, z40 - 1 + rz, x41 + 1 - rx, cy + 40 + step, z41 + 1 - rz,
                    step == 0 ? Blocks.BLUE_ICE : Blocks.SNOW_BLOCK);
        }
        s.box(cx - 2, cy + 48, cz - 7, cx, cy + 48, cz + 7, Blocks.RED_TERRACOTTA);
        s.box(cx - 1, cy + 49, cz - 7, cx - 1, cy + 49, cz + 7, Blocks.SNOW_BLOCK);

        // Glowing gabled dormer windows projecting from the mansard roof slopes
        for (int dz : new int[] {cz - 5, cz, cz + 5}) {
            // East slope dormers
            s.box(x41 - 2, cy + 40, dz - 2, x41 + 1, cy + 44, dz + 2, Blocks.SNOW_BLOCK);
            s.box(x41 + 1, cy + 41, dz - 1, x41 + 1, cy + 43, dz + 1, Blocks.OCHRE_FROGLIGHT);
            s.box(x41 - 1, cy + 45, dz - 1, x41 + 1, cy + 45, dz + 1, Blocks.SNOW_BLOCK);
            // West slope dormers
            s.box(x40 - 1, cy + 40, dz - 2, x40 + 2, cy + 44, dz + 2, Blocks.SNOW_BLOCK);
            s.box(x40 - 1, cy + 41, dz - 1, x40 - 1, cy + 43, dz + 1, Blocks.OCHRE_FROGLIGHT);
            s.box(x40 - 1, cy + 45, dz - 1, x40 + 1, cy + 45, dz + 1, Blocks.SNOW_BLOCK);
        }
        for (int dx : new int[] {cx - 5, cx - 1}) {
            // South slope dormers (clear of SE tower)
            s.box(dx - 2, cy + 40, z41 - 2, dx + 2, cy + 44, z41 + 1, Blocks.SNOW_BLOCK);
            s.box(dx - 1, cy + 41, z41 + 1, dx + 1, cy + 43, z41 + 1, Blocks.OCHRE_FROGLIGHT);
            s.box(dx - 1, cy + 45, z41 - 1, dx + 1, cy + 45, z41 + 1, Blocks.SNOW_BLOCK);
        }
        // Brick-red chimney on the NW roof slope
        s.box(cx - 6, cy + 44, cz - 7, cx - 5, cy + 52, cz - 6, Blocks.RED_TERRACOTTA);
        s.box(cx - 6, cy + 53, cz - 7, cx - 5, cy + 53, cz - 6, Blocks.SNOW_BLOCK);

        // Tall slender SE corner clock/bell tower: centered at (cx+9, cz+12) = (-91, -22), 9x9 shaft
        int tx = cx + 9, tz = cz + 12;
        s.box(tx - 4, cy + 1, tz - 4, tx + 4, cy + 48, tz + 4, Blocks.PACKED_ICE);
        s.clear(tx - 2, cy + 2, tz - 2, tx + 2, cy + 47, tz + 2);
        for (int sx : new int[] {tx - 4, tx + 4}) {
            for (int sz : new int[] {tz - 4, tz + 4}) {
                s.box(sx, cy + 1, sz, sx, cy + 48, sz, Blocks.BLUE_ICE);
            }
        }
        for (int sy : new int[] {cy + 11, cy + 21, cy + 31, cy + 40}) {
            s.box(tx - 4, sy, tz - 4, tx + 4, sy, tz + 4, Blocks.SNOW_BLOCK);
            s.clear(tx - 2, sy, tz - 2, tx + 2, sy, tz + 2);
        }
        // Tall narrow glowing slit windows on each tier of the tower shaft
        int[][] towerSlits = {{cy + 3, cy + 8}, {cy + 14, cy + 19}, {cy + 24, cy + 29}, {cy + 34, cy + 38}, {cy + 42, cy + 46}};
        for (int[] band : towerSlits) {
            s.box(tx, band[0], tz + 4, tx, band[1], tz + 4, Blocks.OCHRE_FROGLIGHT);
            s.box(tx, band[0], tz - 4, tx, band[1], tz - 4, Blocks.OCHRE_FROGLIGHT);
            s.box(tx + 4, band[0], tz, tx + 4, band[1], tz, Blocks.OCHRE_FROGLIGHT);
            s.box(tx - 4, band[0], tz, tx - 4, band[1], tz, Blocks.OCHRE_FROGLIGHT);
        }
        // Belfry cornice & glowing clock/lantern belfry (y = cy+48..cy+55 -> 114..121)
        s.box(tx - 5, cy + 48, tz - 5, tx + 5, cy + 48, tz + 5, Blocks.SNOW_BLOCK);
        s.box(tx - 4, cy + 49, tz - 4, tx + 4, cy + 54, tz + 4, Blocks.PACKED_ICE);
        for (int sx : new int[] {tx - 4, tx + 4}) {
            for (int sz : new int[] {tz - 4, tz + 4}) {
                s.box(sx, cy + 49, sz, sx, cy + 54, sz, Blocks.BLUE_ICE);
            }
        }
        // Four warm glowing clock faces with dark deepslate clock hands
        s.box(tx - 2, cy + 50, tz + 4, tx + 2, cy + 53, tz + 4, Blocks.OCHRE_FROGLIGHT);
        s.box(tx - 2, cy + 50, tz - 4, tx + 2, cy + 53, tz - 4, Blocks.OCHRE_FROGLIGHT);
        s.box(tx + 4, cy + 50, tz - 2, tx + 4, cy + 53, tz + 2, Blocks.OCHRE_FROGLIGHT);
        s.box(tx - 4, cy + 50, tz - 2, tx - 4, cy + 53, tz + 2, Blocks.OCHRE_FROGLIGHT);
        for (int[] face : new int[][] {{tx, tz + 4}, {tx, tz - 4}, {tx + 4, tz}, {tx - 4, tz}}) {
            s.set(face[0], cy + 51, face[1], Blocks.DEEPSLATE_TILES);
            s.set(face[0], cy + 52, face[1], Blocks.DEEPSLATE_TILES);
        }
        // Belfry eave with brick-red trim & pointed snowy spire peaking at y = cy+62 (128)
        s.box(tx - 5, cy + 55, tz - 5, tx + 5, cy + 55, tz + 5, Blocks.RED_TERRACOTTA);
        s.box(tx - 4, cy + 56, tz - 4, tx + 4, cy + 56, tz + 4, Blocks.SNOW_BLOCK);
        s.box(tx - 3, cy + 57, tz - 3, tx + 3, cy + 57, tz + 3, Blocks.PACKED_ICE);
        s.box(tx - 3, cy + 58, tz - 3, tx + 3, cy + 58, tz + 3, Blocks.SNOW_BLOCK);
        s.box(tx - 2, cy + 59, tz - 2, tx + 2, cy + 59, tz + 2, Blocks.SNOW_BLOCK);
        s.box(tx - 1, cy + 60, tz - 1, tx + 1, cy + 60, tz + 1, Blocks.SNOW_BLOCK);
        s.box(tx - 1, cy + 61, tz - 1, tx + 1, cy + 61, tz + 1, Blocks.GOLD_BLOCK);
        s.set(tx, cy + 62, tz, Blocks.OCHRE_FROGLIGHT);

        // Prominent arched/columned red-carpeted east entrance portico (x = -86..-80; approach x=-75 is 5 blocks clear)
        s.box(x11 - 1, cy, cz - 7, x11 + 8, cy, cz + 7, Blocks.SMOOTH_QUARTZ);
        s.box(x11 - 2, cy, cz - 2, x11 + 9, cy, cz + 2, Blocks.RED_WOOL); // flush inlaid red carpet to x=-78
        s.clear(x11 - 2, cy + 1, cz - 5, x11 + 6, cy + 8, cz + 5);
        s.box(x11 - 3, cy + 1, cz - 5, x11 - 3, cy + 8, cz + 5, Blocks.SPRUCE_PLANKS);
        s.box(x11 - 3, cy + 2, cz - 4, x11 - 3, cy + 7, cz + 4, Blocks.OCHRE_FROGLIGHT); // warm lobby glow

        // Four grand blue-ice & smooth-quartz portico columns along x = x11 + 7 (-80)
        for (int pz : new int[] {cz - 6, cz - 3, cz + 3, cz + 6}) {
            s.set(x11 + 7, cy + 1, pz, Blocks.SMOOTH_QUARTZ);
            s.box(x11 + 7, cy + 2, pz, x11 + 7, cy + 8, pz, Blocks.BLUE_ICE);
            s.set(x11 + 7, cy + 9, pz, Blocks.SMOOTH_QUARTZ);
        }
        // Solid portico soffit/entablature at y = cy+9 (red-and-white awning underside + quartz outer rim)
        for (int az = cz - 7; az <= cz + 7; az++) {
            Block stripe = Math.floorMod(az, 2) == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL;
            s.box(x11 + 1, cy + 9, az, x11 + 6, cy + 9, az, stripe);
        }
        s.box(x11 + 7, cy + 9, cz - 7, x11 + 7, cy + 9, cz + 7, Blocks.SMOOTH_QUARTZ);
        s.box(x11 + 1, cy + 9, cz - 7, x11 + 7, cy + 9, cz - 7, Blocks.SMOOTH_QUARTZ);
        s.box(x11 + 1, cy + 9, cz + 7, x11 + 7, cy + 9, cz + 7, Blocks.SMOOTH_QUARTZ);
        // Arch haunches framing the central portico entrance bay
        s.set(x11 + 7, cy + 8, cz - 2, Blocks.SMOOTH_QUARTZ);
        s.set(x11 + 7, cy + 8, cz + 2, Blocks.SMOOTH_QUARTZ);
        // Pitched snowy portico gable/pediment with brick-red fascia trim & glowing rose window
        for (int step = 0; step <= 4; step++) {
            s.box(x11 + 1, cy + 10 + step, cz - 7 + step, x11 + 7, cy + 10 + step, cz + 7 - step, Blocks.SNOW_BLOCK);
            s.set(x11 + 7, cy + 10 + step, cz - 7 + step, Blocks.RED_TERRACOTTA);
            s.set(x11 + 7, cy + 10 + step, cz + 7 - step, Blocks.RED_TERRACOTTA);
        }
        s.box(x11 + 7, cy + 11, cz - 1, x11 + 7, cy + 12, cz + 1, Blocks.OCHRE_FROGLIGHT);

        // Supported hanging lanterns directly under the solid portico soffit (y = cy+9) + flanking lamp posts
        s.set(x11 + 6, cy + 8, cz - 4, HANGING_LANTERN);
        s.set(x11 + 6, cy + 8, cz + 4, HANGING_LANTERN);
        s.set(x11 + 2, cy + 8, cz - 4, HANGING_LANTERN);
        s.set(x11 + 2, cy + 8, cz + 4, HANGING_LANTERN);
        s.set(x11 + 8, cy, cz - 7, Blocks.SNOW_BLOCK);
        s.set(x11 + 8, cy, cz + 7, Blocks.SNOW_BLOCK);
        Frost.lamp(s, x11 + 8, cy + 1, cz - 7);
        Frost.lamp(s, x11 + 8, cy + 1, cz + 7);
    }

    private static void hotelTier(Sculpt s, int x0, int x1, int z0, int z1, int y0, int y1,
                                  boolean skipEastFoyer, int foyerZ, boolean balconyParapet) {
        s.box(x0, y0, z0, x1, y1 - 1, z1, Blocks.PACKED_ICE);
        s.clear(x0 + 2, y0, z0 + 2, x1 - 2, y1 - 1, z1 - 2);

        // Blue-ice corner pilasters
        for (int px : new int[] {x0, x1}) {
            for (int pz : new int[] {z0, z1}) {
                s.box(px - 1, y0, pz - 1, px + 1, y1 - 1, pz + 1, Blocks.BLUE_ICE);
            }
        }

        // Warm lit windows on all four walls
        int winY0 = y0 + 2;
        int winY1 = Math.max(winY0 + 2, y1 - 3);
        for (int wz = z0 + 4; wz <= z1 - 4; wz += 5) {
            if (!(skipEastFoyer && Math.abs(wz - foyerZ) <= 6)) {
                s.box(x1, winY0, wz - 1, x1, winY1, wz + 1, Blocks.OCHRE_FROGLIGHT);
                s.box(x1 + 1, winY0 - 1, wz - 1, x1 + 1, winY0 - 1, wz + 1, Blocks.SNOW_BLOCK);
            }
            s.box(x0, winY0, wz - 1, x0, winY1, wz + 1, Blocks.OCHRE_FROGLIGHT);
            s.box(x0 - 1, winY0 - 1, wz - 1, x0 - 1, winY0 - 1, wz + 1, Blocks.SNOW_BLOCK);
        }
        for (int wx = x0 + 4; wx <= x1 - 4; wx += 5) {
            s.box(wx - 1, winY0, z0, wx + 1, winY1, z0, Blocks.OCHRE_FROGLIGHT);
            s.box(wx - 1, winY0 - 1, z0 - 1, wx + 1, winY0 - 1, z0 - 1, Blocks.SNOW_BLOCK);
            s.box(wx - 1, winY0, z1, wx + 1, winY1, z1, Blocks.OCHRE_FROGLIGHT);
            s.box(wx - 1, winY0 - 1, z1 + 1, wx + 1, winY0 - 1, z1 + 1, Blocks.SNOW_BLOCK);
        }

        // Overhanging snow-block floor cornice / terrace cap
        s.box(x0 - 1, y1, z0 - 1, x1 + 1, y1, z1 + 1, Blocks.SNOW_BLOCK);
        if (balconyParapet) {
            // Low snowy balcony parapet around the setback terrace edge
            s.box(x0, y1 + 1, z0, x1, y1 + 1, z1, Blocks.SNOW_BLOCK);
            s.clear(x0 + 1, y1 + 1, z0 + 1, x1 - 1, y1 + 1, z1 - 1);
        }
    }

    /**
     * Arena (0, 0) at LAKE=60: dark silhouette of the final boss under non-melting clear glass-ice at y=58..59 with one
     * faint ochre froglight (§3), and the frozen fountain monument with three arching pale-ice jets (§2).
     * Uses no BLUE_ICE and no meltable ICE in the fight space (§1 Rule 2), with warm flush floor lights for light >= 10 (§1 Rule 3).
     */
    private static void arenaAndFountain(Sculpt s) {
        int y = ColdStorage.LAKE;

        // 1. Dark shape under the arena ice (y = 57..59 solid, transparent LIGHT_BLUE_STAINED_GLASS at y = 60 so it never melts)
        for (int x = -13; x <= 13; x++) {
            for (int z = -13; z <= 13; z++) {
                double d = Math.hypot(x, z);
                if (d <= 12.5) {
                    s.set(x, y - 3, z, Blocks.BLACK_CONCRETE);
                    s.set(x, y - 2, z, Blocks.BLACK_CONCRETE);
                    // Dial ring & ski silhouette at y = 59 right under clear window
                    boolean shape = d <= 9.5 || (Math.abs(x) <= 2 && Math.abs(z) <= 11);
                    s.set(x, y - 1, z, shape ? Blocks.BLACK_CONCRETE : Blocks.DEEPSLATE_TILES);
                    s.set(x, y, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
                }
            }
        }
        // One faint warm light inside the dark shape under the ice (§3)
        s.set(4, y - 1, 3, Blocks.OCHRE_FROGLIGHT);

        // Warm flush floor lights in concentric rings so the entire arena snow floor has light >= 10 (§1 Rule 3)
        int[][] lightRings = {{14, 10}, {21, 14}, {25, 16}};
        for (int[] ring : lightRings) {
            int rad = ring[0], count = ring[1];
            for (int k = 0; k < count; k++) {
                double a = k * Math.PI * 2.0 / count;
                int fx = (int) Math.round(Math.cos(a) * rad);
                int fz = (int) Math.round(Math.sin(a) * rad);
                s.set(fx, y, fz, Blocks.OCHRE_FROGLIGHT);
            }
        }

        // 2. Frozen fountain monument at (0, 60, 0): basin + central column + three arching pale-ice jets (no BLUE_ICE!)
        s.fill(Sdf.cylinder(0.5, 0.5, 4.6, y + 1, y + 1).cut(Sdf.cylinder(0.5, 0.5, 3.2, y, y + 2)),
                Mix.of(Blocks.SMOOTH_QUARTZ));
        s.fill(Sdf.cylinder(0.5, 0.5, 3.2, y + 1, y + 1), Mix.of(Blocks.PACKED_ICE));
        s.fill(Sdf.cylinder(0.5, 0.5, 1.3, y + 1, y + 7), Mix.of(Blocks.PACKED_ICE));
        s.set(0, y + 8, 0, Blocks.SNOW_BLOCK);

        // Three arching pale-ice jets at 120° intervals, each landing on a wool plinth
        double[] angles = {-Math.PI / 2.0, Math.PI / 6.0, 5.0 * Math.PI / 6.0};
        for (double a : angles) {
            double ca = Math.cos(a), sa = Math.sin(a);
            Vec3 p0 = new Vec3(0.5 + ca * 0.6, y + 7.5, 0.5 + sa * 0.6);
            Vec3 p1 = new Vec3(0.5 + ca * 2.2, y + 9.4, 0.5 + sa * 2.2);
            Vec3 p2 = new Vec3(0.5 + ca * 3.5, y + 7.5, 0.5 + sa * 3.5);
            Vec3 p3 = new Vec3(0.5 + ca * 3.8, y + 3.0, 0.5 + sa * 3.8);
            s.fill(Sdf.tube(0.75, p0, p1, p2, p3), Mix.of(Blocks.PACKED_ICE));

            // Wool pedestal at the foot of each jet + warm lantern on the basin rim
            int px = (int) Math.round(ca * 3.8);
            int pz = (int) Math.round(sa * 3.8);
            s.set(px, y + 2, pz, Blocks.SMOOTH_QUARTZ);
            s.set(px, y + 3, pz, Blocks.GOLD_BLOCK);

            int lx = (int) Math.round(Math.cos(a + Math.PI / 3.0) * 4.3);
            int lz = (int) Math.round(Math.sin(a + Math.PI / 3.0) * 4.3);
            s.set(lx, y + 2, lz, Blocks.LANTERN);
        }
    }

    // ---- Entry, Shops, Shrines, Doors -------------------------------------------------------

    /**
     * Open-front garden shed at {@code entry} (0, 66, 130) with sleds leaning against its side walls.
     * Completely open on its north side (z=128) so arrival (0, 67, 130) and the path north (x -3..3, z 118..130)
     * are unobstructed and frame the ship, Snow Globe, and Ice Hotel.
     */
    private static void entryShed(Sculpt s) {
        Plot p = ColdStorage.plot("entry");
        int cx = p.x(), cy = p.y(), cz = p.z(); // (0, 66, 130)

        // Floor inside shed
        s.box(cx - 5, cy, cz - 2, cx + 5, cy, cz + 5, Blocks.SPRUCE_PLANKS);
        // Ensure arrival and north exit path are completely clear
        s.clear(cx - 4, cy + 1, cz - 12, cx + 4, cy + 6, cz + 4);

        // Back wall (south, z = cz + 5 = 135) and side walls (x = -5, x = +5, z = 129..135)
        s.box(cx - 5, cy + 1, cz + 5, cx + 5, cy + 5, cz + 5, Frost.TIMBER);
        s.box(cx - 5, cy + 1, cz - 1, cx - 5, cy + 5, cz + 5, Frost.TIMBER);
        s.box(cx + 5, cy + 1, cz - 1, cx + 5, cy + 5, cz + 5, Frost.TIMBER);

        // Corner log posts
        for (int sx : new int[] {cx - 5, cx + 5}) {
            for (int sz : new int[] {cz - 1, cz + 5}) {
                s.box(sx, cy + 1, sz, sx, cy + 6, sz, Blocks.SPRUCE_LOG);
            }
        }

        // Warm lit windows on side walls & back wall
        s.box(cx - 5, cy + 2, cz + 1, cx - 5, cy + 3, cz + 3, Blocks.OCHRE_FROGLIGHT);
        s.box(cx + 5, cy + 2, cz + 1, cx + 5, cy + 3, cz + 3, Blocks.OCHRE_FROGLIGHT);
        s.box(cx - 2, cy + 2, cz + 5, cx + 2, cy + 3, cz + 5, Blocks.OCHRE_FROGLIGHT);

        // Gabled snowy roof starting at y = cy + 6 (5 full blocks of headroom!)
        for (int step = 0; step <= 5; step++) {
            s.box(cx - 6 + step, cy + 6 + step / 2, cz - 2, cx + 6 - step, cy + 6 + step / 2, cz + 6,
                    step == 0 ? Blocks.SPRUCE_PLANKS : Blocks.SNOW_BLOCK);
        }
        // Brick-red gable trim on the open north fascia
        s.box(cx - 5, cy + 6, cz - 2, cx + 5, cy + 6, cz - 2, Blocks.RED_TERRACOTTA);

        // Warm lanterns hanging from the roof framing the open front
        s.set(cx - 4, cy + 5, cz - 1, HANGING_LANTERN);
        s.set(cx + 4, cy + 5, cz - 1, HANGING_LANTERN);
        s.set(cx, cy + 5, cz + 4, HANGING_LANTERN);

        // Sleds leaning against the outside side walls (well off the north path)
        for (int side : new int[] {-6, 6}) {
            s.box(cx + side, cy + 1, cz + 1, cx + side, cy + 1, cz + 3, Blocks.SPRUCE_SLAB);
            s.box(cx + side, cy + 2, cz + 1, cx + side, cy + 2, cz + 3, Blocks.RED_WOOL);
        }
    }

    /** Snowball fort at {@code combat_shrine} (40, 64, 112), open on its west face toward approach (28, 65, 112). */
    private static void snowballFort(Sculpt s) {
        Plot p = ColdStorage.plot("combat_shrine");
        int cx = p.x(), cy = p.y(), cz = p.z();

        // Circular crenellated snow walls (outer r=8, inner r=6; west edge x=32, 4 blocks east of approach x=28)
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 8.0, cy + 1, cy + 4)
                .cut(Sdf.cylinder(cx + 0.5, cz + 0.5, 6.2, cy, cy + 6)), Frost.SNOW);
        for (int x = cx - 8; x <= cx + 8; x++) {
            for (int z = cz - 8; z <= cz + 8; z++) {
                double d = Math.hypot(x - cx, z - cz);
                if (d >= 6.4 && d <= 8.0) {
                    int seg = (int) Math.floor(Math.atan2(z - cz, x - cx) * 6.0);
                    if (Math.floorMod(seg, 2) == 0) s.set(x, cy + 5, z, Blocks.SNOW_BLOCK);
                }
            }
        }
        // Wide open west entrance facing approach
        s.clear(cx - 9, cy + 1, cz - 2, cx - 5, cy + 6, cz + 2);

        // Central combat shrine plinth & warm corner lanterns
        s.box(cx - 1, cy + 1, cz - 1, cx + 1, cy + 1, cz + 1, Blocks.PACKED_ICE);
        s.set(cx, cy + 2, cz, Blocks.OCHRE_FROGLIGHT);
        s.set(cx - 7, cy + 5, cz - 3, Blocks.LANTERN);
        s.set(cx - 7, cy + 5, cz + 3, Blocks.LANTERN);
        s.set(cx + 7, cy + 5, cz, Blocks.LANTERN);

        // Stacked snowball piles inside the fort
        s.box(cx + 2, cy + 1, cz - 4, cx + 3, cy + 1, cz - 3, Blocks.SNOW_BLOCK);
        s.set(cx + 2, cy + 2, cz - 4, Blocks.SNOW_BLOCK);
        s.box(cx + 2, cy + 1, cz + 3, cx + 3, cy + 1, cz + 4, Blocks.SNOW_BLOCK);
        s.set(cx + 3, cy + 2, cz + 3, Blocks.SNOW_BLOCK);
    }

    /** Cozy timber cocoa hut at {@code cocoa_hut} (-32, 64, 108), open counter facing east approach (-26, 65, 108). */
    private static void cocoaHut(Sculpt s) {
        Plot p = ColdStorage.plot("cocoa_hut");
        int cx = p.x(), cy = p.y(), cz = p.z();

        s.box(cx - 4, cy, cz - 4, cx + 3, cy, cz + 4, Blocks.SPRUCE_PLANKS);
        s.box(cx - 4, cy + 1, cz - 4, cx + 3, cy + 4, cz + 4, Frost.TIMBER);
        s.clear(cx - 3, cy + 1, cz - 3, cx + 2, cy + 4, cz + 3);

        // Open east serving window & counter (x = cx + 3 = -29, 3 blocks west of approach -26)
        s.clear(cx + 3, cy + 2, cz - 2, cx + 3, cy + 3, cz + 2);
        s.box(cx + 3, cy + 1, cz - 2, cx + 3, cy + 1, cz + 2, Blocks.SPRUCE_SLAB);

        // Red-and-white awning over the counter
        for (int z = cz - 3; z <= cz + 3; z++) {
            s.set(cx + 4, cy + 4, z, Math.floorMod(z, 2) == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
        }

        // Warm interior glow & hanging awning lanterns
        s.set(cx - 2, cy + 2, cz, Blocks.OCHRE_FROGLIGHT);
        s.set(cx + 4, cy + 3, cz - 3, HANGING_LANTERN);
        s.set(cx + 4, cy + 3, cz + 3, HANGING_LANTERN);

        // Snowy pitched roof & brick chimney
        for (int step = 0; step <= 4; step++) {
            s.box(cx - 5 + step, cy + 5 + step, cz - 5, cx + 4 - step, cy + 5 + step, cz + 5, Blocks.SNOW_BLOCK);
        }
        s.box(cx - 3, cy + 5, cz - 3, cx - 2, cy + 10, cz - 2, Blocks.BRICKS);
    }

    /**
     * Fishing hut on the ice at {@code shop} (-56, 60, 40), open doorway facing east approach (-47, 61, 40),
     * with a safe 1-block-deep ice fishing hole and line in the floor.
     */
    private static void fishingHut(Sculpt s) {
        Plot p = ColdStorage.plot("shop");
        int cx = p.x(), cy = p.y(), cz = p.z();

        s.box(cx - 5, cy, cz - 4, cx + 5, cy, cz + 4, Blocks.SPRUCE_PLANKS);
        s.box(cx - 5, cy + 1, cz - 4, cx + 5, cy + 4, cz + 4, Frost.TIMBER);
        s.clear(cx - 4, cy + 1, cz - 3, cx + 4, cy + 4, cz + 3);

        // Safe 1-block-deep fishing hole in the floor over solid BLACK_CONCRETE bed
        s.box(cx - 1, cy - 2, cz - 1, cx, cy - 2, cz, Blocks.BLACK_CONCRETE);
        s.box(cx - 1, cy - 1, cz - 1, cx, cy, cz, Blocks.WATER);
        // Fishing rod & line over the hole
        s.box(cx - 2, cy + 1, cz, cx - 2, cy + 3, cz, Blocks.SPRUCE_FENCE);
        s.set(cx - 1, cy + 3, cz, Blocks.SPRUCE_SLAB);
        s.box(cx - 1, cy + 1, cz, cx - 1, cy + 2, cz, Blocks.CHAIN);

        // Open east doorway (x = cx + 5 = -51, 4 blocks west of approach -47)
        s.clear(cx + 5, cy + 1, cz - 1, cx + 5, cy + 3, cz + 1);
        Frost.lamp(s, cx + 6, cy + 1, cz - 3);
        Frost.lamp(s, cx + 6, cy + 1, cz + 3);
        // Warm windows
        s.box(cx - 2, cy + 2, cz + 4, cx + 2, cy + 3, cz + 4, Blocks.OCHRE_FROGLIGHT);
        s.box(cx - 2, cy + 2, cz - 4, cx + 2, cy + 3, cz - 4, Blocks.OCHRE_FROGLIGHT);

        // Snowy pitched roof & brick chimney
        for (int step = 0; step <= 4; step++) {
            s.box(cx - 6, cy + 5 + step, cz - 5 + step, cx + 6, cy + 5 + step, cz + 5 - step, Blocks.SNOW_BLOCK);
        }
        s.box(cx - 4, cy + 5, cz - 3, cx - 3, cy + 10, cz - 2, Blocks.RED_TERRACOTTA);
    }

    /** Four insulated cold-room doors in snow banks, each with a big lever and warm lamp over it (§2). */
    private static void coldDoors(Sculpt s) {
        for (String id : new String[] {"door_west", "door_east", "door_north", "door_high"}) {
            coldDoor(s, ColdStorage.plot(id));
        }
    }

    private static void coldDoor(Sculpt s, Plot p) {
        Direction front = p.faces();
        Direction back = front.getOpposite();
        Direction right = front.getClockWise();
        int fx = front.getStepX(), fz = front.getStepZ();
        int rx = right.getStepX(), rz = right.getStepZ();

        // Set the door face 2 blocks behind plot center so there is generous gathering space before approach()
        int ox = p.x() - fx * 2;
        int oy = p.y();
        int oz = p.z() - fz * 2;

        // Larger sculptural snow bank hugging and framing the cold-room door (w = -8..8, depth 0..6, height up to 12)
        for (int w = -8; w <= 8; w++) {
            double normW = Math.abs(w) / 8.0;
            for (int d = 0; d <= 6; d++) {
                int bankH = Math.max(2, (int) Math.round(12.0 * Math.max(0.20, 1.0 - 0.72 * normW * normW) - d * 0.45));
                int bx = ox + rx * w + back.getStepX() * d;
                int bz = oz + rz * w + back.getStepZ() * d;
                for (int h = 0; h <= bankH; h++) {
                    boolean snowSurface = h >= bankH - 1 || (d == 0 && Math.abs(w) >= 5);
                    s.set(bx, oy + h, bz, snowSurface ? Blocks.SNOW_BLOCK : Blocks.PACKED_ICE);
                }
            }
            // Outer snow cheek drifts stepping forward at w = ±6..±8 so the bank hugs the doorway in 3D
            if (Math.abs(w) >= 6) {
                int cheekH = Math.max(2, 10 - Math.abs(w));
                int cx = ox + rx * w + fx;
                int cz = oz + rz * w + fz;
                for (int h = 0; h <= cheekH; h++) {
                    s.set(cx, oy + h, cz, Blocks.SNOW_BLOCK);
                }
            }
        }

        // Heavy bright iron & smooth-quartz surround (w = -4..4, h = 1..10) + bold brick-red door leaf (w = -3..3, h = 1..9)
        for (int w = -4; w <= 4; w++) {
            for (int h = 1; h <= 10; h++) {
                boolean frame = Math.abs(w) == 4 || h == 10;
                int dx = ox + rx * w;
                int dz = oz + rz * w;
                Block b;
                if (frame) {
                    boolean ironAccent = (Math.abs(w) == 4 && (h == 1 || h == 10)) || (h == 10 && Math.abs(w) == 3);
                    b = ironAccent ? Blocks.IRON_BLOCK : Blocks.SMOOTH_QUARTZ;
                } else if (w == 0 && (h == 4 || h == 5)) {
                    b = Blocks.IRON_BLOCK; // heavy central latch plate
                } else if (h == 3 || h == 6 || h == 9) {
                    b = Blocks.DEEPSLATE_TILES; // dark horizontal reinforcement bands
                } else {
                    b = Blocks.RED_CONCRETE;
                }
                s.set(dx, oy + h, dz, b);
                s.set(dx + back.getStepX(), oy + h, dz + back.getStepZ(), Blocks.IRON_BLOCK);
            }
        }

        // Proud doorway frame jambs, bright OCHRE_FROGLIGHT lintel bar (w = -2..2), and supported hanging lanterns
        for (int side : new int[] {-4, 4}) {
            int jx = ox + rx * side + fx;
            int jz = oz + rz * side + fz;
            for (int h = 1; h <= 10; h++) {
                s.set(jx, oy + h, jz, (h == 1 || h == 10) ? Blocks.IRON_BLOCK : Blocks.SMOOTH_QUARTZ);
            }
        }
        for (int w = -2; w <= 2; w++) {
            s.set(ox + fx + rx * w, oy + 10, oz + fz + rz * w, Blocks.OCHRE_FROGLIGHT);
        }
        for (int side : new int[] {-3, 3}) {
            s.set(ox + fx + rx * side, oy + 10, oz + fz + rz * side, Blocks.IRON_BLOCK);
            s.set(ox + fx + rx * side, oy + 9, oz + fz + rz * side, HANGING_LANTERN);
        }
        for (int w = -4; w <= 4; w++) {
            s.set(ox + fx + rx * w, oy + 11, oz + fz + rz * w, Blocks.SNOW_BLOCK);
        }

        // Two tall warm lantern brazier posts flanking the doorway at w = ±5 (standing on solid ground)
        for (int side : new int[] {-5, 5}) {
            int px = ox + rx * side + fx * 2;
            int pz = oz + rz * side + fz * 2;
            s.set(px, oy, pz, Blocks.SNOW_BLOCK);
            s.set(px, oy + 1, pz, Blocks.SMOOTH_QUARTZ);
            s.set(px, oy + 2, pz, Blocks.SPRUCE_FENCE);
            s.set(px, oy + 3, pz, Blocks.SPRUCE_FENCE);
            s.set(px, oy + 4, pz, Blocks.SPRUCE_FENCE);
            s.set(px, oy + 5, pz, Blocks.OCHRE_FROGLIGHT);
            s.set(px, oy + 6, pz, Blocks.LANTERN);
        }

        // Big lever on an iron housing to the right of the door
        int lx = ox + rx * 4 + fx * 2;
        int lz = oz + rz * 4 + fz * 2;
        s.set(lx, oy, lz, Blocks.SNOW_BLOCK);
        s.set(lx, oy + 1, lz, Blocks.IRON_BLOCK);
        s.set(lx, oy + 2, lz, Blocks.IRON_BLOCK);
        s.set(lx, oy + 3, lz, Blocks.LEVER.defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, front));
    }

    /** Mountain shrine and Reroll shrine plinths on snow aprons on the ice (§2). */
    private static void shrines(Sculpt s) {
        shrinePlinth(s, ColdStorage.plot("mountain_shrine"), 4, Blocks.PACKED_ICE);
        shrinePlinth(s, ColdStorage.plot("reroll_shrine"), 3, Blocks.POLISHED_ANDESITE);
    }

    private static void shrinePlinth(Sculpt s, Plot p, int apronR, Block body) {
        int cx = p.x(), cy = p.y(), cz = p.z();
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, apronR, cy, cy), Frost.SNOW);
        s.box(cx - 1, cy + 1, cz - 1, cx + 1, cy + 1, cz + 1, body);
        s.set(cx, cy + 2, cz, Blocks.SMOOTH_QUARTZ);
        s.set(cx, cy + 3, cz, Blocks.OCHRE_FROGLIGHT);

        // Flanking warm lantern posts on the side away from the approach
        Direction back = p.faces().getOpposite();
        Direction right = p.faces().getClockWise();
        Frost.lamp(s, cx + back.getStepX() * 2 + right.getStepX() * 2, cy + 1, cz + back.getStepZ() * 2 + right.getStepZ() * 2);
        Frost.lamp(s, cx + back.getStepX() * 2 - right.getStepX() * 2, cy + 1, cz + back.getStepZ() * 2 - right.getStepZ() * 2);
    }

    // ---- §9 Environmental Touches (Claude & Grok) -------------------------------------------

    /**
     * Claude is still building (§9): a giant headless snowman in spruce scaffolding on the west lake,
     * off-road and off-plot at (-42, 60, -22), with its carrot-nosed head resting on open ice beside it at (-35, 60, -16).
     */
    private static void claudeSnowman(Site site, Sculpt s, Land land) {
        int cx = -42, cz = -22;
        int cy = Math.max(ColdStorage.LAKE, land.top(cx, cz));

        // Bottom and middle snowballs (no head!)
        s.fill(Sdf.sphere(cx + 0.5, cy + 5.5, cz + 0.5, 5.4), Frost.SNOW);
        s.fill(Sdf.sphere(cx + 0.5, cy + 13.0, cz + 0.5, 3.9), Frost.SNOW);
        // Coal buttons facing south-east toward the entry
        for (int by : new int[] {cy + 11, cy + 13, cy + 15}) {
            s.set(cx, by, cz + 4, Blocks.COAL_BLOCK);
        }

        // The head lying beside it on open lake ice at (-35, cy, -16) with coal eyes and an orange carrot nose
        int hx = -35, hz = -16;
        s.fill(Sdf.sphere(hx + 0.5, cy + 2.8, hz + 0.5, 2.7), Frost.SNOW);
        s.set(hx - 1, cy + 4, hz + 3, Blocks.COAL_BLOCK);
        s.set(hx + 1, cy + 4, hz + 3, Blocks.COAL_BLOCK);
        s.box(hx, cy + 3, hz + 3, hx, cy + 3, hz + 5, Blocks.ORANGE_CONCRETE);
        site.sights.put("snowman_head", new Vec3(hx + 0.5, cy + 1, hz + 6.5));

        // Spruce scaffolding frame around the headless snowman
        int x0 = cx - 7, x1 = cx + 7, z0 = cz - 7, z1 = cz + 7;
        for (int px : new int[] {x0, x1}) {
            for (int pz : new int[] {z0, z1}) {
                s.box(px, cy + 1, pz, px, cy + 19, pz, Blocks.SPRUCE_FENCE);
                s.set(px, cy + 20, pz, Blocks.LANTERN);
            }
        }
        for (int wy : new int[] {cy + 8, cy + 15}) {
            s.box(x0, wy, z0, x1, wy, z0, Blocks.SPRUCE_PLANKS);
            s.box(x0, wy, z1, x1, wy, z1, Blocks.SPRUCE_PLANKS);
            s.box(x0, wy, z0, x0, wy, z1, Blocks.SPRUCE_PLANKS);
            s.box(x1, wy, z0, x1, wy, z1, Blocks.SPRUCE_PLANKS);
        }
    }

    /**
     * Grok was here (§9): five identical flat-gray snowmen in a neat row on a poured concrete slab on the
     * east shore, off-road and off-plot at (62, y, 68), lit by the ONLY cold sea lanterns in the level.
     *
     * @return where to stand and look at them
     */
    private static Vec3 grokSnowmen(Sculpt s, Land land) {
        int cx = 62, cz = 68;
        int baseY = ColdStorage.LAKE;
        for (int x = cx - 10; x <= cx + 10; x++) {
            for (int z = cz - 4; z <= cz + 4; z++) {
                int t = land.top(x, z);
                if (t != Land.NONE && t > baseY) baseY = t;
            }
        }

        // Flat gray concrete slab anchored cleanly down to lake level so nothing floats
        s.box(cx - 10, ColdStorage.LAKE - 1, cz - 4, cx + 10, baseY, cz + 4, Blocks.GRAY_CONCRETE);
        s.clear(cx - 10, baseY + 1, cz - 4, cx + 10, baseY + 10, cz + 4);

        // Five identical flat-gray snowmen spaced 4 blocks apart
        for (int i = -2; i <= 2; i++) {
            int sx = cx + i * 4;
            int sz = cz - 1;
            s.box(sx - 1, baseY + 1, sz - 1, sx + 1, baseY + 3, sz + 1, Blocks.LIGHT_GRAY_CONCRETE);
            s.box(sx - 1, baseY + 4, sz - 1, sx + 1, baseY + 5, sz + 1, Blocks.LIGHT_GRAY_CONCRETE);
            s.set(sx, baseY + 6, sz, Blocks.LIGHT_GRAY_CONCRETE);
            s.set(sx, baseY + 7, sz, Blocks.BLACK_CONCRETE); // flat gray/black hat
            s.set(sx, baseY + 4, sz + 1, Blocks.GRAY_CONCRETE);
        }

        // Cold white sea-lantern posts flanking the concrete slab (the ONLY cold lamps in Cold Storage)
        for (int lx : new int[] {cx - 9, cx + 9}) {
            s.box(lx, baseY + 1, cz + 3, lx, baseY + 3, cz + 3, Blocks.IRON_BARS);
            s.set(lx, baseY + 4, cz + 3, Blocks.SEA_LANTERN);
        }
        return new Vec3(cx + 0.5, baseY + 1, cz + 2.5);
    }
}
