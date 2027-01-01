package com.killclaude.utility.sudo;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.spell.wand.Wands;
import com.killclaude.utility.UtilityItem;
import com.killclaude.utility.UtilityModule;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import io.redspace.irons_artifice.item.GunItem;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** sudo (docs/UTILITIES.md). */
@GameTestHolder(KillClaude.MODID)
public final class SudoGameTests {
    private SudoGameTests() {}

    private static final String BATCH = "utility_sudo";

    /** A player on a floor of their own in the arena, who ticks as a connected one does. */
    private static final class Stage {
        final GameTestHelper helper;
        final ServerLevel level;
        final BlockPos base = new BlockPos(-20, 126, -10);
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

    private static ItemStack emptied(ItemStack gun) {
        GunItem.setMagazine(gun, GunItem.getMagazine(gun).with(0));
        return gun;
    }

    /** Guns stay full, a wand's big spell is back at once, a melee special starts no recharge; after 8 s all of that stops. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void rootLastsEightSeconds(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ItemStack gun = emptied(GunKit.artificeArsenal().getFirst());
        ItemStack wand = new ItemStack(Wands.SPARK_WAND.get());
        MeleeItem blade = MeleeModule.PING.get();
        s.player.getInventory().setItem(1, gun);
        s.player.getInventory().setItem(2, wand);
        s.player.getInventory().setItem(3, new ItemStack(blade));
        Wands.SPARK_WAND.get().press(s.player, wand, true);
        s.check(wand.has(SpellModule.RECHARGE.get()), "no recharge to start with");
        s.player.getCooldowns().addCooldown(blade, 500);
        ItemStack sudo = new ItemStack(UtilityModule.SUDO.get(), 2);
        s.use(0, sudo);
        s.check(Sudo.active(s.player) && sudo.getCount() == 1, "sudo did not start, or was not used up");
        s.check(!wand.has(SpellModule.RECHARGE.get()) && !s.player.getCooldowns().isOnCooldown(blade), "what was recharging is not ready");
        s.check(GunKit.loaded(gun) == GunKit.magazineCapacity(gun), "the gun was not filled");
        s.player.getCooldowns().removeCooldown(UtilityModule.SUDO.get());
        ((UtilityItem) sudo.getItem()).press(s.player, sudo, false);
        s.check(sudo.getCount() == 1, "a second sudo was used up while one ran");
        boolean[] pressed = {false}, recharged = {false};
        s.run(age -> {
            if (age == 10) {
                emptied(gun);
                Wands.SPARK_WAND.get().press(s.player, wand, true);
                // Its special, to the end, as holding RMB does.
                s.player.getInventory().selected = 3;
                blade.press(s.player, s.player.getMainHandItem(), true);
                pressed[0] = true;
            }
            if (age == 12) s.check(GunKit.loaded(gun) == GunKit.magazineCapacity(gun) && !wand.has(SpellModule.RECHARGE.get()), "not kept ready");
            if (pressed[0] && age > 10 && age < 80) {
                blade.heldTick(s.player, s.player.getMainHandItem(), 0, 0);
                s.check(!s.player.getCooldowns().isOnCooldown(blade), "a special started a recharge under sudo, tick " + age);
            }
            if (age == Sudo.TICKS + 5) {
                s.check(!Sudo.active(s.player) && Sudo.left(s.player) == 0, "sudo did not end");
                emptied(gun);
                Wands.SPARK_WAND.get().press(s.player, wand, true);
            }
            if (age == Sudo.TICKS + 8) {
                s.check(GunKit.loaded(gun) == 0, "the gun is still being filled");
                s.check(wand.has(SpellModule.RECHARGE.get()), "the wand still recharges at once");
                blade.press(s.player, s.player.getMainHandItem(), true);
            }
            if (age >= Sudo.TICKS + 8 && age < Sudo.TICKS + 80) {
                blade.heldTick(s.player, s.player.getMainHandItem(), 0, 0);
                recharged[0] |= s.player.getCooldowns().isOnCooldown(blade);
            }
            if (age == Sudo.TICKS + 80) {
                s.check(recharged[0], "the special has no recharge after sudo");
                s.done();
            }
        });
    }

    /** Death and the lost connection end it at once. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void rootDoesNotOutliveItsOwner(GameTestHelper helper) {
        Stage s = new Stage(helper);
        s.use(0, new ItemStack(UtilityModule.SUDO.get()));
        NeoForge.EVENT_BUS.post(new LivingDeathEvent(s.player, s.player.damageSources().generic()));
        s.check(!Sudo.active(s.player), "it outlived a death");
        s.player.getCooldowns().removeCooldown(UtilityModule.SUDO.get());
        s.use(0, new ItemStack(UtilityModule.SUDO.get()));
        s.check(Sudo.active(s.player), "it did not start again");
        s.level.getServer().getPlayerList().remove(s.player);
        s.check(Sudo.left(s.player) == 0, "it outlived the connection");
        s.done();
    }
}
