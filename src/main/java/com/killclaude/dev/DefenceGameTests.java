package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.enemy.EnemyProjectileEntity;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.items.ItemTuning;
import com.killclaude.items.Passive;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The accessories that answer a hit ({@code items/Defences}). A new player can't be hurt for its first 60 ticks. */
@GameTestHolder(KillClaude.MODID)
public final class DefenceGameTests {
    private DefenceGameTests() {}

    private static final BlockPos AT = new BlockPos(16, 102, -10);

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "defence_shrink", timeoutTicks = 260)
    public static void firewallAndBackoff(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        helper.runAtTickTime(70, () -> {
            s.give(Passive.FIREWALL_BRACELET, 1);
            s.tick();
            EnemyProjectileEntity shot = shot(s, new Vec3(0, 5, 10));
            s.near(Combat.api().damage(DamageEvent.of(null, s.player, KcIds.id("test"), DamageEvent.Kind.RANGED, 2).direct(shot).noCrit()).amount(), 1.7, "a shot with the bracelet");
            s.near(s.hurt(2), 2, "a blow with the bracelet");
            shot.discard();
            s.player.getInventory().clearContent();
        });
        // Long enough to forget the hits above.
        helper.runAtTickTime(160, () -> {
            s.player.setHealth(20);
            s.give(Passive.BACKOFF_ANKLET, 1);
            s.tick();
            for (int i = 0; i < 6; i++) s.near(s.hurt(2), 2 * Math.pow(0.92, Math.min(i, ItemTuning.BACKOFF_HITS)), "hit " + i + " in a row");
        });
        helper.runAtTickTime(160 + ItemTuning.BACKOFF_MEMORY_TICKS + 5, () -> {
            s.near(s.hurt(2), 2, "a hit after a rest");
            s.done();
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "defence_breaker", timeoutTicks = 340)
    public static void circuitBreakerTrips(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        LivingEntity[] token = new LivingEntity[1];
        EnemyProjectileEntity[] shot = new EnemyProjectileEntity[1];
        Vec3[] from = new Vec3[1];
        helper.runAtTickTime(70, () -> {
            s.give(Passive.CIRCUIT_BREAKER, 1);
            s.tick();
            token[0] = s.enemy(KcIds.TOKEN, new Vec3(0, 1, 2));
            ((Mob) token[0]).setNoAi(false);
            from[0] = token[0].position();
            shot[0] = shot(s, new Vec3(3, 2, 0));
            s.near(s.hurt(2), 2, "it takes nothing off the hit");
        });
        helper.runAtTickTime(73, () -> {
            s.check(shot[0].isRemoved(), "the shot is still there");
            s.check(token[0].getZ() > from[0].z + 1, "the Token was not thrown: " + token[0].position().subtract(from[0]));
            token[0].discard();
            shot[0] = shot(s, new Vec3(3, 2, 0));
            s.hurt(1);
        });
        helper.runAtTickTime(76, () -> {
            s.check(!shot[0].isRemoved(), "it tripped again straight away");
            shot[0].discard();
        });
        helper.runAtTickTime(70 + ItemTuning.BREAKER_COOLDOWN + 5, () -> {
            shot[0] = shot(s, new Vec3(3, 2, 0));
            s.hurt(1);
        });
        helper.runAtTickTime(70 + ItemTuning.BREAKER_COOLDOWN + 8, () -> {
            s.check(shot[0].isRemoved(), "not ready again after its time");
            s.done();
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "defence_failover", timeoutTicks = 340)
    public static void failoverTakesOver(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        helper.runAtTickTime(70, () -> {
            s.player.getFoodData().setFoodLevel(10);
            s.give(Passive.FAILOVER_NECKLACE, 1);
            s.tick();
            s.hurt(10);
            s.near(s.player.getHealth(), 10, "a hit that leaves enough");
            s.near(s.player.getAbsorptionAmount(), 0, "no shield yet");
            s.hurt(5);
            s.near(s.player.getHealth(), 10, "the shield takes the hit that would leave too little");
            s.near(s.player.getAbsorptionAmount(), ItemTuning.FAILOVER_HP - 5, "what is left of it");
            s.hurt(5);
            s.near(s.player.getHealth(), 8, "past the shield it hurts");
        });
        helper.runAtTickTime(74, () -> {
            s.hurt(4);
            s.near(s.player.getHealth(), 4, "only once");
            Combat.api().fireTrigger(new TriggerContext(TriggerType.ON_ROOM_CLEAR, s.player, null, null, 1, 0));
            s.hurt(2);
            s.near(s.player.getHealth(), 4, "ready again after a room");
            s.near(s.player.getAbsorptionAmount(), ItemTuning.FAILOVER_HP - 2, "a new shield");
        });
        helper.runAtTickTime(74 + ItemTuning.FAILOVER_TICKS + 3, () -> {
            s.near(s.player.getAbsorptionAmount(), 0, "it runs out");
            Combat.api().fireTrigger(new TriggerContext(TriggerType.ON_ROOM_CLEAR, s.player, null, null, 1, 0));
            s.hurt(1);
            s.player.getInventory().clearContent();
            s.tick();
            s.near(s.player.getAbsorptionAmount(), 0, "gone with the necklace");
            s.done();
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "defence_common", timeoutTicks = 360)
    public static void roundingAndGrace(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        helper.onEachTick(s::tick);
        helper.runAtTickTime(70, () -> {
            s.give(Passive.ROUNDING_RING, 1);
            s.tick();
            s.near(s.hurt(2), 1.5, "a hit with the ring");
            s.near(s.hurt(0.7), 0.5, "a small hit keeps the least");
            s.near(s.hurt(0.3), 0.3, "a tiny one is left alone");
            s.player.getInventory().clearContent();
            s.give(Passive.GRACE_PERIOD, 1);
            s.tick();
            s.near(s.hurt(2), 2, "straight after a hit");
        });
        helper.runAtTickTime(70 + ItemTuning.GRACE_TICKS + 3, () -> {
            s.near(s.hurt(2), 1.4, "after a rest");
            s.near(s.hurt(2), 2, "and only the first");
            s.done();
        });
    }

    /** One falls, the hurt one beside it falls to that, and the one behind, out of the first one's reach, is hit by the second. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "lot3_cascade", timeoutTicks = 100)
    public static void cascadeRunsThroughACrowd(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        s.sheetNoCrit();
        helper.onEachTick(s::tick);
        LivingEntity[] row = new LivingEntity[4];
        helper.runAtTickTime(5, () -> {
            s.give(Passive.CASCADING_FAILURE, 1);
            s.tick();
            for (int i = 0; i < 3; i++) row[i] = s.enemy(KcIds.TOKEN, new Vec3(0, 1, 2 + i * 3.5));
            row[3] = s.enemy(KcIds.TOKEN, new Vec3(0, 1, 16.5));
            row[1].setHealth(1);
            s.hit(row[0], 1000);
        });
        helper.runAtTickTime(30, () -> {
            double each = row[2].getMaxHealth() * ItemTuning.CASCADE_SHARE;
            s.check(!row[1].isAlive(), "the hurt one beside it still stands");
            s.near(row[2].getHealth(), row[2].getMaxHealth() - each, "the third was hit once, by the second");
            s.near(row[3].getHealth(), row[3].getMaxHealth(), "the far one is out of it");
            row[2].discard();
            row[3].discard();
            s.done();
        });
    }

    private static EnemyProjectileEntity shot(Stage s, Vec3 offset) {
        Vec3 at = Vec3.atBottomCenterOf(s.base).add(offset);
        return EnemyProjectiles.spawn(s.level, null, at, new Vec3(0, 1, 0), 6, ProjectileColor.ORANGE, 2, KcIds.id("test"), 200);
    }
}
