package com.killclaude.combat.gun.client;

import io.redspace.irons_artifice.client.gui.CrosshairRenderer;
import io.redspace.irons_artifice.item.ReloadState;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** What Iron's Arms knows about aiming, for our own crosshair (client/hud/Crosshair), which is drawn in place of its. */
public final class GunCrosshair {
    private GunCrosshair() {}

    /** How far from the middle the bullets may go now, in gui pixels: the gun's spread, wider while moving and after a shot. */
    public static float spread(int guiHeight, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        double degrees = Math.max(0, CrosshairRenderer.localCrosshairGap(partialTick));
        double view = Math.toRadians(Mth.clamp(mc.options.fov().get() * mc.player.getFieldOfViewModifier(), 1, 170) / 2);
        return (float) (Math.tan(Math.toRadians(Math.min(degrees, 60))) / Math.tan(view) * guiHeight / 2);
    }

    /** How far the gun is with reloading, 0 to 1, or -1 when it isn't. */
    public static float reloading(ItemStack gun, float partialTick) {
        ReloadState state = ReloadState.get(gun);
        return state == null ? -1 : Mth.clamp(state.percent(partialTick), 0, 1);
    }
}
