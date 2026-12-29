package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.combat.Stat;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.director.LootRolls;
import com.killclaude.items.Hotfix;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemTuning;
import com.killclaude.items.Passive;
import com.killclaude.items.Hearts;
import com.killclaude.items.RunItems;
import com.killclaude.run.RunPack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Hotfix, what fills and improves it, and its three passives (COMBAT §2.9). */
@GameTestHolder(KillClaude.MODID)
public final class HotfixGameTests {
    private HotfixGameTests() {}

    private static final String BATCH = "hotfix";

    private static Stage stage(GameTestHelper helper, BlockPos at) {
        Stage s = new Stage(helper, at);
        s.player.getFoodData().setFoodLevel(10); // no natural regen in the numbers
        s.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemModule.HOTFIX.get()));
        s.tick();
        return s;
    }

    /** A little longer than a drink takes. */
    private static final int DRINK = ItemTuning.HOTFIX_USE_TICKS + 5;

    /** Holds the use button for this many ticks and lets go, as the game does it for a real player. */
    private static void hold(Stage s, int ticks) {
        s.player.gameMode.useItem(s.player, s.level, s.player.getMainHandItem(), InteractionHand.MAIN_HAND);
        for (int i = 0; i < ticks; i++) s.tick();
        s.player.releaseUsingItem();
        for (int i = 0; i < ItemTuning.HOTFIX_COOLDOWN + 1; i++) s.tick();
    }

    private static void give(Stage s, ItemStack stack) {
        s.player.getInventory().add(stack);
        s.tick();
    }

    private static List<ItemEntity> lying(Stage s) {
        return s.level.getEntitiesOfClass(ItemEntity.class, s.player.getBoundingBox().inflate(3), ItemEntity::isAlive);
    }

    private static void charges(Stage s, int want, String when) {
        s.check(Hotfix.charges(s.player) == want, Hotfix.charges(s.player) + " charges " + when + ", expected " + want);
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void drinkToHeal(GameTestHelper helper) {
        Stage s = stage(helper, new BlockPos(0, 70, -10));
        s.player.setHealth(5);
        hold(s, 6);
        charges(s, 3, "after letting go early");
        s.near(s.player.getHealth(), 5, "health after letting go early");
        hold(s, DRINK);
        charges(s, 2, "after one drink");
        s.near(s.player.getHealth(), 11, "health after one use");
        s.player.setHealth(20);
        hold(s, DRINK);
        charges(s, 2, "after a press at full health");
        for (int i = 0; i < 3; i++) {
            s.player.setHealth(2);
            hold(s, DRINK);
        }
        charges(s, 0, "when it is empty");
        s.near(s.player.getHealth(), 2, "health after pressing an empty one");
        s.check(s.player.getMainHandItem().is(ItemModule.HOTFIX.get()), "an empty Hotfix is gone");
        s.done();
    }

    /** A Patch is a charge, then healing, then something for a friend. An Update never goes past the last version. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void patchesAndUpdates(GameTestHelper helper) {
        Stage s = stage(helper, new BlockPos(0, 78, -10));
        s.player.setHealth(5);
        hold(s, DRINK);
        give(s, new ItemStack(ItemModule.PATCH.get()));
        charges(s, 3, "after a Patch");
        s.near(s.player.getHealth(), 11, "health after a Patch that gave a charge");
        give(s, new ItemStack(ItemModule.PATCH.get()));
        s.near(s.player.getHealth(), 17, "health after a Patch with nothing to charge");
        give(s, new ItemStack(ItemModule.PATCH.get(), 3));
        s.near(s.player.getHealth(), 20, "health after three more");
        s.check(s.player.getInventory().countItem(ItemModule.PATCH.get()) == 0, "Patches stayed in the pack");
        s.check(lying(s).stream().mapToInt(e -> e.getItem().getCount()).sum() == 2, "left on the ground: " + lying(s));
        lying(s).forEach(ItemEntity::discard);

        int[] capacity = {3, 4, 4, 5};
        for (int version = 2; version <= 5; version++) {
            give(s, new ItemStack(ItemModule.UPDATE.get()));
            s.check(Hotfix.version(s.player) == version, "version " + Hotfix.version(s.player) + ", expected " + version);
            charges(s, capacity[version - 2], "at version " + version);
        }
        give(s, new ItemStack(ItemModule.UPDATE.get()));
        s.check(Hotfix.version(s.player) == ItemTuning.HOTFIX_VERSIONS && lying(s).size() == 1, "an Update too many was used up");
        lying(s).forEach(ItemEntity::discard);
        s.player.setHealth(1);
        hold(s, DRINK);
        s.near(s.player.getHealth(), 15, "health after version 5");

        // Everything it knows survives leaving a run and coming back.
        RunPack pack = RunPack.of(s.player);
        s.player.getInventory().clearContent();
        pack.giveTo(s.player);
        s.check(Hotfix.version(s.player) == 5 && Hotfix.charges(s.player) == 4, "came back as version " + Hotfix.version(s.player) + " with " + Hotfix.charges(s.player));
        // A stack from before it had charges, and a second one.
        s.player.getInventory().add(new ItemStack(ItemModule.HOTFIX.get()));
        s.tick();
        s.check(s.player.getInventory().countItem(ItemModule.HOTFIX.get()) == 1 && Hotfix.version(s.player) == 5, "two Hotfixes did not become one");
        s.player.getInventory().clearContent();
        give(s, new ItemStack(ItemModule.PATCH.get()));
        s.check(Hotfix.version(s.player) == 1 && Hotfix.charges(s.player) == 1, "no Hotfix came with the first Patch");
        s.done();
    }

    /** From the ground, with every slot taken, and only what is meant for this player. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void patchFromTheGround(GameTestHelper helper) {
        Stage s = stage(helper, new BlockPos(0, 86, -10));
        s.player.setHealth(8);
        hold(s, DRINK);
        for (int i = 0; i < 36; i++) if (s.player.getInventory().getItem(i).isEmpty()) s.player.getInventory().setItem(i, new ItemStack(ItemModule.item(Passive.HEADROOM), 64));
        s.player.setHealth(s.player.getMaxHealth());
        ItemEntity patches = new ItemEntity(s.level, s.player.getX(), s.player.getY(), s.player.getZ(), new ItemStack(ItemModule.PATCH.get(), 2));
        s.level.addFreshEntity(patches);
        patches.setTarget(UUID.randomUUID());
        patches.setNoPickUpDelay();
        patches.playerTouch(s.player);
        charges(s, 2, "after touching someone else's Patch");
        patches.setTarget(null);
        patches.playerTouch(s.player);
        charges(s, 3, "with a full pack");
        s.check(patches.isAlive() && patches.getItem().getCount() == 1, "the second Patch is not there for a friend");
        patches.discard();
        s.done();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void betterHealing(GameTestHelper helper) {
        Stage s = stage(helper, new BlockPos(0, 94, -10));
        ServerPlayer friend = TestKit.fakePlayer(helper.getLevel());
        friend.teleportTo(s.level, s.player.getX() + 2, s.player.getY(), s.player.getZ(), Set.of(), 0f, 0f);
        friend.hasChangedDimension();
        friend.setGameMode(GameType.ADVENTURE);
        friend.getFoodData().setFoodLevel(10);
        friend.doTick();
        // New players can't be hurt for their first 60 ticks.
        helper.runAtTickTime(70, () -> {
            give(s, new ItemStack(ItemModule.item(Passive.BACKPORT), 2));
            s.player.setHealth(4);
            friend.setHealth(4);
            hold(s, DRINK);
            for (int i = 0; i < 90; i++) {
                s.tick();
                friend.doTick();
            }
            s.near(friend.getHealth(), 12, "a friend after Backport");
            s.near(s.player.getHealth(), 18, "the owner after Backport");
            TestKit.leave(friend);

            s.player.getInventory().clearOrCountMatchingItems(stack -> stack.is(ItemModule.item(Passive.BACKPORT)), -1, s.player.inventoryMenu.getCraftSlots());
            ItemStack gun = ArtificeBridge.loadedForTest(GunBuilds.create("token_stream"), 1);
            s.player.getInventory().setItem(3, gun);
            s.player.getInventory().setItem(4, new ItemStack(SpellModule.EMBER_WAND.get()));
            s.player.getCooldowns().addCooldown(SpellModule.EMBER_WAND.get(), 200);
            give(s, new ItemStack(ItemModule.item(Passive.HOT_RELOAD)));
            s.player.setHealth(4);
            hold(s, DRINK);
            ItemStack loaded = s.player.getInventory().getItem(3);
            s.check(ArtificeBridge.magazineCount(loaded) == GunKit.magazineCapacity(loaded), "the gun holds " + ArtificeBridge.magazineCount(loaded));
            s.check(!s.player.getCooldowns().isOnCooldown(SpellModule.EMBER_WAND.get()), "the wand is not ready");
            s.near(s.stat(Stat.ATTACK_SPEED), 1.3, "attack speed");
            for (int i = 0; i < 110; i++) s.tick();
            s.near(s.stat(Stat.ATTACK_SPEED), 1, "attack speed afterwards");
            s.near(s.gun("fire_rate"), 0, "fire rate afterwards");

            give(s, new ItemStack(ItemModule.item(Passive.ROLLBACK)));
            charges(s, 1, "before the last hit");
            s.player.setHealth(3);
            s.hurt(2);
            s.near(s.player.getHealth(), 1, "health after a hit that doesn't kill");
            s.hurt(50);
            s.check(s.player.isAlive(), "died with a charge and a Rollback");
            s.near(s.player.getHealth(), 4, "health after a Rollback");
            charges(s, 0, "after a Rollback");
            s.hurt(50);
            s.near(s.player.getHealth(), 4, "health in the moment after");
            s.done();
        });
    }

    /** Only chests give Updates, nobody at the last version gets one, and nothing else heals. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void healingLoot(GameTestHelper helper) {
        Stage s = stage(helper, new BlockPos(0, 102, -10));
        int updates = 0, bigUpdates = 0;
        for (int i = 0; i < 600; i++) {
            ItemStack dropped = LootRolls.one(s.player, LootRolls.Kind.HEALING, 1 + i % 3, i);
            s.check(dropped.is(ItemModule.PATCH.get()), "an enemy dropped " + dropped);
            for (ItemStack stack : LootRolls.roll(s.player, LootRolls.Source.SMALL_CHEST, 1, i)) if (stack.is(ItemModule.UPDATE.get())) updates++;
        }
        s.check(updates > 30 && updates < 120, updates + " Updates in 600 small chests");
        medical(s, 1, 4);
        for (int i = 0; i < 4; i++) give(s, new ItemStack(ItemModule.UPDATE.get()));
        for (int i = 0; i < 600; i++) {
            for (ItemStack stack : LootRolls.roll(s.player, LootRolls.Source.SMALL_CHEST, 1, i)) if (stack.is(ItemModule.UPDATE.get())) bigUpdates++;
        }
        s.check(bigUpdates == 0, bigUpdates + " Updates for someone who has them all");
        medical(s, 0, 6);
        s.done();
    }

    /** What every medical chest holds, besides a Heart Piece now and then. */
    private static void medical(Stage s, int updates, int patches) {
        for (int i = 0; i < 100; i++) {
            List<ItemStack> chest = LootRolls.roll(s.player, LootRolls.Source.MEDICAL_CHEST, 1, i);
            s.check(count(chest, ItemModule.UPDATE.get()) == updates && count(chest, ItemModule.PATCH.get()) == patches, "a medical chest held " + chest);
        }
    }

    private static int count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /** More hearts than ten are back before anything can count as hurt, or the Patches at your feet are used up for nothing. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void backWithEveryHeart(GameTestHelper helper) {
        Stage s = stage(helper, new BlockPos(0, 70, 170));
        Hearts.addContainer(s.player);
        s.player.getInventory().add(new ItemStack(ItemModule.item(Passive.HEADROOM), 2));
        zoneTick(s);
        zoneTick(s);
        s.player.setHealth(s.player.getMaxHealth());
        float full = s.player.getHealth();
        s.check(full == 28, "a container and two Headrooms make " + full);
        RunPack pack = RunPack.of(s.player);
        s.player.getInventory().clearContent();
        RunItems.reset(s.player);
        zoneTick(s);
        s.check(s.player.getMaxHealth() == 20, "without them " + s.player.getMaxHealth());

        pack.giveTo(s.player);
        s.near(s.player.getHealth(), full, "health on coming back");
        s.player.getInventory().add(new ItemStack(ItemModule.PATCH.get(), 2));
        zoneTick(s);
        zoneTick(s);
        s.near(s.player.getHealth(), full, "health a moment later");
        s.check(lying(s).stream().filter(e -> e.getOwner() == s.player).mapToInt(e -> e.getItem().getCount()).sum() == 2, "Patches were used up on coming back: " + lying(s));
        lying(s).forEach(ItemEntity::discard);
        s.done();
    }

    private static void zoneTick(Stage s) {
        s.tick();
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(s.player));
    }
}
