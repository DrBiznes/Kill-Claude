package com.killclaude.dev;

import static com.killclaude.dev.SubagentGameTests.owner;
import static com.killclaude.dev.TestKit.arena;
import static com.killclaude.dev.TestKit.check;
import static com.killclaude.dev.TestKit.fakePlayer;
import static com.killclaude.dev.TestKit.floor;
import static com.killclaude.dev.TestKit.leave;
import static com.killclaude.dev.TestKit.token;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Sheet;
import com.killclaude.subagent.RocketEntity;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import com.killclaude.subagent.Subagents;
import com.killclaude.subagent.VendingEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What the ranch's boosts make of each ability (docs/RANCH.md §4): the same F three times, with nothing, with what the third level of each play
 * thing gives, and with more than anybody may have, which has to come out as the cap. For each radius one enemy stands where only the
 * boosted ones reach, and one where only the most does.
 */
@GameTestHolder(KillClaude.MODID)
public final class SubagentBoostGameTests {
    private SubagentBoostGameTests() {}

    private static final String BATCH = "subagent_boost_";
    private static final BlockPos SPOT = new BlockPos(-16, 170, -10);
    private static final List<Sheet> SHEETS = List.of(Sheet.NONE, new Sheet(10, 10, 15, 15, List.of()), new Sheet(90, 90, 90, 90, List.of()));

    /** One go of three: what everybody has lost since its F, and what the test noted. */
    private static final class Go {
        final Sheet has;
        final int number;
        int ticks, count, waits;

        Go(int number) {
            this.number = number;
            has = SHEETS.get(number);
        }

        double times(Boost boost) {
            return has.times(boost);
        }
    }

    private interface Step {
        void at(Go go);
    }

    /** An owner, their pet, and whoever stands around. */
    private static final class Range {
        final GameTestHelper helper;
        final ServerLevel level;
        final BlockPos base;
        final ServerPlayer player;
        final SubagentKind kind;
        final List<LivingEntity> enemies = new ArrayList<>();

        Range(GameTestHelper helper, SubagentKind kind) {
            this.helper = helper;
            this.kind = kind;
            level = arena(helper);
            base = floor(helper, SPOT);
            // The world stays between runs of the tests, and so does what a failed one left in it.
            level.getEntitiesOfClass(Mob.class, new AABB(base).inflate(48)).forEach(Mob::discard);
            player = owner(helper, base);
            Combat.api().stats(player).setModifier(KcIds.id("test_no_crit"), Stat.CRIT_CHANCE, StatSheet.Op.MULTIPLY, 0);
            Subagents.call(player, kind, SubagentSkin.GOLD);
        }

        /** Feet of the middle of the floor block that far off. */
        Vec3 spot(double x, double z) {
            return Vec3.atBottomCenterOf(base.above()).add(x, 0, z);
        }

        LivingEntity enemy(Vec3 at) {
            LivingEntity enemy = token(level, at);
            enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            enemies.add(enemy);
            return enemy;
        }

        /** One whose nearest side is that far from there, along x. */
        LivingEntity beside(Vec3 from, double far) {
            LivingEntity enemy = enemy(from);
            enemy.setPos(from.x + (far < 0 ? -1 : 1) * enemy.getBbWidth() / 2 + far, from.y, from.z);
            return enemy;
        }

        double lost(LivingEntity enemy) {
            return 500 - enemy.getHealth();
        }

