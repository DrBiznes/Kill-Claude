package com.killclaude.rooms.content.fine_print;

import static com.killclaude.rooms.content.fine_print.FinePrint.COVER;
import static com.killclaude.rooms.content.fine_print.FinePrint.DESK;
import static com.killclaude.rooms.content.fine_print.FinePrint.EAST;
import static com.killclaude.rooms.content.fine_print.FinePrint.HIGH;
import static com.killclaude.rooms.content.fine_print.FinePrint.NORTH;
import static com.killclaude.rooms.content.fine_print.FinePrint.SOUTH;
import static com.killclaude.rooms.content.fine_print.FinePrint.WEST;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The book itself: its pages with print on them, the loose sheets, the ink, the cover, and the desk it lies on (docs/layers/fine_print/README.md §1). */
final class Book {
    private Book() {}

    /** Where the ink runs, from the well to the pool in the Hollow, and half its width. */
    private static final double[][] RIVER = {{-118, -94}, {-102, -84}, {-86, -76}, {-66, -64}, {-58, -52}, {-55, -30}, {-57, -11}, {-60, 12}, {-63, 29}, {-70, 40}, {-79, 47}};
    private static final double WIDE = 3.6, POOL = 6.5;
    private static final int POOL_X = -78, POOL_Z = 46;

    /** Half a page of paper is this many sheets thick between two pale lines. */
    private static final int SHEAF = 4;

    static void build(Site site, Sculpt s, Land land) {
        pages(s, land);
        cover(s);
        desk(s);
        bookmark(s);
        curl(s, land);
        inkwell(s);
        bridge(s, land);
        lamp(s);
    }

    /** How far this is from the bank of the ink: below 0 in it. */
    static double toInk(double x, double z) {
        double best = 1e9;
        double wx = x + (Noise.at(61, x / 12, 0, z / 12) - 0.5) * 5, wz = z + (Noise.at(62, x / 12, 0, z / 12) - 0.5) * 5;
        for (int i = 0; i + 1 < RIVER.length; i++) {
            double[] a = RIVER[i], b = RIVER[i + 1];
            double dx = b[0] - a[0], dz = b[1] - a[1], t = Math.max(0, Math.min(1, ((wx - a[0]) * dx + (wz - a[1]) * dz) / (dx * dx + dz * dz)));
            best = Math.min(best, Math.hypot(wx - a[0] - dx * t, wz - a[1] - dz * t) - WIDE);
        }
        return Math.min(best, Math.hypot(x - POOL_X, z - POOL_Z) - POOL);
    }

    private static boolean ink(Land land, int x, int z) {
        return toInk(x, z) < 0 && !land.paved(x, z) && !land.onPlot(x, z);
    }

    // ---- Paper -------------------------------------------------------------------------------------

