package com.killclaude.combat.gun;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * No player modding (COMBAT §2.2, docs/m1b/arsenal.md §1). Iron's Arms' modifier screen is closed for
 * every gun, everywhere. Enforced by {@code mixin/OpenModifierMenuMixin} (the G packet) with a
 * menu-open backstop in {@link ArtificeBridge}. Safe on both sides (the client uses it for the tooltip).
 */
public final class GunLock {
    private GunLock() {}

    /** Called from the mixin on the G packet. True = refuse (and tell the player why). */
    public static boolean refuseMenu(ServerPlayer player) {
        if (!GunKit.isGun(player.getMainHandItem())) return false;
        tellLocked(player);
        return true;
    }

    static void tellLocked(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("killclaude.gun.modifiers_locked"), true);
    }
}
