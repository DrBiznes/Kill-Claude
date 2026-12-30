package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KillClaude;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.content.frontier.built.derby.Course;
import com.killclaude.rooms.content.frontier.built.derby.Derby;
import com.killclaude.rooms.content.frontier.built.few_shot.FewShot;
import com.killclaude.rooms.content.frontier.FrontierModule;
import com.killclaude.rooms.content.frontier.Frontier;
import com.killclaude.rooms.content.frontier.FrontierHorse;
import com.killclaude.rooms.content.frontier.FrontierWalk;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundPlayerLookAtPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * The Frontier with a real client, for {@link PlaygroundSelfTest}: pictures of its land, a horse ridden with the real keys, and
 * The Derby's heats ridden against Odds-On. The robot looks where the course goes and holds forward and sprint, as a player would.
 */
final class FrontierScript {
    private FrontierScript() {}

    private static Vec3 at(ServerPlayer player) {
        return FrontierWalk.local(player.position());
    }

    private static void look(ServerPlayer player, double x, double y, double z, float yaw, float pitch) {
        Vec3 to = FrontierWalk.world(x, y, z);
        player.stopRiding();
        player.teleportTo(player.serverLevel(), to.x, to.y, to.z, Set.of(), yaw, pitch);
    }

    private static void arrive(Map<String, PlacedButton> buttons, String visit) {
        BlockPos board = buttons.get("frontier/" + visit).buttonPos();
        view(120, board.getX() + 0.5, board.getY() + 6, board.getZ() + 0.5, 0, 40, true);
        press(buttons, "frontier/" + visit, 5);
        // Sculpted and put up on the way: a slow machine needs a while.
        then(500, p -> {});
        then(5, p -> check("in The Frontier", FrontierWalk.walks(p), "at " + at(p)));
    }

    /** Everybody who lives there is there, a Drifter under one hat each, and the gang round their fire. */
    static void locals(Map<String, PlacedButton> buttons) {
        arrive(buttons, "run");
        then(60, p -> {
            java.util.List<com.killclaude.world.locals.LocalEntity> all = p.serverLevel().getEntitiesOfClass(com.killclaude.world.locals.LocalEntity.class, p.getBoundingBox().inflate(400), l -> l.folk() == com.killclaude.world.locals.Folk.DRIFTER);
            check("sixteen Drifters live here", all.size() == 16, all.size() + " of them");
            check("six of them are the gang, in lint", all.stream().filter(l -> l.dress() >= 4).count() == 6, all.stream().map(l -> l.who() + " " + l.dress()).toList().toString());
        });
        double[][] views = {{-61.5, 66, 47.5, 125, 12}, {-65.5, 65, 45.5, 135, 5}, {0.5, 65, 52, 120, 5}, {0.5, 65, 100, 180, 2}, {0.5, 65, 118, -60, 5}, {0.5, 65, 150, -20, 5}, {-1, 65, 125, 65, 8}};
        for (double[] v : views) then(60, p -> look(p, v[0], v[1], v[2], (float) v[3], (float) v[4]));
        then(40, p -> {});
    }

