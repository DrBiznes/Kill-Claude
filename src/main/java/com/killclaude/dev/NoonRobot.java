package com.killclaude.dev;

import static com.killclaude.dev.HookRobot.free;
import static com.killclaude.dev.HookRobot.local;
import static com.killclaude.dev.HookRobot.teleport;
import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.quick;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.KcIds;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.BrainFreezeEntity;
import com.killclaude.enemy.boss.JackEntity;
import com.killclaude.items.tool.ToolServer;
import com.killclaude.physics.GrabController;
import com.killclaude.physics.PhysicsModule;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.content.sandbox.hidden.toy_chest.ToyChestStation;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sun.SunRoom;
import com.killclaude.run.RunManager;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Goes through High Noon and The Toy Chest with the real client (docs/layers/sandbox/NOON_AND_TOYS.md). It is told every answer, so it shows
 * that a room can be won, not that a person finds out how. Part of {@link RunSelfTest}.
 */
final class NoonRobot {
    private NoonRobot() {}

    static boolean knows(String id) {
        return List.of("high_noon", "toy_chest").contains(id);
    }

    static void branch(String id) {
        HookRobot.enter(id);
        if (id.equals("high_noon")) noon();
        else toys();
        HookRobot.leave(id);
    }

    private static LiveSite site() {
        return HookRobot.site;
    }

    private static boolean open(String door) {
        return on(() -> free(site().site.doors.get(door).cells().get(0)));
    }

    private static void opens(String door) {
        until("the door " + door, 80, () -> free(site().site.doors.get(door).cells().get(0)));
        log("  {} is open", door);
    }

    private static void look(Vec3 at) {
        PlaygroundSelfTest.aimAt = () -> site().site.world(at);
    }

    private static void fight(String id) {
        RunSelfTest.fights(HookRobot.run, site(), f -> f.id().equals(id));
    }

    /** What this many ticks here cost, from full health. */
    private static double hurt(int ticks) {
        act(() -> me().setHealth(me().getMaxHealth()));
        RunSelfTest.immortal = false;
        waitTicks(ticks);
        double lost = on(() -> me().getMaxHealth() - me().getHealth());
        RunSelfTest.immortal = true;
        return lost;
    }

    private static LivingEntity enemy() {
        until("an enemy", 300, () -> RunSelfTest.enemies(site().level).stream().anyMatch(e -> e.tickCount > 45));
        return (LivingEntity) on(() -> RunSelfTest.enemies(site().level).stream().filter(e -> e.tickCount > 45).findFirst().orElseThrow());
    }

    // ---- Their bosses ---------------------------------------------------------------------------

    /** Straight at the last room's boss, in the way it wants to be beaten. */
    static void boss(String id) {
        HookRobot.start(id);
        boolean noon = id.equals("high_noon");
        Vec3 middle = noon ? new Vec3(0.5, 1, 222.5) : new Vec3(0.5, 10, 256.5);
        teleport(middle.add(0, 0, -11));
        java.util.function.Supplier<BossEntity> find = () -> RunSelfTest.enemies(site().level).stream().filter(e -> e instanceof BossEntity).map(e -> (BossEntity) e).findFirst().orElse(null);
        until("the boss", 300, () -> find.get() != null);
        BossEntity boss = on(find);
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
        waitTicks(50);
        shot("1_enters");
        if (!noon) act(NoonRobot::holdTool);
        int began = RunSelfTest.ticks, round = 0, attacks = 0;
        EnemyState last = EnemyState.IDLE;
        java.util.Set<String> shots = new java.util.HashSet<>();
        while (!on(boss::isFreed)) {
            if (RunSelfTest.ticks - began > 7000) throw new RunSelfTest.Failed("stuck in round " + on(() -> boss.round() + " " + boss.getEnemyState() + " at " + local(boss.position()) + ", me at " + local(me().position())));
            if (on(boss::round) != round) {
                if (round > 0) log("  round {} won after {} attacks, at {} s", round, attacks, (RunSelfTest.ticks - began) / 20);
                round = on(boss::round);
                attacks = 0;
            }
            EnemyState state = on(boss::getEnemyState);
            if (state != last && state == EnemyState.TELEGRAPH) attacks++;
            last = state;
            String shot = "r" + round + "_" + state.name().toLowerCase(java.util.Locale.ROOT) + "_" + on(noon ? ((BrainFreezeEntity) boss)::attackShown : ((JackEntity) boss)::attackShown);
            if (state == EnemyState.STUNNED) {
                PlaygroundSelfTest.holdUse = false;
                act(() -> me().getInventory().selected = noon ? 0 : 4);
                act(() -> me().connection.send(new ClientboundSetCarriedItemPacket(noon ? 0 : 4)));
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                PlaygroundSelfTest.holdForward = on(() -> me().position().subtract(boss.position()).horizontalDistance() > 3.4);
                if (!PlaygroundSelfTest.holdForward) {
                    if (shots.add(shot)) shot(shot);
                    RunSelfTest.attack();
                }
                waitTicks(1);
                continue;
            }
            RunSelfTest.holdAttack = false;
            if (state == EnemyState.TELEGRAPH && shots.add(shot)) {
                PlaygroundSelfTest.holdForward = false;
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter();
                waitTicks(12);
                shot(shot);
            }
            // It gets to show what it can do first.
            if (noon) shine((BrainFreezeEntity) boss, middle, attacks >= 4, shots);
            else throwBack((JackEntity) boss, attacks >= 4, shots);
            waitTicks(1);
        }
        RunSelfTest.holdAttack = false;
        PlaygroundSelfTest.holdUse = PlaygroundSelfTest.holdForward = false;
        log("  fought in {} s", (RunSelfTest.ticks - began) / 20);
        until("the room to be cleared", 600, () -> site().isCleared(noon ? "yard" : "chest"));
        waitTicks(60);
        shot("4_freed");
        HookRobot.end();
    }

