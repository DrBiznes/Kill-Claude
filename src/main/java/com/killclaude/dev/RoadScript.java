package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.ending.drive.GuardianRideEntity;
import com.killclaude.ending.road.LongWay;
import com.killclaude.ending.road.RoadStation;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.world.Playground;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The Long Way Home, one stretch after the other, by a real client with real keys, for {@link PlaygroundSelfTest}. KC_ROAD names one of them. */
final class RoadScript {
    private RoadScript() {}

    private static final String ONLY = System.getenv().getOrDefault("KC_ROAD", "");

    private static Vec3 at(ServerPlayer player) {
        return player.position().subtract(Vec3.atLowerCornerOf(LongWay.ORIGIN));
    }

    private static @Nullable LiveSite site(ServerPlayer player) {
        Run run = RunManager.current();
        return run == null ? null : run.siteOf(player);
    }

    private static void look(ServerPlayer player, double x, double y, double z, float yaw, float pitch) {
        Vec3 to = new Vec3(x, y, z).add(Vec3.atLowerCornerOf(LongWay.ORIGIN));
        player.teleportTo(player.serverLevel(), to.x, to.y, to.z, Set.of(), yaw, pitch);
    }

    private static void start(String name, @Nullable Vec3 from, Runnable script) {
        if (!ONLY.isEmpty() && !ONLY.equals(name)) return;
        then(20, p -> RoadStation.play(p, from));
        boolean[] in = new boolean[1];
        for (int i = 0; i < 60; i++) then(10, p -> {
            if (!in[0] && site(p) != null) in[0] = true;
        });
        then(5, p -> check(name + ": in the level", site(p) != null, "at " + at(p)));
        script.run();
        then(10, p -> {
            PlaygroundSelfTest.walk = "";
            if (RunManager.current() != null) RunManager.quit();
        });
        for (int i = 0; i < 12; i++) then(10, p -> {});
        then(5, p -> {
            int left = left(p);
            check(name + ": put back as it was", left == 0, left + " blocks differ, player in " + p.level().dimension().location() + (Playground.isPlayground(p.level()) ? "" : ", not the playground"));
        });
    }