    /** In a run: a horse left in the street finds its post, then what each wool does, seen from where it shows. A step waits after it acts. */
    static void wools(Map<String, PlacedButton> buttons) {
        arrive(buttons, "run");
        FrontierHorse[] horse = new FrontierHorse[1];
        // Ridden a moment and left: getting off is what starts its wait. Its rider's own game says where that is.
        Vec3[] left = new Vec3[1];
        then(30, p -> {
            horse[0] = FrontierWalk.horse(p.serverLevel(), p);
            Vec3 to = FrontierWalk.world(0.5, 65, 128.5);
            horse[0].moveTo(to.x, to.y, to.z, 180, 0);
            p.startRiding(horse[0], true);
        });
        then(300, p -> {
            left[0] = FrontierWalk.local(horse[0].position());
            look(p, left[0].x, 65, left[0].z + 24, 180, 5);
            PlaygroundSelfTest.closeUp = true;
        });
        then(5, p -> {
            PlaygroundSelfTest.closeUp = false;
            Vec3 at = FrontierWalk.local(horse[0].position());
            check("a horse left beside a post steps up to it", at.distanceTo(left[0]) > 0.5 && horse[0].getNavigation().isDone(), "left at " + left[0] + ", stands at " + at);
        });
        then(60, p -> look(p, -9, 66, 112.5, 90, 5));
        then(40, p -> wool(p));
        then(60, p -> look(p, 0.5, 65, 150.5, 180, 0));
        then(40, p -> {
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            look(p, 84, 76, -46, 138, 22);
        });
        then(190, p -> wool(p));
        then(280, p -> PlaygroundSelfTest.closeUp = true);
        then(40, p -> {
            PlaygroundSelfTest.closeUp = false;
            Vec3 bed = FrontierWalk.world(62, Frontier.FLOOR - 1, -72);
            boolean wet = false;
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(bed).offset(-6, 0, -6), BlockPos.containing(bed).offset(6, 0, 6))) wet |= !p.serverLevel().getFluidState(pos).isEmpty();
            check("the flood left a river", wet, "water round " + bed);
        });
        then(60, p -> look(p, 120, 72, -30, 100, 25));
        then(60, p -> look(p, 0.5, 66, 30, 180, -10));
        then(100, p -> wool(p));
        then(20, p -> p.setGameMode(net.minecraft.world.level.GameType.ADVENTURE));
    }

    /** The playground menu's button, which works from inside a run as the menu itself does. */
    private static void wool(ServerPlayer player) {
        var result = com.killclaude.playground.menu.PlaygroundMenu.run(player, "frontier/next_wool");
        check("Next wool", result.success(), result.says().getString());
    }

    static void all(Map<String, PlacedButton> buttons) {
        land(buttons);
        for (int heat = 1; heat <= 3; heat++) race(heat);
    }

    /**
     * One step of a robot in the showdown with Odds-On. It holds forward all the time, and this says where it looks: out of his
     * line to the side it is on already, or at him with a carrot when he is out of breath. A robot can't click, so it is put back
     * on its horse when it is thrown.
     *
     * @return whether it was thrown since the last step
     */
    static boolean duelStep(ServerPlayer p) {
        boolean thrown = !(p.getVehicle() instanceof FrontierHorse);
        if (thrown && p.onGround()) p.startRiding(FrontierWalk.horse(p.serverLevel(), p), true);
        double[] his = Derby.duelAt();
        Vec3 me = FrontierWalk.local(p.position());
        double tx, tz;
        if (Derby.duel() == Derby.Duel.WINDED) {
            tx = his[0];
            tz = his[1];
            if (Math.hypot(me.x - tx, me.z - tz) < 9) com.killclaude.rooms.content.frontier.RanchCarrotItem.spur(p);
        } else {
            double px = -his[3], pz = his[2], off = (me.x - his[0]) * px + (me.z - his[1]) * pz;
            double side = Math.abs(off) > 0.5 ? Math.signum(off) : (Derby.MID_X - me.x) * px + (Derby.GATE_Z - me.z) * pz >= 0 ? 1 : -1;
            tx = me.x + px * side * 10;
            tz = me.z + pz * side * 10;
            // At the fence: back to the middle, or along the fence if that is where his line is.
            if (!Derby.inArena(tx, tz)) {
                tx = Derby.MID_X;
                tz = Derby.GATE_Z;
            }
        }
        Vec3 to = FrontierWalk.world(tx, 0, tz);
        p.connection.send(new ClientboundPlayerLookAtPacket(EntityAnchorArgument.Anchor.EYES, to.x, p.getEyeY(), to.z));
        return thrown;
    }

    /** He is the way in: one right click and he says what is next, a second and the count runs. */
    static void host(Map<String, PlacedButton> buttons) {
        arrive(buttons, "ranch");
        then(60, p -> {
            check("nothing runs before he is asked", Derby.phase() == Derby.Phase.IDLE, Derby.phase().toString());
            Derby.talkForTest(p);
        });
        then(50, p -> {
            check("the first click only has him talk", Derby.phase() == Derby.Phase.IDLE, Derby.phase().toString());
            Derby.talkForTest(p);
        });
        then(20, p -> check("the second click starts the heat", Derby.phase() == Derby.Phase.COUNT && p.getVehicle() instanceof FrontierHorse, Derby.phase() + ", riding " + p.getVehicle()));
        then(40, p -> {});
    }

    /** The Barker is Few-Shot's way in, in the same two clicks. */
    static void booth(Map<String, PlacedButton> buttons) {
        arrive(buttons, "gallery");
        then(60, p -> {
            look(p, 20.5, 66, 88.5, -90, 0);
            check("no round before he is asked", FewShot.phase() == FewShot.Phase.IDLE, FewShot.phase().toString());
        });
        then(30, p -> FewShot.talkForTest(p));
        then(50, p -> {
            check("the first click only has him talk", FewShot.phase() == FewShot.Phase.IDLE, FewShot.phase().toString());
            FewShot.talkForTest(p);
        });
        then(20, p -> check("the second click starts the round", FewShot.phase() == FewShot.Phase.COUNT && p.getMainHandItem().is(FrontierModule.PEA_SHOOTER.get()), FewShot.phase() + ", holding " + p.getMainHandItem()));
        then(40, p -> {});
    }

    /** The showdown by itself: straight to it, and ridden until he is beaten. */
    static void duel(Map<String, PlacedButton> buttons) {
        arrive(buttons, "ranch");
        then(40, p -> Derby.duelForTest(p.serverLevel(), FrontierWalk.walkers(p.server)));
        then(10, p -> check("the showdown begins", Derby.phase() == Derby.Phase.DUEL && p.getVehicle() instanceof FrontierHorse, Derby.phase() + ", riding " + p.getVehicle()));
        fight();
    }

    /** Rides the showdown until he is beaten, if there is one going. */
    private static void fight() {
        boolean[] over = new boolean[1];
        then(1, p -> over[0] = Derby.phase() != Derby.Phase.DUEL);
        int[] thrown = new int[1];
        for (int tick = 0; tick < 20 * 180; tick += 2) {
            int now = tick;
            then(2, p -> {
                if (over[0]) return;
                if (Derby.phase() != Derby.Phase.DUEL) {
                    over[0] = true;
                    PlaygroundSelfTest.walk = "";
                    check("Odds-On was beaten", Derby.champion(), "after " + now / 20.0 + " s, thrown " + thrown[0] + " times, phase " + Derby.phase());
                    return;
                }
                if (duelStep(p)) thrown[0]++;
                PlaygroundSelfTest.walk = "w";
                if (now % 40 == 0) KillClaude.LOGGER.info("[selftest] showdown: {} hits, he is {}, robot at {}, thrown {} steps", Derby.duelHits(), Derby.duel(), at(p), thrown[0]);
            });
        }
        then(5, p -> {
            PlaygroundSelfTest.walk = "";
            check("the showdown ended", over[0], Derby.phase() + " " + Derby.duel());
        });
        then(60, p -> {});
    }

    /** Pictures from eye height, then a ride up Main Street: a gallop, a carrot. */
    static void land(Map<String, PlacedButton> buttons) {
        arrive(buttons, "in");
        then(60, p -> {});
        double[][] views = {{0.5, 65, 172.5, 180, -8}, {0.5, 65, 172.5, 148, -12}, {0.5, 65, 120, 180, -5}, {0.5, 67, 34, 180, -14}, {20, 67, 6, 90, -10}, {-80, 65, -24, 110, -30},
                {-58, 65, 44, 100, -5}, {30, 67, -60, 170, -30}, {20, 67, -96, 180, -25}, {31, 67, -174, -140, -20}, {-152, 98, -20, -100, 8}, {76, 70, 62, -90, 5}, {138, 66, 100, 180, 0},
                {90, 65, 168, -90, -8}, {104, 65, 120, -40, -25}, {150, 65, -30, -45, -35}, {-40, 70, 16, 105, 0}, {9, 65, 88, -90, -5}};
        for (double[] v : views) then(50, p -> look(p, v[0], v[1], v[2], (float) v[3], (float) v[4]));
        double[] from = new double[1];
        then(60, p -> {
            look(p, 0.5, 65, 160.5, 180, 0);
            FrontierHorse horse = FrontierWalk.horse(p.serverLevel(), p);
            Vec3 to = FrontierWalk.world(0.5, 65, 160.5);
            horse.moveTo(to.x, to.y, to.z, 180, 0);
            p.startRiding(horse, true);
        });
        then(30, p -> {
            check("on the horse", p.getVehicle() instanceof FrontierHorse, "riding " + p.getVehicle());
            from[0] = at(p).z;
            PlaygroundSelfTest.walk = "w";
        });
        then(20, p -> from[0] = at(p).z);
        then(40, p -> {
            double gallop = (from[0] - at(p).z) / 2;
            check("riding forward is a gallop", gallop > 10.5 && gallop < 13.5, gallop + " blocks a second");
            from[0] = at(p).z;
            check("the sprint key's carrot is eaten", com.killclaude.rooms.content.frontier.RanchCarrotItem.spur(p), "carrots " + com.killclaude.rooms.content.frontier.RanchCarrotItem.count(p));
        });
        then(40, p -> {
            double burst = (from[0] - at(p).z) / 2;
            check("a carrot is a burst", burst > 13.5 && p.getVehicle() instanceof FrontierHorse, burst + " blocks a second");
            PlaygroundSelfTest.walk = "";
        });
        then(20, p -> {});
    }

    /** Few-Shot: each round shot by aiming at whatever is worth most, with the real gun in a real hand. */
    static void gallery(Map<String, PlacedButton> buttons) {
        arrive(buttons, "gallery");
        for (int round = 1; round <= 3; round++) {
            int which = round;
            then(30, p -> FewShot.start(p.serverLevel(), which, FrontierWalk.walkers(p.server)));
            then(10, p -> check("round " + which + " counts down, gun in hand", FewShot.phase() == FewShot.Phase.COUNT && p.getMainHandItem().is(FrontierModule.PEA_SHOOTER.get()), FewShot.phase() + ", holding " + p.getMainHandItem()));
            boolean[] over = new boolean[1];
            for (int tick = 0; tick < 20 * 112; tick += 4) {
                int now = tick;
                then(4, p -> {
                    if (over[0]) return;
                    if (FewShot.phase() == FewShot.Phase.OVER || FewShot.phase() == FewShot.Phase.IDLE) {
                        over[0] = true;
                        PlaygroundSelfTest.walk = "";
                        check("round " + which + " was shot and passed", FewShot.lastPassed(), FewShot.score(p) + " points, mark " + FewShot.mark());
                        KillClaude.LOGGER.info("[selftest] round {}: {} points against {}, {}", which, FewShot.score(p), FewShot.mark(), FewShot.lastPassed() ? "passed" : "missed");
                        return;
                    }
                    Vec3 to = FewShot.best(p.getEyePosition());
                    if (to != null) p.connection.send(new ClientboundPlayerLookAtPacket(EntityAnchorArgument.Anchor.EYES, to.x, to.y, to.z));
                    // Look for two beats, shoot on the third.
                    if (to != null && now % 12 == 8) {
                        com.killclaude.combat.gun.ArtificeBridge.readyForTest(p);
                        FewShot.aimOnce = to.subtract(p.getEyePosition()).normalize();
                        if (!com.killclaude.combat.gun.ArtificeBridge.fireForTest(p, FewShot.aimOnce)) FewShot.aimOnce = null;
                    }
                });
            }
            then(100, p -> PlaygroundSelfTest.walk = "");
        }
    }

    /** Minecraft's own horses in a row beside ours, to see what a resource pack makes of each. Only pictures. */
    static void breeds(Map<String, PlacedButton> buttons) {
        arrive(buttons, "ranch");
        then(40, p -> {
            for (int i = 0; i < 5; i++) {
                net.minecraft.world.entity.animal.horse.Horse horse = net.minecraft.world.entity.EntityType.HORSE.create(p.serverLevel());
                if (horse == null) continue;
                Vec3 at = FrontierWalk.world(86.5, 65, 54.5 + i * 3.5);
                horse.moveTo(at.x, at.y, at.z, 90, 0);
                horse.setNoAi(true);
                horse.setTamed(true);
                if (i % 2 == 0) horse.equipSaddle(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SADDLE), null);
                p.serverLevel().addFreshEntity(horse);
            }
            FrontierHorse ours = FrontierWalk.horse(p.serverLevel(), p);
            Vec3 at = FrontierWalk.world(86.5, 65, 72);
            ours.moveTo(at.x, at.y, at.z, 90, 0);
        });
        double[][] views = {{79, 66, 63, -90, 5}, {81, 66, 57, -75, 5}, {81, 66, 68, -105, 5}, {82, 66, 72, -90, 5}};
        for (double[] v : views) then(70, p -> look(p, v[0], v[1], v[2], (float) v[3], (float) v[4]));
        then(40, p -> {});
    }

    /** Few-Shot's tin from close by, which no shooter sees: each round for a few seconds, from past the counter. Only pictures. */
    static void tin(Map<String, PlacedButton> buttons) {
        arrive(buttons, "gallery");
        double[][] stands = {{29, 67, 88.5, -90, -6}, {29, 67, 88.5, -90, -6}, {29, 67, 88.5, -90, -8}};
        int[] waits = {320, 420, 420};
        for (int round = 1; round <= 3; round++) {
            int which = round;
            then(70, p -> FewShot.start(p.serverLevel(), which, FrontierWalk.walkers(p.server)));
            double[] v = stands[round - 1];
            then(0, p -> look(p, v[0], v[1], v[2], (float) v[3], (float) v[4]));
            for (int tick = 0; tick < waits[round - 1]; tick += 2) then(2, p -> FewShot.markForTest(p.serverLevel()));
        }
    }

    /** Few-Shot's three sets from a shooter's place, each while its round runs, and the curtain between them. Only pictures. */
    static void sets(Map<String, PlacedButton> buttons) {
        arrive(buttons, "gallery");
        for (int round = 1; round <= 3; round++) {
            int which = round;
            then(40, p -> FewShot.start(p.serverLevel(), which, FrontierWalk.walkers(p.server)));
            then(0, p -> look(p, 21.5, 65, 88.5, -90, -8));
            for (int tick = 0; tick < 20 * 16; tick += 20) then(20, p -> {});
        }
    }

    /** All three heats, one after the other, without the pictures of the land. */
    static void heats(Map<String, PlacedButton> buttons) {
        arrive(buttons, "ranch");
        for (int heat = 1; heat <= 3; heat++) race(heat);
    }

    /** Whether the robot of heat 3 finds the gate shut and goes over the hay cart. */
    private static boolean shut;

    /** The last heat with the gate shut once the robot is out on the land: the robot has to come home over the hay cart. */
    static void gate(Map<String, PlacedButton> buttons) {
        arrive(buttons, "ranch");
        shut = true;
        race(3);
        then(1, p -> shut = false);
    }

    static void heat(Map<String, PlacedButton> buttons, int heat) {
        arrive(buttons, "ranch");
        race(heat);
    }

    /** One heat, ridden by looking nine blocks up the line and holding forward and sprint. A carrot whenever there is one. */
    private static void race(int heat) {
        then(40, p -> Derby.start(p.serverLevel(), heat, FrontierWalk.walkers(p.server)));
        then(10, p -> check("heat " + heat + " counts down", Derby.phase() == Derby.Phase.COUNT && p.getVehicle() instanceof FrontierHorse, Derby.phase() + ", riding " + p.getVehicle()));
        int most = 20 * 150;
        boolean[] over = new boolean[1];
        double[] was = {99};
        for (int tick = 0; tick < most; tick += 2) {
            int now = tick;
            then(2, p -> {
                if (over[0]) return;
                if (Derby.phase() != Derby.Phase.COUNT && Derby.phase() != Derby.Phase.RUN) {
                    over[0] = true;
                    PlaygroundSelfTest.walk = "";
                    check("heat " + heat + " was ridden to the end", Derby.home(p) >= 0 || Derby.phase() == Derby.Phase.IDLE, "home after " + Derby.home(p) / 20.0 + " s, Odds-On after " + Derby.rivalHome() / 20.0 + " s");
                    KillClaude.LOGGER.info("[selftest] heat {}: the robot {} Odds-On", heat, Derby.lastWon() ? "beat" : "lost to");
                    return;
                }
                Course course = Derby.course();
                double along = Derby.along(p);
                double[] ahead = course.at(along + 9);
                if (shut && heat == 3) {
                    // He goes out through the gate himself, so it is shut once the robot is well outside.
                    if (along > course.length() / 2) Derby.shutGateForTest(p.serverLevel());
                    // Coming back to the gate from outside: to the west of the cart first, since the fence bends, then straight east over it and the fence.
                    Vec3 me = FrontierWalk.local(p.position());
                    if (along > course.length() / 2 && me.x < Derby.GATE_X + 3 && Math.abs(me.z - Derby.GATE_Z) < 14) ahead = new double[] {Math.abs(me.z - Derby.CART_Z - 0.5) > 0.7 ? Derby.GATE_X - 7.5 : Derby.GATE_X + 8, Derby.CART_Z + 0.5};
                }
                Vec3 to = FrontierWalk.world(ahead[0], 0, ahead[1]);
                p.connection.send(new ClientboundPlayerLookAtPacket(EntityAnchorArgument.Anchor.EYES, to.x, p.getEyeY(), to.z));
                // A fence: hold the jump while it comes nearer, from ten blocks out, and let go at three and a half.
                // Stopped at one all the same: a jump from standing, held for half a second and let go.
                Vec3 here = FrontierWalk.local(p.position());
                double nearest = 99;
                for (int[] fence : heat == 2 ? Course.JUMPS : new int[0][]) {
                    double away = fence[2] == 1 ? Math.abs(here.z - fence[1] - 0.5) : Math.abs(here.x - fence[0] - 0.5), beside = fence[2] == 1 ? Math.abs(here.x - fence[0]) : Math.abs(here.z - fence[1]);
                    if (beside < 8) nearest = Math.min(nearest, away);
                }
                boolean jump = nearest < was[0] - 0.01 ? nearest >= 3.5 && nearest <= 10 : nearest < 3.5 && Math.abs(nearest - was[0]) < 0.02 && now % 20 < 12;
                was[0] = nearest;
                PlaygroundSelfTest.walk = Derby.phase() == Derby.Phase.RUN ? "w" + (jump ? "j" : "") : "";
                if (Derby.phase() == Derby.Phase.RUN && now % 60 == 0) com.killclaude.rooms.content.frontier.RanchCarrotItem.spur(p);
                if (now % 100 == 0) KillClaude.LOGGER.info("[selftest] heat {}: {} of {} blocks, Odds-On {}, at {}", heat, Math.round(along), Math.round(course.length()), Math.round(Derby.rivalAlong()), at(p));
            });
        }
        if (heat == 3) fight();
        then(5, p -> {
            PlaygroundSelfTest.walk = "";
            check("heat " + heat + " ended", over[0], Derby.phase().toString());
        });
        then(120, p -> {});
    }
}
