package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.rooms.content.parked.ending.drive.GuardianRideEntity;
import com.killclaude.rooms.content.parked.ending.road.LongWay;
import com.killclaude.rooms.content.parked.ending.road.RoadStation;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.boss.KeeperEntity;
import com.killclaude.follower.WalkingClaude;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.world.Playground;
import com.killclaude.world.hub.ClaudeEntity;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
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
        for (String world : new String[] {"sandbox", "cold_storage"}) if (ONLY.isEmpty() || ONLY.equals("portal") || ONLY.equals("portal_" + world)) portal(world);
        start("versions", null, RoadScript::versions);
        start("rooms", null, RoadScript::rooms);
        start("crash", RoadStation.CRASH, RoadScript::crash);
        start("boss", RoadStation.BOSS, RoadScript::boss);
        start("gate", RoadStation.GATE, RoadScript::gate);
        start("shore", RoadStation.SHORE, RoadScript::shore);
    }

    /** The last layer is won: the portal opens, Claude goes in, it is gone, and the road begins without him. */
    private static void portal(String world) {
        then(20, p -> RoadStation.portal(p, world));
        boolean[] seen = new boolean[6];
        String[] talk = {"never"};
        for (int i = 0; i < 260; i++) then(5, p -> {
            LiveSite site = site(p);
            if (site == null || seen[3]) return;
            boolean road = site.site.id.equals(LongWay.ID);
            List<Display> ring = near(p, Display.class).stream().filter(d -> d.getTags().contains("kc_portal_home")).toList();
            int claudes = near(p, ClaudeEntity.class).size();
            if (road) {
                seen[3] = true;
                seen[2] = ring.isEmpty() && claudes == 0;
                return;
            }
            WalkingClaude he = WalkingClaude.of(site.run);
            if (site.run.outcome() == Run.Outcome.NEXT && !seen[4]) {
                // Nobody fought here, so a Keeper is put where one climbs out.
                seen[4] = true;
                // Nobody is here to talk to them either.
                site.run.goOn();
                KeeperEntity keeper = EnemyEntities.KEEPER.get().create(p.serverLevel());
                keeper.moveTo(site.site.world(site.site.examFloor.centre()));
                keeper.addTag(Site.RUN_TAG);
                p.serverLevel().addFreshEntity(keeper);
            }
            if (ring.isEmpty()) {
                if (he != null && he.keeper() != null) p.lookAt(EntityAnchorArgument.Anchor.EYES, he.keeper().position());
                return;
            }
            if (!seen[0]) {
                talk[0] = String.valueOf(he);
                seen[5] = he != null && he.keeper() != null && !he.talking();
            }
            seen[0] = true;
            seen[1] |= claudes == 1;
            p.lookAt(EntityAnchorArgument.Anchor.EYES, ring.get(0).position());
        });
        then(0, p -> check("portal in " + world + ": it opened and Claude was there", seen[0] && seen[1], "portal " + seen[0] + ", Claude " + seen[1]));
        then(0, p -> check("portal in " + world + ": it waited until he had talked with the Keeper", seen[5], talk[0]));
        then(0, p -> check("portal in " + world + ": the road begins, and he isn't on it", seen[2] && seen[3], "road " + seen[3] + ", without him " + seen[2]));
        then(10, p -> { if (RunManager.current() != null) RunManager.quit(); });
        for (int i = 0; i < 12; i++) then(10, p -> {});
    }

    private static <T extends Entity> List<T> near(ServerPlayer p, Class<T> what) {
        return p.serverLevel().getEntitiesOfClass(what, p.getBoundingBox().inflate(50));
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

    /**
     * Where to walk next.
     *
     * @param gap  there is only ground on the way in one of the two versions: wait on this side until there is
     * @param back which one to go on from after a fall, or when no ground has come
     */
    private record Way(double x, double z, boolean gap, int back) {}

    private static final List<Way> WAYS = List.of(
            // Room 1: over each gap when it is there.
            new Way(1.5, -2.5, false, 0), new Way(1.5, -20.5, true, 0), new Way(1.5, -36.5, true, 1), new Way(1.5, -52.5, true, 2),
            // Room 2: a plate, and over the way it makes. Claude's, then his, then Claude's again.
            new Way(-7.5, -62.5, false, 4), new Way(6.5, -65.5, false, 4), new Way(6.5, -77.5, true, 4),
            new Way(8.5, -79.5, false, 7), new Way(-5.5, -83.5, false, 7), new Way(-5.5, -95.5, true, 7),
            new Way(-7.5, -97.5, false, 10), new Way(6.5, -101.5, false, 10), new Way(6.5, -113.5, true, 10),
            // Into room 3.
            new Way(0.5, -127, false, 13));

    /** The first three rooms from the landing to the gate, alone, on foot. Only the hits in the fight are made up. */
    private static void rooms() {
        int[] at = new int[4];
        boolean[] fell = new boolean[1];
        Set<UUID> pushed = new HashSet<>();
        int[] n = new int[1];
        float[] least = {99};
        boolean[] dropped = new boolean[1];
        for (int i = 0; i < 1100; i++) then(1, p -> {
            if (at[0] >= WAYS.size() || site(p) == null) {
                PlaygroundSelfTest.walk = "";
                if (at[3]++ % 3 == 0) battle(p, pushed, n);
                return;
            }
            at[3]++;
            least[0] = Math.min(least[0], p.getHealth());
            Way way = WAYS.get(at[0]);
            Vec3 me = at(p);
            // Once on purpose, to see what a fall costs.
            if (at[0] == 1 && !dropped[0]) {
                dropped[0] = true;
                look(p, 7.5, LongWay.ROOMS, -10.5, 180, 0);
                return;
            }
            if (me.y < LongWay.ROOMS - 0.5) fell[0] = true;
            else if (fell[0] && p.onGround()) {
                fell[0] = false;
                at[2]++;
                com.killclaude.KillClaude.LOGGER.info("[selftest] rooms: fell on step {}, back at {}", at[0], me);
                at[1] = 0;
                at[0] = way.back();
                return;
            }
            if (p.onGround() && Math.hypot(way.x() - me.x, way.z() - me.z) < 0.8) {
                at[0]++;
                at[1] = 0;
                return;
            }
            PlaygroundSelfTest.look(p, new Vec3(way.x(), 0, way.z()).add(Vec3.atLowerCornerOf(LongWay.ORIGIN)).with(net.minecraft.core.Direction.Axis.Y, p.getEyeY() - 0.5));
            boolean onWay = way.gap() && at[1] < 0;
            if (way.gap() && !onWay && !ground(p, way)) {
                PlaygroundSelfTest.walk = "";
                if (++at[1] > 180 && way.back() != at[0]) {
                    at[1] = 0;
                    at[0] = way.back();
                }
                return;
            }
            if (way.gap()) at[1] = -1;
            PlaygroundSelfTest.walk = "w";
        });
        then(5, p -> check("rooms: over all gaps, alone and on foot", at[0] == WAYS.size(), "at " + at(p) + " after " + at[3] / 10 + " s, " + at[2] + " falls, step " + at[0]));
        then(0, p -> check("rooms: the falls cost nothing", at[2] > 0 && least[0] >= p.getMaxHealth(), "health was never under " + least[0]));
        fight(pushed, n);
    }

    private static boolean ground(ServerPlayer p, Way way) {
        Vec3 me = at(p);
        for (double z = me.z; z > way.z(); z -= 0.5) {
            BlockPos under = BlockPos.containing(way.x(), LongWay.ROOMS - 1, z);
            if (p.serverLevel().getBlockState(under.offset(LongWay.ORIGIN)).isAir()) return false;
        }
        return true;
    }

    private static void battle(ServerPlayer p, Set<UUID> pushed, int[] n) {
        LiveSite live = site(p);
        if (live == null || live.isCleared("both_sides")) return;
        n[0]++;
        p.setHealth(p.getMaxHealth());
        AABB room = live.site.world(new AABB(-20, LongWay.ROOMS - 4, -165, 20, LongWay.ROOMS + 14, -118));
        List<KcEnemyEntity> all = p.serverLevel().getEntitiesOfClass(KcEnemyEntity.class, room, KcEnemyEntity::isAlive);
        // Against both walls, where a blow could throw them: the seam has to get there as well.
        for (KcEnemyEntity enemy : all) if (pushed.add(enemy.getUUID()) && pushed.size() % 3 != 0) {
            Vec3 to = live.site.world(new Vec3(pushed.size() % 3 == 1 ? -13.5 : 14.5, LongWay.ROOMS, enemy.position().z - LongWay.ORIGIN.getZ()));
            enemy.teleportTo(to.x, enemy.getY(), to.z);
        }
        all.stream().filter(e -> !e.isInvulnerable()).min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(p)))
                .ifPresent(e -> Combat.api().damage(DamageEvent.of(p, e, KcIds.id("robot"), DamageEvent.Kind.AREA, 8)));
        if (n[0] % 25 == 0) com.killclaude.KillClaude.LOGGER.info("[selftest] rooms: {} | {}", live.describeFights(), all.stream().map(e -> e.getType().toShortString() + (e.isInvulnerable() ? " (not real)" : "") + " " + e.position().subtract(Vec3.atLowerCornerOf(LongWay.ORIGIN))).toList());
    }

    private static void fight(Set<UUID> pushed, int[] n) {
        for (int i = 0; i < 200; i++) then(5, p -> battle(p, pushed, n));
        then(5, p -> check("rooms: the fight can be won", site(p) != null && site(p).isCleared("both_sides"), "after " + n[0] * 3 / 10 + " s"));
        then(5, p -> PlaygroundSelfTest.look(p, Vec3.atLowerCornerOf(LongWay.ORIGIN).add(0.5, p.getEyeY() - LongWay.ORIGIN.getY(), -200)));
        double[] last = {0, 0};
        for (int i = 0; i < 90; i++) then(2, p -> {
            Vec3 me = at(p);
            Vec3 to = new Vec3(0.5, 0, Math.min(-150, me.z - 6)).add(Vec3.atLowerCornerOf(LongWay.ORIGIN));
            PlaygroundSelfTest.look(p, new Vec3(to.x, p.getEyeY() - 0.5, to.z));
            last[1] = last[0] - me.z < 0.1 ? last[1] + 1 : 0;
            last[0] = me.z;
            PlaygroundSelfTest.walk = me.z < LongWay.CRASH_AT - 6 ? "" : last[1] > 4 ? "wj" : "w";
        });
        then(5, p -> check("rooms: out through the gate and on to the ice", at(p).z < LongWay.CRASH_AT - 2, "at " + at(p)));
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
