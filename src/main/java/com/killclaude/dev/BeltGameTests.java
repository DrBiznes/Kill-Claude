package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.combat.belt.BeltBlock;
import com.killclaude.combat.belt.BeltSwitchEntity;
import com.killclaude.combat.belt.BeltTuning;
import com.killclaude.combat.belt.Belts;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.thrown.ThrownModule;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.combat.weapon.KitTuning;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.BitBucketEntity;
import com.killclaude.enemy.boss.CoreDumperEntity;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Moving belts, the switch that turns them, and the boss that only a press opens. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class BeltGameTests {
    private BeltGameTests() {}

    private static final String BATCH = "belts";

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aBladeHitsTheSwitch(GameTestHelper helper) {
        turns(helper, new BlockPos(-20, 78, -10), 2, s -> KitTargeting.cone(s.player, KitTuning.BLADE_LIGHT_RANGE, KitTuning.BLADE_LIGHT_ARC).forEach(target -> s.hit(target, 5)));
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aRevolverHitsTheSwitch(GameTestHelper helper) {
        turns(helper, new BlockPos(-20, 94, -10), 8, s -> {
            s.player.setItemInHand(InteractionHand.MAIN_HAND, StartingSet.REVOLVER.startingItems().getFirst());
            ArtificeBridge.readyForTest(s.player);
            s.check(ArtificeBridge.fireForTest(s.player, s.player.getLookAngle()), "it did not fire");
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aWandHitsTheSwitch(GameTestHelper helper) {
        turns(helper, new BlockPos(-20, 110, -10), 8, s -> {
            s.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SpellModule.SPARK_WAND.get()));
            SpellModule.SPARK_WAND.get().press(s.player, s.player.getMainHandItem(), false);
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aChakramHitsTheSwitch(GameTestHelper helper) {
        turns(helper, new BlockPos(-20, 126, -10), 8, s -> {
            s.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ThrownModule.CHAKRAM.get()));
            ThrownModule.CHAKRAM.get().press(s.player, s.player.getMainHandItem(), false);
        });
    }

    /** One hit with the real weapon from {@code away} blocks turns it, and turns it once. */
    private static void turns(GameTestHelper helper, BlockPos base, double away, Consumer<Stage> attack) {
        Stage s = new Stage(helper, base);
        Vec3 at = Vec3.atBottomCenterOf(base.offset(0, 2, 10));
        s.level.setBlockAndUpdate(base.offset(0, 1, 10), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        BeltSwitchEntity target = BeltSwitchEntity.put(s.level, at, by -> s.check(by == s.player, "hit by somebody else"));
        helper.onEachTick(s::tick);
        helper.runAtTickTime(8, () -> {
            s.player.teleportTo(at.x, at.y - 1, at.z - away);
            s.player.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
            attack.accept(s);
        });
        helper.runAtTickTime(60, () -> {
            s.check(target.turns() == 1, "it turned " + target.turns() + " times");
            s.check(target.isAlive() && target.position().distanceTo(at) < 0.01, "it did not stay where it was");
            target.discard();
            s.player.getServer().getPlayerList().remove(s.player);
            helper.succeed();
        });
    }

    /** Enemies and dropped things go along at the speed that is drawn on the belt. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aBeltCarriesWhatStandsOnIt(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 78, -10));
        belt(s, -5, 5, 0, 17, Direction.SOUTH);
        s.player.teleportTo(s.base.getX() + 6.5, s.base.getY() + 1, s.base.getZ() - 4.5);
        // Nobody to walk to.
        s.player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        var token = TestKit.token(s.level, Vec3.atBottomCenterOf(s.base.offset(-2, 1, 2)));
        if (token instanceof net.minecraft.world.entity.Mob mob) mob.setNoAi(false);
        // Other tests' players stand about, and it would walk to them.
        token.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
        ItemEntity item = new ItemEntity(s.level, s.base.getX() + 2.5, s.base.getY() + 1, s.base.getZ() + 2.5, new ItemStack(Items.STICK), 0, 0, 0);
        s.level.addFreshEntity(item);
        double[] from = new double[2];
        helper.runAtTickTime(20, () -> {
            from[0] = token.getZ();
            from[1] = item.getZ();
        });
        helper.runAtTickTime(60, () -> {
            double enemy = (token.getZ() - from[0]) / 40, thing = (item.getZ() - from[1]) / 40;
            KillClaude.LOGGER.info("[belts] an enemy goes {} a tick, an item {}, the belt {}", enemy, thing, BeltTuning.SPEED);
            s.check(thing > BeltTuning.SPEED * 0.7, "an item goes " + thing);
            s.check(enemy > BeltTuning.SPEED * 0.4, "an enemy goes " + enemy);
            item.discard();
            token.discard();
            s.player.getServer().getPlayerList().remove(s.player);
            helper.succeed();
        });
    }

    /** It drives to where you stood and parks. A belt takes it from there to the press, three times, and nothing else hurts it. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 3000)
    public static void theDumperIsBeatenByThePress(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 126, -10));
        s.cannotDie();
        CoreDumperEntity boss = EnemyEntities.CORE_DUMPER.get().create(s.level);
        Vec3 at = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        boss.moveTo(at.x, at.y, at.z, 180, 0);
        boss.prepare(1, 1);
        BlockPos b = s.base;
        int[] honks = {0}, presses = new int[4];
        boss.setArena(new CoreDumperEntity.Arena(new AABB(b.getX() - 4, b.getY() + 1, b.getZ() - 3, b.getX() + 5, b.getY() + 1, b.getZ() + 17), () -> {
            honks[0]++;
            belt(s, -6, 6, -5, 17, Direction.NORTH);
        }));
        s.level.addFreshEntity(boss);
        AABB press = new AABB(b.getX() - 6, b.getY() + 1, b.getZ() + 13, b.getX() + 7, b.getY() + 3, b.getZ() + 18);
        Vec3 stand = Vec3.atBottomCenterOf(b.offset(0, 1, 4));
        helper.onEachTick(() -> {
            s.tick();
            s.player.setHealth(s.player.getMaxHealth());
            s.player.teleportTo(stand.x, stand.y, stand.z);
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING) return;
            if (boss.isDown()) {
                s.check(presses[boss.round()] > 0, "round " + boss.round() + " opened by itself");
                s.hit(boss, 1000);
                return;
            }
            float before = boss.getHealth();
            s.hit(boss, 50);
            s.check(boss.getHealth() == before, "hurt while shut");
            if (state != EnemyState.RECOVER) return;
            // What a hit on the switch does.
            if (s.level.getBlockState(b).getValue(BeltBlock.FACING) == Direction.NORTH) belt(s, -6, 6, -5, 17, Direction.SOUTH);
            if (press.contains(boss.position().add(0, 0.1, 0))) {
                presses[boss.round()]++;
                Belts.press(s.level, press, s.player);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState() + ", presses " + java.util.Arrays.toString(presses) + ", removed " + boss.getRemovalReason());
            helper.assertTrue(honks[0] >= 4, "it honked " + honks[0] + " times");
            boss.discard();
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    /** Its horn turns the belt the way it likes. Turned round for every load, it takes one brick, then two, then two more, and nothing else hurts it. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 4000)
    public static void theBucketIsJammedByBricks(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 142, -10));
        s.cannotDie();
        BitBucketEntity boss = EnemyEntities.BIT_BUCKET.get().create(s.level);
        Vec3 at = Vec3.atBottomCenterOf(s.base.offset(0, 1, 0));
        boss.moveTo(at.x, at.y, at.z, 0, 0);
        boss.prepare(1, 1);
        boolean[] inward = {false};
        int[] horns = {0}, turns = new int[4];
        BitBucketEntity.Horn turn = in -> {
            inward[0] = in;
            belt(s, -2, 2, 3, 16, in ? Direction.NORTH : Direction.SOUTH);
        };
        boss.setArena(new BitBucketEntity.Arena(at, List.of(at.add(0, 0, 11)), in -> {
            horns[0]++;
            turn.turn(in);
        }));
        s.level.addFreshEntity(boss);
        Vec3 stand = Vec3.atBottomCenterOf(s.base.offset(5, 1, 12));
        helper.onEachTick(() -> {
            s.tick();
            s.player.setHealth(s.player.getMaxHealth());
            s.player.teleportTo(stand.x, stand.y, stand.z);
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING) return;
            if (boss.isDown()) {
                s.check(turns[boss.round()] > 0, "round " + boss.round() + " opened by itself");
                s.hit(boss, 1000);
                return;
            }
            float before = boss.getHealth();
            s.hit(boss, 50);
            s.check(boss.getHealth() == before, "hurt while shut");
            if (boss.coming() == null || inward[0] == boss.coming() || boss.tickCount % 10 != 0) return;
            turns[boss.round()]++;
            turn.turn(boss.coming());
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState() + ", turns " + java.util.Arrays.toString(turns) + ", removed " + boss.getRemovalReason());
            KillClaude.LOGGER.info("[belts] the bucket took {} turns by round and {} horns, in {} ticks", java.util.Arrays.toString(turns), horns[0], boss.tickCount);
            boss.discard();
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    private static void belt(Stage s, int x0, int x1, int z0, int z1, Direction way) {
        BlockState state = Belts.BELT.get().defaultBlockState().setValue(BeltBlock.FACING, way);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) s.level.setBlock(s.base.offset(x, 0, z), state, 3);
    }
}