    private static void shot(String name) {
        quick(HookRobot.site.site.id + "_boss_" + name);
    }

    /** Both beams on the line from one corner to the other, and me across that line from it. */
    private static void shine(BrainFreezeEntity boss, Vec3 middle, boolean win, java.util.Set<String> shots) {
        SunRoom sun = sun("yard");
        String round = "r" + on(boss::round);
        if (on(boss::melted) > 0.5 && shots.add(round + "_melting")) shot(round + "_melting");
        for (int i = 0; win && i < 4; i += 2) {
            int mirror = i;
            BlockPos at = i == 0 ? new BlockPos(-9, 2, 213) : new BlockPos(9, 2, 231);
            if (on(() -> sun.isFrozen(mirror))) {
                if (shots.add(round + "_iced")) {
                    Vec3 near = middle.lerp(Vec3.atCenterOf(at), 0.6);
                    teleport(new Vec3(near.x, 1, near.z));
                    PlaygroundSelfTest.aimAt = () -> sun.mirrorAt(mirror);
                    waitTicks(4);
                    shot(round + "_iced");
                }
                act(() -> RunSelfTest.click(site(), at));
                waitTicks(9);
            } else if (on(() -> sun.way(mirror)) != (i == 0 ? 3 : 7)) {
                act(() -> RunSelfTest.click(site(), at));
                waitTicks(8);
            }
        }
        Vec3 goal = on(() -> {
            Vec3 its = local(boss.position()).subtract(middle);
            // The line is x = z.
            double along = Math.clamp((its.x + its.z) / 2, -5, 5), side = its.x - its.z > 0 ? -1 : 1;
            return middle.add(along + side * (win ? 2 : 6), 0, along - side * (win ? 2 : 6));
        });
        walk(goal, boss);
    }

    private static void walk(Vec3 goal, BossEntity boss) {
        Vec3 world = site().site.world(goal);
        PlaygroundSelfTest.holdForward = on(() -> me().position().subtract(world).horizontalDistance() > 0.8);
        PlaygroundSelfTest.aimAt = PlaygroundSelfTest.holdForward ? () -> world.with(net.minecraft.core.Direction.Axis.Y, me().getEyeY()) : () -> boss.getBoundingBox().getCenter();
    }

