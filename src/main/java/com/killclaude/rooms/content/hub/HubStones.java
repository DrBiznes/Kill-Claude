package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Wilds;
import com.killclaude.run.RunModifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The stones (docs/HUB.md §2f): where the modifiers of a run will be. A ring of nine giants in a hollow, with a socket in the
 * inner face of each, and nobody built it. Greed's stands opposite the way in and is the one that is awake. Nothing here does
 * anything yet. All positions are level coordinates.
 */
public final class HubStones {
    private HubStones() {}

    private static final Plot PLOT = Homestead.plot("stones");
    private static final int CX = PLOT.x(), CZ = PLOT.z(), G = PLOT.y(), F = G + 1;

    /** The altar stone in the middle of the ring. */
    public static final BlockPos MIDDLE = new BlockPos(CX, F, CZ);

    /**
     * One standing stone.
     *
     * @param socket   the hollow in its inner face, at eye height
     * @param faces    which way that opens, towards the middle
     * @param modifier whose it is, or null while it is blank
     */
    public record Stone(BlockPos socket, Direction faces, @Nullable RunModifier modifier) {}

    /**
     * How a stone looks from the middle of the ring, top course first, five columns with the socket in the third. {@code X} stone,
     * {@code /} and {@code \} a sloping shoulder, {@code q} and {@code p} the same under an overhang, {@code _} half a block,
     * {@code S} the socket, {@code C} and {@code P} the worked stone over and under it, {@code g} and {@code G} gold.
     *
     * @param at     where its socket column stands, from the middle of the ring
     * @param faces  the inner face
     * @param whole  keeps a level top for a lintel
     */
    private record Shape(int x, int z, Direction faces, boolean whole, String... rows) {}

    /** Greed's first, then round to the east. Two and three, four and five, eight and nine carry a lintel; six and seven lost theirs. */
    private static final Shape[] SHAPES = {
            new Shape(0, -9, Direction.SOUTH, false,
                    "../\\.",
                    "./gX.",
                    ".XgX.",
                    ".XXg\\",
                    ".XXgX",
                    ".XgXX",
                    ".XXg.",
                    ".XgXX",
                    ".XGXX",
                    "XXSXX",
                    "XXPX\\"),
            new Shape(6, -7, Direction.SOUTH, true,
                    ".XX..",
                    ".XX..",
                    ".XXp.",
                    ".XXX.",
                    ".XXX.",
                    ".XCX.",
                    ".XSX.",
                    "XXPX."),
            new Shape(9, -2, Direction.WEST, true,
                    "..XX.",
                    "..XX.",
                    ".qXX.",
                    ".XXX.",
                    "..XX.",
                    ".XCX.",
                    ".XSX.",
                    ".XPX\\"),
            new Shape(8, 4, Direction.WEST, true,
                    ".XX..",
                    ".XXp.",
                    ".XXX.",
                    ".XX..",
                    ".XCX.",
                    ".XSX.",
                    "/XPX."),
            new Shape(3, 8, Direction.NORTH, true,
                    "..XX.",
                    ".qXX.",
                    ".XXX.",
                    "..XX.",
                    ".XCX.",
                    ".XSX.",
                    ".XPX\\"),
            new Shape(-3, 8, Direction.NORTH, false,
                    ".\\...",
                    ".XX..",
                    ".XX..",
                    ".XXX.",
                    ".XCX.",
                    ".XSX.",
                    "XXPX."),
            new Shape(-8, 4, Direction.EAST, false,
                    "..X_.",
                    "./XX.",
                    ".XCX.",
                    ".XSX.",
                    ".XPX\\"),
            new Shape(-9, -2, Direction.EAST, true,
                    ".XX..",
                    ".XXp.",
                    ".XXX.",
                    ".XX..",
                    ".XX..",
                    ".XCX.",
                    ".XSX.",
                    "XXPX."),
            new Shape(-6, -7, Direction.SOUTH, true,
                    "..XX.",
                    "..XX.",
                    ".qXX.",
                    ".XXX.",
                    "..XX.",
                    ".XCX.",
                    ".XSX\\",
                    ".XPXX")};

    /** Every stone, Greed's first. */
    public static final List<Stone> STONES = stones();

