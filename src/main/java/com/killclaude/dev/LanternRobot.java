package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.quick;
import static com.killclaude.dev.RunSelfTest.slay;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.TallTaleEntity;
import com.killclaude.rooms.content.fine_print.built.magic_lantern.MagicLantern;
import com.killclaude.rooms.content.fine_print.built.magic_lantern.Shadows;
import com.killclaude.rooms.content.fine_print.built.magic_lantern.TallStage;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/**
 * A robot goes through The Magic Lantern: gradlew runRunSelfTest -Pboss=branch/magic_lantern. In the three solved rooms it makes the
 * moves that docs/layers/fine_print/lantern_rooms.py prints, standing where that says, and checks after each that it is where the
 * model puts it. It checks that the plate can be pressed from there. It does not walk between them: that a place is in reach is the model's word. Pictures in build/room-review/boss/.
 */
final class LanternRobot {
    private LanternRobot() {}

    /** One move: the card, bigger (1) or smaller (-1), and the cell to stand in while it happens. */
    private record Move(String card, int by, int x, int y) {}

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "terraces", RunSelfTest.SEED, StartingSet.BLADE, "branch/magic_lantern"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite live = on(() -> run.sites().stream().filter(s -> s.site.id.equals("magic_lantern")).findFirst().orElseThrow());

        // 1: the hill. The first push is a real click on the handle.
        Shadows.Stage hill = MagicLantern.HILL;
        stand(live, hill, 3, 0);
        house(live, hill, "1_hill");
        // The card shows what it does once, by itself: smaller with its white outline, and back.
        until("the hill's card to show itself", 200, () -> Shadows.stop(live, hill, "a") == 1);
        house(live, hill, "1_hill_shown");
        until("the hill's card to go back", 200, () -> Shadows.stop(live, hill, "a") == 2 && !Shadows.moving(live, hill));
        waitTicks(10);
        stand(live, hill, 5, 0);
        act(() -> live.use(me(), live.site.world(new BlockPos(hill.x0() + 5, hill.floor() + 1, 0))));
        house(live, hill, "1_hill_warned");
        waitTicks(Shadows.WARNING);
        check(on(() -> Shadows.stop(live, hill, "a")) == 1, "a click on the hill's handle did not make its shadow smaller");
        // Then from on top of it, with the same plates: twice up, and no run.
        solve(live, hill, 8, new Move("a", -1, 5, 0), new Move("a", 1, 7, 2), new Move("a", 1, 7, 4));
        house(live, hill, "1_hill_up");

        // 2: shadow boxing. Making the big shadow small drops the crates that stood on it.
        Shadows.Stage boxing = MagicLantern.BOXING;
        stand(live, boxing, 3, 0);
        until("shadow boxing", 300, () -> live.fighting("boxing"));
        waitTicks(40);
        house(live, boxing, "2_boxing");
        act(() -> Shadows.push(live, boxing, "a", -1));
        waitTicks(Shadows.WARNING + 30);
        double crate = on(() -> {
            java.util.UUID id = live.bodyId("boxing_crate_13");
            Vec3 at = id == null ? null : com.killclaude.physics.SableBridge.position(live.level, id);
            return at == null ? 99 : at.y - live.site.origin.getY() - boxing.floor();
        });
        check(crate < 6, "the crate did not fall when its shadow went, it is " + crate + " over the floor");
        house(live, boxing, "2_boxing_dropped");
        slay("shadow boxing", run, live, () -> live.isCleared("boxing"));

        // 3: wall and tower.
        Shadows.Stage tower = MagicLantern.TOWER;
        stand(live, tower, 3, 0);
        house(live, tower, "3_tower");
        solve(live, tower, 6, new Move("a", -1, 7, 0), new Move("a", -1, 7, 0), new Move("b", -1, 8, 0), new Move("b", -1, 8, 0), new Move("a", 1, 10, 3), new Move("a", 1, 10, 3),
                new Move("b", 1, 10, 3));
        house(live, tower, "3_tower_up");

        Shadows.Stage box = MagicLantern.BOX;
        stand(live, box, 3, 0);
        look(live, new Vec3(box.x0() + 12, box.floor() + 3, 10), "4_box");

        // 5: the house and the chimney.
        Shadows.Stage chimney = MagicLantern.CHIMNEY;
        stand(live, chimney, 3, 0);
        house(live, chimney, "5_chimney");
        solve(live, chimney, 12, new Move("b", -1, 8, 0), new Move("a", -1, 20, 0), new Move("a", -1, 20, 0), new Move("a", 1, 14, 3), new Move("a", 1, 14, 6));
        house(live, chimney, "5_chimney_up");

