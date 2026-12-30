package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.click;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.quick;
import static com.killclaude.dev.RunSelfTest.slay;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.PrompterEntity;
import com.killclaude.rooms.content.onboarding.built.playhouse.Playhouse;
import com.killclaude.rooms.content.onboarding.built.playhouse.Stage;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A robot plays The Playhouse: gradlew runRunSelfTest -Pboss=branch/playhouse. It pulls the first rope, plays both acts, falls through a trapdoor,
 * drops a shutter on every heckler as it takes its breath, walks up the stairs, and pulls the right rope while The Prompter takes its breath. Whole runs do
 * it too, without the pictures and up to the boss.
 */
final class PlayRobot {
    private PlayRobot() {}

    private static final String MAP = "terraces.drop_tower.playhouse";
    private static final int X = 86, F = 47, Z = 68, U = 36;

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), MAP, RunSelfTest.SEED, StartingSet.BLADE, "branch/playhouse"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite live = run.hub();
        puzzles(run, live, true);
        put(live, 0, F, -2.5);
        until("The Prompter", 400, () -> live.fighting("play_three"));
        for (int round = 1; round <= 3; round++) round(live, round);
        until("the end of the fight", 400, () -> live.isCleared("play_three"));
        waitTicks(50);
        put(live, 11, F, 1);
        look(live, new Vec3(21, F + 1.5, 0), true, "7_box");
        walk(live, 17, 0.5, () -> true);
        act(RunManager::quit);
        waitTicks(20);
        PlaygroundSelfTest.aimAt = null;
    }

    static void puzzles(Run run, LiveSite live, boolean pictures) {
        MinecraftServer server = live.level.getServer();
        float fast = on(() -> server.tickRateManager().tickrate());
        act(() -> server.tickRateManager().setTickRate(20));
        Stage stage = on(() -> Playhouse.on(live));
        put(live, -23, F, 0.5);
        look(live, new Vec3(-20, F + 1.5, 0), pictures, "0_foyer");
        RunSelfTest.hint(run, Playhouse.ID);
        pull(live, "play_first");
        waitTicks(4);
        walk(live, -14, 0, () -> true);
        look(live, new Vec3(0, F + 4, 0), pictures, "1_stage");

        put(live, 0, F, -2.5);
        until("the first act", 200, () -> live.fighting("play_one"));
        if (pictures) {
            waitTicks(50);
            for (int i = 0; i < 4; i++) {
                int side = i;
                act(() -> click(live, stage.rope(side)));
            }
            waitTicks(5);
            quick("play_1_falls");
            waitTicks(20);
            for (int i = 0; i < 4; i++) {
                int side = i;
                check(on(() -> stage.isDown(side)), "flat " + i + " did not come down");
            }
            quick("play_1_cover");
        }
        slay("play_one", run, live, () -> live.isCleared("play_one"));
        waitTicks(20);

        // Down through the western one.
        check(on(() -> stage.isOpen(3)), "the trapdoors are shut after the first act");
        put(live, -5.5, F, 3);
        look(live, new Vec3(-9, F, 0), pictures, "2_fall");
        walk(live, -9, 0, () -> me().getY() - live.site.origin.getY() < F - 4);
        until("the landing", 100, () -> me().isInWater() || me().onGround());
        check(on(() -> me().getHealth()) > 1, "the fall hurt");
        swimOut(live);
        put(live, -11, U, 5);
        look(live, new Vec3(0, U + 3, 0), pictures, "3_hecklers");
        // A shutter pulled before the breath is up again before the shout.
        until("a heckler", 200, () -> stage.hecklers.watch() >= 0);
        int first = on(() -> stage.hecklers.watch());
        pull(live, "play_shutter_" + first);
        until("its shout", 300, () -> stage.hecklers.watch() != first);
        check(on(() -> stage.hecklers.lamps()) == 0, "a shutter pulled as the heckler came up counted");
        int pulls = 0;
        boolean pictured = !pictures;
        for (int tries = 0; tries < 3000 && !on(() -> live.facts().has(Playhouse.ID, "hecklers")); tries++) {
            int window = on(() -> stage.hecklers.breathing());
            if (window >= 0) {
                if (!pictured) {
                    waitTicks(8);
                    quick("play_3_breath");
                    pictured = true;
                }
                pull(live, "play_shutter_" + window);
                pulls++;
                if (pulls == 1 && pictures) {
                    waitTicks(8);
                    quick("play_3_shut");
                }
            }
            waitTicks(1);
        }
        check(on(() -> live.facts().has(Playhouse.ID, "hecklers")), "the hecklers are not quiet after " + pulls + " pulls");
        if (pictures) quick("play_3_quiet");
        // Out and up on its own feet.
        put(live, 6.5, U, 10.5);
        walk(live, 6.5, 17, () -> true);
        walk(live, -9, 17, () -> true);
        check(on(() -> me().getY() - live.site.origin.getY()) > F - 0.6, "the stairs do not reach the house");
        look(live, new Vec3(0, F + 3, 0), pictures, "4_harbour");

        put(live, 0, F, -2.5);
        until("the second act", 200, () -> live.fighting("play_two"));
        if (pictures) {
            until("a trapdoor", 400, () -> stage.isOpen(0));
            look(live, new Vec3(0, F, -9), true, "4_trap");
        }
        slay("play_two", run, live, () -> live.isCleared("play_two"));
        waitTicks(20);
        for (int i = 0; i < 4; i++) {
            int side = i;
            check(!on(() -> stage.isOpen(side)), "trapdoor " + i + " stays open after the second act");
        }
        put(live, -15, F, 2);
        act(() -> server.tickRateManager().setTickRate(fast));
        PlaygroundSelfTest.aimAt = null;
        log("  the playhouse: both acts, and the hecklers quiet after {} pulls", pulls);
    }

    private static void swimOut(LiveSite live) {
        if (!on(() -> me().isInWater())) return;
        Vec3 to = at(live, -4.5, U, 0);
        PlaygroundSelfTest.aimAt = () -> to.add(0, 3, 0);
        waitTicks(4);
        PlaygroundSelfTest.holdForward = true;
        PlaygroundSelfTest.holdJump = true;
        try {
            until("the way out of the water", 200, () -> !me().isInWater() && me().onGround());
        } finally {
            PlaygroundSelfTest.holdForward = false;
            PlaygroundSelfTest.holdJump = false;
        }
    }

    /** Pulls the rope on its side as it takes its breath. */
    private static void round(LiveSite live, int round) {
        until("round " + round, 400, () -> boss(live) != null && boss(live).round() == round && boss(live).getEnemyState() == EnemyState.MOVE);
        Stage stage = on(() -> Playhouse.on(live));
        PlaygroundSelfTest.aimAt = () -> boss(live) == null ? me().getEyePosition() : boss(live).position().add(0, 2, 0);
        waitTicks(12);
        quick("play_5_round" + round);
        int pulls = 0;
        boolean breath = false, pictured = false;
        for (int tries = 0; tries < 2400 && !on(() -> boss(live).isDown()); tries++) {
            boolean now = on(() -> {
                me().setHealth(me().getMaxHealth());
                return boss(live).breathes();
            });
            if (now && !breath) {
                int side = on(() -> boss(live).side());
                // Beside the pole, on the side away from it, where the flat hides whoever stands there.
                Vec3 off = on(() -> stage.trap(side)).subtract(on(() -> stage.trap(-1))).normalize().scale(-1.6);
                act(() -> live.run.teleport(me(), stage.trap(-1).add(off), 0));
                waitTicks(3);
                if (on(() -> !stage.isDown(side) && stage.ready(side))) {
                    act(() -> click(live, stage.rope(side)));
                    pulls++;
                }
                if (!pictured) {
                    waitTicks(14);
                    quick("play_5_breath" + round);
                    pictured = true;
                }
            }
            breath = now;
            waitTicks(1);
        }
        check(on(() -> boss(live).isDown()), "round " + round + ": no shout came back after " + pulls + " pulls");
        // From the side, clear of the pole and the flat.
        act(() -> {
            Vec3 to = stage.trap(boss(live).side()), out = to.subtract(stage.trap(-1)).normalize();
            live.run.teleport(me(), to.add(out.z * 6 - out.x * 1.5, 0, -out.x * 6 - out.z * 1.5), 0);
        });
        waitTicks(20);
        quick("play_6_down" + round);
        act(() -> Combat.api().damage(DamageEvent.of(me(), boss(live), KcIds.id("selftest"), DamageEvent.Kind.MELEE, 5000).noCrit().hitStop(0)));
        waitTicks(20);
        log("  the prompter: round {} done after {} pulls", round, pulls);
    }

    private static @Nullable PrompterEntity boss(LiveSite live) {
        for (Entity e : live.level.getAllEntities()) if (e instanceof PrompterEntity boss && boss.isAlive()) return boss;
        return null;
    }

    private static void pull(LiveSite live, String id) {
        BlockPos at = live.site.interacts.stream().filter(i -> i.id().equals(id)).map(Site.Interact::pos).findFirst().orElseThrow();
        act(() -> click(live, at));
    }

    /** From the middle of the stage, at a height of the level. */
    private static Vec3 at(LiveSite live, double dx, double y, double dz) {
        return live.site.world(new Vec3(X + 0.5 + dx, y, Z + 0.5 + dz));
    }

    private static void put(LiveSite live, double dx, double y, double dz) {
        act(() -> live.run.teleport(me(), at(live, dx, y, dz), 0));
        waitTicks(6);
    }

    /** On its own feet, until it is there and {@code there} holds, or only the latter. */
    private static void walk(LiveSite live, double dx, double dz, java.util.function.BooleanSupplier there) {
        Vec3 to = at(live, dx, 0, dz);
        PlaygroundSelfTest.aimAt = () -> new Vec3(to.x, me().getEyeY(), to.z);
        waitTicks(4);
        PlaygroundSelfTest.holdForward = true;
        try {
            until("a walk to " + dx + ", " + dz, 300, () -> me().position().subtract(to).horizontalDistance() < 1.2 && there.getAsBoolean() || me().getY() - live.site.origin.getY() < U - 1.5);
        } finally {
            PlaygroundSelfTest.holdForward = false;
        }
    }

    private static void look(LiveSite live, Vec3 at, boolean pictures, String name) {
        Vec3 to = at(live, at.x, at.y, at.z);
        PlaygroundSelfTest.aimAt = () -> to;
        if (!pictures) return;
        waitTicks(14);
        quick("play_" + name);
    }
}
