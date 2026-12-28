package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.BrainFreezeEntity;
import com.killclaude.enemy.boss.EggTimerEntity;
import com.killclaude.enemy.boss.JackEntity;
import com.killclaude.enemy.boss.SkipperEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Sandbox's bosses (docs/BOSSES.md §26 on), without their rooms: a glass and a deck that only do the sums. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class SandboxBossGameTests {
    private SandboxBossGameTests() {}

    private static final String BATCH = "sandbox_bosses";

    /** Sand that goes down by three blocks and comes up again. */
    private static final class Glass implements EggTimerEntity.Arena {
        private static final double DEEP = 3;
        final Vec3 centre;
        double height = DEEP, step;
        boolean done;

        Glass(Vec3 bottom) {
            this.centre = bottom;
        }

        void tick() {
            height = Mth.clamp(height + step, 0, DEEP);
        }

        @Override
        public Vec3 centre() {
            return centre;
        }

        @Override
        public double radius() {
            return 7;
        }

        @Override
        public double floor() {
            return centre.y + height;
        }

        @Override
        public void run(boolean out, int ticks) {
            step = (out ? -DEEP : DEEP) / ticks;
        }

        @Override
        public void done() {
            done = true;
        }
    }

    private static Stage stage(GameTestHelper helper, int x, int y) {
        Stage s = new Stage(helper, new BlockPos(x, y, -10));
        for (BlockPos at : BlockPos.betweenClosed(s.base.offset(-9, 1, -6), s.base.offset(9, 13, 18))) s.level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
        return s;
    }

    private static <T extends BossEntity> T enter(Stage s, T boss, Vec3 at, int round) {
        boss.moveTo(at.x, at.y, at.z, 180, 0);
        boss.prepare(1, round);
        s.level.addFreshEntity(boss);
        return boss;
    }

    private static void leave(Stage s, BossEntity boss) {
        boss.discard();
        s.player.getServer().getPlayerList().remove(s.player);
    }

    /** A wheel opens it only while it is on the ring, and in round 3 only the glass itself does. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 4000)
    public static void eggTimerGetsStuckInTheNeck(GameTestHelper helper) {
        Stage s = stage(helper, -20, 78);
        Glass glass = new Glass(Vec3.atBottomCenterOf(s.base.offset(0, 1, 6)));
        EggTimerEntity boss = enter(s, EnemyEntities.EGG_TIMER.get().create(s.level), glass.centre.add(0, 3, -6), 1);
        boss.setArena(glass);
        int[] missed = {0}, opened = new int[4];
        boolean[] was = {false}, offRing = {false};
        helper.onEachTick(() -> {
            s.tick();
            glass.tick();
            s.player.setHealth(s.player.getMaxHealth());
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING || state == EnemyState.YANKED) return;
            int round = boss.round();
            if (boss.isDown()) {
                if (!was[0]) opened[round]++;
                was[0] = true;
                s.check(glass.height < 0.01, "down with sand under it: " + glass.height);
                s.hit(boss, 1000);
                s.check(boss.getEnemyState() == EnemyState.BREAKING, "a big hit did not end round " + round);
                return;
            }
            was[0] = false;
            float before = boss.getHealth();
            s.hit(boss, 50);
            s.check(boss.getHealth() == before, "hurt while shut");
            s.check(state == EnemyState.ATTACK || Math.abs(boss.getY() - glass.floor()) < 1.3, "it doesn't stand on the sand: " + (boss.getY() - glass.floor()));
            // The first wheel is turned too early, with the boss by the wall. After that it is led onto the ring.
            boolean early = missed[0] == 0;
            Vec3 stand = glass.centre.add(0, glass.height, early ? -6 : 0);
            s.player.teleportTo(stand.x, stand.y, stand.z);
            if (round == 3) {
                s.check(!boss.wheel(), "a wheel still works in round 3");
            } else if (early) {
                if (!boss.isOnRing() && state == EnemyState.MOVE && boss.wheel()) {
                    missed[0]++;
                    offRing[0] = true;
                }
            } else if (boss.isOnRing() && boss.wheel()) {
                s.check(boss.getEnemyState() != EnemyState.STUNNED, "it is down before the sand is gone");
            }
        });
        helper.runAtTickTime(3990, () -> KillClaude.LOGGER.error("[bosses] egg timer in round {}, {}, {} from the middle, glass {}, opened {}", boss.round(), boss.getEnemyState(),
                boss.position().subtract(glass.centre), glass.height, java.util.Arrays.toString(opened)));
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed() && glass.done, "round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(offRing[0] && opened[1] == 1 && opened[2] == 1 && opened[3] == 1, "opened " + java.util.Arrays.toString(opened));
            helper.assertTrue(glass.height > 2.9, "it left the glass empty");
            leave(s, boss);
        });
    }

    /** The hand hits whoever stands there once each time it passes, and nobody who is off the floor. The hours strike every other wedge. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 700)
    public static void eggTimerHandIsJumped(GameTestHelper helper) {
        Stage s = stage(helper, 16, 78);
        Glass glass = new Glass(Vec3.atBottomCenterOf(s.base.offset(0, 1, 6)));
        EggTimerEntity boss = enter(s, EnemyEntities.EGG_TIMER.get().create(s.level), glass.centre.add(0, 3, 0), 1);
        boss.setArena(glass);
        int[] sweeps = {0}, hits = {0, 0};
        boolean[] was = {false};
        helper.onEachTick(() -> {
            s.tick();
            glass.tick();
            if (boss.getEnemyState() == EnemyState.SPAWNING) return;
            boolean sweeping = boss.sweepingHands() > 0;
            if (sweeping && !was[0]) sweeps[0]++;
            was[0] = sweeping;
            boolean high = sweeps[0] == 2;
            if (sweeping && s.player.getHealth() < s.player.getMaxHealth()) hits[high ? 1 : 0]++;
            s.player.setHealth(s.player.getMaxHealth());
            s.player.invulnerableTime = 0;
            Vec3 stand = glass.centre.add(0, glass.height + (high ? 0.8 : 0), -5);
            s.player.teleportTo(stand.x, stand.y, stand.z);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(sweeps[0] == 2 && !was[0], "swept " + sweeps[0] + " times");
            helper.assertTrue(hits[0] == 1 && hits[1] == 0, "hit " + hits[0] + " times on the floor and " + hits[1] + " in the air");
            leave(s, boss);
        });
    }

    /** Leans to where the player stands, as slowly as the real one. */
    private static final class Deck implements SkipperEntity.Arena {
        final Vec3 centre;
        double tilt, swell;

        Deck(Vec3 centre) {
            this.centre = centre;
        }

        void tick(double weight) {
            tilt += Mth.clamp(Mth.clamp(weight * 2, -12, 12) - tilt, -0.4, 0.4);
        }

        @Override
        public Vec3 centre() {
            return centre;
        }

        @Override
        public double halfLength() {
            return 12;
        }

        @Override
        public double halfWidth() {
            return 9;
        }

        @Override
        public List<Vec3> masts() {
            return List.of(Vec3.ZERO);
        }

        @Override
        public double tilt() {
            return Mth.clamp(tilt + swell, -14, 14);
        }

        @Override
        public void swell(double degrees) {
            swell = degrees;
        }

        @Override
        public Vec3 onDeck(Vec3 level) {
            return level.add(0, -Math.tan(Math.toRadians(tilt())) * (level.z - centre.z), 0);
        }
    }

    /** Only the mast opens it, only by sliding, and in round 2 only once its anchor is knocked out of the deck. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 4000)
    public static void skipperSlidesIntoTheMast(GameTestHelper helper) {
        Stage s = stage(helper, -20, 110);
        Deck deck = new Deck(Vec3.atBottomCenterOf(s.base.offset(0, 4, 6)));
        SkipperEntity boss = enter(s, EnemyEntities.SKIPPER.get().create(s.level), deck.centre.add(4, 0, -6), 1);
        boss.setArena(deck);
        int[] opened = new int[4];
        boolean[] was = {false}, loose = {false};
        double[] side = {1};
        int[] knocked = {0}, waves = {0};
        helper.onEachTick(() -> {
            s.tick();
            s.player.setHealth(s.player.getMaxHealth());
            EnemyState state = boss.getEnemyState();
            Vec3 at = boss.position().subtract(deck.centre);
            // Across the mast from it: the deck tips there, and it comes.
            if (Math.abs(at.z) > 2.2) side[0] = -Math.signum(at.z);
            if (boss.anchor() == 1 && state == EnemyState.MOVE) {
                var anchor = s.level.getEntitiesOfClass(com.killclaude.enemy.boss.SkipperAnchorEntity.class, boss.getBoundingBox().inflate(40));
                s.check(anchor.size() == 1, anchor.size() + " anchors in the deck");
                if (!anchor.isEmpty() && s.level.getGameTime() % 50 == 0) knocked[0] += anchor.getFirst().hurt(s.level.damageSources().playerAttack(s.player), 1) ? 0 : 1;
            }
            if (boss.wave() != 0) waves[0]++;
            Vec3 stand = deck.onDeck(deck.centre.add(0, 0, side[0] * 7));
            s.player.teleportTo(stand.x, stand.y, stand.z);
            deck.tick(side[0] * 7);
            if (boss.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING) return;
            int round = boss.round();
            if (boss.isDown()) {
                if (!was[0]) {
                    opened[round]++;
                    s.check(loose[0], "it crashed in round " + round + " while something held it");
                    s.check(Math.hypot(at.x, at.z) < 2.3, "it crashed away from the mast: " + at);
                    s.check(boss.anchor() == 0, "its anchor is still out");
                    s.check(round != 2 || knocked[0] >= 3, "nobody knocked its anchor loose");
                }
                was[0] = true;
                s.hit(boss, 1000);
                return;
            }
            was[0] = false;
            loose[0] = boss.isLoose();
            s.check(boss.anchor() != 1 || !boss.isLoose(), "loose with its anchor in the deck");
            s.check(round == 2 || boss.anchor() == 0, "an anchor in round " + round);
            s.check(round == 3 || boss.wave() == 0, "a wave in round " + round);
            s.check(Math.abs(at.x) <= 12 && Math.abs(at.z) <= 9, "it left the deck: " + at);
            s.check(Math.hypot(at.x, at.z) > 1.7, "it stands in the mast: " + at);
        });
        helper.runAtTickTime(3990, () -> KillClaude.LOGGER.error("[bosses] skipper in round {}, {}, at {}, tilt {}, opened {}", boss.round(), boss.getEnemyState(),
                boss.position().subtract(deck.centre), deck.tilt(), java.util.Arrays.toString(opened)));
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(opened[1] == 1 && opened[2] == 1 && opened[3] == 1, "opened " + java.util.Arrays.toString(opened));
            helper.assertTrue(deck.swell == 0, "the swell goes on");
            leave(s, boss);
        });
    }

    /** One mirror over the whole floor, and a light that is on while that isn't iced over. */
    private static final class Yard implements BrainFreezeEntity.Arena {
        final Vec3 centre;
        boolean iced, shines;
        int scattered;

        Yard(Vec3 centre) {
            this.centre = centre;
        }

        @Override
        public Vec3 centre() {
            return centre;
        }

        @Override
        public double radius() {
            return 9;
        }

        @Override
        public boolean lit(Vec3 at) {
            return shines && !iced;
        }

        @Override
        public int mirrors() {
            return 1;
        }

        @Override
        public Vec3 mirror(int i) {
            return centre.add(8, 1, 8);
        }

        @Override
        public boolean inSun(int mirror) {
            return true;
        }

        @Override
        public boolean shines(int mirror) {
            return shines && !iced;
        }

        @Override
        public boolean frozen(int mirror) {
            return iced;
        }

        @Override
        public void freeze(int mirror, boolean ice) {
            iced = ice;
        }

        @Override
        public void scatter() {
            scattered++;
            shines = false;
        }

        @Override
        public void sunMoves(boolean moves) {}

        @Override
        public void moveSun() {}
    }

    /** Only light opens it, every round starts without any, and in round 2 it ices the mirror over. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 3000)
    public static void brainFreezeMeltsInTheSun(GameTestHelper helper) {
        Stage s = stage(helper, -20, 142);
        Yard yard = new Yard(Vec3.atBottomCenterOf(s.base.offset(0, 1, 6)));
        BrainFreezeEntity boss = enter(s, EnemyEntities.BRAIN_FREEZE.get().create(s.level), yard.centre.add(4, 0, 0), 1);
        boss.setArena(yard);
        int[] opened = new int[4], iced = {0}, dark = {0};
        boolean[] was = {false}, wasIced = {false};
        helper.onEachTick(() -> {
            s.tick();
            s.player.setHealth(s.player.getMaxHealth());
            s.player.teleportTo(yard.centre.x, yard.centre.y, yard.centre.z);
            if (boss.isFreed() || boss.getEnemyState() == EnemyState.SPAWNING || boss.getEnemyState() == EnemyState.BREAKING) return;
            if (yard.iced && !wasIced[0]) iced[0]++;
            wasIced[0] = yard.iced;
            if (boss.isDown()) {
                if (!was[0]) opened[boss.round()]++;
                was[0] = true;
                s.hit(boss, 1000);
                return;
            }
            was[0] = false;
            // Five seconds of shade, in which nothing may open it, and then light. The ice on the mirror is knocked off a second later.
            if (!yard.shines && ++dark[0] < 100) return;
            dark[0] = 0;
            yard.shines = true;
            if (yard.iced && s.level.getGameTime() % 40 == 0) yard.iced = false;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState() + ", melted " + boss.melted());
            helper.assertTrue(opened[1] == 1 && opened[2] == 1 && opened[3] == 1, "opened " + java.util.Arrays.toString(opened));
            helper.assertTrue(iced[0] >= 1 && !yard.iced && yard.scattered == 2, "iced " + iced[0] + ", scattered " + yard.scattered);
            leave(s, boss);
        });
    }

    /** A crate opens him while he is out of his box and does nothing to the lid. In round 1 he is always out, in round 3 his box moves. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 3000)
    public static void jackIsHitWhileHeIsOut(GameTestHelper helper) {
        Stage s = stage(helper, -20, 174);
        Vec3 middle = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        JackEntity boss = enter(s, EnemyEntities.JACK.get().create(s.level), middle, 1);
        int[] opened = new int[4], lids = new int[4];
        boolean[] was = {false}, wasOut = {true};
        int[] outFor = {0};
        double[] moved = {0};
        helper.onEachTick(() -> {
            s.tick();
            s.player.setHealth(s.player.getMaxHealth());
            s.player.teleportTo(middle.x, middle.y, middle.z - 5);
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING) return;
            if (boss.isDown()) {
                if (!was[0]) opened[boss.round()]++;
                was[0] = true;
                outFor[0] = 0;
                s.hit(boss, 1000);
                return;
            }
            was[0] = false;
            if (!boss.isOut()) {
                if (wasOut[0]) lids[boss.round()]++;
                boss.struckBy(java.util.UUID.randomUUID(), s.player);
                s.check(!boss.isDown(), "a crate went through the lid");
            }
            outFor[0] = boss.isOut() ? outFor[0] + 1 : 0;
            wasOut[0] = boss.isOut();
            if (boss.round() == 3) moved[0] = Math.max(moved[0], boss.position().distanceTo(middle));
            if (outFor[0] > 60 && (boss.round() == 1 || lids[boss.round()] > 0)) boss.struckBy(java.util.UUID.randomUUID(), s.player);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(opened[1] == 1 && opened[2] == 1 && opened[3] == 1, "opened " + java.util.Arrays.toString(opened));
            helper.assertTrue(lids[1] == 0 && moved[0] > 5, "lids " + java.util.Arrays.toString(lids) + ", moved " + moved[0]);
            leave(s, boss);
        });
    }
}
