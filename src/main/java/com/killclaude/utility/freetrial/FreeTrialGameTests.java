package com.killclaude.utility.freetrial;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.loot.WeaponShrine;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.PackRules;
import com.killclaude.items.Tier;
import com.killclaude.items.swap.Swaps;
import com.killclaude.run.RunPack;
import com.killclaude.utility.UtilityItem;
import com.killclaude.utility.UtilityModule;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Free Trial (docs/UTILITIES.md). */
@GameTestHolder(KillClaude.MODID)
public final class FreeTrialGameTests {
    private FreeTrialGameTests() {}

    private static final String BATCH = "utility_freetrial";

    /** A player on a floor of their own in the arena, who ticks as a connected one does. */
    private static final class Stage {
        final GameTestHelper helper;
        final ServerLevel level;
        final BlockPos base = new BlockPos(0, 126, -10);
        final ServerPlayer player;
        boolean stays = true;

        Stage(GameTestHelper helper) {
            this.helper = helper;
            level = helper.getLevel().getServer().getLevel(KcIds.ARENA);
            int cx = base.getX() >> 4, cz = base.getZ() >> 4;
            for (int i = cx - 2; i <= cx + 2; i++) {
                for (int j = cz - 2; j <= cz + 3; j++) {
                    level.getChunk(i, j);
                    level.setChunkForced(i, j, true);
                }
            }
            for (int i = -6; i <= 6; i++) {
                for (int j = -5; j <= 14; j++) level.setBlock(base.offset(i, 0, j), Blocks.STONE.defaultBlockState(), 3);
            }
            GameProfile profile = new GameProfile(UUID.randomUUID(), "kc-test");
            CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
            player = new ServerPlayer(level.getServer(), helper.getLevel(), profile, ClientInformation.createDefault());
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            new EmbeddedChannel(connection);
            net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
            level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
            player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
            player.hasChangedDimension();
            player.setGameMode(GameType.ADVENTURE);
            player.getInventory().clearContent();
        }

        void tick() {
            if (!stays || player.isRemoved()) return;
            Vec3 at = player.position();
            player.doTick();
            if (player.level() == level && !player.position().equals(at)) player.teleportTo(at.x, at.y, at.z);
        }

        /** Ticks the player every tick, then runs {@code step} with the number of ticks passed. */
        void run(java.util.function.IntConsumer step) {
            int[] age = {0};
            helper.startSequence().thenWaitUntil(() -> {
                helper.runAfterDelay(1, () -> {
                    tick();
                    step.accept(++age[0]);
                });
                helper.fail("not done in time");
            });
        }

        /** Fills the slot with a utility and presses LMB on it. */
        void use(int slot, ItemStack stack) {
            player.getInventory().selected = slot;
            player.getInventory().setItem(slot, stack);
            ((UtilityItem) stack.getItem()).press(player, stack, false);
        }

        void done() {
            if (!player.isRemoved()) level.getServer().getPlayerList().remove(player);
            helper.succeed();
        }

        void check(boolean ok, String message) {
            if (ok) return;
            KillClaude.LOGGER.error("[test] FAIL {}", message);
            helper.fail(message);
        }
    }

    private static void start(Stage s, int count) {
        Loans.revoke(s.player);
        s.player.getInventory().clearContent();
        s.player.getCooldowns().removeCooldown(UtilityModule.FREE_TRIAL.get());
        s.use(4, new ItemStack(UtilityModule.FREE_TRIAL.get(), count));
    }

    private static ItemStack in(Stage s, int slot) {
        return s.player.getInventory().getItem(slot);
    }