    private static void throwBack(JackEntity boss, boolean win, java.util.Set<String> shots) {
        String round = "r" + on(boss::round);
        if (!on(boss::isOut) && shots.add(round + "_lid")) shot(round + "_lid");
        if (on(() -> boss.rally().on())) {
            exchange(boss, round, shots);
            return;
        }
        if (on(() -> boss.rally() == JackEntity.Rally.LOST) && shots.add(round + "_lost")) shot(round + "_lost");
        if (!win || !on(boss::isOut) || on(() -> boss.getEnemyState() != EnemyState.MOVE && boss.getEnemyState() != EnemyState.RECOVER)) return;
        PlaygroundSelfTest.holdForward = false;
        act(() -> me().getInventory().selected = 0);
        act(() -> me().connection.send(new ClientboundSetCarriedItemPacket(0)));
        if (shots.add(round + "_crate")) shot(round + "_crate");
        String crate = on(() -> java.util.stream.IntStream.range(0, 6).mapToObj(i -> "chest_" + i).filter(c -> site().bodyId(c) != null)
                .min(java.util.Comparator.comparingDouble(c -> SableBridge.position(site().level, site().bodyId(c)).distanceTo(me().position()))).orElse(null));
        if (crate == null) return;
        Vec3 lies = on(() -> local(SableBridge.position(site().level, site().bodyId(crate))));
        // Between it and him: behind it there may be a wall.
        Vec3 away = on(() -> local(boss.position())).subtract(lies).multiply(1, 0, 1).normalize();
        double off = on(() -> local(boss.position())).subtract(lies).horizontalDistance();
        teleport(new Vec3(lies.x, 10, lies.z).add(away.scale(-2.5)));
        PlaygroundSelfTest.aimAt = () -> {
            UUID id = site().bodyId(crate);
            Vec3 at = id == null ? null : SableBridge.position(site().level, id);
            return at == null ? me().getEyePosition().add(0, 0, 1) : at;
        };
        waitTicks(5);
        PlaygroundSelfTest.holdUse = true;
        for (int i = 0; i < 20 && !on(() -> site().bodyId(crate) != null && GrabController.isHeld(site().bodyId(crate))); i++) waitTicks(1);
        waitTicks(6);
        // Room to catch what comes back.
        if (off < 9) carry(on(() -> local(boss.position())).subtract(away.scale(8)).with(net.minecraft.core.Direction.Axis.Y, 10));
        PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter().add(0, 1.2, 0);
        waitTicks(8);
        act(() -> PhysicsModule.TOOL_USE.get().press(me(), me().getMainHandItem(), false));
        PlaygroundSelfTest.holdUse = false;
        waitTicks(4);
        if (shots.add(round + "_thrown")) shot(round + "_thrown");
        waitTicks(12);
        log("    threw {} from {} at {}: {}", crate, lies, on(() -> local(boss.position())), on(boss::getEnemyState));
    }

    /** One step of a rally: ready while he has it, the button when it is near, a look at him, and away with it. The very first one is missed. */
    private static void exchange(JackEntity boss, String round, java.util.Set<String> shots) {
        JackEntity.Rally now = on(boss::rally);
        int hits = on(boss::hits);
        switch (now) {
            case CAUGHT -> {
                PlaygroundSelfTest.holdUse = false;
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter().add(0, 1.2, 0);
                if (shots.add(round + "_caught_" + hits)) {
                    waitTicks(10);
                    shot(round + "_caught_" + hits);
                }
            }
            case FLIES -> {
                if (shots.contains("missed") || !round.equals("r1")) {
                    if (shots.add(round + "_flies_" + hits)) shot(round + "_flies_" + hits);
                    PlaygroundSelfTest.holdUse = on(() -> {
                        Vec3 at = boss.rallyCrate(1);
                        return at != null && at.distanceTo(me().getEyePosition()) < 6;
                    });
                } else {
                    waitTicks(8);
                    shot(round + "_missing");
                    until("the end of a rally nobody caught", 80, () -> boss.rally() == JackEntity.Rally.LOST);
                    check(on(boss::hits) == 0, "the count goes on after a miss");
                    shots.add("missed");
                    log("    missed one on purpose");
                }
            }
            case HELD -> {
                PlaygroundSelfTest.aimAt = () -> boss.getBoundingBox().getCenter().add(0, 1.2, 0);
                waitTicks(9);
                if (shots.add(round + "_held_" + hits)) shot(round + "_held_" + hits);
                log("    caught it, {} ticks left on the clock", on(boss::clock));
                act(() -> PhysicsModule.TOOL_USE.get().press(me(), me().getMainHandItem(), false));
                PlaygroundSelfTest.holdUse = false;
                waitTicks(14);
                log("    threw it again: {} of {}, {}", on(boss::hits), on(boss::hitsNeeded), on(boss::getEnemyState));
            }
            default -> {}
        }
    }

