package com.killclaude.dev;

import static com.killclaude.dev.TestKit.arena;
import static com.killclaude.dev.TestKit.check;
import static com.killclaude.dev.TestKit.fakePlayer;
import static com.killclaude.dev.TestKit.floor;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.DamageResult;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.Stat;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.director.LootRolls;
import com.killclaude.items.Hearts;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemTuning;
import com.killclaude.items.Passive;
import com.killclaude.items.RunItems;
import com.killclaude.items.Tokens;
import com.killclaude.items.tool.HookEntity;
import com.killclaude.items.tool.HookMotion;
import com.killclaude.items.tool.Tool;
import com.killclaude.items.tool.ToolServer;
import com.killclaude.world.ArenaLayout;
import com.killclaude.run.RunPack;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Checks for the items module (docs/m2b/items.md), in the arena stand-in dimension, each on its own floor. */
@GameTestHolder(KillClaude.MODID)
public final class ItemGameTests {
    private ItemGameTests() {}

    private static final String BATCH = "items";

    /** A granted tool comes back when it is lost, until the run's items are reset. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void toolComesBack(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 102, -10));
        ToolServer.grant(s.player, Tool.HOOKSHOT);
        s.check(s.player.getInventory().countItem(Tool.HOOKSHOT.item()) == 1, "not granted");
        s.player.getInventory().clearContent();
        helper.onEachTick(s::tick);
        helper.runAtTickTime(30, () -> {
            s.check(s.player.getInventory().countItem(Tool.HOOKSHOT.item()) == 1, "did not come back");
            RunItems.reset(s.player);
            s.player.getInventory().clearContent();
        });
        helper.runAtTickTime(60, () -> {
            s.check(s.player.getInventory().countItem(Tool.HOOKSHOT.item()) == 0, "came back after the reset");
            s.done();
        });
    }

    /** A lent tool is taken back wherever it is carried, also from a pack that was put away with it, and comes again with its place. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void lentToolIsTakenBack(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 102, 20));
        Item tool = Tool.HOOKSHOT.item();
        ItemStack bread = new ItemStack(Items.BREAD, 3);
        s.player.getInventory().add(bread.copy());
        ToolServer.lend(s.player, Tool.HOOKSHOT);
        ToolServer.lend(s.player, Tool.HOOKSHOT);
        s.check(s.player.getInventory().countItem(tool) == 1, "lent " + s.player.getInventory().countItem(tool));
        RunPack pack = RunPack.of(s.player);

        s.player.getInventory().clearContent();
        s.player.getInventory().add(bread.copy());
        s.player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(tool));
        s.player.inventoryMenu.setCarried(new ItemStack(tool));
        s.player.inventoryMenu.getCraftSlots().setItem(0, new ItemStack(tool));
        ToolServer.lend(s.player, null);
        s.check(!ToolServer.has(s.player), "still owned outside its place");
        s.check(s.player.getOffhandItem().isEmpty(), "left in the other hand");
        s.check(s.player.inventoryMenu.getCarried().isEmpty(), "left on the cursor");
        s.check(s.player.inventoryMenu.getCraftSlots().isEmpty(), "left in the crafting grid");
        s.check(s.player.getInventory().countItem(Items.BREAD) == 3, "took more than the tool");

        // Whoever loses the connection inside comes back with their pack, and maybe outside.
        pack.giveTo(s.player);
        s.check(s.player.getInventory().countItem(tool) == 1, "not in the pack they come back with");
        ToolServer.lend(s.player, null);
        s.check(s.player.getInventory().countItem(tool) == 0, "kept through a lost connection");

        // One out of a chest.
        s.player.getInventory().add(new ItemStack(tool));
        helper.onEachTick(() -> {
            s.tick();
            ToolServer.lend(s.player, null);
        });
        helper.runAtTickTime(50, () -> {
            s.check(s.player.getInventory().countItem(tool) == 0, "a stray one stays");
            ToolServer.lend(s.player, Tool.HOOKSHOT);
            s.check(s.player.getInventory().countItem(tool) == 1, "not lent again");
            s.done();
        });
    }

    /** A full hotbar is no way to miss a branch's tool: the last thing on it makes room, and comes back when the tool goes. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void lentToolFindsRoom(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-20, 102, -20));
        Item tool = Tool.HOOKSHOT.item();
        for (int i = 0; i < 8; i++) s.player.getInventory().setItem(i, new ItemStack(Items.BREAD, i + 1));
        s.player.getInventory().setItem(8, new ItemStack(Items.APPLE, 2));
        ToolServer.lend(s.player, Tool.HOOKSHOT);
        s.check(s.player.getInventory().getItem(8).is(tool), "no tool on a full hotbar");
        s.check(s.player.getInventory().countItem(Items.APPLE) == 0, "what made room is still carried");
        helper.onEachTick(s::tick);
        helper.runAtTickTime(20, () -> {
            s.check(s.player.getInventory().countItem(Items.APPLE) == 0 && s.player.getInventory().countItem(tool) == 1, "it came back while the tool was there");
            ToolServer.lend(s.player, null);
        });
        helper.runAtTickTime(60, () -> {
            s.check(s.player.getInventory().countItem(tool) == 0 && s.player.getInventory().countItem(Items.APPLE) == 2, "what made room did not come back: " + s.player.getInventory().countItem(Items.APPLE));
            s.done();
        });
    }

    /** Nobody hangs on a rope whose tool is back on its stand. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void takingBackLetsGo(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-20, 102, 20));
        s.level.setBlock(s.base.offset(0, 6, 12), com.killclaude.rooms.style.Halls.anchorBlock(), 3);
        ToolServer.lend(s.player, Tool.HOOKSHOT);
        s.fire(Vec3.atCenterOf(s.base.offset(0, 6, 12)));
        s.check(HookEntity.live(s.player) != null, "nothing fired");
        ToolServer.lend(s.player, null);
        s.check(HookEntity.live(s.player) == null, "still on the rope");
        s.check(s.player.getInventory().countItem(Tool.HOOKSHOT.item()) == 0, "kept the tool");
        s.done();
    }

    /** Two finds of the same thing share a slot, whatever they came from. Only weapons take one each. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void lootStacks(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(0, 70, -30));
        // Rolled for nobody in particular: someone without a gun is never offered what only helps guns.
        java.util.Map<net.minecraft.world.item.Item, ItemStack> found = new java.util.HashMap<>();
        for (LootRolls.Kind kind : LootRolls.Kind.values()) {
            if (kind == LootRolls.Kind.WEAPON) continue;
            for (int tier = 1; tier <= 3; tier++) {
                for (long seed = 0; seed < 600; seed++) {
                    ItemStack stack = LootRolls.one(null, kind, tier, seed * 7919 + tier);
                    if (stack.isEmpty()) continue;
                    ItemStack before = found.putIfAbsent(stack.getItem(), stack);
                    s.check(stack.getMaxStackSize() > 1, stack + " takes a slot each");
                    s.check(before == null || ItemStack.isSameItemSameComponents(before, stack), "two finds of " + stack + " differ");
                }
            }
        }
        for (ItemStack stack : found.values()) {
            if (stack.is(ItemModule.item(Passive.SWAP_SPACE)) || stack.is(ItemModule.item(Passive.PACKAGE_MANAGER))) continue; // suit everyone alike
            boolean tagged = !com.killclaude.items.BuildTag.of(stack).isEmpty();
            s.check(tagged == (stack.getItem() instanceof com.killclaude.items.PassiveItem), stack + (tagged ? " has tags" : " has no tags"));
        }
        for (Passive passive : Passive.values()) s.check(found.containsKey(ItemModule.item(passive)) != passive.shopOnly(), passive.id + (passive.shopOnly() ? " is only for its shop" : " never came up"));
        s.done();
    }

    /** The first copy is worth one, every further one adds something but never more than the last, limits hold, and every card says what a second copy does. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void stackingCurves(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 70, -30));
        for (Passive passive : Passive.values()) {
            s.near(passive.strength(1), 1, passive.id + ", one copy");
            double step = 1;
            for (int n = 2; n <= 500; n++) {
                double more = passive.strength(n) - passive.strength(n - 1);
                s.check(more > 0 && more <= step + 1e-9, passive.id + ": copy " + n + " adds " + more);
                step = more;
            }
            s.check(passive.strength(500) < passive.stacking.limit(), passive.id + " went past its limit");
            s.check(net.minecraft.locale.Language.getInstance().has("item.killclaude." + passive.id + ".stack"), passive.id + "'s card doesn't say what copies add");
        }
        // Far more of everything than a run gives.
        for (Passive passive : Passive.values()) s.give(passive, 64);
        s.tick();
        // The ring's 24% and, as this player hangs in the air, Air Gap's 37.5%.
        s.check(s.stat(Stat.DAMAGE_REDUCTION) < 0.24 + 0.375, "rings and Air Gap stop " + s.stat(Stat.DAMAGE_REDUCTION));
        s.check(s.stat(Stat.ATTACK_SPEED) < 3, "attack speed " + s.stat(Stat.ATTACK_SPEED));
        s.check(s.gun("ammo_consume_chance") >= -0.75, "ammo is all but free: " + s.gun("ammo_consume_chance"));
        s.done();
    }

    /** Stats follow the inventory both ways, copies fall off, and guns get their attributes. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void passivesFollowInventory(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(0, 70, -10));
        s.give(Passive.HEADROOM, 3);
        s.give(Passive.LOW_LATENCY, 2);
        s.give(Passive.LAZY_LOADING, 1);
        s.give(Passive.RETRY, 2);
        s.give(Passive.CHECKSUM_RING, 1);
        s.give(Passive.CHECKSUM_RING, 1);
        s.tick();
        s.tick(); // the zone rules copy the stat to vanilla health one tick later
        s.near(s.stat(Stat.MAX_HEALTH), 26, "max health");
        s.near(s.stat(Stat.ATTACK_SPEED), 1 + 0.1 * 40 / 21, "attack speed");
        s.near(s.stat(Stat.DAMAGE_REDUCTION), 0.06 * 1.6, "damage reduction from two rings");
        s.near(s.gun("fire_rate"), 0.1 * 40 / 21, "gun fire rate");
        s.near(s.gun("reload_speed_multiplier"), 0.3, "gun reload speed");
        s.near(s.gun("ammo_consume_chance"), -0.25, "gun ammo chance");
        s.near(s.player.getMaxHealth(), 26, "vanilla max health");
        s.player.getInventory().clearContent();
        s.tick();
        s.near(s.stat(Stat.MAX_HEALTH), 20, "max health after");
        s.near(s.stat(Stat.ATTACK_SPEED), 1, "attack speed after");
        s.near(s.stat(Stat.DAMAGE_REDUCTION), 0, "damage reduction after");
        s.near(s.gun("fire_rate"), 0, "gun fire rate after");
        s.done();
    }

    /** The two for speed: the Shortcut moves you, the Turbo Button does a little of that and of Low Latency, and both leave with the item. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void speedItemsMoveYou(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(0, 74, -14));
        var legs = s.player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        double base = legs.getValue();
        s.give(Passive.SHORTCUT, 2);
        s.give(Passive.TURBO_BUTTON, 1);
        s.tick();
        s.near(s.stat(Stat.MOVE_SPEED), 1 + 0.12 * 1.5 + 0.06, "movement speed");
        s.near(legs.getValue() / base, 1 + 0.12 * 1.5 + 0.06, "vanilla's movement speed");
        s.near(s.stat(Stat.ATTACK_SPEED), 1.06, "attack speed");
        s.near(s.gun("fire_rate"), 0.06, "gun fire rate");
        s.player.getInventory().clearContent();
        s.tick();
        s.near(s.stat(Stat.MOVE_SPEED), 1, "movement speed after");
        s.near(legs.getValue() / base, 1, "vanilla's movement speed after");
        s.near(s.stat(Stat.ATTACK_SPEED), 1, "attack speed after");
        s.done();
    }

    /** Zero-Shot, Stack Trace and Fine-Tune on known numbers; Autocomplete fires on the fourth hit. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void hitPassives(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(0, 78, -10));
        LivingEntity spinner = s.enemy(KcIds.SPINNER, new Vec3(0, 1, 5));
        s.sheetNoCrit();
        s.give(Passive.ZERO_SHOT, 1);
        s.tick();
        DamageResult first = s.hit(spinner, 1);
        s.check(first.crit(), "the first hit did not crit");
        s.near(first.amount(), 2, "Zero-Shot damage");
        s.check(!s.hit(spinner, 1).crit(), "the second hit crit too");

        s.player.getInventory().clearContent();
        s.give(Passive.STACK_TRACE, 1);
        s.tick();
        s.near(s.hit(spinner, 1).amount(), 1, "the marking hit");
        s.near(s.hit(spinner, 1).amount(), 1.1, "a hit on a marked enemy");

        LivingEntity other = s.enemy(KcIds.SPINNER, new Vec3(3, 1, 5));
        s.player.getInventory().clearContent();
        s.give(Passive.FINE_TUNE, 1);
        s.tick();
        s.near(s.hit(other, 1).amount(), 1, "Fine-Tune hit 1");
        s.near(s.hit(other, 1).amount(), 1.05, "Fine-Tune hit 2");
        for (int i = 0; i < 10; i++) s.hit(other, 1);
        s.near(s.hit(other, 1).amount(), 1.4, "Fine-Tune at its cap");

        s.player.getInventory().clearContent();
        s.give(Passive.AUTOCOMPLETE, 1);
        s.tick();
        for (int i = 0; i < 4; i++) s.hit(spinner, 1);
        float total = spinner.getHealth() + other.getHealth();
        helper.runAtTickTime(10, () -> {
            s.near(total - spinner.getHealth() - other.getHealth(), ItemTuning.AUTOCOMPLETE_DAMAGE * 1.1, "Autocomplete's bolt on the still-marked Spinner");
            spinner.discard();
            other.discard();
            s.done();
        });
    }

    /** Two near a kill: each gets the whole of it in coins of their own, which the other neither sees nor collects (docs/LOOT.md §4). */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_own_coins", timeoutTicks = 200)
    public static void everyoneCollectsTheirOwnCoins(GameTestHelper helper) {
        BlockPos base = new BlockPos(0, 86, -10);
        Stage s = new Stage(helper, base), friend = new Stage(helper, base);
        // Out of reach of the coins, and near enough to be left some.
        friend.player.teleportTo(base.getX() + 0.5, base.getY() + 1, base.getZ() + 14.5);
        LivingEntity cursor = s.enemy(KcIds.CURSOR, new Vec3(0, 1, 3));
        int worth = Tokens.worth(cursor);
        s.check(s.hit(cursor, 500).killed(), "the Cursor survived");
        helper.onEachTick(() -> {
            s.tick();
            friend.tick();
        });
        helper.runAtTickTime(70, () -> {
            List<net.minecraft.world.entity.item.ItemEntity> left = s.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(base).inflate(20),
                    e -> e.isAlive() && e.getItem().is(ItemModule.TOKEN_COIN.get()));
            s.check(Tokens.balance(s.player) == worth && Tokens.balance(friend.player) == 0, "the one near has " + Tokens.balance(s.player) + ", the one far off " + Tokens.balance(friend.player));
            s.check(left.stream().mapToInt(e -> e.getItem().getCount()).sum() == worth, "what is left for the friend: " + left);
            s.check(left.stream().allMatch(e -> !Tokens.mine(e, s.player) && !e.broadcastToPlayer(s.player) && e.broadcastToPlayer(friend.player)), "the friend's coins are also somebody else's");
            friend.player.teleportTo(base.getX() + 0.5, base.getY() + 1, base.getZ() + 2.5);
        });
        helper.runAtTickTime(130, () -> {
            s.check(Tokens.balance(s.player) == worth && Tokens.balance(friend.player) == worth, "in the end " + Tokens.balance(s.player) + " and " + Tokens.balance(friend.player));
            friend.player.discard();
            s.done();
        });
    }

    /** A kill cools the wands and drops Tokens that reach the purse, not the inventory. Alone: a coin another test's player picks up is paid to everyone. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH + "_purse", timeoutTicks = 100)
    public static void killPaysTokensAndCoolsWands(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(0, 86, -10));
        s.give(Passive.WARM_CACHE, 1);
        s.player.getInventory().add(new ItemStack(SpellModule.ECHO_WAND.get()));
        s.tick();
        s.player.getCooldowns().addCooldown(SpellModule.ECHO_WAND.get(), 30);
        LivingEntity cursor = s.enemy(KcIds.CURSOR, new Vec3(0, 1, 3));
        int worth = Tokens.worth(cursor);
        s.check(worth == 1, "a Cursor is worth " + worth);
        s.check(s.hit(cursor, 500).killed(), "the Cursor survived");
        // 30 - 10 = 20 left: over in 21 ticks, still running in 15.
        helper.onEachTick(s::tick);
        helper.runAtTickTime(15, () -> s.check(s.player.getCooldowns().isOnCooldown(SpellModule.ECHO_WAND.get()), "the cooldown vanished"));
        helper.runAtTickTime(24, () -> s.check(!s.player.getCooldowns().isOnCooldown(SpellModule.ECHO_WAND.get()), "the wand was not cooled"));
        helper.runAtTickTime(70, () -> {
            s.check(Tokens.balance(s.player) == worth, "purse holds " + Tokens.balance(s.player));
            s.check(s.player.getInventory().countItem(ItemModule.TOKEN_COIN.get()) == 0, "coins in the inventory");
            s.check(!Tokens.spend(s.player, worth + 1) && Tokens.spend(s.player, worth), "spending");
            s.check(Tokens.balance(s.player) == 0, "purse after spending");
            s.player.getInventory().add(new ItemStack(ItemModule.TOKEN_COIN.get(), 7));
            s.tick();
            s.check(Tokens.balance(s.player) == 7, "a chest's coins were not banked");
            s.done();
        });
    }

    /** Quick Draw pays for the first hit and for every hit of that tick, then for nothing until three seconds have gone by without one. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 160)
    public static void quickDrawWaits(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-16, 110, -10));
        LivingEntity spinner = s.enemy(KcIds.SPINNER, new Vec3(0, 1, 5));
        s.sheetNoCrit();
        s.cannotDie();
        s.give(Passive.QUICK_DRAW, 1);
        s.tick();
        s.near(s.hit(spinner, 1).amount(), 1 + ItemTuning.QUICK_DRAW_DAMAGE, "the first hit");
        s.near(s.hit(spinner, 1).amount(), 1 + ItemTuning.QUICK_DRAW_DAMAGE, "a second pellet of the same shot");
        helper.runAtTickTime(10, () -> s.near(s.hit(spinner, 1).amount(), 1, "a hit half a second later"));
        helper.runAtTickTime(10 + ItemTuning.QUICK_DRAW_TICKS - 5, () -> s.near(s.hit(spinner, 1).amount(), 1, "a hit too soon"));
        helper.runAtTickTime(10 + 2 * ItemTuning.QUICK_DRAW_TICKS, () -> {
            s.near(s.hit(spinner, 1).amount(), 1 + ItemTuning.QUICK_DRAW_DAMAGE, "a hit after waiting");
            s.check(Passive.QUICK_DRAW.shopOnly(), "it is found outside the Lint Trap");
            spinner.discard();
            s.done();
        });
    }

    /** Regularization pays for every different item, itself among them, however many of each, and never more than its limit. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void regularizationCountsKinds(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-16, 102, -10));
        s.give(Passive.REGULARIZATION, 1);
        s.give(Passive.HEADROOM, 5);
        s.give(Passive.CHECKSUM_RING, 1);
        s.tick();
        s.near(s.stat(Stat.DAMAGE), 1 + 3 * ItemTuning.REGULARIZATION_DAMAGE, "damage with three kinds");
        s.give(Passive.REGULARIZATION, 1);
        s.tick();
        s.near(s.stat(Stat.DAMAGE), 1 + 2 * 3 * ItemTuning.REGULARIZATION_DAMAGE, "damage with two copies and three kinds");
        s.give(Passive.REGULARIZATION, 6);
        s.tick();
        s.near(s.stat(Stat.DAMAGE), 1 + ItemTuning.REGULARIZATION_MOST, "damage at its limit");
        s.check(Passive.REGULARIZATION.shopOnly(), "it is found outside The Footnote");
        s.done();
    }

    /** Air Gap is on only in the air, and Gradient Descent hurts on a real landing. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void airbornePassives(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(0, 94, -10));
        s.give(Passive.AIR_GAP, 1);
        s.give(Passive.GRADIENT_DESCENT, 1);
        LivingEntity spinner = s.enemy(KcIds.SPINNER, new Vec3(1.5, 1, 0));
        s.player.setOnGround(true);
        s.tick();
        s.near(s.stat(Stat.DAMAGE), 1, "damage on the ground");
        Vec3 floor = Vec3.atBottomCenterOf(s.base.above());
        s.player.setPos(floor.add(0, 5, 0));
        s.player.setOnGround(false);
        s.tick();
        s.near(s.stat(Stat.DAMAGE), 1.2, "damage in the air");
        s.near(s.stat(Stat.DAMAGE_REDUCTION), 0.15, "reduction in the air");
        s.player.setDeltaMovement(0, -0.1, 0); // pressed onto the floor, as a real landing is
        s.player.setPos(floor);
        s.player.setOnGround(true);
        s.tick();
        s.near(s.stat(Stat.DAMAGE), 1, "damage after landing");
        s.check(spinner.getHealth() < spinner.getMaxHealth(), "the landing hurt nobody");
        spinner.discard();
        s.done();
    }

    /** The bracelet halves what goes past three hearts in a second. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void rateLimitBracelet(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(0, 102, -10));
        // A new player can't be hurt for its first 60 ticks.
        helper.runAtTickTime(70, () -> {
            s.give(Passive.RATE_LIMIT_BRACELET, 1);
            s.tick();
            s.near(s.hurt(7), 6.5, "a 7 damage hit with the bracelet");
            s.done();
        });
    }

    /** One HP per 200 unhurt ticks, and nothing for the first 100 after a hit. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void heartbeatPendant(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-16, 86, -10));
        s.player.getFoodData().setFoodLevel(10);
        s.give(Passive.HEARTBEAT_PENDANT, 1);
        s.tick();
        s.player.setHealth(5);
        for (int i = 0; i < 200; i++) s.tick();
        s.near(s.player.getHealth(), 6, "after ten seconds unhurt");
        helper.runAtTickTime(70, () -> {
            s.hurt(1);
            for (int i = 0; i < 250; i++) s.tick();
            s.near(s.player.getHealth(), 5, "straight after a hit");
            s.done();
        });
    }

    /** Four pieces make a container; using it adds two hearts and fills them; a reset takes them back. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void hearts(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-16, 70, -10));
        s.player.getInventory().add(new ItemStack(ItemModule.HEART_PIECE.get(), 4));
        s.tick();
        s.check(s.player.getInventory().countItem(ItemModule.HEART_PIECE.get()) == 0, "pieces left over");
        s.check(s.player.getInventory().countItem(ItemModule.HEART_CONTAINER.get()) == 1, "no container made");
        s.player.setHealth(3);
        s.player.getFoodData().setFoodLevel(4);
        s.player.getFoodData().setSaturation(0);
        s.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemModule.HEART_CONTAINER.get()));
        ItemModule.HEART_CONTAINER.get().use(s.level, s.player, InteractionHand.MAIN_HAND);
        s.near(s.player.getFoodData().getFoodLevel(), 20, "hunger");
        s.near(s.player.getFoodData().getSaturationLevel(), 20, "saturation");
        for (int i = 0; i < 3; i++) s.tick();
        s.near(s.player.getMaxHealth(), 24, "max health");
        s.near(s.player.getHealth(), 24, "health");
        s.check(s.player.getMainHandItem().isEmpty(), "the container was not used up");
        RunItems.reset(s.player);
        s.tick();
        s.check(Hearts.containers(s.player) == 0, "containers after a reset");
        s.near(s.player.getMaxHealth(), 20, "max health after a reset");
        s.done();
    }

    /** Every chest rolls something, hidden chests can hold a piece, and the exam always gives a container. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void itemLoot(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-16, 78, -10));
        List<String> ids = LootRolls.ids();
        for (Passive passive : Passive.values()) s.check(ids.contains("item/" + passive.id) != passive.shopOnly(), passive.id + (passive.shopOnly() ? " is in the loot" : " is not in the loot"));
        boolean piece = false, passive = false;
        for (long seed = 0; seed < 60; seed++) {
            for (ItemStack stack : LootRolls.roll(s.player, LootRolls.Source.CHEST, 1, seed)) {
                passive |= stack.getItem() instanceof com.killclaude.items.PassiveItem;
                s.check(!stack.is(ItemModule.HEART_CONTAINER.get()), "a plain chest gave a container");
            }
            piece |= LootRolls.roll(s.player, LootRolls.Source.HIDDEN_CHEST, 1, seed).stream().anyMatch(i -> i.is(ItemModule.HEART_PIECE.get()));
            s.check(LootRolls.roll(s.player, LootRolls.Source.SMALL_CHEST, 1, seed).size() >= 2, "a small chest gave too little");
            s.check(LootRolls.roll(s.player, LootRolls.Source.LARGE_CHEST, 1, seed).size() >= 3, "a large chest gave too little");
            s.check(LootRolls.roll(s.player, LootRolls.Source.GOLDEN_CHEST, 1, seed).size() >= 4, "a golden chest gave too little");
            s.check(LootRolls.roll(s.player, LootRolls.Source.EXAM, 1, seed).stream().anyMatch(i -> i.is(ItemModule.HEART_CONTAINER.get())),
                    "an exam without a container");
        }
        // A layer's last boss: passives and a container, one weapon at most among all of it, and often none (james, 2026-12-30).
        int armed = 0;
        for (long seed = 0; seed < 60; seed++) {
            List<ItemStack> left = LootRolls.boss(s.player, seed, 3);
            long weapons = left.stream().filter(i -> !(i.getItem() instanceof com.killclaude.items.PassiveItem) && !i.is(ItemModule.HEART_CONTAINER.get()) && !i.isStackable()).count();
            s.check(weapons <= 1, "a last boss left " + weapons + " weapons");
            s.check(left.stream().filter(i -> i.getItem() instanceof com.killclaude.items.PassiveItem).count() >= 6, "a last boss with three Mountains left fewer than six passives");
            s.check(left.stream().filter(i -> i.is(ItemModule.HEART_CONTAINER.get())).count() == 3, "a last boss with three Mountains left other than three containers");
            if (weapons > 0) armed++;
        }
        s.check(armed > 5 && armed < 55, "of 60 last bosses with three Mountains, " + armed + " left a weapon");
        s.check(passive, "60 chests without a passive");
        s.check(piece, "60 hidden chests without a Heart Piece");
        s.done();
    }

    /** A floor in the arena dimension with a player standing on it, facing +Z. */
    static final class Stage {
        final GameTestHelper helper;
        final ServerLevel level;
        final BlockPos base;
        final ServerPlayer player;

        Stage(GameTestHelper helper, BlockPos base) {
            this.helper = helper;
            this.base = base;
            this.level = helper.getLevel().getServer().getLevel(KcIds.ARENA);
            int cx = base.getX() >> 4, cz = base.getZ() >> 4;
            for (int x = cx - 2; x <= cx + 2; x++) {
                for (int z = cz - 2; z <= cz + 3; z++) {
                    level.getChunk(x, z);
                    level.setChunkForced(x, z, true);
                }
            }
            awaitEntityTicking();
            for (int x = -7; x <= 7; x++) {
                for (int z = -6; z <= 18; z++) {
                    level.setBlock(base.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 3);
                    for (int y = 1; y <= 7; y++) level.setBlock(base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
            // Whoever an earlier test left standing on this floor: a bolt or a jump of this one would go for them. Not while another
            // stage is still playing: tests of one batch run side by side, and some share a floor.
            java.util.List<net.minecraft.world.entity.Entity> left = live++ > 0 ? java.util.List.of() : level.getEntities((net.minecraft.world.entity.Entity) null,
                    new net.minecraft.world.phys.AABB(base).inflate(7, 0, 0).expandTowards(0, 8, 18).expandTowards(0, 0, -6),
                    e -> !(e instanceof net.minecraft.world.entity.player.Player));
            if (!left.isEmpty()) KillClaude.LOGGER.info("[items] cleared the stage of {} left by another test: {}", left.size(), left.get(0));
            left.forEach(net.minecraft.world.entity.Entity::discard);
            this.player = fakePlayer(helper.getLevel());
            player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
            player.hasChangedDimension();
            player.setGameMode(GameType.ADVENTURE);
            tick();
            // However the test ends: a player left behind keeps their skills going, into the next test on this floor.
            helper.testInfo.addListener(new net.minecraft.gametest.framework.GameTestListener() {
                @Override
                public void testStructureLoaded(net.minecraft.gametest.framework.GameTestInfo info) {}

                @Override
                public void testPassed(net.minecraft.gametest.framework.GameTestInfo info, net.minecraft.gametest.framework.GameTestRunner runner) {
                    release();
                }

                @Override
                public void testFailed(net.minecraft.gametest.framework.GameTestInfo info, net.minecraft.gametest.framework.GameTestRunner runner) {
                    release();
                }

                @Override
                public void testAddedForRerun(net.minecraft.gametest.framework.GameTestInfo first, net.minecraft.gametest.framework.GameTestInfo again,
                                              net.minecraft.gametest.framework.GameTestRunner runner) {}
            });
        }

        /**
         * In a new world the chunks around the stage are still being made, and until they are, an entity that moves
         * into one of the stage's own chunks stands still there.
         */
        private void awaitEntityTicking() {
            long giveUp = System.nanoTime() + 30_000_000_000L;
            for (int x = (base.getX() - 7) >> 4; x <= (base.getX() + 7) >> 4; x++) {
                for (int z = (base.getZ() - 6) >> 4; z <= (base.getZ() + 18) >> 4; z++) {
                    BlockPos in = new BlockPos((x << 4) + 8, base.getY(), (z << 4) + 8);
                    while (!level.isPositionEntityTicking(in)) {
                        if (System.nanoTime() > giveUp) {
                            check(false, "chunk " + x + ", " + z + " never woke up");
                            return;
                        }
                        if (!level.getChunkSource().pollTask()) Thread.onSpinWait();
                    }
                }
            }
        }

        /** One player tick as the server runs it (a fake player's connection never does), so the items module sees it. */
        void tick() {
            if (player.isRemoved()) return;
            Vec3 at = player.position();
            float yaw = player.getYRot(), pitch = player.getXRot();
            player.doTick();
            // The arena takes whoever leaves its walls back to its spawn, and many stages lie above them.
            if (ArenaLayout.inBounds(at.x, at.y, at.z) || !player.position().equals(ArenaLayout.playerSpawn())) return;
            player.teleportTo(at.x, at.y, at.z);
            player.setYRot(yaw);
            player.setXRot(pitch);
        }

        /** For a fight in which the test's player isn't what is tested. A player who dies has the whole arena cleared, other tests' enemies too. */
        void cannotDie() {
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            player.setHealth(player.getMaxHealth());
        }

        void ride() {
            tick();
            HookEntity hook = HookEntity.live(player);
            if (hook == null || hook.mode() != HookEntity.Mode.REEL_PLAYER) return;
            HookMotion.reel(player, hook.position(), hook.onAnchor(), Vec3.ZERO);
            player.move(MoverType.SELF, player.getDeltaMovement());
        }

        void fire(Vec3 at) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemModule.HOOKSHOT.get()));
            player.lookAt(EntityAnchorArgument.Anchor.EYES, at);
            ItemModule.HOOKSHOT.get().press(player, player.getMainHandItem(), true);
        }

        void give(Passive passive, int count) {
            player.getInventory().add(new ItemStack(ItemModule.item(passive), count));
        }

        LivingEntity enemy(ResourceLocation id, Vec3 offset) {
            LivingEntity e = (LivingEntity) BuiltInRegistries.ENTITY_TYPE.get(id).create(level);
            Vec3 at = Vec3.atLowerCornerOf(base).add(0.5, 0, 0.5).add(offset);
            e.moveTo(at.x, at.y, at.z, 180f, 0f);
            if (e instanceof Mob mob) mob.setNoAi(true);
            level.addFreshEntity(e);
            made.add(e);
            return e;
        }

        /** What this stage put there. Gone with it: a bolt or a jump of the next test would go for whoever is left standing. */
        private final java.util.List<LivingEntity> made = new java.util.ArrayList<>();

        void sheetNoCrit() {
            Combat.api().stats(player).setModifier(KcIds.id("test_no_crit"), Stat.CRIT_CHANCE, com.killclaude.combat.StatSheet.Op.MULTIPLY, 0);
        }

        DamageResult hit(LivingEntity target, double amount) {
            return Combat.api().damage(DamageEvent.of(player, target, KcIds.id("test"), DamageEvent.Kind.MELEE, amount).hitStop(0));
        }

        double hurt(double amount) {
            return Combat.api().damage(DamageEvent.of(null, player, KcIds.id("test"), DamageEvent.Kind.MELEE, amount).noCrit().hitStop(0)).amount();
        }

        double stat(Stat stat) {
            return Combat.api().stats(player).get(stat);
        }

        double gun(String attribute) {
            AttributeInstance instance = player.getAttribute(BuiltInRegistries.ATTRIBUTE
                    .getHolder(ResourceLocation.fromNamespaceAndPath("irons_artifice", attribute)).orElseThrow());
            return instance.getModifiers().stream().mapToDouble(m -> m.amount()).sum();
        }

        void near(double got, double want, String what) {
            check(Math.abs(got - want) < 0.011, what + ": " + got + ", expected " + want);
        }

        void check(boolean ok, String message) {
            if (ok) return;
            KillClaude.LOGGER.error("[items] FAIL {}", message);
            helper.fail(message);
        }

        /** Stages that have begun and not ended. */
        private static int live;
        private boolean released;

        void done() {
            release();
            helper.succeed();
        }

        /** Takes away what this stage put there, its player too. Once, whoever asks. */
        void release() {
            if (released) return;
            released = true;
            live--;
            made.forEach(LivingEntity::discard);
            // And the coins of whoever fell here, which another test would count as its own.
            level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(base).inflate(24), e -> e.getItem().is(com.killclaude.items.ItemModule.TOKEN_COIN.get())).forEach(net.minecraft.world.entity.Entity::discard);
            if (player.getServer().getPlayerList().getPlayers().contains(player)) player.getServer().getPlayerList().remove(player);
        }
    }
}