    /** No lent stack anywhere on them or near them, and their two other Free Trials are back. */
    private static void gone(Stage s, String route) {
        Inventory inventory = s.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) s.check(!Loans.isLoan(inventory.getItem(i)), route + ": still lent in slot " + i);
        s.check(!Loans.isLoan(s.player.containerMenu.getCarried()), route + ": still lent on the cursor");
        s.check(inventory.countItem(UtilityModule.FREE_TRIAL.get()) == 2, route + ": " + inventory.countItem(UtilityModule.FREE_TRIAL.get()) + " Free Trials came back, not 2");
        s.check(Loans.left(s.player) == 0, route + ": the trial still runs");
    }

    /** A Legendary that is no gun lands in the slot, and after 10 s the other Free Trials are there again. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 300)
    public static void lendsForTenSeconds(GameTestHelper helper) {
        Stage s = new Stage(helper);
        s.check(Loans.pool().size() >= 2, "nothing to lend");
        for (WeaponLoot.Entry entry : Loans.pool()) s.check(!GunKit.isGun(entry.stack().get()), "a gun can be lent: " + entry.id());
        start(s, 3);
        ItemStack lent = in(s, 4);
        s.check(Loans.isLoan(lent) && lent.getCount() == 1 && WeaponLoot.isWeapon(lent) && ItemTiers.of(lent) == Tier.LEGENDARY, "lent " + lent);
        s.check(Loans.left(s.player) == Loans.TICKS && WeaponLoot.carried(s.player) == 0, "not running, or it counts as theirs");
        // Not another while one runs.
        ItemStack more = new ItemStack(UtilityModule.FREE_TRIAL.get(), 1);
        s.use(5, more);
        s.check(more.getCount() == 1 && Loans.isLoan(in(s, 4)), "a second trial started");
        s.player.getInventory().setItem(5, ItemStack.EMPTY);
        s.player.getInventory().selected = 4;
        s.run(age -> {
            if (age == Loans.TICKS - 5) s.check(Loans.isLoan(in(s, 4)), "it went early");
            if (age == Loans.TICKS + 3) {
                gone(s, "expiry");
                s.check(in(s, 4).is(UtilityModule.FREE_TRIAL.get()) && in(s, 4).getCount() == 2, "not back in its slot: " + in(s, 4));
                s.done();
            }
        });
    }

    /** Every way there is to hold on to it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void cannotBeKept(GameTestHelper helper) {
        Stage s = new Stage(helper);
        Inventory inventory = s.player.getInventory();

        start(s, 3);
        ItemStack lent = in(s, 4);
        s.check(WeaponShrine.noUpdate(lent, 3) != null && WeaponShrine.noGamble(lent) != null, "the shrine takes it");
        s.check(!Swaps.replaces(s.player, new ItemStack(UtilityModule.GREP.get()), 4), "it can be swapped out");
        s.check(PackRules.isLocked(s.player, 4) && !PackRules.mayGo(s.player, 20, lent), "it can be moved out of the hotbar");

        // Q.
        s.player.drop(false);
        s.check(Loans.isLoan(in(s, 4)), "the drop key took it: " + in(s, 4));
        // Thrown out of the inventory screen.
        ItemStack thrown = inventory.removeItemNoUpdate(4);
        s.player.drop(thrown, true);
        s.check(inventory.countItem(thrown.getItem()) == 1, "thrown out of a screen");

        // Into the world some other way.
        ItemEntity lying = new ItemEntity(s.level, s.player.getX(), s.player.getY(), s.player.getZ(), in(s, 4).copy());
        s.level.addFreshEntity(lying);
        s.check(!Loans.isLoan(lying.getItem()), "an entity holds it");
        lying.discard();

        // A save.
        RunPack pack = RunPack.of(s.player);
        ListCheck.noLoan(s, pack);
        s.check(Loans.isLoan(in(s, 4)), "saving took it early");

        // Death.
        NeoForge.EVENT_BUS.post(new LivingDeathEvent(s.player, s.player.damageSources().generic()));
        gone(s, "death");

        // The pack of the save.
        pack.giveTo(s.player);
        gone(s, "load");

        // What a crash left in the player's file: the stack as it was, with no trial running.
        start(s, 3);
        ItemStack stale = in(s, 4).copy();
        Loans.revoke(s.player);
        inventory.setItem(4, stale);
        s.tick();
        gone(s, "crash");

        // On the cursor when it ends.
        start(s, 3);
        s.player.containerMenu.setCarried(inventory.removeItemNoUpdate(4));
        Loans.revoke(s.player);
        s.check(!Loans.isLoan(s.player.containerMenu.getCarried()), "cursor: still lent");
        gone(s, "cursor");

        // An emptied inventory ends the trial and gives nothing.
        start(s, 3);
        inventory.clearContent();
        s.tick();
        s.check(Loans.left(s.player) == 0 && inventory.isEmpty(), "a wiped inventory got something back");

        // Another dimension.
        start(s, 3);
        s.player.teleportTo(s.level.getServer().getLevel(Level.OVERWORLD), 0.5, 200, 0.5, Set.of(), 0f, 0f);
        gone(s, "dimension");
        s.player.teleportTo(s.level, s.base.getX() + 0.5, s.base.getY() + 1, s.base.getZ() + 0.5, Set.of(), 0f, 0f);
        s.player.hasChangedDimension();

        // A lost connection, before anything writes them down.
        start(s, 3);
        s.check(Loans.isLoan(in(s, 4)), "nothing lent before the disconnect");
        s.level.getServer().getPlayerList().remove(s.player);
        gone(s, "disconnect");
        s.done();
    }

    private static final class ListCheck {
        static void noLoan(Stage s, RunPack pack) {
            var saved = pack.inventory();
            int trials = 0;
            for (int i = 0; i < saved.size(); i++) {
                ItemStack stack = ItemStack.parse(s.player.registryAccess(), saved.getCompound(i)).orElse(ItemStack.EMPTY);
                s.check(!Loans.isLoan(stack), "a save holds the loan");
                if (stack.is(UtilityModule.FREE_TRIAL.get())) trials += stack.getCount();
            }
            s.check(trials == 2, "the save holds " + trials + " Free Trials");
        }
    }
}
