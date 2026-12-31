package com.killclaude.rooms.content.fine_print;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Monument;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.phys.Vec3;

/**
 * The castle: seven sheets of card, one behind the other, held up by struts, and before them the round court with the monument
 * (docs/layers/fine_print/README.md §3). For the last fight the sheets fold down flat, the front one last, and the court is the arena.
 */
final class Castle {
    private Castle() {}

    private static final int FEET = FinePrint.FOLD + 1;
    /** What a final boss is promised (docs/BOSSES.md §1a), and how far out a player may stand while it lasts. */
    static final int ARENA = 26, EDGE = 30;
    private static final int GATE = 2, GATE_HIGH = 5;
    private static final int BELL_X = 9, BELL_Z = 28;
    /** Ticks for one sheet to go down, in three steps, and for a look round after the last. */
    private static final int FOLD = 21, LOOK_ROUND = 30;

    private record Tower(int x, int half, int high, int roof) {}

    /** One sheet. The first one stands at the court, each next three blocks further back. */
    private record Sheet(int z, Block paint, int wall, int wallHigh, Tower... towers) {
        /** The highest row of its picture. */
        int top() {
            int top = wallHigh + 2;
            for (Tower t : towers) top = Math.max(top, t.high + t.roof);
            return top;
        }

        /** Whether the picture has something here, roofs included. */
        boolean has(int x, int h) {
            if (h < 0) return false;
            if (Math.abs(x) <= wall && (h < wallHigh || h < wallHigh + 2 && Math.floorMod(x, 6) < 3)) return true;
            for (Tower t : towers) if (Math.abs(x - t.x) <= t.half && h < t.high || roof(t, x, h)) return true;
            return false;
        }

        static boolean roof(Tower t, int x, int h) {
            return h >= t.high && h < t.high + t.roof && Math.abs(x - t.x) <= (t.half + 2) * (1 - (h - t.high) / (double) t.roof);
        }

        boolean window(int x, int h) {
            for (Tower t : towers) {
                int from = h - 9;
                if (Math.abs(x - t.x) <= (t.half > 5 ? 1 : 0) && from >= 0 && h < t.high - 3 && from % 8 < 3) return true;
            }
            return false;
        }

        BlockState at(int x, int h) {
            for (Tower t : towers) if (roof(t, x, h)) return PaperBlocks.CLOTH.get().defaultBlockState();
            if (window(x, h)) return PaperBlocks.CARD_BLACK.get().defaultBlockState();
            boolean line = !has(x - 1, h) || !has(x + 1, h) || !has(x, h + 1);
            for (Tower t : towers) if (h < t.high) {
                // A tower's edge is drawn over the wall it stands in, and nothing of the wall within the tower.
                if (Math.abs(x - t.x) == t.half || h == t.high - 1 && Math.abs(x - t.x) < t.half) return PaperBlocks.CARD_PALE.get().defaultBlockState();
                if (Math.abs(x - t.x) < t.half) return paint.defaultBlockState();
            }
            return line ? PaperBlocks.CARD_PALE.get().defaultBlockState() : paint.defaultBlockState();
        }
    }

    private static final List<Sheet> SHEETS = List.of(
            new Sheet(-29, Blocks.LIGHT_BLUE_CONCRETE, 34, 11, new Tower(-31, 5, 24, 12), new Tower(31, 5, 24, 12)),
            new Sheet(-32, Blocks.LIGHT_BLUE_TERRACOTTA, 30, 16, new Tower(-21, 4, 31, 11), new Tower(21, 4, 31, 11)),
            new Sheet(-35, Blocks.CYAN_CONCRETE, 24, 21, new Tower(0, 8, 36, 19)),
            new Sheet(-38, Blocks.CYAN_TERRACOTTA, 22, 26, new Tower(-13, 3, 44, 10), new Tower(14, 3, 40, 10)),
            new Sheet(-41, Blocks.BROWN_TERRACOTTA, 27, 24, new Tower(-22, 5, 49, 14), new Tower(26, 4, 38, 11)),
            new Sheet(-44, Blocks.BROWN_CONCRETE, 24, 30, new Tower(12, 6, 59, 16)),
            new Sheet(-47, Blocks.GRAY_TERRACOTTA, 34, 13, new Tower(-33, 4, 40, 11), new Tower(33, 4, 30, 10)));

