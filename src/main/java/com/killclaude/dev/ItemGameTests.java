package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.DamageResult;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.combat.Stat;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.director.LootRolls;
import com.killclaude.enemy.EnemyProjectiles;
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
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.block.RoomBlocks;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.item.ItemStack;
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

    /** Fired at an anchor, the hook bites, reels the player in, and lets go on release. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void hookshotReelsToAnchor(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 70, -10));
        BlockPos anchor = s.base.offset(0, 6, 14);
        s.level.setBlock(anchor, RoomBlocks.GRAPPLE_ANCHOR.get().defaultBlockState(), 3);
        s.fire(Vec3.atCenterOf(anchor));
        helper.onEachTick(s::ride);
        helper.runAtTickTime(40, () -> {
            HookEntity hook = HookEntity.live(s.player);
            double left = HookMotion.chest(s.player).distanceTo(Vec3.atCenterOf(anchor));
            s.check(hook != null && hook.mode() == HookEntity.Mode.REEL_PLAYER, "the hook is not holding");
            s.check(left < 2.5, "still " + left + " blocks from the anchor");
            ItemModule.HOOKSHOT.get().release(s.player, s.player.getMainHandItem(), true, 30);
        });
        helper.runAtTickTime(50, () -> {
            s.check(HookEntity.live(s.player) == null, "the hook never came back");
            s.done();
        });
    }

    /** A shot a little off still finds the anchor; speed on the rope is kept on letting go, and a rested hang has none. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void hookshotForgivesAndThrows(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-16, 94, -10));
        BlockPos anchor = s.base.offset(0, 6, 14);
        s.level.setBlock(anchor, RoomBlocks.GRAPPLE_ANCHOR.get().defaultBlockState(), 3);
        s.fire(Vec3.atCenterOf(anchor).add(1.6, 0, 0));
        double[] fastest = {0};
        helper.onEachTick(() -> {
            s.ride();
            fastest[0] = Math.max(fastest[0], s.player.getDeltaMovement().length());
        });
        helper.runAtTickTime(30, () -> {
            HookEntity hook = HookEntity.live(s.player);
            s.check(hook != null && hook.mode() == HookEntity.Mode.REEL_PLAYER, "a near miss did not hold");
            s.check(fastest[0] > 1.1, "top speed only " + fastest[0]);
            Vec3 thrown = HookMotion.release(new Vec3(0, 0.5, 1.2), Vec3.ZERO, false);
            s.near(thrown.z, 1.2, "speed kept forward");
            s.check(thrown.y > 0.5, "no lift");
            s.near(HookMotion.release(Vec3.ZERO, Vec3.ZERO, false).length(), 0, "speed after a rested hang");
            s.near(HookMotion.release(Vec3.ZERO, Vec3.ZERO, true).y, HookMotion.JUMP_MIN_UP, "jump off a rested hang");
            s.done();
        });
    }

    /** Plain stone gives no hold. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void hookshotSlipsOffStone(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 78, -10));
        s.level.setBlock(s.base.offset(0, 2, 8), Blocks.STONE.defaultBlockState(), 3);
        s.fire(Vec3.atCenterOf(s.base.offset(0, 2, 8)));
        boolean[] held = {false};
        helper.onEachTick(() -> {
            HookEntity hook = HookEntity.live(s.player);
            if (hook != null && hook.mode() == HookEntity.Mode.REEL_PLAYER) held[0] = true;
        });
        helper.runAtTickTime(25, () -> {
            s.check(!held[0], "the hook held on to stone");
            s.check(HookEntity.live(s.player) == null, "the hook never came back");
            s.done();
        });
    }

    /** A Token is light: it comes to the player, who stays put. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void hookshotPullsToken(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 86, -10));
        LivingEntity token = s.enemy(KcIds.TOKEN, new Vec3(0, 1, 11));
        ((Mob) token).setNoAi(false); // a mob without AI ignores its velocity
        double before = token.distanceTo(s.player);
        s.fire(token.getBoundingBox().getCenter());
        double[] nearest = {before};
        helper.onEachTick(() -> nearest[0] = Math.min(nearest[0], token.distanceTo(s.player)));
        // On foot a Token covers under 5 blocks in this time.
        helper.runAtTickTime(20, () -> {
            s.check(token.getHealth() < token.getMaxHealth(), "the hook did not hurt the Token");
            s.check(nearest[0] < 4, "Token only came from " + before + " to " + nearest[0]);
            token.discard();
            s.done();
        });
    }

    /** The open Sable question (ROOM_KIT): the hook grips a body where it is, and a light one comes over. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void hookshotGripsSableBody(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 94, -10));
        BlockPos at = s.base.offset(0, 1, 10);
        s.level.setBlock(at, Blocks.OAK_PLANKS.defaultBlockState(), 3);
        UUID crate = SableBridge.assemble(s.level, at, at, at, "kc_test_hook_crate");
        s.check(crate != null, "no crate");
        helper.runAtTickTime(10, () -> s.fire(SableBridge.position(s.level, crate)));
        double[] nearest = {100};
        boolean[] strayed = {false};
        helper.onEachTick(() -> {
            Vec3 p = SableBridge.position(s.level, crate);
            if (p != null) nearest[0] = Math.min(nearest[0], p.distanceTo(s.player.position()));
            HookEntity hook = HookEntity.live(s.player);
            if (hook != null && hook.distanceTo(s.player) > 40) strayed[0] = true;
        });
        helper.runAtTickTime(70, () -> {
            SableBridge.removeNamed(s.level, "kc_test_hook_crate");
            s.check(!strayed[0], "the hook went to the body's plot");
            s.check(nearest[0] < 5, "the crate only came within " + nearest[0]);
            s.done();
        });
    }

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

    /** Two finds of the same thing share a slot, whatever they came from. Only weapons and armour take one each. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void lootStacks(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(0, 70, -30));
        // Rolled for nobody in particular: someone without a gun is never offered what only helps guns.
        java.util.Map<net.minecraft.world.item.Item, ItemStack> found = new java.util.HashMap<>();
        for (LootRolls.Kind kind : LootRolls.Kind.values()) {
            if (kind == LootRolls.Kind.WEAPON) continue;
            for (int tier = 1; tier <= 3; tier++) {
                for (long seed = 0; seed < 150; seed++) {
                    ItemStack stack = LootRolls.one(null, kind, tier, seed * 7919 + tier);
                    if (stack.isEmpty() || stack.getItem() instanceof net.minecraft.world.item.ArmorItem) continue;
                    ItemStack before = found.putIfAbsent(stack.getItem(), stack);
                    s.check(stack.getMaxStackSize() > 1, stack + " takes a slot each");
                    s.check(before == null || ItemStack.isSameItemSameComponents(before, stack), "two finds of " + stack + " differ");
                }
            }
        }
        for (ItemStack stack : found.values()) {
            boolean tagged = !com.killclaude.items.BuildTag.of(stack).isEmpty();
            s.check(tagged == (stack.getItem() instanceof com.killclaude.items.PassiveItem), stack + (tagged ? " has tags" : " has no tags"));
        }
        for (Passive passive : Passive.values()) s.check(found.containsKey(ItemModule.item(passive)), passive.id + " never came up");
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
        s.check(s.gun("ammo_consume_chance") > -0.75, "ammo is all but free: " + s.gun("ammo_consume_chance"));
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
        s.check(worth == 3, "a Cursor is worth " + worth);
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

    /** Hotfix heals at once; Patch ticks and is knocked off by orange only; the bracelet halves the excess. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void healingAndBracelet(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(0, 102, -10));
        s.player.getFoodData().setFoodLevel(10); // no natural regen in the numbers
        s.tick();
        s.player.setHealth(5);
        ItemStack hotfix = new ItemStack(ItemModule.HOTFIX.get(), 2);
        hotfix.finishUsingItem(s.level, s.player);
        s.near(s.player.getHealth(), 10, "after a Hotfix");
        s.check(hotfix.getCount() == 1, "the Hotfix was not used up");

        // A new player can't be hurt for its first 60 ticks.
        helper.runAtTickTime(70, () -> {
            s.give(Passive.RATE_LIMIT_BRACELET, 1);
            s.tick();
            s.near(s.hurt(7), 6.5, "a 7 damage hit with the bracelet");
            s.player.setHealth(5);
            new ItemStack(ItemModule.PATCH.get()).finishUsingItem(s.level, s.player);
            for (int i = 0; i < 41; i++) s.tick();
            s.near(s.player.getHealth(), 8, "after two seconds of Patch");
            s.hurtBy(ProjectileColor.PURPLE);
            float afterPurple = s.player.getHealth();
            for (int i = 0; i < 20; i++) s.tick();
            s.near(s.player.getHealth(), afterPurple + 1, "Patch after a purple hit");
            s.hurtBy(ProjectileColor.ORANGE);
            float afterOrange = s.player.getHealth();
            for (int i = 0; i < 40; i++) s.tick();
            s.near(s.player.getHealth(), afterOrange, "Patch after an orange hit");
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
        s.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemModule.HEART_CONTAINER.get()));
        ItemModule.HEART_CONTAINER.get().use(s.level, s.player, InteractionHand.MAIN_HAND);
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
        for (Passive passive : Passive.values()) s.check(ids.contains("item/" + passive.id), passive.id + " is not in the loot");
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
        s.check(passive, "60 chests without a passive");
        s.check(piece, "60 hidden chests without a Heart Piece");
        s.done();
    }

    // --- helpers --------------------------------------------------------------------------------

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
            for (int x = -7; x <= 7; x++) {
                for (int z = -6; z <= 18; z++) {
                    level.setBlock(base.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 3);
                    for (int y = 1; y <= 7; y++) level.setBlock(base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
            this.player = fakePlayer(helper.getLevel());
            player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
            player.hasChangedDimension();
            player.setGameMode(GameType.ADVENTURE);
            tick();
        }

        /** One player tick as the server runs it (a fake player's connection never does), so the items module sees it. */
        void tick() {
            if (!player.isRemoved()) player.doTick();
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
            return e;
        }

        void sheetNoCrit() {
            Combat.api().stats(player).setModifier(KcIds.id("test_no_crit"), Stat.CRIT_CHANCE, com.killclaude.combat.StatSheet.Op.MULTIPLY, 0);
        }

        DamageResult hit(LivingEntity target, double amount) {
            return Combat.api().damage(DamageEvent.of(player, target, KcIds.id("test"), DamageEvent.Kind.MELEE, amount).hitStop(0));
        }

        double hurt(double amount) {
            return Combat.api().damage(DamageEvent.of(null, player, KcIds.id("test"), DamageEvent.Kind.MELEE, amount).noCrit().hitStop(0)).amount();
        }

        void hurtBy(ProjectileColor color) {
            var shot = EnemyProjectiles.spawn(level, null, player.position().add(0, 30, 0), new Vec3(0, 1, 0), 1, color, 1f, KcIds.id("test"), 200);
            Combat.api().damage(DamageEvent.of(null, player, KcIds.id("test"), DamageEvent.Kind.RANGED, 1).direct(shot).noCrit().hitStop(0));
            shot.discard();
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

        void done() {
            player.getServer().getPlayerList().remove(player);
            helper.succeed();
        }
    }

    private static ServerPlayer fakePlayer(ServerLevel level) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), "kc-items");
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }
}
