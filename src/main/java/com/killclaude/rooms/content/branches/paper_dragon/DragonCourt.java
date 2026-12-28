package com.killclaude.rooms.content.branches.paper_dragon;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.PaperDragonEntity;
import com.killclaude.rooms.content.fine_print.PaperBlocks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The court the dragon lies round, and its head (docs/layers/fine_print/PAPER_DRAGON.md §4). Six creases cross the floor: one before each
 * side, where the head can lie, in two halves, and two through the middle. The head is blocks, built once for each side and shown one
 * at a time.
 */
final class DragonCourt {
    private DragonCourt() {}

    /** From the middle of the court: the fold before a nose, the nose itself, and where the head begins. */
    static final int NEAR = 9, NOSE = 13;
    private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    static void build(Site site, Sculpt s, String fight, int feet) {
        Map<String, Breath.Fold> folds = new HashMap<>();
        for (int q = 0; q < 4; q++) {
            Direction side = SIDES[q], right = side.getClockWise();
            for (int half = 0; half < 2; half++) {
                List<BlockPos> cells = new ArrayList<>();
                for (int r = half == 0 ? -4 : 0; r <= (half == 0 ? -1 : 4); r++) cells.add(crease(s, side.getStepX() * NEAR + right.getStepX() * r, feet, side.getStepZ() * NEAR + right.getStepZ() * r, right.getAxis()));
                folds.put(q + "_" + half, new Breath.Fold("court_" + q + "_" + half, cells, right.getAxis(), 0));
            }
        }
        for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
            List<BlockPos> cells = new ArrayList<>();
            for (int i = -5; i <= 5; i++) cells.add(crease(s, axis == Direction.Axis.X ? i : 0, feet, axis == Direction.Axis.X ? 0 : i, axis));
            folds.put("mid_" + axis.getName(), new Breath.Fold("court_mid_" + axis.getName(), cells, axis, 0));
        }
        for (int q = 0; q < 4; q++) {
            int quarter = q;
            site.stage("head_" + q, o -> head(o, quarter, feet, false));
            site.stage("head_" + q + "_open", o -> head(o, quarter, feet, true));
        }
        site.onSetup.add(live -> {
            if (!live.isCleared(fight)) live.stage("head_0");
        });