    private static List<Stone> stones() {
        List<Stone> out = new ArrayList<>();
        for (int i = 0; i < SHAPES.length; i++) {
            Shape shape = SHAPES[i];
            out.add(new Stone(new BlockPos(CX + shape.x, F + 1, CZ + shape.z), shape.faces, i == 0 ? RunModifier.GREED : null));
        }
        return List.copyOf(out);
    }

    // ---- What they are made of -----------------------------------------------------------------

    private record Rock(Block full, Block stair, Block slab) {}

    private static final Rock TUFF = new Rock(Blocks.TUFF, Blocks.TUFF_STAIRS, Blocks.TUFF_SLAB),
            ANDESITE = new Rock(Blocks.ANDESITE, Blocks.ANDESITE_STAIRS, Blocks.ANDESITE_SLAB),
            MOSSY = new Rock(Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.MOSSY_COBBLESTONE_SLAB),
            DEEP = new Rock(Blocks.COBBLED_DEEPSLATE, Blocks.COBBLED_DEEPSLATE_STAIRS, Blocks.COBBLED_DEEPSLATE_SLAB);

    private static final Mix BOULDER = Mix.patches(Blocks.TUFF, 5, Blocks.ANDESITE, 3, Blocks.MOSSY_COBBLESTONE, 2, Blocks.STONE, 1);