    // ---- High Noon ------------------------------------------------------------------------------

    private static SunRoom sun(String id) {
        return on(() -> SunRoom.of(site(), id));
    }

    private static void noon() {
        teleport(new Vec3(-5.5, 1, 27.5));
        look(new Vec3(5, 2, 40));
        waitTicks(60);
        quick("high_noon_1_shade");
        double shade = hurt(50);
        teleport(new Vec3(0.5, 1, 24.5));
        double light = hurt(60);
        quick("high_noon_1_sun");
        check(shade == 0 && light > 2 && light < 10, "50 ticks of shade cost " + shade + " and 60 of sun " + light);
        log("  50 ticks of shade cost {}, 60 ticks of sun cost {}", shade, light);
        teleport(new Vec3(-3.5, 1, 42.5));
        look(new Vec3(6, 2, 44));
        waitTicks(70);
        check(!open("lesson_out"), "the way on is open before anything was cooked");
        quick("high_noon_2_pen");
        act(() -> RunSelfTest.click(site(), new BlockPos(-5, 2, 44)));
        waitTicks(45);
        quick("high_noon_2_pen_lit");
        until("the sun to deal with the pen", 400, () -> site().isCleared("pen"));
        opens("lesson_out");

        teleport(new Vec3(-4.5, 1, 62.5));
        look(new Vec3(3, 2, 78));
        until("the shutters fight", 300, () -> site().fighting("shutters"));
        cook("shutters", new Vec3(0.5, 1, 74.5));
        quick("high_noon_3_shutters");
        act(() -> RunSelfTest.click(site(), new BlockPos(-5, 2, 73)));
        waitTicks(12);
        quick("high_noon_3_shutters_warning");
        until("the light to be in the east", 60, () -> sunOpen("shutters", 2));
        cook("shutters", new Vec3(10.5, 1, 74.5));
        fight("shutters");
        opens("shutters_out");

        parasol();

        teleport(new Vec3(0.5, 1, 141.5));
        look(new Vec3(0, 2, 157));
        until("the mirrors fight", 300, () -> site().fighting("mirrors"));
        quick("high_noon_5_mirrors");
        point("mirrors", 0, new BlockPos(-9, 2, 148), 4);
        cook("mirrors", new Vec3(-8.5, 1, 156.5));
        quick("high_noon_5_beam");
        until("the first ice to melt", 200, () -> site().facts().has("melted", "west"));
        point("mirrors", 1, new BlockPos(9, 2, 148), 5);
        point("mirrors", 2, new BlockPos(0, 2, 157), 3);
        waitTicks(8);
        quick("high_noon_5_round_the_corner");
        until("the second ice to melt", 200, () -> site().facts().has("melted", "east"));
        check(!open("mirrors_out"), "the ice alone opened the door");
        fight("mirrors");
        opens("mirrors_out");

        teleport(new Vec3(0.5, 1, 190.5));
        look(new Vec3(0, 3, 205));
        waitTicks(20);
        quick("high_noon_6_porch");
        teleport(new Vec3(0.5, 1, 208.5));
        look(new Vec3(0, 2, 222));
        until("the last fight", 300, () -> site().fighting("yard"));
        waitTicks(30);
        quick("high_noon_7_yard");
        fight("yard");
        opens("yard_out");
    }

    private static boolean sunOpen(String room, int hole) {
        return SunRoom.of(site(), room).isOpen(hole);
    }

    /** Holds an enemy in the light for a second and a half. */
    private static void cook(String room, Vec3 at) {
        LivingEntity enemy = enemy();
        Vec3 world = site().site.world(at);
        check(on(() -> SunRoom.of(site(), room).lit(world)), "no light at " + at);
        double had = on(enemy::getHealth);
        for (int i = 0; i < 30 && on(enemy::isAlive); i++) {
            act(() -> enemy.teleportTo(world.x, world.y, world.z));
            waitTicks(1);
        }
        double has = on(() -> enemy.isAlive() ? enemy.getHealth() : 0f);
        check(has < had, "the light did nothing to " + enemy.getType() + ", " + had + " health");
        log("  a second and a half of light took {} from {} to {}", enemy.getType().toShortString(), had, has);
    }

