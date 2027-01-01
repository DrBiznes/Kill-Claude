package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.rooms.content.parked.ending.arm.ArmEntity;
import com.killclaude.rooms.content.parked.ending.boss.ActorEntity;
import com.killclaude.rooms.content.parked.ending.boss.LastFight;
import com.killclaude.rooms.content.parked.ending.boss.LastTown;
import com.killclaude.playground.BoardLayout.PlacedButton;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Plays the last fight with a real client: runs up the arm and the tower with the forward key, and hits whatever is open. It
 * doesn't dodge and is healed all the time, so it says nothing about how hard the fight is.
 */
final class LastFightRobot {
    /** Ten minutes, and nobody waits longer for one part. */
    private static final int LONGEST = 12000;
    private static final float BLOW = 18, QUICK = 90;

    private int ticks, blows, onArm = -1, climbed, hurt, together;
    private String part = "";
    private float health = 20, lost, blow = BLOW;

    private LastFightRobot() {}

    static void play(Map<String, PlacedButton> buttons, String from) {
        LastFightRobot robot = new LastFightRobot();
        // From the mech on it is about how it looks.
        if (from.equals("mecha")) robot.blow = QUICK;
        EndingScript.visit("last_fight");
        press(buttons, "last_fight/" + from, 5);
        then(200, p -> {});
        then(5, p -> check("in the ruined town", p.level().dimension() == KcIds.RUN && local(p).distanceTo(new Vec3(0.5, LastTown.FLOOR, 31.5)) < 6, "at " + local(p)));
        // Down the road into the yard, on foot.
        then(5, p -> EndingScript.look(p, LastTown.ORIGIN.getCenter().add(0, LastTown.FLOOR + 1, 0)));
        then(110, p -> PlaygroundSelfTest.walk = "w");
        then(5, p -> {
            PlaygroundSelfTest.walk = "";
            check("walked into the yard and it begins", LastFight.now() != null, "at " + local(p));
        });
        then(0, robot::tick);
        then(5, robot::drift);
    }

    private static Vec3 local(ServerPlayer player) {
        return player.position().subtract(Vec3.atLowerCornerOf(LastTown.ORIGIN));
    }

    private void again() {
        PlaygroundSelfTest.STEPS.addFirst(new PlaygroundSelfTest.Step(0, this::tick));
    }

    private void tick(ServerPlayer player) {
        LastFight fight = LastFight.now();
        PlaygroundSelfTest.walk = "";
        if (fight == null || this.ticks++ > LONGEST) {
            check("the whole fight", fight == null, "after " + this.ticks / 20 + " s, " + this.blows + " blows, hit " + this.hurt + " times for " + (int) this.lost);
            return;
        }
        String now = fight.describe();
        String step = now.replaceAll("\\d+(,|$|%).*", "");
        if (!step.equals(this.part) || this.ticks % 200 == 0) {
            // To see the prompt and his face from the front.
            if (!step.equals(this.part) && step.contains("EDIT")) {
                Vec3 front = Vec3.atLowerCornerOf(LastTown.ORIGIN).add(0.5, LastTown.FLOOR, 18);
                player.teleportTo(player.serverLevel(), front.x, front.y, front.z, Set.of(), 180, -20);
            }
            this.part = step;
            KillClaude.LOGGER.info("[selftest] {} s: {}, at {}", this.ticks / 20, now, local(player));
        }
        if (player.getHealth() < this.health) {
            this.hurt++;
            this.lost += this.health - player.getHealth();
            KillClaude.LOGGER.info("[selftest] hurt for {} in {}", this.health - player.getHealth(), step);
        }
        player.setHealth(player.getMaxHealth());
        this.health = player.getHealth();
        List<ActorEntity> open = player.serverLevel().getEntitiesOfClass(ActorEntity.class, new AABB(player.blockPosition()).inflate(80), ActorEntity::isOpen);
        ActorEntity target = open.stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        Vec3 up = fight.wayUp();
        if (up != null) {
            climb(player, up);
        } else if (target instanceof ArmEntity arm) {
            run(player, arm);
        } else if (target != null) {
            this.onArm = -1;
            EndingScript.look(player, target.position().add(0, target.getBbHeight() / 2, 0));
            if (now.contains("TOGETHER")) {
                // Long enough to see that he holds it, and that nothing ends without a player.
                if (this.together++ == 60) {
                    check("waits for a player's hit", LastFight.now() == fight, now);
                    target.hurt(player.damageSources().playerAttack(player), this.blow);
                }
            } else if (now.contains("part 4")) {
                if (this.ticks % 60 == 0) LastFight.heard(player, "hm, no");
                if (this.ticks % 100 == 0) player.server.execute(() -> LastFight.heard(player, "Yes!"));
            } else hit(player, target);
        } else {
            this.onArm = -1;
            ActorEntity near = player.serverLevel().getEntitiesOfClass(ActorEntity.class, new AABB(player.blockPosition()).inflate(80), a -> !(a instanceof ArmEntity)).stream().findFirst().orElse(null);
            // Between two things to do it steps from side to side and watches him.
            if (near != null && this.ticks % 5 == 0 && !(now.contains("EDIT") && near.model().equals("mecha_grok"))) EndingScript.look(player, near.position().add(0, Math.min(9, near.getBbHeight() / 2), 0));
            if (now.contains("part 1") || now.contains("part 2") && !now.contains("EDIT")) PlaygroundSelfTest.walk = this.ticks / 40 % 2 == 0 ? "a" : "d";
        }
        again();
    }

