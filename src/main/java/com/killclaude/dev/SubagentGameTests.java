package com.killclaude.dev;

import static com.killclaude.dev.TestKit.arena;
import static com.killclaude.dev.TestKit.check;
import static com.killclaude.dev.TestKit.fakePlayer;
import static com.killclaude.dev.TestKit.floor;
import static com.killclaude.dev.TestKit.leave;
import static com.killclaude.dev.TestKit.token;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.items.ItemKind;
import com.killclaude.items.ItemModule;
import com.killclaude.meta.Profiles;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import com.killclaude.subagent.SubagentTuning;
import com.killclaude.subagent.Subagents;
import com.killclaude.world.ArenaSpawner;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Subagents (docs/SUBAGENTS.md). */
@GameTestHolder(KillClaude.MODID)
public final class SubagentGameTests {
    private SubagentGameTests() {}

    private static final String BATCH = "subagents";

    static ServerPlayer owner(GameTestHelper helper, BlockPos base) {
        ServerPlayer player = fakePlayer(helper.getLevel());
        put(player, arena(helper), base, 0);
        player.hasChangedDimension();
        return player;
    }

    static void put(ServerPlayer player, ServerLevel level, BlockPos base, double z) {
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5 + z, Set.of(), 0f, 0f);
        player.setOnGround(true);
    }

    /** It keeps up with its owner, no attack of theirs can hit it, and it goes when they go. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 140)
    public static void subagentFollows(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 78, -10));
        ServerPlayer player = owner(helper, base);
        Subagents.call(player, SubagentKind.PARRY, SubagentSkin.MOSS);
        SubagentEntity pet = Subagents.body(player);
        check(helper, pet != null && pet.kind() == SubagentKind.PARRY && pet.skin() == SubagentSkin.MOSS, "called one and got " + pet);
        check(helper, !KitTargeting.isValidTarget(player, pet), "a Subagent is a valid target");
        double[] farthest = {0};
        helper.onEachTick(() -> {
            player.setOnGround(true);
            farthest[0] = Math.max(farthest[0], pet.distanceTo(player));
        });
        helper.runAtTickTime(5, () -> put(player, level, base, 12));
        helper.runAtTickTime(70, () -> {
            check(helper, !pet.isRemoved() && pet.distanceTo(player) < 6 && farthest[0] > 8, "still " + pet.distanceTo(player) + " away, was " + farthest[0]);
            // The next one takes its place.
            Subagents.call(player, SubagentKind.FORK, SubagentSkin.CLAY);
            check(helper, pet.isRemoved(), "two at once");
            leave(player);
        });
        helper.runAtTickTime(75, () -> {
            check(helper, level.getEntitiesOfClass(SubagentEntity.class, new AABB(base).inflate(24, 4, 24)).isEmpty(), "it outlived its owner");
            helper.succeed();
        });
    }

    /** A Token that stands still and takes a lot. */
    static LivingEntity sturdy(ServerLevel level, BlockPos base, int away) {
        LivingEntity target = token(level, Vec3.atBottomCenterOf(base.offset(0, 1, away)));
        target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500);
        target.setHealth(500);
        return target;
    }

    static int[] hits(ServerPlayer player, LivingEntity target) {
        int[] hits = {0};
        Combat.api().registerTrigger(TriggerType.ON_HIT, ctx -> {
            if (ctx.owner() == player && ctx.other() == target) hits[0]++;
        });
        return hits;
    }

    static void aim(ServerPlayer player, LivingEntity target) {
        player.setOnGround(true);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
    }

    /** One F, at a Token that stands still: what it takes off it in all, and that the hits are its owner's. */
    static void strength(GameTestHelper helper, SubagentKind kind, int away, int after, double least, double most) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 94, -10));
        ServerPlayer player = owner(helper, base);
        // A few lucky hits would change the number.
        Combat.api().stats(player).setModifier(KcIds.id("test_no_crit"), Stat.CRIT_CHANCE, StatSheet.Op.MULTIPLY, 0);
        LivingEntity target = sturdy(level, base, away);
        int[] hits = hits(player, target);
        Subagents.call(player, kind, SubagentSkin.GOLD);
        helper.onEachTick(() -> aim(player, target));
        helper.runAtTickTime(30, () -> {
            check(helper, target.getHealth() == 500, kind + " began by itself");
            check(helper, Subagents.use(player) && Subagents.waits(player) > 0, "F did nothing");
        });
        helper.runAtTickTime(30 + after, () -> {
            double dealt = 500 - target.getHealth();
            KillClaude.LOGGER.info("[subagents] {}: {} in {} hits by its owner", kind, dealt, hits[0]);
            check(helper, dealt > least && dealt < most, kind + " did " + dealt);
            check(helper, hits[0] > 0, "no hit counted as its owner's");
            target.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** Whoever had one along finds it at their side when they come back, in its paint. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_ranch", timeoutTicks = 60)
    public static void subagentComesBack(GameTestHelper helper) {
        arena(helper);
        ServerPlayer player = owner(helper, floor(helper, new BlockPos(-16, 94, -10)));
        Herd.One one = new Herd.One(SubagentKind.ROCKET, SubagentSkin.SAND);
        Ranch.back(player);
        check(helper, Subagents.body(player) == null, "one comes along that nobody owns");
        Herd.give(player.getUUID(), SubagentKind.ROCKET, SubagentSkin.SAND);
        Herd.givePaint(player.getUUID(), SubagentSkin.MAGMA);
        Herd.take(player, one.key());
        Ranch.paint(player, Profiles.get(player, Herd.PART).get(one.key()), SubagentSkin.GOLD);
        Ranch.paint(player, Profiles.get(player, Herd.PART).get(one.key()), SubagentSkin.MAGMA);
        Ranch.back(player);
        SubagentEntity body = Subagents.body(player);
        check(helper, body != null && body.kind() == SubagentKind.ROCKET && body.skin() == SubagentSkin.MAGMA, "back is " + (body == null ? null : body.kind() + " in " + body.skin()));
        Ranch.home(player);
        check(helper, Subagents.body(player) == null && Profiles.get(player, Herd.PART).with().isEmpty() && Profiles.get(player, Herd.PART).has(SubagentKind.ROCKET, SubagentSkin.SAND), "it did not stay at home");
        leave(player);
        helper.succeed();
    }
}