    static void build(Site site, Sculpt s) {
        for (Sheet sheet : SHEETS) stand(s, sheet);
        court(s);
        Monument.build(site, s, 0, FEET, 0, new com.killclaude.rooms.style.monument.BannerPoles());
        bell(site, s);
        wools(site);
        fight(site);
    }

    private static boolean way(int x, int h) {
        return Math.abs(x) <= GATE && h < GATE_HIGH - (Math.abs(x) == GATE ? 1 : 0);
    }

    private static void stand(Sculpt s, Sheet sheet) {
        for (int x = -42; x <= 42; x++) for (int h = 0; h < sheet.top(); h++) {
            if (!sheet.has(x, h) || way(x, h)) continue;
            boolean round = way(x - 1, h) || way(x + 1, h) || way(x, h - 1);
            s.set(x, FEET + h, sheet.z, round ? PaperBlocks.CARD_PALE.get().defaultBlockState() : sheet.at(x, h));
        }
        for (int[] strut : struts(sheet)) s.set(strut[0], FEET + strut[1], strut[2], PaperBlocks.CARD.get());
    }

    /** What holds a sheet up from behind: triangles of brown card. */
    private static List<int[]> struts(Sheet sheet) {
        List<int[]> out = new ArrayList<>();
        for (int x : new int[] {-sheet.wall + 1, -sheet.wall / 2 - 1, sheet.wall / 2 + 1, sheet.wall - 1}) {
            for (int h = 0; h < 10; h++) for (int back = 1; back <= (h < 4 ? 2 : 1); back++) out.add(new int[] {x, h, sheet.z - back});
        }
        return out;
    }

    /** Brown card, open to the lamp, with small lamps round its edge. */
    private static void court(Sculpt s) {
        for (int x = -34; x <= 34; x++) for (int z = -28; z <= 34; z++) {
            double r = Math.hypot(x + 0.5, z + 0.5);
            if (r > ARENA && r <= ARENA + 1) s.set(x, FEET - 1, z, PaperBlocks.CARD_PALE.get());
        }
        for (int i = 0; i < 12; i++) {
            double a = (i + 0.5) * Math.PI / 6;
            int x = (int) Math.floor(Math.cos(a) * 32), z = (int) Math.floor(Math.sin(a) * 32);
            if (z > -26) Woods.lamp(s, x, FEET, z);
        }
    }