        site.bosses.put(fight, new Site.Boss(
                EnemyEntities.PAPER_DRAGON.id(),
                nose(0, feet).add(0, 0, 0),
                (live, boss) -> ((PaperDragonEntity) boss).setArena(new Court(live, folds, feet)),
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.paper_dragon.round" + round)),
                player -> {}));
    }

    private static BlockPos crease(Sculpt s, int x, int feet, int z, Direction.Axis line) {
        s.set(x, feet - 1, z, PaperBlocks.crease(line, false));
        return new BlockPos(x, feet - 1, z);
    }

    static Vec3 nose(int quarter, int feet) {
        Direction side = SIDES[quarter];
        return new Vec3(0.5 + side.getStepX() * NOSE, feet, 0.5 + side.getStepZ() * NOSE);
    }

    /** The court during one fight. */
    private static final class Court implements PaperDragonEntity.Arena {
        private final LiveSite live;
        private final Map<String, Breath.Fold> folds;
        private final int feet;
        private final Set<String> shown = new HashSet<>(), up = new HashSet<>();
        private int lies = 0;
        private boolean open;

        Court(LiveSite live, Map<String, Breath.Fold> folds, int feet) {
            this.live = live;
            this.folds = folds;
            this.feet = feet;
        }

        @Override
        public Vec3 centre() {
            return live.site.world(new Vec3(0.5, feet, 0.5));
        }

        @Override
        public Vec3 nose(int quarter) {
            return live.site.world(DragonCourt.nose(quarter, feet));
        }

        @Override
        public void head(int quarter, boolean plates) {
            if (quarter != lies) {
                live.unstage("head_" + lies + "_open");
                live.unstage("head_" + lies);
            } else if (open && !plates) {
                live.unstage("head_" + lies + "_open");
            }
            lies = quarter;
            open = plates;
            live.stage("head_" + quarter);
            if (plates) live.stage("head_" + quarter + "_open");
        }

        @Override
        public void warn(int quarter, int round, int breath) {
            lower();
            shown.clear();
            if (round == 1) shown.addAll(folds.keySet());
            else {
                // One half of the fold before its nose, the one through the middle that lies across its breath, and the far one.
                shown.add(quarter + "_" + breath % 2);
                shown.add("mid_" + SIDES[quarter].getClockWise().getAxis().getName());
                shown.add((quarter + 2) % 4 + "_0");
                shown.add((quarter + 2) % 4 + "_1");
            }
            for (String id : shown) Folds.warn(live, folds.get(id), true);
        }

        @Override
        public void raise() {
            for (String id : shown) {
                for (int layer = 1; layer <= Breath.FOLD_HEIGHT; layer++) {
                    int l = layer;
                    live.after(layer * 2 - 2, () -> Folds.raise(live, folds.get(id), feet, l));
                }
                up.add(id);
            }
        }

        @Override
        public void lower() {
            for (String id : up) {
                for (int layer = Breath.FOLD_HEIGHT; layer >= 1; layer--) Folds.lower(live, folds.get(id), feet, layer);
            }
            for (String id : shown) Folds.warn(live, folds.get(id), false);
            up.clear();
            shown.clear();
        }

        @Override
        public boolean turnsBack(Vec3 nose, Vec3 aim) {
            return Breath.sheltered(live.level, nose.subtract(0, 0.9, 0), aim, PaperDragonEntity.TURNS_BACK);
        }

        @Override
        public boolean sheltered(Vec3 chest, Vec3 nose) {
            Vec3 to = nose.subtract(chest).multiply(1, 0, 1);
            return Breath.sheltered(live.level, chest, to.normalize(), Math.max(0, to.length() - 2));
        }
    }

    // ---- The head ----------------------------------------------------------------------------------------

    /**
     * Its head, lying on the court floor with the snout towards the middle, and the neck coming over its own body behind it.
     * {@code a} is how far a block is from the middle of the court, {@code r} how far to the side.
     */
    private static void head(Sculpt o, int quarter, int feet, boolean open) {
        Direction side = SIDES[quarter], right = side.getClockWise();
        BlockState scales = PaperBlocks.SCALES.get().defaultBlockState(), band = PaperBlocks.BAND.get().defaultBlockState(), steel = PaperBlocks.STEEL.get().defaultBlockState(),
                cloth = PaperBlocks.CLOTH.get().defaultBlockState(), tooth = PaperBlocks.PAGE.get().defaultBlockState(), eye = PaperBlocks.SHADE.get().defaultBlockState(),
                glow = PaperBlocks.LANTERN.get().defaultBlockState(), plate = open ? scales : steel;
        Put put = (a, r, y, state) -> o.set(side.getStepX() * a + right.getStepX() * r, feet + y, side.getStepZ() * a + right.getStepZ() * r, state);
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
                put.at(a, r, 5, a <= 16 ? plate : scales);
                if (Math.abs(r) < top) put.at(a, r, 6, a <= 16 ? plate : scales);
                // The back of the mouth, with its fire in it.
                if (a >= 20) for (int y = 1; y <= 3; y++) put.at(a, r, y, Math.abs(r) <= 1 && y == 2 ? glow : scales);
            }
        }
        // Nostrils, brow, eyes.
        put.at(NOSE + 1, -2, 5, open ? band : steel);
        put.at(NOSE + 1, 2, 5, open ? band : steel);
        for (int a = 17; a <= 22; a++) for (int r = -4; r <= 4; r++) {
            put.at(a, r, 7, a == 17 && Math.abs(r) >= 2 ? eye : a == 17 && Math.abs(r) <= 1 ? plate : scales);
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
        // The neck, up and back over its own body.
        for (int i = 0; i <= 16; i++) {
            double a = 21 + i * 0.5, y = 4 + i * 0.5, rad = 3.6;
            for (int da = -4; da <= 4; da++) for (int r = -4; r <= 4; r++) for (int dy = -4; dy <= 4; dy++) {
                int ca = (int) Math.round(a) + da, cy = (int) Math.round(y) + dy;
                double far = Math.sqrt(Math.pow(ca - a, 2) + r * r + Math.pow(cy - y, 2));
                if (far > rad || ca <= 21 || cy < 1) continue;
                boolean hoop = Math.floorMod(ca + cy, 6) == 0;
                put.at(ca, r, cy, hoop ? band : scales);
            }
        }
    }

    private interface Put {
        void at(int a, int r, int y, BlockState state);
    }
}
