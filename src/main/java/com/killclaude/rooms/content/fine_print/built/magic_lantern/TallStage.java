package com.killclaude.rooms.content.fine_print.built.magic_lantern;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.TallTaleEntity;
import com.killclaude.rooms.content.fine_print.built.magic_lantern.Shadows.Stage;
import com.killclaude.rooms.content.fine_print.PaperBlocks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.WoolStand;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The big stage, where Tall Tale is (docs/layers/fine_print/MAGIC_LANTERN.md §4): 44 wide and 5 deep, two lamps behind the pane and
 * a switch for each on it, two ledges of shadow, and behind the right wall the wool and the way back.
 */
public final class TallStage {
    private TallStage() {}

    /** Along the stage: where the wolf stands at a lamp, where the switches are, where the ledges begin. */
    private static final int[] LAMP = {8, 35}, SWITCH = {17, 26}, LEDGE = {10, 29};
    private static final int LEDGE_WIDE = 5, LEDGE_HIGH = 3, SWAY = 3, SWAY_EVERY = 14;
    private static final String FIGHT = "boss";

    static void build(Site site, Sculpt s, Stage st) {
        int f = st.floor(), x0 = st.x0(), x1 = x0 + st.width() - 1, front = Shadows.FRONT_Z + (st.deep() - 3);
        BlockState black = PaperBlocks.CARD_BLACK.get().defaultBlockState();

        for (int lamp = 0; lamp < 2; lamp++) {
            int x = x0 + LAMP[lamp], z = front - 1, n = lamp;
            MagicLantern.lamp(s, x, f, f + 8, z);
            // Unlit it is black glass. Lit is a stage of the level.
            s.set(x, f + 8, z - 1, black);
            site.stage("lamp_" + lamp, o -> {
                o.set(x, f + 8, z - 1, PaperBlocks.LENS.get());
                for (int d = -1; d <= 1; d += 2) {
                    o.set(x + d, f + 8, z - 1, PaperBlocks.SHADE.get());
                    o.set(x, f + 8 + d, z - 1, PaperBlocks.SHADE.get());
                }
                // Its light on the screen: a row of bright cloth over its end of the stage.
                for (int dx = -7; dx <= 7; dx++) o.set(x0 + LAMP[n] + dx, f + st.height() - 1, 0, PaperBlocks.SCREEN_MARK.get());
            });
            BlockPos sw = new BlockPos(x0 + SWITCH[lamp], f + 1, 0);
            s.set(sw.getX(), sw.getY(), sw.getZ(), PaperBlocks.SWITCH.get());
            s.set(sw.getX(), sw.getY() - 1, sw.getZ(), PaperBlocks.BAND.get());
            s.set(sw.getX(), sw.getY() + 1, sw.getZ(), PaperBlocks.BAND.get());
            site.interacts.add(new Site.Interact("switch_" + lamp, sw, (live, player) -> light(live, st, n, true)));
        }
        for (int at : LEDGE) for (long cell : Shadows.ledge(at, at + LEDGE_WIDE - 1, LEDGE_HIGH, LEDGE_HIGH)) {
            for (int z = 1; z <= st.deep(); z++) s.set(x0 + Shadows.kx(cell), f + Shadows.ky(cell), z, PaperBlocks.SHADOW.get());
        }

        // The way in shuts, and the right wall has a door to behind the scenes.
        List<BlockPos> in = new ArrayList<>(), out = new ArrayList<>();
        for (int z = 1; z <= 3; z++) for (int y = 0; y <= 3; y++) in.add(new BlockPos(x0 - 1, f + y, z));
        for (int z = 1; z <= st.deep(); z++) for (int y = 0; y <= 3; y++) out.add(new BlockPos(x1 + 1, f + y, z));
        site.doors.put("big_in", new Site.Door("big_in", in, PaperBlocks.CARD_PALE.get().defaultBlockState(), false));
        site.doors.put("big_out", new Site.Door("big_out", out, PaperBlocks.CARD_PALE.get().defaultBlockState(), true));
        wings(site, s, st, x1 + 1, f, front);

        site.fights.add(new Site.Fight(FIGHT, Site.box(x0 + 3, f, 1, x1, f + 12, st.pane()), List.of("big_in"), List.of("big_out"),
                List.of(Site.ground(x0 + 4, f, 3), Site.ground(x0 + 14, f, 3), Site.ground(x0 + 30, f, 3), Site.ground(x0 + 40, f, 3)),
                0, 1, true, null, null));
        site.bosses.put(FIGHT, new Site.Boss(
                EnemyEntities.TALL_TALE.id(),
                new Vec3(x0 + 22.5, f, 1 + st.deep() / 2.0),
                (live, boss) -> {
                    live.memory().put("tall_tale", boss);
                    ((TallTaleEntity) boss).setStage(new Lit(live, st));
                },
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.tall_tale.round" + round)),
                player -> {}));
        site.onSetup.add(live -> {
            live.memory().put("lamp", 0);
            live.stage("lamp_0");
        });
    }