    private void hit(ServerPlayer player, ActorEntity target) {
        if (this.ticks % 10 != 0) return;
        target.hurt(player.damageSources().playerAttack(player), this.blow);
        this.blows++;
    }

    /** To the hand of the arm with one jump of the script, and then up it on foot. */
    private void run(ServerPlayer player, ArmEntity arm) {
        if (this.onArm < 0) {
            this.onArm = this.ticks;
            Vec3 foot = arm.ramp().foot().add(Vec3.directionFromRotation(0, arm.getYRot()).scale(1.5));
            player.teleportTo(player.serverLevel(), foot.x, foot.y, foot.z, Set.of(), arm.getYRot() + 180, 0);
            return;
        }
        double far = player.position().subtract(arm.position()).horizontalDistance();
        if (far > 3.6 && this.ticks - this.onArm > 6) PlaygroundSelfTest.walk = "wj";
        if (far > 5) return;
        if (this.climbed++ == 0) check("ran up the arm on foot", player.getY() > arm.getY() - 3, "at " + local(player));
        hit(player, arm);
    }

    private void climb(ServerPlayer player, Vec3 to) {
        Vec3 way = to.subtract(player.position());
        // Each look stops them for a moment.
        if (this.ticks % 4 == 0) EndingScript.look(player, to.add(0, 1.4, 0));
        if (way.horizontalDistance() > 0.4) PlaygroundSelfTest.walk = way.y > 1.2 ? "wj" : "w";
    }

    /** After the last hit: down it goes, slowly. */
    private void drift(ServerPlayer player) {
        PlaygroundSelfTest.walk = "";
        double[] top = {local(player).y};
        int[] at = {0, 0};
        Runnable[] next = new Runnable[1];
        next[0] = () -> PlaygroundSelfTest.STEPS.addFirst(new PlaygroundSelfTest.Step(0, p -> {
            at[0]++;
            boolean run = p.level().dimension() == KcIds.RUN;
            if (run) {
                // Each look stops a fall for a moment.
                if (at[0] % 60 == 1) EndingScript.look(p, LastTown.ORIGIN.getCenter().add(0, LastTown.FLOOR - 20, -20));
                if (at[1] == 0 && at[0] > 80 && p.onGround()) {
                    at[1] = at[0];
                    check("drifted down", at[0] > 200 && Math.abs(local(p).y - LastTown.FLOOR) < 1.5, "from " + top[0] + " to " + local(p) + " in " + at[0] / 20 + " s, health " + p.getHealth());
                    boolean grass = !p.serverLevel().getBlockState(LastTown.ORIGIN.offset(0, LastTown.FLOOR - 1, -14)).isAir()
                            && !p.serverLevel().getBlockState(LastTown.ORIGIN.offset(5, LastTown.FLOOR - 1, 5)).is(Blocks.WHITE_CONCRETE);
                    check("the yard is whole again", grass, "" + p.serverLevel().getBlockState(LastTown.ORIGIN.offset(5, LastTown.FLOOR - 1, 5)));
                }
            }
            if (run && at[0] < 1200) next[0].run();
            else {
                check("home after the win", !run, "in " + p.level().dimension().location() + " after " + at[0] / 20 + " s, gravity " + p.getGravity());
            }
        }));
        next[0].run();
    }
}