        /** Three times: heal everybody, F, this each tick, and this at the end. */
        void go(int lasts, Runnable aim, Step each, Step end) {
            for (int number = 0; number < SHEETS.size(); number++) {
                Go go = new Go(number);
                int from = 70 + number * lasts;
                helper.runAtTickTime(from, () -> {
                    enemies.forEach(enemy -> enemy.setHealth(500));
                    Subagents.ready(player);
                    aim.run();
                    check(helper, Subagents.use(player, go.has), "F did nothing");
                    go.waits = Subagents.waits(player);
                    int want = Math.round(kind.waitSeconds() * 20 * go.has.times(Boost.RECHARGE));
                    check(helper, go.waits == want, kind + " waits " + go.waits + " instead of " + want);
                });
                for (int t = 1; t < lasts; t++) {
                    helper.runAtTickTime(from + t, () -> {
                        go.ticks++;
                        aim.run();
                        each.at(go);
                    });
                }
                // One tick before the next begins.
                helper.runAtTickTime(from + lasts - 1, () -> {
                    end.at(go);
                    if (go.number < SHEETS.size() - 1) return;
                    done();
                });
            }
        }

        void done() {
            enemies.forEach(LivingEntity::discard);
            leave(player);
            helper.succeed();
        }

        void look(Vec3 at) {
            player.setOnGround(true);
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at);
        }

        void near(String what, double is, double want, double give) {
            KillClaude.LOGGER.info("[boosts] {} {}: {}, wanted {}", kind, what, is, want);
            check(helper, Math.abs(is - want) <= give, kind + " " + what + " is " + is + " instead of " + want);
        }

        /** Nobody at first, then the nearer of the two, then both. */
        void reaches(Go go, boolean nearer, boolean farther) {
            KillClaude.LOGGER.info("[boosts] {} reaches {} {} in go {}", kind, nearer, farther, go.number);
            check(helper, nearer == go.number > 0 && farther == go.number > 1, kind + " in go " + go.number + " reaches " + nearer + " " + farther);
        }