    /** A block of a stone before it has a material. */
    private record Cell(char kind, Direction high) {}

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        floor(s);
        grooves(s);
        Map<BlockPos, Cell> cells = new LinkedHashMap<>();
        for (Shape shape : SHAPES) standing(cells, shape);
        // The first version of the land has one lintel that was put down a block to the side.
        lintel(cells, 1, 2, F + 8, 0, 0);
        lintel(cells, 3, 4, F + 7, 0, 0);
        lintel(cells, 7, 8, F + 8, before ? -1 : 0, 0);
        fallen(cells);
        flat(cells);
        cells.forEach((at, cell) -> s.set(at.getX(), at.getY(), at.getZ(), material(s, cells, at, cell)));
        sockets(s);
        greed(s);
        altar(s);
        overgrowth(s, cells);
        around(s);
        light(s);
        site.labels.put("stonekeeper", Site.mid(CX + 3, F, CZ + 1));
        site.arrival("stones", CX + 0.5, F, CZ + 9.5, 180);
        site.camera("stones_out", CX + 3, G + 15, CZ + 22, CX, G + 2, CZ - 2);
        site.camera("stones_in", CX + 0.5, F + 1.6, CZ + 8.5, CX + 0.5, F + 3, CZ - 8);
        site.camera("stones_greed", CX + 2.5, F + 1.6, CZ - 3, CX + 0.5, F + 3.2, CZ - 9);
        site.camera("stones_top", CX + 0.5, G + 29, CZ + 8, CX + 0.5, G, CZ - 1);
        site.camera("stones_road", CX + 0.5, 123.5, -6, CX + 0.5, F + 2, CZ);
    }

    // ---- The ground ------------------------------------------------------------------------------

    private static double far(int x, int z) {
        return Math.hypot(x - CX, z - CZ);
    }

    private static void floor(Sculpt s) {
        for (int x = CX - 12; x <= CX + 12; x++) {
            for (int z = CZ - 12; z <= CZ + 12; z++) {
                double d = far(x, z);
                if (d > 11.6 || !(Wilds.soil(s.v.at(x, G, z)) || s.v.at(x, G, z).is(Blocks.ROOTED_DIRT)) || s.v.isFull(x, F, z)) continue;
                s.clear(x, F, z, x, F + 1, z);
                double patch = Noise.at(s.seed + 2200, x / 4.0, 0, z / 4.0);
                s.set(x, G, z, d > 7 && patch > 0.6 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK);
                // Worn earth where people have come in.
                if (Math.abs(x - CX) <= 1 && z - CZ >= 4 && s.roll(x, G, z, 2202) < (x == CX ? 0.85 : 0.35)) s.set(x, G, z, s.roll(x, G, z, 2203) < 0.6 ? Blocks.COARSE_DIRT : Blocks.ROOTED_DIRT);
            }
        }
    }

    /** The ring round the altar and a groove to every stone, all of it flush with the grass. */
    private static void grooves(Sculpt s) {
        for (int x = CX - 5; x <= CX + 5; x++) {
            for (int z = CZ - 5; z <= CZ + 5; z++) {
                double d = far(x, z);
                if (d > 3.3 && d < 4.4) groove(s, x, z, 0.08);
            }
        }
        for (Shape shape : SHAPES) {
            // A block for every step along the longer way, so that it stays one block wide.
            int tx = shape.x + shape.faces.getStepX(), tz = shape.z + shape.faces.getStepZ(), n = Math.max(Math.abs(tx), Math.abs(tz));
            for (int i = 1; i <= n; i++) {
                int x = CX + Math.round(tx * i / (float) n), z = CZ + Math.round(tz * i / (float) n);
                if (far(x, z) >= 4.4) groove(s, x, z, 0.1);
            }
        }
    }

    private static void groove(Sculpt s, int x, int z, double lost) {
        if (s.roll(x, G, z, 2210) < lost) return;
        double k = s.roll(x, G, z, 2211);
        s.set(x, G, z, k < 0.45 ? Blocks.COBBLED_DEEPSLATE : k < 0.8 ? Blocks.TUFF : Blocks.MOSSY_COBBLESTONE);
    }

    // ---- The stones ------------------------------------------------------------------------------

    private static void standing(Map<BlockPos, Cell> cells, Shape shape) {
        Direction out = shape.faces.getOpposite(), right = out.getClockWise();
        int high = shape.rows.length;
        for (int row = -2; row < high; row++) {
            String course = shape.rows[high - 1 - Math.max(0, row)];
            for (int i = 0; i < course.length(); i++) {
                char kind = course.charAt(i);
                if (kind == '.') continue;
                if (row < 0 && kind != 'X') kind = 'X';
                BlockPos front = new BlockPos(CX + shape.x, F + row, CZ + shape.z).relative(right, i - 2);
                cells.put(front, new Cell(kind, kind == '\\' || kind == 'p' ? right.getOpposite() : right));
                // The back is plainer, and slopes away where nothing has to rest on it.
                if (!shape.whole && row >= high - 1) continue;
                char back = "CPSgG".indexOf(kind) >= 0 ? 'X' : kind;
                if (!shape.whole && row == high - 2 && back == 'X') back = 'v';
                cells.put(front.relative(out), new Cell(back, back == 'v' ? shape.faces : cells.get(front).high));
            }
        }
        // A rib up the outside, so that no socket shows through and no stone is a flat slab.
        for (int row = -2; row <= 3; row++) {
            BlockPos rib = new BlockPos(CX + shape.x, F + row, CZ + shape.z).relative(out, 2);
            cells.put(rib, new Cell(row == 3 ? 'v' : 'X', shape.faces));
            if (row <= 0) cells.put(rib.relative(right, shape.x < 0 ? 1 : -1), new Cell(row == 0 ? '_' : 'X', shape.faces));
        }
    }

    /** A beam from the top of one stone to the top of another, a block proud at both ends. */
    private static void lintel(Map<BlockPos, Cell> cells, int a, int b, int y, int shiftX, int shiftZ) {
        double[] from = top(SHAPES[a]), to = top(SHAPES[b]);
        double dx = to[0] - from[0], dz = to[1] - from[1], len = Math.hypot(dx, dz), ux = dx / len, uz = dz / len;
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                double t = (x - from[0]) * ux + (z - from[1]) * uz, side = Math.abs((x - from[0]) * uz - (z - from[1]) * ux);
                if (t < -1.3 || t > len + 1.3 || side > 0.9) continue;
                cells.put(new BlockPos(CX + x + shiftX, y, CZ + z + shiftZ), new Cell('X', Direction.NORTH));
            }
        }
    }

    private static double[] top(Shape shape) {
        return new double[] {shape.x - shape.faces.getStepX() * 0.5, shape.z - shape.faces.getStepZ() * 0.5};
    }

    /** The lintel the two in the south-west dropped, inside the ring: one end still up, the other gone into the grass. */
    private static void fallen(Map<BlockPos, Cell> cells) {
        String[] line = {"__XXX/", ".XXXX\\"};
        for (int w = 0; w < 2; w++) {
            for (int i = 0; i < line[w].length(); i++) {
                char kind = line[w].charAt(i);
                if (kind == '.') continue;
                // It runs askew, a step to the south every third block.
                BlockPos at = new BlockPos(CX - 8 + i, F, CZ + w + i / 3);
                cells.put(at, new Cell(kind, kind == '\\' ? Direction.WEST : Direction.EAST));
                if (w == 0 && i == 4) cells.put(at.above(), new Cell('_', Direction.EAST));
            }
        }
    }

    /** One lies flat in the north-east, low enough to sit on. */
    private static void flat(Map<BlockPos, Cell> cells) {
        String[] plan = {"_XXX_", "XXXX_"};
        for (int w = 0; w < plan.length; w++) {
            for (int i = 0; i < plan[w].length(); i++) cells.put(new BlockPos(CX + 2 + i, F, CZ - 5 + w + i / 3), new Cell(plan[w].charAt(i), Direction.NORTH));
        }
    }

    private static BlockState material(Sculpt s, Map<BlockPos, Cell> cells, BlockPos at, Cell cell) {
        int x = at.getX(), y = at.getY(), z = at.getZ();
        switch (cell.kind) {
            case 'S': return Sculpt.AIR;
            case 'C': return Blocks.CHISELED_TUFF.defaultBlockState();
            case 'P': return Blocks.POLISHED_TUFF.defaultBlockState();
            case 'g': return Blocks.DEEPSLATE_GOLD_ORE.defaultBlockState();
            case 'G': return Blocks.RAW_GOLD_BLOCK.defaultBlockState();
            default:
        }
        double patch = Noise.at(s.seed + 2220, x / 2.6, y / 2.6, z / 2.6), k = s.roll(x, y, z, 2221);
        Rock rock = patch < 0.24 ? ANDESITE : patch > 0.82 ? MOSSY : TUFF;
        boolean north = !cells.containsKey(at.north());
        // Only what stands has a dark foot; what lies in the grass is the same stone all over.
        boolean stands = cells.containsKey(at.above(2));
        if (stands && y <= F) rock = k < 0.45 ? DEEP : k < 0.7 ? MOSSY : rock;
        else if (stands && y == F + 1 && k < 0.2) rock = DEEP;
        if (north && Noise.at(s.seed + 2222, x / 3.0, y / 3.0, z / 3.0) > 0.55) rock = MOSSY;
        return switch (cell.kind) {
            case '/', '\\', 'v' -> stairs(rock.stair, cell.high, false);
            case 'q', 'p' -> stairs(rock.stair, cell.high, true);
            case '_' -> slab(rock.slab, false);
            default -> rock.full.defaultBlockState();
        };
    }

    /** Dark behind, empty in front. */
    private static void sockets(Sculpt s) {
        for (Stone stone : STONES) {
            BlockPos at = stone.socket, back = at.relative(stone.faces.getOpposite());
            s.set(at.getX(), at.getY(), at.getZ(), Sculpt.AIR);
            s.set(back.getX(), back.getY(), back.getZ(), Blocks.BLACKSTONE);
        }
    }

    /** A small chest in the hollow, which the stone over it holds shut, and what has spilled from the crack. */
    private static void greed(Sculpt s) {
        Stone greed = STONES.getFirst();
        BlockPos at = greed.socket;
        s.set(at.getX(), at.getY(), at.getZ(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, greed.faces));
        s.set(at.getX(), F, at.getZ(), Blocks.RAW_GOLD_BLOCK);
        BlockPos foot = at.below().relative(greed.faces);
        s.set(foot.getX(), F, foot.getZ(), candles(1));
        s.set(foot.getX() - 1, F, foot.getZ(), candles(2));
        s.set(foot.getX() + 1, F, foot.getZ(), candles(3));
        s.set(foot.getX() + 1, G, foot.getZ(), Blocks.DEEPSLATE_GOLD_ORE);
        s.set(at.getX(), G, at.getZ() + 2, Blocks.DEEPSLATE_GOLD_ORE);
    }

    private static BlockState candles(int n) {
        return Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, n).setValue(BlockStateProperties.LIT, true);
    }

    private static void altar(Sculpt s) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int x = CX + dx, z = CZ + dz, ax = Math.abs(dx), az = Math.abs(dz);
                if (ax + az > 2) continue;
                s.set(x, G, z, Blocks.TUFF);
                if (ax + az == 0) s.set(x, F, z, Blocks.CHISELED_TUFF);
                else if (ax + az == 1) s.set(x, F, z, Blocks.POLISHED_TUFF);
                else if (ax == 1) s.set(x, F, z, slab(Blocks.TUFF_SLAB, false));
                else s.set(x, F, z, stairs(Blocks.TUFF_STAIRS, dx < 0 ? Direction.EAST : dx > 0 ? Direction.WEST : dz < 0 ? Direction.SOUTH : Direction.NORTH, false));
            }
        }
        // Somebody has been putting candles down.
        s.set(CX, F + 1, CZ, candles(3));
        s.set(CX - 1, F + 1, CZ, candles(1));
        s.set(CX, F + 1, CZ + 1, Blocks.MOSS_CARPET);
    }

    /** Moss on their heads, vines down their north sides, lichen at their feet. */
    private static void overgrowth(Sculpt s, Map<BlockPos, Cell> cells) {
        for (Map.Entry<BlockPos, Cell> entry : cells.entrySet()) {
            BlockPos at = entry.getKey();
            int x = at.getX(), y = at.getY(), z = at.getZ();
            if (entry.getValue().kind != 'X') continue;
            if (!cells.containsKey(at.above()) && y > F && s.v.isAir(x, y + 1, z) && s.roll(x, y, z, 2230) < 0.3) s.set(x, y + 1, z, Blocks.MOSS_CARPET);
            if (y >= F + 3 && !cells.containsKey(at.north()) && s.v.isAir(x, y, z - 1) && s.roll(x, 0, z, 2231) < 0.42 && s.roll(x, y, z, 2232) < 0.7) {
                int down = 1 + (int) (s.roll(x, y, z, 2233) * 3);
                for (int k = 0; k < down && y - k > F && s.v.isAir(x, y - k, z - 1); k++) s.set(x, y - k, z - 1, Blocks.VINE.defaultBlockState().setValue(PipeBlock.SOUTH, true));
            }
            if (y >= F && y <= F + 2) {
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int px = x + d.getStepX(), pz = z + d.getStepZ();
                    if (!s.v.isAir(px, y, pz) || s.roll(px, y, pz, 2234) > 0.07 || nearSocket(px, y, pz)) continue;
                    s.set(px, y, pz, Blocks.GLOW_LICHEN.defaultBlockState().setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d.getOpposite()), true));
                }
            }
        }
    }

    private static boolean nearSocket(int x, int y, int z) {
        BlockPos at = new BlockPos(x, y, z);
        return STONES.stream().anyMatch(stone -> stone.socket.distManhattan(at) < 3);
    }

    // ---- Round the ring --------------------------------------------------------------------------

    private static void around(Sculpt s) {
        // A low bank of earth, open to the way in and to the pond.
        for (int x = CX - 13; x <= CX + 13; x++) {
            for (int z = CZ - 13; z <= CZ + 13; z++) {
                double d = far(x, z);
                if (d < 11.4 || d > 13 || Math.abs(x - CX) < 4 && z > CZ || x > CX + 8 && z < CZ + 3 && z > CZ - 9) continue;
                if (s.top(x, z, F + 8, G - 3) != G || !Wilds.soil(s.v.at(x, G, z)) || !s.v.isAir(x, F, z) || Noise.at(s.seed + 2240, x / 3.5, 0, z / 3.5) < 0.36) continue;
                s.set(x, F, z, Blocks.GRASS_BLOCK);
            }
        }
        // Boulders of the same stone, up the slopes.
        double[][] rocks = {{-13, -5, 1.7}, {-12, -10, 1.1}, {-7, -13, 1.5}, {8, -13, 1.9}, {11, -10, 1.0}, {-14, 7, 1.2}, {10, 11, 1.4}, {-8, 13, 0.9}};
        for (double[] rock : rocks) {
            int x = CX + (int) rock[0], z = CZ + (int) rock[1], y = s.top(x, z, G + 20, G - 3);
            double r = rock[2];
            if (y == Integer.MIN_VALUE) continue;
            s.fill(Sdf.ellipsoid(x + 0.5, y + 0.8, z + 0.5, r * 1.25, r, r).rough(s.seed + x * 31L + z, 2.2, r * 0.25), BOULDER);
            s.paintTops(x - 3, y, z - 3, x + 3, y + 4, z + 3, 0.45, 2241, Mix.of(Blocks.MOSS_BLOCK));
        }
        marker(s);
        // Long grass, ferns and mushrooms: thick outside the stones, thin inside.
        for (int x = CX - 14; x <= CX + 14; x++) {
            for (int z = CZ - 14; z <= CZ + 14; z++) {
                double d = far(x, z);
                int y = s.top(x, z, G + 10, G - 2);
                if (d > 14 || y == Integer.MIN_VALUE || !s.v.isAir(x, y + 1, z)) continue;
                BlockState there = s.v.at(x, y, z);
                if (!(there.is(Blocks.GRASS_BLOCK) || there.is(Blocks.MOSS_BLOCK)) || Math.abs(x - CX) <= 1 && z - CZ > 3 || d > 14) continue;
                double k = s.roll(x, y, z, 2250), thick = d > 10 ? 0.4 : d > 6 ? 0.12 : 0.03;
                if (k > thick) continue;
                if (k < thick * 0.1 && d > 11) com.killclaude.rooms.style.Garden.tall(s, x, y + 1, z, Blocks.LARGE_FERN);
                else if (k < thick * 0.2 && d > 11) com.killclaude.rooms.style.Garden.tall(s, x, y + 1, z, Blocks.TALL_GRASS);
                else if (k < thick * 0.3) s.set(x, y + 1, z, Blocks.FERN);
                else if (k < thick * 0.34) s.set(x, y + 1, z, s.roll(x, y, z, 2251) < 0.5 ? Blocks.BROWN_MUSHROOM : Blocks.RED_MUSHROOM);
                else s.set(x, y + 1, z, Blocks.SHORT_GRASS);
            }
        }
    }

    /** A lone one on the rim, where the trail starts down. */
    private static void marker(Sculpt s) {
        int x = CX + 3, z = CZ + 15, y = s.top(x, z, G + 12, G - 2);
        while (y > G && y != Integer.MIN_VALUE && !Wilds.soil(s.v.at(x, y, z))) y = s.top(x, z, y - 1, G - 2);
        if (y == Integer.MIN_VALUE) return;
        s.clear(x - 1, y + 1, z, x + 1, y + 5, z + 1);
        s.box(x, y - 1, z, x, y + 1, z, Blocks.COBBLED_DEEPSLATE);
        s.box(x, y + 2, z, x, y + 3, z, Blocks.TUFF);
        s.set(x, y + 4, z, stairs(Blocks.TUFF_STAIRS, Direction.WEST, false));
        s.set(x + 1, y + 1, z, stairs(Blocks.MOSSY_COBBLESTONE_STAIRS, Direction.WEST, false));
        s.set(x, y + 1, z + 1, slab(Blocks.ANDESITE_SLAB, false));
    }

    private static void light(Sculpt s) {
        Stone greed = STONES.getFirst();
        BlockPos warm = greed.socket.relative(greed.faces);
        lamp(s, warm.getX(), warm.getY(), warm.getZ(), 11);
        lamp(s, CX, F + 3, CZ, 8);
        for (int i = 2; i < STONES.size(); i += 2) {
            BlockPos at = STONES.get(i).socket.relative(STONES.get(i).faces, 2);
            lamp(s, at.getX(), F + 2, at.getZ(), 6);
        }
        // And candles at the feet of two of the blank ones.
        for (int i : new int[] {2, 7}) {
            BlockPos at = STONES.get(i).socket.relative(STONES.get(i).faces);
            if (s.v.isFull(at.getX(), G, at.getZ())) s.set(at.getX(), F, at.getZ(), candles(i == 2 ? 2 : 1));
        }
    }

    /** A light with nothing to see. */
    private static void lamp(Sculpt s, int x, int y, int z, int level) {
        if (s.v.isAir(x, y, z)) s.set(x, y, z, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, level));
    }
}