    /** Hits a mirror until it points there. */
    private static void point(String room, int mirror, BlockPos at, int way) {
        for (int i = 0; i < 9 && on(() -> SunRoom.of(site(), room).way(mirror)) != way; i++) {
            act(() -> RunSelfTest.click(site(), at));
            waitTicks(9);
        }
        check(on(() -> SunRoom.of(site(), room).way(mirror)) == way, "mirror " + mirror + " never points to " + way);
    }

    /** Half a turn in the shade of one leaf. */
    private static void parasol() {
        teleport(new Vec3(0.5, 1, 102.5));
        look(new Vec3(-6, 4, 112));
        until("the parasol", 200, () -> site().bodyId("parasol") != null);
        waitTicks(20);
        quick("high_noon_4_parasol_door");
        UUID id = on(() -> site().bodyId("parasol"));
        // A leaf that has just come to the door: its middle points north.
        until("a leaf over the door", 600, () -> Math.abs(Math.sin(SableBridge.yaw(site().level, id))) < 0.05);
        double start = on(() -> SableBridge.yaw(site().level, id));
        double side = Math.cos(start) > 0 ? 1 : -1;
        double turned = 0, last = start;
        int burnt = 0, steps = 0, from = RunSelfTest.ticks;
        while (turned < Math.PI - 0.1) {
            if (RunSelfTest.ticks - from > 600) throw new RunSelfTest.Failed("the parasol turned only " + turned);
            double a = on(() -> SableBridge.yaw(site().level, id));
            turned += Math.abs(Math.atan2(Math.sin(a - last), Math.cos(a - last)));
            last = a;
            Vec3 at = new Vec3(0.5 - side * Math.sin(a) * 9.5, 1, 114.5 - side * Math.cos(a) * 9.5);
            if (on(() -> SunRoom.of(site(), "parasol").lit(site().site.world(at)))) burnt++;
            steps++;
            if (steps == 25) {
                teleport(at);
                look(new Vec3(0, 6, 114));
                waitTicks(2);
                quick("high_noon_4_parasol");
            }
            waitTicks(2);
        }
        check(burnt == 0, "the middle of the shade burns, " + burnt + " of " + steps + " times");
        double seconds = (RunSelfTest.ticks - from) / 20.0;
        check(seconds > 8 && seconds < 20, "half a turn took " + seconds + " s");
        log("  the shade went from door to door in {} s", String.format("%.1f", seconds));
    }

    /** The four buttons of the TOY CHEST page start where they say: gradlew runRunSelfTest -Pboss=buttons/toy_chest. */
    static void buttons() {
        act(() -> RunSelfTest.server.tickRateManager().setTickRate(20));
        for (int button = 0; button <= 3; button++) {
            int asked = button;
            act(() -> ToyChestStation.start(me(), asked));
            until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
            HookRobot.run = RunManager.current();
            HookRobot.site = on(() -> HookRobot.run.sites().stream().filter(s -> s.site.id.equals("toy_chest")).findFirst().orElseThrow());
            waitTicks(60);
            check(on(() -> ToolServer.has(me())), "button " + button + " starts without Tool Use");
            if (button == 0) {
                Vec3 at = on(() -> local(me().position()));
                check(at.z > 120 && at.z < 130 && at.y > 9.9, "the marble room's button leads to " + at);
            } else {
                teleport(new Vec3(0.5, 10, 244.5));
                until("Jack", 800, () -> jack() != null && !jack().entering());
                check(on(() -> jack().round()) == asked, "button " + button + " starts round " + on(() -> jack().round()));
            }
            quick("toy_chest_button_" + button);
            log("  toy chest: button {} starts where it says", button);
            act(RunManager::quit);
            until("the way back", 800, () -> RunManager.current() == null && me().level().dimension() != KcIds.RUN);
            waitTicks(40);
        }
    }

    private static JackEntity jack() {
        return RunSelfTest.enemies(site().level).stream().filter(JackEntity.class::isInstance).map(JackEntity.class::cast).findFirst().orElse(null);
    }

    // ---- The Toy Chest --------------------------------------------------------------------------

