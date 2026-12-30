package com.killclaude.rooms.content.fine_print;

import static com.killclaude.rooms.level.Site.box;

import com.killclaude.rooms.content.fine_print.built.magic_lantern.MagicLantern;
import com.killclaude.rooms.content.fine_print.built.paper_dragon.PaperDragon;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The ways into the branches (docs/layers/fine_print/README.md §2). Two stand on the land as what they are, the dragon and the
 * lantern's house, and only ever hold that branch. The others are pictures of a door on a flap of card: one that a run opens has
 * folded out, and one it doesn't is still flat.
 *
 * <p>A slot is named after its branch or its plot, and so are its door, arrival, label and portal ({@code gate_<slot>}).
 */
final class PaperDoors {
    private PaperDoors() {}

    private static final List<String> FLAPS = List.of("door_west", "door_east", "door_north", "door_high");
    /** Those a run can open: never more than the layer has hidden branches without a way in of their own ({@link FinePrintLayer}). */
    private static final List<String> OPEN = List.of("door_east");

    private static final Look CAR = new Look() {
        {
            dark = roof = Mix.of(PaperBlocks.CARD.get());
            deck = Mix.of(PaperBlocks.CARD_PALE.get());
            deckRim = Mix.of(PaperBlocks.CARD.get());
            stand = PaperBlocks.CARD_PALE.get().defaultBlockState();
            light = PaperBlocks.SHADE.get().defaultBlockState();
        }
    };

    static void build(Site site, Sculpt s) {
        dragon(site, s);
        house(site, s);
        for (String id : FLAPS) flap(site, s, FinePrint.plot(id), id);
    }

    /**
     * What every way in has: the lift, its door, and what the run and the map know it by.
     *
     * @param out how far in front of the lift's middle the door is
     */
    private static void way(Site site, Sculpt s, String slot, int x, int f, int z, Direction face, int out, BlockState door, BlockPos back, double high) {
        String gate = "gate_" + slot;
        Look before = s.look;
        s.look = CAR;
        Halls.car(s, x, z, f - 1, face);
        s.look = before;
        Direction side = face.getClockWise();
        for (int t = 3; t <= out + 3; t++) for (int u = -1; u <= 1; u++) {
            int px = x + face.getStepX() * t + side.getStepX() * u, pz = z + face.getStepZ() * t + side.getStepZ() * u;
            s.set(px, f - 1, pz, PaperBlocks.CARD.get());
            s.clear(px, f, pz, px, f + 3, pz);
        }
        int hx = x + face.getStepX() * out, hz = z + face.getStepZ() * out;
        site.door(gate, hx - Math.abs(side.getStepX()), f, hz - Math.abs(side.getStepZ()), hx + Math.abs(side.getStepX()), f + 3, hz + Math.abs(side.getStepZ()), door, true);
        site.slots.add(slot);
        site.portals.add(new Site.Portal(gate, box(x - 2, f, z - 2, x + 2, f + 2, z + 2), true, "wing:" + slot));
        site.arrival(gate, back.getX() + 0.5, back.getY(), back.getZ() + 0.5, face.toYRot());
        site.labels.put(gate, new Vec3(hx + 0.5 + face.getStepX() * 2.6, f + high, hz + 0.5 + face.getStepZ() * 2.6));
    }

    // ---- A flap --------------------------------------------------------------------------------------

