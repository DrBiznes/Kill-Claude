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
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.subagent.ForkEntity;
import com.killclaude.subagent.SawbladeEntity;
import com.killclaude.subagent.StormCloudEntity;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import com.killclaude.subagent.Subagents;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Fork, the Rocket, the Storm, the Sawblade and the Search (docs/SUBAGENTS.md §2). */
@GameTestHolder(KillClaude.MODID)
public final class SubagentTestsA {
    private SubagentTestsA() {}

    private static final String BATCH = "subagents_a_";
    private static final BlockPos SPOT = new BlockPos(-16, 118, -10);

    /** An owner with no lucky hits, and one of this kind. */
    private static ServerPlayer with(GameTestHelper helper, BlockPos base, SubagentKind kind) {
        ServerPlayer player = owner(helper, base);
        Combat.api().stats(player).setModifier(KcIds.id("test_no_crit"), Stat.CRIT_CHANCE, StatSheet.Op.MULTIPLY, 0);
        Subagents.call(player, kind, SubagentSkin.GOLD);
        return player;
    }

    private static <T extends Entity> int count(ServerLevel level, BlockPos base, Class<T> type) {
        return level.getEntitiesOfClass(type, new AABB(base).inflate(32, 12, 32)).size();
    }

    private static void press(GameTestHelper helper, ServerPlayer player) {
        check(helper, Subagents.use(player) && Subagents.waits(player) > 0, "F did nothing");
    }

    /** One F against a Token that stands still: what it takes off it as its owner's, what is out meanwhile, and that the pet comes back. */
    private static void once(GameTestHelper helper, SubagentKind kind, Class<? extends Entity> prop, int things, int away, int during, int after, double least, double most) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, SPOT);
        ServerPlayer player = with(helper, base, kind);
        LivingEntity target = sturdy(level, base, away);
        int[] hits = hits(player, target);
        helper.onEachTick(() -> aim(player, target));
        helper.runAtTickTime(30, () -> {
            check(helper, target.getHealth() == 500, kind + " began by itself");
            press(helper, player);
        });
        helper.runAtTickTime(30 + during, () -> {
            SubagentEntity pet = Subagents.body(player);
            if (prop != null) check(helper, pet.isInvisible() && count(level, base, prop) == things, kind + ": " + count(level, base, prop) + " out, pet hidden " + pet.isInvisible());
        });
        helper.runAtTickTime(30 + after, () -> {
            double dealt = 500 - target.getHealth();
            KillClaude.LOGGER.info("[subagents] {}: {} in {} hits by its owner", kind, dealt, hits[0]);
            check(helper, dealt >= least && dealt <= most, kind + " did " + dealt);
            check(helper, hits[0] > 0, "no hit counted as its owner's");
            check(helper, !Subagents.body(player).isInvisible(), kind + " stayed hidden");
            if (prop != null) check(helper, count(level, base, prop) == 0, kind + " left something behind");
            target.discard();
            leave(player);
            helper.succeed();
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "fork", timeoutTicks = 260)
    public static void forkSwarms(GameTestHelper helper) {
        once(helper, SubagentKind.FORK, ForkEntity.class, 4, 7, 60, 200, 70, 90);
    }

    /** Twelve rockets at the one enemy there is, 8 each. A few may only splash. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "rocket", timeoutTicks = 220)
    public static void rocketBarrage(GameTestHelper helper) {
        once(helper, SubagentKind.ROCKET, null, 0, 10, 20, 140, 70, 100);
    }

    /** 30 on the way out and 30 on the way back. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "saw", timeoutTicks = 200)
    public static void sawbladeReturns(GameTestHelper helper) {
        once(helper, SubagentKind.SAWBLADE, SawbladeEntity.class, 1, 6, 14, 90, 59, 61);
    }

    /** 60 to the one aimed at, 15 to who stands by, and that one stands stunned for two seconds. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "storm", timeoutTicks = 220)
    public static void stormStrikes(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, SPOT);
        ServerPlayer player = with(helper, base, SubagentKind.STORM);
        LivingEntity target = sturdy(level, base, 8), beside = sturdy(level, base.offset(2, 0, 0), 8);
        helper.onEachTick(() -> {
            aim(player, target);
            player.setHealth(player.getMaxHealth());
        });
        helper.runAtTickTime(30, () -> press(helper, player));
        // It is awake only just before the bolt, so that it has no time to walk off.
        helper.runAtTickTime(52, () -> ((Mob) beside).setNoAi(false));
        helper.runAtTickTime(62, () -> {
            check(helper, Math.abs(500 - target.getHealth() - 60) < 1, "the bolt did " + (500 - target.getHealth()));
            check(helper, Math.abs(500 - beside.getHealth() - 15) < 1, "beside it " + (500 - beside.getHealth()));
            check(helper, ((Mob) beside).isNoAi(), "it is not stunned");
        });
        helper.runAtTickTime(110, () -> {
            check(helper, !((Mob) beside).isNoAi(), "still stunned");
            check(helper, ((Mob) target).isNoAi(), "one that was switched off already was switched on");
            check(helper, !Subagents.body(player).isInvisible() && count(level, base, StormCloudEntity.class) == 0, "it did not come back");
            target.discard();
            beside.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** Outside a run there is nothing to look for, and that costs nothing. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "search", timeoutTicks = 60)
    public static void searchNeedsARun(GameTestHelper helper) {
        ServerPlayer player = with(helper, floor(helper, SPOT), SubagentKind.SEARCH);
        helper.runAtTickTime(20, () -> {
            check(helper, Subagents.use(player) && Subagents.waits(player) == 0, "it waits after finding nothing");
            leave(player);
            helper.succeed();
        });
    }
}