        // 6: Tall Tale. Wait until it stands at the lit lamp, then light the other one.
        Shadows.Stage big = MagicLantern.BIG;
        stand(live, big, 22, 0);
        until("Tall Tale", 300, () -> live.fighting("boss"));
        TallTaleEntity[] found = {null};
        for (int i = 0; i < 100 && found[0] == null; i++) {
            found[0] = on(() -> RunSelfTest.enemies(live.level).stream().filter(e -> e instanceof TallTaleEntity).map(e -> (TallTaleEntity) e).findFirst().orElse(null));
            waitTicks(4);
        }
        TallTaleEntity wolf = found[0];
        check(wolf != null, "no Tall Tale on its stage");
        if (wolf != null) {
            PlaygroundSelfTest.aimAt = () -> wolf.position().add(0, 2, 0);
            for (int i = 0; i < 400 && !on(wolf::atLamp); i++) {
                act(() -> {
                    if (me().getHealth() < 12) me().setHealth(20);
                });
                waitTicks(2);
            }
            check(on(wolf::atLamp), "Tall Tale never got to the lit lamp");
            waitTicks(20);
            house(live, big, "6_tall");
            quick("lantern_6_tall_near");
            check(!on(wolf::isDown), "Tall Tale is down before anybody touched a switch");
            // Its paw and its jaws, once each, as they hit.
            boolean paw = false, bite = false;
            for (int i = 0; i < 600 && !(paw && bite); i++) {
                act(() -> me().setHealth(20));
                boolean hits = on(() -> wolf.getEnemyState() == com.killclaude.enemy.EnemyState.ATTACK);
                if (hits && !paw && on(wolf::paws)) {
                    quick("lantern_6_paw");
                    paw = true;
                } else if (hits && !bite && on(wolf::bites)) {
                    quick("lantern_6_bite");
                    bite = true;
                }
                waitTicks(1);
            }
            check(paw && bite, "Tall Tale stood at its lamp and never hit");
            act(() -> TallStage.light(live, big, 1, true));
            waitTicks(25);
            check(on(wolf::isDown), "the other lamp was lit while it stood at this one, and it is not a puppy");
            house(live, big, "6_puppy");
        }
        slay("Tall Tale", run, live, () -> live.isCleared("boss"));
        stand(live, big, 40, 0);
        look(live, new Vec3(big.x0() + 52, big.floor() + 2, 13), "7_wool");
        act(RunManager::quit);
        waitTicks(20);
        PlaygroundSelfTest.aimAt = null;
        log("  magic lantern: through the whole house");
    }

    /** Makes the moves, each from the cell the solver names, and checks the last one leaves the robot this high over the stage's floor. */
    private static void solve(LiveSite live, Shadows.Stage st, int ends, Move... moves) {
        for (Move move : moves) {
            stand(live, st, move.x(), move.y());
            check(on(() -> pressable(live, st, move)), st.id() + ": no plate for " + move + " is in reach and in sight from there");
            boolean moved = on(() -> Shadows.push(live, st, move.card(), move.by()));
            check(moved, st.id() + ": card " + move.card() + " would not move by " + move.by());
            waitTicks(Shadows.WARNING + 8);
            int wanted = on(() -> Shadows.settle(live, st, move.x(), move.y()));
            double at = on(() -> me().getY() - live.site.origin.getY() - st.floor());
            check(Math.abs(at - wanted) < 0.6, st.id() + ": after " + move + " the robot is " + at + " over the floor, the model says " + wanted);
        }
        double at = on(() -> me().getY() - live.site.origin.getY() - st.floor());
        check(Math.abs(at - ends) < 0.6, st.id() + ": the last move should leave the robot " + ends + " up, it is " + at);
        log("  {}: {} moves, as the solver has them", st.id(), moves.length);
    }

    /** Whether somebody who stands there can press the plate for this move: within a hand's reach of their eyes, and nothing between. */
    private static boolean pressable(LiveSite live, Shadows.Stage st, Move move) {
        Vec3 eye = me().getEyePosition();
        for (Shadows.Handle handle : st.handles()) {
            if (!handle.card().equals(move.card())) continue;
            BlockPos plate = live.site.world(new BlockPos(st.x0() + handle.x(), st.floor() + handle.y() + (move.by() > 0 ? 1 : 0), 0));
            Vec3 face = Vec3.atCenterOf(plate).add(0, 0, 0.5);
            if (face.distanceTo(eye) > me().blockInteractionRange()) continue;
            var seen = live.level.clip(new net.minecraft.world.level.ClipContext(eye, face.add(face.subtract(eye).normalize().scale(0.1)),
                    net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, me()));
            if (seen.getBlockPos().equals(plate)) return true;
        }
        return false;
    }

    /** A picture as the player has it: on a stage that is the view from the side. */
    private static void house(LiveSite live, Shadows.Stage st, String name) {
        waitTicks(20);
        quick("lantern_" + name);
    }

    private static void stand(LiveSite live, Shadows.Stage st, int x, int y) {
        act(() -> live.run.teleport(me(), live.site.world(st.stand(x, y)), -90));
        waitTicks(6);
    }

    private static void look(LiveSite live, Vec3 local, String name) {
        PlaygroundSelfTest.aimAt = () -> live.site.world(local);
        waitTicks(25);
        quick("lantern_" + name);
    }
}