    /** Half a page of card that stands up, with a door drawn on it, and a box of card behind it for the lift. */
    private static void flap(Site site, Sculpt s, Plot p, String id) {
        Direction face = p.faces(), side = face.getClockWise();
        int f = p.y() + 1, out = 5;
        // The box, one pale edge round every side.
        for (int a = -5; a <= out - 1; a++) for (int u = -5; u <= 5; u++) for (int h = 0; h <= 7; h++) {
            boolean ea = a == -5 || a == out - 1, eu = Math.abs(u) == 5, eh = h == 7;
            if (!ea && !eu && !eh) continue;
            boolean edge = (ea ? 1 : 0) + (eu ? 1 : 0) + (eh ? 1 : 0) > 1;
            s.set(p.x() + face.getStepX() * a + side.getStepX() * u, f + h, p.z() + face.getStepZ() * a + side.getStepZ() * u, edge ? PaperBlocks.CARD_PALE.get() : PaperBlocks.CARD.get());
        }
        // The page with the picture on it: a door with a pointed roof, a lamp at each side, a pale border.
        for (int u = -8; u <= 8; u++) for (int h = 0; h <= 15; h++) {
            BlockState paint = picture(u, h);
            if (paint != null) s.set(p.x() + face.getStepX() * out + side.getStepX() * u, f + h, p.z() + face.getStepZ() * out + side.getStepZ() * u, paint);
        }
        boolean open = OPEN.contains(id);
        if (open) way(site, s, id, p.x(), f, p.z(), face, out, Blocks.BROWN_TERRACOTTA.defaultBlockState(), p.approach(), 7.4);
        for (int u = -4; u <= 4; u += 8) Woods.lamp(s, p.x() + face.getStepX() * 7 + side.getStepX() * u, f, p.z() + face.getStepZ() * 7 + side.getStepZ() * u);
        // Folded out: the two halves of the door stand open. Still flat: planks of card are drawn over it, and they are drawn no longer.
        java.util.function.Consumer<Sculpt> shut = o -> {
            for (int u = -2; u <= 2; u++) for (int h = 0; h <= 4; h++) if (Math.abs(u) + h < 6) {
                int x = p.x() + face.getStepX() * (out + 1) + side.getStepX() * u, z = p.z() + face.getStepZ() * (out + 1) + side.getStepZ() * u;
                o.set(x, f + h, z, Math.abs(u) == h - 1 || Math.abs(u) == 3 - h ? PaperBlocks.CARD_PALE.get() : PaperBlocks.CARD.get());
            }
        };
        if (!open) {
            shut.accept(s);
            return;
        }
        site.stage(id + "_shut", shut);
        site.onSetup.add(live -> {
            if (live.run.wingAt(id) == null) live.stage(id + "_shut");
        });
    }

    private static BlockState picture(int u, int h) {
        int a = Math.abs(u);
        if (h > 13 && a > 6 || h == 15 && a > 5) return null;
        if (a == 8 || h == 15 || h == 14 && a == 6 || h == 13 && a == 7) return PaperBlocks.CARD_PALE.get().defaultBlockState();
        // The roof over the door, its frame, and a window above.
        if (h >= 8 && h <= 12 && a <= (12 - h) * 1.2 + 0.6) return (h == 8 ? PaperBlocks.CARD_PALE.get() : PaperBlocks.CLOTH.get()).defaultBlockState();
        if (a <= 1 && h <= 3) return Sculpt.AIR;
        if (a <= 2 && h <= 4) return PaperBlocks.CARD_BLACK.get().defaultBlockState();
        if (a <= 5 && h <= 7) return (a == 5 ? PaperBlocks.CARD_PALE.get() : h % 3 == 2 || Math.floorMod(u + h / 3 * 2, 4) == 0 ? Blocks.LIGHT_BLUE_TERRACOTTA : Blocks.LIGHT_BLUE_CONCRETE).defaultBlockState();
        if (h <= 1) return Blocks.GREEN_TERRACOTTA.defaultBlockState();
        return (h == 6 && a == 7 ? PaperBlocks.SHADE.get() : PaperBlocks.PAGE.get()).defaultBlockState();
    }

    // ---- The dragon -----------------------------------------------------------------------------------