    /** Behind the scenes: a room past the right wall with the wool and the way back. */
    private static void wings(Site site, Sculpt s, Stage st, int x0, int f, int front) {
        BlockState black = PaperBlocks.CARD_BLACK.get().defaultBlockState();
        int x1 = x0 + 14;
        for (int x = x0; x <= x1; x++) for (int z = -2; z <= front; z++) {
            for (int y = MagicLantern.FEET - 3; y < f - 1; y++) s.set(x, y, z, black);
            s.set(x, f - 1, z, z >= 0 && z < front && x > x0 ? PaperBlocks.CARD.get().defaultBlockState() : black);
            boolean wall = x == x0 || x == x1 || z < 0 || z == front;
            for (int y = f; y < f + 8; y++) if (wall) s.set(x, y, z, black);
            else s.set(x, y, z, Sculpt.AIR);
            for (int y = f + 8; y <= f + st.height(); y++) s.set(x, y, z, y == f + st.height() && wall ? PaperBlocks.BAND.get().defaultBlockState() : black);
        }
        for (int x = x0 + 3; x < x1; x += 4) s.set(x, f + 7, 9, PaperBlocks.SHADE.get());
        WoolStand.build(site, s, MagicLantern.ID, x0 + 8, f, 13, Direction.NORTH);
        s.box(x0 + 9, f - 1, 1, x0 + 13, f - 1, 5, PaperBlocks.BAND.get());
        s.box(x0 + 10, f - 1, 2, x0 + 12, f - 1, 4, PaperBlocks.SHADE.get());
        site.portals.add(new Site.Portal("end_back", Site.box(x0 + 9, f, 1, x0 + 14, f + 3, 6), true, "back"));
    }

    /** Lights this lamp and puts the other out. Tall Tale hears of it. */
    public static void light(LiveSite live, Stage st, int lamp, boolean tell) {
        int now = (Integer) live.memory().getOrDefault("lamp", 0);
        BlockPos at = new BlockPos(st.x0() + SWITCH[lamp], st.floor() + 1, 1);
        if (now == lamp) {
            live.sound(at, SoundEvents.COPPER_TRAPDOOR_CLOSE, 1f, 0.6f);
            return;
        }
        live.unstage("lamp_" + now);
        live.stage("lamp_" + lamp);
        live.memory().put("lamp", lamp);
        live.sound(at, SoundEvents.COPPER_BULB_TURN_ON, 2f, 0.8f);
        live.sound(at, SoundEvents.FIRECHARGE_USE, 1.2f, 1.4f);
        if (live.memory().get("tall_tale") instanceof TallTaleEntity wolf && wolf.isAlive() && tell) wolf.lampChanged();
    }

    /** The stage during one fight. */
    private static final class Lit implements TallTaleEntity.Stage {
        private final LiveSite live;
        private final Stage st;
        /** How far the ledges have swayed, and which way they go. */
        private int swayed, way = 1;
        private boolean swaying;

        Lit(LiveSite live, Stage st) {
            this.live = live;
            this.st = st;
        }

        private double x(double local) {
            return live.site.origin.getX() + st.x0() + local;
        }

        @Override
        public double left() {
            return x(1);
        }

        @Override
        public double right() {
            return x(st.width() - 1);
        }

        @Override
        public double z() {
            return live.site.origin.getZ() + 1 + st.deep() / 2.0;
        }

        @Override
        public double floor() {
            return live.site.origin.getY() + st.floor();
        }

        @Override
        public float half() {
            return st.deep() / 2f;
        }

        @Override
        public double lampX(int lamp) {
            return x(LAMP[lamp] + 0.5);
        }

        @Override
        public int lit() {
            return (Integer) live.memory().getOrDefault("lamp", 0);
        }

        @Override
        public void round(int round) {
            if (round < 3 || swaying) return;
            swaying = true;
            live.after(SWAY_EVERY, this::sway);
        }

        /** The lamps swing, so both ledges go three to one side and three to the other, a block at a time, and carry who stands on them. */
        private void sway() {
            if (live.isCleared(FIGHT) || !live.fighting(FIGHT)) {
                // Back where they were, for whoever comes next.
                while (swayed != 0) step(-Integer.signum(swayed));
                swaying = false;
                return;
            }
            live.after(SWAY_EVERY, this::sway);
            if (Math.abs(swayed + way) > SWAY) way = -way;
            step(way);
        }

        private void step(int by) {
            BlockState shadow = PaperBlocks.SHADOW.get().defaultBlockState(), air = Blocks.AIR.defaultBlockState();
            int y = st.floor() + LEDGE_HIGH;
            for (int at : LEDGE) {
                int from = st.x0() + at + swayed, gone = by > 0 ? from : from + LEDGE_WIDE - 1, come = by > 0 ? from + LEDGE_WIDE : from - 1;
                for (int z = 1; z <= st.deep(); z++) {
                    live.set(new BlockPos(gone, y, z), air);
                    live.set(new BlockPos(come, y, z), shadow);
                }
                AABB on = live.site.world(Site.box(Math.min(gone, come), y + 1, 1, Math.max(gone, come) + 1, y + 2, 1 + st.deep()));
                for (LivingEntity one : live.level.getEntitiesOfClass(LivingEntity.class, on, e -> e.isAlive() && !e.isSpectator() && !(e instanceof TallTaleEntity))) {
                    if (one instanceof ServerPlayer player) player.connection.teleport(one.getX() + by, one.getY(), one.getZ(), one.getYRot(), one.getXRot());
                    else one.setPos(one.getX() + by, one.getY(), one.getZ());
                }
            }
            swayed += by;
        }
    }
}
