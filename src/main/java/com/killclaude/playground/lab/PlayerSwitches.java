package com.killclaude.playground.lab;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.world.Playground;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Switches for everyone in the playground: can't be hurt, never out of ammunition. Off again after a restart. */
public final class PlayerSwitches {
    private PlayerSwitches() {}

    private static final int ROUNDS = 128;
    private static boolean safe;
    private static boolean endlessAmmo;

    public static void register(IEventBus gameBus) {
        Combat.api().registerTrigger(TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            if (!(ctx.owner() instanceof ServerPlayer player) || !Playground.isPlayground(player.level()) || ctx.damage() == null) return;
            EnemyLab.playerHurt(ctx.other(), ctx.damage().amount);
            if (safe) ctx.damage().cancelled = true;
        });
        gameBus.addListener((PlayerTickEvent.Post event) -> {
            if (!endlessAmmo || event.getEntity().tickCount % 20 != 0 || !(event.getEntity() instanceof ServerPlayer player) || !Playground.isPlayground(player.level())) return;
            if (GunKit.hasGun(player) && GunKit.rounds(player) < ROUNDS) {
                for (ItemStack bullets : GunKit.bullets(ROUNDS - GunKit.rounds(player))) player.getInventory().add(bullets);
            }
            SpellModule.refillBooks(player);
        });
        gameBus.addListener((ServerStoppedEvent event) -> safe = endlessAmmo = false);
    }

    public static boolean isSafe() {
        return safe;
    }

    public static void toggleSafe(ServerPlayer player) {
        safe = !safe;
    }

    public static boolean isEndlessAmmo() {
        return endlessAmmo;
    }

    public static void toggleEndlessAmmo(ServerPlayer player) {
        endlessAmmo = !endlessAmmo;
    }
}
