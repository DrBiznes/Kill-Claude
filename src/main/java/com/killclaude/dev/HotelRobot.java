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
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.ConciergeEntity;
import com.killclaude.rooms.content.cold_storage.built.ice_hotel.ChandelierEntity;
import com.killclaude.rooms.content.cold_storage.built.ice_hotel.IceHotel;
import com.killclaude.rooms.level.LiveSite;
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
 * A robot checks out of The Ice Hotel: gradlew runRunSelfTest -Pboss=branch/ice_hotel. It takes the lift, brings every chandelier down with three
 * hits, walks into every hole, turns the ballroom's cranks by the shortest way, and lets The Concierge roll under a chandelier by itself in
 * every round. Whole runs do it too, without the pictures and up to the boss.
 */
final class HotelRobot {
    private HotelRobot() {}

    private static final int LOBBY = IceHotel.feet(1), SAUNA = IceHotel.CHUTE.getY(), BALLROOM = IceHotel.PLACES.getFirst().getY(), BREAKFAST = IceHotel.RAIL.getFirst().getY(), TOP = BREAKFAST + 10;

    static void branch(MinecraftServer server) {
        act(() -> server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(server, List.of(me()), "cold_storage", RunSelfTest.SEED, StartingSet.BLADE, "branch/ice_hotel"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        waitTicks(60);
        Run run = RunManager.current();
        LiveSite live = run.hub();
        puzzles(run, live, true);
        until("The Concierge", 300, () -> live.fighting("hotel_boss"));
        for (int round = 1; round <= 3; round++) round(live, round);
        until("the end of the fight", 400, () -> live.isCleared("hotel_boss"));
        waitTicks(60);
        put(live, new Vec3(-100.5, IceHotel.CAVE, -42));
        look(live, new Vec3(-100.5, IceHotel.CAVE + 2, -57), true, "9_wool");
        act(RunManager::quit);
        waitTicks(20);
        PlaygroundSelfTest.aimAt = null;
    }

    static void puzzles(Run run, LiveSite live, boolean pictures) {
        MinecraftServer server = live.level.getServer();
        float fast = on(() -> server.tickRateManager().tickrate());
        act(() -> server.tickRateManager().setTickRate(20));
        look(live, new Vec3(-95, LOBBY + 2, -38), pictures, "0_porch");
        put(live, new Vec3(-84.5, LOBBY, -23));
        walk(live, new Vec3(-90.5, LOBBY, -21.5), () -> high(live) > TOP - 1);
        put(live, new Vec3(-100.5, TOP, -28));
        look(live, new Vec3(-100.5, TOP + 2, -39), pictures, "1_corridor");
        fight(run, live, "hotel_corridor", new Vec3(-100.5, TOP, -36));
        put(live, new Vec3(-100.5, TOP, -34.5));
        // A chain or a blast from the end of the fight may have brought the other one down, and by now that opens the way as it should.
        waitTicks(50);
        if (on(() -> live.facts().has("ice_hotel", "floor_1"))) {
            log("  the ice hotel: the first hole was open right after the fight");
        } else {
            hit(live, "decoy");
            waitTicks(50);
            check(!on(() -> live.facts().has("ice_hotel", "floor_1")), "the chandelier over the carpet broke the floor");
            hit(live, "down");
        }
        look(live, new Vec3(-100.5, TOP + 1, -39), pictures, "1_falling");
        until("the first hole", 100, () -> live.facts().has("ice_hotel", "floor_1"));
        walk(live, new Vec3(-100.5, TOP, -38.5), () -> high(live) < TOP - 1);
        until("the breakfast room", 100, () -> me().onGround() && high(live) > BREAKFAST - 1);

        look(live, new Vec3(-101, BREAKFAST + 1, -30), pictures, "2_breakfast");
        fight(run, live, "hotel_breakfast", new Vec3(-100.5, BREAKFAST, -36));
        put(live, new Vec3(-103.5, BREAKFAST, -27));
        for (int i = 0; i < 2; i++) {
            act(() -> RunSelfTest.click(live, IceHotel.RAIL_CRANK));
            waitTicks(40);
        }
        check(on(() -> IceHotel.of(live).stop()) == 2, "two turns of the crank do not take the chandelier to the end of its rail");
        look(live, new Vec3(-107, BREAKFAST + 3, -30), pictures, "2_rail");
        hit(live, "rail");
        until("the second hole", 100, () -> live.facts().has("ice_hotel", "floor_2"));
        walk(live, Vec3.atBottomCenterOf(IceHotel.RAIL.get(2)), () -> high(live) < BREAKFAST - 1);
        until("the ballroom", 100, () -> me().onGround() && high(live) > BALLROOM - 1);

        look(live, new Vec3(-99, BALLROOM + 3, -39), pictures, "3_ballroom");
        fight(run, live, "hotel_ballroom", new Vec3(-104, BALLROOM, -33));
        put(live, new Vec3(-109, BALLROOM, -25));
        List<Integer> way = on(() -> IceHotel.of(live).rings.solution());
        for (int rail : way) {
            check(!on(() -> live.facts().has("ice_hotel", "floor_3")), "the ballroom's floor went before the last turn");
            act(() -> RunSelfTest.click(live, IceHotel.CRANKS[rail]));
            waitTicks(34);
        }
        look(live, new Vec3(-99, BALLROOM + 3, -37), pictures, "3_falling");
        until("the ballroom's floor", 100, () -> live.facts().has("ice_hotel", "floor_3"));
        waitTicks(80);
        BlockPos hole = IceHotel.PLACES.get(6);
        put(live, new Vec3(-104, BALLROOM, -29.5));
        look(live, Vec3.atCenterOf(hole), pictures, "3_holes");
        walk(live, Vec3.atBottomCenterOf(hole), () -> high(live) < BALLROOM - 1);
        until("the sauna", 100, () -> me().onGround() && high(live) > SAUNA - 1);
        put(live, new Vec3(-100.5, SAUNA, -33));
        look(live, new Vec3(-100.5, SAUNA + 1, -40), pictures, "4_sauna");
        act(() -> server.tickRateManager().setTickRate(fast));
        PlaygroundSelfTest.aimAt = null;
        log("  the ice hotel: down to the sauna, with {} turns in the ballroom", way.size());
        if (pictures) put(live, new Vec3(-100.5, SAUNA, -37.5));
    }

    /** Stands on the far side of a chandelier until The Concierge is under it, and hits the winch in time. */
    private static void round(LiveSite live, int round) {
        int feet = IceHotel.feet(round);
        until("round " + round, 400, () -> boss(live) != null && boss(live).round() == round && boss(live).getEnemyState() == EnemyState.MOVE && high(live) < feet + 4);
        waitTicks(40);
        look(live, new Vec3(-101, feet + 2, -38), true, "5_round" + round);
        String id = IceHotel.Rooms.last(round, 0);
        Vec3 under = new Vec3(-106.5, feet, -34.5);
        boolean[] seen = {false};
        int[] drops = {0};
        for (int tries = 0; tries < 400 && !on(() -> boss(live).isDown()); tries++) {
            act(() -> {
                me().setHealth(me().getMaxHealth());
                ConciergeEntity boss = boss(live);
                Vec3 at = boss.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
                // Behind the chandelier as seen from it.
                Vec3 out = under.subtract(at).multiply(1, 0, 1);
                Vec3 spot = under.add(out.lengthSqr() < 1 ? new Vec3(0, 0, 4) : out.normalize().scale(3.6));
                spot = new Vec3(Math.max(-112, spot.x), feet, Math.max(-46, Math.min(-22, spot.z)));
                if (boss.getEnemyState() == EnemyState.MOVE || boss.getEnemyState() == EnemyState.RECOVER && at.distanceTo(under) > 4) live.run.teleport(me(), live.site.world(spot), 90);
                ChandelierEntity lamp = IceHotel.of(live).lamp(id);
                boolean near = at.subtract(under).horizontalDistance() < 2.2;
                if (lamp != null && near && boss.getEnemyState() != EnemyState.ATTACK) {
                    seen[0] = true;
                    drops[0]++;
                    lamp.hurt(live.level.damageSources().playerAttack(me()), 1);
                }
            });
            waitTicks(5);
        }
        check(seen[0], "round " + round + ": The Concierge never came near the chandelier");
        check(on(() -> boss(live).isDown()), "round " + round + ": no chandelier hit The Concierge");
        look(live, new Vec3(-106, feet + 2, -34), true, "6_down" + round);
        log("  the concierge: round {} opened after {} hits", round, drops[0]);
        act(() -> {
            ConciergeEntity boss = boss(live);
            com.killclaude.combat.Combat.api().damage(com.killclaude.combat.DamageEvent.of(me(), boss, KcIds.id("selftest"), com.killclaude.combat.DamageEvent.Kind.MELEE, 5000).noCrit().hitStop(0));
        });
        waitTicks(20);
    }

    private static @Nullable ConciergeEntity boss(LiveSite live) {
        for (Entity e : live.level.getAllEntities()) if (e instanceof ConciergeEntity boss && boss.isAlive()) return boss;
        return null;
    }

    private static void fight(Run run, LiveSite live, String id, Vec3 at) {
        if (on(() -> live.isCleared(id))) return;
        if (!on(() -> live.fighting(id))) put(live, at);
        until(id, 200, () -> live.fighting(id));
        slay(id, run, live, () -> live.isCleared(id));
    }

    /** Three hits, as slow as somebody with a sword. */
    private static void hit(LiveSite live, String lamp) {
        until("the chandelier " + lamp, 400, () -> IceHotel.of(live).lamp(lamp) != null);
        for (int i = 0; i < 3; i++) {
            act(() -> {
                ChandelierEntity hung = IceHotel.of(live).lamp(lamp);
                if (hung != null) hung.hurt(live.level.damageSources().playerAttack(me()), 1);
            });
            waitTicks(6);
        }
    }

    private static double high(LiveSite live) {
        return me().getY() - live.site.origin.getY();
    }

    private static void walk(LiveSite live, Vec3 local, java.util.function.BooleanSupplier there) {
        Vec3 to = live.site.world(local);
        PlaygroundSelfTest.aimAt = () -> to.add(0, 1.6, 0);
        waitTicks(4);
        PlaygroundSelfTest.holdForward = true;
        try {
            until("a walk to " + local, 200, there);
        } finally {
            PlaygroundSelfTest.holdForward = false;
        }
    }

    private static void put(LiveSite live, Vec3 local) {
        act(() -> live.run.teleport(me(), live.site.world(local), 0));
        waitTicks(6);
    }

    private static void look(LiveSite live, Vec3 local, boolean pictures, String name) {
        PlaygroundSelfTest.aimAt = () -> live.site.world(local);
        if (!pictures) return;
        waitTicks(14);
        quick("hotel_" + name);
    }
}
