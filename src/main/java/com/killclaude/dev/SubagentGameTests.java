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
import com.killclaude.items.ItemModule;
import com.killclaude.subagent.DistractJob;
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
import net.minecraft.world.InteractionHand;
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

    /** It walks after its owner, no attack of theirs can hit it, and it goes when they go. */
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
            check(helper, !pet.isRemoved() && pet.distanceTo(player) < SubagentTuning.FOLLOW_FROM + 0.5 && farthest[0] > 8, "still " + pet.distanceTo(player) + " away, was " + farthest[0]);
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

    /** Tokens and bread from far off end up at its owner's feet. A weapon, and what somebody threw away, stay where they are. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 260)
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
        helper.runAtTickTime(220, () -> {
            check(helper, coin.isRemoved() || coin.distanceTo(player) < 6, "the Tokens are " + coin.distanceTo(player) + " away");
            check(helper, bread.isRemoved() || bread.distanceTo(player) < 2.5, "the bread is " + bread.distanceTo(player) + " away");
            check(helper, blade.position().distanceTo(bladeAt) < 1 && thrown.distanceTo(player) > 8, "it moved what it should leave");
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
        LivingEntity target = token(level, Vec3.atBottomCenterOf(base.offset(0, 1, 9)));
        target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500);
        target.setHealth(500);
        int[] hits = {0};
        Combat.api().registerTrigger(TriggerType.ON_HIT, ctx -> {
            if (ctx.owner() == player && ctx.other() == target) hits[0]++;
        });
        helper.onEachTick(() -> {
            player.setOnGround(true);
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        });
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

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_torch", timeoutTicks = 160)
    public static void torchBurns(GameTestHelper helper) {
        strength(helper, SubagentKind.TORCH, new BlockPos(-16, 94, -10), 7, 5, 2.2, 5, 15);
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_rocket", timeoutTicks = 320)
    public static void rocketHomes(GameTestHelper helper) {
        strength(helper, SubagentKind.ROCKET, new BlockPos(-16, 94, -10), 12, 12, 2, 5, 3);
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_wizard", timeoutTicks = 320)
    public static void wizardCasts(GameTestHelper helper) {
        strength(helper, SubagentKind.WIZARD, new BlockPos(-16, 94, -10), 9, 12, 1.2, 3.5, 2);
    }

    /** Lets one work on a Token that stands still, and checks what it does a second and that the hits are its owner's. */
    private static void strength(GameTestHelper helper, SubagentKind kind, BlockPos at, int away, int seconds, double least, double most, int leastHits) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, at);
        ServerPlayer player = owner(helper, base);
        LivingEntity target = token(level, Vec3.atBottomCenterOf(base.offset(0, 1, away)));
        target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500);
        target.setHealth(500);
        // A few lucky hits would change the number, and a test that fails leaves its player standing in the next ones.
        Combat.api().stats(player).setModifier(KcIds.id("test_no_crit"), Stat.CRIT_CHANCE, StatSheet.Op.MULTIPLY, 0);
        int[] hits = {0};
        Combat.api().registerTrigger(TriggerType.ON_HIT, ctx -> {
            if (ctx.owner() == player && ctx.other() == target) hits[0]++;
        });
        Subagents.call(player, kind, SubagentSkin.GOLD);
        helper.onEachTick(() -> player.setOnGround(true));
        float[] before = {0};
        helper.runAtTickTime(40, () -> before[0] = target.getHealth());
        helper.runAtTickTime(40 + seconds * 20, () -> {
            double each = (before[0] - target.getHealth()) / seconds;
            KillClaude.LOGGER.info("[subagents] {}: {} a second, {} hits by its owner", kind, each, hits[0]);
            check(helper, each > least && each < most, kind + " does " + each + " a second");
            check(helper, hits[0] >= leastHits, "only " + hits[0] + " hits counted as its owner's");
            target.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** Half a heart, while there is a fight and its owner is badly hurt, and not a second one right after. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_medic", timeoutTicks = 200)
    public static void medicHeals(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 94, -10));
        ServerPlayer player = owner(helper, base);
        player.setHealth(6);
        float[] last = {6};
        int[] healed = {0, 0};
        Subagents.call(player, SubagentKind.MEDIC, SubagentSkin.PAPER);
        boolean[] fight = {false};
        helper.onEachTick(() -> {
            player.setOnGround(true);
            if (player.getHealth() > last[0]) healed[fight[0] ? 1 : 0]++;
            player.setHealth(6);
            last[0] = player.getHealth();
        });
        Vec3 there = Vec3.atBottomCenterOf(base.offset(0, 1, 9));
        helper.runAtTickTime(40, () -> {
            fight[0] = true;
            ArenaSpawner.spawnAt(level, KcIds.TOKEN, there);
        });
        helper.runAtTickTime(180, () -> {
            check(helper, healed[0] == 0 && healed[1] == 1, "healed " + healed[0] + " times without a fight and " + healed[1] + " times in 7 s of one");
            level.getEntitiesOfClass(KcEnemyEntity.class, new AABB(base).inflate(16)).forEach(Entity::discard);
            leave(player);
            helper.succeed();
        });
    }

    /** An enemy that is after a player stands and looks at the flags, and goes on afterwards. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_wave", timeoutTicks = 200)
    public static void distractWaves(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 102, -10));
        ServerPlayer player = owner(helper, base);
        Vec3 there = Vec3.atBottomCenterOf(base.offset(3, 1, 8));
        ArenaSpawner.spawnAt(level, KcIds.TOKEN, there);
        KcEnemyEntity enemy = level.getEntitiesOfClass(KcEnemyEntity.class, new AABB(there, there).inflate(3)).getFirst();
        DistractJob.ready(level);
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
        helper.runAtTickTime(160, () -> {
            KillClaude.LOGGER.info("[subagents] distract: the Token stood and looked for {} ticks", looked[1]);
            check(helper, looked[1] >= SubagentTuning.DISTRACT_TICKS - 8, "it looked for " + looked[1] + " ticks, now it is " + enemy.getEnemyState() + " after " + enemy.huntedPlayer() + ", " + enemy.distanceTo(pet) + " away");
            enemy.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** Knocked out it sits there while an enemy is near and awake. Then it gets up, whole again. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_rest", timeoutTicks = 260)
    public static void subagentGetsUp(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 110, -10));
        ServerPlayer player = owner(helper, base);
        Subagents.call(player, SubagentKind.CARRY, SubagentSkin.CLAY);
        SubagentEntity pet = Subagents.body(player);
        pet.wound();
        pet.wound();
        check(helper, pet.getHealth() == SubagentTuning.HEALTH - SubagentTuning.HIT, "two hits at once took it to " + pet.getHealth());
        helper.onEachTick(() -> {
            player.setOnGround(true);
            player.setHealth(player.getMaxHealth());
        });
        Vec3 there = Vec3.atBottomCenterOf(base.offset(0, 1, 9));
        ArenaSpawner.spawnAt(level, KcIds.CURSOR, there);
        KcEnemyEntity enemy = level.getEntitiesOfClass(KcEnemyEntity.class, new AABB(there, there).inflate(3)).getFirst();
        helper.runAtTickTime(40, () -> {
            Subagents.knockOut(player);
            check(helper, pet.mode() == SubagentEntity.Mode.DOWN && pet.isAlive(), "the last hit left it " + pet.mode());
        });
        helper.runAtTickTime(130, () -> {
            check(helper, pet.mode() == SubagentEntity.Mode.DOWN, "it got up in the middle of the fight");
            enemy.discard();
        });
        helper.runAtTickTime(130 + SubagentTuning.REST_TICKS + 25, () -> {
            check(helper, pet.mode() == SubagentEntity.Mode.WALK && pet.getHealth() == SubagentTuning.HEALTH, "after the fight it is " + pet.mode() + " with " + pet.getHealth());
            leave(player);
            helper.succeed();
        });
    }

    /** One thing goes into the box and comes back, whether it is asked for, sent home or its owner leaves. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void carryHolds(GameTestHelper helper) {
        BlockPos base = floor(helper, new BlockPos(-16, 118, -10));
        ServerPlayer player = owner(helper, base);
        ItemStack blade = new ItemStack(KitRegistry.BLADE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, blade.copy());
        Subagents.call(player, SubagentKind.CARRY, SubagentSkin.CLAY);
        SubagentEntity pet = Subagents.body(player);
        pet.interact(player, InteractionHand.MAIN_HAND);
        check(helper, player.getInventory().isEmpty() && ItemStack.matches(pet.held(), blade), "it holds " + pet.held());
        pet.interact(player, InteractionHand.MAIN_HAND);
        check(helper, pet.held().isEmpty() && ItemStack.matches(player.getMainHandItem(), blade), "back in the hand: " + player.getMainHandItem());
        pet.interact(player, InteractionHand.MAIN_HAND);
        Subagents.sendHome(player);
        check(helper, player.getInventory().countItem(blade.getItem()) == 1, "sent home, it kept the blade");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        Subagents.call(player, SubagentKind.CARRY, SubagentSkin.CLAY);
        pet = Subagents.body(player);
        pet.interact(player, InteractionHand.MAIN_HAND);
        check(helper, pet.held().isEmpty(), "it took something it shouldn't");
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, blade.copy());
        pet.interact(player, InteractionHand.MAIN_HAND);
        leave(player);
        check(helper, player.getInventory().countItem(blade.getItem()) == 1, "its owner left without the blade");
        Subagents.sendHome(player);
        helper.succeed();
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
