package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.StackerEntity;
import com.killclaude.enemy.boss.SweeperEntity;
import com.killclaude.items.ItemModule;
import com.killclaude.rooms.hook.HandleEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What The Sandbox's hidden Hookshot branches are made of (docs/layers/sandbox/HOOK_BRANCHES.md), without their rooms. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class HookBranchGameTests {
    private HookBranchGameTests() {}

    private static final String BATCH = "hook_branches";

    /** Held on the hook for a moment it comes, once, and not again until it is ready. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 160)
    public static void handleComesAfterATug(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 94, -10));
        Vec3 at = Vec3.atCenterOf(s.base.offset(0, 2, 12));
        int[] pulls = {0};
        HandleEntity handle = HandleEntity.put(s.level, at, 180, player -> {
            s.check(player == s.player, "pulled by somebody else");
            pulls[0]++;
        });
        helper.onEachTick(s::ride);
        helper.runAtTickTime(40, () -> s.fire(handle.aimPoint()));
        helper.runAtTickTime(80, () -> {
            s.check(pulls[0] == 1, "pulled " + pulls[0] + " times");
            s.check(!handle.isReady() && !handle.canHook(s.player), "it can be pulled again at once");
            s.check(s.hit(handle, 100).amount() == 0 && handle.isAlive(), "a weapon hurts it");
            ItemModule.HOOKSHOT.get().release(s.player, s.player.getMainHandItem(), true, 30);
            handle.setReady(true);
        });
        helper.runAtTickTime(95, () -> s.fire(handle.aimPoint()));
        helper.runAtTickTime(135, () -> {
            s.check(pulls[0] == 2, "ready again, but pulled " + pulls[0] + " times");
            handle.discard();
            s.done();
        });
    }

    /** As many weights as the round's number, in a row. One that comes too late counts as the first. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 1600)
    public static void sweeperOpensToWeights(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-20, 78, -10));
        SweeperEntity boss = EnemyEntities.SWEEPER.get().create(s.level);
        Vec3 centre = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        boss.moveTo(centre.x, centre.y, centre.z, 0, 0);
        boss.prepare(1, 1);
        s.level.addFreshEntity(boss);
        int[] weights = new int[4], wait = {0};
        boolean[] late = {false};
        helper.onEachTick(() -> {
            s.player.setHealth(s.player.getMaxHealth());
            if (boss.isFreed()) return;
            if (boss.isDown()) {
                s.check(weights[boss.round()] == boss.round(), "round " + boss.round() + " took " + weights[boss.round()] + " weights");
                s.hit(boss, 1000);
                return;
            }
            float before = boss.getHealth();
            if (helper.getTick() % 20 == 0) s.hit(boss, 50);
            s.check(boss.getHealth() == before, "hurt while shut");
            if (boss.getEnemyState() != EnemyState.MOVE || wait[0]-- > 0) return;
            if (boss.round() == 2 && !late[0] && weights[2] == 1) {
                // Left alone too long, it has dealt with the first.
                if (boss.weightsLeft() == 1) return;
                late[0] = true;
                weights[2] = 0;
            }
            weights[boss.round()]++;
            wait[0] = 10;
            boss.onWeight(boss.position(), s.player);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState());
            helper.assertTrue(late[0], "it never forgot a weight");
            boss.discard();
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    /** It trots under a weight that cracks near it, and takes no notice of one across the floor. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void sweeperOnlyMindsWhatFallsNearIt(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-20, 126, -10));
        SweeperEntity boss = EnemyEntities.SWEEPER.get().create(s.level);
        Vec3 centre = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        java.util.List<Vec3> down = new java.util.ArrayList<>();
        boss.setArena(new SweeperEntity.Arena() {
            @Override
            public Vec3 centre() {
                return centre;
            }

            @Override
            public double radius(int round) {
                return 12;
            }

            @Override
            public java.util.List<Vec3> comingDown() {
                return down;
            }
        });
        boss.moveTo(centre.x, centre.y, centre.z, 0, 0);
        boss.prepare(1, 1);
        s.level.addFreshEntity(boss);
        // The player stays where it is, so walking after them moves it nowhere.
        s.player.teleportTo(centre.x, centre.y, centre.z + 2.5);
        Vec3 far = centre.add(-11, 0, 0), near = centre.add(5, 0, 0);
        int[] step = {0}, since = {0};
        helper.onEachTick(() -> {
            s.player.setHealth(s.player.getMaxHealth());
            s.player.teleportTo(centre.x, centre.y, centre.z + 2.5);
            if (boss.getEnemyState() != EnemyState.MOVE && step[0] == 0) return;
            since[0]++;
            if (step[0] == 0) {
                down.add(far);
                step[0] = 1;
                since[0] = 0;
            } else if (step[0] == 1 && since[0] == 30) {
                s.check(boss.position().distanceTo(far) > 8, "it ran right across the floor to a weight");
                down.clear();
                down.add(near);
                step[0] = 2;
                since[0] = 0;
            } else if (step[0] == 2 && boss.position().distanceTo(near) < 0.6) {
                s.check(since[0] <= 90, "it took " + since[0] + " ticks to a weight five blocks off");
                step[0] = 3;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(step[0] == 3, "step " + step[0] + ", " + boss.getEnemyState() + " at " + boss.position().subtract(centre));
            boss.discard();
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    /** One handle, one behind it, then two that have to be pulled in a row, all from a drawer's height. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 1600)
    public static void stackerComesDownByItsHandles(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-20, 94, -10));
        // Higher than a stage clears: the handles and the player are at a drawer's height, and the arena's own rock there stops the hook.
        for (BlockPos at : BlockPos.betweenClosed(s.base.offset(-16, 1, -10), s.base.offset(16, 20, 22))) {
            if (!s.level.getBlockState(at).isAir()) s.level.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        }
        StackerEntity boss = EnemyEntities.STACKER.get().create(s.level);
        Vec3 centre = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        boss.moveTo(centre.x, centre.y, centre.z, 0, 0);
        boss.prepare(1, 1);
        s.level.addFreshEntity(boss);
        int[] fired = {-100}, height = new int[4];
        boolean[] seen = new boolean[4];
        // Up where a wall drawer would have them: from the floor its handles don't show.
        Vec3[] stand = {centre.add(0, StackerEntity.DRAWER_TOP, -9)};
        helper.onEachTick(() -> {
            s.player.setHealth(s.player.getMaxHealth());
            // The stage is smaller than the fight: whatever pushes the player, they stay where they fire from.
            if (stand[0] != null) s.player.setPos(stand[0]);
            s.player.setDeltaMovement(Vec3.ZERO);
            s.ride();
            if (boss.isFreed()) return;
            if (boss.isDown()) {
                seen[boss.round()] = true;
                s.hit(boss, 1000);
                return;
            }
            float before = boss.getHealth();
            if (helper.getTick() % 20 == 0) s.hit(boss, 50);
            s.check(boss.getHealth() == before, "hurt on its stack");
            int now = (int) helper.getTick();
            if (now - fired[0] == 26) ItemModule.HOOKSHOT.get().release(s.player, s.player.getMainHandItem(), true, 20);
            if (now - fired[0] < 32 || boss.handles().isEmpty()) return;
            height[boss.round()] = Math.max(height[boss.round()], (int) Math.round(boss.getY() - centre.y));
            HandleEntity handle = boss.handles().getFirst();
            Vec3 at = handle.aimPoint().add(handle.aimPoint().subtract(centre).multiply(1, 0, 1).normalize().scale(4));
            stand[0] = new Vec3(at.x, centre.y + StackerEntity.DRAWER_TOP, at.z);
            s.player.setPos(stand[0]);
            s.fire(handle.aimPoint());
            fired[0] = now;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState() + ", " + boss.handles().size() + " handles, at " + boss.position().subtract(centre));
            helper.assertTrue(seen[1] && seen[2] && seen[3], "it skipped a round");
            helper.assertTrue(height[1] > height[2] && height[2] > height[3], "the stack gets no lower: " + java.util.Arrays.toString(height));
            boss.discard();
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }
}