    private static void toys() {
        check(!open("tool_out"), "the door is open before anyone took the tool");
        act(() -> {
            RunSelfTest.stand(site(), new BlockPos(-4, 1, 4));
            RunSelfTest.click(site(), new BlockPos(-4, 2, 6));
        });
        waitTicks(5);
        opens("tool_out");
        act(NoonRobot::holdTool);

        teleport(new Vec3(1.5, 1, 31.5));
        waitTicks(40);
        quick("toy_chest_1_reach");
        grab("reach_0");
        quick("toy_chest_1_held");
        put(new Vec3(0.5, 1, 34.5), new Vec3(0.5, 0.5, 37.5));
        opens("reach_out");

        teleport(new Vec3(-3.5, 1, 56.5));
        look(new Vec3(12, 6, 70));
        waitTicks(60);
        quick("toy_chest_2_shelves");
        String[] cubbies = {"low", "middle", "high"};
        for (int i = 0; i < 3; i++) {
            int n = i;
            Vec3 hole = new Vec3(15, 3.8 + 4 * i, 58.5 + 8 * i);
            keepTrying("a crate in the hole " + cubbies[i], 1200, () -> site().facts().has("cubby", cubbies[n]), () -> lob("shelves_" + n, new Vec3(8.5 - 3 * n, 1, 58.5 + 8 * n), hole));
            log("  a crate is in the hole {}", cubbies[i]);
        }
        quick("toy_chest_2_tidy");
        opens("shelves_out");

        teleport(new Vec3(2.5, 1, 94.5));
        look(new Vec3(-3, 4, 108));
        waitTicks(60);
        quick("toy_chest_3_scales");
        for (String crate : new String[] {"scales_0", "scales_2", "scales_3"}) {
            keepTrying(crate + " in the bin", 1200, () -> inBin(crate), () -> drop(crate, new Vec3(-4, 1, 98.5), new Vec3(-8, 2.6, 98.5)));
            waitTicks(10);
            log("  {} is in the bin", crate);
        }
        teleport(new Vec3(0.5, height("scales") + 0.6, 106.5));
        look(new Vec3(0, 11, 118));
        until("the scales to be up", 300, () -> local(me().position()).y > 9.7);
        quick("toy_chest_3_up");
        opens("scales_out");
        PlaygroundSelfTest.holdForward = true;
        until("me on the ledge", 100, () -> local(me().position()).z > 111);
        PlaygroundSelfTest.holdForward = false;

        umbrella();

        teleport(new Vec3(0.5, 10, 183.5));
        look(new Vec3(0, 11, 200));
        until("the playroom fight", 300, () -> site().fighting("playroom"));
        quick("toy_chest_5_playroom");
        throwAt("playroom_8");
        fight("playroom");
        opens("playroom_out");
        teleport(new Vec3(0.5, 10, 242.5));
        look(new Vec3(0, 11, 256));
        until("the last fight", 300, () -> site().fighting("chest"));
        waitTicks(30);
        quick("toy_chest_6_chest");
        fight("chest");
        opens("chest_out");
    }

    private static void holdTool() {
        ItemStack tool = new ItemStack(PhysicsModule.TOOL_USE.get());
        int slot = me().getInventory().findSlotMatchingItem(tool);
        check(slot >= 0, "the stand gave no Tool Use");
        if (slot > 0) {
            me().getInventory().setItem(slot, me().getInventory().getItem(0));
            me().getInventory().setItem(0, tool);
        }
        me().getInventory().selected = 0;
        me().connection.send(new ClientboundSetCarriedItemPacket(0));
    }

    private static double height(String body) {
        return on(() -> local(SableBridge.position(site().level, site().bodyId(body))).y);
    }

    private static boolean inBin(String crate) {
        UUID id = site().bodyId(crate);
        Vec3 at = id == null ? null : SableBridge.position(site().level, id);
        return at != null && Site.box(-10, 1, 96, -6, 5, 100).contains(local(at)) && !GrabController.isHeld(id);
    }

    /** With the real button, looking at it. */
    private static void grab(String crate) {
        until(crate, 200, () -> site().bodyId(crate) != null);
        PlaygroundSelfTest.aimAt = () -> {
            UUID id = site().bodyId(crate);
            Vec3 at = id == null ? null : SableBridge.position(site().level, id);
            return at == null ? me().getEyePosition().add(0, 0, 1) : at;
        };
        waitTicks(8);
        PlaygroundSelfTest.holdUse = true;
        until("a grip on " + crate, 60, () -> GrabController.isHeld(site().bodyId(crate)));
        waitTicks(15);
    }