    /** Blocks near the road that aren't what was built. */
    private static int left(ServerPlayer player) {
        var level = player.server.getLevel(com.killclaude.KcIds.RUN);
        var volume = com.killclaude.rooms.level.Levels.get(LongWay.ID).join();
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(new BlockPos(-20, 70, -860), new BlockPos(20, 130, 30))) {
            BlockPos world = p.offset(LongWay.ORIGIN);
            if (!level.hasChunkAt(world)) continue;
            BlockState is = level.getBlockState(world), was = volume.authored(p);
            if (is != was && n++ < 5) com.killclaude.KillClaude.LOGGER.info("[selftest] road: {} is {} and was {}", p.toShortString(), is, was);
        }
        return n;
    }

    static void road(Map<String, PlacedButton> buttons) {
        start("versions", null, RoadScript::versions);
        start("crash", RoadStation.CRASH, RoadScript::crash);
        start("boss", RoadStation.BOSS, RoadScript::boss);
        start("gate", RoadStation.GATE, RoadScript::gate);
        start("shore", RoadStation.SHORE, RoadScript::shore);
    }

    private static void versions() {
        then(40, p -> look(p, 0.5, 101, 10, 180, 5));
        // Each room for a while, from its first shared ground and from the side.
        for (double[] v : new double[][] {{0.5, 101, -2, 180, 10}, {9.5, 101, -3, 150, 10}, {0.5, 101, -52, 180, 10}, {-7.5, 101, -62.5, 200, 10}, {8.5, 101, -62.5, 160, 10}, {0.5, 101, -114, 180, 5}}) {
            then(20, p -> look(p, v[0], v[1], v[2], (float) v[3], (float) v[4]));
            for (int i = 0; i < 6; i++) then(20, p -> {});
        }
        // Into the fight.
        then(50, p -> PlaygroundSelfTest.walk = "w");
        then(0, p -> PlaygroundSelfTest.walk = "");
        for (int i = 0; i < 12; i++) then(20, p -> p.setHealth(p.getMaxHealth()));
        then(5, p -> check("versions: the fight is on", site(p) != null && (site(p).fighting() || site(p).isCleared("both_sides")), "at " + at(p)));
    }

    private static void crash() {
        double[] last = {0, 0};
        int[] falls = new int[1];
        for (int i = 0; i < 560; i++) then(2, p -> {
            double z = at(p).z;
            if (z < LongWay.DEAD_END_AT - 4) {
                PlaygroundSelfTest.walk = "";
                return;
            }
            Vec3 on = RoadStation.onward(z).add(Vec3.atLowerCornerOf(LongWay.ORIGIN));
            PlaygroundSelfTest.look(p, new Vec3(on.x, p.getEyeY() - 0.8, on.z));
            if (z > last[0] + 4) falls[0]++;
            last[1] = last[0] - z < 0.1 ? last[1] + 1 : 0;
            last[0] = z;
            PlaygroundSelfTest.walk = last[1] > 2 ? "wj" : "w";
            p.setHealth(p.getMaxHealth());
        });
        then(5, p -> check("crash: ran to the dead end", at(p).z < LongWay.DEAD_END_AT, "at " + at(p) + ", put back " + falls[0] + " times"));
        then(60, p -> {});
    }

    private static void drive(int steps, double until) {
        int[] n = new int[1];
        for (int i = 0; i < steps; i++) then(4, p -> {
            if (at(p).z < until || at(p).z < LongWay.GATE_AT - 6) {
                PlaygroundSelfTest.walk = "";
                return;
            }
            // Always on, with a charge now and then, punches in between, and a hop where the street stops.
            int k = n[0]++ % 16;
            PlaygroundSelfTest.walk = k == 0 ? "wk" : k > 7 && k % 2 == 0 ? "w1" : k == 5 ? "wj" : "w";
        });
    }

    private static void boss() {
        then(30, p -> PlaygroundSelfTest.walk = "");
        then(40, p -> look(p, -3, 89, LongWay.DEAD_END_AT - 5, 180, 0));
        then(10, p -> PlaygroundSelfTest.walk = "w");
        for (int i = 0; i < 10; i++) then(5, p -> {
            if (GuardianRideEntity.isDriving(p)) PlaygroundSelfTest.walk = "";
        });
        then(20, p -> check("boss: climbed in", GuardianRideEntity.isDriving(p), "at " + at(p)));
        drive(330, LongWay.GATE_AT + 30);
        then(5, p -> check("boss: drove to the gate", at(p).z < LongWay.GATE_AT + 34, "at " + at(p) + ", driving " + GuardianRideEntity.isDriving(p)));
    }

    private static void gate() {
        then(30, p -> check("gate: at the controls", GuardianRideEntity.isDriving(p), "at " + at(p)));
        drive(80, -9999);
        for (int i = 0; i < 16; i++) then(10, p -> {
            PlaygroundSelfTest.walk = "";
        });
        then(5, p -> check("gate: down on the beach, on foot", at(p).z < LongWay.SHORE_AT + 4 && !p.isPassenger(), "at " + at(p)));
        then(60, p -> look(p, 6, 21, LongWay.SHORE_AT - 14, 40, 0));
    }

    private static void shore() {
        // In front of each sign in the town.
        for (int i = 0; i < 6; i++) {
            int z = LongWay.SHORE_AT - 31 - i * 14, side = i % 2 == 0 ? 5 : -5;
            then(25, p -> look(p, RoadStation.street(z) + side, LongWay.islandGround((int) (RoadStation.street(z) + side), z) + 1.2, z + 2.6, 180, 20));
        }
        then(10, p -> look(p, RoadStation.SHORE.x, RoadStation.SHORE.y, RoadStation.SHORE.z, 180, 0));
        double[] last = {0, 0};
        for (int i = 0; i < 260; i++) then(2, p -> {
            if (site(p) == null) return;
            double z = at(p).z;
            Vec3 on = new Vec3(RoadStation.street(z - 5), 0, z - 5).add(Vec3.atLowerCornerOf(LongWay.ORIGIN));
            PlaygroundSelfTest.look(p, new Vec3(on.x, p.getEyeY() - 0.4, on.z));
            last[1] = last[0] - z < 0.1 ? last[1] + 1 : 0;
            last[0] = z;
            PlaygroundSelfTest.walk = z < LongWay.SHORE_AT - 113 ? "" : last[1] > 2 ? "wj" : "w";
        });
        then(100, p -> {});
        then(5, p -> check("shore: through the door", RunManager.current() == null || RunManager.current().outcome() != null, "at " + at(p)));
    }
}
