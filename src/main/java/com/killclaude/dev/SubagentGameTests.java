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

    private static ServerPlayer owner(GameTestHelper helper, BlockPos base) {
        ServerPlayer player = fakePlayer(helper.getLevel());
        put(player, arena(helper), base, 0);
        player.hasChangedDimension();
        return player;
    }

    private static void put(ServerPlayer player, ServerLevel level, BlockPos base, double z) {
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
        Subagents.call(player, SubagentKind.CARRY, SubagentSkin.MOSS);
        SubagentEntity pet = Subagents.body(player);
        check(helper, pet != null && pet.kind() == SubagentKind.CARRY && pet.skin() == SubagentSkin.MOSS, "called one and got " + pet);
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
            Subagents.call(player, SubagentKind.SCOUT, SubagentSkin.CLAY);
            check(helper, pet.isRemoved(), "two at once");
            leave(player);
        });
        helper.runAtTickTime(75, () -> {
            check(helper, level.getEntitiesOfClass(SubagentEntity.class, new AABB(base).inflate(24, 4, 24)).isEmpty(), "it outlived its owner");
            helper.succeed();
        });
    }

    /** F sends it through the room: Tokens and bread from far off come to its owner, with a few bullets. A weapon, and what somebody threw away, stay. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_fetch", timeoutTicks = 260)
    public static void fetchBrings(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 86, -10));
        ServerPlayer player = owner(helper, base);
        ItemEntity coin = lying(level, base, -2, new ItemStack(ItemModule.TOKEN_COIN.get(), 3)), bread = lying(level, base, 2, new ItemStack(Items.BREAD)),
                blade = lying(level, base, 0, new ItemStack(KitRegistry.BLADE.get())), thrown = lying(level, base, 1, new ItemStack(Items.APPLE));
        coin.setNeverPickUp();
        thrown.setThrower(player);
        Vec3 bladeAt = blade.position();
        Subagents.call(player, SubagentKind.FETCH, SubagentSkin.CLAY);
        helper.onEachTick(() -> player.setOnGround(true));
        helper.runAtTickTime(20, () -> check(helper, Subagents.use(player) && Subagents.waits(player) == SubagentTuning.FETCH_WAIT, "F did nothing"));
        helper.runAtTickTime(220, () -> {
            check(helper, coin.isRemoved() || coin.distanceTo(player) < 3, "the Tokens are " + coin.distanceTo(player) + " away");
            check(helper, bread.isRemoved() || bread.distanceTo(player) < 3, "the bread is " + bread.distanceTo(player) + " away");
            check(helper, blade.position().distanceTo(bladeAt) < 1 && thrown.distanceTo(player) > 8, "it moved what it should leave");
            int bullets = player.getInventory().items.stream().filter(stack -> ItemKind.of(stack) == ItemKind.AMMO).mapToInt(ItemStack::getCount).sum();
            check(helper, bullets == SubagentTuning.FETCH_BULLETS, "it brought " + bullets + " bullets");
            for (Entity e : List.of(coin, bread, blade, thrown)) e.discard();
            leave(player);
            helper.succeed();
        });
    }

    private static ItemEntity lying(ServerLevel level, BlockPos base, double x, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, base.getX() + 0.5 + x, base.getY() + 1, base.getZ() + 10.5, stack, 0, 0, 0);
        level.addFreshEntity(item);
        return item;
    }

    /**
     * 2.0, the Scout as equipment (docs/SUBAGENTS.md §2 and §3): it flies beside its owner and does nothing by itself. F is its burst, at what
     * the crosshair is on, 60 in all and counted as its owner's. Then it waits, and F is still its key, so that nothing swaps hands.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_burst", timeoutTicks = 200)
    public static void scoutBursts(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 94, -10));
        ServerPlayer player = owner(helper, base);
        Combat.api().stats(player).setModifier(KcIds.id("test_no_crit"), Stat.CRIT_CHANCE, StatSheet.Op.MULTIPLY, 0);
        Subagents.call(player, SubagentKind.SCOUT, SubagentSkin.GOLD);
        SubagentEntity pet = Subagents.body(player);
        check(helper, !Subagents.use(player) || Subagents.waits(player) == 0, "it began with nobody to shoot at");
        LivingEntity target = sturdy(level, base, 9);
        int[] hits = hits(player, target);
        helper.onEachTick(() -> aim(player, target));
        helper.runAtTickTime(40, () -> {
            check(helper, pet.mode() == SubagentEntity.Mode.FLY && pet.getY() > player.getY() + 1 && pet.distanceTo(player) < 6, "it doesn't fly beside its owner: " + pet.mode() + ", " + pet.position());
            check(helper, target.getHealth() == 500, "it shot by itself");
            check(helper, Subagents.use(player) && Subagents.waits(player) == SubagentTuning.SCOUT_WAIT, "F did nothing");
        });
        helper.runAtTickTime(40 + SubagentTuning.SCOUT_SHOTS * SubagentTuning.SCOUT_GAP + 20, () -> {
            double dealt = 500 - target.getHealth(), whole = SubagentTuning.SCOUT_SHOTS * SubagentTuning.SCOUT_DAMAGE;
            KillClaude.LOGGER.info("[subagents] the Scout's burst: {} in {} hits by its owner", dealt, hits[0]);
            check(helper, dealt > whole * 0.9 && dealt < whole * 1.3, "the burst did " + dealt);
            check(helper, hits[0] >= SubagentTuning.SCOUT_SHOTS - 2, "only " + hits[0] + " hits counted as its owner's");
            float left = target.getHealth();
            check(helper, Subagents.use(player) && target.getHealth() == left && Subagents.waits(player) < SubagentTuning.SCOUT_WAIT, "it didn't wait");
            Subagents.ready(player);
            check(helper, Subagents.waits(player) == 0, "it is not ready");
            target.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** A Token that stands still and takes a lot. */
    private static LivingEntity sturdy(ServerLevel level, BlockPos base, int away) {
        LivingEntity target = token(level, Vec3.atBottomCenterOf(base.offset(0, 1, away)));
        target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500);
        target.setHealth(500);
        return target;
    }

    private static int[] hits(ServerPlayer player, LivingEntity target) {
        int[] hits = {0};
        Combat.api().registerTrigger(TriggerType.ON_HIT, ctx -> {
            if (ctx.owner() == player && ctx.other() == target) hits[0]++;
        });
        return hits;
    }

    private static void aim(ServerPlayer player, LivingEntity target) {
        player.setOnGround(true);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
    }

    /** One F, at a Token that stands still: what it takes off it in all, and that the hits are its owner's. */
    private static void strength(GameTestHelper helper, SubagentKind kind, int away, int after, double least, double most) {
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

    /** 15 when the ring lights, then 1 four times a second. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_torch", timeoutTicks = 200)
    public static void torchBurns(GameTestHelper helper) {
        strength(helper, SubagentKind.TORCH, 2, SubagentTuning.TORCH_TICKS + 40, 30, 45);
    }

    /** All four at the one enemy there is. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_rocket", timeoutTicks = 200)
    public static void rocketHomes(GameTestHelper helper) {
        strength(helper, SubagentKind.ROCKET, 10, 120, SubagentTuning.ROCKET_DAMAGE * 3 - 1, SubagentTuning.ROCKET_DAMAGE * 5);
    }

    /** With nothing loose to lift, Carry throws itself. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_carry", timeoutTicks = 200)
    public static void carryThrowsItself(GameTestHelper helper) {
        strength(helper, SubagentKind.CARRY, 8, 60, SubagentTuning.CARRY_SELF_DAMAGE - 1, SubagentTuning.CARRY_SELF_DAMAGE * 1.3);
    }

    /** Frost round its owner first, lightning the next time. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_wizard", timeoutTicks = 160)
    public static void wizardCasts(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 94, -10));
        ServerPlayer player = owner(helper, base);
        Combat.api().stats(player).setModifier(KcIds.id("test_no_crit"), Stat.CRIT_CHANCE, StatSheet.Op.MULTIPLY, 0);
        LivingEntity target = sturdy(level, base, 4);
        Subagents.call(player, SubagentKind.WIZARD, SubagentSkin.GOLD);
        helper.onEachTick(() -> aim(player, target));
        helper.runAtTickTime(30, () -> check(helper, Subagents.use(player), "F did nothing"));
        helper.runAtTickTime(70, () -> {
            double frost = 500 - target.getHealth();
            check(helper, Math.abs(frost - SubagentTuning.WIZARD_FROST_DAMAGE) < 3, "the frost did " + frost);
            target.setHealth(500);
            Subagents.ready(player);
            check(helper, Subagents.use(player), "no second spell");
        });
        helper.runAtTickTime(110, () -> {
            double lightning = 500 - target.getHealth();
            check(helper, Math.abs(lightning - SubagentTuning.WIZARD_DAMAGE) < 6, "the lightning did " + lightning);
            target.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** Three hearts for a hurt owner. With nobody hurt F costs nothing. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_medic", timeoutTicks = 100)
    public static void medicHeals(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 94, -10));
        ServerPlayer player = owner(helper, base);
        Subagents.call(player, SubagentKind.MEDIC, SubagentSkin.PAPER);
        helper.onEachTick(() -> player.setOnGround(true));
        helper.runAtTickTime(20, () -> {
            check(helper, Subagents.use(player) && Subagents.waits(player) == 0, "it healed somebody who was whole");
            player.setHealth(6);
            check(helper, Subagents.use(player) && Subagents.waits(player) == SubagentTuning.MEDIC_WAIT, "F did nothing");
        });
        helper.runAtTickTime(20 + SubagentTuning.DART_TICKS + 4, () -> {
            double healed = player.getHealth() - 6;
            check(helper, healed > SubagentTuning.MEDIC_HEALS - 1 && healed < SubagentTuning.MEDIC_HEALS + 2, "healed " + healed);
            leave(player);
            helper.succeed();
        });
    }

    /** An enemy that is after a player stands and looks at the flags. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_wave", timeoutTicks = 200)
    public static void distractWaves(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 102, -10));
        ServerPlayer player = owner(helper, base);
        Vec3 there = Vec3.atBottomCenterOf(base.offset(3, 1, 8));
        ArenaSpawner.spawnAt(level, KcIds.TOKEN, there);
        KcEnemyEntity enemy = level.getEntitiesOfClass(KcEnemyEntity.class, new AABB(there, there).inflate(3)).getFirst();
        Subagents.call(player, SubagentKind.DISTRACT, SubagentSkin.CLAY);
        SubagentEntity pet = Subagents.body(player);
        int[] looked = {0, 0};
        Vec3[] was = {enemy.position()};
        helper.onEachTick(() -> {
            player.setOnGround(true);
            player.setHealth(player.getMaxHealth());
            float to = KcEnemyEntity.yawOf(pet.getX() - enemy.getX(), pet.getZ() - enemy.getZ());
            boolean still = enemy.position().distanceTo(was[0]) < 0.02;
            looked[0] = still && net.minecraft.util.Mth.degreesDifferenceAbs(to, enemy.getYRot()) < 1 ? looked[0] + 1 : 0;
            looked[1] = Math.max(looked[1], looked[0]);
            was[0] = enemy.position();
        });
        helper.runAtTickTime(40, () -> check(helper, Subagents.use(player) && Subagents.waits(player) == SubagentTuning.DISTRACT_WAIT, "F did nothing, the Token is " + enemy.getEnemyState()));
        helper.runAtTickTime(160, () -> {
            KillClaude.LOGGER.info("[subagents] distract: the Token stood and looked for {} ticks", looked[1]);
            check(helper, looked[1] >= SubagentTuning.DISTRACT_TICKS - 8, "it looked for " + looked[1] + " ticks, now it is " + enemy.getEnemyState() + " after " + enemy.huntedPlayer() + ", " + enemy.distanceTo(pet) + " away");
            enemy.discard();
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
        Ranch.paint(player, SubagentSkin.GOLD);
        Ranch.paint(player, SubagentSkin.MAGMA);
        Ranch.back(player);
        SubagentEntity body = Subagents.body(player);
        check(helper, body != null && body.kind() == SubagentKind.ROCKET && body.skin() == SubagentSkin.MAGMA, "back is " + (body == null ? null : body.kind() + " in " + body.skin()));
        Ranch.home(player);
        check(helper, Subagents.body(player) == null && Profiles.get(player, Herd.PART).with().isEmpty() && Profiles.get(player, Herd.PART).has(SubagentKind.ROCKET, SubagentSkin.SAND), "it did not stay at home");
        leave(player);
        helper.succeed();
    }
}