    /** A festival dragon of paper and hoops, asleep in a ring, its head on its own back. You go in at its tail. */
    private static void dragon(Site site, Sculpt s) {
        Plot p = FinePrint.plot("wide_spot");
        int f = p.y() + 1;
        double ring = 19, thick = 7;
        // From the tail's end in the west, by the south, all the way round and up over itself.
        double turns = Math.PI * 2 * 1.02;
        for (int x = p.x() - 30; x <= p.x() + 30; x++) for (int z = p.z() - 30; z <= p.z() + 30; z++) for (int y = f; y <= f + 24; y++) {
            double dx = x + 0.5 - p.x() - 0.5, dz = z + 0.5 - p.z() - 0.5, r = Math.hypot(dx, dz);
            // 0 at the west, growing towards the south.
            double angle = Math.atan2(dz, -dx);
            if (angle < 0) angle += Math.PI * 2;
            for (double a = angle; a < turns; a += Math.PI * 2) {
                double t = a / turns, fat = thick * Math.min(1, 0.72 + t * 0.5) + Math.sin(a * 9) * 0.35, lie = Math.min(fat - 1, 5.6) + Math.max(0, t - 0.86) * 60;
                double d = Math.hypot(r - ring, y + 0.5 - f - lie) - fat;
                if (d > 0 || d < -1.3) continue;
                boolean hoop = Math.floorMod((int) (a * ring), 7) == 0, belly = y - f < lie - fat * 0.35;
                s.set(x, y, z, hoop ? PaperBlocks.BAND.get() : belly ? PaperBlocks.RICE.get() : PaperBlocks.SCALES.get());
            }
        }
        // A crest along its back, of pointed pieces of card.
        for (double a = 0.3; a < turns * 0.86; a += 0.012) {
            double t = a / turns, fat = thick * Math.min(1, 0.72 + t * 0.5);
            int x = (int) Math.floor(p.x() + 0.5 - Math.cos(a) * ring), z = (int) Math.floor(p.z() + 0.5 + Math.sin(a) * ring);
            int up = (int) Math.floor(f + Math.min(fat - 1, 5.6) + fat);
            int point = 3 - Math.abs(Math.floorMod((int) (a * ring), 7) - 3);
            for (int h = 0; h <= point; h++) s.set(x, up + h, z, h == point ? PaperBlocks.BAND.get() : PaperBlocks.CLOTH.get());
        }
        // It looks out over its own tail, the way you come from.
        head(s, p.x() - 28, p.z() - 1, f + 15);

        // The tail's end is open: a round mouth of cane, with the lift inside the body.
        int x = p.x() - (int) ring, z = p.z() + 3;
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 6.4, f, f + 7), Mix.of(PaperBlocks.SCALES.get()));
        s.fill(Sdf.ellipsoid(x + 0.5, f + 7, z + 0.5, 6.4, 5, 6.4), Mix.of(PaperBlocks.SCALES.get()));
        for (int u = -5; u <= 5; u++) for (int h = 0; h <= 9; h++) for (int d = 6; d <= 7; d++) {
            double r = Math.hypot(u, h - 3.6);
            if (r < 5.9) s.set(x - d, f + h, z + u, r > 4.6 ? PaperBlocks.BAND.get() : r > 3.4 ? PaperBlocks.RICE.get() : PaperBlocks.SCALES.get());
        }
        for (int u = -7; u <= 7; u += 14) Woods.lamp(s, x - 9, f, z + u);
        way(site, s, PaperDragon.ID, x, f, z, Direction.WEST, 7, PaperBlocks.CLOTH.get().defaultBlockState(), p.approach(), 9.4);
        site.sights.put("paper_dragon", new Vec3(p.x() - 32.5, f, p.z() - 4.5));
    }

    private static final int NOSE = 13;

    /** The dragon's head as in its court, asleep, its nose at (cx, cz) and pointing west. {@code a} goes back from there, {@code r} to the side. */
    private static void head(Sculpt o, int cx, int cz, int feet) {
        BlockState scales = PaperBlocks.SCALES.get().defaultBlockState(), band = PaperBlocks.BAND.get().defaultBlockState(), steel = PaperBlocks.STEEL.get().defaultBlockState(),
                cloth = PaperBlocks.CLOTH.get().defaultBlockState(), tooth = PaperBlocks.PAGE.get().defaultBlockState(), eye = PaperBlocks.SHADE.get().defaultBlockState(),
                glow = PaperBlocks.LANTERN.get().defaultBlockState();
        Put put = (a, r, y, state) -> o.set(cx - NOSE + a, feet + y, cz + r, state);
        for (int a = NOSE + 1; a <= 21; a++) {
            int jaw = a <= 15 ? 2 : 3, top = a <= 14 ? 3 : 4;
            for (int r = -top; r <= top; r++) {
                // The lower jaw lies on the floor, with a red tongue in it.
                if (Math.abs(r) <= jaw) {
                    put.at(a, r, 0, Math.abs(r) == jaw || a == NOSE + 1 ? band : scales);
                    if (a <= 19) put.at(a, r, 1, Math.abs(r) == jaw || a == NOSE + 1 ? (Math.floorMod(a + r, 2) == 0 ? tooth : Sculpt.AIR) : Math.abs(r) <= 1 ? cloth : Sculpt.AIR);
                }
                // The upper jaw: lips of gold, and the plates bolted over the front of it.
                boolean edge = Math.abs(r) == top || a == NOSE + 1;
                if (a <= 19 && edge && Math.floorMod(a + r, 2) == 1) put.at(a, r, 3, tooth);
                put.at(a, r, 4, edge ? band : scales);
                put.at(a, r, 5, a <= 16 ? steel : scales);
                if (Math.abs(r) < top) put.at(a, r, 6, a <= 16 ? steel : scales);
                // The back of the mouth, with its fire in it.
                if (a >= 20) for (int y = 1; y <= 3; y++) put.at(a, r, y, Math.abs(r) <= 1 && y == 2 ? glow : scales);
            }
        }
        // Nostrils, brow, eyes.
        put.at(NOSE + 1, -2, 5, steel);
        put.at(NOSE + 1, 2, 5, steel);
        for (int a = 17; a <= 22; a++) for (int r = -4; r <= 4; r++) {
            put.at(a, r, 7, a == 17 && Math.abs(r) >= 2 ? eye : a == 17 && Math.abs(r) <= 1 ? steel : scales);
            if (a >= 18) put.at(a, r, 8, Math.abs(r) >= 2 && a == 18 ? band : scales);
        }
        // Horns of cane, a red mane, and a frill at each cheek.
        for (int i = 0; i <= 4; i++) for (int r = -3; r <= 3; r += 6) put.at(20 + i, r, 9 + i, PaperBlocks.cane(Direction.Axis.Y));
        for (int a = 19; a <= 25; a++) {
            put.at(a, 0, 9, cloth);
            if (a % 2 == 1) put.at(a, 0, 10, band);
        }
        for (int a = 18; a <= 21; a++) for (int y = 2; y <= 7; y++) for (int r = -5; r <= 5; r += 10) {
            if (y + a > 26 || y < a - 17) continue;
            put.at(a, r, y, y == 7 || a == 21 ? band : cloth);
        }
        // Whiskers, drooping.
        for (int r = -5; r <= 5; r += 10) {
            put.at(NOSE + 1, r, 4, band);
            put.at(NOSE, r, 3, band);
            put.at(NOSE - 1, r + Integer.signum(r), 2, band);
        }
    }

    private interface Put {
        void at(int a, int r, int y, BlockState state);
    }

    // ---- The lantern's house ---------------------------------------------------------------------------------

    /** Its stages are blocks of black card that climb like stairs, with a lens and a crooked chimney on the last (MAGIC_LANTERN.md §1). */
    private static void house(Site site, Sculpt s) {
        Plot p = FinePrint.plot("tall_spot");
        int f = p.y() + 1, x0 = p.x() - 11, x1 = p.x() + 5;
        for (int i = 0; i < 5; i++) {
            // The first stage is in the south, and each next one stands two storeys higher.
            int z1 = p.z() + 21 - i * 8, z0 = z1 - (i == 4 ? 10 : 8), high = 13 + i * 9;
            folded(s, x0, f, z0, x1, f + high, z1);
            // A window as wide as the stage, lit from inside, with a shadow play on it.
            screen(s, x1, f + high - 8, z0 + 1, z1 - 1, i);
        }
        int top = f + 13 + 4 * 9, cz = p.z() - 16;
        // The lens looks over the land to the castle.
        s.fill(Sdf.of(new double[] {x1 + 1, top - 26, cz - 7, x1 + 5, top - 12, cz + 7}, (x, y, z) -> Math.hypot(y - top + 19, z - cz - 0.5) - 6), Mix.of(PaperBlocks.BAND.get()));
        s.fill(Sdf.of(new double[] {x1 + 4, top - 26, cz - 7, x1 + 6, top - 12, cz + 7}, (x, y, z) -> Math.hypot(y - top + 19, z - cz - 0.5) - 4.7), Mix.of(PaperBlocks.LENS.get()));
        // A crooked chimney with a hat.
        for (int h = 0; h < 14; h++) {
            int lean = h < 5 ? 0 : h < 10 ? 1 : 2;
            s.box(x0 + 3 + lean, top + 1 + h, cz - 2 + lean, x0 + 6 + lean, top + 1 + h, cz + 1 + lean, h == 13 ? PaperBlocks.BAND.get() : PaperBlocks.CARD_BLACK.get());
        }
        s.box(x0 + 3, top + 17, cz - 2, x0 + 10, top + 17, cz + 5, PaperBlocks.CARD_BLACK.get());
        s.box(x0 + 5, top + 15, cz, x0 + 5, top + 16, cz, PaperBlocks.BAND.get());
        s.box(x0 + 8, top + 15, cz + 3, x0 + 8, top + 16, cz + 3, PaperBlocks.BAND.get());

        int x = p.x() - 1, z = p.z() + 17;
        way(site, s, MagicLantern.ID, x, f, z, Direction.EAST, x1 - x, PaperBlocks.CARD_BLACK.get().defaultBlockState(), new BlockPos(p.approach().getX(), p.approach().getY(), p.approach().getZ()), 6.4);
        for (int u = -3; u <= 3; u += 6) Woods.lamp(s, x1 + 2, f, z + u);
        for (int u = -2; u <= 2; u++) for (int h = 0; h <= 4; h++) if (Math.abs(u) == 2 || h == 4) s.set(x1 + 1, f + h, z + u, PaperBlocks.BAND.get());
        site.sights.put("magic_lantern", new Vec3(p.x() + 12.5, f, p.z() + 4.5));
    }

    /** A hollow box of black card with pale edges, as if folded from one piece. */
    private static void folded(Sculpt s, int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) {
            int edges = (x == x0 || x == x1 ? 1 : 0) + (y == y1 ? 1 : 0) + (z == z0 || z == z1 ? 1 : 0);
            if (edges == 0) continue;
            s.set(x, y, z, edges > 1 ? PaperBlocks.CARD_PALE.get() : PaperBlocks.CARD_BLACK.get());
        }
    }

    /** What is on in each window: a hill, two boxers, a wall and a tower, a house with a chimney, a wolf. */
    private static final String[][] PLAYS = {
            {".......", ".......", "...#...", "..###..", ".#####.", "#######"},
            {".......", ".#...#.", ".##.##.", ".#.#.#.", ".#...#.", "#.#.#.#"},
            {"....#..", "...###.", "....#..", "##..#..", "##.###.", "#######"},
            {".....#.", "..#..#.", ".#####.", "#######", ".##.##.", ".##.##."},
            {"#...#..", "##.##..", "#####..", "######.", ".######", ".#.#.##"}};

    private static void screen(Sculpt s, int x, int y0, int z0, int z1, int play) {
        for (int z = z0; z <= z1; z++) for (int h = 0; h < 6; h++) {
            int column = z1 - 1 - z;
            boolean dark = column >= 0 && column < 7 && PLAYS[play][5 - h].charAt(column) == '#';
            Block block = dark ? PaperBlocks.SHADOW.get() : PaperBlocks.SCREEN.get();
            s.set(x, y0 + h, z, block);
        }
    }
}