    /** Goes there with it, looks at a spot and lets go. */
    private static void put(Vec3 stand, Vec3 at) {
        look(at);
        carry(stand);
        waitTicks(20);
        PlaygroundSelfTest.holdUse = false;
        waitTicks(20);
    }

    /** Walks there as the crow flies, slowly enough that the grip holds. */
    private static void carry(Vec3 to) {
        Vec3 from = on(() -> local(me().position()));
        int steps = (int) Math.ceil(from.distanceTo(to) / 0.3);
        for (int i = 1; i <= steps; i++) {
            Vec3 at = site().site.world(from.lerp(to, i / (double) steps));
            act(() -> me().teleportTo(me().serverLevel(), at.x, at.y, at.z, me().getYRot(), me().getXRot()));
            waitTicks(1);
        }
    }

    /** Fetches a crate from wherever it is, and throws it from here at that. */
    private static void lob(String crate, Vec3 stand, Vec3 at) {
        UUID id = on(() -> site().bodyId(crate));
        if (id == null) {
            waitTicks(10);
            return;
        }
        fetch(crate, id);
        // It leaves at 22 blocks a second from in front of the eyes, and falls on the way.
        double time = at.distanceTo(stand.add(0, 1.6, 0)) / 22;
        look(at.add(0, -on(() -> SableBridge.gravity(site().level)).y * time * time / 2, 0));
        carry(stand);
        waitTicks(15);
        if (!on(() -> GrabController.isHeld(id))) log("    lost {} on the way", crate);
        act(() -> PhysicsModule.TOOL_USE.get().press(me(), me().getMainHandItem(), false));
        PlaygroundSelfTest.holdUse = false;
        waitTicks(30);
        log("    threw {}, it is at {}", crate, on(() -> site().bodyId(crate) == null ? null : local(SableBridge.position(site().level, site().bodyId(crate)))));
    }

    private static void fetch(String crate, UUID id) {
        Vec3 lies = on(() -> local(SableBridge.position(site().level, id)));
        // Beside it, on the side of the room's middle.
        teleport(new Vec3(lies.x + (lies.x > 0 ? -4.5 : 4.5), 1, lies.z));
        waitTicks(6);
        grab(crate);
    }

    /** Fetches a crate, holds it over that from here, and lets go. */
    private static void drop(String crate, Vec3 stand, Vec3 at) {
        UUID id = on(() -> site().bodyId(crate));
        if (id == null) {
            waitTicks(10);
            return;
        }
        fetch(crate, id);
        put(stand, at);
        log("    let go of {}, it is at {}", crate, on(() -> site().bodyId(crate) == null ? null : local(SableBridge.position(site().level, site().bodyId(crate)))));
    }

    private static void keepTrying(String what, int limit, java.util.function.BooleanSupplier done, Runnable each) {
        int from = RunSelfTest.ticks;
        while (!on(done::getAsBoolean)) {
            if (RunSelfTest.ticks - from > limit) throw new RunSelfTest.Failed("waited " + limit + " ticks for " + what);
            each.run();
        }
    }

    private static void umbrella() {
        teleport(new Vec3(0.5, 10, 131.2));
        look(new Vec3(0, 10, 138));
        waitTicks(30);
        quick("toy_chest_4_holes");
        teleport(new Vec3(0.5, 10, 149.0));
        look(new Vec3(0, 12, 165));
        waitTicks(30);
        quick("toy_chest_4_rain");
        double bare = hurt(40);
        check(bare > 4, "40 ticks of marbles cost only " + bare);
        fallIn();
        teleport(new Vec3(0.5, 10, 127.5));
        waitTicks(20);
        grab("umbrella_2");
        overhead(new Vec3(0.5, 10, 140));
        waitTicks(20);
        act(() -> me().setHealth(me().getMaxHealth()));
        RunSelfTest.immortal = false;
        PlaygroundSelfTest.holdForward = true;
        // Round every hole, always looking up.
        double[][] way = {{-1, 131}, {-1, 136.4}, {2, 138}, {2.5, 143}, {2.5, 149}, {-1, 149.2}, {-1, 153}, {2.5, 156}, {2.5, 161}, {0.5, 163.6}};
        for (double[] to : way) {
            Vec3 there = new Vec3(to[0], 10, to[1]);
            walkUnder(there);
            if (to[1] == 136.4) quick("toy_chest_4_umbrella");
        }
        PlaygroundSelfTest.holdForward = false;
        double under = on(() -> me().getMaxHealth() - me().getHealth());
        RunSelfTest.immortal = true;
        log("  40 ticks of marbles cost {}, the whole way under a crate {}", bare, under);
        check(under < 3, "a crate overhead still cost " + under);
        look(new Vec3(0.5, 9.5, 167));
        waitTicks(25);
        PlaygroundSelfTest.holdUse = false;
        opens("umbrella_out");
    }