    private static void bell(Site site, Sculpt s) {
        for (int side = -1; side <= 1; side += 2) s.box(BELL_X + side, FEET, BELL_Z, BELL_X + side, FEET + 3, BELL_Z, PaperBlocks.cane(Direction.Axis.Y));
        for (int x = BELL_X - 1; x <= BELL_X + 1; x++) s.set(x, FEET + 4, BELL_Z, PaperBlocks.cane(Direction.Axis.X));
        s.set(BELL_X, FEET + 3, BELL_Z, Blocks.CHAIN);
        BlockPos at = new BlockPos(BELL_X, FEET + 2, BELL_Z);
        s.set(at.getX(), at.getY(), at.getZ(), Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING).setValue(BellBlock.FACING, Direction.SOUTH));
        site.interacts.add(new Site.Interact("finale_bell", at, (live, player) -> live.run.ringBell(player)));
        site.examBell = at;
        s.sign(BELL_X + 2, FEET, BELL_Z + 1, Direction.SOUTH, "killclaude.sign.fine_print_bell", 4);
    }

    /** With the first wool its windows light up, sheet by sheet; with the second its gate folds open. */
    private static void wools(Site site) {
        for (int i = 0; i < SHEETS.size(); i++) {
            Sheet sheet = SHEETS.get(i);
            site.stage("lit_" + i, o -> {
                for (int x = -42; x <= 42; x++) for (int h = 0; h < sheet.top(); h++) if (sheet.has(x, h) && !way(x, h) && sheet.window(x, h)) {
                    // Not where a roof hangs over it.
                    if (site.volume.at(x, FEET + h, sheet.z).is(PaperBlocks.CARD_BLACK.get())) o.set(x, FEET + h, sheet.z, PaperBlocks.SHADE.get());
                }
            });
        }
        Sheet front = SHEETS.getFirst();
        for (int x = -GATE; x <= GATE; x++) for (int h = 0; h < GATE_HIGH; h++) if (way(x, h)) site.sculpt.set(x, FEET + h, front.z, PaperBlocks.CARD.get());
        site.stage("gate_folds", o -> {
            for (int x = -GATE; x <= GATE; x++) for (int h = 0; h < GATE_HIGH; h++) if (way(x, h)) o.set(x, FEET + h, front.z, Sculpt.AIR);
            for (int x = -GATE; x <= GATE; x++) o.set(x, FEET - 1, front.z, PaperBlocks.crease(Direction.Axis.X, false));
        });
        site.onWool = (live, count) -> {
            if (count == 1) for (int i = 0; i < SHEETS.size(); i++) {
                int sheet = i;
                live.after(i * 6, () -> {
                    live.stage("lit_" + sheet);
                    live.sound(new BlockPos(0, FEET + 20, SHEETS.get(sheet).z), SoundEvents.CANDLE_AMBIENT, 3, 0.8f + sheet * 0.08f);
                });
            }
            if (count == 2) {
                live.stage("gate_folds");
                live.sound(new BlockPos(0, FEET + 2, front.z), SoundEvents.BOOK_PAGE_TURN, 4, 0.5f);
            }
        };
    }

    // ---- The last fight --------------------------------------------------------------------------------

    private static void fight(Site site) {
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8 + i * Math.PI / 4;
            site.examSpawns.add(ground((int) Math.floor(Math.cos(a) * 21), FEET, (int) Math.floor(Math.sin(a) * 21)));
        }
        for (int i = 0; i < 4; i++) site.examSpawns.add(air(i % 2 == 0 ? 14 : -15, FEET + 9, i < 2 ? 14 : -15));
        site.examTrigger = box(-EDGE, FEET, -EDGE, EDGE - 1, FEET + 8, EDGE);
        site.examFloor = new Site.ExamFloor(new Vec3(0, FEET, 0), ARENA, 0, new Vec3(0.5, FEET, 40.5));

        // The monument goes flat too, and leaves plain card.
        site.stage("monument_folds", o -> {
            int wide = Monument.RADIUS;
            o.clear(-wide, FEET, -wide, wide, FEET + Monument.HEIGHT, wide);
            for (int x = -wide; x < wide; x++) for (int z = -wide; z < wide; z++) if (Math.hypot(x + 0.5, z + 0.5) <= wide) o.set(x, FEET - 1, z, PaperBlocks.CARD.get());
        });
        site.stage("court_shut", o -> {
            for (int x = -EDGE - 2; x <= EDGE + 2; x++) for (int z = -EDGE - 2; z <= EDGE + 2; z++) {
                double r = Math.hypot(x + 0.5, z + 0.5);
                if (r < EDGE || r >= EDGE + 1.2) continue;
                for (int h = 0; h < 3; h++) if (site.volume.isAir(x, FEET + h, z)) o.set(x, FEET + h, z, PaperBlocks.CARD_PALE.get());
                if (site.volume.isAir(x, FEET + 3, z)) o.set(x, FEET + 3, z, PaperBlocks.CARD_TORN.get());
            }
        });
        for (int i = 0; i < SHEETS.size(); i++) for (int step = 0; step < 3; step++) {
            int sheet = i, third = step;
            site.stage(fold(i, step), o -> foldDown(site, o, sheet, third));
        }
        site.examDelay = SHEETS.size() * FOLD + LOOK_ROUND;
        site.onExamStart = Castle::start;
        site.onExamWon = Castle::standUp;
    }

    private static String fold(int sheet, int step) {
        return "fold_" + sheet + "_" + step;
    }

    /** The top third, the middle, the rest; and with the rest what the sheet looks like lying flat, on the ground behind the court. */
    private static void foldDown(Site site, Sculpt o, int index, int step) {
        Sheet sheet = SHEETS.get(index);
        int top = sheet.top(), from = step == 0 ? top * 2 / 3 : step == 1 ? top / 3 : 0, to = step == 0 ? top : step == 1 ? top * 2 / 3 : top / 3;
        for (int x = -42; x <= 42; x++) for (int h = from; h < to; h++) if (sheet.has(x, h)) o.set(x, FEET + h, sheet.z, Sculpt.AIR);
        if (step < 2) return;
        for (int[] strut : struts(sheet)) o.set(strut[0], FEET + strut[1], strut[2], Sculpt.AIR);
        for (int x = -42; x <= 42; x++) for (int z = -30; z >= -50; z--) {
            int h = (-30 - z) * 3;
            // Each picture lies on the ones that came down before it: only what no nearer sheet covers is seen.
            boolean seen = sheet.has(x, h);
            for (int nearer = 0; nearer < index && seen; nearer++) seen = !SHEETS.get(nearer).has(x, h);
            if (seen && site.volume.isFull(x, FEET - 1, z)) o.set(x, FEET - 1, z, sheet.at(x, h));
        }
    }

    private static void start(LiveSite live) {
        live.clearMonument();
        live.stage("monument_folds");
        live.stage("court_shut");
        // The bell hangs at the very edge: whoever rang it starts further in.
        hold(live, ARENA - 2);
        for (int i = 0; i < SHEETS.size(); i++) {
            int sheet = SHEETS.size() - 1 - i;
            for (int step = 0; step < 3; step++) {
                int third = step;
                live.after(i * FOLD + step * FOLD / 3 + 1, () -> {
                    live.stage(fold(sheet, third));
                    dust(live, SHEETS.get(sheet), third);
                });
            }
        }
        keepIn(live, live.site.examDelay);
    }

    private static void dust(LiveSite live, Sheet sheet, int step) {
        live.sound(new BlockPos(0, FEET + 4, sheet.z), step < 2 ? SoundEvents.BOOK_PAGE_TURN : SoundEvents.WOOL_FALL, 4, 0.5f + step * 0.1f);
        for (int x = -28; x <= 28; x += 7) {
            Vec3 at = live.site.world(new Vec3(x, FEET + (2 - step) * sheet.top() / 3.0 + 1, sheet.z));
            live.level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 5, 2, 1, 0.5, 0.02);
        }
    }

    /** It gets up again, as every pop-up does when the page is opened. */
    private static void standUp(LiveSite live) {
        live.unstage("court_shut");
        for (int i = 0; i < SHEETS.size(); i++) {
            int sheet = i;
            for (int step = 2; step >= 0; step--) {
                int third = step;
                live.after(40 + i * 10 + (2 - step) * 3, () -> {
                    live.unstage(fold(sheet, third));
                    if (third == 0) live.sound(new BlockPos(0, FEET + 4, SHEETS.get(sheet).z), SoundEvents.BOOK_PAGE_TURN, 4, 0.8f);
                });
            }
        }
    }

    /** Nobody is under a sheet when it comes down, and nobody fights from outside. */
    private static void hold(LiveSite live, int edge) {
        for (ServerPlayer player : live.playersHere()) {
            Vec3 at = player.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
            double r = Math.hypot(at.x, at.z);
            if (player.isSpectator() || r < edge && at.y > FEET - 2) continue;
            live.run.teleport(player, live.site.world(new Vec3(at.x / r * 22, FEET, at.z / r * 22)), player.getYRot());
        }
    }

    /** From the first sheet until the fight is over. {@code early} is how many ticks it still is until the fight begins. */
    private static void keepIn(LiveSite live, int early) {
        if (early <= 0 && !live.fighting()) return;
        hold(live, EDGE);
        live.after(20, () -> keepIn(live, early - 20));
    }
}
