package com.killclaude.combat.gun;

import com.killclaude.combat.CombatZones;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * No player modding (COMBAT §2.2, docs/m1b/arsenal.md §1). Iron's Arms' modifier screen is closed for
 * every gun in a combat zone, and for our pre-built guns everywhere. A survival player's own guns
 * outside a zone are left alone. Enforced by {@code mixin/OpenModifierMenuMixin} (the G packet) with a
 * menu-open backstop in {@link ArtificeBridge}. Safe on both sides (the client uses it for the tooltip).
 */
public final class GunLock {
    private GunLock() {}

    public static boolean isLocked(Player player, ItemStack gun) {
        return CombatZones.isCombatZone(player) || GunBuilds.isBuild(gun);
    }

    /** Called from the mixin on the G packet. True = refuse (and tell the player why). */
    public static boolean refuseMenu(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!GunKit.isGun(held) || !isLocked(player, held)) return false;
        tellLocked(player);
        return true;
    }

    static void tellLocked(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("killclaude.gun.modifiers_locked"), true);
    }
}