    /** How far beside the way it wants to go the robot looks, in radians. Straight up, the camera beside its shoulder and its own look differ a lot. */
    private static volatile double turn;

    /** Looks up, and a little ahead. */
    private static void overhead(Vec3 to) {
        Vec3 world = site().site.world(to);
        PlaygroundSelfTest.aimAt = () -> me().getEyePosition().add(world.subtract(me().position()).multiply(1, 0, 1).normalize().yRot((float) turn).scale(45)).add(0, 300, 0);
    }

    /** Walks there looking up. As a person does, it sees where it goes and turns until that is right. */
    private static void walkUnder(Vec3 to) {
        overhead(to);
        Vec3 was = on(() -> local(me().position()));
        int from = RunSelfTest.ticks;
        while (to.subtract(was).horizontalDistance() > 0.6) {
            if (RunSelfTest.ticks - from > 160 || was.y < 9.5) throw new RunSelfTest.Failed("on the way to " + to + " with a crate overhead I am at " + was);
            waitTicks(2);
            Vec3 now = on(() -> local(me().position())), went = now.subtract(was), way = to.subtract(was);
            if (went.horizontalDistance() > 0.1) {
                double off = Math.atan2(way.x, way.z) - Math.atan2(went.x, went.z);
                turn += 0.4 * Math.atan2(Math.sin(off), Math.cos(off));
            }
            was = now;
        }
    }

    /** With a crate in hand into the second stretch's first hole: both of us are back on the dry floor before it. */
    private static void fallIn() {
        teleport(new Vec3(0.5, 10, 127.5));
        waitTicks(20);
        grab("umbrella_3");
        overhead(new Vec3(0.5, 10, 180));
        waitTicks(15);
        carry(new Vec3(-1, 10, 131));
        carry(new Vec3(-1, 10, 136.6));
        carry(new Vec3(-1, 10, 147));
        until("me back from the hole", 100, () -> {
            Vec3 at = local(me().position());
            return at.y > 9.9 && Math.abs(at.z - 143.5) < 0.6;
        });
        PlaygroundSelfTest.holdUse = false;
        waitTicks(20);
        look(new Vec3(-2, 10, 146));
        waitTicks(4);
        quick("toy_chest_4_fell");
        Vec3 crate = on(() -> local(SableBridge.position(site().level, site().bodyId("umbrella_3"))));
        check(Math.abs(crate.z - 143.5) < 2 && crate.y > 10, "the crate did not come back with me, it is at " + crate);
        log("  fell down a hole: I am back at {}, the crate at {}", on(() -> local(me().position())), crate);
    }

    private static void throwAt(String crate) {
        LivingEntity enemy = enemy();
        teleport(new Vec3(0.5, 10, 185.5));
        waitTicks(4);
        grab(crate);
        Vec3 spot = site().site.world(new Vec3(0.5, 10, 194.5));
        double had = on(enemy::getHealth);
        PlaygroundSelfTest.aimAt = () -> enemy.getBoundingBox().getCenter();
        for (int i = 0; i < 12; i++) {
            act(() -> enemy.teleportTo(spot.x, spot.y, spot.z));
            waitTicks(1);
        }
        act(() -> PhysicsModule.TOOL_USE.get().press(me(), me().getMainHandItem(), false));
        PlaygroundSelfTest.holdUse = false;
        for (int i = 0; i < 12; i++) {
            act(() -> enemy.teleportTo(spot.x, spot.y, spot.z));
            waitTicks(1);
        }
        double has = on(() -> enemy.isAlive() ? enemy.getHealth() : 0f);
        check(has < had, "a thrown crate did nothing to " + enemy.getType());
        log("  a thrown crate took {} from {} to {}", enemy.getType().toShortString(), had, has);
        quick("toy_chest_5_thrown");
    }
}
