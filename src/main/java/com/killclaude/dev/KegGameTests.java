package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.keg.KegEntity;
import com.killclaude.combat.keg.KegTuning;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.thrown.ThrownModule;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.combat.weapon.KitTuning;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.CatherineWheelEntity;
import com.killclaude.enemy.boss.PartyPopperEntity;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Powder kegs, and the bosses that only they open. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class KegGameTests {
    private KegGameTests() {}

    private static final String BATCH = "kegs";

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aBladeOpensThePopper(GameTestHelper helper) {
        opens(helper, new BlockPos(-20, 78, -10), 2, s -> {
            // What a swing of the sword does: everything in its cone is hit.
            List<LivingEntity> reached = KitTargeting.cone(s.player, KitTuning.BLADE_LIGHT_RANGE, KitTuning.BLADE_LIGHT_ARC);
            reached.forEach(target -> s.hit(target, 5));
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aRevolverOpensThePopper(GameTestHelper helper) {
        opens(helper, new BlockPos(-20, 94, -10), 6, s -> {
            s.player.setItemInHand(InteractionHand.MAIN_HAND, StartingSet.REVOLVER.startingItems().getFirst());
            ArtificeBridge.readyForTest(s.player);
            s.check(ArtificeBridge.fireForTest(s.player, s.player.getLookAngle()), "it did not fire");
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aWandOpensThePopper(GameTestHelper helper) {
        opens(helper, new BlockPos(-20, 110, -10), 6, s -> {
            s.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SpellModule.SPARK_WAND.get()));
            SpellModule.SPARK_WAND.get().press(s.player, s.player.getMainHandItem(), false);
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aChakramOpensThePopper(GameTestHelper helper) {
        opens(helper, new BlockPos(-20, 126, -10), 6, s -> {
            s.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ThrownModule.CHAKRAM.get()));
            ThrownModule.CHAKRAM.get().press(s.player, s.player.getMainHandItem(), false);
        });
    }

    /** A keg beside the boss, hit with the real weapon from {code away} blocks, brings it down. The weapon itself does nothing to it. */
    private static void opens(GameTestHelper helper, BlockPos base, double away, Consumer<Stage> attack) {
        Stage s = new Stage(helper, base);
        s.cannotDie();
        PartyPopperEntity boss = popper(s);
        KegEntity[] keg = {null};
        boolean[] done = {false};
        helper.onEachTick(() -> {
            s.tick();
            s.player.setHealth(s.player.getMaxHealth());
            if (boss.isDown() || boss.getEnemyState() == EnemyState.SPAWNING) return;
            if (keg[0] == null) {
                keg[0] = KegEntity.drop(s.level, boss.position().add(0, 0, -2.2));
            } else if (!done[0] && keg[0].tickCount > 3) {
                done[0] = true;
                Vec3 at = keg[0].position().add(0, 0, -away);
                s.player.teleportTo(at.x, at.y, at.z);
                s.player.lookAt(EntityAnchorArgument.Anchor.EYES, keg[0].getBoundingBox().getCenter());
                attack.accept(s);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isDown(), "it stays shut: " + boss.getEnemyState() + ", keg lit " + (keg[0] != null && keg[0].isLit()) + ", gone " + (keg[0] != null && keg[0].isRemoved()));
            helper.assertTrue(boss.getHealth() >= boss.getMaxHealth() - KegTuning.DAMAGE * 1.01, "hurt by more than the keg");
            finish(s, boss);
        });
    }

    /** A blow from ten blocks off, a little to the side, still gets a keg to it. The same blow away from it doesn't. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aKegIsSentToThePopperFromFar(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-20, 142, -10));
        s.cannotDie();
        PartyPopperEntity boss = popper(s);
        KegEntity[] keg = {null};
        boolean[] turned = {false};
        helper.onEachTick(() -> {
            s.tick();
            s.player.setHealth(s.player.getMaxHealth());
            if (boss.isDown() || boss.getEnemyState() == EnemyState.SPAWNING || keg[0] != null && !keg[0].isRemoved()) return;
            Vec3 stand = Vec3.atBottomCenterOf(s.base.offset(0, 1, 1));
            boss.setPos(stand.x, stand.y, stand.z + 11);
            keg[0] = KegEntity.drop(s.level, stand.add(0, 0, 1.5));
            s.player.teleportTo(stand.x, stand.y, stand.z);
            s.player.setYRot(turned[0] ? 25 : 180);
            s.player.setXRot(0);
            s.hit(keg[0], 5);
            turned[0] = true;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isDown(), "the keg never got there: " + (keg[0] == null ? null : keg[0].position().subtract(boss.position())));
            finish(s, boss);
        });
    }

    /** In the room with the paper store: a blow from behind, a good way off to the side, still takes it to the wall. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aKegFliesToThePaperWall(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 142, -10));
        Vec3 wall = Vec3.atBottomCenterOf(s.base.offset(0, 1, 15));
        KegEntity keg = KegEntity.drop(s.level, wall.add(0, 0, -12.5));
        keg.meantFor(List.of(wall));
        Vec3[] burst = {null};
        keg.onBurst((at, by) -> burst[0] = at);
        s.player.teleportTo(keg.getX(), keg.getY(), keg.getZ() - 1.5);
        s.player.setYRot(30);
        s.player.setXRot(0);
        helper.onEachTick(s::tick);
        helper.runAtTickTime(5, () -> s.hit(keg, 1));
        helper.succeedWhen(() -> {
            helper.assertTrue(burst[0] != null, "it has not burst");
            helper.assertTrue(burst[0].distanceTo(wall) < 3.5, "it burst " + burst[0].distanceTo(wall) + " blocks from the wall");
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    /** Batted at an enemy it stops there, and goes off where it was sent. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void aBattedKegStopsAtAnEnemy(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 110, -10));
        LivingEntity token = TestKit.token(s.level, Vec3.atBottomCenterOf(s.base.offset(0, 1, 7)));
        KegEntity keg = KegEntity.drop(s.level, Vec3.atBottomCenterOf(s.base.offset(0, 1, 2)));
        Vec3 aim = keg.position();
        helper.runAtTickTime(5, () -> {
            s.player.lookAt(EntityAnchorArgument.Anchor.EYES, keg.getBoundingBox().getCenter());
            s.hit(keg, 1);
        });
        keg.onBurst((at, by) -> s.check(at.z - aim.z > 2.5 && at.z - aim.z < 5.5, "it burst " + (at.z - aim.z) + " blocks from where it stood"));
        helper.succeedWhen(() -> {
            helper.assertTrue(!token.isAlive(), "the Token lives");
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    /** One lights the next, whoever began it. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void kegsSetEachOtherOff(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 78, -10));
        Vec3 from = Vec3.atBottomCenterOf(s.base.offset(0, 1, 2));
        List<KegEntity> row = java.util.stream.IntStream.range(0, 4).mapToObj(i -> KegEntity.drop(s.level, from.add(0, 0, i * 3))).toList();
        LivingEntity token = TestKit.token(s.level, from.add(1.5, 0, 9));
        helper.runAtTickTime(5, () -> {
            s.hit(row.getFirst(), 1);
            s.check(row.getFirst().isLit() && !row.get(1).isLit(), "a hit lights the one it hits");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(row.stream().allMatch(KegEntity::isRemoved), "some are left");
            helper.assertTrue(!token.isAlive(), "the last one spared the Token beside it");
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    /** One keg, then two close together, then a dud of its own: and no round goes any other way. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 2400)
    public static void thePopperIsBeatenInThreeRounds(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 94, -10));
        s.cannotDie();
        PartyPopperEntity boss = popper(s);
        int[] kegs = new int[4];
        KegEntity[] live = {null};
        helper.onEachTick(() -> {
            s.tick();
            s.player.setHealth(s.player.getMaxHealth());
            Vec3 stand = Vec3.atBottomCenterOf(s.base.offset(0, 1, 0));
            s.player.teleportTo(stand.x, stand.y, stand.z);
            EnemyState state = boss.getEnemyState();
            if (boss.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING) return;
            int round = boss.round();
            if (boss.isDown()) {
                s.check(kegs[round] == (round == 2 ? 2 : 1), "round " + round + " opened after " + kegs[round] + " kegs");
                s.hit(boss, 1000);
                return;
            }
            float before = boss.getHealth();
            s.hit(boss, 50);
            s.check(boss.getHealth() == before, "hurt while shut");
            if (live[0] != null && !live[0].isRemoved()) {
                // Nor can it walk off while the fuse burns.
                if (round == 3 && live[0].isLit()) boss.setPos(live[0].getX() + 2, boss.getY(), live[0].getZ());
                return;
            }
            if (round < 3) {
                if (kegs[round] == 1) s.check(boss.isCracked(), "one keg left no mark in round " + round);
                live[0] = KegEntity.drop(s.level, boss.position().add(1.5, 0, 0));
            } else {
                live[0] = s.level.getEntitiesOfClass(KegEntity.class, boss.getBoundingBox().inflate(24, 4, 24)).stream().findFirst().orElse(null);
                if (live[0] == null) return;
                // The test's player can't carry it over, so the boss comes to it.
                boss.setPos(live[0].getX() + 2, boss.getY(), live[0].getZ());
            }
            kegs[round]++;
            live[0].light(s.player, Vec3.ZERO);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(boss.isFreed(), "round " + boss.round() + ", " + boss.getEnemyState() + ", kegs " + java.util.Arrays.toString(kegs) + ", removed " + boss.getRemovalReason());
            finish(s, boss);
        });
    }

    /** The wheel never waits: a keg beside its track, lit as long before it comes as the fuse burns, stops it in every round. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 3000)
    public static void theWheelIsBeatenByTiming(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 126, -10));
        s.cannotDie();
        Vec3 centre = Vec3.atBottomCenterOf(s.base.offset(0, 1, 6));
        CatherineWheelEntity wheel = EnemyEntities.CATHERINE_WHEEL.get().create(s.level);
        double r = 8;
        wheel.moveTo(centre.x, centre.y, centre.z + r, 90, 0);
        wheel.prepare(1, 1);
        wheel.setArena(new CatherineWheelEntity.Arena(centre, r, List.of()));
        s.level.addFreshEntity(wheel);
        int[] kegs = new int[4];
        KegEntity[] live = {null};
        Vec3[] was = {wheel.position()};
        helper.onEachTick(() -> {
            s.tick();
            s.player.setHealth(s.player.getMaxHealth());
            s.player.teleportTo(centre.x, centre.y, centre.z);
            Vec3 step = wheel.position().subtract(was[0]);
            was[0] = wheel.position();
            EnemyState state = wheel.getEnemyState();
            if (wheel.isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING) return;
            if (wheel.isDown()) {
                s.check(kegs[wheel.round()] > 0, "round " + wheel.round() + " opened by itself");
                s.hit(wheel, 1000);
                return;
            }
            if (live[0] == null || live[0].isRemoved()) {
                live[0] = KegEntity.drop(s.level, centre.add(4.6, 0, 0));
            }
            if (live[0].isLit() || state != EnemyState.MOVE) return;
            // Where it will be when the fuse has burnt down, as a player would guess it from its speed.
            double a = Math.atan2(was[0].z - centre.z, was[0].x - centre.x), turn = Math.atan2(step.z * Math.cos(a) - step.x * Math.sin(a), r) * KegTuning.FUSE;
            if (Math.abs(Math.IEEEremainder(a + turn, Math.PI * 2)) > 0.2) return;
            kegs[wheel.round()]++;
            live[0].light(s.player, Vec3.ZERO);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(wheel.isFreed(), "round " + wheel.round() + ", " + wheel.getEnemyState() + ", kegs " + java.util.Arrays.toString(kegs) + ", removed " + wheel.getRemovalReason());
            KillClaude.LOGGER.info("[kegs] the wheel took {} kegs by round", java.util.Arrays.toString(kegs));
            s.level.getEntitiesOfClass(KegEntity.class, wheel.getBoundingBox().inflate(24, 4, 24)).forEach(KegEntity::discard);
            wheel.discard();
            s.player.getServer().getPlayerList().remove(s.player);
        });
    }

    private static PartyPopperEntity popper(Stage s) {
        PartyPopperEntity boss = EnemyEntities.PARTY_POPPER.get().create(s.level);
        Vec3 at = Vec3.atBottomCenterOf(s.base.offset(0, 1, 9));
        boss.moveTo(at.x, at.y, at.z, 180, 0);
        boss.prepare(1, 1);
        s.level.addFreshEntity(boss);
        return boss;
    }

    private static void finish(Stage s, PartyPopperEntity boss) {
        s.level.getEntitiesOfClass(KegEntity.class, boss.getBoundingBox().inflate(24, 4, 24)).forEach(KegEntity::discard);
        boss.discard();
        s.player.getServer().getPlayerList().remove(s.player);
    }
}
