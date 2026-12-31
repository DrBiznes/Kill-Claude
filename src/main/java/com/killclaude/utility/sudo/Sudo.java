package com.killclaude.utility.sudo;

import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.reply.ReplyModule;
import com.killclaude.combat.spell.SpellItems;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.thrown.ThrownModule;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitModule;
import com.killclaude.rooms.content.frontier.FrontierModule;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Who has root (docs/UTILITIES.md): guns stay full, a wand's big spell is back at once, and a melee special starts no recharge
 * ({@code ActionItem.rechargeCooldown} and the Blade ask {@link #active}). Only a line in this map, never saved, so no way out of a run
 * can leave anyone with it. A magazine that is full when it ends stays full. Server thread only.
 */
public final class Sudo {
    private Sudo() {}

    public static final int TICKS = 160;

    /** By player: the server tick it ends at. */
    private static final Map<UUID, Integer> ENDS = new HashMap<>();

    public static boolean active(ServerPlayer player) {
        Integer end = ENDS.get(player.getUUID());
        return end != null && player.server.getTickCount() < end;
    }

    /** Ticks left, 0 without it. */
    public static int left(ServerPlayer player) {
        Integer end = ENDS.get(player.getUUID());
        return end == null ? 0 : Math.max(0, end - player.server.getTickCount());
    }

    static void start(ServerPlayer player) {
        ENDS.put(player.getUUID(), player.server.getTickCount() + TICKS);
        readySpecials(player);
        keep(player);
        TimerPayload.send(player, TimerPayload.SUDO, TICKS, TICKS);
        TimerPayload.title(player, Component.translatable("killclaude.sudo.title").withStyle(ChatFormatting.GOLD),
                Component.translatable("killclaude.sudo.sub", TICKS / 20));
        KitFx.sound(player, SoundEvents.BEACON_ACTIVATE, 1.6f, 1.6f);
        KitFx.sound(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.2f);
        KitFx.particles(player.serverLevel(), ParticleTypes.TOTEM_OF_UNDYING, player.position().add(0, 1, 0), 40, 0.4, 0.4);
    }

    /** It is over, or whatever ends it early. */
    public static void end(ServerPlayer player) {
        if (ENDS.remove(player.getUUID()) == null) return;
        TimerPayload.send(player, TimerPayload.SUDO, 0, TICKS);
        player.playNotifySound(SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.2f, 1.4f);
        player.displayClientMessage(Component.translatable("killclaude.sudo.over"), true);
    }

    /** What was already recharging is ready too. */
    private static void readySpecials(ServerPlayer player) {
        var cooldowns = player.getCooldowns();
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof MeleeItem || stack.is(ReplyModule.REPLY_ALL.get()) || stack.is(ThrownModule.THROW_EXCEPTION.get())) {
                cooldowns.removeCooldown(stack.getItem());
            }
        }
        KitModule.readyRising(player);
    }

    /** Every tick while it lasts, so that a gun or a wand picked up meanwhile has it too. */
    private static void keep(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            // The shooting gallery's lent gun keeps its reload: it is part of that game's score.
            if (GunKit.isGun(stack) && !stack.is(FrontierModule.PEA_SHOOTER.get())) {
                if (GunKit.loaded(stack) < GunKit.magazineCapacity(stack)) GunKit.fill(stack);
            } else if (stack.getItem() instanceof SpellItems.WandItem) {
                stack.remove(SpellModule.RECHARGE.get());
            }
        }
    }

    static void init(IEventBus gameBus) {
        gameBus.addListener((PlayerTickEvent.Post event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player) || !ENDS.containsKey(player.getUUID())) return;
            if (!active(player) || !player.isAlive() || player.isSpectator()) end(player);
            else keep(player);
        });
        gameBus.addListener(EventPriority.HIGHEST, (LivingDeathEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) end(player);
        });
        gameBus.addListener(EventPriority.HIGHEST, (PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) end(player);
        });
        gameBus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) end(player);
        });
        gameBus.addListener((ServerStoppedEvent event) -> ENDS.clear());
        RunEvents.listen((run, event) -> {
            if (!(event instanceof RunEvent.Over)) return;
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server == null) return;
            for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) end(player);
        });
    }
}