        boolean hidden() {
            var body = Subagents.body(player);
            return body != null && body.isInvisible();
        }
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "fork", timeoutTicks = 800)
    public static void boostFork(GameTestHelper helper) {
        Range r = new Range(helper, SubagentKind.FORK);
        LivingEntity target = r.enemy(r.spot(0, 7));
        double[] last = {0};
        r.go(230, () -> r.look(target.getBoundingBox().getCenter()), go -> {
            if (r.hidden()) go.count++;
        }, go -> {
            double shot = 1.25 * go.times(Boost.PUNCH), all = 4 * Math.round(16 * (3 + go.times(Boost.LINGER)) / 4) * shot;
            r.near("damage", r.lost(target), all, 6 * shot);
            r.near("a whole number of shots", r.lost(target) / shot, Math.round(r.lost(target) / shot), 0.02);
            r.near("length", go.count, 160 * go.times(Boost.LINGER) - 8, 2);
        });
    }

    /** From how far off it finds something to do: 24 blocks, and the boost's share more. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "fork_far", timeoutTicks = 60)
    public static void boostForkReach(GameTestHelper helper) {
        Range r = new Range(helper, SubagentKind.FORK);
        LivingEntity far = r.enemy(r.spot(0, 26.5));
        helper.runAtTickTime(30, () -> {
            Subagents.use(r.player, SHEETS.get(0));
            check(helper, Subagents.waits(r.player) == 0, "a plain one reaches 26 blocks");
            Subagents.use(r.player, SHEETS.get(1));
            check(helper, Subagents.waits(r.player) > 0, "a boosted one doesn't");
            far.discard();
            r.done();
        });
    }

    /** One rocket at the floor between two, one into somebody, and one that never finds anybody. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "rocket", timeoutTicks = 600)
    public static void boostRocket(GameTestHelper helper) {
        Range r = new Range(helper, SubagentKind.ROCKET);
        Vec3 at = r.spot(0, 6);
        LivingEntity nearer = r.beside(at, 2.15), farther = r.beside(at, -2.45), direct = r.enemy(r.spot(0, 16).add(0, 2, 0)), gone = token(r.level, r.spot(0, 0));
        gone.discard();
        for (int number = 0; number < SHEETS.size(); number++) {
            Go go = new Go(number);
            int from = 10 + 130 * number;
            RocketEntity[] up = {null};
            helper.runAtTickTime(from, () -> {
                r.enemies.forEach(enemy -> enemy.setHealth(500));
                RocketEntity.launch(r.player, gone, at.add(0, 0.4, 0), new Vec3(0, -1, 0), 0, go.has);
                RocketEntity.launch(r.player, direct, direct.position().add(0, 0.3, -1.5), new Vec3(0, 0, 1), 0, go.has);
                // High over every other test's stage: they stay in the world, and some are above this one.
                up[0] = RocketEntity.launch(r.player, gone, r.spot(0, 0).add(0, 100, 0), new Vec3(0, 1, 0), 0, go.has);
            });
            helper.runAtTickTime(from + 20, () -> {
                r.reaches(go, r.lost(nearer) > 0, r.lost(farther) > 0);
                if (go.number > 1) r.near("splash", r.lost(farther), 3 * go.times(Boost.PUNCH), 0.01);
                r.near("damage", r.lost(direct), 8 * go.times(Boost.PUNCH), 0.01);
            });
            helper.runAtTickTime(from + 125, () -> r.near("flight", up[0].tickCount, 80 * go.times(Boost.LINGER) + 1, 1));
        }
        helper.runAtTickTime(410, r::done);
    }

    /** F itself: twelve rockets, each stronger. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "barrage", timeoutTicks = 500)
    public static void boostBarrage(GameTestHelper helper) {
        Range r = new Range(helper, SubagentKind.ROCKET);
        LivingEntity target = r.enemy(r.spot(0, 9));
        r.go(140, () -> r.look(target.getBoundingBox().getCenter()), go -> {}, go -> {
            double most = 12 * 8 * go.times(Boost.PUNCH);
            r.near("barrage", r.lost(target), most * 0.88, most * 0.13);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "storm", timeoutTicks = 500)
    public static void boostStorm(GameTestHelper helper) {
        Range r = new Range(helper, SubagentKind.STORM);
        Vec3 at = r.spot(0, 8);
        LivingEntity target = r.enemy(at), nearer = r.beside(at, 3.2), farther = r.beside(at, -3.7), awake = r.beside(at.add(0, 0, 1.2), 0);
        r.go(120, () -> {
            r.look(target.getBoundingBox().getCenter());
            r.player.setHealth(r.player.getMaxHealth());
        }, go -> {
            // Awake only just before the bolt, so that it has no time to walk off.
            if (go.ticks == 23) ((Mob) awake).setNoAi(false);
            if (go.ticks > 28 && go.ticks < 100 && ((Mob) awake).isNoAi()) go.count++;
            if (go.ticks == 100) {
                ((Mob) awake).setNoAi(true);
                awake.setPos(at.add(0, 0, 1.2));
            }
        }, go -> {
            r.near("damage", r.lost(target), 60 * go.times(Boost.PUNCH), 0.01);
            r.reaches(go, r.lost(nearer) > 0, r.lost(farther) > 0);
            // Counted from a few ticks into it.
            r.near("stun", go.count, 40 * go.times(Boost.LINGER) - 3, 2);
        });
    }

    /** The test's player only sways on the spot, which is enough for it to go on to its end. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "dragon", timeoutTicks = 600)
    public static void boostDragon(GameTestHelper helper) {
        Range r = new Range(helper, SubagentKind.DRAGON);
        Vec3 at = r.spot(0, 0);
        LivingEntity target = r.beside(at, 0.8), nearer = r.beside(at, 4.25), farther = r.beside(at, -4.85);
        int[] tick = {0};
        r.go(150, () -> r.player.setPos(at.add(0, 0, tick[0]++ % 2 * 0.1)), go -> {
            if (r.hidden()) go.count++;
        }, go -> {
            r.near("roll and burst", r.lost(target), 50 * go.times(Boost.PUNCH), 0.01);
            r.reaches(go, r.lost(nearer) > 0, r.lost(farther) > 0);
            r.near("length", go.count, 80 * go.times(Boost.LINGER), 2);
        });
    }

    /** It pulls from further off, but its spit reaches no further. One on an island that a plain one would have left there stays on it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "hole", timeoutTicks = 600)
    public static void boostBlackHole(GameTestHelper helper) {
        Range r = new Range(helper, SubagentKind.BLACK_HOLE);
        Vec3 at = r.spot(0, 6);
        LivingEntity target = r.enemy(at), spitless = r.beside(at, 5.6), nearer = r.beside(at, 8.6), farther = r.beside(at, -9.8), island = r.enemy(at.add(0, 0, 8.9));
        for (int z = 13; z <= 14; z++) for (int x = -1; x <= 1; x++) r.level.removeBlock(r.base.offset(x, 0, z), false);
        boolean[] pulled = new boolean[3];
        r.go(150, () -> r.look(at), go -> {
            if (r.hidden()) go.count++;
            island.setOnGround(true);
            if (go.ticks != 60) return;
            pulled[0] = nearer.getDeltaMovement().horizontalDistance() > 0.05;
            pulled[1] = farther.getDeltaMovement().horizontalDistance() > 0.05;
            pulled[2] = island.getDeltaMovement().horizontalDistance() > 0.05;
        }, go -> {
            r.near("spit", r.lost(target), 30 * go.times(Boost.PUNCH), 0.01);
            r.near("spit further off", r.lost(spitless), 0, 0);
            r.reaches(go, pulled[0], pulled[1]);
            check(helper, !pulled[2], "it is pulled over the edge");
            r.near("length", go.count, 80 * go.times(Boost.LINGER), 2);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "delivery", timeoutTicks = 1400)
    public static void boostDelivery(GameTestHelper helper) {
        Range r = new Range(helper, SubagentKind.DELIVERY);
        Vec3 at = r.spot(0, 6);
        LivingEntity target = r.beside(at, 0.7), nearer = r.beside(at.add(0, 0, 0), 1.72), farther = r.beside(at, -1.96);
        double[] first = new double[3];
        r.go(380, () -> r.look(at), go -> {
            if (!r.level.getEntitiesOfClass(VendingEntity.class, new AABB(r.base).inflate(24, 16, 24)).isEmpty()) go.count++;
            // Only the landing: its body may bump into somebody later.
            if (go.count == 0) first[0] = first[1] = first[2] = 0;
            else if (first[0] == 0) {
                first[0] = r.lost(target);
                first[1] = r.lost(nearer);
                first[2] = r.lost(farther);
            }
        }, go -> {
            r.near("landing", first[0], 50 * go.times(Boost.PUNCH), 0.01);
            r.reaches(go, first[1] > 0, first[2] > 0);
            r.near("stay", go.count, 240 * go.times(Boost.LINGER), 2);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "saw", timeoutTicks = 500)
    public static void boostSawblade(GameTestHelper helper) {
        Range r = new Range(helper, SubagentKind.SAWBLADE);
        // As high as the saw flies.
        Vec3 up = new Vec3(0, 1.1, 0);
        LivingEntity target = r.enemy(r.spot(0, 5).add(up)), nearer = r.beside(r.spot(0, 8).add(up), 0.75), farther = r.beside(r.spot(0, 8).add(up), -0.86);
        LivingEntity end = r.enemy(r.spot(0, 18)), last = r.enemy(r.spot(0, 20));
        end.setPos(r.spot(0, 17.9 + end.getBbWidth() / 2).add(up));
        last.setPos(r.spot(0, 20.4 + last.getBbWidth() / 2).add(up));
        r.go(110, () -> r.look(r.player.getEyePosition().add(0, 0, 10)), go -> {}, go -> {
            r.near("damage", r.lost(target), 60 * go.times(Boost.PUNCH), 0.01);
            r.reaches(go, r.lost(nearer) > 0, r.lost(farther) > 0);
            r.reaches(go, r.lost(end) > 0, r.lost(last) > 0);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "sprout", timeoutTicks = 900)
    public static void boostSprout(GameTestHelper helper) {
        Range r = new Range(helper, SubagentKind.SPROUT);
        List<ServerPlayer> friends = new ArrayList<>();
        // The flower stands 2.2 ahead of its owner.
        for (double x : new double[] {6.4, -7.3}) {
            ServerPlayer friend = fakePlayer(helper.getLevel());
            Vec3 at = r.spot(x, 2.2);
            friend.teleportTo(r.level, at.x, at.y, at.z, Set.of(), 0, 0);
            friend.hasChangedDimension();
            friend.setNoGravity(true);
            friends.add(friend);
        }
        r.go(250, () -> r.player.setYRot(0), go -> {
            if (go.ticks > 1) return;
            r.player.setHealth(2);
            friends.forEach(friend -> friend.setHealth(2));
        }, go -> {
            r.near("healing", r.player.getHealth() - 2, 8 * go.times(Boost.PUNCH) * go.times(Boost.LINGER), 0.05);
            r.reaches(go, friends.get(0).getHealth() > 2, friends.get(1).getHealth() > 2);
            if (go.number == 2) friends.forEach(TestKit::leave);
            else r.player.setHealth(2);
        });
        helper.runAtTickTime(69, () -> r.player.setHealth(2));
    }

    /** The window at half the percentage, more of the wait back but never all of it, and room for a friend behind a bigger pane. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "parry", timeoutTicks = 300)
    public static void boostParry(GameTestHelper helper) {
        Range r = new Range(helper, SubagentKind.PARRY);
        LivingEntity by = r.enemy(r.spot(0, 5));
        List<ServerPlayer> friends = new ArrayList<>();
        for (double x : new double[] {1.2, -2.2}) {
            ServerPlayer friend = fakePlayer(helper.getLevel());
            Vec3 at = r.spot(x, 0);
            friend.teleportTo(r.level, at.x, at.y, at.z, Set.of(), 0, 0);
            friend.hasChangedDimension();
            friends.add(friend);
        }
        boolean[] caught = new boolean[2];
        r.go(60, () -> {}, go -> {
            if (go.ticks > 30) return;
            if (go.ticks == 1) {
                int before = Subagents.waits(r.player);
                check(helper, stopped(by, r.player), "the first hit got through");
                int back = before - Subagents.waits(r.player);
                r.near("wait given back", back, go.waits * 0.75 * go.times(Boost.PUNCH), 1);
                check(helper, Subagents.waits(r.player) > 0, "it is ready again at once");
                for (int i = 0; i < 2; i++) caught[i] = stopped(by, friends.get(i));
                go.count++;
            } else if (stopped(by, r.player)) go.count++;
        }, go -> {
            r.near("window", go.count, Math.round(15 * (1 + go.has.linger() / 200.0)), 1);
            KillClaude.LOGGER.info("[boosts] parry window {} at {}%", go.count, go.has.linger());
            r.reaches(go, caught[0], caught[1]);
            if (go.number == 2) friends.forEach(TestKit::leave);
        });
    }

    private static boolean stopped(LivingEntity by, ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        DamageEvent hit = DamageEvent.of(by, player, KcIds.id("test_blow"), DamageEvent.Kind.MELEE, 1);
        Combat.api().damage(hit);
        return hit.cancelled;
    }

    /** One more find from pool 3 on, and never two. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "search")
    public static void boostSearch(GameTestHelper helper) {
        for (int size : new int[] {0, 5, 10, 14, 15, 30, 99}) {
            int finds = Subagents.finds(new Sheet(25, 25, size, 30, List.of()));
            check(helper, finds == (size >= Boost.SIZE.at(3) ? 4 : 3), finds + " finds at " + size + "%");
        }
        helper.succeed();
    }
}
