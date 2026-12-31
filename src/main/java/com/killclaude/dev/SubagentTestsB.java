package com.killclaude.dev;

import static com.killclaude.dev.SubagentGameTests.aim;
import static com.killclaude.dev.SubagentGameTests.hits;
import static com.killclaude.dev.SubagentGameTests.owner;
import static com.killclaude.dev.SubagentGameTests.sturdy;
import static com.killclaude.dev.TestKit.arena;
import static com.killclaude.dev.TestKit.check;
import static com.killclaude.dev.TestKit.floor;
import static com.killclaude.dev.TestKit.leave;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.physics.SableBridge;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import com.killclaude.subagent.Subagents;
import com.killclaude.subagent.VendingEntity;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Dragon, Black Hole, Delivery, Parry and Sprout (docs/SUBAGENTS.md §2). Lifting a ghost needs a run and is not covered. */
@GameTestHolder(KillClaude.MODID)
public final class SubagentTestsB {
    private SubagentTestsB() {}

    private static final BlockPos SPOT = new BlockPos(-16, 110, -10);

    private static ServerPlayer ready(GameTestHelper helper, BlockPos base, SubagentKind kind) {
        ServerPlayer player = owner(helper, base);
        // A few lucky hits would change the numbers.
        Combat.api().stats(player).setModifier(KcIds.id("test_no_crit"), Stat.CRIT_CHANCE, StatSheet.Op.MULTIPLY, 0);
        Subagents.call(player, kind, SubagentSkin.GOLD);
        return player;
    }

    private static void lookAtFeet(ServerPlayer player, LivingEntity target) {
        player.setOnGround(true);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, target.position());
    }

    private static void use(GameTestHelper helper, ServerPlayer player) {
        check(helper, Subagents.use(player) && Subagents.waits(player) > 0, "F did nothing");
    }

    /** The fireball rolls (a test's player doesn't, so it bursts early), bursts for 35, and gives the legs back. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "subagents_b_dragon", timeoutTicks = 200)
    public static void subagentDragon(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, SPOT);
        ServerPlayer player = ready(helper, base, SubagentKind.DRAGON);
        LivingEntity target = sturdy(level, base, 3);
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.onEachTick(() -> aim(player, target));
        helper.runAtTickTime(30, () -> use(helper, player));
        helper.runAtTickTime(45, () -> check(helper, player.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed, "no faster inside"));
        helper.runAtTickTime(100, () -> {
            double dealt = 500 - target.getHealth();
            check(helper, dealt > 34 && dealt < 36, "dragon did " + dealt);
            check(helper, player.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed, "still fast afterwards");
            target.discard();
            leave(player);
            helper.succeed();
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "subagents_b_hole", timeoutTicks = 220)
    public static void subagentBlackHole(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, SPOT);
        ServerPlayer player = ready(helper, base, SubagentKind.BLACK_HOLE);
        LivingEntity target = sturdy(level, base, 6);
        int[] hits = hits(player, target);
        helper.onEachTick(() -> lookAtFeet(player, target));
        helper.runAtTickTime(30, () -> use(helper, player));
        helper.runAtTickTime(160, () -> {
            double dealt = 500 - target.getHealth();
            check(helper, dealt > 29 && dealt < 31 && hits[0] > 0, "the hole did " + dealt + " in " + hits[0]);
            target.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** It lands on what is aimed at for 50, and after 12 seconds body and all are gone. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "subagents_b_delivery", timeoutTicks = 420)
    public static void subagentDelivery(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, SPOT);
        ServerPlayer player = ready(helper, base, SubagentKind.DELIVERY);
        LivingEntity target = sturdy(level, base, 6);
        AABB around = new AABB(base).inflate(24, 16, 24);
        UUID[] body = {null};
        helper.onEachTick(() -> lookAtFeet(player, target));
        helper.runAtTickTime(30, () -> use(helper, player));
        helper.runAtTickTime(60, () -> {
            var machines = level.getEntitiesOfClass(VendingEntity.class, around);
            check(helper, machines.size() == 1, machines.size() + " machines");
            body[0] = machines.getFirst().body();
            check(helper, body[0] != null && SableBridge.exists(level, body[0]) && SableBridge.pressesNothing(body[0]), "no body, or it presses plates");
        });
        helper.runAtTickTime(130, () -> {
            double dealt = 500 - target.getHealth();
            // The body may knock it once more on the way down.
            check(helper, dealt >= 50 && dealt <= 71, "the machine did " + dealt);
        });
        helper.runAtTickTime(360, () -> {
            check(helper, level.getEntitiesOfClass(VendingEntity.class, around).isEmpty() && !SableBridge.exists(level, body[0]), "it is still there");
            target.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** A caught hit gives back three quarters of the wait, and the next hit is sure to set items off. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "subagents_b_parry", timeoutTicks = 160)
    public static void subagentParry(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, SPOT);
        ServerPlayer player = ready(helper, base, SubagentKind.PARRY);
        LivingEntity target = sturdy(level, base, 4);
        double[] coefficient = {0};
        Combat.api().registerTrigger(TriggerType.ON_HIT, ctx -> {
            if (ctx.owner() == player && ctx.other() == target && ctx.damage() != null) coefficient[0] = ctx.damage().procCoefficient;
        });
        Runnable strike = () -> Combat.api().damage(DamageEvent.of(player, target, KcIds.id("test_strike"), DamageEvent.Kind.MELEE, 1));
        helper.runAtTickTime(30, () -> use(helper, player));
        helper.runAtTickTime(33, () -> {
            float before = player.getHealth();
            var caught = Combat.api().damage(DamageEvent.of(target, player, KcIds.id("test_blow"), DamageEvent.Kind.MELEE, 6));
            check(helper, !caught.applied() && player.getHealth() == before, "the hit got through");
            check(helper, Subagents.waits(player) < 200, "the wait is still " + Subagents.waits(player));
        });
        helper.runAtTickTime(60, () -> {
            strike.run();
            check(helper, coefficient[0] >= 100, "the next hit rolls at " + coefficient[0]);
            strike.run();
            check(helper, coefficient[0] == 1, "the one after rolls at " + coefficient[0]);
            target.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** Half a heart a second for eight seconds. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "subagents_b_sprout", timeoutTicks = 320)
    public static void subagentSprout(GameTestHelper helper) {
        arena(helper);
        BlockPos base = floor(helper, SPOT);
        ServerPlayer player = ready(helper, base, SubagentKind.SPROUT);
        helper.runAtTickTime(30, () -> {
            check(helper, Subagents.use(player) && Subagents.waits(player) == 0, "it cost something with nothing to heal");
            player.setHealth(4);
            use(helper, player);
        });
        helper.runAtTickTime(260, () -> {
            check(helper, player.getHealth() >= 12 && player.getHealth() <= 13, "healed to " + player.getHealth());
            leave(player);
            helper.succeed();
        });
    }
}