    private static void pages(Sculpt s, Land land) {
        for (int x = WEST; x <= EAST; x++) for (int z = NORTH; z <= SOUTH; z++) {
            int top = land.top(x, z), low = top;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) low = Math.min(low, FinePrint.onBook(x + dx, z + dz) ? land.top(x + dx, z + dz) : COVER);
            boolean ink = ink(land, x, z);
            for (int y = Math.max(COVER, low - 5); y < top; y++) s.set(x, y, z, ink && y >= low - 2 ? PaperBlocks.INK.get() : sheaf(y));
            if (ink) {
                s.set(x, top, z, Sculpt.AIR);
                s.set(x, top - 1, z, PaperBlocks.INK.get());
                continue;
            }
            boolean card = land.paved(x, z) || land.onPlot(x, z);
            Block type = card ? null : printed(land, x, z);
            s.set(x, top, z, card ? PaperBlocks.CARD.get() : type != null ? type : PaperBlocks.PAGE.get());
            // Half steps, so that a page is walked and not hopped.
            if (land.part(x, z) >= 0.5 && !land.onPlot(x, z) && land.relief(x, z, 1) == 1 && type == null) s.set(x, top + 1, z, Sculpt.slab(card ? PaperBlocks.CARD_SLAB.get() : PaperBlocks.PAGE_SLAB.get(), false));
        }
    }

    /** The side of a pile of paper: a pale line where one sheaf ends and the next begins. */
    static Block sheaf(int y) {
        return Math.floorMod(y, SHEAF) == 0 ? PaperBlocks.CARD_PALE.get() : PaperBlocks.PAGE.get();
    }

    private static final Block TYPE = Blocks.GRAY_TERRACOTTA;

    /** What is printed here, or null: lines of words with paragraphs and a margin, and one big first letter. Nobody has to read them. */
    private static @Nullable Block printed(Land land, int x, int z) {
        int far = Math.abs(x);
        if (far < 16 || far > 128 || z < NORTH + 8 || z > SOUTH - 10 || land.kept(x, z) > 0 || land.relief(x, z, 1) > 1) return null;
        double initial = Math.hypot((x - 76.5) * 1.25, z - 93.5);
        if (initial < 14) return initial > 8 && initial < 11.5 ? Blocks.LIGHT_BLUE_TERRACOTTA : null;
        int line = Math.floorDiv(z, 6);
        if (Math.floorMod(z, 6) != 0) return null;
        if (Math.floorMod(line, 7) == 0 && far < 26 || Math.floorMod(line, 7) == 6 && far > 74) return null;
        // Words are four to eleven blocks long, with a gap of one or two.
        int at = x + (int) (Noise.at(71, line * 3.7, 0, 3) * 19), word = Math.floorDiv(at, 9);
        int split = 3 + (int) (Noise.at(72, word * 1.7, 0, line * 1.3) * 7), in = Math.floorMod(at, 9);
        return in == split || in == split + 1 && split % 2 == 0 ? null : TYPE;
    }

    // ---- What it lies on -----------------------------------------------------------------------------

    private static void cover(Sculpt s) {
        s.box(WEST - 7, COVER - 2, NORTH - 7, EAST + 7, COVER - 1, SOUTH + 7, PaperBlocks.CLOTH.get());
        s.box(-9, COVER - 4, NORTH - 7, 9, COVER - 3, SOUTH + 7, PaperBlocks.CLOTH.get());
        // Brass corners, as on a good old book.
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16 - dx; dz++) {
            int x = sx < 0 ? WEST - 7 + dx : EAST + 7 - dx, z = sz < 0 ? NORTH - 7 + dz : SOUTH + 7 - dz;
            s.set(x, COVER - 1, z, PaperBlocks.BAND.get());
        }
    }

    /** A dark desk top with its long grain, as far as anybody sees it, and other books on it. */
    private static void desk(Sculpt s) {
        for (int x = -236; x <= 236; x++) for (int z = -226; z <= 226; z++) {
            double grain = Noise.at(81, x / 60.0, 0, z / 2.2);
            s.set(x, DESK, z, Math.floorMod(z, 34) == 0 ? Blocks.DARK_OAK_LOG : grain > 0.66 ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.DARK_OAK_PLANKS);
        }
        lying(s, 166, 206, -214, -130, DESK + 1, 18, Blocks.GREEN_TERRACOTTA);
        lying(s, 170, 214, -206, -138, DESK + 19, 14, Blocks.BLUE_TERRACOTTA);
        lying(s, 164, 200, -202, -146, DESK + 33, 20, Blocks.RED_TERRACOTTA);
        lying(s, -226, -170, 60, 180, DESK + 1, 24, Blocks.CYAN_TERRACOTTA);
        // A pencil, sharpened, as long as a street.
        Vec3 end = new Vec3(166, DESK + 6, 40), neck = new Vec3(200, DESK + 6, 176), tip = new Vec3(204, DESK + 6, 192);
        s.fill(Sdf.capsule(end, neck, 5), Mix.of(Blocks.YELLOW_TERRACOTTA));
        s.fill(Sdf.capsule(end, end.add(-3, 0, -12), 5.2), Mix.of(Blocks.PINK_TERRACOTTA));
        for (int i = 0; i <= 16; i++) s.fill(Sdf.sphere(Math.round(200 + i / 4.0), DESK + 6, 177 + i, 5 - i * 0.28), Mix.of(i > 11 ? Blocks.BLACK_CONCRETE : Blocks.STRIPPED_BIRCH_WOOD));
    }

    /** A closed book: two boards, a round back, and paper between them. Hollow: nobody gets there. */
    private static void lying(Sculpt s, int x0, int x1, int z0, int z1, int y, int high, Block board) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int h = 0; h < high; h++) {
            boolean cover = h < 2 || h >= high - 2, back = x <= x0 + 1;
            if (!cover && !back && x > x0 + 3 && x < x1 - 3 && z > z0 + 3 && z < z1 - 3) continue;
            if (!cover && !back && (x > x1 - 2 || z < z0 + 2 || z > z1 - 2)) continue;
            s.set(x, y + h, z, cover || back ? board : sheaf(y + h));
        }
    }

    /** The ribbon you come down on: over the lower edge of the book, up into the dark. */
    private static void bookmark(Sculpt s) {
        for (int i = 0; i <= 60; i++) {
            double t = i / 60.0;
            int z = 124 + (int) Math.round(t * 38), y = 64 + (int) Math.round(Math.pow(t, 1.7) * 70);
            int next = 64 + (int) Math.round(Math.pow((i + 1) / 60.0, 1.7) * 70);
            for (int h = y; h <= Math.max(y, next - 1); h++) for (int x = -4; x <= 4; x++) s.set(x, h, z, Math.abs(x) == 3 ? PaperBlocks.BAND.get() : PaperBlocks.CLOTH.get());
        }
        for (int z = 113; z <= 124; z++) for (int x = -4; x <= 4; x++) {
            int y = s.top(x, z, 70, 58);
            if (z > 115 || Math.abs(x) >= 115 - z) s.set(x, y, z, Math.abs(x) == 3 ? PaperBlocks.BAND.get() : PaperBlocks.CLOTH.get());
        }
    }

    /** The right page is about to be turned: its corner has come up. */
    private static void curl(Sculpt s, Land land) {
        for (int z = 26; z <= SOUTH; z++) {
            double lift = Noise.step(26, 96, z);
            Vec3 at = null;
            // Along a round that starts flat on the page and leans back over it.
            double r = 26, turn = lift * 2.3;
            for (double a = 0; a <= turn; a += 0.02) {
                double x = 126 - lift * 10 + Math.sin(a) * r, y = 65.5 + (1 - Math.cos(a)) * r;
                Vec3 to = new Vec3(x, y, z);
                if (at != null && at.distanceToSqr(to) < 0.2) continue;
                at = to;
                int bx = (int) Math.floor(x), by = (int) Math.floor(y);
                if (by <= s.top(bx, z, 72, 60) && bx <= EAST) continue;
                s.set(bx, by, z, PaperBlocks.PAGE.get());
                s.set(bx, by + (a < 1.2 ? 1 : 0), z, PaperBlocks.PAGE.get());
            }
        }
    }

    // ---- Ink -----------------------------------------------------------------------------------------

    /** A glass well as big as a house on the highest sheets, fallen over, and still running. */
    private static void inkwell(Sculpt s) {
        Vec3 back = new Vec3(-133, HIGH + 9, -103), neck = new Vec3(-119, HIGH + 7, -95.5), mouth = new Vec3(-112, HIGH + 5.5, -91.5);
        Mix glass = Mix.of(Blocks.LIGHT_BLUE_STAINED_GLASS), dark = Mix.of(PaperBlocks.INK.get());
        s.fill(Sdf.capsule(back, neck, 8.4), glass);
        s.fill(Sdf.capsule(back, neck, 7.2).and(Sdf.box(-160, HIGH, -130, -90, HIGH + 11, -70)), dark);
        s.carve(Sdf.capsule(back, neck, 7.2).and(Sdf.box(-160, HIGH + 12, -130, -90, HIGH + 30, -70)));
        s.fill(Sdf.capsule(neck, mouth, 4.6), glass);
        s.fill(Sdf.capsule(neck, mouth.add(2, -2, 1), 3.4), dark);
        s.fill(Sdf.capsule(mouth, mouth.add(0.8, -0.3, 0.45), 5.6).cut(Sdf.capsule(neck, mouth.add(4, -1, 2), 4)), Mix.of(PaperBlocks.BAND.get()));
        // Its cork, rolled away.
        s.fill(Sdf.capsule(new Vec3(-112, HIGH + 4, -106), new Vec3(-107, HIGH + 4, -108), 3.4), Mix.of(Blocks.STRIPPED_OAK_WOOD));
    }

    /** Red rails of card where the way to the lantern's house crosses the ink, so that the bridge is seen from the castle. */
    private static void bridge(Sculpt s, Land land) {
        for (int x = -74; x <= -44; x++) for (int z = -30; z <= 6; z++) {
            if (land.paved(x, z) || toInk(x, z) > 1.5) continue;
            int y = Integer.MIN_VALUE;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (land.paved(x + dx, z + dz)) y = Math.max(y, land.top(x + dx, z + dz));
            if (y == Integer.MIN_VALUE) continue;
            for (int h = land.top(x, z) - 1; h <= y + (Math.floorMod(x + z, 3) == 0 ? 2 : 1); h++) s.set(x, h, z, PaperBlocks.CLOTH.get());
        }
    }

    // ---- The lamp --------------------------------------------------------------------------------------

    /** The desk lamp, as high as a tower. It stands beside the book, so that it takes no daylight from the pages. */
    private static void lamp(Sculpt s) {
        Mix brass = Mix.of(PaperBlocks.BAND.get()), shade = Mix.of(Blocks.CYAN_CONCRETE);
        s.fill(Sdf.cone(-196, -150, 22, 16, DESK + 1, DESK + 6), brass);
        Vec3 foot = new Vec3(-196, DESK + 6, -150), knee = new Vec3(-206, 128, -146), top = new Vec3(-176, 186, -108);
        s.fill(Sdf.tube(3, foot, knee, top), brass);
        s.fill(Sdf.sphere(knee.x, knee.y, knee.z, 5), brass);
        Sdf bell = Sdf.lathe(-176, -104, 28, 150, 188, y -> y > 184 ? 9 : 27 - (y - 150) * 0.5);
        s.fill(bell.cut(Sdf.lathe(-176, -104, 27, 149, 184, y -> 25.6 - (y - 150) * 0.5)), shade);
        s.fill(Sdf.sphere(-176, 166, -104, 8), Mix.of(PaperBlocks.SHADE.get()));
    }
}
